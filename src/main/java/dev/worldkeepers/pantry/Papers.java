package dev.worldkeepers.pantry;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;

/** What is signed, scratched or read. */
public final class Papers {
    private static final int EXCUSED = 6000;
    private static final String[] WINDS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

    private Papers() {}

    static void init() {
        once("siege_order", 400, (p, s, at) -> siege(p));
        once("hiring_contract", 900, (p, s, at) -> hire(p));
        once("lottery_ticket", 40, (p, s, at) -> lottery(p));
        once("treasure_map", 40, (p, s, at) -> map(p));
        once("one_way_door", 200, (p, s, at) -> door(p));
        once("eviction_notice", 300, (p, s, at) -> evict(p));
        once("chain_letter", 200, (p, s, at) -> chain(p));
        tool("excuse_note", 0, (p, s, at) -> {
            long left = mine(p, "rest").getLong("excused") - now(p);
            tell(p, left > 0 && left <= EXCUSED ? "The ink is still wet. " + (left / 20 + 1) + " seconds." : "Carry it with you. It will speak up when it matters.");
            return false;
        });
        Hooks.use(NS + "dig", (p, level, pos, s) -> dig(p, pos));
        Hooks.onSignal((p, id, n) -> {
            if (!id.startsWith("boss:") || !MobDef.of(id.substring(5)).kind.equals("miniboss")) return;
            ListTag beaten = Keeper.of(p).sub("pantry").getList("beaten", 8);
            if (beaten.stream().noneMatch(t -> t.getAsString().equals(id.substring(5)))) beaten.add(StringTag.valueOf(id.substring(5)));
            Keeper.of(p).sub("pantry").put("beaten", beaten);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> !(e instanceof ServerPlayer p) || !excuse(p, source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)));
    }

    private static boolean siege(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.spot(p, 100);
        if (at.distanceTo(p.position()) < 6) return no(p, "Further away. This is a siege shot, not a handshake.");
        float power = power(p);
        sound(p, "sfx.stamp", 1, 1);
        sound(p, "sfx.horn", 1, 1.2f);
        word(level, top(p), "FIRE!", RED, 1.6f);
        Vis.disc(level, at.add(0, .08, 0), 5.5f, RED, 52);
        Blows.repeat(p, 5, 9, (o, i) -> {
            Vis.ring(level, at.add(0, .12, 0), 5.5f - i, RED, 9);
            sound(level, at, "sfx.warn_low", 1.2f, .8f + i * .1f);
        });
        Vec3 up = at.add(0, 34, 0);
        var roof = level.clip(new ClipContext(at.add(0, 1, 0), up, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 from = roof.getType() == HitResult.Type.MISS ? up : roof.getLocation().add(0, -1.5, 0);
        int fall = (int) Math.max(3, (from.y - at.y) / 1.7);
        Blows.later(p, Math.max(1, 48 - fall), o -> {
            Shot stone = new Shot(o, Shot.ITEM, 0x9A8C7A, 3.6f);
            stone.item(new ItemStack(Items.COBBLESTONE));
            stone.setPos(from);
            stone.real = false;
            stone.ghost = true;
            stone.damage = 0;
            stone.life = fall;
            stone.fly(new Vec3(0, -(from.y - at.y) / fall, 0));
            level.addFreshEntity(stone);
            sound(level, at, "sfx.slide_down", 1.6f, .7f);
        });
        Blows.later(p, 48, o -> {
            puff(level, at.add(0, .5, 0), ParticleTypes.EXPLOSION_EMITTER, 1, 0, 0);
            puff(level, at.add(0, .5, 0), new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), 120, 2, .4);
            puff(level, at.add(0, .5, 0), ParticleTypes.CAMPFIRE_COSY_SMOKE, 24, 2, .03);
            Vis.ring(level, at.add(0, .1, 0), 8, 0xFFB060, 14);
            sound(level, at, "sfx.explode", 2.5f, .7f);
            sound(level, at, "sfx.slam", 2, .7f);
            Fx.shake(level, at, 60, 2.4f, 16);
            show(level, at.add(0, -.7, 0), Blocks.COBBLESTONE.defaultBlockState(), 3.2f, 70, -1);
            word(level, at.add(0, 4.4, 0), "DELIVERED.", GOLD, 3);
            for (LivingEntity e : Blows.around(o, at, 5.5)) {
                big(e, "Who ordered that?!");
                Blows.hurt(o, e, power * 6);
                Blows.push(e, flat(e.position().subtract(at)).scale(.9).add(0, .7, 0));
            }
        });
        return true;
    }

    private static boolean hire(ServerPlayer p) {
        CompoundTag t = Keeper.of(p).sub("pantry");
        ListTag beaten = t.getList("beaten", 8);
        beaten.removeIf(x -> !MobDef.ALL.containsKey(x.getAsString()));
        if (beaten.isEmpty()) return no(p, "Nobody who has lost to you is looking for work. Beat a miniboss first.");
        int i = Math.floorMod(t.getInt("hire"), beaten.size());
        if (p.isShiftKeyDown()) {
            i = (i + 1) % beaten.size();
            t.putInt("hire", i);
            tell(p, "Application of " + MobDef.of(beaten.getString(i)).name + ", " + (i + 1) + " of " + beaten.size());
            sound(p, "sfx.page", 1, 1);
            return false;
        }
        MobDef who = MobDef.of(beaten.getString(i));
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, p.position().add(flat(p.getLookAngle()).scale(2.5 + who.width)).add(0, .6, 0));
        Helper h = helper(p, at, "mob:" + who.id, 900, power(p) * 50, power(p) * 1.5f);
        h.taunt = 12;
        h.range = Math.min(3, 1.6 + who.width * .6);
        h.every = 24;
        h.onHit = (x, e) -> {
            Vis.ring(level, e.position().add(0, .1, 0), 2, GOLD, 6);
            if (!e.isAlive() && x.owner() != null) Feats.earn(x.owner(), "pantry:no_vacancy");
        };
        String[] lines = {"I ONLY DO MONDAYS.", "NO HARD FEELINGS.", "WHERE DO I SIGN?", "IS THERE LUNCH?"};
        word(level, at.add(0, who.height + .6, 0), lines[p.getRandom().nextInt(lines.length)], GOLD, 1.5f);
        h.onEnd = x -> word(level, top(x), "TIME IS UP. BYE.", GOLD, 1.2f);
        Vis.pillar(level, at, 2.4f, 6, GOLD, 16);
        sound(level, at, "sfx.stamp", 1, .9f);
        sound(level, at, "sfx.summon", 1.2f, .8f);
        Fx.shake(level, at, 14, .7f, 7);
        tell(p, who.name + " works for you for 45 seconds.");
        return true;
    }

    private static boolean lottery(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        sound(p, "sfx.eraser", 1, 1.4f);
        for (int i = 0; i < 3; i++) {
            int n = i;
            Blows.later(p, 8 + i * 9, o -> {
                word(level, top(o).add((n - 1) * .8, .3, 0), new String[]{"\u2605", "\u2665", "?"}[o.getRandom().nextInt(3)], n == 2 ? GOLD : 0xD4387A, 1.6f);
                sound(o, "sfx.click", 1, 1 + n * .25f);
            });
        }
        CompoundTag pantry = Keeper.of(p).sub("pantry");
        ListTag tickets = pantry.getList("tickets", 10);
        CompoundTag ticket = new CompoundTag();
        ticket.putLong("due", now(p) + 36);
        tickets.add(ticket);
        pantry.put("tickets", tickets);
        return true;
    }

    /** The ticket is paid for: whoever dies, leaves or changes worlds meanwhile gets the prize a little later. */
    static void owe(ServerPlayer p) {
        CompoundTag pantry = Keeper.of(p).sub("pantry");
        if (!pantry.contains("tickets") || !p.isAlive() || p.hasDisconnected()) return;
        ListTag tickets = pantry.getList("tickets", 10);
        if (tickets.isEmpty() || ((CompoundTag) tickets.get(0)).getLong("due") > now(p)) return;
        tickets.remove(0);
        if (tickets.isEmpty()) pantry.remove("tickets");
        prize(p, p.getRandom().nextInt(100));
    }

    public static void prize(ServerPlayer p, int roll) {
        ServerLevel level = p.serverLevel();
        String text;
        if (roll < 38) {
            int n = 3 + p.getRandom().nextInt(4);
            give(p, stack("worldkeepers:coin", n));
            text = n + " MARKS!";
        } else if (roll < 58) {
            ItemStack a = Finds.toy(p), b = Finds.toy(p);
            text = a.getHoverName().getString().toUpperCase(Locale.ROOT) + "!";
            give(p, a);
            give(p, b);
        } else if (roll < 70) {
            text = "FREE TICKET!";
            give(p, stack("lottery_ticket", 1));
        } else if (roll < 82) {
            text = "HENS!";
            for (int i = 0; i < 9; i++) {
                Chicken c = EntityType.CHICKEN.create(level);
                if (c == null) break;
                c.moveTo(p.getX() + p.getRandom().nextGaussian() * 3, p.getY() + 5 + i * .5, p.getZ() + p.getRandom().nextGaussian() * 3, i * 40, 0);
                c.setInvulnerable(true);
                guest(level, c, 260 + i * 12);
            }
            give(p, new ItemStack(Items.EGG, 4));
        } else if (roll < 90) {
            text = "YOU HAVE GROWN!";
            Drinks.giant(p, 300);
        } else if (roll < 97) {
            text = "LUCKY DAY!";
            p.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 1, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1, false, false));
        } else {
            text = "J A C K P O T !";
            give(p, stack("worldkeepers:coin", 40));
            for (int i = 0; i < 3; i++) give(p, Finds.toy(p));
            sound(p, "sfx.victory", 1, 1);
        }
        boolean jackpot = roll >= 97;
        word(level, top(p).add(0, .3, 0), text, GOLD, jackpot ? 2.6f : 1.6f);
        puff(level, top(p).add(0, .8, 0), ParticleTypes.FIREWORK, jackpot ? 60 : 16, .2, .2);
        sound(p, "sfx.ding", 1, jackpot ? .8f : 1.2f);
    }

    // ---- treasure

    private static boolean map(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        CompoundTag t = mine(p, "treasure");
        String dim = level.dimension().location().toString();
        if (t.getString("dim").equals(dim)) {
            point(p, t);
            return false;
        }
        int x = 0, z = 0;
        // Not on somebody's roof or in a place of the story, as long as there is anything else.
        for (int i = 0; i < 24; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, far = 70 + p.getRandom().nextInt(80);
            x = (int) (p.getX() + Math.cos(a) * far);
            z = (int) (p.getZ() + Math.sin(a) * far);
            if (!built(level, x, z)) break;
        }
        t.putString("dim", dim);
        t.putInt("x", x);
        t.putInt("z", z);
        t.remove("y");
        sound(p, "sfx.map_ping", 1, 1);
        word(level, top(p), "X!", RED, 2);
        point(p, t);
        return true;
    }

    static boolean built(ServerLevel level, int x, int z) {
        return WorldSystem.sites(level.getServer(), Worldkeepers.ns(level)).stream().map(s -> s.box().inflatedBy(4)).anyMatch(b -> x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ());
    }

    private static void point(ServerPlayer p, CompoundTag t) {
        Vec3 to = new Vec3(t.getInt("x") + .5, p.getY(), t.getInt("z") + .5).subtract(p.position());
        String wind = WINDS[Math.floorMod(Math.round((float) Math.toDegrees(Math.atan2(-to.x, to.z)) / 45), 8)];
        tell(p, "The X is " + (int) to.horizontalDistance() + " steps " + wind + ".");
        Vec3 me = mid(p);
        Vis.beam(p.serverLevel(), me, me.add(flat(to).scale(16)), .2f, RED, 50);
        CompoundTag search = Keeper.of(p).sub("search");
        search.putString("id", NS + "treasure");
        search.putInt("x", t.getInt("x"));
        search.putInt("z", t.getInt("z"));
        search.putInt("r", 10);
        Keeper.of(p).sync();
    }

    /** Once a second: the X appears when its owner comes near. */
    public static void near(ServerPlayer p) {
        CompoundTag t = mine(p, "treasure");
        ServerLevel level = p.serverLevel();
        if (!t.getString("dim").equals(level.dimension().location().toString())) return;
        double dx = t.getInt("x") + .5 - p.getX(), dz = t.getInt("z") + .5 - p.getZ();
        if (dx * dx + dz * dz > 40 * 40) return;
        BlockPos col = new BlockPos(t.getInt("x"), p.getBlockY(), t.getInt("z"));
        if (!level.isLoaded(col)) return;
        if (t.contains("y") && level.getBlockState(col.atY(t.getInt("y"))).is(Drinks.block("x_mark").getBlock())) {
            if (p.tickCount % 60 < 20) Vis.pillar(level, Vec3.atBottomCenterOf(col.atY(t.getInt("y"))), .5f, 14, RED, 40);
            return;
        }
        for (int i = 0; i < 40; i++) {
            BlockPos c = col.offset(p.getRandom().nextInt(9) - 4, 0, p.getRandom().nextInt(9) - 4);
            // Under a roof of rock the way up says nothing, so the floor near the player counts.
            BlockPos ground = level.dimensionType().hasSkyLight() ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c) : BlockPos.containing(Blows.ground(p, Vec3.atCenterOf(c).add(0, 6 - i % 4 * 6, 0)));
            if (!level.getBlockState(ground.below()).isFaceSturdy(level, ground.below(), net.minecraft.core.Direction.UP) || !Temp.put(p, ground, Drinks.block("x_mark"), 24000)) continue;
            t.putInt("x", ground.getX());
            t.putInt("y", ground.getY());
            t.putInt("z", ground.getZ());
            tell(p, "There. X marks the spot, for once.");
            sound(p, "sfx.secret", 1, 1);
            return;
        }
        // All water or air here: the ink has moved a little.
        t.putInt("x", (int) (p.getX() + p.getRandom().nextInt(41) - 20));
        t.putInt("z", (int) (p.getZ() + p.getRandom().nextInt(41) - 20));
    }

    private static boolean dig(ServerPlayer p, BlockPos pos) {
        CompoundTag t = mine(p, "treasure");
        ServerLevel level = p.serverLevel();
        if (pos == null || t.getInt("x") != pos.getX() || t.getInt("z") != pos.getZ() || !t.getString("dim").equals(level.dimension().location().toString())) {
            tell(p, "Somebody else's X. It would not be polite.");
            return true;
        }
        Vec3 at = Vec3.atBottomCenterOf(pos);
        for (String k : List.of("dim", "x", "y", "z")) t.remove(k);
        if (Keeper.of(p).sub("search").getString("id").equals(NS + "treasure")) Keeper.of(p).tag().remove("search");
        Keeper.of(p).sync();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        show(level, at, Blocks.CHEST.defaultBlockState(), .9f, 70, GOLD);
        List<ItemStack> all = new ArrayList<>(List.of(stack("worldkeepers:coin", 8 + p.getRandom().nextInt(7)), Finds.toy(p), Finds.toy(p), Finds.toy(p), stack("lottery_ticket", 2), new ItemStack(Items.GOLD_INGOT, 2 + p.getRandom().nextInt(3)), new ItemStack(Items.DIAMOND)));
        // All at once: nothing is lost when somebody dies or leaves right after digging.
        for (int i = 0; i < all.size(); i++) {
            var e = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y + 1, at.z, all.get(i));
            e.setDeltaMovement(p.getRandom().nextGaussian() * .1, .3 + i * .05, p.getRandom().nextGaussian() * .1);
            level.addFreshEntity(e);
        }
        sound(level, at, "sfx.pop", .8f, 1.2f);
        puff(level, at.add(0, .3, 0), new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos.below())), 60, .5, .3);
        Vis.pillar(level, at, 1.4f, 12, GOLD, 40);
        sound(level, at, "sfx.chest_rare", 1.3f, 1);
        word(level, at.add(0, 2.2, 0), "TREASURE!", GOLD, 2.2f);
        Feats.count(p, "pantry:digger", 1);
        return true;
    }

    // ---- the rest

    private static boolean door(ServerPlayer p) {
        ServerPlayer friend = p.server.getPlayerList().getPlayers().stream().filter(o -> o != p && o.isAlive() && !o.isSpectator()).min(Comparator.comparingDouble(o -> o.level() == p.level() ? o.distanceToSqr(p) : 1e12)).orElse(null);
        ServerLevel here = p.serverLevel();
        Vec3 from = p.position();
        if (friend != null) {
            Vec3 to = friend.position();
            frame(here, from);
            p.teleportTo(friend.serverLevel(), to.x, to.y, to.z, p.getYRot(), p.getXRot());
            frame(friend.serverLevel(), to);
            word(friend.serverLevel(), to.add(0, 2.6, 0), "KNOCK KNOCK!", GOLD, 1.8f);
            tell(friend, p.getGameProfile().getName() + " has come through your door.");
        } else {
            BlockPos bed = p.getRespawnPosition();
            ServerLevel there = p.server.getLevel(p.getRespawnDimension());
            if (bed == null || there == null) return no(p, "No friend is about, and you have no bed. Sleep somewhere first.");
            // The bed itself decides whether it is still there and where one stands beside it.
            var way = p.findRespawnPositionAndUseSpawnBlock(true, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING);
            if (way.missingRespawnBlock()) return no(p, "The door opens onto the place where your bed was.");
            frame(here, from);
            p.teleportTo(way.newLevel(), way.pos().x, way.pos().y, way.pos().z, way.yRot(), 0);
            frame(way.newLevel(), way.pos());
            word(way.newLevel(), way.pos().add(0, 2.4, 0), "HOME, THEN.", GOLD, 1.5f);
        }
        p.resetFallDistance();
        sound(p, "sfx.creak", 1.2f, 1);
        return true;
    }

    private static void frame(ServerLevel level, Vec3 at) {
        BlockState d = Blocks.CHERRY_DOOR.defaultBlockState().setValue(DoorBlock.OPEN, true);
        show(level, at, d, 1, 60, GOLD);
        show(level, at.add(0, 1, 0), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 1, 60, GOLD);
        puff(level, at.add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 40, .4, .08);
        sound(level, at, "sfx.gate_pass", .8f, 1.3f);
    }

    private static boolean evict(ServerPlayer p) {
        LivingEntity e = Blows.aim(p, 12);
        if (e == null) return no(p, "Look at the tenant.");
        ServerLevel level = p.serverLevel();
        sound(level, e.position(), "sfx.stamp", 1.2f, .8f);
        if (big(e, "I have lived here longer than your paper.") || e instanceof dev.worldkeepers.mob.WkMob w && w.aura() != 0) {
            Blows.hurt(p, e, power(p) * 2);
            word(level, top(e), "UNDER REVIEW", RED, 1.4f);
            return true;
        }
        word(level, top(e), "EVICTED!", RED, 2.2f);
        Vec3 home = e.position();
        Blows.stun(e, 40);
        Blows.repeat(p, 26, 1, (o, i) -> {
            if (!e.isAlive()) return;
            if (i > 8) {
                e.setDeltaMovement(0, 0, 0);
                e.setPos(e.getX(), e.getY() + (i - 8) * .12, e.getZ());
                puff(level, e.position(), ParticleTypes.CLOUD, 3, .2, .02);
            }
            if (i == 9) sound(level, home, "sfx.slide_up", 1.3f, 1);
            if (i < 25) return;
            puff(level, mid(e), ParticleTypes.FIREWORK, 40, .2, .2);
            sound(level, mid(e), "sfx.pop", 1.4f, 1);
            // Its things stay where it lived.
            e.setPos(home.x, home.y, home.z);
            Blows.hurt(o, e, e.getMaxHealth() * 100);
        });
        return true;
    }

    private static boolean chain(ServerPlayer p) {
        LivingEntity e = Blows.aim(p, 20);
        if (e == null) return no(p, "It needs an address. Look at somebody.");
        sound(p, "sfx.paper", 1, 1);
        link(p, e, new HashSet<>(), 0, power(p) * 1.5f);
        return true;
    }

    private static void link(ServerPlayer p, LivingEntity e, Set<LivingEntity> had, int depth, float power) {
        if (!had.add(e) || had.size() > 14) return;
        ServerLevel level = p.serverLevel();
        word(level, top(e), depth == 0 ? "SEND THIS TO 3 FRIENDS" : "ME TOO?!", 0xF7F1E0, depth == 0 ? 1.3f : 1);
        big(e, "I do not open post from people I am about to hit.");
        Blows.later(p, 16, o -> {
            Vec3 at = mid(e);
            puff(level, at, ParticleTypes.EXPLOSION, 1, 0, 0);
            Vis.ring(level, e.position().add(0, .1, 0), 2, RED, 8);
            sound(level, at, "sfx.paper_tear", 1.2f, 1.1f);
            sound(level, at, "sfx.explode", .7f, 1.5f);
            if (e.isAlive()) Blows.spell(o, e, power * (big(e, null) ? 2 : 1));
            int n = 0;
            for (LivingEntity x : Blows.around(o, at, 8)) if (!had.contains(x) && n++ < 3) {
                Vis.beam(level, at, mid(x), .14f, 0xF7F1E0, 14);
                link(o, x, had, depth + 1, power);
            }
        });
    }

    /** True when the note was accepted and the player stays. */
    private static boolean excuse(ServerPlayer p, boolean serious) {
        if (serious) return false;
        CompoundTag rest = mine(p, "rest");
        long left = rest.getLong("excused") - now(p);
        if (left > 0 && left <= EXCUSED) return false;
        ItemStack note = p.getInventory().items.stream().filter(s -> s.is(stack("excuse_note", 1).getItem())).findFirst().orElse(p.getOffhandItem().is(stack("excuse_note", 1).getItem()) ? p.getOffhandItem() : ItemStack.EMPTY);
        if (note.isEmpty()) return false;
        if (!finished(note)) note.shrink(1);
        rest.putLong("excused", now(p) + EXCUSED);
        p.setHealth(p.getMaxHealth() * .4f);
        p.clearFire();
        p.removeEffect(MobEffects.POISON);
        p.removeEffect(MobEffects.WITHER);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
        ServerLevel level = p.serverLevel();
        word(level, top(p), "EXCUSED!", 0x5A7FD0, 2.4f);
        Vis.ring(level, p.position().add(0, .1, 0), 6, 0x5A7FD0, 14);
        sound(p, "sfx.stamp", 1.4f, .7f);
        sound(p, "sfx.near_death", .8f, 1);
        Fx.flash(p, 0x80FDFBF2, 14);
        for (LivingEntity e : Blows.around(p, p.position(), 6)) {
            big(e, "It has a stamp. I cannot argue with a stamp.");
            Blows.push(e, flat(e.position().subtract(p.position())).scale(1.1).add(0, .3, 0));
        }
        Hooks.signal(p, "pantry:excused");
        return true;
    }
}
