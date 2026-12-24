package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.world.WorldSystem.Site;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Yonder and her night drive, the Hundred-Leg Stakes, what lives on the steppe, and the Follower's worse habits.
 * Yonder stands at one of three sites. She is a building there; the drive happens on her deck while the land rushes past, then the deck is the one at the next site.
 */
public final class LastMigrationExtra {
    private static final String NS = "last_migration", P = NS + ":";
    private static final List<String> STOPS = List.of("yonder", "yonder_lake", "yonder_shelf");
    private static final int BX = 88, BY = 2, BZ = 38, DECK = 68, DUST = 0xC79452, RED = 0xC0392B, LAMP = 0xF2C14E;
    private static final int[][] LASH = {{62, 20}, {94, 20}, {62, 56}, {94, 57}};
    private static final TicketType<ChunkPos> TICKET = TicketType.create("last_migration_yonder", Comparator.comparingLong(ChunkPos::toLong), 200);

    private LastMigrationExtra() {}

    static void init() {
        Hooks.use(P + "hoist", (p, level, pos, stack) -> {
            if (pos == null) return true;
            Site s = WorldSystem.siteAt(level, pos, 2);
            if (s == null || !STOPS.contains(s.id().replace(P, ""))) {
                Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1, 0), "NOBODY PULLS", 0xEDE6D3, 1);
                return true;
            }
            boolean up = local(s, Vec3.atCenterOf(pos)).y < 20;
            Fx.sound(level, p.position(), Sounds.get("sfx.creak"), 1, .8f);
            put(p, s, up ? new Vec3(61, DECK, 57) : new Vec3(60, 3, 68), p.getYRot());
            Fx.popup(level, p.position().add(0, 2.4, 0), up ? "UP!" : "DOWN!", LAMP, 1.2f);
            return true;
        });
        Hooks.use(P + "derby", (p, level, pos, stack) -> {
            bell(p, level, pos);
            return true;
        });
        Hooks.use(P + "pitch", (p, level, pos, stack) -> {
            if (!p.getCooldowns().isOnCooldown(stack.getItem())) pitch(p, level, stack);
            return true;
        });
        Hooks.use(P + "unpitch", (p, level, pos, stack) -> {
            if (pos != null) unpitch(p, level, pos);
            return true;
        });
        Hooks.use(P + "bedroll", (p, level, pos, stack) -> {
            Item roll = LastMigration.block("bedroll").asItem();
            boolean calm = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(12), m -> m.getTarget() == p).isEmpty();
            String say = !calm ? "Not while somebody wants to eat you." : p.getCooldowns().isOnCooldown(roll) ? "You have only just got up." : "Five minutes. Nobody will count.";
            p.displayClientMessage(Component.literal(say), true);
            if (!calm || p.getCooldowns().isOnCooldown(roll)) return true;
            p.getCooldowns().addCooldown(roll, 2400);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 0));
            Fx.sound(level, p.position(), Sounds.get("sfx.hit_soft"), 1, .8f);
            return true;
        });
        Hooks.attack(P + "swallow", LastMigrationExtra::swallow);
        Hooks.onSignal((p, id, n) -> {
            if (!id.startsWith(P)) return;
            String what = id.substring(P.length());
            switch (what) {
                case "start_drive" -> start(p);
                case "to_yonder" -> {
                    Site s = here(p.server);
                    if (s != null) put(p, s, new Vec3(61, DECK, 57), 0);
                }
                case "to_line" -> LastMigration.toLine(p);
                case "race_ride" -> {
                    RIDERS.add(p.getUUID());
                    tell(p, race == null ? "You are in the race. Ring the bell beside Bettany." : "You are in the next race. Ring the bell when this one is over.");
                }
                default -> {
                    if (what.startsWith("bet_")) bet(p, what.substring(4));
                }
            }
        });
        UseEntityCallback.EVENT.register((player, world, hand, e, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !NS.equals(Worldkeepers.ns(world)) || !(e instanceof WkMob m) || !m.id().equals(P + "hurrybeast")) return InteractionResult.PASS;
            // The player's own game does not know the herd. Only its beasts have no mind of their own, and that is sent along.
            if (!(player instanceof ServerPlayer p)) return m.isNoAi() ? InteractionResult.SUCCESS : InteractionResult.PASS;
            if (!HERD.contains(m)) return InteractionResult.PASS;
            if (hit == null || p.isPassenger() || m.isVehicle()) return InteractionResult.SUCCESS;
            m.seat(HURRY);
            p.startRiding(m, true);
            Fx.popup(p.serverLevel(), m.position().add(0, 3.4, 0), "HOLD ON!", LAMP, 1.6f);
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(LastMigrationExtra::tick);
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> catchUp(h.player));
        // The hook on the rope looks once per tick. A server that hangs would let somebody hit the ground first.
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) ->
                drive == null || !source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || !drive.riders.contains(e.getUUID()));
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            // The server stopped in the middle of a night: she is still where she was.
            if (get(s, "drive").equals("on")) WorldSystem.put(s, P + STOPS.get((at(s) + 1) % 3), P + "yonder_rest");
            if (get(s, "homeward").equals("on")) WorldSystem.put(s, P + STOPS.getFirst(), P + "yonder_rest");
            // Older worlds have Sib inside the tower of the Short Bridge.
            BlockPos camp = WorldSystem.find(s, P + "sib_camp");
            net.minecraft.core.GlobalPos sib = MobSystem.home(s, P + "sib");
            if (camp != null && sib != null && !sib.pos().equals(camp)) MobSystem.place(s, P + "sib", P + "sib_camp");
            for (String f : List.of("homeward", "drive", "race", "storm", "hunt")) if (!get(s, f).equals(Facts.UNKNOWN)) set(s, f, "off");
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            drive = home = null;
            alone = 0;
            race = null;
            HERD.clear();
            herdFor = null;
            ghost = null;
            giant = null;
            storm = 0;
            RIDERS.clear();
            BETS.clear();
            TIES.removeAllPlayers();
            OUTDOORS.clear();
            INSIDE.clear();
            nextHerd = 3600;
            nextStorm = 9000;
            nextGhost = 2400;
            foot = 0;
        });
    }

    // --- helpers ------------------------------------------------------------------------------------------------------

    static String get(MinecraftServer s, String fact) {
        return Facts.get(s, P + fact);
    }

    private static void set(MinecraftServer s, String fact, String value) {
        if (!get(s, fact).equals(value)) Facts.set(s, P + fact, value);
    }

    /** A creature that only plays a part: no mind of its own, gone after a restart. */
    static WkMob puppet(ServerLevel level, String id, Vec3 at, Vec3 dir) {
        WkMob m = MobSystem.spawn(level, id, BlockPos.containing(at));
        if (m == null) return null;
        LastMigration.LIVE.add(m.getUUID());
        m.addTag("lm_line");
        m.setNoAi(true);
        m.noPhysics = true;
        m.setInvulnerable(true);
        m.setPersistenceRequired();
        move(m, at, dir);
        return m;
    }

    static void move(WkMob m, Vec3 to, Vec3 dir) {
        m.setPos(to.x, to.y, to.z);
        float yaw = Mth.rotLerp(.3f, m.getYRot(), (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        m.setYRot(yaw);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
    }

    static void vanish(WkMob m) {
        if (m == null || m.isRemoved()) return;
        m.ejectPassengers();
        ((ServerLevel) m.level()).sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + m.getBbHeight() / 2, m.getZ(), 16, m.getBbWidth() / 2, m.getBbHeight() / 3, m.getBbWidth() / 2, .02);
        LastMigration.LIVE.remove(m.getUUID());
        m.discard();
    }

    /** The ground near this height, or null if there is none within reach or the chunk is not there. */
    static Vec3 floor(ServerLevel level, Vec3 at, double reach) {
        BlockPos b = BlockPos.containing(at.x, at.y + reach, at.z);
        if (!level.isLoaded(b)) return null;
        for (int i = 0; i <= reach * 2 + 1; i++, b = b.below()) {
            if (!level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty() && level.getBlockState(b).getCollisionShape(level, b).isEmpty()) return new Vec3(at.x, b.getY(), at.z);
        }
        return null;
    }

    private static void title(Collection<ServerPlayer> to, String big, String small) {
        to.forEach(p -> Fx.title(p, Component.literal(big).withStyle(ChatFormatting.GOLD), Component.literal(small).withStyle(ChatFormatting.GRAY), 5, 34, 12));
    }

    private static void tell(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GOLD));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static void give(ServerPlayer p, String id, int n) {
        dev.worldkeepers.story.StorySystem.give(p, new ItemStack(item(id), n));
    }

    // --- Yonder's own coordinates: those of her building --------------------------------------------------------------

    private static Vec3 turn(Vec3 v, Rotation r) {
        return switch (r) {
            case NONE -> v;
            case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x);
            case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z);
            case COUNTERCLOCKWISE_90 -> new Vec3(v.z, v.y, -v.x);
        };
    }

    private static Rotation back(Rotation r) {
        return r == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : r == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : r;
    }

    public static Vec3 local(BlockPos center, Rotation r, Vec3 world) {
        Vec3 v = turn(world.subtract(center.getX() + .5, center.getY(), center.getZ() + .5), back(r));
        return new Vec3(v.x + BX, v.y + BY, v.z + BZ);
    }

    public static Vec3 world(BlockPos center, Rotation r, Vec3 local) {
        Vec3 v = turn(new Vec3(local.x - BX, local.y - BY, local.z - BZ), r);
        return new Vec3(center.getX() + .5 + v.x, center.getY() + v.y, center.getZ() + .5 + v.z);
    }

    private static Vec3 local(Site s, Vec3 world) {
        return local(s.center(), s.rotation(), world);
    }

    private static Vec3 world(Site s, double x, double y, double z) {
        return world(s.center(), s.rotation(), new Vec3(x, y, z));
    }

    private static Site stop(MinecraftServer s, int i) {
        return WorldSystem.site(s, P + STOPS.get(i));
    }

    private static int at(MinecraftServer s) {
        return Math.max(0, STOPS.indexOf(get(s, "yonder")));
    }

    static Site here(MinecraftServer s) {
        return stop(s, at(s));
    }

    private static void put(ServerPlayer p, Site s, Vec3 local, float yaw) {
        ServerLevel level = Worldkeepers.level(p.server, NS);
        if (level != null) WorldSystem.warp(p, level, BlockPos.containing(world(s, local.x, local.y + .05, local.z)));
    }

    private static boolean aboard(Site s, ServerPlayer p) {
        Vec3 q = local(s, p.position());
        return NS.equals(Worldkeepers.ns(p.level())) && q.x > 18 && q.x < 166 && Math.abs(q.z - BZ) < 34 && q.y > 56 && q.y < 130;
    }

    /** Whoever logged out on board after she walked on: the same spot on her deck, not the air where it was. */
    public static void catchUp(ServerPlayer p) {
        followChests(p);
        due(p);
        if (race == null || !BETS.containsKey(p.getUUID())) stakeBack(p);
        Site now = here(p.server);
        for (int i = 0; i < STOPS.size(); i++) {
            Site old = stop(p.server, i);
            if (now == null || old == null || i == at(p.server) || !aboard(old, p)) continue;
            Vec3 q = local(old, p.position()), to = world(now, q.x, q.y + .1, q.z);
            p.teleportTo(p.serverLevel(), to.x, to.y, to.z, p.getYRot(), p.getXRot());
            p.resetFallDistance();
            p.displayClientMessage(Component.literal("She walked on while you were away. You came along."), true);
            return;
        }
    }

    // --- the night drive ----------------------------------------------------------------------------------------------

    private static final int CAPTAIN = 1900, LONGEST = 5200;
    private static final Set<Integer> DUCK = Set.of(560, 1060, 1640), JUMP = Set.of(780, 1420);

    private static final class Thing {
        final List<Entity> parts = new ArrayList<>();
        final List<Vec3> off = new ArrayList<>();
        double x, z, y;
        boolean branch;
    }

    private static final class Drive {
        final int from, to;
        final Site old, next;
        final float[] tie = {100, 100, 100, 100};
        final boolean[] gone = new boolean[4];
        final Set<UUID> riders = new LinkedHashSet<>(), hit = new HashSet<>();
        final List<WkMob> raiders = new ArrayList<>();
        final List<Thing> things = new ArrayList<>();
        int t, wave, thrown, empty, ending = -1;
        WkMob nell, white;

        Drive(int from, Site old, int to, Site next) {
            this.from = from;
            this.old = old;
            this.to = to;
            this.next = next;
        }
    }

    private static final ServerBossEvent TIES = new ServerBossEvent(Component.literal("Lashings"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_20);
    private static Drive drive;

    private static void start(ServerPlayer p) {
        MinecraftServer s = p.server;
        ServerLevel level = Worldkeepers.level(s, NS);
        int from = at(s), to = (from + 1) % 3;
        Site old = stop(s, from), next = stop(s, to);
        if (drive != null || level == null || old == null || next == null) return;
        if (!aboard(old, p)) {
            put(p, old, new Vec3(110, DECK, 38), 0);
            p.displayClientMessage(Component.literal("She only goes with you on board."), true);
            return;
        }
        drive = new Drive(from, old, to, next);
        for (ServerPlayer q : level.players()) if (aboard(old, q)) drive.riders.add(q.getUUID());
        WorldSystem.put(s, next.id(), P + "yonder");
        set(s, "drive", "on");
        List<ServerPlayer> on = riders(level);
        title(on, "SHE GETS UP", "Four posts hold the town. Keep them tied");
        String how = "Four posts with red rope hold the town. Knock down whoever cuts at them. Stand beside a post to tie it again. Crouch when it says DUCK.";
        on.forEach(q -> {
            dev.worldkeepers.story.StorySystem.toast(q, "tip", "The night drive", how, List.of());
            tell(q, how + " The marker shows the post that needs you.");
        });
        Vec3 mid = world(old, 88, DECK, 38);
        Fx.sound(level, mid, Sounds.get("sfx.roar"), 6, .5f);
        Fx.shake(level, mid, 120, 1.6f, 90);
        on.forEach(q -> Fx.music(q, Sounds.get("music.boss_last_migration")));
    }

    private static List<ServerPlayer> riders(ServerLevel level) {
        return level.players().stream().filter(p -> drive.riders.contains(p.getUUID()) && !p.isSpectator()).toList();
    }

    private static void drive(MinecraftServer s, ServerLevel level) {
        Drive d = drive;
        d.t++;
        if (d.t % 60 == 1) for (Site at : List.of(d.old, d.next)) hold(level, at);
        for (ServerPlayer p : level.players()) if (d.t % 20 == 0 && aboard(d.old, p)) d.riders.add(p.getUUID());
        List<ServerPlayer> on = riders(level).stream().filter(LivingEntity::isAlive).toList();
        d.empty = on.isEmpty() ? d.empty + 1 : 0;
        if (d.empty > 200 || d.t > LONGEST + 1200) {
            for (ServerPlayer p : level.players()) if (d.riders.contains(p.getUUID())) tell(p, "Yonder has lain down again. Talk to Halla to start the night once more.");
            stopDrive(s, level, false);
            return;
        }
        for (ServerPlayer p : List.copyOf(TIES.getPlayers())) {
            if (p.level() == level) continue;
            TIES.removePlayer(p);
            d.riders.remove(p.getUUID());
            Fx.music(p, null);
        }
        if (on.isEmpty()) return;
        for (ServerPlayer p : on) {
            TIES.addPlayer(p);
            Vec3 q = local(d.old, p.position());
            if (q.y > 58 && q.x > 16 && q.x < 168 && Math.abs(q.z - BZ) < 36) continue;
            put(p, d.old, new Vec3(98, DECK, 38), 0);
            p.resetFallDistance();
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40));
            p.displayClientMessage(Component.literal("A hook on a rope takes you by the collar."), true);
        }
        Vec3 mid = world(d.old, 88, DECK, 38), fore = world(d.old, 89, DECK, 38).subtract(mid);
        if (d.t % 16 == 0) {
            Fx.sound(level, world(d.old, 60 + d.t % 64, 60, d.t % 32 == 0 ? 10 : 66), Sounds.get("sfx.step_beast"), 2.4f, .6f);
            Fx.shake(level, mid, 110, d.t % 32 == 0 ? .3f : .2f, 6);
        }
        for (ServerPlayer p : on) level.sendParticles(p, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, p.getX() + fore.x * 14, p.getY() + 3, p.getZ() + fore.z * 14, 0, -fore.x * 9, 0, -fore.z * 9, .09);
        scenery(level, d, on);
        if (d.ending >= 0) {
            ending(s, level, on);
            return;
        }
        // raiders come in waves, never more than a deck can hold
        d.raiders.removeIf(m -> {
            if (!m.isRemoved() && m.isAlive()) return false;
            d.thrown++;
            return true;
        });
        for (WkMob m : d.raiders) if (local(d.old, m.position()).y < 50) m.hurt(level.damageSources().fellOutOfWorld(), 1000);
        if (d.t < CAPTAIN - 80 && d.t % 270 == 130) wave(level, d, on);
        lashings(level, d, on);
        if (DUCK.contains(d.t)) {
            title(on, "DUCK!", "A branch as thick as a house. Crouch");
            on.forEach(p -> Fx.sound(level, p.position(), Sounds.get("sfx.warn_high"), 1.4f, 1));
            d.hit.clear();
            d.things.add(branch(level, d));
        }
        if (JUMP.contains(d.t)) {
            title(on, "HOLD ON", "She is going to jump");
            on.forEach(p -> Fx.sound(level, p.position(), Sounds.get("sfx.slide_up"), 1.4f, .7f));
            Sched.in(30, () -> {
                if (drive != d) return;
                Fx.sound(level, mid, Sounds.get("sfx.whoosh"), 5, .5f);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(mid, mid).inflate(70, 30, 70), e -> e instanceof ServerPlayer || d.raiders.contains(e))) {
                    Fx.launch(e, new Vec3(0, e instanceof ServerPlayer ? 1.05 : 1.25, 0));
                    if (e instanceof ServerPlayer p) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, false, false));
                }
            });
            Sched.in(76, () -> {
                if (drive != d) return;
                Fx.sound(level, mid, Sounds.get("sfx.slam"), 5, .5f);
                Fx.shake(level, mid, 120, 2.2f, 24);
            });
        }
        // the white behind the tail, a little closer every time somebody looks
        if (d.t == 1150) {
            d.white = puppet(level, P + "white_far", world(d.old, -58, 50, 38), fore);
            title(on, "", "Halla: \"Nobody look back. I said NOBODY look back.\"");
            Fx.sound(level, world(d.old, 10, DECK, 38), Sounds.get("sfx.horn"), 4, .5f);
        }
        if (d.white != null) {
            double x = -58 + Math.min(1, (d.t - 1150) / 700.) * 46;
            move(d.white, world(d.old, x, 50 + Math.sin(d.t * .07) * 1.5, 38 + Math.sin(d.t * .023) * 7), fore);
            if (d.t % 90 == 0) Fx.sound(level, d.white.position(), Sounds.get("voice.paper.idle"), 4, .5f);
        }
        if (d.t == CAPTAIN) {
            vanish(MobSystem.find(level, P + "loose_nell"));
            d.nell = MobSystem.spawn(level, P + "loose_nell", BlockPos.containing(world(d.old, 56, DECK, 38)));
            if (d.nell == null) d.ending = 0;
            else {
                LastMigration.LIVE.add(d.nell.getUUID());
                d.nell.addTag("lm_line");
                d.nell.home(d.nell.blockPosition());
                d.nell.begin(on.getFirst());
                title(on, "Nell Loose-Ends", "\"Evening! I have come about the knots.\"");
            }
        } else if (d.t > CAPTAIN && (d.nell == null || d.nell.isRemoved() || !d.nell.isAlive() || d.t > LONGEST)) {
            if (d.nell != null && d.nell.isAlive()) vanish(d.nell);
            d.ending = 0;
        }
        boolean lost = d.gone[0] && d.gone[1] && d.gone[2] && d.gone[3];
        if (lost) {
            title(on, "The last knot goes", "All four posts are gone. Talk to Halla to try again");
            stopDrive(s, level, false);
        }
    }

    private static void wave(ServerLevel level, Drive d, List<ServerPlayer> on) {
        d.wave++;
        int n = Math.min(on.size() + d.wave / 4, 4) - d.raiders.size(), side = d.wave % 2 == 0 ? 1 : -1;
        for (int i = 0; i < n; i++) {
            boolean kite = i > 0 && d.wave % 2 == 1;
            Vec3 at = kite ? world(d.old, 70 + i * 6, DECK + 13, 38 + side * 34) : world(d.old, 60 + (i * 7) % 32, DECK + .1, 38 + (i % 4 == 3 ? -side : side) * 22);
            WkMob m = MobSystem.spawn(level, P + (kite ? "kite_thief" : "strap_cutter"), BlockPos.containing(at));
            if (m == null) continue;
            m.setPersistenceRequired();
            int post = m.getId() & 3;
            m.home(BlockPos.containing(world(d.old, LASH[post][0], DECK, LASH[post][1])));
            LastMigration.LIVE.add(m.getUUID());
            m.addTag("lm_line");
            d.raiders.add(m);
            if (!kite) Fx.launch(m, world(d.old, 88, DECK, 38).subtract(at).multiply(1, 0, 1).normalize().scale(.4).add(0, .55, 0));
        }
        Vec3 rail = world(d.old, 78, DECK + 3, 38 + side * 24);
        Fx.popup(level, rail, side > 0 ? "CLIMBERS, STAIR SIDE!" : "CLIMBERS, FAR SIDE!", RED, 1.8f);
        Fx.sound(level, rail, Sounds.get("sfx.horn"), 3, 1.2f);
    }

    /** Cutters without a fight on their hands cut. Whoever stands by a post ties. */
    private static void lashings(ServerLevel level, Drive d, List<ServerPlayer> on) {
        float sum = 0;
        for (int i = 0; i < 4; i++) {
            Vec3 at = world(d.old, LASH[i][0], DECK, LASH[i][1]);
            boolean cut = false;
            for (int k = 0; k < d.raiders.size(); k++) {
                WkMob m = d.raiders.get(k);
                if (!m.id().endsWith("strap_cutter")) continue;
                double far = m.position().distanceTo(at);
                boolean busy = on.stream().anyMatch(p -> p.distanceTo(m) < 4.5);
                if ((m.getId() & 3) == i && !busy && far > 2.4 && d.t % 12 == 0 && !d.gone[i]) {
                    m.setTarget(null);
                    m.getNavigation().moveTo(at.x, at.y, at.z, 1.35);
                }
                if (far < 3.4 && !d.gone[i]) cut = true;
            }
            boolean tied = on.stream().anyMatch(p -> p.position().distanceTo(at) < 3.6);
            if (!d.gone[i]) {
                if (cut) d.tie[i] -= .32f;
                else if (tied) d.tie[i] = Math.min(100, d.tie[i] + .5f);
                if (cut && d.t % 14 == 0) {
                    Fx.popup(level, at.add(0, 2.6, 0), "SNIP", RED, 1.1f);
                    Fx.sound(level, at, Sounds.get("sfx.swing_light"), 2, 1.7f);
                }
                if (d.tie[i] <= 0) {
                    d.tie[i] = 0;
                    d.gone[i] = true;
                    Fx.popup(level, at.add(0, 3, 0), "TWANG!", RED, 2.6f);
                    Fx.sound(level, at, Sounds.get("sfx.string"), 4, .5f);
                    Fx.shake(level, at, 60, 2, 20);
                    title(on, "", "One post is lost, " + (4 - lost(d)) + " left. If all four go, the night starts again");
                    for (ServerPlayer p : on) if (p.position().distanceTo(at) < 14) Fx.launch(p, new Vec3(0, .9, 0));
                }
            }
            sum += d.tie[i];
            if (d.t % 10 == 0 && !d.gone[i]) Fx.popup(level, at.add(0, 2, 0), Math.round(d.tie[i]) + "%", d.tie[i] > 60 ? 0x9FC46A : d.tie[i] > 30 ? LAMP : RED, .8f);
        }
        TIES.setProgress(Math.clamp(sum / 400, 0, 1));
        TIES.setName(Component.literal(d.t > CAPTAIN ? "The four posts. Defeat Nell, then it is morning" : "The four posts. Nell comes in " + (CAPTAIN - d.t) / 20 + " s"));
    }

    /** For the marker: on her deck the post in danger, else Halla herself. On the ground the basket, and from far away Rolf, who gives a lift. */
    static net.minecraft.core.GlobalPos halla(ServerPlayer p) {
        Drive d = drive;
        Site at = here(p.server);
        if (d != null) {
            int worst = -1;
            for (int i = 0; i < 4; i++) if (!d.gone[i] && d.tie[i] < 95 && (worst < 0 || d.tie[i] < d.tie[worst])) worst = i;
            if (worst >= 0) return LastMigration.mark(p, world(d.old, LASH[worst][0], DECK, LASH[worst][1]));
            WkMob foe = d.nell != null && d.nell.isAlive() ? d.nell : d.raiders.isEmpty() ? null : d.raiders.getFirst();
            return foe == null ? null : LastMigration.mark(p, foe.position());
        }
        if (at == null || aboard(at, p)) return null;
        return foot(p) ? LastMigration.mark(p, world(at, 58, 3, 66)) : MobSystem.home(p.server, P + "rolf");
    }

    /** Near her, but not on her. */
    static boolean foot(ServerPlayer p) {
        Site at = here(p.server);
        return drive == null && at != null && NS.equals(Worldkeepers.ns(p.level())) && !aboard(at, p) && Math.hypot(p.getX() - at.center().getX(), p.getZ() - at.center().getZ()) < 110;
    }

    /** Back to the line: Halla sets down whoever is still on board. */
    static net.minecraft.core.GlobalPos down(ServerPlayer p) {
        Site at = here(p.server);
        return at != null && aboard(at, p) ? MobSystem.home(p.server, P + "halla") : null;
    }

    /** The drum beside Halla. True when it began the night. */
    static boolean drum(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Site at = here(p.server);
        if (drive != null || at == null || pos == null || !at.box().isInside(pos) || !LastMigration.step(p, "one_sentence", "drive")) return false;
        start(p);
        return true;
    }

    private static int lost(Drive d) {
        int n = 0;
        for (boolean g : d.gone) if (g) n++;
        return n;
    }

    // --- and back to the Heath, when nobody is looking ---

    private static final int PATIENCE = 12000;
    private static Drive home;
    private static int alone;

    /** Once a second. Ten minutes without company and she goes and stands where strangers arrive. */
    private static void homeward(MinecraftServer s, ServerLevel level, Site here) {
        Site first = stop(s, 0);
        if (first == null || drive != null || at(s) == 0) return;
        boolean near = level.players().stream().anyMatch(p -> p.distanceToSqr(Vec3.atCenterOf(here.center())) < 220 * 220 || p.distanceToSqr(Vec3.atCenterOf(first.center())) < 130 * 130);
        if (home == null) {
            alone = near ? 0 : alone + 20;
            if (alone < PATIENCE) return;
            home = new Drive(at(s), here, 0, first);
            WorldSystem.put(s, first.id(), P + "yonder");
            set(s, "homeward", "on");
        }
        Drive d = home;
        if (near) {
            home = null;
            alone = 0;
            WorldSystem.put(s, first.id(), P + "yonder_rest");
            set(s, "homeward", "off");
            return;
        }
        for (Site at : List.of(here, first)) hold(level, at);
        if (!ready(level, d)) return;
        home = null;
        alone = 0;
        moveChests(level, d);
        settle(s, level, d);
        set(s, "homeward", "off");
    }

    private static void hold(ServerLevel level, Site at) {
        for (int x = at.box().minX() >> 4; x <= at.box().maxX() >> 4; x += 4) for (int z = at.box().minZ() >> 4; z <= at.box().maxZ() >> 4; z += 4) level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(x, z), 4, new ChunkPos(x, z));
    }

    /** From now on she stands at the other end. */
    private static void settle(MinecraftServer s, ServerLevel level, Drive d) {
        set(s, "yonder", STOPS.get(d.to));
        MobSystem.place(level, P + "halla", BlockPos.containing(world(d.next, 124, DECK, 38)));
        MobSystem.place(level, P + "nan", BlockPos.containing(world(d.next, 64, DECK, 41)));
        WorldSystem.put(s, d.old.id(), P + "yonder_rest");
        s.getPlayerList().getPlayers().forEach(LastMigrationExtra::followChests);
    }

    // --- the land goes by ---

    private static Entity display(ServerLevel level, BlockState state, Vec3 at, float sx, float sy, float sz, float yaw) {
        Entity e = EntityType.BLOCK_DISPLAY.create(level);
        if (e == null) return null;
        CompoundTag t = new CompoundTag(), how = new CompoundTag();
        t.put("block_state", NbtUtils.writeBlockState(state));
        how.put("translation", floats(-sx / 2, 0, -sz / 2));
        how.put("scale", floats(sx, sy, sz));
        how.put("left_rotation", floats(0, 0, 0, 1));
        how.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", how);
        t.putInt("teleport_duration", 3);
        t.putFloat("view_range", 4);
        e.load(t);
        e.moveTo(at.x, at.y, at.z, yaw, 0);
        LastMigration.LIVE.add(e.getUUID());
        e.addTag("lm_line");
        level.addFreshEntity(e);
        return e;
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) l.add(FloatTag.valueOf(f));
        return l;
    }

    private static void part(ServerLevel level, Drive d, Thing t, BlockState state, double x, double y, double z, double sx, double sy, double sz) {
        Entity e = display(level, state, world(d.old, t.x + x, t.y + y, t.z + z), (float) sx, (float) sy, (float) sz, d.old.rotation() == Rotation.CLOCKWISE_90 || d.old.rotation() == Rotation.COUNTERCLOCKWISE_90 ? 90 : 0);
        if (e == null) return;
        t.parts.add(e);
        t.off.add(new Vec3(x, y, z));
    }

    private static Thing branch(ServerLevel level, Drive d) {
        Thing t = new Thing();
        t.x = 212;
        t.y = DECK + 1.35;
        t.z = 38;
        t.branch = true;
        part(level, d, t, Blocks.OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Z), 0, 0, 0, 3, 3, 74);
        for (int i = -3; i <= 3; i++) part(level, d, t, Blocks.OAK_LEAVES.defaultBlockState(), (i & 1) * 2 - 1, 1.2, i * 10 + 3, 5, 5, 7);
        return t;
    }

    private static void scenery(ServerLevel level, Drive d, List<ServerPlayer> on) {
        var r = level.random;
        if (d.t > 40 && d.t % 9 == 0 && d.ending < 60) {
            Thing t = new Thing();
            t.x = 176 + r.nextInt(10);
            t.z = 38 + (r.nextBoolean() ? 1 : -1) * (38 + r.nextInt(30));
            t.y = 26;
            int h = 30 + r.nextInt(34);
            switch (r.nextInt(5)) {
                case 0, 1 -> {
                    part(level, d, t, Blocks.OAK_LOG.defaultBlockState(), 0, 0, 0, 3.4, h, 3.4);
                    part(level, d, t, Blocks.DARK_OAK_LEAVES.defaultBlockState(), 0, h - 9, 0, 15, 9, 14);
                    part(level, d, t, Blocks.OAK_LEAVES.defaultBlockState(), 2, h - 2, 1, 9, 8, 10);
                }
                case 2, 3 -> {
                    part(level, d, t, LastMigration.block("shelf_rock").defaultBlockState(), 0, 0, 0, 11, h, 10);
                    part(level, d, t, LastMigration.block("shelf_rock").defaultBlockState(), 1, h - 5, 0, 17, 5, 15);
                }
                default -> {
                    part(level, d, t, Blocks.SPRUCE_LOG.defaultBlockState(), 0, 0, 0, 1.4, h + 12, 1.4);
                    part(level, d, t, LastMigration.block("kite_red").defaultBlockState(), -4, h + 4, 0, 8, 6, .4);
                    part(level, d, t, LastMigration.block("amber_lamp").defaultBlockState(), 0, h + 12, 0, 2, 2, 2);
                }
            }
            d.things.add(t);
        }
        if (d.t % 2 != 0) return;
        d.things.removeIf(t -> {
            double was = t.x;
            t.x -= t.branch ? 4.4 : 3.4;
            for (int i = 0; i < t.parts.size(); i++) {
                Vec3 o = t.off.get(i), at = world(d.old, t.x + o.x, t.y + o.y, t.z + o.z);
                t.parts.get(i).setPos(at);
            }
            if (t.branch) for (ServerPlayer p : on) {
                Vec3 q = local(d.old, p.position());
                if (q.x > was + 1.5 || q.x < t.x - 1.5 || q.y > DECK + 4 || q.y < DECK - 1 || p.isCrouching() || !level.canSeeSky(p.blockPosition().above()) || !d.hit.add(p.getUUID())) continue;
                Vec3 aft = world(d.old, 0, 0, 0).subtract(world(d.old, 1, 0, 0));
                p.hurt(level.damageSources().generic(), 5);
                Fx.launch(p, aft.scale(1.5).add(0, .45, 0));
                Fx.popup(level, p.position().add(0, 2.4, 0), "WHAM", RED, 2);
                Fx.sound(level, p.position(), Sounds.get("sfx.bonk"), 2, .7f);
            }
            if (t.x > -40) return false;
            t.parts.forEach(LastMigrationExtra::drop);
            return true;
        });
    }

    private static void drop(Entity e) {
        LastMigration.LIVE.remove(e.getUUID());
        e.discard();
    }

    // --- morning ---

    /** Both places are there to the last chunk, so that no chest stays behind, and her posts stand at the new one. */
    private static boolean ready(ServerLevel level, Drive d) {
        for (Site at : List.of(d.old, d.next)) for (int x = at.box().minX() >> 4; x <= at.box().maxX() >> 4; x++) for (int z = at.box().minZ() >> 4; z <= at.box().maxZ() >> 4; z++) if (level.getChunkSource().getChunkNow(x, z) == null) return false;
        Block post = LastMigration.block("lashing");
        for (int[] l : LASH) if (!level.getBlockState(BlockPos.containing(world(d.next, l[0], DECK, l[1]))).is(post)) return false;
        return true;
    }

    private static void ending(MinecraftServer s, ServerLevel level, List<ServerPlayer> on) {
        Drive d = drive;
        if (d.ending == 0) {
            d.raiders.forEach(m -> {
                Fx.popup(level, m.position().add(0, 2.4, 0), "OH NO", 0xEDE6D3, 1);
                vanish(m);
            });
            d.raiders.clear();
            title(on, "Morning", "The bakery has already started");
            Fx.sound(level, world(d.old, 78, DECK + 30, 38), Sounds.get("sfx.bell"), 6, .7f);
        }
        d.ending++;
        if (d.ending < 80) return;
        if (!ready(level, d) && d.ending < 1300) {
            if (d.ending % 40 == 0) on.forEach(p -> p.displayClientMessage(Component.literal("Halla: \"She is looking for a good place to lie down.\""), true));
            return;
        }
        if (!ready(level, d)) {
            stopDrive(s, level, false);
            return;
        }
        int left = 4 - lost(d);
        float yaw = (float) Mth.wrapDegrees((d.next.rotation().ordinal() - d.old.rotation().ordinal()) * 90);
        for (ServerPlayer p : on) {
            Fx.flash(p, 0xFFFFE9C0, 26);
            Vec3 q = local(d.old, p.position()), to = world(d.next, q.x, q.y + .1, q.z);
            p.stopRiding();
            p.teleportTo(level, to.x, to.y, to.z, p.getYRot() + yaw, p.getXRot());
            p.resetFallDistance();
        }
        moveChests(level, d);
        settle(s, level, d);
        int thrown = d.thrown;
        stopDrive(s, level, true);
        for (ServerPlayer p : on) {
            give(p, P + "treadwool", 2 + left);
            give(p, "worldkeepers:coin", 4 + left * 3);
            Hooks.signal(p, P + "night_drive");
            Feats.earn(p, P + "night_drive");
            if (left == 4) Feats.earn(p, P + "all_knots");
            if (thrown > 0) Feats.record(p, P + "drive", thrown);
            Fx.sound(level, p.position(), Sounds.get("sfx.victory"), 1, 1);
            tell(p, "Halla: \"Look at that. " + (left == 4 ? "Four knots, one town, and nobody even spilled." : left + " knots left. Same thing, but with character.") + " She has found her calf's tracks. She will rest here now.\"");
        }
    }

    /** Chests travel with the town, so nothing hangs in the air behind her and nothing in them is lost. */
    private static void moveChests(ServerLevel level, Drive d) {
        var b = d.old.box();
        for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) {
            for (BlockEntity e : List.copyOf(level.getChunk(x, z).getBlockEntities().values())) {
                if (!(e instanceof Container) || !onHer(d.old, e.getBlockPos())) continue;
                BlockPos to = carry(d.old, d.next, e.getBlockPos());
                if (level.getBlockEntity(to) instanceof Container c && !c.isEmpty()) Containers.dropContents(level, to, c);
                Rotation r = Rotation.values()[Math.floorMod(d.next.rotation().ordinal() - d.old.rotation().ordinal(), 4)];
                CompoundTag tag = e.saveWithoutMetadata(level.registryAccess());
                level.setBlock(to, e.getBlockState().rotate(r), 18);
                BlockEntity now = level.getBlockEntity(to);
                if (now == null) continue;
                now.loadWithComponents(tag, level.registryAccess());
                now.setChanged();
                Clearable.tryClear(e);
                level.setBlock(e.getBlockPos(), Blocks.AIR.defaultBlockState(), 18);
            }
        }
    }

    private static boolean onHer(Site at, BlockPos pos) {
        return at.box().isInside(pos) && local(at, Vec3.atBottomCenterOf(pos)).y >= 8;
    }

    private static BlockPos carry(Site old, Site next, BlockPos pos) {
        return BlockPos.containing(world(next.center(), next.rotation(), local(old, Vec3.atBottomCenterOf(pos)).add(0, .2, 0)));
    }

    /** What a player left in a chest of the story is kept under the place of the chest. Whatever names a stop she has left goes to where she stands. */
    private static void followChests(ServerPlayer p) {
        CompoundTag all = Keeper.of(p).sub("chests");
        String dim = Worldkeepers.dimension(NS).location() + "@";
        Site now = here(p.server);
        for (String key : List.copyOf(all.getAllKeys())) for (int i = 0; i < STOPS.size(); i++) {
            Site old = stop(p.server, i);
            if (!key.startsWith(dim) || now == null || old == null || i == at(p.server)) continue;
            int[] at = Arrays.stream(key.substring(dim.length()).split(",")).mapToInt(Integer::parseInt).toArray();
            BlockPos pos = new BlockPos(at[0], at[1], at[2]);
            if (!onHer(old, pos)) continue;
            String to = dim + carry(old, now, pos).toShortString().replace(" ", "");
            CompoundTag box = all.getCompound(key);
            all.remove(key);
            if (!all.contains(to)) all.put(to, box);
            else {
                var both = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
                net.minecraft.world.ContainerHelper.loadAllItems(box, both, p.registryAccess());
                both.stream().filter(x -> !x.isEmpty()).forEach(x -> dev.worldkeepers.story.StorySystem.give(p, x));
            }
            break;
        }
    }

    private static void stopDrive(MinecraftServer s, ServerLevel level, boolean arrived) {
        Drive d = drive;
        drive = null;
        TIES.removeAllPlayers();
        d.things.forEach(t -> t.parts.forEach(LastMigrationExtra::drop));
        d.raiders.forEach(LastMigrationExtra::vanish);
        vanish(d.white);
        if (d.nell != null && !d.nell.isRemoved() && d.nell.isAlive()) vanish(d.nell);
        level.players().forEach(p -> {
            if (d.riders.contains(p.getUUID())) Fx.music(p, null);
        });
        set(s, "drive", "off");
        if (arrived) return;
        WorldSystem.put(s, d.next.id(), P + "yonder_rest");
        MobSystem.place(level, P + "halla", BlockPos.containing(world(d.old, 124, DECK, 38)));
        MobSystem.place(level, P + "nan", BlockPos.containing(world(d.old, 64, DECK, 41)));
    }

    // --- a house in a pocket ------------------------------------------------------------------------------------------

    private static void pitch(ServerPlayer p, ServerLevel level, ItemStack stack) {
        p.getCooldowns().addCooldown(stack.getItem(), 30);
        net.minecraft.core.Direction on = p.getDirection(), side = on.getClockWise();
        BlockPos c = p.blockPosition().relative(on, 4);
        boolean room = p.mayBuild() && WorldSystem.siteAt(level, c, 4) == null;
        for (int a = -2; a <= 2 && room; a++) for (int b = -2; b <= 2 && room; b++) {
            BlockPos q = c.relative(side, a).relative(on, b);
            room = level.getBlockState(q.below()).isFaceSturdy(level, q.below(), net.minecraft.core.Direction.UP);
            for (int h = 0; h < 4 && room; h++) room = level.getBlockState(q.above(h)).canBeReplaced() && level.getFluidState(q.above(h)).isEmpty();
        }
        // Tents that touch would come down together.
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-3, -1, -3), c.offset(3, 4, 3))) room &= !tent().contains(level.getBlockState(q).getBlock());
        if (!room) {
            p.displayClientMessage(Component.literal("The pegs want five by five, flat, and nobody else's."), true);
            return;
        }
        stack.shrink(1);
        BlockState cloth = LastMigration.block("tent_cloth").defaultBlockState();
        for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) for (int h = 0; h < 4; h++) {
            boolean roof = Math.abs(a) == (h < 2 ? 2 : 3 - h), back = b == 2 && Math.abs(a) < (h < 2 ? 2 : 3 - h);
            if (roof || back) level.setBlock(c.relative(side, a).relative(on, b).above(h), cloth, 3);
        }
        level.setBlock(c.relative(on, 1), LastMigration.block("tent_pole").defaultBlockState(), 3);
        level.setBlock(c.relative(side, 1), LastMigration.block("bedroll").defaultBlockState(), 3);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + .5, c.getY() + 1, c.getZ() + .5, 40, 1.6, 1, 1.6, .02);
        Fx.sound(level, Vec3.atCenterOf(c), Sounds.get("sfx.hit_soft"), 1.4f, .7f);
        Fx.popup(level, Vec3.atCenterOf(c).add(0, 4, 0), "FWUMP", LAMP, 1.6f);
    }

    private static Set<Block> tent() {
        return Set.of(LastMigration.block("tent_cloth"), LastMigration.block("bedroll"), LastMigration.block("tent_pole"));
    }

    /** Everything that hangs together with this pole. */
    private static void unpitch(ServerPlayer p, ServerLevel level, BlockPos pole) {
        Set<Block> tent = tent();
        Set<BlockPos> seen = new LinkedHashSet<>(List.of(pole.immutable()));
        List<BlockPos> todo = new ArrayList<>(seen);
        for (int i = 0; i < todo.size() && i < 400; i++) for (BlockPos q : BlockPos.betweenClosed(todo.get(i).offset(-1, -1, -1), todo.get(i).offset(1, 1, 1))) if (tent.contains(level.getBlockState(q).getBlock()) && seen.add(q.immutable())) todo.add(q.immutable());
        int pegs = 0;
        for (BlockPos q : seen) {
            if (level.getBlockState(q).is(LastMigration.block("tent_pole"))) pegs++;
            level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
        }
        if (pegs > 0) give(p, P + "camp_pegs", pegs);
        Fx.sound(level, Vec3.atCenterOf(pole), Sounds.get("sfx.hit_soft"), 1.4f, 1.2f);
        level.sendParticles(ParticleTypes.CLOUD, pole.getX() + .5, pole.getY() + 1, pole.getZ() + .5, 30, 1.6, 1, 1.6, .02);
    }

    // --- the Hundred-Leg Stakes ---------------------------------------------------------------------------------------

    public static final int POINTS = 24, LAPS = 2;
    /** Point on the track, lane in blocks to the outside, and what lies there: -1 mud, 1 bright stones. */
    static final int[][] SPOTS = {{2, 3, 1}, {4, -3, -1}, {9, 3, -1}, {12, -3, 1}, {15, -2, -1}, {17, 3, 1}, {20, 3, -1}, {22, -2, 1}};
    private static final List<String> NAMES = List.of("thursday", "gravy", "second_wind", "auntie", "landslide");
    /** Rounded down from how often each of them wins. Bettany lives on the rest. */
    public static final Map<String, Integer> PAYS = Map.of("thursday", 17, "gravy", 32, "second_wind", 80, "auntie", 14, "landslide", 22);
    private static final Set<UUID> RIDERS = new LinkedHashSet<>();
    private static final Map<UUID, String> BETS = new HashMap<>();
    private static Race race;

    public static final class Runner {
        final String name;
        public double s, lane, speed = .2, breath = 100, form;
        int slow, fast, done;
        WkMob mob;
        ServerPlayer rider;

        public Runner(String name, double lane) {
            this.name = name;
            this.lane = lane;
        }
    }

    public static final class Race {
        List<Vec3> path;
        final List<Runner> field = new ArrayList<>();
        int t = -100, places;
        public double length;
        final double[] here = new double[SPOTS.length];
    }

    /** One closed lap from corner points, one step per block, beginning at the finish. */
    static List<Vec3> loop(List<Vec3> c) {
        List<Vec3> out = new ArrayList<>();
        int n = c.size();
        for (int i = 0; i < n; i++) {
            Vec3 a = c.get((i + n - 1) % n), b = c.get(i), d = c.get((i + 1) % n), e = c.get((i + 2) % n);
            int steps = (int) Math.max(1, Math.round(b.distanceTo(d)));
            for (int k = 0; k < steps; k++) {
                double t = k / (double) steps, t2 = t * t, t3 = t2 * t;
                out.add(b.scale(2).add(d.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(d.scale(4)).subtract(e).scale(t2)).add(b.scale(3).subtract(a).subtract(d.scale(3)).add(e).scale(t3)).scale(.5));
            }
        }
        return out;
    }

    public static Race course(List<Vec3> corners) {
        Race r = new Race();
        r.path = loop(corners);
        r.length = r.path.size();
        for (int k = 0; k < SPOTS.length; k++) r.here[k] = r.path.indexOf(corners.get(Math.floorMod(SPOTS[k][0] - 6, POINTS)));
        return r;
    }

    private static Vec3 dir(List<Vec3> path, double s) {
        int n = path.size();
        return path.get(Math.floorMod((int) s + 2, n)).subtract(path.get(Math.floorMod((int) s - 1, n))).multiply(1, 0, 1).normalize();
    }

    private static Vec3 spot(List<Vec3> path, double s, double lane) {
        int n = path.size(), i = Math.floorMod((int) Math.floor(s), n);
        Vec3 at = path.get(i).lerp(path.get((i + 1) % n), s - Math.floor(s)), d = dir(path, s);
        return at.add(-d.z * -lane, 0, d.x * -lane);
    }

    /** One tick for one runner. push: 1 asks for more, -1 for rest. */
    static void run(Race r, Runner x, double steer, double push) {
        x.lane = Math.clamp(x.lane + steer * .16, -5, 5);
        boolean hard = push > 0 && x.breath > 1;
        x.breath = Math.clamp(x.breath + (hard ? -.55 : push < 0 ? .7 : .22), 0, 100);
        double want = hard ? .62 : push < 0 ? .3 : .45;
        if (x.breath <= 1) want = .36;
        if (x.fast > 0) want += .2;
        if (x.slow > 0) want = .2;
        x.fast--;
        x.slow--;
        x.speed += (want - x.speed) * .12;
        double before = x.s;
        x.s += x.speed;
        for (int k = 0; k < SPOTS.length; k++) {
            int[] h = SPOTS[k];
            for (int lap = 0; lap < LAPS; lap++) {
                double q = r.here[k] + lap * r.length;
                if (before < q && x.s >= q && Math.abs(x.lane - h[1]) < 2.1) {
                    if (h[2] > 0) x.fast = 34;
                    else x.slow = 26;
                }
            }
        }
    }

    /** How the others ride. */
    public static void think(Race r, Runner x, java.util.Random rnd) {
        double part = x.s / (r.length * LAPS);
        double push = switch (x.name) {
            case "thursday" -> rnd.nextInt(10) < 4 ? 1 : 0;
            case "gravy" -> x.breath > 50 ? 1 : 0;
            case "second_wind" -> part > .66 ? 1 : 0;
            case "auntie" -> part < .2 || x.breath > 20 ? 1 : 0;
            default -> x.breath > 25 && rnd.nextInt(3) > 0 ? 1 : 0;
        };
        if (rnd.nextInt(60) == 0) x.form = rnd.nextDouble() * 8 - 4;
        if (x.name.equals("second_wind") && part > .66 && x.form > 0) x.fast = Math.max(x.fast, 1);
        double steer = Math.signum(x.form - x.lane) * (x.name.equals("landslide") ? 1.2 : .5);
        if (Math.abs(x.form - x.lane) < .3) steer = 0;
        run(r, x, steer, push);
    }

    private static void bet(ServerPlayer p, String who) {
        if (!NAMES.contains(who)) return;
        if (race != null) {
            tell(p, "Bettany: \"Too late for this one, dear. They are running.\"");
            return;
        }
        if (BETS.containsKey(p.getUUID())) {
            BETS.put(p.getUUID(), who);
            tell(p, "Bettany wipes the slate and writes again. No charge for changing your mind.");
            return;
        }
        if (p.getInventory().countItem(item("worldkeepers:coin")) < 5) {
            tell(p, "Bettany: \"Five coins, dear. I also take four and a good story, but not today.\"");
            return;
        }
        BETS.put(p.getUUID(), who);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.coin"), 1, 1);
    }

    private static void bell(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Fx.sound(level, p.position(), Sounds.get("sfx.bell"), 2, 1.3f);
        Site s = pos == null ? null : WorldSystem.siteAt(level, pos, 0);
        if (s == null || !s.id().equals(P + "racecourse")) return;
        if (race != null) {
            tell(p, "They are still running. Ring again when all of them are in.");
            return;
        }
        List<Vec3> c = new ArrayList<>();
        for (int i = 0; i < POINTS; i++) {
            BlockPos b = WorldSystem.find(p.server, P + "race_" + (i + 6) % POINTS);
            if (b == null) return;
            c.add(new Vec3(b.getX() + .5, s.center().getY() + 1, b.getZ() + .5));
        }
        Race r = course(c);
        for (int i = 0; i < 5; i++) r.field.add(new Runner(NAMES.get(i), i * 1.9 - 4.8));
        for (ServerPlayer q : level.players()) {
            if (!RIDERS.contains(q.getUUID())) continue;
            if (q.distanceTo(p) >= 40 || r.field.size() >= 11) {
                tell(q, "The race has started without you. Your place in the next one is kept.");
                continue;
            }
            RIDERS.remove(q.getUUID());
            Runner x = new Runner("yours", 4.6 - (r.field.size() - 5));
            x.rider = q;
            r.field.add(x);
        }
        for (Runner x : r.field) {
            x.s = -2 - Math.max(0, r.field.indexOf(x) - 5) * 1.5;
            x.mob = puppet(level, P + "racer_" + x.name, spot(r.path, x.s, x.lane), dir(r.path, x.s));
            if (x.mob == null) {
                r.field.forEach(y -> vanish(y.mob));
                return;
            }
            if (x.rider != null) {
                x.mob.seat(SADDLE);
                x.rider.startRiding(x.mob, true);
                x.rider.displayClientMessage(Component.literal("Left and right steer. Forward: run. Back: breathe."), true);
            }
        }
        BETS.keySet().removeIf(id -> {
            ServerPlayer q = level.getServer().getPlayerList().getPlayer(id);
            if (q == null || q.getInventory().countItem(item("worldkeepers:coin")) < 5) return true;
            q.getInventory().clearOrCountMatchingItems(i -> i.is(item("worldkeepers:coin")), 5, q.inventoryMenu.getCraftSlots());
            Keeper.of(q).flag(STAKE, true);
            return false;
        });
        race = r;
        set(p.server, "race", "on");
    }

    private static void race(MinecraftServer s, ServerLevel level) {
        Race r = race;
        r.t++;
        Vec3 stand = spot(r.path, 0, -8).add(0, 4, 0);
        if (r.t == -60 || r.t == -40 || r.t == -20) {
            Fx.popup(level, spot(r.path, 4, 0).add(0, 4, 0), String.valueOf(-r.t / 20), LAMP, 3);
            Fx.sound(level, stand, Sounds.get("sfx.clock_tick"), 3, 1);
        }
        if (r.t == 0) {
            Fx.popup(level, spot(r.path, 4, 0).add(0, 4, 0), "GO!", 0x9FC46A, 3.4f);
            Fx.sound(level, stand, Sounds.get("sfx.horn"), 4, 1.2f);
        }
        java.util.Random rnd = new java.util.Random(level.random.nextLong());
        double end = r.length * LAPS;
        for (Runner x : r.field) {
            if (r.t > 0) {
                if (x.rider != null && (x.rider.isRemoved() || x.rider.getVehicle() != x.mob)) x.rider = null;
                if (x.done > 0) {
                    x.speed *= .985;
                    x.s += x.speed;
                } else if (x.rider != null) run(r, x, x.rider.xxa, x.rider.zza);
                else think(r, x, rnd);
            }
            move(x.mob, spot(r.path, x.s, x.lane), dir(r.path, x.s));
            if (x.speed > .5 && r.t % 3 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x.mob.getX(), x.mob.getY() + .2, x.mob.getZ(), 1, .5, .1, .5, .01);
            if (r.t > 0 && x.fast == 33) Fx.popup(level, x.mob.position().add(0, 4.2, 0), "OH! YES!", LAMP, 1.3f);
            if (r.t > 0 && x.slow == 25) Fx.popup(level, x.mob.position().add(0, 4.2, 0), "SQUELCH", 0x8A6434, 1.3f);
            if (x.done == 0 && x.s >= end) {
                x.done = ++r.places;
                finish(level, r, x);
            }
            if (x.rider != null && x.done == 0 && r.t > 0 && r.t % 4 == 0) {
                long place = r.field.stream().filter(o -> o.s > x.s).count() + 1;
                int bars = (int) (x.breath / 10);
                x.rider.displayClientMessage(Component.literal("Place " + place + " of " + r.field.size() + "   Lap " + Math.min(LAPS, 1 + (int) (Math.max(0, x.s) / r.length)) + "/" + LAPS + "   Breath " + "|".repeat(bars) + ".".repeat(10 - bars)), true);
            }
        }
        if (r.t > 0 && r.t % 170 == 0) Fx.popup(level, spot(r.path, 0, -9).add(0, 5, 0), List.of("COME ON, SECOND WIND!", "WHO TAUGHT HER THAT?", "LEGS! USE THEM ALL!", "THAT IS NOT THE TRACK!").get(rnd.nextInt(4)), 0xEDE6D3, 1.4f);
        boolean over = r.places == r.field.size() || r.t > 2600;
        if (!over || r.t % 40 != 0) return;
        r.field.forEach(x -> vanish(x.mob));
        race = null;
        set(s, "race", "off");
        for (UUID id : BETS.keySet()) if (s.getPlayerList().getPlayer(id) instanceof ServerPlayer p) stakeBack(p);
        BETS.clear();
    }

    /** Set from the bell until somebody has won. Whoever still has it afterwards never got an answer for their coins. */
    private static final String STAKE = P + "stake";

    private static void stakeBack(ServerPlayer p) {
        if (!Keeper.of(p).flag(STAKE)) return;
        Keeper.of(p).flag(STAKE, false);
        give(p, "worldkeepers:coin", 5);
        tell(p, "Bettany: \"That race never came to anything, dear. Your five coins, and no, no interest.\"");
    }

    /** The winner was named while this player was away, so Keeper could not be written then. */
    private static void due(ServerPlayer p) {
        String key = P + "due_" + p.getUUID();
        String got = Facts.get(p.server, key);
        if (got.equals(Facts.UNKNOWN)) return;
        Facts.set(p.server, key, null);
        Keeper.of(p).flag(STAKE, false);
        int n = got.matches("\\d{1,9}") ? Integer.parseInt(got) : 0;
        if (n <= 0) {
            tell(p, "Your five coins have gone ahead, to warm the beds.");
            return;
        }
        give(p, "worldkeepers:coin", n);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.coin"), 1, .8f);
        tell(p, "Bettany: \"" + n + " coins, still warm. Do not tell anybody it can be done.\"");
    }

    private static void finish(ServerLevel level, Race r, Runner x) {
        double sec = Math.round(r.t * 5) / 100.;
        if (x.rider != null) {
            ServerPlayer p = x.rider;
            title(List.of(p), x.done == 1 ? "FIRST!" : "Place " + x.done, sec + " seconds");
            Hooks.signal(p, P + "derby_run");
            Feats.record(p, P + "derby", sec);
            if (sec < 46) Hooks.signal(p, P + "derby_fast");
            if (x.done == 1) {
                Hooks.signal(p, P + "derby_win");
                Feats.earn(p, P + "derby");
                Feats.count(p, P + "derby_five", 1);
                give(p, "worldkeepers:coin", 10);
                Fx.sound(level, p.position(), Sounds.get("sfx.victory"), 1, 1);
            }
        }
        if (x.done != 1) return;
        String name = x.rider != null ? x.rider.getGameProfile().getName() : title(x.name);
        for (ServerPlayer p : level.players()) if (p.position().distanceTo(spot(r.path, 0, 0)) < 130) tell(p, "Bettany: \"" + name + "! " + sec + " seconds! " + (x.name.equals("second_wind") ? "I SAID SO! I said so EVERY TIME!" : "I had a feeling. Not that one, but a feeling.") + "\"");
        BETS.forEach((id, who) -> {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null) {
                Facts.set(level.getServer(), P + "due_" + id, who.equals(x.name) ? String.valueOf(PAYS.get(who)) : "0");
                return;
            }
            Keeper.of(p).flag(STAKE, false);
            if (!who.equals(x.name)) {
                tell(p, "Your five coins have gone ahead, to warm the beds.");
                return;
            }
            give(p, "worldkeepers:coin", PAYS.get(who));
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.coin"), 1, .8f);
            tell(p, "Bettany: \"" + PAYS.get(who) + " coins, still warm. Do not tell anybody it can be done.\"");
        });
    }

    private static String title(String who) {
        return switch (who) {
            case "thursday" -> "Thursday";
            case "gravy" -> "Gravy";
            case "second_wind" -> "Second Wind";
            case "auntie" -> "Auntie";
            default -> "Landslide";
        };
    }

    // --- the steppe ---------------------------------------------------------------------------------------------------

    private static final List<WkMob> HERD = new ArrayList<>();
    /** Seconds spent under the open sky in this storm. */
    private static final Map<UUID, Integer> OUTDOORS = new HashMap<>();
    private static UUID herdFor;
    private static Vec3 herdDir;
    private static WkMob ghost, giant;
    private static Vec3 giantDir;
    private static int herdAge, ghostAge, ghostSeen, giantAge, storm, nextHerd = 3600, nextStorm = 9000, nextGhost = 2400, foot;

    private static ServerPlayer outside(ServerLevel level) {
        List<ServerPlayer> all = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isPassenger() && level.canSeeSky(p.blockPosition()) && WorldSystem.siteAt(level, p.blockPosition(), 30) == null).toList();
        return all.isEmpty() ? null : all.get(level.random.nextInt(all.size()));
    }

    private static Vec3 surface(ServerLevel level, double x, double z) {
        BlockPos b = BlockPos.containing(x, 0, z);
        return level.isLoaded(b) ? new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()), z) : null;
    }

    static void stampede(ServerLevel level, ServerPlayer p) {
        double a = level.random.nextDouble() * Math.PI * 2;
        Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-d.z, 0, d.x);
        for (int i = 0; i < 15; i++) {
            Vec3 at = p.position().subtract(d.scale(46 + i % 5 * 4)).add(side.scale((i - 7) * 2.6));
            at = surface(level, at.x, at.z);
            if (at == null) continue;
            WkMob m = puppet(level, P + "hurrybeast", at, d);
            if (m != null) HERD.add(m);
        }
        herdFor = p.getUUID();
        herdDir = d;
        herdAge = 0;
        Fx.sound(level, p.position(), Sounds.get("sfx.rumble"), 3, .8f);
        title(List.of(p), "", "Stampede! Step aside, or right-click one to ride it");
    }

    private static void herd(ServerLevel level) {
        herdAge++;
        Vec3 side = new Vec3(-herdDir.z, 0, herdDir.x);
        for (WkMob m : HERD) {
            Vec3 at = m.position().add(herdDir.scale(.62)).add(side.scale(Math.sin((herdAge + m.getId() * 7) * .06) * .08));
            Vec3 to = surface(level, at.x, at.z);
            if (to == null || !level.getFluidState(BlockPos.containing(to).below()).isEmpty()) to = null;
            if (to == null) {
                if (m.getFirstPassenger() instanceof ServerPlayer p) ride(p);
                vanish(m);
                continue;
            }
            move(m, new Vec3(to.x, Mth.lerp(.35, m.getY(), to.y), to.z), herdDir);
            if (herdAge % 6 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, to.x, to.y + .3, to.z, 1, .4, .1, .4, .02);
            if (herdAge % 2 == 0) for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, m.getBoundingBox().inflate(.3))) {
                if (p.isPassenger() || p.invulnerableTime > 10 || !Hooks.mayHurt(m, p)) continue;
                p.hurt(level.damageSources().mobAttack(m), 4);
                Fx.launch(p, side.scale(level.random.nextBoolean() ? .8 : -.8).add(0, .6, 0));
                Fx.popup(level, p.position().add(0, 2.4, 0), "EXCUSE US", 0xEDE6D3, 1.2f);
            }
        }
        HERD.removeIf(Entity::isRemoved);
        if (herdAge % 12 == 0 && !HERD.isEmpty()) {
            Vec3 at = HERD.getFirst().position();
            Fx.sound(level, at, Sounds.get("sfx.step_beast"), 2.5f, 1.2f);
            Fx.shake(level, at, 24, .35f, 8);
        }
        if (herdAge < 420 && !HERD.isEmpty()) return;
        for (WkMob m : HERD) {
            if (m.getFirstPassenger() instanceof ServerPlayer p) ride(p);
            vanish(m);
        }
        HERD.clear();
        herdFor = null;
    }

    private static void ride(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40));
        if (herdAge < 150) return;
        Feats.earn(p, P + "stampede");
        give(p, "worldkeepers:coin", herdAge / 50);
        give(p, P + "treadwool", herdAge / 140);
        tell(p, "The herd remembers something it forgot and is gone. You have come quite a way, and half of it is still in your saddle.");
    }

    private static void storm(MinecraftServer s, ServerLevel level) {
        storm--;
        for (ServerPlayer p : level.players()) {
            if (!level.canSeeSky(p.blockPosition().above())) continue;
            level.sendParticles(p, ParticleTypes.WHITE_ASH, true, p.getX(), p.getY() + 2, p.getZ(), 24, 9, 4, 9, .2);
            if (storm % 3 == 0) level.sendParticles(p, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, p.getX() - 12, p.getY() + level.random.nextInt(5), p.getZ() + level.random.nextInt(24) - 12, 0, 6, .1, 1, .08);
            if (storm % 90 == 0) Fx.sound(level, p.position(), Sounds.get("sfx.whoosh"), 1.4f, .5f);
            if (storm % 300 == 0 && WorldSystem.siteAt(level, p.blockPosition(), 8) == null && level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(32), m -> m.id().equals(P + "grit")).isEmpty()) {
                double a = level.random.nextDouble() * 6.28;
                Vec3 at = surface(level, p.getX() + Math.cos(a) * 14, p.getZ() + Math.sin(a) * 14);
                if (at != null) MobSystem.spawn(level, P + "grit", BlockPos.containing(at));
            }
        }
        if (storm == 900) {
            ServerPlayer p = outside(level);
            if (p != null) {
                giantDir = Vec3.directionFromRotation(0, p.getYRot() + 90);
                Vec3 at = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(34)).subtract(giantDir.scale(46));
                at = surface(level, at.x, at.z);
                if (at != null) giant = puppet(level, P + "storm_giant", at, giantDir);
                giantAge = 0;
            }
        }
        if (giant != null) {
            giantAge++;
            Vec3 to = giant.position().add(giantDir.scale(.24));
            Vec3 on = surface(level, to.x, to.z);
            if (on != null) move(giant, new Vec3(to.x, Mth.lerp(.1, giant.getY(), on.y), to.z), giantDir);
            if (giantAge % 34 == 0) {
                Fx.sound(level, giant.position(), Sounds.get("sfx.slam"), 5, .4f);
                Fx.shake(level, giant.position(), 70, 1.1f, 12);
            }
            for (ServerPlayer p : level.players()) if (giantAge % 10 == 0 && p.distanceTo(giant) < 46 && looks(p, giant.position().add(0, 12, 0), .86)) Feats.earn(p, P + "seen_large");
            if (giantAge > 380 || giant.isRemoved()) {
                vanish(giant);
                giant = null;
            }
        }
        if (storm % 20 == 0) for (ServerPlayer p : level.players()) if (level.canSeeSky(p.blockPosition().above())) OUTDOORS.merge(p.getUUID(), 1, Integer::sum);
        if (storm > 0) return;
        for (ServerPlayer p : level.players()) if (OUTDOORS.getOrDefault(p.getUUID(), 0) >= 45) {
            give(p, P + "treadwool", 3);
            give(p, "worldkeepers:coin", 5);
            if (level.random.nextInt(4) == 0) give(p, P + "cutting", 1);
            tell(p, "The storm moves on. It has left its pockets behind, turned inside out, and you stood right under them.");
        }
        OUTDOORS.clear();
        vanish(giant);
        giant = null;
        set(s, "storm", "off");
    }

    private static boolean looks(ServerPlayer p, Vec3 at, double how) {
        return at.subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()) > how;
    }

    /** The thing on the horizon. Every camp the line has reached brings it eleven blocks closer. */
    private static void horizon(MinecraftServer s, ServerLevel level) {
        ghostAge++;
        ServerPlayer p = (ServerPlayer) level.getNearestPlayer(ghost, 200);
        if (p == null || ghostAge > 1500) {
            vanish(ghost);
            ghost = null;
            return;
        }
        Vec3 way = p.position().subtract(ghost.position()).multiply(1, 0, 1);
        boolean seen = looks(p, ghost.position().add(0, 6, 0), .93);
        if (seen) ghostSeen++;
        else {
            ghostSeen = Math.max(0, ghostSeen - 1);
            Vec3 at = ghost.position().add(way.normalize().scale(.09)), on = surface(level, at.x, at.z);
            if (on != null) move(ghost, new Vec3(at.x, Mth.lerp(.05, ghost.getY(), on.y), at.z), way.normalize());
        }
        if (ghostAge % 120 == 0) Fx.sound(level, p.position().subtract(way.normalize().scale(12)), Sounds.get("voice.paper.idle"), 1.2f, .5f);
        if (ghostSeen > 110) {
            Feats.earn(p, P + "stare");
            tell(p, "You look at it until it is a hill. It was never a hill.");
            vanish(ghost);
            ghost = null;
        } else if (way.length() < 20) {
            Fx.flash(p, 0xFFF4F1EA, 30);
            Fx.title(p, Component.literal("No such person.").withColor(RED), Component.literal("Something has crossed you out. You write yourself back in"), 2, 40, 20);
            Fx.sound(level, p.position(), Sounds.get("sfx.paper_tear"), 2, .6f);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
            Hooks.gauge(p, -50);
            vanish(ghost);
            ghost = null;
        }
    }

    // --- the Follower -------------------------------------------------------------------------------------------------

    /** Backs people sit on: x left, y up, z forward, in blocks of the beast before its size counts. */
    public static final Vec3 HURRY = new Vec3(0, 2.05, -.3), SADDLE = new Vec3(0, 3, 0), SHOULDERS = new Vec3(0, 4.65, 2.4), DRUM = new Vec3(0, 5.85, 2.36);

    private static final Map<UUID, int[]> INSIDE = new HashMap<>();

    /** It closes over whoever stands before it. Five swings from the inside and the sheet tears. */
    private static boolean swallow(WkMob mob, LivingEntity target, com.google.gson.JsonObject json, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        if (tick == 0) {
            Vec3 front = mob.position().add(Vec3.directionFromRotation(0, mob.getYRot()).scale(mob.getBbWidth() / 2 + 2.5));
            Fx.sound(level, front, Sounds.get("sfx.whoosh"), 2, .5f);
            for (ServerPlayer p : level.players()) if (p.isAlive() && !p.isPassenger() && Hooks.mayHurt(mob, p) && p.position().distanceTo(front) < 5.2) {
                INSIDE.put(p.getUUID(), new int[2]);
                mob.seat(new Vec3(0, 1.6, 0));
                p.startRiding(mob, true);
                Fx.flash(p, 0xFFF4F1EA, 12);
                Fx.title(p, Component.literal("NO SUCH PERSON").withColor(RED), Component.literal("Hit it! From the inside!"), 2, 40, 8);
                break;
            }
            return INSIDE.isEmpty();
        }
        for (ServerPlayer p : level.players()) {
            int[] n = INSIDE.get(p.getUUID());
            if (n == null) continue;
            if (p.getVehicle() != mob && tick < 80) p.startRiding(mob, true);
            if (p.swinging && p.swingTime <= 1 && n[1] < tick - 4) {
                n[0]++;
                n[1] = tick;
                Fx.sound(level, p.position(), Sounds.get("sfx.paper_tear"), 1.5f, .8f + n[0] * .12f);
                Fx.popup(level, p.getEyePosition().add(p.getLookAngle().scale(1.6)), List.of("I AM", "TOO!", "STILL", "HERE!", "RIIIP").get(Math.min(4, n[0] - 1)), LAMP, 1.4f);
            }
            if (tick % 6 == 0) Fx.flash(p, 0x66F4F1EA, 8);
            if (tick % 26 == 25) mob.strike(p, .45);
            if (n[0] < 5 && tick < 100 && p.isAlive()) continue;
            INSIDE.remove(p.getUUID());
            p.stopRiding();
            Vec3 out = mob.position().add(Vec3.directionFromRotation(0, mob.getYRot()).scale(mob.getBbWidth() / 2 + 2)).add(0, 1, 0);
            p.teleportTo(out.x, out.y, out.z);
            Fx.launch(p, Vec3.directionFromRotation(0, mob.getYRot()).scale(.9).add(0, .6, 0));
            if (n[0] >= 5) {
                Feats.earn(p, P + "spat_out");
                mob.stagger(50);
            }
        }
        return INSIDE.isEmpty() || tick > 110;
    }

    private static void hunt(MinecraftServer s, ServerLevel level) {
        WkMob six = MobSystem.find(level, P + "number_six");
        if (six != null && six.shows("maps") != (six.phase() == 1)) six.show("maps", six.phase() == 1);
        if (six != null && six.shows("broken") != six.phase() > 0) {
            six.show("broken", six.phase() > 0);
            if (six.phase() > 0) Fx.sound(level, six.position(), Sounds.get("sfx.crash"), 4, .7f);
        }
        WkMob f = MobSystem.find(level, P + "follower");
        boolean on = f != null && level.getNearestPlayer(f, 80) != null;
        int phase = on ? f.phase() + 1 : 0;
        set(s, "hunt", on ? String.valueOf(phase) : get(s, "hunt").equals(Facts.UNKNOWN) ? Facts.UNKNOWN : "off");
        if (!on) {
            INSIDE.clear();
            return;
        }
        if (f.shows("maw") != phase > 1) {
            for (String part : List.of("maw", "signs")) f.show(part, phase > 1);
            if (phase > 1) Fx.sound(level, f.position(), Sounds.get("sfx.paper_tear"), 5, .4f);
        }
        if (f.shows("arms") != phase > 2) {
            for (String part : List.of("arms", "signs2")) f.show(part, phase > 2);
            if (phase > 2) {
                Fx.sound(level, f.position(), Sounds.get("sfx.roar"), 5, .5f);
                Fx.shake(level, f.position(), 60, 2, 30);
            }
        }
    }

    // --- all of it ----------------------------------------------------------------------------------------------------

    private static void tick(MinecraftServer s) {
        ServerLevel level = Worldkeepers.level(s, NS);
        if (level == null || level.players().isEmpty() && drive == null && race == null && storm == 0) return;
        if (drive != null) drive(s, level);
        if (race != null) race(s, level);
        if (!HERD.isEmpty()) herd(level);
        if (storm > 0) storm(s, level);
        if (ghost != null) horizon(s, level);
        if (level.getGameTime() % 10 == 0) hunt(s, level);
        if (level.getGameTime() % 20 != 0) return;
        Site here = here(s);
        if (here != null) homeward(s, level, here);
        if (here != null) for (ServerPlayer p : level.players()) {
            Vec3 q = local(here, p.position());
            // Somebody who slept on her back while she walked on.
            if (p.fallDistance > 2 && drive == null) for (String id : STOPS) {
                Site old = WorldSystem.site(s, P + id);
                if (old == null || old.id().equals(here.id()) || !old.box().isInside(p.blockPosition()) || local(old, p.position()).y < 20) continue;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60));
                put(p, here, new Vec3(98, DECK, 38), 0);
                p.displayClientMessage(Component.literal("She has walked on without you. A long rope has not."), true);
            }
            if (q.distanceTo(new Vec3(157, 61, 38)) < 7 && q.y < 66) Feats.earn(p, P + "ear");
            if (q.distanceTo(new Vec3(124, 4, 53)) < 9) {
                if (++foot % 20 == 0) Fx.popup(level, p.position().add(0, 3, 0), List.of("CREAK", "...", "A PEBBLE FALLS").get(foot / 20 % 3), 0xEDE6D3, 1);
                if (foot >= 60) Feats.earn(p, P + "lifted_foot");
            }
        }
        Site toll = WorldSystem.site(s, P + "toll_camp");
        if (toll != null) for (ServerPlayer p : level.players()) {
            Vec3 o = p.position().subtract(Vec3.atCenterOf(toll.center()));
            if (Math.max(Math.abs(o.x), Math.abs(o.z)) > 100 || Math.abs(o.y) > 60) continue;
            for (int i = 0; i < 8; i++) level.sendParticles(p, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, p.getX() + level.random.nextInt(50) - 25, toll.center().getY() + 6 + level.random.nextInt(26), p.getZ() + level.random.nextInt(50) - 25, 0, 5, .1, 2, .07);
        }
        if (drive != null || !get(s, "hunt").matches("off|" + Facts.UNKNOWN)) return;
        if ((nextHerd -= 20) <= 0) {
            nextHerd = 6000 + level.random.nextInt(5000);
            ServerPlayer p = outside(level);
            if (p != null && HERD.isEmpty()) stampede(level, p);
        }
        if ((nextStorm -= 20) <= 0) {
            nextStorm = 16000 + level.random.nextInt(9000);
            ServerPlayer p = outside(level);
            if (p != null && storm == 0) {
                storm = 1500;
                set(s, "storm", "on");
                title(level.players(), "Dust storm", "Stay outside for 45 seconds and it leaves you wool and coins");
            }
        }
        if ((nextGhost -= 20) <= 0) {
            nextGhost = 5200 + level.random.nextInt(4000);
            ServerPlayer p = outside(level);
            if (p != null && ghost == null && !get(s, "beat_follower").equals("yes")) appear(s, level, p);
        }
    }

    static void appear(MinecraftServer s, ServerLevel level, ServerPlayer p) {
        int camps = (int) List.of("kettle", "toll", "bend", "heel", "turn").stream().filter(c -> get(s, "reached_" + c).equals("yes")).count();
        double far = 92 - camps * 11, a = Math.toRadians(p.getYRot() + 90 + level.random.nextInt(70) - 35);
        Vec3 at = surface(level, p.getX() + Math.cos(a) * far, p.getZ() + Math.sin(a) * far);
        if (at == null) return;
        ghost = puppet(level, P + "white_far", at, p.position().subtract(at).multiply(1, 0, 1).normalize());
        ghostAge = 0;
        ghostSeen = 0;
        p.displayClientMessage(Component.literal(camps < 2 ? "Something white lies on the horizon." : "The white thing on the horizon is closer than yesterday."), true);
    }
}
