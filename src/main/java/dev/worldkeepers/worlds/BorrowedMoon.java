package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Votes;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Weight. Nobody can be lighter without something else being heavier. Nothing here is saved: every stone goes home on logout, death and departure. */
final class BorrowedMoon {
    private BorrowedMoon() {}

    static final String NS = "borrowed_moon";
    private static final int TIDE = 12000, TIDE_LASTS = 2400;
    private static final double[] GRAVITY = {-.8, -.72, -.5, -.45, -.35, 0, .2}, JUMP = {.33, .3, .02, 0, 0, 0, .1}, SPEED = {.1, .1, 0, 0, 0, -.2, -.32}, FALL = {200, 200, 12, 12, 10, 7, 7};
    private static final String[] DRAWER = {"One echo. Condition: good.", "Lender not at home.", "One warm wall, for sitting against.", "This drawer is on loan from the drawer below.", "One hill, small.", "Half a sandwich. Year 88. Not to be extended.", "Lender not at home. Lender not at home."};

    /** What one player holds, lends and is in the middle of. */
    private static final class Moon {
        final Map<BlockPos, Integer> blocks = new HashMap<>();
        final Map<UUID, Integer> mobs = new HashMap<>();
        final Map<UUID, Long> due = new HashMap<>();
        final Set<BlockPos> cords = new HashSet<>();
        int foreign, shown = -1, plateTicks, ring = -1;
        long foreignDue, pinned, stamped, cuff, ear, raceStart;
        boolean boots, zero, flip, over;
        /** The next landing is forgiven. Whoever has just come here may be falling already. */
        boolean soft = true;
        long flipUntil;
        double fell;
        BlockPos plate;

        int carry() {
            return 3 + foreign - blocks.values().stream().mapToInt(i -> i).sum() - mobs.values().stream().mapToInt(i -> i).sum();
        }
    }

    private static final Map<UUID, Moon> MOONS = new HashMap<>();
    private static final Map<UUID, Long> HANGING = new HashMap<>();
    private static final Map<UUID, Integer> ANCHORS = new HashMap<>();
    private static final Map<UUID, UUID> RIDES = new HashMap<>();
    /** The free Fathom of this session. */
    private static Entity whale;
    private static final Map<UUID, Vec3> BOARDED = new HashMap<>();
    private static final Map<UUID, Vec3> TILT = new HashMap<>();

    static void init() {
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                BorrowedMoon.tick(p, of(p));
            }

            @Override
            public void enter(ServerPlayer p) {
                p.sendSystemMessage(Component.literal("A loudspeaker clears its throat. \"Welcome. You weigh three stones. Please keep them.\"").withColor(0xE8C33B));
                Sched.in(160, () -> {
                    if (here(p) && !p.hasDisconnected()) rule(p, "weight", "Your weight", "The bar on the right shows how heavy you are, in stones. Three is normal. With 0 or 1 you jump very high and fall slowly. With 5 or 6 you are slow, but nothing pushes you.");
                });
            }

            @Override
            public void leave(ServerPlayer p) {
                reset(p);
            }

            @Override
            public void gauge(ServerPlayer p, float delta) {
                borrow(p, Math.round(delta));
            }
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || !here(p) || !source.is(net.minecraft.world.damagesource.DamageTypes.FALL)) return true;
            Moon m = of(p);
            return !m.flip && !m.soft;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof ServerPlayer p) reset(p);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer p = handler.player;
            reset(p);
            // The crate is thrown away when it loads again, so its rider must not be left where it was.
            Vec3 from = RIDES.containsKey(p.getUUID()) ? BOARDED.get(p.getUUID()) : null;
            Keeper.of(p).sub("moon_ride").putBoolean("on", false);
            if (from == null) return;
            p.stopRiding();
            p.teleportTo(from.x, from.y, from.z);
        });
        // After a crash. The game seats the rider on the saved crate again after this event, so wait until the crate is gone.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (Keeper.of(handler.player).sub("moon_ride").getBoolean("on")) Sched.in(2, () -> {
                ServerPlayer p = handler.player;
                CompoundTag ride = Keeper.of(p).sub("moon_ride");
                if (!ride.getBoolean("on") || RIDES.containsKey(p.getUUID())) return;
                ride.putBoolean("on", false);
                p.stopRiding();
                p.teleportTo(ride.getDouble("x"), ride.getDouble("y"), ride.getDouble("z"));
                p.resetFallDistance();
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            List.of(MOONS, HANGING, ANCHORS, RIDES, BOARDED, TILT, PAPERWEIGHT).forEach(Map::clear);
            whale = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(BorrowedMoon::loans);
        // There is one Fathom. Where she cannot be seen she cannot be found either, so another one may have come since.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof WkMob m && m.contentId().equals(NS + ":fathom_free")) Sched.in(1, () -> {
                if (whale == null || whale.isRemoved()) whale = m;
                if (m != whale) m.discard();
            });
        });
        // A crate that was saved in the middle of a ride has no rider any more.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains("wk_crate") && !RIDES.containsValue(e.getUUID())) Sched.in(1, e::discard);
        });
        use("plumb", (p, level, pos, stack) -> plumb(p, level, pos));
        use("post", (p, level, pos, stack) -> onBlock(p, level, pos));
        use("gate", (p, level, pos, stack) -> onBlock(p, level, pos));
        use("crate", (p, level, pos, stack) -> ride(p, level, pos));
        use("cord", BorrowedMoon::cord);
        use("kite", BorrowedMoon::kite);
        use("tether", BorrowedMoon::tether);
        use("hatch", BorrowedMoon::hatch);
        use("boots", (p, level, pos, stack) -> {
            if (!here(p)) {
                p.displayClientMessage(Component.literal("They only pull on the Borrowed Moon. Here they are boots."), true);
                return true;
            }
            Moon m = of(p);
            m.boots = !m.boots;
            word(p, m.boots ? "CLUNK" : "CLICK", 0x93A0AE);
            return true;
        });
        use("drawer", (p, level, pos, stack) -> {
            p.displayClientMessage(Component.literal(DRAWER[Math.floorMod(pos.hashCode() * 31, DRAWER.length)]), true);
            return true;
        });
        use("speaker", (p, level, pos, stack) -> {
            // The one below the window of the Office of Returns: a click does not reach her from the street.
            BlockPos bench = WorldSystem.find(level.getServer(), NS + ":returns_bench");
            if (bench != null && bench.closerThan(pos, 5) && MobSystem.find(level, NS + ":ines") instanceof dev.worldkeepers.mob.WkNpc ines && ines.distanceToSqr(p) < 121) {
                chime(p);
                dev.worldkeepers.story.StorySystem.talk(p, ines);
                return true;
            }
            long t = level.getGameTime() % TIDE, next = t < TIDE / 2 ? TIDE / 2 - t : TIDE - t;
            p.displayClientMessage(Component.literal((t < TIDE / 2 ? "Low" : "High") + " tide in " + Math.max(1, next / 1200) + " min. Thank you."), true);
            chime(p);
            return true;
        });
        attacks();
        effects();
        BorrowedMoonRelics.init();
        BorrowedMoonExtra.init();
    }

    private static void use(String id, Hooks.Use use) {
        Hooks.use(NS + ":" + id, use);
    }

    static Moon of(ServerPlayer p) {
        return MOONS.computeIfAbsent(p.getUUID(), k -> new Moon());
    }

    private static boolean here(Entity e) {
        return Worldkeepers.ns(e.level()).equals(NS);
    }

    private static String id(BlockState s) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return id.getNamespace().equals(NS) ? id.getPath() : "";
    }

    private static void word(ServerPlayer p, String text, int color) {
        Fx.popup(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(1.6)), text, color, 1);
    }

    /** Explains a rule of the moon, once per player, when it first matters. */
    static void rule(ServerPlayer p, String id, String title, String text) {
        Keeper k = Keeper.of(p);
        if (k.flag(NS + ":told_" + id)) return;
        k.flag(NS + ":told_" + id, true);
        dev.worldkeepers.story.StorySystem.toast(p, "rule", title, text, List.of());
    }

    private static boolean on(ServerPlayer p, String quest, String step) {
        return Facts.questState.apply(p, NS + ":" + quest).contains("step:" + step);
    }

    // --- how much somebody weighs -------------------------------------------------------------------------------------

    /** -2 at high tide, +1 at low tide. */
    static int tide(ServerLevel level) {
        long t = level.getGameTime() % TIDE;
        return t < TIDE_LASTS ? -2 : t >= TIDE / 2 && t < TIDE / 2 + TIDE_LASTS ? 1 : 0;
    }

    /** 0 to 6. Three for everybody who is not on the moon. */
    static int weight(Entity e) {
        if (!(e instanceof ServerPlayer p) || !here(p)) return 3;
        Moon m = of(p);
        return Math.clamp(m.carry() + (m.boots ? 2 : 0) + tide(p.serverLevel()), 0, 6);
    }

    /** A creature or a machine moves a stone. It comes back after twenty seconds. */
    private static void borrow(ServerPlayer p, int n) {
        Moon m = of(p);
        int before = m.foreign, least = wearsPaperweight(p) ? Math.min(0, 2 - (m.carry() - m.foreign)) : -3;
        m.foreign = Math.clamp(before + n, Math.min(before, Math.max(-3, least)), 3);
        m.foreignDue = p.level().getGameTime() + 400;
        if (m.foreign != before) word(p, m.foreign < before ? "-1 STONE" : "+1 STONE", m.foreign < before ? 0xBFE3FF : 0xC89B3C);
    }

    private static final Map<UUID, Long> PAPERWEIGHT = new HashMap<>();

    private static boolean wearsPaperweight(ServerPlayer p) {
        return p.level().getGameTime() - PAPERWEIGHT.getOrDefault(p.getUUID(), -100L) < 40;
    }

    private static void reset(ServerPlayer p) {
        MOONS.remove(p.getUUID());
        BorrowedMoonExtra.forget(p);
        for (Holder<Attribute> a : List.of(Attributes.GRAVITY, Attributes.JUMP_STRENGTH, Attributes.MOVEMENT_SPEED, Attributes.SAFE_FALL_DISTANCE, Attributes.KNOCKBACK_RESISTANCE)) {
            AttributeInstance i = p.getAttribute(a);
            if (i != null) i.removeModifier(MOD);
        }
    }

    private static final ResourceLocation MOD = ResourceLocation.fromNamespaceAndPath(NS, "weight");

    private static void set(ServerPlayer p, Holder<Attribute> a, double v, Operation op) {
        AttributeInstance i = p.getAttribute(a);
        if (i != null) i.addOrUpdateTransientModifier(new AttributeModifier(MOD, v, op));
    }

    private static void quiet(LivingEntity e, Holder<MobEffect> effect, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(effect, ticks, amp, true, false, false));
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    private static void tick(ServerPlayer p, Moon m) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (m.foreign != 0 && now > m.foreignDue) m.foreign = 0;
        speaker(p, now % TIDE);
        int w = weight(p);
        if (p.tickCount % 10 == 0) {
            if (p.getInventory().contains(s -> s.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "plumb")))))
                rule(p, "plumb", "The plumb moves weight", "Hold it and look at an iron post, a brass weight or a creature. Right-click: one stone goes from it to you. Sneak (Shift) and right-click: one stone goes from you to it.");
            if (m.carry() <= 3 && on(p, "returns", "desk")) Hooks.signal(p, NS + ":desk_lent");
        }
        AttributeInstance g = p.getAttribute(Attributes.GRAVITY);
        if (w != m.shown || g != null && !g.hasModifier(MOD)) {
            if (m.pinned > now && m.shown >= 0) {
                m.pinned = 0;
                word(p, "PULL!", 0x93A0AE);
            }
            m.shown = w;
            set(p, Attributes.GRAVITY, m.flip ? -2 - GRAVITY[w] : GRAVITY[w], Operation.ADD_MULTIPLIED_TOTAL);
            set(p, Attributes.JUMP_STRENGTH, JUMP[w], Operation.ADD_MULTIPLIED_TOTAL);
            set(p, Attributes.MOVEMENT_SPEED, SPEED[w], Operation.ADD_MULTIPLIED_TOTAL);
            set(p, Attributes.SAFE_FALL_DISTANCE, FALL[w], Operation.ADD_VALUE);
            set(p, Attributes.KNOCKBACK_RESISTANCE, w >= 5 ? 1 : 0, Operation.ADD_VALUE);
            gauge(p, w);
        } else if (p.tickCount % 20 == 0) gauge(p, w);
        flips(p, m, now);
        if (m.flip || m.soft) p.fallDistance = 0;
        if (m.flip) p.removeEffect(MobEffects.SLOW_FALLING);
        else if (w <= 1 && !p.isShiftKeyDown() && !p.onGround()) quiet(p, MobEffects.SLOW_FALLING, 6, 0);
        else if (p.isShiftKeyDown() && p.hasEffect(MobEffects.SLOW_FALLING) && w <= 1) p.removeEffect(MobEffects.SLOW_FALLING);
        if (m.pinned > now) quiet(p, MobEffects.MOVEMENT_SLOWDOWN, 5, 6);
        if (p.onGround() && m.fell > 3.5 && w >= 5) thud(p, m.fell);
        m.fell = p.onGround() ? 0 : Math.max(m.fell, p.fallDistance);
        if (m.zero && w > 1) {
            m.zero = false;
            word(p, "TOO HEAVY FOR A BREEZE", 0x5C6672);
            p.displayClientMessage(Component.literal("You weigh more than one stone. Start again at the pale plate on the weighbridge."), true);
        }
        if (!m.flip) lift(p);
        BorrowedMoonExtra.tick(p);
        plates(p, m, w);
        if (m.stamped > now) {
            if (id(level.getBlockState(p.getOnPos())).startsWith("office_tile")) {
                m.stamped = 0;
                word(p, "RETURNED", 0xE8C33B);
            } else if ((m.stamped - now) % 100 == 0) borrow(p, -1);
        }
        if (p.tickCount % 4 == 0 && p.getMainHandItem().is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "plumb")))) dots(p, m);
        if (m.boots && p.tickCount % 20 == 0 && !p.getInventory().contains(s -> s.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "weighted_boots"))))) m.boots = false;
        if (p.tickCount % 200 == 0 && Facts.get(p.server, NS + ":fathom").equals("swimming") && MobSystem.find(level, NS + ":fathom_free") == null)
            whale = MobSystem.spawn(level, NS + ":fathom_free", p.blockPosition().offset(40, 60, -40));
    }

    private static void gauge(ServerPlayer p, int w) {
        int t = tide(p.serverLevel());
        Fx.gauge(p, w, w + (w == 1 ? " stone" : " stones") + (t < 0 ? ", high tide" : t > 0 ? ", low tide" : ""));
    }

    private static void speaker(ServerPlayer p, long t) {
        String say = t == TIDE - 1200 ? "High tide in one minute. Fasten children." : t == 0 ? "High tide. You are two stones lighter. Enjoy the ceiling." : t == TIDE / 2 - 1200 ? "Low tide in one minute. Please lift your feet."
                : t == TIDE / 2 ? "Low tide. You are one stone heavier. It is not the potatoes." : t == TIDE_LASTS || t == TIDE / 2 + TIDE_LASTS ? "The tide is over. You weigh what you weigh." : null;
        if (say == null) return;
        p.sendSystemMessage(Component.literal("Loudspeaker: " + say).withColor(0xE8C33B));
        if (t % (TIDE / 2) == 0) rule(p, "tide", "The tide", "Every five minutes a tide changes everybody's weight for two minutes. High tide: two stones lighter. Low tide: one stone heavier. After that you weigh what you did before.");
        chime(p);
    }

    /** Five notes. Somebody else has the other two. */
    private static void chime(ServerPlayer p) {
        float[] notes = {.75f, .94f, 1.12f, 1f, .84f};
        Sched.repeat(5, 6, i -> Fx.sound(p.level(), p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), .7f, notes[i]));
    }

    private static void thud(ServerPlayer p, double fell) {
        ServerLevel level = p.serverLevel();
        Fx.popup(level, p.position().add(0, 1, 0), "THUD", 0xC89B3C, 1.4f);
        Fx.shake(level, p.position(), 12, 1, 8);
        Fx.ring(level, ParticleTypes.CLOUD, p.position().add(0, .2, 0), 4, 28);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4, 2, 4), e -> Hooks.mayHurt(p, e))) {
            e.hurt(level.damageSources().playerAttack(p), (float) Math.min(40, 8 + fell * 2));
            Fx.push(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.5).add(0, .35, 0));
        }
    }

    static void soften(ServerPlayer p) {
        of(p).soft = true;
    }

    /** Above a down that points up, everything falls upward. Sneak to sink. Whoever drifts off it falls from as high, so the landing is soft. */
    private static void lift(ServerPlayer p) {
        if (p.isPassenger() || p.getAbilities().flying) return;
        BlockPos.MutableBlockPos pos = p.blockPosition().mutable();
        for (int i = 0; i < 170; i++) {
            BlockState s = p.level().getBlockState(pos.move(0, -1, 0));
            if (s.isAir()) continue;
            boolean far = id(s).equals("down_far");
            if (!far && !(id(s).equals("down_up") && i < 54)) return;
            soften(p);
            rule(p, "down", "A down", "Plates with arrows change which way you fall. This one carries you up. Sneak (Shift) to sink again. The landing does not hurt.");
            if (!p.isShiftKeyDown()) quiet(p, MobEffects.LEVITATION, 4, far ? 17 : i < 48 ? 7 : 0);
            return;
        }
    }

    // --- ceilings -----------------------------------------------------------------------------------------------------

    /** The block somebody stands on, whichever way up they are. */
    private static BlockPos under(ServerPlayer p, boolean flip) {
        return BlockPos.containing(p.getX(), flip ? p.getBoundingBox().maxY + .3 : p.getY() - .3, p.getZ());
    }

    private static boolean ceiling(ServerPlayer p, int reach) {
        BlockPos.MutableBlockPos pos = p.blockPosition().mutable();
        for (int i = 0; i < reach; i++) if (!p.level().getBlockState(pos.move(0, 1, 0)).getCollisionShape(p.level(), pos).isEmpty()) return true;
        return false;
    }

    static void flip(ServerPlayer p, boolean on, int ticks) {
        Moon m = of(p);
        if (m.flip == on) return;
        m.flip = on;
        m.over = m.soft = true;
        m.flipUntil = ticks > 0 ? p.level().getGameTime() + ticks : 0;
        m.shown = -1;
        word(p, on ? "UP IS DOWN" : "DOWN IS DOWN", 0xFFE07A);
        if (on && ticks == 0) rule(p, "flip", "The ceiling is your floor", "You stepped on a down that is turned over. Step on the next one like it, and you fall the usual way again.");
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.boing"), 1, on ? .7f : 1.2f);
    }

    private static void flips(ServerPlayer p, Moon m, long now) {
        if (m.soft && !m.flip && p.onGround()) m.soft = false;
        if (m.flip && (m.flipUntil > 0 && now > m.flipUntil || p.tickCount % 10 == 0 && !ceiling(p, 70) || p.getAbilities().flying)) flip(p, false, 0);
        BlockState s = p.level().getBlockState(under(p, m.flip));
        if (s.isAir()) return;
        if (!id(s).equals("down_over")) {
            if (p.onGround()) m.over = false;
        } else if (!m.over && (m.flip || ceiling(p, 70))) flip(p, !m.flip, 0);
        if (m.flip && p.tickCount % 20 == 0 && p.onGround()) dev.worldkeepers.ui.Feats.earn(p, NS + ":ceiling");
    }

    // --- plates, the vote, the breeze ---------------------------------------------------------------------------------

    private static void plates(ServerPlayer p, Moon m, int w) {
        ServerLevel level = p.serverLevel();
        BlockPos pos = p.getOnPos();
        String id = p.onGround() ? id(level.getBlockState(pos)) : "";
        boolean right = switch (id) {
            case "scale_light" -> w <= 1;
            case "scale_true" -> w == 3;
            case "scale_five" -> w >= 5;
            default -> false;
        };
        if (!right) {
            if (id.startsWith("scale_")) rule(p, "plate", "Scale plates", "This plate wants a certain weight. Move stones with the plumb and a post or a brass weight nearby until the bar on the right is right. Then stand still on the plate.");
            if (!id.startsWith("scale_")) m.plate = null;
            else if (p.tickCount % 30 == 0) p.displayClientMessage(Component.literal(switch (id) {
                case "scale_light" -> "One stone or less, please.";
                case "scale_true" -> "Three stones, exactly.";
                default -> "Five stones or more, please.";
            } + " You weigh " + w + "."), true);
            m.plateTicks = 0;
            return;
        }
        if (m.plate != null && m.plate.closerThan(pos, 3)) return;
        if (++m.plateTicks % 10 == 1) Fx.sound(level, p.position(), SoundEvents.NOTE_BLOCK_BIT.value(), .6f, .8f + m.plateTicks * .015f);
        if (m.plateTicks < 30) return;
        m.plate = pos;
        m.plateTicks = 0;
        word(p, "LEVEL", 0xF0CF7A);
        Fx.sound(level, p.position(), SoundEvents.BELL_BLOCK, .8f, 1.3f);
        BlockPos.betweenClosedStream(pos.offset(-7, -1, -7), pos.offset(7, 3, 7)).forEach(b -> door(level, b.immutable()));
        Hooks.signal(p, NS + ":balanced");
        if (id.equals("scale_light")) breeze(p, m);
        if (id.equals("scale_true") && WorldSystem.siteAt(level, pos, 0) == null) reward(p, pos);
        if (id.equals("scale_true")) cast(p, "share", pos);
        if (id.equals("scale_five")) cast(p, "keep", pos);
    }

    private static void door(ServerLevel level, BlockPos b) {
        BlockState s = level.getBlockState(b);
        if (!s.is(Blocks.IRON_DOOR) || s.getValue(DoorBlock.OPEN)) return;
        ((DoorBlock) s.getBlock()).setOpen(null, level, s, b, true);
        Sched.in(200, () -> {
            BlockState then = level.getBlockState(b);
            if (level.isLoaded(b) && then.is(Blocks.IRON_DOOR)) ((DoorBlock) then.getBlock()).setOpen(null, level, then, b, false);
        });
    }

    /** New sums every three days. */
    private static void reward(ServerPlayer p, BlockPos pos) {
        CompoundTag done = Keeper.of(p).sub("moon_scales");
        String key = String.valueOf(pos.asLong());
        long day = p.level().getGameTime() / 24000 + 1;
        if (done.contains(key) && day - done.getLong(key) < 3) {
            p.displayClientMessage(Component.literal("Balanced already. New sums in a day or two."), true);
            return;
        }
        done.putLong(key, day);
        Hooks.run(p, List.of("give:" + NS + ":true_weight*1", "xp:60"));
    }

    private static void breeze(ServerPlayer p, Moon m) {
        BlockPos start = WorldSystem.find(p.server, NS + ":weighbridge"), end = WorldSystem.find(p.server, NS + ":sea_end");
        if (start != null && start.closerThan(p.blockPosition(), 30)) {
            m.zero = true;
            word(p, "A BREEZE", 0xBFE3FF);
        } else if (m.zero && end != null && end.closerThan(p.blockPosition(), 130)) {
            m.zero = false;
            Hooks.signal(p, NS + ":zero_done");
            word(p, "HARDLY THERE AT ALL", 0xBFE3FF);
        }
    }

    private static boolean deciding(ServerPlayer p, BlockPos pos) {
        BlockPos pans = WorldSystem.find(p.server, NS + ":pans");
        return pans != null && pans.closerThan(pos, 60) && Facts.questState.apply(p, NS + ":weighing").contains("step:vote");
    }

    /** The player's own weight is the ballot paper. */
    private static void cast(ServerPlayer p, String option, BlockPos pos) {
        if (!deciding(p, pos)) return;
        Hooks.run(p, List.of("vote:" + NS + ":loans"));
        // Everybody weighs three: whoever only walks over the middle plate gets the ballot, not a decision.
        if (!option.equals("share")) Votes.pick(p, option);
    }

    private static boolean cord(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        Moon m = of(p);
        BlockPos column = new BlockPos(pos.getX(), 0, pos.getZ());
        WkMob hale = MobSystem.find(level, NS + ":hale");
        Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BELL_BLOCK, 1, .6f);
        if (hale != null && hale.isAlive() && hale.getTarget() != null && hale.closerThan(p, 70)) {
            // One higher than in the vote: what was pulled in the fight must not count as a decision later.
            if (!m.cords.add(column.above())) {
                p.displayClientMessage(Component.literal("This district has its stones back. Try another cord."), true);
                return true;
            }
            Fx.popup(level, Vec3.atCenterOf(pos), "RETURNED", 0xB0463C, 1.6f);
            hale.stagger(120);
            hale.hurt(level.damageSources().indirectMagic(p, p), (float) hale.whole() * .04f);
            if (m.cords.size() >= 5) Sched.in(300, m.cords::clear);
            return true;
        }
        if (!deciding(p, pos)) {
            p.displayClientMessage(Component.literal("It hums. Something the size of a street is hanging on the other end."), true);
            return true;
        }
        m.cords.removeIf(c -> c.getY() != 0);
        if (m.cords.add(column)) Fx.popup(level, Vec3.atCenterOf(pos), m.cords.size() + " OF 5", 0xB0463C, 1.4f);
        if (m.cords.size() >= 5) {
            m.cords.clear();
            cast(p, "free", pos);
        }
        return true;
    }

    // --- the plumb ----------------------------------------------------------------------------------------------------

    private static final Map<String, int[]> HOLDERS = Map.of("anchor_post", new int[]{0, 12}, "brass_weight", new int[]{3, 6}, "garden_gate", new int[]{4, 4});

    private static int total(BlockPos pos, String id) {
        return HOLDERS.get(id)[0] + MOONS.values().stream().mapToInt(m -> m.blocks.getOrDefault(pos, 0)).sum();
    }

    static int lent(BlockPos pos) {
        return MOONS.values().stream().mapToInt(m -> m.blocks.getOrDefault(pos, 0)).sum();
    }

    static void takeBack(BlockPos pos) {
        MOONS.values().forEach(m -> m.blocks.remove(pos));
    }

    /** Own stones of a creature, and with all that players did to it. */
    private static int own(WkMob e) {
        return e.kind().equals("mob") ? 3 : 9;
    }

    private static int total(WkMob e) {
        return own(e) + MOONS.values().stream().mapToInt(m -> m.mobs.getOrDefault(e.getUUID(), 0)).sum();
    }

    private static boolean plumb(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (!here(p)) {
            p.displayClientMessage(Component.literal("It hangs straight down. Nothing here is on loan."), true);
            return true;
        }
        WkMob e = looked(p, 14);
        if (e != null) return onMob(p, level, e);
        if (pos == null) {
            BlockHitResult hit = level.clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(8)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.BLOCK) pos = hit.getBlockPos();
        }
        if (pos != null && HOLDERS.containsKey(id(level.getBlockState(pos)))) return onBlock(p, level, pos);
        Moon m = of(p);
        if (p.isShiftKeyDown() && !(m.blocks.isEmpty() && m.mobs.isEmpty())) {
            m.blocks.clear();
            m.mobs.clear();
            m.due.clear();
            word(p, "ALL HOME", 0xF0CF7A);
        } else p.displayClientMessage(Component.literal("Look at an iron post, a brass weight or a creature. To call all your stones back: look at the ground, sneak (Shift) and right-click."), true);
        return true;
    }

    private static WkMob looked(ServerPlayer p, double reach) {
        Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(reach));
        HitResult wall = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p.level(), p, from, wall.getLocation(), p.getBoundingBox().expandTowards(p.getLookAngle().scale(reach)).inflate(1), x -> x instanceof WkMob w && w.isAlive() && !w.kind().equals("npc"), .4f);
        return hit == null ? null : (WkMob) hit.getEntity();
    }

    private static boolean onBlock(ServerPlayer p, ServerLevel level, BlockPos pos) {
        String id = id(level.getBlockState(pos));
        if (!here(p) || !HOLDERS.containsKey(id)) return false;
        boolean give = p.isShiftKeyDown();
        boolean moved = move(p, of(p).blocks, pos, total(pos, id), HOLDERS.get(id)[1], give);
        if (moved && give) {
            Hooks.signal(p, NS + ":lent");
            rule(p, "lent", "Lent stones", "The post keeps them until you take them back with a right-click. To call all of them home from anywhere: look at the ground, sneak (Shift) and right-click with the plumb.");
        }
        // Also when somebody else has already made it light.
        if (id.equals("garden_gate") && (moved || !give) && (of(p).carry() >= 5 || total(pos, id) <= 1)) Hooks.signal(p, NS + ":gate_lifted");
        return true;
    }

    /** One stone between the player and something. held: how many of the player's stones it has, below 0 the player has some of its own. */
    private static <K> boolean move(ServerPlayer p, Map<K, Integer> held, K key, int total, int most, boolean give) {
        int carry = of(p).carry();
        String no = give ? carry <= 0 ? "You have no stones left to give. Right-click without sneaking to take one" : total >= most ? "It holds no more stones. Try another one" : null
                : total <= 0 ? "There is no stone in it. Sneak (Shift) and right-click to give it one" : carry >= 6 ? "You cannot carry more stones" : null;
        if (no != null) {
            p.displayClientMessage(Component.literal(no), true);
            return false;
        }
        held.merge(key, give ? 1 : -1, (a, b) -> a + b == 0 ? null : a + b);
        Fx.sound(p.level(), p.position(), SoundEvents.CHAIN_PLACE, .9f, give ? .8f : 1.3f);
        return true;
    }

    private static boolean onMob(ServerPlayer p, ServerLevel level, WkMob e) {
        Moon m = of(p);
        boolean give = p.isShiftKeyDown(), boss = !e.kind().equals("mob");
        if (e.contentId().equals(NS + ":fathom") && !give) return anchor(p, level, e);
        int before = total(e), least = boss ? 6 : 0;
        if (!give && before <= least) {
            p.displayClientMessage(Component.literal(boss ? "It gives you three stones at most" : "It has no stones left"), true);
            return true;
        }
        if (!move(p, m.mobs, e.getUUID(), before, boss ? 11 : 7, give)) return true;
        long now = level.getGameTime();
        m.due.put(e.getUUID(), now + (boss ? 200 : 400) + (now - m.cuff < 40 ? 100 : 0));
        Fx.line(level, ParticleTypes.END_ROD, p.getEyePosition().add(0, -.4, 0), e.position().add(0, e.getBbHeight() / 2, 0), .5);
        int after = total(e);
        if (!boss && after <= 0) {
            HANGING.put(e.getUUID(), now + 70);
            e.stagger(70);
            Fx.popup(level, e.getEyePosition(), "OH.", 0xBFE3FF, 1.3f);
        } else if (after >= (boss ? 11 : 5)) {
            e.stagger(boss ? 120 : 50);
            Fx.popup(level, e.getEyePosition(), boss ? "BUCKLED" : "OOF", 0xC89B3C, 1.5f);
            Fx.shake(level, e.position(), 20, boss ? 1.5f : .5f, 10);
        } else if (boss && after <= 6) e.stagger(80);
        else if (give && e.def().move.equals("climb")) e.stagger(40);
        return true;
    }

    /** Anchors, not health, decide this fight. */
    private static boolean anchor(ServerPlayer p, ServerLevel level, WkMob e) {
        if (HANGING.getOrDefault(e.getUUID(), 0L) < level.getGameTime()) {
            p.displayClientMessage(Component.literal("The iron sits too deep. Wait until she hangs in the air."), true);
            return true;
        }
        HANGING.remove(e.getUUID());
        if (e.getHealth() >= e.getMaxHealth() * .99f) ANCHORS.remove(e.getUUID());
        int n = ANCHORS.merge(e.getUUID(), 1, Integer::sum);
        Fx.popup(level, e.getEyePosition(), n >= 4 ? "THE LAST ONE" : "CLANG", 0xE9F2C9, 2);
        Fx.sound(level, e.position(), SoundEvents.ANVIL_LAND, 1.5f, .5f);
        Fx.shake(level, e.position(), 40, 1.5f, 14);
        if (n >= 4) {
            ANCHORS.remove(e.getUUID());
            e.finish(p);
        } else {
            e.hurt(level.damageSources().indirectMagic(p, p), (float) e.whole() * .2f);
            p.displayClientMessage(Component.literal((4 - n) + (n == 3 ? " anchor" : " anchors") + " left"), true);
        }
        return true;
    }

    /** Creatures get their stones back, whatever happens to the player. */
    private static void loans(MinecraftServer server) {
        rides(server);
        ServerLevel level = Worldkeepers.level(server, NS);
        if (level == null) return;
        long now = level.getGameTime();
        for (var entry : List.copyOf(MOONS.entrySet())) {
            Moon m = entry.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            for (UUID id : List.copyOf(m.due.keySet())) {
                Entity e = level.getEntity(id);
                boolean dead = e instanceof LivingEntity l && l.isDeadOrDying();
                if (dead && HANGING.containsKey(id) && p != null) {
                    Hooks.signal(p, NS + ":hung");
                    HANGING.remove(id);
                }
                if (e == null || dead || now > m.due.get(id)) {
                    m.due.remove(id);
                    m.mobs.remove(id);
                }
            }
        }
        HANGING.entrySet().removeIf(h -> {
            Entity e = level.getEntity(h.getKey());
            if (e == null || now > h.getValue()) {
                MOONS.values().forEach(m -> m.due.computeIfPresent(h.getKey(), (k, v) -> now));
                return true;
            }
            if (e instanceof WkMob w && w.kind().equals("mob")) e.setDeltaMovement(0, e.position().y < e.yOld + .2 ? .09 : .04, 0);
            return false;
        });
    }

    /** Weight as dots, for what the plumb points at. */
    private static void dots(ServerPlayer p, Moon m) {
        WkMob e = looked(p, 14);
        String name = null;
        int n = 0;
        if (e != null) {
            name = e.getDisplayName().getString();
            n = total(e);
        } else if (p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(8)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState s = p.level().getBlockState(hit.getBlockPos());
            if (HOLDERS.containsKey(id(s))) {
                name = s.getBlock().getName().getString();
                n = total(hit.getBlockPos(), id(s));
            }
        }
        if (name == null) return;
        String keys = Facts.questState.apply(p, NS + ":returns").equals("done") ? "" : "     Right-click: take one. Shift + right-click: give one";
        p.displayClientMessage(Component.literal(name + " " + "●".repeat(Math.max(0, n)) + (n == 0 ? "○" : "") + "     You " + "●".repeat(Math.max(0, m.carry())) + (m.carry() == 0 ? "○" : "") + keys), true);
    }

    // --- things to travel with ----------------------------------------------------------------------------------------

    private static boolean kite(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (here(p) && weight(p) > 1 || !here(p) && !p.hasEffect(MobEffects.SLOW_FALLING)) p.displayClientMessage(Component.literal("Too heavy for the kite. One stone or less."), true);
        else if (p.onGround()) p.displayClientMessage(Component.literal("Jump first."), true);
        else {
            Vec3 look = p.getLookAngle();
            Fx.launch(p, look.multiply(1.25, .7, 1.25).add(0, .28, 0));
            p.getCooldowns().addCooldown(stack.getItem(), 30);
            Fx.sound(level, p.position(), SoundEvents.PHANTOM_FLAP, 1, 1.3f);
            Fx.ring(level, ParticleTypes.CLOUD, p.position(), 1, 12);
        }
        return true;
    }

    /** The lighter end moves. */
    private static boolean tether(ServerPlayer p, ServerLevel level, BlockPos at, ItemStack stack) {
        Vec3 from = p.getEyePosition();
        WkMob e = looked(p, 24);
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(p.getLookAngle().scale(28)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (e == null && hit.getType() != HitResult.Type.BLOCK) {
            p.displayClientMessage(Component.literal("Nothing within 28 blocks to hold on to."), true);
            return true;
        }
        Vec3 to = e != null ? e.position().add(0, e.getBbHeight() / 2, 0) : hit.getLocation(), way = to.subtract(from);
        int w = weight(p);
        Fx.line(level, ParticleTypes.CRIT, from.add(0, -.4, 0), to, .4);
        Fx.sound(level, p.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1, .8f);
        p.getCooldowns().addCooldown(stack.getItem(), 20);
        if (e != null && total(e) < w && Hooks.mayHurt(p, e)) {
            Fx.launch(e, way.normalize().scale(-Math.min(1.8, .5 + way.length() * .09)).add(0, .3, 0));
            Fx.popup(level, to, "COME HERE", 0xC89B3C, 1.1f);
        } else if (w >= 5) word(p, "TOO HEAVY", 0x5C6672);
        else Fx.launch(p, way.normalize().scale(Math.min(w <= 1 ? 2 : 1.5, .5 + way.length() * .07)).add(0, w <= 1 ? .15 : .3, 0));
        return true;
    }

    private static boolean hatch(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!Facts.questState.apply(p, NS + ":this_line").contains("step:send")) {
            p.displayClientMessage(Component.literal("Warm. If you hold still, it beats."), true);
            return true;
        }
        // This world's paper is worldkeepers:paper. The hatch used to look only for vanilla paper.
        int slot = p.getInventory().findSlotMatchingItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:paper"))));
        if (slot < 0) slot = p.getInventory().findSlotMatchingItem(new ItemStack(Items.PAPER));
        if (slot < 0) p.displayClientMessage(Component.literal("You need a piece of paper to write on."), true);
        else {
            p.getInventory().removeItem(slot, 1);
            Fx.popup(level, Vec3.atCenterOf(pos), "FWUMP", 0xFF9A3C, 1.2f);
            p.sendSystemMessage(Component.literal("You write: \"We are on this line. We did not know. Who are you?\" The pipe takes it."));
            Hooks.signal(p, NS + ":line_answered");
        }
        return true;
    }

    /** A crate goes where its rider looks. Light goes up, heavy goes down. */
    private static boolean ride(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (p.isPassenger()) return true;
        CompoundTag tag;
        try {
            tag = TagParser.parseTag("{id:'minecraft:block_display',Tags:['wk_crate'],block_state:{Name:'borrowed_moon:drift_crate'},teleport_duration:3,transformation:{translation:[-.5f,-1f,-.5f],scale:[1f,1f,1f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
        Vec3 at = Vec3.atBottomCenterOf(pos).add(0, 2.2, 0);
        if (!level.noBlockCollision(null, seat(at))) {
            p.displayClientMessage(Component.literal("No room to sit on it here. It needs three free blocks above."), true);
            return true;
        }
        Entity crate = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(at.x, at.y, at.z, 0, 0);
            return e;
        });
        if (crate == null) return true;
        RIDES.put(p.getUUID(), crate.getUUID());
        BOARDED.put(p.getUUID(), p.position());
        CompoundTag ride = Keeper.of(p).sub("moon_ride");
        ride.putBoolean("on", true);
        ride.putDouble("x", p.getX());
        ride.putDouble("y", p.getY());
        ride.putDouble("z", p.getZ());
        level.addFreshEntity(crate);
        p.startRiding(crate, true);
        word(p, "HUP", 0xA5814F);
        p.displayClientMessage(Component.literal("It flies where you look. With 0 or 1 stones it climbs, with 5 or 6 it sinks. Sneak (Shift) to get off."), true);
        Moon m = of(p);
        BlockPos jetty = WorldSystem.find(p.server, NS + ":regatta");
        m.ring = here(p) && jetty != null && jetty.closerThan(pos, 24) ? 0 : -1;
        m.raceStart = level.getGameTime();
        return true;
    }

    /** The room a crate and whoever sits on it take up. */
    private static AABB seat(Vec3 at) {
        return new AABB(at, at).inflate(.45, 0, .45).expandTowards(0, 2.1, 0).move(0, -.9, 0);
    }

    private static void rides(MinecraftServer server) {
        RIDES.entrySet().removeIf(r -> {
            ServerPlayer p = server.getPlayerList().getPlayer(r.getKey());
            Entity crate = null;
            for (ServerLevel l : server.getAllLevels()) if (crate == null) crate = l.getEntity(r.getValue());
            if (p == null || crate == null || p.getVehicle() != crate) {
                if (crate != null) crate.discard();
                if (p != null) {
                    of(p).ring = -1;
                    soften(p);
                    quiet(p, MobEffects.SLOW_FALLING, here(p) ? 160 : 600, 0);
                    Keeper.of(p).sub("moon_ride").putBoolean("on", false);
                }
                return true;
            }
            int w = weight(p);
            Vec3 look = p.getLookAngle(), step = new Vec3(look.x * .5, w <= 1 ? .2 : w >= 5 ? -.24 : look.y * .34, look.z * .5);
            if (step.y > 0 && crate.getY() > crate.level().getMaxBuildHeight() - 4) step = step.multiply(1, 0, 1);
            AABB box = seat(crate.position());
            // Along a wall or under a beam it slides on, whichever way is left.
            for (Vec3 v : List.of(step, new Vec3(step.x, step.y, 0), new Vec3(0, step.y, step.z), new Vec3(step.x, 0, step.z), new Vec3(0, step.y, 0), new Vec3(step.x, 0, 0), new Vec3(0, 0, step.z))) {
                if (!crate.level().noBlockCollision(null, box.move(v))) continue;
                crate.setPos(crate.position().add(v));
                break;
            }
            race(p, of(p));
            return false;
        });
    }

    private static void race(ServerPlayer p, Moon m) {
        if (m.ring < 0) return;
        BlockPos next = WorldSystem.find(p.server, NS + ":ring_" + (m.ring + 1));
        long time = p.level().getGameTime() - m.raceStart;
        if (next == null || time > 1800) {
            m.ring = -1;
            word(p, "NINETY SECONDS", 0xB0463C);
            return;
        }
        Vec3 c = Vec3.atCenterOf(next);
        if (p.tickCount % 10 == 0) Fx.line(p.serverLevel(), ParticleTypes.END_ROD, p.getEyePosition().add(p.getLookAngle().scale(2)), p.getEyePosition().add(c.subtract(p.getEyePosition()).normalize().scale(6)), .6);
        if (p.position().distanceTo(c) > 4.6) return;
        m.ring++;
        Fx.sound(p.level(), p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, .8f + m.ring * .1f);
        if (m.ring == 8) {
            m.ring = -1;
            BorrowedMoonExtra.finish(p, "regatta", time / 20.0, new double[]{90, 70, 50}, "Ster", new String[]{"All eight. Dry, as well. The Beckers were never dry.", "That crate has never been so fast. It was a drawer, once.", "I have written it on the wall. In the good paint."});
            if (time <= 1000) dev.worldkeepers.ui.Feats.earn(p, NS + ":regatta_gold");
            Hooks.signal(p, NS + ":regatta");
        } else Fx.popup(p.serverLevel(), c, m.ring + " / 8", 0xF0CF7A, 1.4f);
    }

    // --- attacks ------------------------------------------------------------------------------------------------------

    private static void attack(String id, Hooks.Attack a) {
        Hooks.attack(NS + ":" + id, (mob, target, json, t) -> !(mob.level() instanceof ServerLevel) || target == null || !target.isAlive() || a.tick(mob, target, json, t));
    }

    private static List<ServerPlayer> near(WkMob mob, Vec3 at, double r) {
        return ((ServerLevel) mob.level()).getPlayers(p -> p.position().distanceTo(at) <= r && mob.mayHit(p));
    }

    private static void pop(WkMob mob, Vec3 at, String text, int color) {
        Fx.popup((ServerLevel) mob.level(), at.add(0, 1.6, 0), text, color, 1.5f);
    }

    /** Slides everybody. Every fifth tick, so that walking against it still counts. */
    private static void slide(List<ServerPlayer> players, Vec3 dir, int t) {
        if (t % 5 != 0) return;
        for (ServerPlayer p : players) {
            Vec3 v = p.getKnownMovement();
            Fx.launch(p, new Vec3(v.x * .6, Math.min(v.y, .1), v.z * .6).add(dir.scale(weight(p) >= 5 ? .1 : weight(p) <= 1 ? .5 : .34)));
        }
    }

    private static boolean tilt(WkMob mob, int t, int ticks, boolean sideways, String text, ParticleOptions dust) {
        if (t == 0) {
            int q = mob.getRandom().nextInt(sideways ? 2 : 4);
            TILT.put(mob.getUUID(), q == 0 ? new Vec3(1, 0, 0) : q == 1 ? new Vec3(-1, 0, 0) : q == 2 ? new Vec3(0, 0, 1) : new Vec3(0, 0, -1));
            Fx.shake((ServerLevel) mob.level(), mob.position(), 40, 1.6f, 20);
        }
        Vec3 dir = TILT.getOrDefault(mob.getUUID(), new Vec3(1, 0, 0));
        List<ServerPlayer> all = near(mob, mob.position(), 40);
        if (t % 20 == 0) all.forEach(p -> Fx.popup(p.serverLevel(), p.position().add(dir.scale(4)).add(0, 1, 0), text, 0xFFE07A, 1.2f));
        if (t % 4 == 0) all.forEach(p -> Fx.line(p.serverLevel(), dust, p.position().add(0, .3, 0), p.position().add(dir.scale(5)).add(0, .3, 0), .8));
        if (t > 14) slide(all, dir, t);
        if (t < ticks) return false;
        TILT.remove(mob.getUUID());
        return true;
    }

    /** The shape on the ground before a custom attack lands. True while it is still only a warning. */
    private static boolean warn(WkMob mob, double radius, int t, int ticks, int color) {
        if (t == 0) Danger.ring((ServerLevel) mob.level(), mob.position(), radius, ticks, color);
        return t < ticks;
    }

    private static void attacks() {
        attack("sinker", (mob, target, json, t) -> {
            if (mob.distanceTo(target) > 5) return true;
            if (weight(target) <= 1) {
                pop(mob, mob.position(), "...?", 0xBFE3FF);
                mob.stagger(30);
            } else mob.strike(target, weight(target) >= 5 ? 1.4 : 1, json);
            return true;
        });
        attack("wrap", (mob, target, json, t) -> {
            if (t == 0 && mob.distanceTo(target) > 4) return true;
            if (weight(target) >= 5) {
                pop(mob, mob.position(), "OOF", 0xC89B3C);
                mob.stagger(60);
                return true;
            }
            if (t % 4 == 0) Fx.launch(target, new Vec3(0, .32, 0));
            mob.setPos(target.getX(), target.getY() + .9, target.getZ());
            if (t < 44) return false;
            mob.strike(target, .6, json);
            return true;
        });
        attack("fall_up", (mob, target, json, t) -> {
            if (warn(mob, 1.6 + mob.getBbWidth() / 2, t, 14, 0xF4F2EA)) return false;
            AABB square = mob.getBoundingBox().inflate(1.6, 2.5, 1.6);
            for (LivingEntity e : mob.level().getEntitiesOfClass(LivingEntity.class, square, e -> e != mob && (mob.mayHit(e) || e instanceof WkMob w && w.kind().equals("mob")))) {
                Fx.launch(e, new Vec3(0, .95, 0));
                pop(mob, e.position(), "WHOOP", 0xF4F2EA);
                if (e instanceof ServerPlayer) mob.strike(e, .5, json);
            }
            return true;
        });
        attack("staple", (mob, target, json, t) -> {
            if (warn(mob, 5 + mob.getBbWidth() / 2, t, 14, 0x5C6672)) return false;
            if (mob.distanceTo(target) > 5 + mob.getBbWidth() / 2 || !mob.strike(target, .7, json) || !(target instanceof ServerPlayer p)) return true;
            of(p).pinned = p.level().getGameTime() + 60;
            pop(mob, p.position(), "STAPLED", 0x5C6672);
            p.displayClientMessage(Component.literal("Stapled to the ground. Use the plumb on anything: when a stone moves, you are free."), true);
            return true;
        });
        attack("crow", (mob, target, json, t) -> {
            if (warn(mob, 17, t, 16, 0xE8C33B)) return false;
            pop(mob, mob.getEyePosition(), "DOO!", 0xE8C33B);
            Fx.shake((ServerLevel) mob.level(), mob.position(), 24, 1.4f, 14);
            for (ServerPlayer p : near(mob, mob.position(), 17)) {
                if (weight(p) >= 5) continue;
                mob.strike(p, .4, json);
                Fx.launch(p, new Vec3(0, weight(p) <= 1 ? 1 : .8, 0));
            }
            return true;
        });
        attack("collect", (mob, target, json, t) -> {
            if (warn(mob, 14, t, 16, 0xC89B3C)) return false;
            if (!(target instanceof ServerPlayer p) || mob.distanceTo(p) > 14) return true;
            Fx.line(p.serverLevel(), ParticleTypes.WAX_ON, mob.getEyePosition(), p.getEyePosition(), .5);
            borrow(p, -1);
            mob.strike(p, .5, json);
            mob.say(of(p).foreign <= -2 ? "That is more like it." : "One stone. Noted.");
            return true;
        });
        attack("stamp", (mob, target, json, t) -> {
            if (!(target instanceof ServerPlayer p)) return true;
            of(p).stamped = p.level().getGameTime() + 400;
            pop(mob, p.position(), "BORROWED", 0xB0463C);
            p.displayClientMessage(Component.literal("BORROWED: you lose a stone every five seconds. Run to the yellow tiles at the edge to get rid of it."), true);
            return true;
        });
        attack("lift", (mob, target, json, t) -> {
            if (t == 0) TILT.put(mob.getUUID(), target.position());
            Vec3 c = TILT.getOrDefault(mob.getUUID(), target.position());
            if (t % 5 == 0) {
                for (int i = 0; i < 4; i++) {
                    Vec3 a = c.add(i < 2 ? -6 : 6, .3 + t * .16, i % 3 == 0 ? -6 : 6), b = c.add(i % 3 == 0 ? 6 : -6, .3 + t * .16, i < 2 ? -6 : 6);
                    Fx.line((ServerLevel) mob.level(), ParticleTypes.WAX_ON, a, b, .8);
                }
                for (ServerPlayer p : near(mob, c, 24)) if (Math.abs(p.getX() - c.x) < 6.5 && Math.abs(p.getZ() - c.z) < 6.5 && weight(p) < 5) Fx.launch(p, p.getKnownMovement().multiply(.6, 0, .6).add(0, .42, 0));
            }
            if (t < 50) return false;
            TILT.remove(mob.getUUID());
            return true;
        });
        attack("grab_light", (mob, target, json, t) -> {
            List<ServerPlayer> all = near(mob, mob.position(), 34);
            if (t == 0) all.forEach(p -> p.displayClientMessage(Component.literal(weight(p) >= 4 ? "You are too heavy for it." : "It pulls in everybody lighter than four stones. Right-click it with the plumb to take stones!"), true));
            if (t == 30) warn(mob, 7, 0, 30, 0x2F6C7D);
            for (ServerPlayer p : all) {
                if (weight(p) >= 4) continue;
                Vec3 to = mob.position().subtract(p.position()).multiply(1, 0, 1);
                if (t % 5 == 0 && to.length() > 2) Fx.launch(p, to.normalize().scale(.55).add(0, p.onGround() ? .12 : -.05, 0));
                if (t == 60 && to.length() < 7) mob.strike(p, 1.3, json);
            }
            return t >= 60;
        });
        attack("siren", (mob, target, json, t) -> tilt(mob, t, 70, false, "DOWN IS THIS WAY", ParticleTypes.WAX_ON));
        attack("pans", (mob, target, json, t) -> {
            if (!tilt(mob, t, 50, true, "SHE SINKS", ParticleTypes.WAX_ON)) return false;
            near(mob, mob.position(), 40).forEach(p -> Fx.launch(p, new Vec3(0, weight(p) >= 5 ? .3 : .75, 0)));
            return true;
        });
        attack("roll", (mob, target, json, t) -> tilt(mob, t % 61, 60, false, "DOWN", ParticleTypes.END_ROD) && t > 61);
        // Everybody goes to the ceiling and back. Five stones or more, and you stay where you are.
        attack("ceiling", (mob, target, json, t) -> {
            for (ServerPlayer p : near(mob, mob.position(), 40)) {
                if (weight(p) >= 5) pop(mob, p.position(), "STAYS", 0xC89B3C);
                else if (ceiling(p, 60)) flip(p, true, 110);
                else quiet(p, MobEffects.LEVITATION, 40, 5);
            }
            mob.say("The other pan, please.");
            Fx.shake((ServerLevel) mob.level(), mob.position(), 40, 1.6f, 20);
            return true;
        });
        attack("assess", (mob, target, json, t) -> {
            if (t % 10 == 0) Fx.sound(mob.level(), mob.position(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 2, 1.2f);
            if (t < 20) return false;
            near(mob, mob.position(), 34).forEach(p -> borrow(p, -1));
            mob.say("One stone from everybody.");
            return true;
        });
        attack("bow_wave", (mob, target, json, t) -> {
            if (t == 0) TILT.put(mob.getUUID(), target.position().subtract(mob.position()).multiply(1, 0, 1).normalize());
            Vec3 dir = TILT.getOrDefault(mob.getUUID(), new Vec3(1, 0, 0));
            if (t == 0) Danger.line((ServerLevel) mob.level(), mob.position(), Math.toDegrees(Math.atan2(-dir.x, dir.z)), 38, 20, 16, 0x2F6C7D);
            if (t < 16) return false;
            Vec3 at = mob.position().add(dir.scale(4 + (t - 16) * .9)), side = new Vec3(-dir.z, 0, dir.x);
            ServerLevel level = (ServerLevel) mob.level();
            Fx.line(level, ParticleTypes.SPLASH, at.add(side.scale(-10)).add(0, 1.5, 0), at.add(side.scale(10)).add(0, 1.5, 0), .5);
            Fx.line(level, ParticleTypes.CLOUD, at.add(side.scale(-10)).add(0, 2, 0), at.add(side.scale(10)).add(0, 2, 0), 1.5);
            for (ServerPlayer p : near(mob, at, 11)) {
                Vec3 d = p.position().subtract(at);
                if (Math.abs(d.dot(dir)) > 1.2 || Math.abs(d.y) > 5) continue;
                boolean surf = weight(p) <= 1;
                if (surf) pop(mob, p.position(), "WHEEE", 0xBFE6EE);
                else mob.strike(p, 1, json);
                Fx.launch(p, dir.scale(surf ? .9 : .6).add(0, surf ? .8 : .4, 0));
            }
            if (t < 54) return false;
            TILT.remove(mob.getUUID());
            return true;
        });
        attack("breach", (mob, target, json, t) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (t == 0) TILT.put(mob.getUUID(), target.position());
            Vec3 c = TILT.getOrDefault(mob.getUUID(), target.position()), top = c.add(0, 9, 0);
            if (t < 24) mob.setDeltaMovement(top.subtract(mob.position()).scale(.16));
            else if (t < 90) {
                mob.setDeltaMovement(top.subtract(mob.position()).scale(.1));
                if (t == 24) {
                    HANGING.put(mob.getUUID(), level.getGameTime() + 64);
                    near(mob, mob.position(), 40).forEach(p -> p.displayClientMessage(Component.literal("She hangs. Right-click her with the plumb now!"), true));
                }
                if (t == 60) Danger.ring(level, c, 9, 34, 0xBFE6EE);
                if (t % 8 == 0) Fx.ring(level, ParticleTypes.SPLASH, c.add(0, .3, 0), 8, 40);
            } else mob.setDeltaMovement(0, -1.3, 0);
            if (t < 90 || t < 100 && mob.getY() > c.y + 1) return false;
            TILT.remove(mob.getUUID());
            HANGING.remove(mob.getUUID());
            pop(mob, c, "KER-SPLASH", 0xBFE6EE);
            Fx.shake(level, c, 40, 2.4f, 20);
            for (ServerPlayer p : near(mob, c, 9)) {
                mob.strike(p, 1.4, json);
                Fx.launch(p, p.position().subtract(c).multiply(1, 0, 1).normalize().scale(.8).add(0, .6, 0));
            }
            return true;
        });
    }

    // --- what one wears -----------------------------------------------------------------------------------------------

    private static void effects() {
        Hooks.effect(NS + ":glide", new Hooks.Effect() {
            private final Map<UUID, Long> last = new HashMap<>();

            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                long now = p.level().getGameTime();
                Long before = last.put(p.getUUID(), now);
                if (source.getEntity() == null || before != null && now - before < 300) return damage;
                quiet(p, MobEffects.SLOW_FALLING, 70, 0);
                Sched.in(1, () -> Fx.launch(p, p.getLookAngle().multiply(-.5, 0, -.5).add(0, .55, 0)));
                word(p, "GLIDE", 0xDFE3EE);
                return damage * .6f;
            }
        });
        Hooks.effect(NS + ":ear", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                Moon m = of(p);
                long now = p.level().getGameTime();
                if (p.tickCount % 3 != 0 || now - m.ear < 30) return;
                if (p.level().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(18), e -> !e.kind().equals("npc") && !e.windup().isEmpty() && e.getTarget() == p).isEmpty()) return;
                m.ear = now;
                p.playNotifySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), net.minecraft.sounds.SoundSource.PLAYERS, .8f, .6f);
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                return damage > 8 ? damage * .8f : damage;
            }
        });
        Hooks.effect(NS + ":paperweight", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                PAPERWEIGHT.put(p.getUUID(), p.level().getGameTime());
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                if (source.getEntity() != null) Sched.in(1, () -> Fx.launch(p, p.getDeltaMovement().multiply(.3, .5, .3)));
                return damage;
            }
        });
        Hooks.effect(NS + ":cuff", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                of(p).cuff = p.level().getGameTime();
            }

            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                p.heal(.5f);
                return damage;
            }
        });
    }
}
