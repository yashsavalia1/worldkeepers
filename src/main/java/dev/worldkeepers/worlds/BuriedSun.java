package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Heat. Places pull at it, sources fill it, and Vent lets 40 of it go into whatever is near. */
final class BuriedSun {
    static final String NS = "buried_sun:";
    static final int ORANGE = 0xF26A1B, GOLD = 0xFFC24A, ICE = 0xA9CFE0;
    static final float NEED = 50, COST = 40;
    private static final Set<String> HOT = Set.of("warm_stone_full", "heat_socket_full", "sun_tile_hot", "steam_grate", "lamp_shell", "lamp_vein", "lamp_core", "lamp_spot", "sunstream", "sunstream_slab", "sunfall", "geyser");
    private static final Set<String> TAKES = Set.of("heat_socket", "warm_stone", "pilot_light", "chamber_gauge", "proving_target", "engine_cup");
    private static final float[] COOLS = {3, 1.2f, .6f}, FROM = {15, 41, 71}, TO = {40, 70, 100};
    private static final String[] WANT = {"COOL", "STEADY", "HOT"};
    private static final int[] TINTS = {ICE, GOLD, 0xE0401A};
    private static final float[] CHAMBER = new float[3];
    private static final String[] STREETS = {"FIRST", "SECOND", "THIRD", "FOURTH", "FIFTH", "SIXTH"};
    private static final Map<UUID, Map<String, Long>> TIMES = new HashMap<>();

    private BuriedSun() {}

    static void init() {
        Hooks.rule("buried_sun", new Heat());
        Hooks.use(NS + "vent", (p, l, pos, s) -> vent(p, l));
        Hooks.use(NS + "ability", (p, l, pos, s) -> vent(p, l));
        Hooks.use(NS + "flask", (p, l, pos, s) -> sip(p, s, -25, "BRRR", ICE));
        Hooks.use(NS + "hot_flask", (p, l, pos, s) -> sip(p, s, 25, "AAAH", ORANGE));
        Hooks.use(NS + "warm_stone", BuriedSun::touch);
        Hooks.use(NS + "socket", BuriedSun::touch);
        Hooks.use(NS + "chamber", BuriedSun::touch);
        Hooks.use(NS + "proof", BuriedSun::touch);
        Hooks.use(NS + "lift_up", (p, l, pos, s) -> lift(p, l, pos, 1));
        Hooks.use(NS + "lift_down", (p, l, pos, s) -> lift(p, l, pos, -1));
        Hooks.use(NS + "west_line", BuriedSun::fitValve);
        Hooks.use(NS + "mirror", BuriedSun::mirror);
        Hooks.attack(NS + "rings", BuriedSun::rings);
        Hooks.attack(NS + "heartbeat", BuriedSun::heartbeat);
        Hooks.attack(NS + "draught", BuriedSun::draught);
        gear();
        BuriedSunExtra.init();
        BuriedSunRelics.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            TIMES.clear();
            Arrays.fill(CHAMBER, 0);
        });
        // Whoever froze or boiled to death does not begin again frozen or boiling.
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> {
            if (!alive) set(p, 50);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> TIMES.remove(h.player.getUUID()));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((hit, source, base, taken, blocked) -> {
            if (source.getEntity() instanceof ServerPlayer p && here(p) && heat(p) >= 75 && Hooks.mayHurt(p, hit)) hit.igniteForSeconds(3);
        });
        Hooks.onSignal((p, id, n) -> {
            if (id.equals(NS + "heatglass_given")) teach(p, "vent", "HOW TO VENT", "1. Stand close to fire or lava until your Heat is over 50.\n2. Crouch (Shift) twice, quickly. Or hold the Heatglass and right-click.\n3. Hot air bursts out. It costs 40 Heat, fills brass cups and burns enemies.", "heatglass", "heat_socket_full");
            if (id.equals(NS + "heard_knock")) Sched.in(200, () -> {
                if (!p.hasDisconnected() && here(p)) teach(p, "train", "THE KETTLE LINE", "Too far to walk? Right-click the bell at the station in front of Stoke, and the train takes you one stop.\nThe Archives: 2 stops.\nThe Mines: crouch when you right-click, 2 stops the other way.", "ticket_bell");
            });
            if (id.equals("boss:" + NS + "king_upstairs") && fact(p, "king").equals(Facts.UNKNOWN)) Facts.set(p.server, NS + "king", "struck");
        });
        Facts.onChange((server, key, old, now) -> {
            if (key.equals(NS + "resolution") && !now.equals(Facts.UNKNOWN)) server.getPlayerList().getPlayers().stream().filter(BuriedSun::here).forEach(p -> ending(p, now));
        });
    }

    // --- the gauge ----------------------------------------------------------------------------------------------------

    static boolean here(ServerPlayer p) {
        return Worldkeepers.ns(p.level()).equals("buried_sun");
    }

    static float heat(ServerPlayer p) {
        var t = Keeper.of(p).sub("buried_sun");
        return t.contains("heat") ? t.getFloat("heat") : 40;
    }

    static void set(ServerPlayer p, float v) {
        Keeper.of(p).sub("buried_sun").putFloat("heat", Math.clamp(v, 0, 100));
    }

    /** Heat somebody was given or lost at once. Gaining any ends an attempt at One Breath. */
    static void add(ServerPlayer p, float d) {
        set(p, heat(p) + d);
        if (d > 0 && times(p).remove("breath") != null) word(p, "WARMED UP. FROM THE BOTTOM.", ICE);
        show(p);
    }

    private static void show(ServerPlayer p) {
        float h = heat(p);
        boolean blank = !p.level().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(8), m -> m.contentId().equals(NS + "unlit") && m.isAlive()).isEmpty();
        Fx.gauge(p, blank ? 50 : h, blank ? "?" : h <= 0 ? "Frozen" : h < 25 ? "Chilled" : h < 50 ? "" : h < 75 ? "Can vent" : h < 100 ? "Glowing" : "Boiling");
    }

    private static final class Heat implements Hooks.Rule {
        @Override
        public void enter(ServerPlayer p) {
            show(p);
            Sched.in(160, () -> {
                if (!p.hasDisconnected() && here(p)) teach(p, "heat", "YOUR HEAT", "The Heat bar shows how warm you are. 50 is just right.\nUnder 25 you are slow and weak. At 0 and at 100 you lose health.\nFire and lava make you hotter, ice makes you colder.", "stoke_lantern", "rime_ice");
            });
            Sched.in(60, () -> {
                if (!p.hasDisconnected() && here(p) && quest(p, "cold_line").equals("new")) Hooks.run(p, List.of("start:" + NS + "cold_line"));
            });
        }

        @Override
        public void leave(ServerPlayer p) {
            TIMES.remove(p.getUUID());
        }

        @Override
        public void gauge(ServerPlayer p, float d) {
            add(p, d);
        }

        @Override
        public void tick(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            crouchTwice(p, l);
            BlockPos under = p.getOnPos();
            if (is(l.getBlockState(under), "steam_grate") && p.onGround() && ready(p, "steam", 25)) {
                Fx.launch(p, new Vec3(p.getDeltaMovement().x, 1.35, p.getDeltaMovement().z));
                puff(l, ParticleTypes.CLOUD, p.position(), 24, .4);
                Fx.sound(l, p.position(), Sounds.get("sfx.steam"), 1, 1);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0, false, false));
                add(p, 25);
            }
            BuriedSunExtra.tick(p, l, under);
            if (p.tickCount % 5 == 0) city(p, l);
            if (p.tickCount % 10 == 0) source(p, l);
            if (p.tickCount % 20 == 0) second_(p, l);
        }

        private void second_(ServerPlayer p, ServerLevel l) {
            float h = heat(p), want = pull(p, l), step = place(p, l).equals("kings_stair") ? 1 : .34f;
            h += Math.clamp(want - h, -step, step);
            if (now(p) - times(p).getOrDefault("coat", -99L) < 30) h = Math.max(25, h);
            set(p, h);
            if (h < 25) teach(p, "cold", "YOU ARE TOO COLD", "You are slow and weak now. Stand close to a fire, right-click a glowing warm stone, or drink a Coal Flask.", "warm_stone_full", "hot_flask");
            else if (h >= 75) teach(p, "glow", "YOU ARE GLOWING", "Over 75 Heat your hits set enemies on fire. Do not reach 100, that hurts you.\nTo cool down: Vent, step into water, or drink a Cooling Flask.", "cooling_flask");
            if (h < 25) {
                effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
                effect(p, MobEffects.WEAKNESS, 40, 0);
                puff(l, ParticleTypes.SNOWFLAKE, p.getEyePosition(), 3, .15);
            } else if (h >= 75) puff(l, ParticleTypes.FLAME, p.position().add(0, .8, 0), 3, .3);
            if (p.tickCount % 40 == 0 && !p.isCreative() && (h <= 0 || h >= 100)) {
                p.hurt(h <= 0 ? p.damageSources().freeze() : p.damageSources().onFire(), 1);
                word(p, h <= 0 ? "FROZEN" : "BOILING! VENT!", h <= 0 ? ICE : ORANGE);
            }
            show(p);
            breath(p, l);
            BuriedSunExtra.second(p, l);
            chambers(p, l);
        }
    }

    /** What a place makes of you if you only stand there. */
    private static float pull(ServerPlayer p, ServerLevel l) {
        String end = fact(p, "resolution");
        switch (place(p, l)) {
            case "stoke": return end.equals("free") ? 32 : 48;
            case "sunkeepers_temple": return 58;
            case "royal_mines", "long_drift": return 64;
            case "winter_garden", "ice_cellar": return 22;
            case "forbidden_archives", "first_furnace", "the_tap": return 45;
            case "kings_stair": return 0;
            case "warm_room": return 60;
            default:
        }
        JsonObject zone = WorldSystem.zone(l, p.blockPosition());
        return switch (zone == null ? "" : Content.str(zone, "id", "").replace(NS, "")) {
            case "glow" -> 92;
            case "rime" -> 0;
            case "lampwood" -> 35;
            case "shells" -> 60;
            case "hollow" -> end.equals("free") ? 30 : 42;
            default -> 48;
        };
    }

    static String place(ServerPlayer p, ServerLevel l) {
        WorldSystem.Site s = WorldSystem.siteAt(l, p.blockPosition(), 0);
        return s == null ? "" : s.id().substring(s.id().indexOf(':') + 1);
    }

    /** Five points a second beside anything hot. Only lava takes you all the way to boiling. */
    private static void source(ServerPlayer p, ServerLevel l) {
        boolean warm = false, lava = false;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-2, -1, -2), p.blockPosition().offset(2, 2, 2))) {
            BlockState s = l.getBlockState(b);
            if (s.isAir()) continue;
            if (s.is(Blocks.LAVA)) lava = true;
            else if (s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.FIRE) || s.getBlock().getDescriptionId().matches(".*(campfire|furnace|smoker)") && s.getOptionalValue(BlockStateProperties.LIT).orElse(false) || own(s) && HOT.contains(name(s))) warm = true;
        }
        float cap = lava ? 100 : 88;
        if ((warm || lava) && heat(p) < cap) {
            boolean glows = heat(p) < 75;
            add(p, Math.min(2.5f, cap - heat(p)));
            if (glows && heat(p) >= 75) {
                word(p, "GLOWING", ORANGE);
                Fx.sound(l, p.position(), Sounds.get("sfx.charge_full"), .7f, 1);
            }
        } else if (p.isInWater() && heat(p) > 40) set(p, heat(p) - 2);
    }

    /** The shaft hands people back, and after the hatching it snows in it. */
    private static void city(ServerPlayer p, ServerLevel l) {
        if (!place(p, l).equals("stoke")) return;
        if (p.fallDistance > 7 && !p.isCreative()) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
            p.resetFallDistance();
            if (ready(p, "updraught", 200)) word(p, "WHOOSH", GOLD);
        }
        if (fact(p, "resolution").equals("free")) l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, p.getX(), p.getY() + 9, p.getZ(), 26, 14, 5, 14, .01);
    }

    private static void crouchTwice(ServerPlayer p, ServerLevel l) {
        Map<String, Long> t = times(p);
        boolean down = p.isShiftKeyDown(), was = t.containsKey("down");
        if (down && !was) {
            t.put("down", now(p));
            if (now(p) - t.getOrDefault("tap", -99L) > 10) t.put("tap", now(p));
            else {
                t.remove("tap");
                if (heat(p) >= NEED) vent(p, l);
                else if (ready(p, "cold_tap", 100)) p.displayClientMessage(Component.literal("You need 50 Heat to Vent, you have " + Math.round(heat(p)) + ". Stand close to a fire"), true);
            }
        } else if (!down) t.remove("down");
    }

    // --- the verb -----------------------------------------------------------------------------------------------------

    private static boolean vent(ServerPlayer p, ServerLevel l) {
        if (!here(p)) return false;
        if (!ready(p, "vent", 10)) return true;
        if (heat(p) < NEED) {
            word(p, "NOT WARM ENOUGH", ICE);
            Fx.sound(l, p.position(), Sounds.get("sfx.deny"), .6f, 1);
            return true;
        }
        add(p, -COST);
        blast(p, l);
        BlockPos best = null;
        double least = 1e9;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-4, -2, -4), p.blockPosition().offset(4, 4, 4))) {
            BlockState s = l.getBlockState(b);
            // In the fight the heat belongs to the cold valves.
            if (is(s, "engine_cup") && Optional.ofNullable(MobSystem.find(l, NS + "molten_behemoth")).map(WkMob::getTarget).isPresent()) continue;
            if (!own(s) || !TAKES.contains(name(s))) continue;
            // An empty warm stone only gets what nothing else nearby wants.
            double far = b.distSqr(p.blockPosition()) + (name(s).equals("warm_stone") ? 1000 : 0);
            if (far >= least) continue;
            least = far;
            best = b.immutable();
        }
        if (best != null) fill(p, l, best);
        if (near(p, "the_reach", 7)) knock(p, l);
        BuriedSunExtra.vented(p, l);
        for (WkMob m : l.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(6))) {
            if (m.contentId().equals(NS + "calf")) {
                Hooks.signal(p, NS + "calf_warmed");
                Fx.popup(l, m.position().add(0, 1.6, 0), "THUMP", GOLD);
            }
            if (m.contentId().equals(NS + "king_upstairs") && m.phase() >= 2 && m.isAlive()) thaw(p, m, l);
        }
        Hooks.signal(p, NS + "vented");
        return true;
    }

    /** The ring of hot air: pushes and burns enemies, warms friends. */
    static void blast(ServerPlayer p, ServerLevel l) {
        Vec3 at = p.position().add(0, .4, 0);
        for (int r = 1; r <= 5; r++) {
            int n = r;
            Sched.in(r, () -> Fx.ring(l, n % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.CLOUD, at, n, 10 + n * 6));
        }
        Fx.sound(l, at, Sounds.get("sfx.steam"), 1, .9f);
        Fx.popup(l, at.add(0, 2, 0), "FFSSSH", ORANGE);
        Fx.shake(l, at, 6, .4f, 5);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5))) {
            if (e instanceof ServerPlayer friend && friend != p) add(friend, COST);
            else if (Hooks.mayHurt(p, e)) {
                e.hurt(l.damageSources().indirectMagic(p, p), (float) Balance.weapon(2) * .6f);
                e.igniteForSeconds(3);
                if (e.getBbWidth() < 2.2) Fx.launch(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.95).add(0, .35, 0));
            }
        }
    }

    /** Right click with a hand: put heat in, or take it out again. */
    private static boolean touch(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack stack) {
        if (pos == null || !here(p)) return false;
        String block = name(l.getBlockState(pos));
        if (block.endsWith("_full")) {
            l.setBlockAndUpdate(pos, block(block.replace("_full", "")).defaultBlockState());
            add(p, COST);
            word(p, "+40", ORANGE);
            if (block.equals("warm_stone_full")) Hooks.signal(p, NS + "stone_taken");
            Fx.sound(l, pos.getCenter(), Sounds.get("sfx.fire"), .7f, 1.2f);
        } else if (heat(p) >= NEED) {
            add(p, -COST);
            fill(p, l, pos);
        } else if (block.equals("chamber_gauge")) read(l, pos, chamber(p, pos));
        else word(p, "NEEDS 50 HEAT", ICE);
        return true;
    }

    private static void fill(ServerPlayer p, ServerLevel l, BlockPos pos) {
        Vec3 at = pos.getCenter();
        puff(l, ParticleTypes.FLAME, at, 16, .4);
        Fx.sound(l, at, Sounds.get("sfx.lamp"), 1, .9f);
        switch (name(l.getBlockState(pos))) {
            case "engine_cup" -> BuriedSunExtra.start(p, l);
            case "warm_stone" -> l.setBlockAndUpdate(pos, block("warm_stone_full").defaultBlockState());
            case "heat_socket" -> {
                l.setBlockAndUpdate(pos, block("heat_socket_full").defaultBlockState());
                Sched.in(400, () -> {
                    if (l.isLoaded(pos) && is(l.getBlockState(pos), "heat_socket_full")) l.setBlockAndUpdate(pos, block("heat_socket").defaultBlockState());
                });
                if (near(p, "lift_engine", 9)) Hooks.signal(p, NS + "lift_started");
                socketFight(p, l, at);
            }
            case "pilot_light" -> {
                // Whoever came hot enough needs no stone.
                Hooks.signal(p, NS + "stone_taken");
                Hooks.signal(p, NS + "pilot_lit");
                Fx.popup(l, at.add(0, 1, 0), "WOOMPH", ORANGE, 1.4f);
                Fx.sphere(l, ParticleTypes.FLAME, at, 2, 40);
            }
            case "chamber_gauge" -> {
                int c = chamber(p, pos);
                if (c >= 0) CHAMBER[c] = Math.min(100, CHAMBER[c] + 60);
                read(l, pos, c);
            }
            case "proving_target" -> {
                Map<String, Long> t = times(p);
                if (now(p) - t.getOrDefault("proof", -9999L) > 1200) {
                    t.put("proof", now(p));
                    t.put("proofs", 0L);
                }
                long n = t.merge("proofs", 1L, Long::sum);
                Fx.popup(l, at.add(0, 1.5, 0), n < 3 ? n + " OF 3" : "IT HOLDS!", n < 3 ? GOLD : ORANGE, 1.3f);
                if (n >= 3) {
                    t.remove("proof");
                    Hooks.signal(p, NS + "proof_held");
                }
            }
            default -> {}
        }
    }

    /** Sockets are the players' second weapon in four fights. */
    private static void socketFight(ServerPlayer p, ServerLevel l, Vec3 at) {
        for (WkMob m : l.getEntitiesOfClass(WkMob.class, AABB.ofSize(at, 76, 24, 76), LivingEntity::isAlive)) {
            String say = switch (m.contentId().replace(NS, "")) {
                case "molten_behemoth" -> "CRACK!";
                case "sunkeeper" -> "A COLLAR FALLS";
                case "king_upstairs" -> "DRIP";
                case "shut_off_man" -> "WHO TURNED THAT ON";
                case "old_forty" -> "BACKFIRE!";
                default -> null;
            };
            if (say == null || m.getTarget() == null) continue;
            Fx.line(l, ParticleTypes.CLOUD, at, m.position().add(0, m.getBbHeight() / 2, 0), .8);
            m.hurt(l.damageSources().indirectMagic(p, p), (float) Balance.weapon(2) * 5);
            m.stagger(90);
            Fx.popup(l, m.position().add(0, m.getBbHeight() + .5, 0), say, ICE, 1.5f);
            Fx.sound(l, m.position(), Sounds.get("sfx.steam"), 1.4f, .7f);
        }
    }

    private static void thaw(ServerPlayer p, WkMob king, ServerLevel l) {
        long n = times(p).merge("thaw", 1L, Long::sum);
        Fx.popup(l, king.position().add(0, 3.4, 0), n < 3 ? "HIS HANDS THAW, " + n + " OF 3" : "LET GO", GOLD, 1.3f);
        if (n < 3) return;
        times(p).remove("thaw");
        Facts.set(p.server, NS + "king", "released");
        king.finish(p);
    }

    /** Three knocks out, three knocks back, and then the question. */
    private static void knock(ServerPlayer p, ServerLevel l) {
        BlockPos reach = WorldSystem.find(p.server, NS + "the_reach");
        Sched.repeat(3, 9, i -> knockOnce(l, reach, "KNOCK", ORANGE, 1));
        Sched.in(50, () -> Sched.repeat(3, 9, i -> knockOnce(l, reach, "knock", GOLD, .6f)));
        Hooks.signal(p, NS + "egg_knocked");
        Sched.in(100, () -> {
            if (!p.hasDisconnected() && quest(p, "the_lamp").equals("step:decide")) Hooks.run(p, List.of("vote:" + NS + "egg"));
        });
    }

    private static void knockOnce(ServerLevel l, BlockPos at, String word, int color, float pitch) {
        Fx.sound(l, at.getCenter(), Sounds.get("sfx.knock"), 1.5f, pitch);
        Fx.popup(l, at.getCenter().add(l.random.nextGaussian(), 1.5 + l.random.nextFloat(), l.random.nextGaussian()), word, color, 1.2f);
        Fx.shake(l, at.getCenter(), 20, .3f, 4);
    }

    private static boolean sip(ServerPlayer p, ItemStack flask, float d, String word, int color) {
        Item item = flask.getItem();
        if (!here(p) || p.getCooldowns().isOnCooldown(item)) return here(p);
        p.getCooldowns().addCooldown(item, 400);
        add(p, d);
        word(p, word, color);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.pop"), 1, .8f);
        return true;
    }

    // --- machines -----------------------------------------------------------------------------------------------------

    /** The next panel in the same column is the next stop. */
    private static boolean lift(ServerPlayer p, ServerLevel l, BlockPos pos, int dir) {
        String in = place(p, l), need = in.equals("stoke") ? "lift" : in.equals("sunkeepers_temple") ? "pump" : "";
        if (!need.isEmpty() && !fact(p, need).equals("running")) {
            word(p, need.equals("lift") ? "COLD. IT WANTS HEAT." : "NO PRESSURE. THE PUMP IS OFF.", ICE);
            Fx.sound(l, p.position(), Sounds.get("sfx.deny"), .7f, 1);
            return true;
        }
        Block panel = l.getBlockState(pos).getBlock();
        for (int d = 4; d < 130; d++) {
            BlockPos to = pos.above(d * dir);
            if (l.isOutsideBuildHeight(to)) break;
            if (!l.getBlockState(to).is(panel)) continue;
            int dy = d * dir;
            Fx.flash(p, 0xFF1E1A1D, 14);
            Fx.sound(l, p.position(), Sounds.get("sfx.rumble"), .8f, 1.2f);
            Sched.in(6, () -> {
                if (p.hasDisconnected() || p.level() != l) return;
                p.teleportTo(p.getX(), p.getY() + dy, p.getZ());
                p.resetFallDistance();
                Fx.sound(l, p.position(), Sounds.get("sfx.bell_small"), 1, 1);
                if (!in.equals("stoke")) return;
                int below = BuriedSunExtra.hub(p.server).getY() - p.blockPosition().getY() + 1, street = Math.floorDiv(below - 14, 14);
                word(p, below < 0 ? "THE LANDING" : street >= 0 && street < 6 ? STREETS[street] + " STREET" : "THE SUMP", GOLD);
            });
            return true;
        }
        word(p, "THIS IS AS FAR AS IT GOES", GOLD);
        return true;
    }

    private static boolean fitValve(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack stack) {
        if (!on(p, "cold_line", "fit") || StorySystem.count(p, NS + "relief_valve") < 1) {
            word(p, "IT HISSES AT YOU", ICE);
            if (!quest(p, "cold_line").equals("done")) p.displayClientMessage(Component.literal("It needs a Relief Valve: 3 Embersteel Ingots and 1 Slag Shard"), true);
            return true;
        }
        StorySystem.take(p, NS + "relief_valve", 1);
        Fx.popup(l, pos.getCenter().add(0, 1.5, 0), "CLUNK", GOLD, 1.5f);
        Fx.sound(l, pos.getCenter(), Sounds.get("sfx.clang"), 1, .8f);
        Sched.repeat(6, 16, i -> knockOnce(l, pos, i % 2 == 0 ? "ba" : "DUM", ORANGE, i % 2 == 0 ? .5f : .4f));
        Hooks.signal(p, NS + "valve_fitted");
        return true;
    }

    private static boolean mirror(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack stack) {
        String quest = quest(p, "just_before_noon");
        if (!quest.startsWith("step:") || quest.equals("step:nan")) {
            word(p, quest.equals("new") ? "NAN, SIXTH STREET, MISSES THE LIGHT" : "A LITTLE TARNISHED", GOLD);
            return true;
        }
        for (String m : List.of("mirror_1", "mirror_2", "mirror_3", "mirror_4")) {
            BlockPos at = WorldSystem.find(p.server, NS + m);
            if (at == null || at.distSqr(pos) > 36) continue;
            // Also for one that was turned in a save from before each mirror had its own step.
            Hooks.signal(p, NS + m);
            if (!fact(p, m).equals(Facts.UNKNOWN)) continue;
            Facts.set(p.server, NS + m, "turned");
            Fx.line(l, ParticleTypes.END_ROD, pos.getCenter(), pos.getCenter().add(0, -66, 0), 1.5);
            Fx.popup(l, pos.getCenter().add(0, 1, 0), "SQUEAK", GOLD, 1.2f);
            Fx.sound(l, pos.getCenter(), Sounds.get("sfx.creak"), 1, 1.3f);
            Hooks.signal(p, NS + "mirror_turned");
            return true;
        }
        word(p, "THIS ONE IS DONE", GOLD);
        return true;
    }

    /** 0 to 2, or -1 when the dial belongs to no chamber. */
    private static int chamber(ServerPlayer p, BlockPos pos) {
        for (int i = 0; i < 3; i++) {
            BlockPos at = WorldSystem.find(p.server, NS + "chamber_" + (i + 1));
            if (at != null && at.distSqr(pos) < 20) return i;
        }
        return -1;
    }

    private static void read(ServerLevel l, BlockPos pos, int c) {
        if (c < 0) return;
        int shown = CHAMBER[c] < 15 ? 0x888888 : CHAMBER[c] <= 40 ? TINTS[0] : CHAMBER[c] <= 70 ? TINTS[1] : TINTS[2];
        Fx.popup(l, pos.getCenter().add(0, 1.6, 0), Math.round(CHAMBER[c]) + (CHAMBER[c] >= FROM[c] && CHAMBER[c] <= TO[c] ? " OK" : ", WANTS " + WANT[c]), shown);
    }

    private static void chambers(ServerPlayer p, ServerLevel l) {
        // One player drives the clock, so two in the hall do not cool it twice as fast.
        if (!place(p, l).equals("first_furnace") || l.players().stream().filter(o -> place(o, l).equals("first_furnace")).findFirst().orElse(p) != p) return;
        boolean all = true;
        for (int i = 0; i < 3; i++) {
            CHAMBER[i] = Math.max(0, CHAMBER[i] - COOLS[i]);
            all &= CHAMBER[i] >= FROM[i] && CHAMBER[i] <= TO[i];
            BlockPos at = WorldSystem.find(p.server, NS + "chamber_" + (i + 1));
            if (at != null && CHAMBER[i] > 0 && p.tickCount % 40 == 0) read(l, at.above(), i);
        }
        if (!all || !on(p, "three_fires", "light")) return;
        Arrays.fill(CHAMBER, 0);
        Fx.popup(l, p.position().add(0, 3, 0), "IT LIGHTS", ORANGE, 2);
        Fx.sphere(l, ParticleTypes.FLAME, p.position().add(0, 2, 0), 6, 160);
        Fx.sound(l, p.position(), Sounds.get("sfx.burst"), 1.5f, .8f);
        l.players().stream().filter(o -> place(o, l).equals("first_furnace")).forEach(o -> Hooks.signal(o, NS + "chambers_right"));
    }

    private static void breath(ServerPlayer p, ServerLevel l) {
        if (!on(p, "one_breath", "climb")) return;
        if (near(p, "stair_foot", 6)) {
            if (times(p).put("breath", now(p)) == null) word(p, "ONE BREATH. GO!", ICE);
        } else if (near(p, "stair_top", 6) && times(p).remove("breath") != null) {
            word(p, "BREATHE", GOLD);
            Hooks.signal(p, NS + "one_breath");
        }
    }

    // --- the big ones -------------------------------------------------------------------------------------------------

    /** The Sunkeeper's floor. Each ring glows for a second and a half before it burns, from the middle outwards or back. */
    private static boolean rings(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel l = (ServerLevel) mob.level();
        WorldSystem.Site temple = WorldSystem.siteAt(l, mob.blockPosition(), 0);
        BlockPos c = temple == null || !temple.id().equals(NS + "sunkeepers_temple") ? mob.blockPosition() : temple.center();
        int y = target != null && target.onGround() ? target.getOnPos().getY() : floor(l, mob.blockPosition());
        int part = tick / 30, in = tick % 30;
        if (tick == 0) hint(mob, "The glowing ring burns next. Where it has just burned is safe.");
        boolean back = mob.getId() % 2 == 0 ^ mob.phase() == 1;
        if (part > 0 && in == 0) burn(mob, attack, l, c, y, back ? 4 - part : part - 1);
        if (part == 4) return true;
        if (in == 0) {
            int k = back ? 3 - part : part;
            paint(l, c, y, k, true);
            Sched.in(38, () -> paint(l, c, y, k, false));
            Fx.sound(l, c.getCenter(), Sounds.get("sfx.warn"), 1.2f, .8f + part * .1f);
        }
        return false;
    }

    /** Said to everybody in the fight, not more than every two minutes. */
    static void hint(WkMob mob, String text) {
        for (ServerPlayer p : ((ServerLevel) mob.level()).players()) if (p.distanceTo(mob) < 60 && ready(p, text, 2400)) p.displayClientMessage(Component.literal(text), true);
    }

    private static int floor(ServerLevel l, BlockPos at) {
        BlockPos.MutableBlockPos b = at.mutable();
        for (int i = 0; i < 12 && l.getBlockState(b).isAir(); i++) b.move(0, -1, 0);
        return b.getY();
    }

    private static boolean inRing(Vec3 at, BlockPos c, int k) {
        double d = Math.hypot(at.x - c.getX() - .5, at.z - c.getZ() - .5);
        return d >= k * 9 && d < k * 9 + 9;
    }

    /** Only the players' screens change, so nothing can be left behind. */
    private static void paint(ServerLevel l, BlockPos c, int y, int k, boolean hot) {
        BlockState glow = block("sun_tile_hot").defaultBlockState();
        List<ServerPlayer> near = l.players().stream().filter(p -> p.blockPosition().closerThan(c, 60)).toList();
        for (int x = -36; x <= 36; x++) for (int z = -36; z <= 36; z++) {
            BlockPos b = new BlockPos(c.getX() + x, y, c.getZ() + z);
            if ((x + z & 1) != 0 || !inRing(b.getCenter(), c, k)) continue;
            BlockState real = l.getBlockState(b);
            if (!real.isAir()) near.forEach(p -> p.connection.send(new ClientboundBlockUpdatePacket(b, hot ? glow : real)));
        }
    }

    private static void burn(WkMob mob, JsonObject attack, ServerLevel l, BlockPos c, int y, int k) {
        for (int i = 0; i < 3; i++) Fx.ring(l, ParticleTypes.FLAME, new Vec3(c.getX() + .5, y + 1.2, c.getZ() + .5), k * 9 + 2 + i * 3, 24 + k * 14);
        Fx.sound(l, c.getCenter(), Sounds.get("sfx.fire"), 1.5f, .7f);
        for (ServerPlayer p : l.players()) if (inRing(p.position(), c, k) && Math.abs(p.getY() - y - 1) < 1.3 && mob.mayHit(p)) {
            mob.strike(p, Content.num(attack, "power", 1));
            add(p, 20);
        }
    }

    /** Three beats. Each is a ring of heat to jump over, or to walk into on purpose. */
    private static boolean heartbeat(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel l = (ServerLevel) mob.level();
        int r = tick % 36;
        Vec3 at = mob.position();
        if (tick == 0) hint(mob, "Jump over the rings.");
        if (r == 0) {
            Fx.popup(l, at.add(0, mob.getBbHeight() + 1, 0), "BA-DUM", GOLD, 1.6f);
            Fx.sound(l, at, Sounds.get("sfx.rumble"), 1.5f, .6f);
            Fx.shake(l, at, 34, .7f, 6);
        }
        if (r % 2 == 0) Fx.ring(l, ParticleTypes.FLAME, at.add(0, .3, 0), 3 + r * .75, 20 + r * 2);
        for (ServerPlayer p : l.players()) {
            double d = Math.hypot(p.getX() - at.x, p.getZ() - at.z);
            if (Math.abs(d - 3 - r * .75) < .8 && Math.abs(p.getY() - at.y) < 1 && p.onGround() && mob.mayHit(p) && ready(p, "beat", 14)) {
                mob.strike(p, Content.num(attack, "power", .6));
                add(p, 15);
            }
        }
        return tick >= 36 * 3 - 1;
    }

    /** The wind from the door. Whoever has something solid between themselves and it stays where they are. */
    private static boolean draught(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel l = (ServerLevel) mob.level();
        BlockPos door = WorldSystem.find(l.getServer(), NS + "shut_door_p"), out = WorldSystem.find(l.getServer(), NS + "stair_top");
        Vec3 dir = door != null && out != null && mob.blockPosition().closerThan(door, 80) ? out.getCenter().subtract(door.getCenter()).multiply(1, 0, 1).normalize() : mob.getLookAngle().multiply(1, 0, 1).normalize();
        if (tick == 0) {
            Fx.sound(l, mob.position(), Sounds.get("sfx.whistle"), 2, .6f);
            hint(mob, "The wind comes from the door. Get something solid in between.");
        }
        for (ServerPlayer p : l.players()) {
            if (!p.blockPosition().closerThan(mob.blockPosition(), 70) || !mob.mayHit(p)) continue;
            boolean cover = false;
            for (int i = 1; i <= 4; i++) {
                BlockPos b = BlockPos.containing(p.getEyePosition().subtract(dir.scale(i)).subtract(0, .5, 0));
                cover |= l.getBlockState(b).isSolidRender(l, b);
            }
            l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, p.getX() - dir.x * 4, p.getY() + 1.5, p.getZ() - dir.z * 4, 14, 3, 1.5, 3, .02);
            if (cover) continue;
            Fx.push(p, dir.scale(.11));
            if (tick % 6 == 0) add(p, -2);
            // The first second only pushes: time to get behind something.
            if (tick % 20 == 10 && tick > 20) mob.strike(p, Content.num(attack, "power", .7) * .5);
        }
        return tick >= 64;
    }

    // --- what one can wear --------------------------------------------------------------------------------------------

    private static void gear() {
        Hooks.effect(NS + "relief", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (!here(p) || p.tickCount % 10 != 0 || heat(p) > 2 && heat(p) < 98 || !ready(p, "relief", 1200)) return;
                set(p, 50);
                blast(p, p.serverLevel());
                show(p);
            }
        });
        Hooks.effect(NS + "cuff", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.isCrouching() && p.tickCount % 20 == 0) p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(18), e -> e != p && Hooks.mayHurt(p, e)).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false)));
            }
        });
        Hooks.effect(NS + "seal", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 10 == 0 && p.position().distanceToSqr(p.xOld, p.yOld, p.zOld) < .001) times(p).put("still", now(p));
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                if (now(p) - times(p).getOrDefault("still", -99L) > 15) return damage;
                Sched.in(1, () -> Fx.launch(p, Vec3.ZERO));
                return damage * .75f;
            }
        });
        Hooks.effect(NS + "bell", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 5 != 0 || p.getHealth() > p.getMaxHealth() * .3f || !p.isAlive() || !ready(p, "bell", 1200)) return;
                ServerLevel l = p.serverLevel();
                l.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(10), m -> Hooks.mayHurt(p, m)).forEach(m -> m.stagger(60));
                Fx.popup(l, p.position().add(0, 2.4, 0), "HUSH", GOLD, 1.6f);
                Fx.sound(l, p.position(), Sounds.get("sfx.bell"), 1, .8f);
            }
        });
        Hooks.effect(NS + "coat", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                times(p).put("coat", now(p));
                if (p.getTicksFrozen() > 0) p.setTicksFrozen(Math.max(0, p.getTicksFrozen() - 1));
            }
        });
    }

    private static void ending(ServerPlayer p, String how) {
        ServerLevel l = p.serverLevel();
        BlockPos reach = WorldSystem.find(p.server, NS + "the_reach");
        Vec3 at = reach == null ? p.position() : reach.getCenter();
        Keeper.of(p).flag("ability_vent", true);
        Keeper.of(p).sync();
        if (how.equals("free")) {
            Fx.flash(p, 0xFFFFF4D0, 50);
            Fx.shake(l, at, 160, 2.5f, 60);
            Fx.sound(l, at, Sounds.get("sfx.shatter"), 3, .5f);
            Sched.repeat(30, 4, i -> l.sendParticles(p, ParticleTypes.END_ROD, true, at.x, at.y + i * 3.4, at.z, 40, 3, 2, 3, .05));
        } else {
            Fx.flash(p, how.equals("keep") ? 0x90FFC24A : 0x901E1A1D, 40);
            Fx.shake(l, at, 160, 1, 40);
            Fx.sound(l, at, Sounds.get(how.equals("keep") ? "sfx.bell" : "sfx.rumble"), 3, .6f);
        }
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("buried_sun", path);
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    static boolean own(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("buried_sun");
    }

    static String name(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
    }

    static boolean is(BlockState s, String path) {
        return own(s) && name(s).equals(path);
    }

    static String fact(ServerPlayer p, String key) {
        return Facts.get(p.server, NS + key);
    }

    static String quest(ServerPlayer p, String id) {
        return Facts.questState.apply(p, NS + id);
    }

    /** Several steps of a quest can be open at once. */
    static boolean on(ServerPlayer p, String quest, String step) {
        return List.of(quest(p, quest).split("\\|")).contains("step:" + step);
    }

    /** A note with pictures, once for each player, at the moment it first matters. */
    private static void teach(ServerPlayer p, String id, String title, String text, String... pictures) {
        var mine = Keeper.of(p).sub("buried_sun");
        if (mine.getBoolean("told_" + id)) return;
        mine.putBoolean("told_" + id, true);
        StorySystem.toast(p, "how", title, text, Arrays.stream(pictures).map(i -> NS + i).toList());
    }

    /** Whoever has the drawing, in the bag or in the journal, knows the family at the forge. The metal comes with it once. */
    static void blueprint(ServerPlayer p) {
        var mine = Keeper.of(p).sub("buried_sun");
        if (mine.getBoolean("blueprint") || !p.isAlive() || StorySystem.count(p, NS + "greatsword_blueprint") < 1) return;
        mine.putBoolean("blueprint", true);
        Keeper.of(p).flag("recipe:" + NS + "solheart", true);
        Keeper.of(p).sync();
        Hooks.run(p, List.of("give:" + NS + "embersteel*8"));
        teach(p, "blueprint", "SOLHEART GREATSWORD", "The forge can now make it. You need 2 Solar Cores, 8 Embersteel and 1 Living Flame.\nThe 8 Embersteel lay beside the blueprint, you have them now.", "solheart_greatsword", "embersteel");
    }

    static boolean near(ServerPlayer p, String point, double r) {
        BlockPos at = WorldSystem.find(p.server, NS + point);
        return at != null && here(p) && at.closerThan(p.blockPosition(), r);
    }

    static Map<String, Long> times(ServerPlayer p) {
        return TIMES.computeIfAbsent(p.getUUID(), u -> new HashMap<>());
    }

    static long now(ServerPlayer p) {
        return p.server.getTickCount();
    }

    /** True at most once in so many ticks. */
    static boolean ready(ServerPlayer p, String key, int ticks) {
        Long last = times(p).get("cd_" + key);
        if (last != null && now(p) - last < ticks) return false;
        times(p).put("cd_" + key, now(p));
        return true;
    }

    private static void effect(ServerPlayer p, net.minecraft.core.Holder<MobEffect> e, int ticks, int amp) {
        p.addEffect(new MobEffectInstance(e, ticks, amp, true, false, false));
    }

    static void word(ServerPlayer p, String text, int color) {
        Fx.popup(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(1.6)).add(0, .5, 0), text, color, .9f);
    }

    static void puff(ServerLevel l, ParticleOptions what, Vec3 at, int n, double spread) {
        l.sendParticles(what, at.x, at.y, at.z, n, spread, spread, spread, .03);
    }
}
