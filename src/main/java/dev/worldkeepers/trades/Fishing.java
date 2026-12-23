package dev.worldkeepers.trades;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Fishing in every world: throw, wait, strike, and then a tug on one line that one can read. */
public final class Fishing {
    public enum State {NONE, FLY, WAIT, NIBBLE, BITE, TUG, MOVE, LAND}

    /** moves: what a big one does between two pulls. Small ones have none. */
    public record Fish(String id, String ns, String name, double lo, double hi, String likes, int weight, List<String> moves, String lore) {
        public boolean big() {
            return !moves.isEmpty();
        }
    }

    /** on: what one throws into besides water. drop: over an edge. sky: upwards. */
    public record Water(String ns, String name, String hint, Set<Block> on, boolean drop, boolean sky, String record) {}

    /** Kinds in the book for each notch in the rod. The last one is all of them. */
    public static final int[] NOTCHES = {5, 14, 26, 40};
    private static final String[] CARVED = {"The cork tells you what is biting.", "Small ones often come in twos.", "You throw further, and the line has a fourth strand.", "Bait stays on the hook, and the big ones come when they smell theirs.", "The line does not break any more."};
    private static final Map<String, List<Fish>> FISH = new LinkedHashMap<>();
    private static final Map<String, Water> WATERS = new LinkedHashMap<>();
    public static final Map<UUID, Cast> CASTS = new HashMap<>();
    private static final String TAG = "trades_fish", SIZE = "trades_size", BY = "trades_by";
    private static final int WINDOW = 25, HEAVE = 9;

    private Fishing() {}

    static void init() {
        load();
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            if (!rod(s) || player.isSpectator() || player.fishing != null) return InteractionResultHolder.pass(s);
            // With a line out the key is read by itself, so nothing is sent and no arm swings.
            if (level.isClientSide ? busy : CASTS.containsKey(player.getUUID())) return InteractionResultHolder.consume(s);
            if (!s.is(Items.FISHING_ROD)) return InteractionResultHolder.pass(s);
            if (land(player) == null) {
                if (player instanceof ServerPlayer p) TradesSystem.tell(p, "Nothing of ours bites there. " + water(Worldkeepers.ns(level)).hint);
                return InteractionResultHolder.pass(s);
            }
            if (player instanceof ServerPlayer p) cast(p, s);
            return InteractionResultHolder.success(s);
        });
        UseBlockCallback.EVENT.register(TradesSystem.FIRST, (player, level, hand, hit) -> {
            if (!rod(player.getItemInHand(hand)) || player.isSpectator()) return InteractionResult.PASS;
            // Whoever pulls does not open the chest behind the pond.
            if (level.isClientSide && busy) return InteractionResult.FAIL;
            // The Sunstream has words of its own for a click. A rod goes first.
            if (player.fishing != null || !water(Worldkeepers.ns(level)).on.contains(level.getBlockState(hit.getBlockPos()).getBlock())) return InteractionResult.PASS;
            if (CASTS.containsKey(player.getUUID()) && !level.isClientSide) return InteractionResult.SUCCESS;
            if (land(player) == null) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) cast(p, p.getItemInHand(hand));
            return InteractionResult.SUCCESS;
        });
        ServerLifecycleEvents.SERVER_STARTING.register(s -> {
            Hooks.Use old = Hooks.USES.get("toolbox:grapple_rod");
            if (old != null && !(old instanceof Rod)) Hooks.USES.put("toolbox:grapple_rod", new Rod(old));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> CASTS.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Cast c : List.copyOf(CASTS.values())) if (!c.tick()) c.end();
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            // Only what comes from the disk has its tag already. A lost trunk keeps its world tag for the reward.
            if (e.getTags().contains(TAG)) e.discard();
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!e.getTags().contains(TAG)) return true;
            if (source.getEntity() instanceof ServerPlayer p) for (Cast c : CASTS.values()) if (c.body == e) c.whack(p);
            return false;
        });
        Hooks.use("trades:hang", Fishing::hang);
        Hooks.use("trades:trophy", (p, level, pos, s) -> {
            CompoundTag t = Kept.of(p.server).box(level, pos);
            String name = level.getBlockState(pos).getBlock().getName().getString();
            TradesSystem.tell(p, t == null ? name + "." : name + ", " + spans(t.getDouble("Size")) + (t.getString("By").isEmpty() ? "." : ". Landed by " + t.getString("By") + "."));
            return true;
        });
    }

    /** Set by the client while its own line is out. */
    public static boolean busy;

    private record Rod(Hooks.Use old) implements Hooks.Use {
        @Override
        public boolean use(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
            if (CASTS.containsKey(p.getUUID())) return true;
            return land(p) == null ? old.use(p, level, pos, s) : cast(p, s);
        }
    }

    // ---- the book

    private static void load() {
        for (JsonObject g : Content.objects(Content.file("trades"), "gear")) {
            String ns = Content.str(g, "ns", ""), id = Content.str(g, "id", "");
            switch (Content.str(g, "kind", "")) {
                case "water" -> {
                    Set<Block> on = new HashSet<>();
                    for (String b : Content.strings(g, "on")) BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(b)).ifPresent(on::add);
                    WATERS.put(ns, new Water(ns, Content.str(g, "name", ""), Content.str(g, "hint", ""), on, Content.flag(g, "drop", false), Content.flag(g, "sky", false), Content.str(g, "record", "")));
                }
                case "fish" -> FISH.computeIfAbsent(ns, k -> new ArrayList<>()).add(new Fish(id, ns, Content.str(g, "name", ""), Content.num(g, "lo", 1), Content.num(g, "hi", 2), Content.str(g, "likes", ""), Content.integer(g, "weight", 10), Content.strings(g, "moves"), Content.str(g, "lore", "")));
                default -> {}
            }
        }
    }

    public static Map<String, List<Fish>> fish() {
        return FISH;
    }

    public static Water water(String ns) {
        return WATERS.getOrDefault(ns, WATERS.get("firstmark"));
    }

    public static int all() {
        return FISH.values().stream().mapToInt(List::size).sum();
    }

    /** trades: our part of the keeper. */
    public static int kinds(CompoundTag trades) {
        return trades.getCompound("book").size();
    }

    public static int notches(CompoundTag trades) {
        int kinds = kinds(trades), n = 0;
        for (int need : NOTCHES) if (kinds >= need) n++;
        return kinds >= all() ? 5 : n;
    }

    public static String carved(int notch) {
        return CARVED[notch - 1];
    }

    public static String spans(double size) {
        String n = size == Math.rint(size) ? String.valueOf((int) size) : String.valueOf(size);
        return n + (size == 1 ? " span" : " spans");
    }

    public static double size(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getDouble(SIZE);
    }

    public static String by(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(BY);
    }

    // ---- throwing

    public static boolean rod(ItemStack s) {
        return s.is(Items.FISHING_ROD) || BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("toolbox:grapple_rod");
    }

    /** Where the cork comes down if one throws now, or null if nothing swims there. The same on both sides. */
    public static Vec3 land(Player p) {
        Level level = p.level();
        Water w = water(Worldkeepers.ns(level));
        CompoundTag mine = p instanceof ServerPlayer s ? TradesSystem.mine(s) : Keeper.local.getCompound("trades");
        Vec3 at = p.getEyePosition(), look = p.getLookAngle();
        if (w.sky && p.getXRot() < -30) {
            Vec3 to = at.add(look.scale(15));
            return level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS ? to : null;
        }
        Vec3 v = look.scale(notches(mine) >= 3 ? 1.5 : 1.15);
        for (int i = 0; i < 70; i++) {
            Vec3 to = at.add(v);
            BlockHitResult hit = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, p));
            if (hit.getType() != HitResult.Type.MISS) {
                BlockState s = level.getBlockState(hit.getBlockPos());
                return level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER) || w.on.contains(s.getBlock()) && hit.getDirection() == Direction.UP ? hit.getLocation() : null;
            }
            // What has no surface of its own, like light in a bed.
            for (Vec3 q : new Vec3[]{at.lerp(to, .5), to}) if (w.on.contains(level.getBlockState(BlockPos.containing(q)).getBlock())) return new Vec3(q.x, Math.floor(q.y) + .9, q.z);
            at = to;
            v = v.scale(.98).add(0, -.06, 0);
            if (w.drop && at.y < p.getY() - 5 && bottomless(level, at)) return at;
        }
        return null;
    }

    private static boolean bottomless(Level level, Vec3 at) {
        BlockPos.MutableBlockPos b = BlockPos.containing(at).mutable();
        for (int y = b.getY(); y >= level.getMinBuildHeight(); y--) if (!level.getBlockState(b.setY(y)).isAir()) return false;
        return true;
    }

    public static boolean cast(ServerPlayer p, ItemStack rod) {
        Vec3 at = land(p);
        if (at == null || CASTS.containsKey(p.getUUID())) return false;
        start(p, water(Worldkeepers.ns(p.level())), at, rod);
        return true;
    }

    public static Cast start(ServerPlayer p, Water w, Vec3 at, ItemStack rod) {
        Cast c = new Cast(p, w, at, rod.copy());
        CASTS.put(p.getUUID(), c);
        Fx.sound(p.level(), p.position(), SoundEvents.FISHING_BOBBER_THROW, .6f, 1);
        c.send();
        return c;
    }

    public static void hold(ServerPlayer p, boolean on) {
        Cast c = CASTS.get(p.getUUID());
        if (c != null) c.input = on;
    }

    // ---- one line

    public static final class Cast {
        final ServerPlayer p;
        final ServerLevel level;
        final Water water;
        final ItemStack rod;
        final Vec3 at;
        public final int notch, most;
        public State state = State.FLY;
        /** Ticks in this state, and when the next thing happens. */
        int t, due;
        boolean input, was, clicked, low;
        public Fish fish;
        public double size, dist, start, tension;
        public int strands, run, rest, heave, nibbles, moved, hits, whacked;
        boolean bait;
        public WkMob body;
        String move = "";
        Vec3 spot, shore;

        Cast(ServerPlayer p, Water water, Vec3 at, ItemStack rod) {
            this.p = p;
            level = p.serverLevel();
            this.water = water;
            this.at = at;
            this.rod = rod;
            notch = notches(TradesSystem.mine(p));
            strands = most = notch >= 3 ? 4 : 3;
            // The click that threw it is still down.
            input = was = clicked = true;
        }

        private void go(State s) {
            state = s;
            t = 0;
        }

        private ItemStack lure() {
            return rod(p.getMainHandItem()) ? p.getOffhandItem() : p.getMainHandItem();
        }

        private int enchant(net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> e) {
            return EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(e), rod);
        }

        private void word(String text, int color, float scale) {
            Fx.popup(level, at.add(0, water.sky && at.y > p.getEyeY() ? -1 : 1.1, 0), text, color, scale);
        }

        private void splash(int n) {
            ParticleOptions what = level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER) ? ParticleTypes.SPLASH : water.drop || water.sky ? ParticleTypes.CLOUD : new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(at.add(0, -.2, 0))));
            level.sendParticles(what, at.x, at.y + .15, at.z, n, .3, .1, .3, .08);
        }

        public boolean tick() {
            boolean rodInHand = rod(p.getMainHandItem()) || rod(p.getOffhandItem());
            if (p.hasDisconnected() || !p.isAlive() || p.serverLevel() != level || p.distanceToSqr(at) > 44 * 44 || !rodInHand && state != State.LAND) return false;
            // Whoever crouches already, at an edge, is not pulling. Only crouching anew counts.
            low = p.isShiftKeyDown() && (low || state.ordinal() < State.NIBBLE.ordinal());
            boolean held = input || state.ordinal() >= State.NIBBLE.ordinal() && p.isShiftKeyDown() && !low, press = held && !was;
            boolean click = input && !clicked;
            was = held;
            clicked = input;
            t++;
            switch (state) {
                case FLY -> {
                    if (t >= 10) {
                        splash(10);
                        Fx.sound(level, at, SoundEvents.FISHING_BOBBER_SPLASH, .4f, 1.2f);
                        await();
                    }
                }
                case WAIT -> {
                    if (click) return false;
                    if (t >= due) {
                        choose();
                        nibbles = 1 + level.random.nextInt(3);
                        due = 12;
                        go(State.NIBBLE);
                    }
                }
                case NIBBLE -> {
                    if (press) {
                        word("too early", 0xB8C4D0, .8f);
                        await();
                    } else if (t >= due) {
                        if (nibbles-- > 0) {
                            splash(3);
                            Fx.sound(level, at, SoundEvents.FISHING_BOBBER_SPLASH, .15f, 1.8f);
                            due = 12 + level.random.nextInt(14);
                            t = 0;
                        } else {
                            splash(24);
                            Fx.sound(level, at, SoundEvents.FISHING_BOBBER_SPLASH, 1, fish.big() ? .5f : 1);
                            TradesSystem.sound(p, "sfx.warn_high", .5f, 1.4f);
                            word(fish.big() ? "!!!" : "!", 0xFFC24A, fish.big() ? 2.2f : 1.6f);
                            go(State.BITE);
                        }
                    }
                }
                case BITE -> {
                    if (press) hooked();
                    else if (t > WINDOW) {
                        word("gone again", 0xB8C4D0, .8f);
                        await();
                    }
                }
                case TUG -> {
                    if (!tug(held, press)) return false;
                }
                case MOVE -> move(held);
                case LAND -> {
                    if (!land()) return false;
                }
                default -> {}
            }
            if (body != null) swim();
            if (level.getGameTime() % 2 == 0 || t <= 1) send();
            return true;
        }

        private void await() {
            due = Math.max(24, 60 + level.random.nextInt(100) - 22 * enchant(Enchantments.LURE));
            go(State.WAIT);
        }

        public void choose() {
            CompoundTag mine = TradesSystem.mine(p), book = TradesSystem.part(mine, "book");
            List<Fish> all = FISH.get(water.ns);
            String has = TradesSystem.id(lure());
            Fish big = all.getLast();
            int known = (int) all.stream().filter(f -> !f.big() && book.contains(f.id)).count(), dry = TradesSystem.part(mine, "dry").getInt(water.ns);
            double chance = known < 3 ? 0 : dry >= 10 ? 1 : big.likes.equals(has) ? notch >= 4 ? 1 : .5 : .1;
            if (level.random.nextDouble() < chance) {
                take(big);
                return;
            }
            double luck = p.getLuck() + enchant(Enchantments.LUCK_OF_THE_SEA), sum = 0;
            double[] w = new double[all.size() - 1];
            for (int i = 0; i < w.length; i++) {
                Fish f = all.get(i);
                w[i] = f.weight * (f.likes.equals(has) ? 12 : 1) * (book.contains(f.id) ? 1 : 1.5) * (f.weight < 9 ? 1 + .3 * Math.max(0, luck) : 1);
                sum += w[i];
            }
            double r = level.random.nextDouble() * sum;
            int i = 0;
            while (i < w.length - 1 && (r -= w[i]) > 0) i++;
            take(all.get(i));
        }

        public void take(Fish f) {
            fish = f;
            bait = f.likes.equals(TradesSystem.id(lure()));
            size = Math.round((f.lo + (f.hi - f.lo) * Math.pow(level.random.nextDouble(), 1.6)) * 10) / 10.0;
        }

        private double share() {
            return fish.hi <= fish.lo ? .3 : (size - fish.lo) / (fish.hi - fish.lo);
        }

        public void hooked() {
            start = dist = fish.big() ? 26 : 7 + 5 * share();
            tension = .35;
            rest = fish.big() ? 40 : 14 + level.random.nextInt(20);
            run = 0;
            word("HOOKED!", 0x8FE07A, 1.2f);
            Fx.sound(level, p.position(), Sounds.get("sfx.reel"), 1, 1);
            if (fish.big()) {
                body = MobSystem.spawn(level, fish.id, BlockPos.containing(at));
                if (body != null) {
                    body.addTag(TAG);
                    body.guest = true;
                    body.setNoAi(true);
                    body.setInvulnerable(true);
                    body.setPersistenceRequired();
                    body.noPhysics = true;
                }
                Fx.shake(level, at, 30, .5f, 16);
                Blows.say(p, at.add(0, 2.5, 0), fish.name.toUpperCase(Locale.ROOT), 0xFFC24A, 1.8f);
                Fx.sound(level, at, Sounds.get("sfx.rumble"), 1.4f, 1);
            }
            go(State.TUG);
        }

        /** Hold and it comes closer while it rests. Hold while it runs and the line gives way. */
        private boolean tug(boolean held, boolean press) {
            double power = fish.big() ? 1.2 : .8 + .4 * share();
            if (heave > 0 && press) {
                heave = 0;
                dist -= 3;
                rest += 8;
                word("HEAVE!", 0x8FE07A, 1.3f);
                splash(16);
                Fx.sound(level, p.position(), Sounds.get("sfx.reel"), 1, 1.5f);
                Feats.count(p, "trades:heave", 1);
            }
            if (heave > 0) heave--;
            if (run > 0) {
                dist += held ? .02 : .1 * power;
                tension += held ? .034 * power : -.05;
                if (--run == 0) {
                    heave = HEAVE;
                    rest = 26 + level.random.nextInt(26);
                }
                if (t % 5 == 0) splash(6);
            } else {
                dist += held ? -.13 : .015;
                tension += held ? (.4 - tension) * .06 : -.02;
                if (--rest <= 0) run = 16 + level.random.nextInt((int) (12 + 10 * power));
            }
            tension = Math.max(0, tension);
            if (tension >= 1) {
                tension = .5;
                dist += 2;
                if (notch < 5) strands--;
                word(notch < 5 ? "SNAP!" : "TWANG!", 0xFF6A50, 1.3f);
                Fx.sound(level, p.position(), Sounds.get("sfx.crack"), 1, 1.6f);
                if (strands <= 0) {
                    TradesSystem.tell(p, "The line is gone, and so is " + (known() ? fish.name : "whatever it was") + ". It swims off with a story of its own.");
                    Feats.count(p, "trades:wrong_line", 1);
                    return false;
                }
            }
            if (dist > start * 1.8 + 6) {
                TradesSystem.tell(p, "It took all the line there was, and left. Hold on a little more.");
                return false;
            }
            if (fish.big() && moved < fish.moves.size() && dist < start * (1 - .25 * (moved + 1))) {
                move = fish.moves.get(moved++);
                spot = p.position();
                hits = 0;
                go(State.MOVE);
                return true;
            }
            if (dist > 0) return true;
            if (!fish.big()) {
                caught();
                return false;
            }
            shore();
            go(State.LAND);
            return true;
        }

        private boolean known() {
            return TradesSystem.part(TradesSystem.mine(p), "book").contains(fish.id);
        }

        // ---- what the big ones do

        private float blow() {
            return (float) (Balance.enemyDamage(Math.max(0, Content.integer(Content.world(water.ns), "act", 0)), "normal") * .8);
        }

        private void hit(Vec3 where, double r) {
            Fx.shake(level, where, 20, .7f, 10);
            level.sendParticles(ParticleTypes.CLOUD, where.x, where.y + .2, where.z, 24, r * .4, .1, r * .4, .06);
            for (ServerPlayer o : level.getPlayers(o -> o.position().subtract(where).horizontalDistance() < r && Math.abs(o.getY() - where.y) < 3 && !o.isSpectator())) {
                o.hurt(body == null ? level.damageSources().generic() : level.damageSources().mobAttack(body), blow());
                Vec3 away = o.position().subtract(where).multiply(1, 0, 1);
                // Never towards the edge one is fishing over.
                Vec3 back = o.position().subtract(at).multiply(1, 0, 1).normalize();
                Fx.push(o, back.scale(.35).add(away.lengthSqr() < .01 ? Vec3.ZERO : away.normalize().scale(.1)).add(0, .25, 0));
            }
        }

        private void move(boolean held) {
            if (t == 1) {
                Fx.sound(level, p.position(), Sounds.get("sfx.warn"), 1, 1);
                Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(3)).add(0, .4, 0), switch (move) {
                    case "leap" -> "LOOK UP!";
                    case "tow" -> "HOLD ON!";
                    default -> "IT SPITS!";
                }, 0xFF9A4A, 1.6f);
            }
            switch (move) {
                case "leap" -> {
                    if (t == 1) Vis.disc(level, spot.add(0, .05, 0), 3.2f, 0xFF7A40, 44);
                    if (t == 24) Fx.sound(level, at, Sounds.get("sfx.push"), 1.2f, .8f);
                    if (t == 44) {
                        Fx.sound(level, spot, Sounds.get("sfx.slam"), 1.2f, .9f);
                        hit(spot, 3.2);
                    }
                    if (t >= 66) back(-2);
                }
                case "tow" -> {
                    if (held && t > 8) hits++;
                    if (!held && t > 14 && t % 2 == 0) {
                        Vec3 way = at.subtract(p.position()).multiply(1, 0, 1).normalize();
                        BlockPos next = BlockPos.containing(p.position().add(way.scale(1.6)));
                        // It pulls people through the grass, not over the edge.
                        if (!level.getBlockState(next.below()).getCollisionShape(level, next.below()).isEmpty()) Fx.push(p, way.scale(.22));
                    }
                    if (hits >= 24) {
                        word("HELD!", 0x8FE07A, 1.4f);
                        back(-4);
                    } else if (t >= 60) back(3);
                }
                default -> {
                    int n = (t - 1) / 14, at14 = (t - 1) % 14;
                    if (n < 3 && at14 == 0) {
                        spot = p.position();
                        Vis.disc(level, spot.add(0, .05, 0), 2, 0xFF7A40, 18);
                        Vis.beam(level, at, spot.add(0, .3, 0), .12f, 0xBFE3F5, 16);
                        Vec3 here = spot;
                        Sched.in(18, () -> {
                            if (CASTS.get(p.getUUID()) != this) return;
                            Fx.sound(level, here, Sounds.get("sfx.splash"), 1, 1);
                            hit(here, 2);
                        });
                    }
                    if (t >= 64) back(-1);
                }
            }
        }

        private void back(double more) {
            dist = Math.max(1, dist + more);
            tension = .35;
            run = 0;
            rest = 34;
            go(State.TUG);
        }

        /** Where the body is, whatever it is doing. */
        private void swim() {
            if (body.isRemoved()) {
                body = null;
                return;
            }
            Vec3 to;
            float yaw;
            boolean low = !(water.sky && at.y > p.getEyeY());
            if (state == State.MOVE && move.equals("leap") && t > 24) {
                double s = t <= 44 ? (t - 24) / 20.0 : 1 - (t - 44) / 22.0;
                to = at.lerp(spot, s).add(0, 6 * 4 * s * (1 - s) * (t <= 44 ? 1 : .6), 0);
                Vec3 way = t <= 44 ? spot.subtract(at) : at.subtract(spot);
                yaw = yaw(way);
            } else if (state == State.LAND) {
                double s = Math.min(1, t / 14.0);
                to = at.lerp(shore, s).add(0, 5 * 4 * s * (1 - s) + (s < 1 ? 0 : Math.abs(Mth.sin(t * .35f)) * .7), 0);
                yaw = t * 9;
            } else {
                double a = t * (run > 0 ? .16 : .05), r = run > 0 ? 3.4 : 2.2;
                to = at.add(Math.cos(a) * r, (low ? -1.1 : .6) + Math.sin(t * .2) * .25, Math.sin(a) * r);
                yaw = yaw(new Vec3(-Math.sin(a), 0, Math.cos(a)));
            }
            body.moveTo(to.x, to.y, to.z, yaw, 0);
            body.setYHeadRot(yaw);
            body.setYBodyRot(yaw);
        }

        private float yaw(Vec3 way) {
            return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        }

        /** Dry ground close to the angler, on the side the fish comes from if there is any. */
        private void shore() {
            Vec3 way = at.subtract(p.position()).multiply(1, 0, 1).normalize();
            shore = p.position();
            for (double r : new double[]{3, 2, -2.5, -1.5}) for (int y = 1; y >= -2; y--) {
                BlockPos b = BlockPos.containing(p.position().add(way.scale(r))).above(y);
                if (level.getBlockState(b).getCollisionShape(level, b).isEmpty() && level.getFluidState(b).isEmpty() && level.getBlockState(b.below()).isFaceSturdy(level, b.below(), Direction.UP)) {
                    shore = b.getBottomCenter();
                    return;
                }
            }
        }

        private boolean land() {
            if (t == 1) Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(3)), "HERE IT COMES!", 0xFFC24A, 1.5f);
            if (t == 14) {
                if (body != null) body.setInvulnerable(false);
                hits = 0;
                Fx.sound(level, shore, Sounds.get("sfx.slam"), 1, 1.1f);
                Fx.shake(level, shore, 20, .6f, 10);
                TradesSystem.tell(p, "Hit it three times before it finds the way back!");
            }
            if (t > 14 && t % 9 == 0) Fx.sound(level, shore, Sounds.get("sfx.hit_soft"), .8f, .8f);
            if (hits >= 3 || body == null) {
                caught();
                return false;
            }
            if (t < 200) return true;
            body.setInvulnerable(true);
            word("SPLASH!", 0xBFE3F5, 1.4f);
            dist = start / 2;
            back(0);
            return true;
        }

        void whack(ServerPlayer by) {
            if (state != State.LAND || t < 14 || t - whacked < 5 && whacked <= t && hits > 0) return;
            whacked = t;
            hits++;
            Fx.popup(level, body.position().add(0, 2.4, 0), hits >= 3 ? "WHACK!" : hits == 2 ? "WHAP!" : "BONK!", 0xFFC24A, 1.1f + hits * .2f);
            Fx.sound(level, body.position(), Sounds.get("sfx.bonk"), 1, .8f + hits * .15f);
        }

        // ---- landed

        public void caught() {
            CompoundTag mine = TradesSystem.mine(p), book = TradesSystem.part(mine, "book"), dry = TradesSystem.part(mine, "dry");
            boolean fresh = !book.contains(fish.id);
            CompoundTag line = TradesSystem.part(book, fish.id);
            double best = line.getDouble("best");
            line.putInt("n", line.getInt("n") + 1);
            line.putDouble("best", Math.max(best, size));
            dry.putInt(water.ns, fish.big() ? 0 : dry.getInt(water.ns) + 1);
            int n = notch >= 2 && !fish.big() && share() < .5 && level.random.nextBoolean() ? 2 : 1;
            ItemStack s = StorySystem.stack(fish.id + "*" + n);
            if (fish.big()) CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> {
                tag.putDouble(SIZE, size);
                tag.putString(BY, p.getGameProfile().getName());
            });
            String told = fish.name + (n > 1 ? " and its brother" : "") + ", " + spans(size);
            Vec3 where = p.getEyePosition().add(p.getLookAngle().scale(2.4)).add(0, .3, 0);
            Blows.say(p, where, told, 0xF2C14E, fish.big() ? 1.6f : 1);
            if (fresh) Blows.say(p, where.add(0, .5, 0), "NEW!", 0x8FE07A, 1.1f);
            else if (size > best) Blows.say(p, where.add(0, .5, 0), "YOUR BIGGEST!", 0x8FE07A, 1);
            TradesSystem.tell(p, fish.lore);
            TradesSystem.sound(p, fish.big() ? "sfx.victory" : fresh ? "sfx.collect" : "sfx.pickup", 1, 1);
            TradesSystem.give(p, s);
            ItemStack lure = lure();
            if (bait && notch < 4 && !p.hasInfiniteMaterials() && TradesSystem.id(lure).equals(fish.likes)) lure.shrink(1);
            p.giveExperiencePoints(fish.big() ? 40 : 1 + level.random.nextInt(6));
            vanilla(s);
            Hooks.signal(p, "trades:caught");
            TradesSystem.deed(p, "finder", 2, fish.id);
            if (fresh) Feats.count(p, "trades:whole_book", 1);
            if (fish.big()) {
                Feats.earn(p, "trades:this_big");
                if (fresh) Feats.count(p, "trades:nobody_believes", 1);
                Feats.record(p, water.record, size);
            }
            int now = notches(mine);
            if (fresh && now > notch) {
                p.sendSystemMessage(net.minecraft.network.chat.Component.literal("You cut a notch into the rod. " + carved(now)).withColor(0xF2C14E));
                TradesSystem.sound(p, "sfx.level_up", 1, 1.2f);
            }
            Keeper.of(p).sync();
        }

        /** What other fishing in the game would have done: the count, the advancement, wear, and sometimes a treasure. */
        private void vanilla(ItemStack s) {
            ItemStack now = rod(p.getMainHandItem()) ? p.getMainHandItem() : p.getOffhandItem();
            p.awardStat(Stats.FISH_CAUGHT, 1);
            FishingHook hook = new FishingHook(EntityType.FISHING_BOBBER, level);
            hook.setPos(at);
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger(p, rod, hook, List.of(s));
            if (now.is(Items.FISHING_ROD)) now.hurtAndBreak(1, p, now == p.getMainHandItem() ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            if (level.random.nextFloat() > .06f + .02f * enchant(Enchantments.LUCK_OF_THE_SEA)) return;
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withParameter(LootContextParams.TOOL, rod).withLuck(p.getLuck()).create(LootContextParamSets.FISHING);
            for (ItemStack more : level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_TREASURE).getRandomItems(params)) {
                Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)).add(0, -.3, 0), "+ " + more.getHoverName().getString(), 0xD08CFF, .9f);
                TradesSystem.give(p, more);
            }
        }

        void send() {
            int flags = (rest > 0 && rest <= 12 && run == 0 ? TradesNet.SHIVER : 0) | (run > 0 ? TradesNet.RUN : 0) | (heave > 0 ? TradesNet.HEAVE : 0) | (fish != null && fish.big() && state.ordinal() >= State.TUG.ordinal() ? TradesNet.BIG : 0) | (was ? TradesNet.HELD : 0) | (state == State.MOVE && move.equals("tow") ? TradesNet.TOW : 0);
            String word = fish == null ? "" : state == State.BITE || state == State.NIBBLE ? notch >= 1 ? fish.name : "" : state.ordinal() >= State.TUG.ordinal() ? known() || fish.big() || notch >= 1 ? fish.name : "?" : "";
            Fx.near(level, p.position(), 64, new TradesNet.Line(p.getId(), state.ordinal(), at, (float) dist, (float) start, (float) tension, strands, most, flags, word));
        }

        public void end() {
            CASTS.remove(p.getUUID(), this);
            if (body != null) body.discard();
            Fx.near(level, at, 96, new TradesNet.Line(p.getId(), 0, at, 0, 0, 0, 0, 0, 0, ""));
            if (!p.hasDisconnected() && p.isAlive()) Fx.sound(level, p.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, .6f, 1);
        }
    }

    // ---- the wall

    private static boolean threeWide(ServerLevel level, BlockPos at, Direction out) {
        for (int i = -1; i <= 1; i++) {
            BlockPos q = at.relative(out.getClockWise(), i), wall = q.relative(out.getOpposite());
            if (!level.getBlockState(q).canBeReplaced() || !level.getBlockState(wall).isFaceSturdy(level, wall, out)) return false;
        }
        return true;
    }

    private static boolean hang(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        String id = TradesSystem.id(s);
        Block wall = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id.replace("trades:", "trades:wall_"))).orElse(null);
        if (wall == null) return false;
        if (pos == null || !(p.pick(p.blockInteractionRange() + 1, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS || hit.getDirection().getAxis().isVertical()) {
            TradesSystem.tell(p, spans(size(s)) + ". Click a wall to hang it up.");
            return true;
        }
        BlockPos at = hit.getBlockPos().relative(hit.getDirection());
        if (!threeWide(level, at, hit.getDirection()) || !p.mayBuild() || !level.mayInteract(p, at) || level.isOutsideBuildHeight(at)) {
            TradesSystem.tell(p, "There is no room for it here. It needs a wall three wide.");
            return true;
        }
        CompoundTag t = new CompoundTag();
        ListTag items = new ListTag();
        items.add(s.copyWithCount(1).save(level.registryAccess()));
        t.put("Items", items);
        t.putDouble("Size", size(s));
        t.putString("By", by(s));
        level.setBlockAndUpdate(at, wall.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, hit.getDirection()));
        if (!level.getBlockState(at).is(wall)) return true;
        Kept.of(p.server).put(level, at, t);
        WorldSystem.placed(level, at);
        s.shrink(1);
        Fx.sound(level, at.getCenter(), SoundEvents.WOOD_PLACE, 1, .8f);
        return true;
    }
}
