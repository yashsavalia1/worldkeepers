package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.stream.Stream;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Two layers of one place. The dream is the same land again, {@link #m()} blocks to the east. Falling asleep leaves a body behind and moves
 * the player to the matching spot; waking always goes back to the body. What enough guests nod at in the dream is built awake as well.
 */
final class SleepingKingdom {
    private static final String NS = "sleeping_kingdom";
    private static final int BUTTER = 0xF3D98B, DUSK = 0x8FA3CF;
    private static final ResourceLocation TIRED = ResourceLocation.fromNamespaceAndPath(NS, "tired");
    private static final String[] OPINIONS = {"I should call that a bridge.", "Perfectly sound.", "My uncle had one just like it.", "Well, one can stand on it.", "I never doubted it.", "Is there cake on the other side?", "Solid. Like me.", "If you say so, dear."};
    private static final String[] SNORES = {"zzz", "zzz ... no, you have it ...", "zz ... four o'clock ...", "(snore)", "zzz ... who has my slipper ...", "zzz ... lovely afternoon ..."};
    private static final String[] COMPLAINTS = {
            "No. 1: There is something under bed nine.", "No. 2: See No. 1.", "No. 88: The broth has opinions.", "No. 113: My neighbour snores in B flat. I am in A.", "No. 240: I have been turned over by somebody with cold hands. I would like it noted that I enjoyed it.",
            "No. 407: Whoever is humming, finish the tune.", "No. 612: I asked to be called at eight.", "No. 899: It is dark in the box.", "No. 1,139: I should like to withdraw No. 1,138.", "No. 1,140: No complaints. Thank you all."};
    private static final BlockPos[] ROOM = {new BlockPos(19, -7, -30), new BlockPos(25, -7, -30), new BlockPos(18, -7, -27), new BlockPos(26, -7, -27), new BlockPos(26, -7, -24)};
    private static final String[] ROOM_THINGS = {"clock", "vase", "portrait", "clock", "vase"};

    /** What need not survive a restart. Whoever is asleep then simply wakes up. */
    private static final class Now {
        int busy, jolt = -100, paw, dark, hold, push, tint = -1, snores, lastSnore, glasses = -1, room = -1, roomEnd;
        boolean door;
        List<BlockPos> thread = new ArrayList<>();
    }

    private record Whisper(String what, long until) {}

    private record Ring(boolean dream, long until) {}

    private static final Map<UUID, Now> NOW = new HashMap<>();
    private static final Set<String> WAKING = new HashSet<>();
    private static final Map<UUID, UUID> FOLLOW = new HashMap<>(), CARRY = new HashMap<>();
    private static final Map<UUID, Vec3> SPOT = new HashMap<>(), LANE = new HashMap<>();
    private static final Map<BlockPos, Whisper> WHISPERS = new HashMap<>();
    private static final Map<BlockPos, Ring> RINGS = new HashMap<>();
    private static WkMob knocker, queue, osbert;
    private static long calm, looked;
    private static int nods, tuck;
    private static boolean gateSeen, entered;

    private SleepingKingdom() {}

    static void init() {
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                SleepingKingdom.tick(p);
            }

            @Override
            public void enter(ServerPlayer p) {
                if (Facts.questState.apply(p, NS + ":bed_forty_one").equals("new")) Hooks.run(p, List.of("start:" + NS + ":bed_forty_one"));
                Sched.in(5, () -> face(p, NS, "nightgate", "kings_bed", -17));
            }

            @Override
            public void leave(ServerPlayer p) {
                end(p);
                Fx.tint(p, 0);
                NOW.remove(p.getUUID());
                SleepingKingdomExtra.leave(p);
            }

            @Override
            public void gauge(ServerPlayer p, float delta) {
                if (asleep(p)) comfort(p, delta);
            }
        });
        uses();
        attacks();
        words();
        SleepingKingdomExtra.init();
        SleepingKingdomRelics.init();
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || !here(level) || p.isSecondaryUseActive() && (p.getMainHandItem().getItem() instanceof BlockItem || p.getOffhandItem().getItem() instanceof BlockItem) || !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof BedBlock)) return InteractionResult.PASS;
            blink(p);
            return InteractionResult.SUCCESS;
        });
        BLOWS.keySet().forEach(b -> CombatSystem.ANSWERS.add(NS + ":" + b));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> player instanceof ServerPlayer p && here(level) && struck(p, p.serverLevel(), pos) ? InteractionResult.SUCCESS : InteractionResult.PASS);
        // The player's own game has to answer too, or it goes on and uses the lantern in the hand. One click may arrive twice: with a hit, and without.
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !Worldkeepers.ns(level).equals(NS) || !(entity instanceof WkMob mob)) return InteractionResult.PASS;
            boolean ours = named(mob, "guest") || named(mob, "courtier") || named(mob, "folding_bed");
            if (!(player instanceof ServerPlayer p)) return ours ? InteractionResult.SUCCESS : InteractionResult.PASS;
            if (!here(level)) return InteractionResult.PASS;
            return ours && hit == null ? InteractionResult.SUCCESS : touch(p, mob);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p) || !here(p.level()) || !asleep(p)) return true;
            p.setHealth(p.getMaxHealth() / 2);
            rise(p);
            Fx.popup(p.serverLevel(), p.getEyePosition(), "!", 0xFFFFFF, 1.6f);
            tell(p, "You wake with a start, at half health. Nothing is lost: fall asleep again to go on.");
            return false;
        });
        WkMob.RIDDLES.add(m -> shielded(m) != null);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer p && here(p.level()) && between(p) && source.getEntity() != null) return false;
            if (entity instanceof ServerPlayer p && here(p.level()) && source.is(DamageTypes.IN_WALL) && p.level().getGameTime() < SleepingKingdomExtra.turning) return false;
            if (!(entity instanceof WkMob mob) || !(source.getEntity() instanceof ServerPlayer p) || !here(mob.level())) return true;
            if (SleepingKingdomExtra.fluffed(mob, p)) return false;
            String why = shielded(mob);
            if (why == null) return true;
            if (mob.tickCount % 3 == 0) Fx.popup((ServerLevel) mob.level(), mob.getEyePosition(), why, 0xFFFFFF, .9f);
            if (mob.tickCount % 40 < 4) tell(p, hint(mob));
            return false;
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            UUID owner = owner(entity);
            if (owner != null && !(level.getServer().getPlayerList().getPlayer(owner) instanceof ServerPlayer p && asleep(p))) Sched.in(1, entity::discard);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            NOW.remove(handler.player.getUUID());
            ServerPlayer p = handler.player;
            boolean sleeping = asleep(p);
            Sched.in(2, () -> {
                if (!p.isAlive() || p.hasDisconnected() || !here(p.level())) return;
                if (sleeping && asleep(p)) rise(p);
                else if (!sleeping) unstick(p);
            });
        });
        // A new body starts counting its ticks at 0, so old deadlines would never pass.
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> NOW.remove(p.getUUID()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            body(server, handler.player.getUUID()).ifPresent(Entity::discard);
            SleepingKingdomExtra.leave(handler.player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (Map<?, ?> map : List.of(NOW, FOLLOW, CARRY, SPOT, LANE, WHISPERS, RINGS)) map.clear();
            WAKING.clear();
            knocker = queue = osbert = null;
            calm = looked = nods = tuck = 0;
            gateSeen = entered = false;
        });
        Hooks.onSignal((p, id, count) -> {
            if (id.startsWith(NS + ":wake_")) getUp(p, id.substring(NS.length() + 6));
        });
    }

    /** Whoever arrives looks at the one thing this world is about, wherever the seed has put it. step: how far from the middle of the hub towards it. */
    static void face(ServerPlayer p, String ns, String hub, String sight, double step) {
        if (p.hasDisconnected() || !p.isAlive() || !Worldkeepers.ns(p.level()).equals(ns)) return;
        WorldSystem.Site from = WorldSystem.site(p.server, ns + ":" + hub), to = WorldSystem.site(p.server, ns + ":" + sight);
        if (from == null || to == null || !from.center().closerThan(p.blockPosition(), 40)) return;
        Vec3 mid = Vec3.atBottomCenterOf(from.center()), d = Vec3.atBottomCenterOf(to.center()).subtract(mid).multiply(1, 0, 1).normalize(), at = p.position();
        // Westward the long step would end under the canvas over the beds.
        BlockPos b = safe(p.serverLevel(), BlockPos.containing(mid.add(d.scale(step < 0 && d.x < -.4 ? step / 2 : step)).add(0, 1, 0)));
        if (Math.abs(b.getY() - p.getBlockY()) < 6) at = Vec3.atBottomCenterOf(b);
        p.teleportTo(p.serverLevel(), at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), -9);
    }

    // --- where am I ---------------------------------------------------------------------------------------------------

    static int m() {
        return WorldSystem.mirror(NS);
    }

    static boolean here(net.minecraft.world.level.Level level) {
        return !level.isClientSide && Worldkeepers.ns(level).equals(NS);
    }

    static boolean dream(Entity e) {
        return dream(e.blockPosition());
    }

    static boolean dream(BlockPos pos) {
        return m() > 0 && pos.getX() > m() / 2;
    }

    /** The same place in the other layer. */
    static BlockPos other(BlockPos pos) {
        return pos.offset(dream(pos) ? -m() : m(), 0, 0);
    }

    static BlockPos awake(BlockPos pos) {
        return dream(pos) ? other(pos) : pos.immutable();
    }

    private static CompoundTag state(ServerPlayer p) {
        return Keeper.of(p).sub("eider");
    }

    static boolean asleep(ServerPlayer p) {
        return state(p).getBoolean("asleep");
    }

    private static Now now(ServerPlayer p) {
        return NOW.computeIfAbsent(p.getUUID(), k -> new Now());
    }

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    static boolean is(ServerLevel level, BlockPos pos, String id) {
        return level.getBlockState(pos).is(block(id));
    }

    static BlockPos point(ServerPlayer p, String name) {
        return WorldSystem.find(p.server, NS + ":" + name);
    }

    static boolean near(ServerPlayer p, BlockPos pos, String point, double r) {
        BlockPos at = point(p, point);
        return at != null && awake(at).closerThan(awake(pos), r);
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void sound(Entity at, SoundEvent sound, float pitch) {
        Fx.sound(at.level(), at.position(), sound, 1, pitch);
    }

    static List<WkMob> mobs(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(at, at).inflate(r), Entity::isAlive);
    }

    static boolean named(WkMob mob, String id) {
        return mob.contentId().equals(NS + ":" + id);
    }

    // --- falling asleep and waking up ---------------------------------------------------------------------------------

    /** Eyes closed: to the other side, whichever that is. */
    private static void blink(ServerPlayer p) {
        Now n = now(p);
        if (n.busy > p.tickCount || p.isPassenger() || m() == 0) return;
        boolean sleep = !asleep(p);
        int wait = sleep ? 4 : 4 + state(p).getInt("blankets") * 40;
        n.busy = p.tickCount + wait + 12;
        keepLoaded(p.serverLevel(), other(p.blockPosition()));
        if (!sleep && wait > 4) tell(p, "You have been tucked in. Struggling out ...");
        Sched.in(wait - 3, () -> Fx.flash(p, sleep ? 0xFFF3D98B : 0xFF2A3358, 9));
        sound(p, SoundEvents.WOOL_PLACE, .7f);
        Sched.in(wait, () -> {
            if (!p.isAlive() || p.hasDisconnected() || !here(p.level())) return;
            if (sleep && !asleep(p) && !dream(p)) lieDown(p, other(p.blockPosition()));
            else if (!sleep && asleep(p)) rise(p);
        });
    }

    /** Through a door that stands in both layers: nobody is sent back to where they lay down. */
    static void through(ServerPlayer p) {
        CompoundTag s = state(p);
        if (asleep(p)) {
            BlockPos at = awake(p.blockPosition());
            s.putDouble("x", at.getX() + .5);
            s.putDouble("y", at.getY());
            s.putDouble("z", at.getZ() + .5);
        }
        blink(p);
    }

    static void lieDown(ServerPlayer p, BlockPos to) {
        ServerLevel level = p.serverLevel();
        CompoundTag s = state(p);
        s.putBoolean("asleep", true);
        s.putDouble("x", p.getX());
        s.putDouble("y", p.getY());
        s.putDouble("z", p.getZ());
        s.putFloat("yaw", p.getYRot());
        s.putFloat("comfort", 0);
        s.putInt("blankets", 0);
        leaveBody(p, p.position());
        Vec3 from = p.position();
        move(p, to);
        crossed(p, from);
        if (!p.getInventory().hasAnyMatching(i -> List.of("dream_lantern", "bolster_roll").contains(BuiltInRegistries.ITEM.getKey(i.getItem()).getPath()))) Hooks.run(p, List.of("give:" + NS + ":dream_lantern*1"));
        int nights = s.getInt("nights");
        s.putInt("nights", nights + 1);
        if (nights < 3) Fx.title(p, Component.literal("You are asleep"), Component.literal("Right-click with the lantern, or on any bed, to wake up"), 10, 60, 20);
        learn(p, "dream", "Two sides", "This is the same land, dreamed. Your body stays where you lay down. Some people and things are only on this side, others only on the waking one. Right-click with the Dream Lantern to change sides. Pink sky: you dream. Dark blue sky: you are awake. In the dream you cannot die, you only wake up.");
        Hooks.signal(p, NS + ":asleep");
    }

    private static void leaveBody(ServerPlayer p, Vec3 at) {
        body(p.server, p.getUUID()).ifPresent(Entity::discard);
        WkMob body = MobSystem.spawn(p.serverLevel(), NS + ":own_body", BlockPos.containing(at));
        if (body == null) return;
        body.addTag("body:" + p.getUUID());
        body.setCustomName(Component.literal(p.getScoreboardName() + ", asleep"));
        body.setCustomNameVisible(true);
        body.setInvulnerable(true);
        body.setPersistenceRequired();
        body.setPos(at);
    }

    /** These fights send a player to and fro. Whoever lies far away would wake far away, so the body has walked after them. */
    private static void sleepwalk(ServerPlayer p, ServerLevel level) {
        BlockPos me = awake(p.blockPosition());
        if (at(p).closerThan(me, 28) || Stream.of(knocker, queue, osbert).noneMatch(b -> b != null && b.isAlive() && awake(b.blockPosition()).closerThan(me, 28))) return;
        Vec3 to = Vec3.atBottomCenterOf(safe(level, me));
        lay(p, to);
        leaveBody(p, to);
        tell(p, "Your body has walked here in its sleep. You wake up right here.");
    }

    /** A note about how this world works, once, in the moment it first matters. */
    private static void learn(ServerPlayer p, String id, String title, String text) {
        if (state(p).getBoolean("told_" + id)) return;
        state(p).putBoolean("told_" + id, true);
        StorySystem.toast(p, "learn", title, text, List.of());
    }

    /** Counts only while the story waits for it: what somebody did by chance before does not pass the step. */
    private static void expect(ServerPlayer p, String quest, String step, String signal) {
        if (Facts.questState.apply(p, NS + ":" + quest).equals("step:" + step)) Hooks.signal(p, NS + ":" + signal);
    }

    /** Back into the body, wherever it is now. */
    static void rise(ServerPlayer p) {
        CompoundTag s = state(p);
        BlockPos at = BlockPos.containing(s.getDouble("x"), s.getDouble("y") + .1, s.getDouble("z"));
        Keeper k = Keeper.of(p);
        long time = p.level().getGameTime();
        if (p.isShiftKeyDown() && dream(p) && k.flag(NS + ":wake_where_you_stand")) {
            if (time > s.getLong("stand")) {
                s.putLong("stand", time + 12000);
                at = awake(p.blockPosition());
            } else tell(p, "Back in your body. You can wake where you stand again in " + ((s.getLong("stand") - time) / 1200 + 1) + " minutes.");
        }
        end(p);
        Vec3 from = p.position();
        ServerLevel level = Worldkeepers.level(p.server, NS);
        p.setYRot(s.getFloat("yaw"));
        if (p.level() == level) move(p, at);
        crossed(p, from);
        if (s.getInt("nights") <= 3) Fx.title(p, Component.literal("Awake"), Component.literal("You are back where you lay down"), 5, 40, 15);
        learn(p, "awake", "You wake where you lay down", "However far you walk in the dream, you wake up in your body. So walk to a place awake first, then fall asleep there.");
        Hooks.signal(p, NS + ":awake");
        expect(p, "bed_forty_one", "wake", "back_in_bed");
    }

    /** Forgets the sleep without moving anybody. */
    private static void end(ServerPlayer p) {
        state(p).putBoolean("asleep", false);
        state(p).putFloat("comfort", 0);
        Now n = now(p);
        n.room = -1;
        n.paw = 0;
        CARRY.values().removeIf(p.getUUID()::equals);
        body(p.server, p.getUUID()).ifPresent(Entity::discard);
        Fx.gauge(p, 0);
    }

    private static void crossed(ServerPlayer p, Vec3 from) {
        Now n = now(p);
        n.tint = -1;
        n.door = true;
        if (n.glasses >= 0) tell(p, "Changed layers " + Math.min(4, ++n.glasses) + " of 4 times.");
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, asleep(p) ? 1.2f : .7f);
        Feats.count(p, NS + ":both_sides", 1);
        ServerLevel level = p.serverLevel();
        if (mobs(level, from, 8).stream().anyMatch(b -> named(b, "mare") && SPOT.containsKey(b.getUUID()) && SPOT.get(b.getUUID()).closerThan(from, 3.5))) Feats.earn(p, NS + ":good_morning");
        level.sendParticles(asleep(p) ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1, p.getZ(), 60, 1.6, 1, 1.6, .05);
        // Not every time, or whoever never stops switching could not be hurt at all.
        if (p.tickCount - n.jolt < 60 && n.jolt <= p.tickCount) return;
        n.jolt = p.tickCount;
        Vis.ring(level, p.position().add(0, .1, 0), 5, asleep(p) ? BUTTER : DUSK, 12);
        for (WkMob b : mobs(level, p.position(), 5)) {
            if (!hostile(b) || !Hooks.mayHurt(p, b)) continue;
            Vec3 d = b.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            if (!b.kind().equals("boss")) Fx.launch(b, d.scale(.8).add(0, .45, 0));
            b.stagger(25);
        }
    }

    /** The moment of crossing: nothing lands on somebody who is in neither layer. */
    static boolean between(ServerPlayer p) {
        int since = p.tickCount - now(p).jolt;
        return since >= 0 && since < 12;
    }

    private static void move(ServerPlayer p, BlockPos to) {
        ServerLevel level = p.serverLevel();
        // The side left behind holds the sleeper's body or a boss in mid-fight, and both are lost for the fight once their chunk unloads.
        keepLoaded(level, p.blockPosition());
        BlockPos at = safe(level, to);
        boolean same = at.equals(other(p.blockPosition()));
        Vec3 v = same ? p.getKnownMovement() : Vec3.ZERO;
        p.stopRiding();
        p.teleportTo(level, same ? p.getX() + at.getX() - p.getBlockX() : at.getX() + .5, at.getY(), same ? p.getZ() : at.getZ() + .5, p.getYRot(), p.getXRot());
        Fx.launch(p, v);
        p.resetFallDistance();
    }

    /** The nearest place with a floor and room for a person. The two layers differ, so the exact spot may be a wall or thin air. */
    static BlockPos safe(ServerLevel level, BlockPos to) {
        level.getChunkAt(to);
        for (int r = 0; r <= 6; r++)
            for (int dy = 0; dy <= 5; dy++)
                for (int up : dy == 0 ? new int[]{0} : new int[]{dy, -dy})
                    for (int x = -r; x <= r; x++)
                        for (int z = -r; z <= r; z++) {
                            BlockPos at = to.offset(x, up, z);
                            if (Math.max(Math.abs(x), Math.abs(z)) == r && stands(level, at)) return at;
                        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to);
    }

    /** After a crash the arena may have turned back under a player who logged out in the swapped blocks. */
    private static void unstick(ServerPlayer p) {
        if (p.hasDisconnected() || !here(p.level()) || p.isSpectator() || p.level().noCollision(p)) return;
        BlockPos at = safe(p.serverLevel(), p.blockPosition());
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, p.getYRot(), p.getXRot());
        p.resetFallDistance();
    }

    static boolean stands(ServerLevel level, BlockPos at) {
        BlockState floor = level.getBlockState(at.below());
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                && level.getFluidState(at).isEmpty() && !floor.getCollisionShape(level, at.below()).isEmpty() && floor.getCollisionShape(level, at.below()).max(Direction.Axis.Y) <= 1 && !floor.is(Blocks.CAMPFIRE) && !floor.is(Blocks.MAGMA_BLOCK);
    }

    private static UUID owner(Entity e) {
        return e.getTags().stream().filter(t -> t.startsWith("body:")).findFirst().map(t -> UUID.fromString(t.substring(5))).orElse(null);
    }

    private static Optional<Entity> body(MinecraftServer server, UUID owner) {
        ServerLevel level = Worldkeepers.level(server, NS);
        if (level == null) return Optional.empty();
        for (Entity e : level.getAllEntities()) if (e instanceof WkMob && e.getTags().contains("body:" + owner)) return Optional.of(e);
        return Optional.empty();
    }

    static void keepLoaded(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 5, pos.immutable());
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    private static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Now n = now(p);
        boolean asleep = asleep(p);
        int t = p.tickCount;
        if (t % 100 == 1) keepLoaded(level, asleep ? at(p) : other(p.blockPosition()));
        if (asleep != dream(p) && n.busy < t) {
            // Somebody else moved the player: a warp, a gate, a command.
            if (asleep) end(p);
            else move(p, awake(p.blockPosition()));
            asleep = false;
        }
        carry(p);
        if (asleep) sleeping(p, n, level);
        int tint = !asleep ? 0 : state(p).getFloat("comfort") >= 70 ? 0x3CF3D98B : 0x14F3D98B;
        if (tint != n.tint) Fx.tint(p, n.tint = tint);
        if (t % 10 == 0) {
            follow(level, p);
            footprints(level, p);
            thread(level, p, n);
        }
        if (t % 80 == 40 && wrongSide(p) instanceof String hint) tell(p, hint);
        if (t % 60 == 20 && n.hold == 0 && inFight(p) instanceof String hint) tell(p, hint);
        if (t % 20 == 0) {
            if (!asleep) tired(level, p);
            else sleepwalk(p, level);
            if (Math.abs(level.getGameTime() - looked) >= 20) bosses(level);
            glimmer(level, p, asleep);
        }
        fights(p, n, level, asleep);
        boolean door = is(level, p.blockPosition(), "elsewhere") || is(level, p.blockPosition().above(), "elsewhere");
        if (door && !n.door && n.busy < t) through(p);
        n.door = door;
        SleepingKingdomExtra.tick(p, level);
        if (n.glasses >= 0 && (p.isSprinting() || p.hurtTime > 0 || !p.onGround() && p.getDeltaMovement().y > .2)) {
            n.glasses = -1;
            Fx.popup(level, p.getEyePosition(), "CLINK", 0xCFE4EE, 1.4f);
            sound(p, SoundEvents.GLASS_BREAK, 1.2f);
            tell(p, "That was all twelve. The tray is back where it was.");
        }
        if (n.snores == 6 && t - n.lastSnore > 60) {
            n.snores = 0;
            Hooks.signal(p, NS + ":snore_choir");
            Fx.popup(level, p.getEyePosition().add(p.getLookAngle().scale(3)), "... and rest.", BUTTER, 1.3f);
            sound(p, SoundEvents.PLAYER_LEVELUP, .8f);
        }
    }

    private static BlockPos at(ServerPlayer p) {
        CompoundTag s = state(p);
        return BlockPos.containing(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
    }

    private static void comfort(ServerPlayer p, float delta) {
        CompoundTag s = state(p);
        s.putFloat("comfort", Math.clamp(s.getFloat("comfort") + delta, 0, 100));
    }

    private static void sleeping(ServerPlayer p, Now n, ServerLevel level) {
        comfort(p, 100f / 6000 * (p.isPassenger() || p.isShiftKeyDown() ? 3 : 1));
        float c = state(p).getFloat("comfort");
        if (p.tickCount % 10 == 0) Fx.gauge(p, c, c >= 70 ? "too comfortable" : c >= 30 ? "they like you" : "");
        if (n.room >= 0 && p.tickCount > n.roomEnd) {
            tell(p, "You doze off in the dream, which wakes you.");
            rise(p);
            return;
        }
        if (p.tickCount % 20 != 0) return;
        if (c >= 30) learn(p, "comfort", "Comfort", "The bar fills while you sleep. From 30 on, every nod counts twice. At 100 you end up in a cosy room: one thing in it is wrong, click it to wake up. Waking up empties the bar.");
        if (c >= 100 && n.room < 0 && !busy(p)) room(p, n, level);
        if (near(p, p.blockPosition(), "far_side", 4)) Hooks.signal(p, NS + ":at_far_side");
        if (near(p, p.blockPosition(), "bins", 6)) Hooks.signal(p, NS + ":at_bins");
        if (near(p, p.blockPosition(), "noon_heart", 6)) Hooks.signal(p, NS + ":at_noon_heart");
        BlockPos mine = at(p);
        WHISPERS.values().removeIf(w -> w.until < level.getGameTime());
        WHISPERS.forEach((pos, w) -> {
            if (pos.closerThan(p.blockPosition(), 24)) whisper(level, p, pos, w.what);
        });
        List<WkMob> round = mobs(level, Vec3.atCenterOf(mine), 10);
        boolean guarded = busy(p) || round.stream().anyMatch(b -> named(b, "bolster_hound"));
        for (WkMob mob : round) if (hostile(mob) && mob.getTarget() == null && !guarded) mob.getNavigation().moveTo(mine.getX() + .5, mine.getY(), mine.getZ() + .5, 1);
        n.paw = !guarded && round.stream().anyMatch(b -> hostile(b) && b.distanceToSqr(Vec3.atCenterOf(mine)) < 7) ? n.paw + 1 : 0;
        if (n.paw == 2) tell(p, "A creature is clawing at your sleeping body. You wake up in a moment.");
        if (n.paw >= 5) rise(p);
    }

    /** Somebody in the middle of a boss fight, the tournament or the flight of the castle is not called away. A boss sleeps until its fight begins; it need not have a target, the player may be on the other side. */
    static boolean busy(ServerPlayer p) {
        if (SleepingKingdomExtra.playing(p)) return true;
        for (int side : new int[]{0, dream(p) ? -m() : m()}) if (mobs(p.serverLevel(), p.position().add(side, 0, 0), 40).stream().anyMatch(b -> b.kind().endsWith("boss") && b.state() != WkMob.State.SLEEP && b.state() != WkMob.State.KNEEL)) return true;
        return false;
    }

    private static boolean hostile(WkMob mob) {
        return mob.kind().equals("mob") && Content.str(mob.json(), "mood", "").equals("hostile");
    }

    /** A hundred Comfort: a room with your chair in it, and one thing that is wrong. */
    private static void room(ServerPlayer p, Now n, ServerLevel level) {
        WorldSystem.Site gate = WorldSystem.site(p.server, NS + ":nightgate");
        if (gate == null) return;
        BlockPos zero = gate.center().offset(m(), 0, 0);
        level.getChunkAt(zero);
        n.room = p.getRandom().nextInt(ROOM.length);
        n.roomEnd = p.tickCount + 600;
        for (int i = 0; i < ROOM.length; i++) {
            BlockPos at = zero.offset(ROOM[i].rotate(gate.rotation()));
            BlockState old = level.getBlockState(at);
            Block now = i == n.room ? block("wrong_" + ROOM_THINGS[i]) : block(switch (ROOM_THINGS[i]) {
                case "clock" -> "mantel_clock";
                case "vase" -> "china_vase";
                default -> "portrait";
            });
            level.setBlock(at, now.withPropertiesOf(old), 2);
        }
        Fx.flash(p, 0xFFFFF3D0, 20);
        move(p, zero.offset(new BlockPos(22, -8, -24).rotate(gate.rotation())));
        Fx.title(p, Component.literal("There you are"), Component.literal("Your chair, your cake. One thing here is wrong. Click it."), 10, 60, 20);
    }

    private static void whisper(ServerLevel level, ServerPlayer p, BlockPos pos, String what) {
        Vec3 at = Vec3.atCenterOf(pos);
        ParticleOptions dust = what.contains("water") || what.contains("minnow") ? ParticleTypes.FALLING_WATER : what.contains("bell") ? ParticleTypes.NOTE : ParticleTypes.WAX_ON;
        level.sendParticles(dust, at.x, at.y + 4, at.z, 20, 5, 1, 5, 0);
        if (what.contains("bell")) mobs(level, at, 16).stream().filter(SleepingKingdom::hostile).forEach(b -> b.stagger(15));
        else if (what.contains("candle") || what.contains("torch") || what.contains("lantern") || what.contains("nightlight")) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        else if (what.contains("water")) p.clearFire();
        else if (what.contains("cake") || what.contains("toast")) comfort(p, 1);
    }

    private static void carry(ServerPlayer p) {
        UUID who = CARRY.get(p.getUUID());
        if (who == null) return;
        ServerPlayer friend = p.server.getPlayerList().getPlayer(who);
        Entity body = friend == null ? null : body(p.server, who).orElse(null);
        if (body == null || asleep(p)) {
            CARRY.remove(p.getUUID());
            return;
        }
        body.setPos(p.getX(), p.getY() + 1.9, p.getZ());
        body.setYRot(p.getYRot());
        if (p.onGround()) lay(friend, p.position());
        if (p.isShiftKeyDown()) {
            CARRY.remove(p.getUUID());
            body.setPos(p.position());
        }
    }

    private static void lay(ServerPlayer owner, Vec3 at) {
        CompoundTag s = state(owner);
        s.putDouble("x", at.x);
        s.putDouble("y", at.y);
        s.putDouble("z", at.z);
    }

    private static InteractionResult touch(ServerPlayer p, WkMob mob) {
        ItemStack held = p.getMainHandItem();
        String item = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        UUID owner = owner(mob);
        if (owner != null) {
            if (owner.equals(p.getUUID()) || CARRY.containsValue(owner) || p.server.getPlayerList().getPlayer(owner) == null) return InteractionResult.SUCCESS;
            CARRY.put(p.getUUID(), owner);
            tell(p, "Heavier than they look. Sneak to put them down.");
            return InteractionResult.SUCCESS;
        }
        if (named(mob, "guest") || named(mob, "courtier")) {
            boolean stay = p.getUUID().equals(FOLLOW.get(mob.getUUID()));
            if (stay) FOLLOW.remove(mob.getUUID());
            else FOLLOW.put(mob.getUUID(), p.getUUID());
            mob.say(stay ? "I shall wait here, then." : named(mob, "courtier") ? "The window? What about the window?" : "After you. Is there cake?");
            return InteractionResult.SUCCESS;
        }
        if (named(mob, "folding_bed")) {
            Fx.popup(p.serverLevel(), mob.getEyePosition(), "SNAP", 0xFFCC00, 1.5f);
            mob.strike(p, 1);
            return InteractionResult.SUCCESS;
        }
        if (item.equals(NS + ":blanket") && (named(mob, "overtired") || named(mob, "drape"))) {
            if (!p.hasInfiniteMaterials()) held.shrink(1);
            Fx.popup(p.serverLevel(), mob.getEyePosition(), "TUCKED IN", BUTTER, 1.2f);
            mob.sit(40);
            Hooks.signal(p, NS + ":tucked");
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static void follow(ServerLevel level, ServerPlayer p) {
        if (followers(p) >= 3) expect(p, "bed_forty_one", "guests", "three_follow");
        FOLLOW.entrySet().removeIf(e -> {
            if (!e.getValue().equals(p.getUUID())) return false;
            Entity mob = level.getEntity(e.getKey());
            if (mob == null) return !asleep(p);
            double d = mob.distanceTo(p);
            if (mob instanceof WkMob w && d > 3 && d < 48) w.getNavigation().moveTo(p, 1.25);
            return false;
        });
    }

    private static int followers(ServerPlayer p) {
        return (int) FOLLOW.entrySet().stream().filter(e -> e.getValue().equals(p.getUUID()) && p.serverLevel().getEntity(e.getKey()) instanceof WkMob w && w.isAlive() && w.distanceTo(p) < 48).count();
    }

    /** Friends in the other layer show as warm footprints, or as something white that walks about. */
    private static void footprints(ServerLevel level, ServerPlayer p) {
        boolean asleep = asleep(p);
        Vec3 at = p.position().add(asleep ? -m() : m(), .1, 0);
        for (ServerPlayer o : level.players()) if (o != p && asleep(o) != asleep && o.position().closerThan(at, 48)) level.sendParticles(o, asleep ? ParticleTypes.SMALL_FLAME : ParticleTypes.CLOUD, false, at.x, at.y + (asleep ? 0 : 1), at.z, asleep ? 2 : 8, .12, asleep ? 0 : .5, .12, 0);
    }

    /** The dream lantern shows, awake, what is only dreamed. */
    private static void glimmer(ServerLevel level, ServerPlayer p, boolean asleep) {
        if (asleep || !(p.isHolding(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(NS + ":dream_lantern")))) return;
        BlockPos mid = other(p.blockPosition());
        if (!level.hasChunkAt(mid)) return;
        for (BlockPos at : BlockPos.betweenClosed(mid.offset(-9, -3, -9), mid.offset(9, 4, 9))) if (level.hasChunkAt(at) && is(level, at, "hearsay")) level.sendParticles(p, ParticleTypes.WAX_ON, false, at.getX() - m() + .5, at.getY() + 1.05, at.getZ() + .5, 1, .3, 0, .3, 0);
    }

    /** The Overtired: loud and bright makes them quick. */
    private static void tired(ServerLevel level, ServerPlayer p) {
        boolean bright = p.getMainHandItem().getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 7 || p.getOffhandItem().getItem() instanceof BlockItem o && o.getBlock().defaultBlockState().getLightEmission() > 7;
        double add = (p.isSprinting() ? .5 : 0) + (bright ? .5 : 0) - (p.isShiftKeyDown() ? .5 : .15);
        for (WkMob mob : mobs(level, p.position(), 20)) {
            if (named(mob, "mare") && mob.isInvisible() && mob.windup().isEmpty() && !SPOT.containsKey(mob.getUUID())) mob.setInvisible(false);
            AttributeInstance speed = named(mob, "overtired") ? mob.getAttribute(Attributes.MOVEMENT_SPEED) : null;
            if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(TIRED, add, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    // --- nods ---------------------------------------------------------------------------------------------------------

    /** Guests round a dreamed thing nod one after the other. With enough of them, done runs. */
    private static void vouch(ServerPlayer p, BlockPos pos, int need, Runnable done) {
        ServerLevel level = p.serverLevel();
        Now n = now(p);
        if (n.busy > p.tickCount) return;
        int worth = state(p).getFloat("comfort") >= 30 ? 2 : 1;
        List<WkMob> crowd = mobs(level, Vec3.atCenterOf(pos), 10).stream().filter(b -> b instanceof WkNpc || named(b, "guest") || named(b, "courtier") || named(b, "house_cat")).toList();
        int friends = (int) level.players().stream().filter(o -> o != p && asleep(o) && o.blockPosition().closerThan(pos, 10)).count(), have = crowd.size() * worth + friends;
        if (have < need) {
            // Where nobody is left to ask, somebody comes to look.
            long round = mobs(level, Vec3.atCenterOf(pos), 40).stream().filter(b -> named(b, "guest") || named(b, "courtier")).count() * worth;
            for (; round < need; round += worth) {
                double a = p.getRandom().nextDouble() * Math.PI * 2;
                MobSystem.spawn(level, NS + ":guest", safe(level, pos.offset((int) (Math.cos(a) * 13), 0, (int) (Math.sin(a) * 13))));
            }
            tell(p, have + " of " + need + " nods. Right-click guests so that they follow you, and bring them here" + (worth == 1 ? ". From 30 Comfort on each counts twice." : "."));
            return;
        }
        n.busy = p.tickCount + 12 * crowd.size() + 10;
        for (int i = 0; i < crowd.size(); i++) {
            WkMob who = crowd.get(i);
            int k = i;
            Sched.in(2 + i * 12, () -> {
                if (!who.isAlive()) return;
                if (k < 3) who.say(OPINIONS[Math.floorMod(who.getId() + k, OPINIONS.length)]);
                Fx.popup(level, who.getEyePosition().add(0, .5, 0), "NOD", BUTTER, 1);
                Fx.sound(level, who.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1, .8f + k * .08f);
            });
        }
        Sched.in(6 + crowd.size() * 12, done);
    }

    private static List<BlockPos> connected(ServerLevel level, BlockPos from, String id, int max) {
        Set<BlockPos> seen = new LinkedHashSet<>(List.of(from.immutable()));
        Deque<BlockPos> open = new ArrayDeque<>(seen);
        while (!open.isEmpty() && seen.size() < max) {
            BlockPos at = open.poll();
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockPos next = q.immutable();
                if (!seen.contains(next) && is(level, next, id)) {
                    seen.add(next);
                    open.add(next);
                }
            }
        }
        return List.copyOf(seen);
    }

    private static boolean hearsay(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (pos == null || !dream(pos)) return true;
        List<BlockPos> all = connected(level, pos, "hearsay", 160);
        boolean noon = near(p, pos, "noon_gate", 14);
        int need = noon ? 9 : all.size() <= 24 ? 3 : all.size() <= 64 ? 5 : 9;
        vouch(p, pos, need, () -> {
            if (noon) noon(p.server);
            else for (BlockPos at : all) {
                if (!is(level, at, "hearsay")) continue;
                level.setBlock(at, block("settled").defaultBlockState(), 3);
                BlockPos real = awake(at);
                level.getChunkAt(real);
                if (level.getBlockState(real).canBeReplaced()) level.setBlock(real, block("settled").defaultBlockState(), 3);
            }
            Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1.5, 0), "SETTLED", BUTTER, 1.8f);
            Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BELL_RESONATE, 1, 1.2f);
            tell(p, "That is agreed, then. It is there on both sides.");
            Hooks.signal(p, NS + ":three_follow");
            Hooks.signal(p, NS + ":settled");
            if (need < 9) return;
            Hooks.signal(p, NS + ":nodded_nine");
            Hooks.run(p, List.of("give:" + NS + ":nod*1"));
        });
        return true;
    }

    /** The garden opens for nine nods, or for a small live flame beside the cradle. */
    private static void noon(MinecraftServer server) {
        ServerLevel level = Worldkeepers.level(server, NS);
        BlockPos gate = WorldSystem.find(server, NS + ":noon_gate");
        Facts.set(server, NS + ":noon", "open");
        if (gate == null || level == null) return;
        BlockPos at = dream(gate) ? gate : other(gate);
        level.getChunkAt(at);
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-8, -2, -8), at.offset(8, 10, 8))) if (is(level, q, "hearsay")) level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
    }

    /** A step has one light. Where several places would do, it goes on to the next that is open. */
    static void aim(ServerLevel level) {
        MinecraftServer s = level.getServer();
        aim(s, "whom_to_wake", "wake", false, "cuthbert", "millers_pillow", "enoch", "enoch_bed", "maud", "maud_bed", "winifred", "winifred_bed", "ambrose", "ambrose_bed");
        aim(s, "kings_house", "inside", true, "cuthbert", "way_water", "ambrose", "way_cellar", "winifred", "way_back");
        for (int i = 0; i < SLEEPERS.length; i++) {
            String who = SLEEPERS[i];
            if (!Facts.get(s, NS + ":" + who).equals("awake") || level.players().stream().allMatch(p -> Keeper.of(p).flag(NS + ":recalled_" + who))) continue;
            pin("what_they_remember", "listen", "kitchen_" + (i + 1));
            break;
        }
        BlockPos hall = WorldSystem.find(s, NS + ":hall"), pantry = WorldSystem.find(s, NS + ":pantry");
        ServerPlayer in = hall == null || pantry == null ? null : level.getPlayers(p -> !dream(p) && p.blockPosition().closerThan(hall, 110)).stream().findFirst().orElse(null);
        if (in == null) entered = false;
        else {
            for (String way : List.of("way_water", "way_cellar", "way_back")) entered |= WorldSystem.find(s, NS + ":" + way) instanceof BlockPos w && w.closerThan(in.blockPosition(), 8);
            boolean low = in.getBlockY() < pantry.getY() + 4;
            if (entered) pin("kings_house", "inside", low ? "stairs_below" : "hall");
            pin("housekeeping_book", "book", low ? "pantry" : "stairs_above");
        }
        pin("not_yet", "knocker", knocker != null && knocker.phase() == 1 && calm < level.getGameTime() ? "cupboard" : "belfry_top");
        pin("shut_gate", "queue", queue != null && queue.phase() > 0 ? "shut_gate_leaf" : "shut_gate");
        pin("kings_house", "king", osbert != null && osbert.phase() > 0 ? "queens_lamp" : "hall");
        int knob = SleepingKingdomExtra.knob();
        pin("housekeeping_book", "sky", knob == 0 ? "hall" : "knob_" + knob);
        pin("dont_wake_the_house", "carry", NOW.values().stream().anyMatch(n -> n.glasses >= 0) ? "tray_end" : "tray_start");
        pin("snore_choir", "hum", "snore_" + Math.min(6, 1 + NOW.values().stream().mapToInt(n -> n.snores).max().orElse(0)));
        for (int i = 1; i <= 4; i++) {
            BlockPos peg = WorldSystem.find(s, NS + ":peg_" + i);
            if (peg == null || NOW.values().stream().anyMatch(n -> n.thread.stream().anyMatch(b -> b.closerThan(peg, 3)))) continue;
            pin("dark_blue_cloth", "thread", "peg_" + i);
            break;
        }
    }

    private static void pin(String quest, String step, String place) {
        for (JsonObject o : Content.objects(Content.get("quests", NS + ":" + quest), "steps")) if (Content.str(o, "id", "").equals(step)) o.addProperty("pin", NS + ":" + place);
    }

    private static void aim(MinecraftServer s, String quest, String step, boolean up, String... places) {
        for (int i = 0; i < places.length; i += 2) {
            if (Facts.get(s, NS + ":" + places[i]).equals("awake") != up) continue;
            pin(quest, step, places[i + 1]);
            return;
        }
    }

    /** The light stands in both layers, the person only in one. */
    static String wrongSide(ServerPlayer p) {
        String tracked = Keeper.of(p).tag().getString("tracked");
        for (JsonObject quest : Content.objects(Content.file(NS), "quests"))
            if (tracked.isEmpty() || tracked.equals(Content.str(quest, "id", ""))) for (JsonObject o : Content.objects(quest, "steps")) {
                String pin = Content.str(o, "pin", "");
                GlobalPos home = MobSystem.home(p.server, pin);
                if (home == null || home.dimension() != p.level().dimension() || dream(home.pos()) == dream(p) || !awake(home.pos()).closerThan(awake(p.blockPosition()), 7)) continue;
                if (List.of(Facts.questState.apply(p, Content.str(quest, "id", "")).split("\\|")).contains("step:" + Content.str(o, "id", "")))
                    return dream(p) ? "Not on this side. Right-click with the Dream Lantern to wake up." : "Not on this side. Right-click with the Dream Lantern to fall asleep.";
            }
        return null;
    }

    // --- what the step says about the side one is on --------------------------------------------------------------------

    private static final String[] SLEEPERS = {"cuthbert", "ambrose", "winifred", "maud", "enoch"};
    private static final Map<String, String> LIES = Map.of("cuthbert", "Cuthbert the miller, upstairs in the Weir Mill", "enoch", "Enoch the lamplighter, on a terrace in Lull", "maud", "Maud the hedger, in the middle of the hedge maze", "winifred", "Winifred the nurse, at the foot of the tallest pine", "ambrose", "Ambrose the mason, up on the viaduct");
    private static final String SLEEP = "You are awake: right-click with the Dream Lantern to fall asleep", WAKE = "You are asleep: right-click with the Dream Lantern to wake up";

    private static void says(String step, Function<ServerPlayer, String> more) {
        Hooks.STEPS.put(NS + ":" + step, p -> {
            String s = here(p.level()) ? more.apply(p) : "";
            return s.isEmpty() ? "" : "(" + s + ")";
        });
    }

    /** What is only dreamed, or only there awake. */
    private static String side(ServerPlayer p, String step, boolean dream) {
        if (asleep(p) == dream) return "";
        if (!dream) return WAKE + ", back where you lay down";
        String[] q = step.split(" ");
        for (JsonObject o : Content.objects(Content.get("quests", NS + ":" + q[0]), "steps")) {
            if (!Content.str(o, "id", "").equals(q[1])) continue;
            String pin = Content.str(o, "pin", "");
            GlobalPos home = MobSystem.home(p.server, pin);
            BlockPos at = home != null ? home.pos() : WorldSystem.find(p.server, pin);
            if (at != null && !awake(at).closerThan(p.blockPosition(), 60)) return "Walk to the marker awake, then right-click with the Dream Lantern to fall asleep there";
        }
        return SLEEP;
    }

    /** In a fight the box on the left only names the boss, so what to do now stands over the hotbar. */
    static String inFight(ServerPlayer p) {
        WkMob[] bosses = {knocker, queue, osbert};
        String[] steps = {"not_yet knocker", "shut_gate queue", "kings_house king"};
        for (int i = 0; i < 3; i++) {
            WkMob b = bosses[i];
            if (b == null || !b.isAlive() || !awake(b.blockPosition()).closerThan(awake(p.blockPosition()), 40)) continue;
            if (b.state() == WkMob.State.SIT) return "Asleep: nothing hurts it now. Smash the lights around it to wake it up.";
            String s = Hooks.STEPS.get(NS + ":" + steps[i]).apply(p);
            if (!s.isEmpty() && (b.phase() > 0 || dream(b) != dream(p))) return s.substring(1, s.length() - 1) + ".";
        }
        return null;
    }

    private static void words() {
        for (String s : List.of("bed_forty_one talk", "bed_forty_one report", "the_minnow pillow", "not_yet climb", "not_yet thanks", "whom_to_wake supper", "what_they_remember listen", "what_they_remember tell", "shut_gate gate", "kings_house house", "kings_house inside", "housekeeping_book book",
                "housekeeping_book decide", "breakfast eat", "dark_blue_cloth show", "ivys_bed ask", "ivys_bed pillow", "sixty_beds push", "how_tall_we_were awake", "bed_nine read", "bed_nine nine")) says(s, p -> side(p, s, false));
        for (String s : List.of("bed_forty_one cross", "the_minnow commodore", "shut_gate sheet", "ivys_bed tell", "the_bins look", "the_bins persuade", "how_tall_we_were dream", "the_warm_one gate", "the_warm_one heart", "pillow_fight ring", "next_room climb", "next_room beard",
                "next_room dream")) says(s, p -> side(p, s, true));
        says("bed_forty_one guests", p -> asleep(p) ? followers(p) + " of 3 follow you" : SLEEP);
        says("bed_forty_one nods", p -> !asleep(p) ? SLEEP : followers(p) < 3 ? "Only " + followers(p) + " of 3 follow you: right-click more guests" : "");
        says("whom_to_wake wake", p -> {
            if (asleep(p)) return WAKE;
            if (StorySystem.count(p, NS + ":knockers_pole") == 0) return "You have no pole: Elias has a spare one, up in the Old Belfry";
            for (String who : List.of("cuthbert", "enoch", "maud", "winifred", "ambrose")) if (!Facts.get(p.server, NS + ":" + who).equals("awake")) return "At the marker: " + LIES.get(who);
            return "";
        });
        says("not_yet knocker", p -> {
            if (knocker == null || knocker.phase() != 1) return side(p, "not_yet knocker", true);
            if (calm < p.level().getGameTime()) return asleep(p) ? "He has grown, nothing hurts him. " + WAKE : "Right-click the tied cupboard at the marker";
            return asleep(p) ? "He is small now: hit him" : "He is small now. " + SLEEP;
        });
        says("shut_gate queue", p -> {
            int phase = queue == null ? 0 : queue.phase();
            if (phase != 1 || gateSeen) return asleep(p) ? WAKE : phase == 2 ? "Nothing hurts Nan: right-click the gate three times to push with her" : "";
            return !asleep(p) ? "Arms linked, nothing hurts them. " + SLEEP : followers(p) < 3 ? "Right-click three guests so that they follow you, " + followers(p) + " of 3" : "Lead them to the gate and right-click it";
        });
        says("kings_house king", p -> {
            int phase = osbert == null ? 0 : osbert.phase();
            if (phase != 1 || nods >= 9) return asleep(p) ? WAKE : phase == 2 ? "Or right-click the lamp at the marker and stay beside it for 10 seconds" : phase == 0 ? "Stay near a burning candle" : "Hit him";
            return asleep(p) ? "Right-click the courtiers so that they follow you, lead them to the lamp at the marker and right-click it, " + nods + " of 9 nods" : "Hands catch every blow. " + SLEEP;
        });
        says("housekeeping_book sky", p -> SleepingKingdomExtra.knob() > 0 ? "Right-click the golden bed knob at the marker" : asleep(p) ? WAKE : "");
        says("dont_wake_the_house carry", p -> now(p).glasses < 0 ? "" : "Sides changed: " + Math.min(4, now(p).glasses) + " of 4");
        says("snore_choir hum", p -> asleep(p) ? WAKE : now(p).snores + " of 6");
        says("both_bells ring", p -> {
            Ring r = RINGS.values().stream().filter(o -> o.until > p.level().getGameTime()).findFirst().orElse(null);
            return r == null ? "" : r.dream == asleep(p) ? "Quick: right-click with the Dream Lantern to change sides" : "Quick: ring the same bell now";
        });
    }

    /** One of the five gets up, and what they held lets go. */
    private static void getUp(ServerPlayer p, String who) {
        String fact = NS + ":" + who;
        if (Facts.get(p.server, fact).equals("awake") || !WAKING.add(who)) return;
        ServerLevel level = p.serverLevel();
        Fx.popup(level, p.getEyePosition().add(p.getLookAngle().scale(2)), "GOOD MORNING", BUTTER, 1.6f);
        Fx.shake(level, p.position(), 60, 1.2f, 40);
        sound(p, SoundEvents.BELL_BLOCK, .8f);
        for (ServerPlayer o : level.players()) if (o.closerThan(p, 120)) o.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false));
        Sched.in(30, () -> {
            WAKING.remove(who);
            if (Facts.get(p.server, fact).equals("awake")) return;
            Facts.set(p.server, fact, "awake");
            Hooks.signal(p, NS + ":woken");
        });
    }

    /** A blow at one of these does what a hand would do. */
    private static final Map<String, String> BLOWS = Map.ofEntries(Map.entry("wrong_clock", "wrong"), Map.entry("wrong_vase", "wrong"), Map.entry("wrong_portrait", "wrong"),
            Map.entry("mantel_clock", "not_wrong"), Map.entry("china_vase", "not_wrong"), Map.entry("portrait", "not_wrong"), Map.entry("gate_leaf", "gate"), Map.entry("bed_knob", "tuck"),
            Map.entry("moon_knocker", "knock"), Map.entry("watch_bell", "bell"), Map.entry("dumb_bell", "dumb_bell"), Map.entry("teacup_bell", "tournament"));

    /** True: the block stays whole. */
    private static boolean struck(ServerPlayer p, ServerLevel level, BlockPos pos) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        String use = id.getNamespace().equals(NS) ? BLOWS.get(id.getPath()) : null;
        if (use == null) return false;
        boolean guess = use.endsWith("wrong");
        // Arrows and bolts come from any distance. They may ring a bell, but not push a gate.
        if (guess ? !asleep(p) || now(p).room < 0 : !use.endsWith("bell") && !pos.closerToCenterThan(p.position(), 7)) return false;
        Hooks.USES.get(NS + ":" + use).use(p, level, pos, p.getMainHandItem());
        return guess;
    }

    // --- things to use ------------------------------------------------------------------------------------------------

    static void use(String id, Hooks.Use use) {
        Hooks.use(NS + ":" + id, use);
    }

    private static boolean at(ServerPlayer p, BlockPos pos, Consumer<BlockPos> then) {
        if (pos != null) then.accept(pos);
        return true;
    }

    private static String path(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    private static boolean has(ServerPlayer p, String item) {
        return StorySystem.count(p, NS + ":" + item) > 0;
    }

    /** At the miller's table, while the story waits for it, the minnow in the bag is meant, whatever the hand holds. */
    private static boolean minnow(ServerPlayer p, BlockPos b) {
        return has(p, "minnow_jar") && near(p, b, "millers_pillow", 6) && Facts.questState.apply(p, NS + ":the_minnow").equals("step:pillow");
    }

    private static void uses() {
        use("lantern", (p, level, pos, stack) -> {
            // Guests walk: a click that just misses one must not end the dream.
            if (asleep(p) && Facts.questState.apply(p, NS + ":bed_forty_one").contains("step:guests")) for (WkMob g : level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(4.5), m -> named(m, "guest"))) {
                if (p.getLookAngle().dot(g.getEyePosition().subtract(p.getEyePosition()).normalize()) < .7) continue;
                tell(p, "Right-click the guest itself. To wake up, turn away from the guests first.");
                return true;
            }
            if (here(level)) blink(p);
            else tell(p, "Not here. This is somebody else's evening.");
            return true;
        });
        use("hearsay", (p, level, pos, stack) -> hearsay(p, level, pos));
        use("bobbin", (p, level, pos, stack) -> {
            now(p).thread.clear();
            tell(p, "You let go of the thread.");
            return true;
        });
        use("blanket", (p, level, pos, stack) -> {
            tell(p, "Right-click one of the Overtired with it, or a Drape. Nobody else is overdue.");
            return true;
        });
        use("sleeper", (p, level, pos, stack) -> at(p, pos, b -> {
            Fx.popup(level, Vec3.atCenterOf(b).add(0, .9, 0), SNORES[p.getRandom().nextInt(SNORES.length)], DUSK, .8f);
            if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("knockers_pole")) tell(p, "Not this one. Not without asking everybody.");
        }));
        use("bedside", (p, level, pos, stack) -> at(p, pos, b -> {
            if (!here(level)) tell(p, "A table by a bed. Sweet dreams.");
            else if (dream(b)) tell(p, "In here it is only a table. Wake up, and set your thing down out there.");
            else if (stack.isEmpty() && !minnow(p, b)) tell(p, "Hold something and set it down here. It goes into their dream, larger.");
            else {
                String what = minnow(p, b) ? "minnow_jar" : path(stack);
                WHISPERS.put(other(b), new Whisper(what, level.getGameTime() + 2400));
                Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), "psst", BUTTER, 1);
                level.sendParticles(ParticleTypes.ENCHANT, b.getX() + .5, b.getY() + 1.3, b.getZ() + .5, 30, .4, .3, .4, .2);
                tell(p, "Whispered. For two minutes it is in there, and it is big.");
                Hooks.signal(p, NS + ":whisper");
                if (what.equals("minnow_jar")) Hooks.signal(p, NS + ":whisper_minnow_jar");
                if (what.equals("living_flame") && near(p, b, "percy_table", 6)) noon(p.server);
            }
        }));
        use("pull_sheet", (p, level, pos, stack) -> at(p, pos, b -> {
            if (!here(level)) {
                level.destroyBlock(b, true, p);
                return;
            }
            for (BlockPos q : connected(level, b, "dust_sheet", 600)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            level.sendParticles(ParticleTypes.CLOUD, b.getX() + .5, b.getY() + 1, b.getZ() + .5, 80, 3, 2, 3, .02);
            Fx.popup(level, Vec3.atCenterOf(b).add(0, 1.5, 0), "FWUMP", 0xE8E2D4, 1.7f);
            Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.WOOL_BREAK, 1.5f, .5f);
            if (!dream(b)) return;
            comfort(p, -20);
            tell(p, "We don't pull at things, dear.");
            MobSystem.spawn(level, NS + ":host", safe(level, b.offset(6, 0, 4)));
            if (near(p, b, "shut_gate_leaf", 24)) Hooks.signal(p, NS + ":gate_sheet");
        }));
        use("peg", (p, level, pos, stack) -> at(p, pos, b -> peg(p, level, b)));
        use("candle", (p, level, pos, stack) -> at(p, pos, b -> {
            if (!is(level, b, "snuffed_candle")) return;
            level.setBlock(b, block("standing_candle").defaultBlockState(), 3);
            Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.FLINTANDSTEEL_USE, 1, 1);
        }));
        use("queens_lamp", (p, level, pos, stack) -> at(p, pos, b -> {
            if (dream(b)) court(p, level, b);
            else if (osbert != null && osbert.phase() >= 2) {
                now(p).hold = 1;
                tell(p, "Hold it steady. Stay by the window.");
            } else tell(p, osbert != null && osbert.getTarget() != null ? "He will not let you near it. Not yet." : "Still lit. Somebody trims it every night.");
        }));
        use("bell", (p, level, pos, stack) -> at(p, pos, b -> bell(p, level, b)));
        use("dumb_bell", (p, level, pos, stack) -> at(p, pos, b -> {
            if (!has(p, "bell_clapper")) {
                Fx.popup(level, Vec3.atCenterOf(b), "(nothing)", 0xA9A6A0, 1);
                tell(p, "The seventh bell has no clapper. Somebody saw to that.");
                return;
            }
            Fx.popup(level, Vec3.atCenterOf(b), "DONNNG", 0xFFCC00, 2);
            Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.BELL_BLOCK, 3, .5f);
            Fx.shake(level, Vec3.atCenterOf(b), 40, 1.5f, 30);
            if (dream(b) && Facts.get(p.server, NS + ":elias").equals("free")) MobSystem.wake(p, NS + ":knocker_up");
            else tell(p, "In the dream, that would fetch him.");
        }));
        use("cupboard", (p, level, pos, stack) -> at(p, pos, b -> {
            if (dream(b)) tell(p, "Empty on this side. Wake up and right-click the cupboard again: awake he is small, and still in it.");
            else if (knocker == null || knocker.phase() != 1) tell(p, "Something small is breathing in there. The note says: Not yet.");
            else {
                calm = level.getGameTime() + 700;
                Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), "(sip)", BUTTER, 1.2f);
                tell(p, "You set tea and slippers by his ear. Fall asleep again and hit him: he stays small for 35 seconds.");
                knocker.say("... Is that tea?");
                knocker.stagger(60);
            }
        }));
        use("gate", (p, level, pos, stack) -> at(p, pos, b -> gate(p, level, b)));
        use("complaints", (p, level, pos, stack) -> {
            tell(p, COMPLAINTS[p.getRandom().nextInt(COMPLAINTS.length)]);
            Hooks.signal(p, NS + ":complaint");
            return true;
        });
        use("door_frame", (p, level, pos, stack) -> at(p, pos, b -> {
            tell(p, dream(b) ? "\"Percy, seven.\" \"Percy, eight.\" The line for eight is still wet." : "\"Percy, seven.\" In pencil, two hundred years old, by somebody with a knotted cord. He was one night old.");
            Hooks.signal(p, NS + (dream(b) ? ":frame_dream" : ":frame_awake"));
        }));
        use("snore", (p, level, pos, stack) -> at(p, pos, b -> snore(p, level, b)));
        use("low_bed", (p, level, pos, stack) -> at(p, pos, b -> shove(p, level, b)));
        use("tray", (p, level, pos, stack) -> at(p, pos, b -> {
            Now n = now(p);
            if (near(p, b, "tray_end", 4) && n.glasses >= 0) {
                if (n.glasses < 4) tell(p, "Four times through the other side, she said. That was " + n.glasses + ".");
                else {
                    n.glasses = -1;
                    Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), "NOT A CLINK", BUTTER, 1.5f);
                    Hooks.signal(p, NS + ":glasses");
                }
            } else if (near(p, b, "tray_start", 4)) {
                n.glasses = 0;
                tell(p, "Twelve glasses, full. Walk. Do not run, jump or get hit. Change layers four times on the way.");
            } else tell(p, "The tray starts at the other end.");
        }));
        use("wrong", (p, level, pos, stack) -> {
            if (!asleep(p) || now(p).room < 0) return true;
            Fx.popup(level, p.getEyePosition().add(p.getLookAngle().scale(2)), "THAT.", 0xFFFFFF, 1.5f);
            rise(p);
            tell(p, "Of course. How did you not see it?");
            return true;
        });
        use("not_wrong", (p, level, pos, stack) -> {
            if (now(p).room >= 0) tell(p, "Nothing wrong with that. Have some cake.");
            return true;
        });
        use("pole", (p, level, pos, stack) -> {
            BlockHitResult hit = level.clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(12)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.MISS) return true;
            if (is(level, hit.getBlockPos(), "watch_bell")) bell(p, level, hit.getBlockPos());
            else if (is(level, hit.getBlockPos(), "dumb_bell")) Hooks.USES.get(NS + ":dumb_bell").use(p, level, hit.getBlockPos(), stack);
            else if (is(level, hit.getBlockPos(), "snuffed_candle")) level.setBlock(hit.getBlockPos(), block("standing_candle").defaultBlockState(), 3);
            else Fx.popup(level, hit.getLocation(), "tap", DUSK, .9f);
            return true;
        });
    }

    private static void bell(ServerPlayer p, ServerLevel level, BlockPos b) {
        Fx.popup(level, Vec3.atCenterOf(b), "DONG", 0xFFCC00, 1.3f);
        Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.BELL_BLOCK, 2, .8f);
        Ring old = RINGS.put(awake(b), new Ring(dream(b), level.getGameTime() + 260));
        if (old == null || old.until < level.getGameTime() || old.dream == dream(b)) {
            tell(p, "The note hangs for 13 seconds. The same bell on the other side would answer it.");
            return;
        }
        Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), "BOTH", BUTTER, 1.8f);
        Hooks.signal(p, NS + ":both_bells");
    }

    /** Six snorers, low to high, and then nothing for three seconds. */
    private static void snore(ServerPlayer p, ServerLevel level, BlockPos b) {
        Now n = now(p);
        int which = 0;
        double best = 16;
        for (int i = 1; i <= 6; i++) {
            BlockPos at = point(p, "snore_" + i);
            if (at != null && at.distSqr(b) < best) {
                best = at.distSqr(b);
                which = i;
            }
        }
        if (which == 0) return;
        Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2, (float) Math.pow(2, (which * 2 - 7) / 12.0));
        boolean right = which == n.snores + 1;
        Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), right ? "HRRR" : "hrm?", right ? BUTTER : 0xA9A6A0, 1);
        n.snores = right ? which : which == 1 ? 1 : 0;
        n.lastSnore = p.tickCount;
        if (n.snores == 6) tell(p, "All six. Now touch nothing for 3 seconds.");
    }

    /** A bed on castors goes two blocks nearer to the top of the bank. */
    private static void shove(ServerPlayer p, ServerLevel level, BlockPos b) {
        BlockPos goal = point(p, "uphill");
        BlockState s = level.getBlockState(b);
        if (goal == null || !s.hasProperty(HorizontalDirectionalBlock.FACING)) return;
        Direction f = s.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos head = s.is(block("low_bed_head")) ? b : b.relative(f), foot = head.relative(f.getOpposite());
        if (!is(level, head, "low_bed_head") || !is(level, foot, "low_bed_foot")) return;
        BlockState h = level.getBlockState(head), t = level.getBlockState(foot);
        level.setBlock(head, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(foot, Blocks.AIR.defaultBlockState(), 2);
        BlockPos at = head;
        for (int i = 0; i < 2; i++) {
            int dx = goal.getX() - at.getX(), dz = goal.getZ() - at.getZ();
            Direction a = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH, c = a.getAxis() == Direction.Axis.X ? dz > 0 ? Direction.SOUTH : Direction.NORTH : dx > 0 ? Direction.EAST : Direction.WEST;
            search:
            for (Direction d : List.of(a, c))
                for (int up : new int[]{0, 1, -1, 2}) {
                    BlockPos q = at.relative(d).above(up), r = q.relative(f.getOpposite());
                    if (level.getBlockState(q).canBeReplaced() && level.getBlockState(r).canBeReplaced() && (level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP) || !level.getFluidState(q.below()).isEmpty())) {
                        at = q;
                        break search;
                    }
                }
        }
        boolean there = Math.hypot(goal.getX() - at.getX(), goal.getZ() - at.getZ()) < 8 && at.getY() >= goal.getY() - 1;
        level.setBlock(at, there ? block("sleeper_a_head").withPropertiesOf(h) : h, 3);
        level.setBlock(at.relative(f.getOpposite()), there ? block("sleeper_a_foot").withPropertiesOf(t) : t, 3);
        Fx.popup(level, Vec3.atCenterOf(at).add(0, 1, 0), there ? "THERE" : "SQUEAK", there ? BUTTER : 0xFFFFFF, there ? 1.5f : 1);
        Fx.sound(level, Vec3.atCenterOf(at), SoundEvents.MINECART_RIDING, .5f, 1.8f);
        if (there) Hooks.signal(p, NS + ":moved_bed");
    }

    private static void peg(ServerPlayer p, ServerLevel level, BlockPos b) {
        List<BlockPos> line = now(p).thread;
        BlockPos here = awake(b);
        if (!line.isEmpty() && !line.getFirst().closerThan(here, 48)) line.clear();
        if (line.contains(here)) {
            tell(p, "Tied already. On to the next.");
            return;
        }
        if (!line.isEmpty()) {
            Vec3 from = Vec3.atCenterOf(dream(b) ? other(line.getLast()) : line.getLast()).add(0, .8, 0), to = Vec3.atCenterOf(b).add(0, .8, 0);
            if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) {
                line.clear();
                Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), "SNIP", 0xE3A79B, 1.2f);
                tell(p, "The thread cannot go through that. Start again, another way round.");
                return;
            }
        }
        line.add(here);
        Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.NOTE_BLOCK_HARP.value(), 1, .8f + line.size() * .15f);
        BlockPos mid = dream(b) ? other(line.getFirst()) : line.getFirst();
        int all = 0;
        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-24, -4, -24), mid.offset(24, 4, 24))) if (is(level, q, "thread_peg")) all++;
        if (line.size() < all) {
            tell(p, line.size() + " of " + all + " pegs.");
            return;
        }
        BlockPos key = line.stream().min(Comparator.comparingLong(BlockPos::asLong)).orElse(here);
        line.clear();
        Fx.popup(level, Vec3.atCenterOf(b).add(0, 1.4, 0), "TWANG", BUTTER, 1.6f);
        CompoundTag done = Keeper.of(p).sub("eider_threads");
        if (done.getLong(key.toShortString()) < level.getGameTime()) {
            done.putLong(key.toShortString(), level.getGameTime() + 24000);
            Hooks.run(p, List.of("give:" + NS + ":dream_thread*4", "give:" + NS + ":eider_down*1"));
        } else tell(p, "Strung. New thread gathers on it overnight.");
        Hooks.signal(p, NS + ":thread");
    }

    private static void thread(ServerLevel level, ServerPlayer p, Now n) {
        if (n.thread.isEmpty()) return;
        boolean dream = dream(p);
        List<Vec3> dots = new ArrayList<>(n.thread.stream().map(b -> Vec3.atCenterOf(dream ? other(b) : b).add(0, .8, 0)).toList());
        if (dots.getLast().distanceTo(p.position()) > 40) {
            n.thread.clear();
            tell(p, "The thread ran out.");
            return;
        }
        dots.add(p.position().add(0, 1, 0));
        for (int i = 1; i < dots.size(); i++) Fx.line(level, ParticleTypes.WAX_ON, dots.get(i - 1), dots.get(i), .8);
    }

    // --- the three big ones -------------------------------------------------------------------------------------------

    static WkMob awakeBoss(ServerLevel level, String id) {
        WkMob b = MobSystem.find(level, NS + ":" + id);
        return b != null && b.isAlive() && (b.getTarget() != null || b.getHealth() < b.getMaxHealth()) && b.state() != WkMob.State.SLEEP && b.state() != WkMob.State.KNEEL ? b : null;
    }

    private static void bosses(ServerLevel level) {
        looked = level.getGameTime();
        knocker = awakeBoss(level, "knocker_up");
        WkMob q = awakeBoss(level, "long_queue"), o = awakeBoss(level, "osbert");
        if (q == null) gateSeen = false;
        if (o == null || o.phase() == 0) nods = tuck = 0;
        queue = q;
        osbert = o;
        aim(level);
        if (knocker != null) scale(knocker, knocker.phase() != 1 ? 1 : calm > level.getGameTime() ? .45 : 1.3);
    }

    private static void scale(WkMob mob, double by) {
        AttributeInstance a = mob.getAttribute(Attributes.SCALE);
        if (a != null && a.getBaseValue() != by) a.setBaseValue(by);
    }

    /** The word over a blow that does nothing, or null when the blow counts. */
    private static String shielded(WkMob mob) {
        if (named(mob, "knocker_up") && mob.phase() == 1 && calm < mob.level().getGameTime()) return "TALLER";
        if (named(mob, "long_queue") && (mob.phase() == 1 && !gateSeen || mob.phase() == 2)) return mob.phase() == 2 ? "(knock)" : "ARMS LINKED";
        return named(mob, "osbert") && mob.phase() == 1 && nods < 9 ? "CAUGHT" : null;
    }

    private static String hint(WkMob mob) {
        if (named(mob, "knocker_up")) return "Nothing hurts him while he is this tall. Wake up with the Dream Lantern and right-click the tied cupboard.";
        if (named(mob, "long_queue")) return mob.phase() == 2 ? "Nan is not fighting. Right-click the gate three times to push with her." : "They hold on to each other. Fall asleep, right-click three guests, lead them to the gate and right-click it.";
        return "The court in the dream believes he is well. Fall asleep, bring the courtiers to the lamp by the window and right-click it.";
    }

    private static void fights(ServerPlayer p, Now n, ServerLevel level, boolean asleep) {
        if (osbert == null || !osbert.isAlive() || !awake(p.blockPosition()).closerThan(osbert.blockPosition(), 40)) {
            n.hold = 0;
            return;
        }
        if (!asleep && p.tickCount % 10 == 0) {
            boolean lit = false;
            for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-6, -1, -6), p.blockPosition().offset(6, 4, 6))) lit |= is(level, q, "standing_candle") || is(level, q, "queens_lamp");
            n.dark = lit ? 0 : n.dark + 1;
            if (n.dark == 2) tell(p, "It is dark over here, and very soft. Stay near a candle, or you nod off.");
            if (n.dark >= 6) {
                n.dark = 0;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
                Fx.popup(level, p.getEyePosition(), "zzz", DUSK, 1.4f);
            }
        }
        if (asleep && osbert.phase() == 1 && p.tickCount % 160 == 0 && state(p).getInt("blankets") < 4) {
            state(p).putInt("blankets", state(p).getInt("blankets") + 1);
            tell(p, "Out there, somebody lays a blanket over you. Waking will take longer.");
            Fx.popup(level, Vec3.atCenterOf(at(p)).add(0, 1, 0), "TUCKED IN", 0xE4DFD2, 1.2f);
        }
        if (n.hold == 0 || osbert.phase() < 2) return;
        BlockPos lamp = point(p, "queens_lamp");
        if (asleep || lamp == null || !awake(lamp).closerThan(p.blockPosition(), 4)) {
            n.hold = 0;
            tell(p, "The lamp gutters. He is up again.");
        } else if (++n.hold % 20 == 0) {
            tell(p, "Holding the lamp ... " + (10 - n.hold / 20));
            osbert.stagger(20);
            if (n.hold == 100) osbert.say("You will ... tell me? When she is in?");
            if (n.hold >= 200) {
                n.hold = 0;
                osbert.finish(p);
            }
        }
    }

    /** Next door, at the window with the empty chair: every courtier who looks takes a pair of hands away. */
    private static void court(ServerPlayer p, ServerLevel level, BlockPos b) {
        if (osbert == null || osbert.phase() != 1) {
            tell(p, "An empty chair, and a lamp nobody here has ever mentioned.");
            return;
        }
        List<WkMob> court = mobs(level, Vec3.atCenterOf(b), 9).stream().filter(c -> named(c, "courtier")).toList();
        if (court.isEmpty()) {
            long left = mobs(level, Vec3.atCenterOf(b), 40).stream().filter(c -> named(c, "courtier")).count();
            if (left == 0) for (int i = 0; i < 5; i++) MobSystem.spawn(level, NS + ":courtier", safe(level, b.offset(i * 2 - 4, 0, -12)));
            tell(p, "Right-click the courtiers so that they follow you, bring them here and right-click the lamp again.");
            return;
        }
        int worth = state(p).getFloat("comfort") >= 30 ? 2 : 1;
        for (int i = 0; i < court.size(); i++) {
            WkMob c = court.get(i);
            FOLLOW.remove(c.getUUID());
            c.say(i % 2 == 0 ? "But ... he isn't in there at all." : "Oh. Oh, the poor man.");
            Fx.popup(level, c.getEyePosition(), "NOD", BUTTER, 1);
            c.sit(60);
        }
        nods += court.size() * worth;
        Hooks.signal(p, NS + ":settled");
        tell(p, nods >= 9 ? "Nobody believes he is well any more. Wake up: now you can hit him." : nods + " of 9 nods. Right-click the lamp again.");
        if (nods < 9) return;
        osbert.say("They have ... all gone home?");
        osbert.stagger(100);
    }

    private static void gate(ServerPlayer p, ServerLevel level, BlockPos b) {
        Now n = now(p);
        if (dream(b)) {
            Hooks.signal(p, NS + ":gate_sheet");
            if (queue == null || queue.phase() != 1 || gateSeen) {
                tell(p, "Somebody is at the door. Everyone here is being careful not to hear it.");
                return;
            }
            vouch(p, b, 3, () -> {
                gateSeen = true;
                Fx.popup(level, Vec3.atCenterOf(b), "CREEEAK", BUTTER, 1.8f);
                Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.WOODEN_DOOR_OPEN, 2, .5f);
                tell(p, "The gate is open a hand's width, on both sides. Wake up now and hit them!");
                if (queue == null) return;
                queue.say("... There is a light.");
                queue.stagger(160);
            });
        } else if (queue != null && queue.phase() == 2) {
            if (n.busy > p.tickCount) return;
            n.busy = p.tickCount + 45;
            Fx.popup(level, Vec3.atCenterOf(b).add(0, 1, 0), "HEAVE", 0xFFCC00, 1.3f + n.push * .3f);
            Fx.shake(level, Vec3.atCenterOf(b), 30, 1.5f, 12);
            Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1, .6f);
            if (++n.push < 3) return;
            n.push = 0;
            queue.finish(p);
        } else {
            Fx.sound(level, Vec3.atCenterOf(b), SoundEvents.WOOD_HIT, 1, .7f);
            tell(p, "Bolted, from the inside.");
        }
    }

    static void attack(String id, Hooks.Attack attack) {
        Hooks.attack(NS + ":" + id, attack);
    }

    private static boolean low(LivingEntity t, WkMob mob) {
        return t.getY() - mob.getY() < .6;
    }

    static List<ServerPlayer> players(WkMob mob, double r) {
        return ((ServerLevel) mob.level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceTo(mob) < r);
    }

    private static void attacks() {
        attack("seat", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                SPOT.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 1.3, 16, 0xB7A3CF);
            }
            Vec3 spot = SPOT.getOrDefault(mob.getUUID(), target.position());
            Fx.ring(level, ParticleTypes.CLOUD, spot.add(0, .2, 0), 1.2 - tick * .05, 6);
            if (tick < 16) return false;
            SPOT.remove(mob.getUUID());
            Fx.sound(level, spot, SoundEvents.WOOD_PLACE, 1, .8f);
            if (target.position().distanceTo(spot) > 1.3 || !(target instanceof ServerPlayer p)) {
                Fx.popup(level, spot.add(0, 1, 0), "scrape", 0xA9A6A0, 1);
                mob.stagger(50);
                return true;
            }
            Fx.popup(level, spot.add(0, 1.6, 0), "SEATED", BUTTER, 1.3f);
            Hooks.gauge(p, 25);
            mob.strike(p, Content.num(json, "power", .6));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
            return true;
        });
        attack("cross", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                mob.setInvisible(true);
                Sched.in(140, () -> mob.setInvisible(false));
            }
            if (tick < 50) {
                double a = tick * .28;
                Vec3 at = target.position().add(Math.cos(a) * 4, .05, Math.sin(a) * 4);
                level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 3, .1, 0, .1, 0);
                if (tick % 6 == 0) Fx.sound(level, at, SoundEvents.HORSE_STEP, 1, .6f);
                return false;
            }
            if (tick == 50) {
                SPOT.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 3, 34, 0x8F8AD0);
                Fx.popup(level, target.getEyePosition().add(0, .6, 0), "...", 0x8F8AD0, 1.6f);
            }
            Vec3 spot = SPOT.getOrDefault(mob.getUUID(), mob.position());
            if (tick < 84) {
                if (tick % 5 == 0) Fx.ring(level, ParticleTypes.SQUID_INK, spot.add(0, .1, 0), 3, 20);
                return false;
            }
            SPOT.remove(mob.getUUID());
            mob.setInvisible(false);
            mob.teleportTo(spot.x, spot.y, spot.z);
            Fx.popup(level, spot.add(0, 2, 0), "WHUMP", 0x8F8AD0, 1.6f);
            Fx.shake(level, spot, 16, 1.5f, 10);
            Fx.sound(level, spot, SoundEvents.HORSE_ANGRY, 1, .5f);
            boolean hit = false;
            for (ServerPlayer p : players(mob, 3)) hit |= mob.strike(p, Content.num(json, "power", 1.4));
            if (!hit) mob.stagger(90);
            return true;
        });
        attack("yawn", (mob, target, json, tick) -> {
            for (ServerPlayer p : players(mob, 14)) {
                Vec3 to = mob.getEyePosition().subtract(p.getEyePosition()).normalize();
                if (p.getLookAngle().dot(to) < .55 || !p.hasLineOfSight(mob)) continue;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 5));
                mob.strike(p, Content.num(json, "power", .3));
                Fx.popup(p.serverLevel(), p.getEyePosition(), "zzz", DUSK, 1.2f);
            }
            return true;
        });
        attack("tap", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            UUID id = mob.getUUID();
            if (tick == 0) {
                double a = mob.getRandom().nextDouble() * Math.PI * 2;
                Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
                SPOT.put(id, target.position().add(0, 1, 0).subtract(dir.scale(14)));
                LANE.put(id, dir);
                Danger.line(level, target.position().subtract(dir.scale(14)), Math.toDegrees(Math.atan2(-dir.x, dir.z)), 28, 2.4, 22, 0xFFD36A);
                Fx.sound(level, target.position(), SoundEvents.GLASS_HIT, 2, .7f);
            }
            Vec3 from = SPOT.getOrDefault(id, mob.position()), dir = LANE.getOrDefault(id, Vec3.ZERO);
            if (tick < 22) {
                if (tick % 4 == 0) Fx.line(level, ParticleTypes.SMALL_FLAME, from.add(0, -.7, 0), from.add(dir.scale(28)).add(0, -.7, 0), .7);
                return false;
            }
            SPOT.remove(id);
            LANE.remove(id);
            Fx.line(level, ParticleTypes.CRIT, from, from.add(dir.scale(28)), .4);
            Fx.popup(level, from.add(dir.scale(14)), "TAP", 0xFFD36A, 1.5f);
            Fx.sound(level, from.add(dir.scale(14)), SoundEvents.TRIDENT_THROW.value(), 1, 1.4f);
            for (ServerPlayer p : players(mob, 40)) {
                Vec3 d = p.position().subtract(from);
                double along = d.x * dir.x + d.z * dir.z, off = Math.abs(d.x * dir.z - d.z * dir.x);
                if (along > 0 && along < 28 && off < 1.2) mob.strike(p, Content.num(json, "power", 1));
            }
            return true;
        });
        attack("rings", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick % 26 == 0 && tick < 60) Danger.wave(level, mob.position(), 17, .55, 0xFFE2A0);
            for (int i = 0; i < 3; i++) {
                double r = (tick - i * 26) * .55;
                if (r < .5 || r > 17) continue;
                if (tick % 2 == 0) Fx.ring(level, ParticleTypes.END_ROD, mob.position().add(0, .3, 0), r, (int) (r * 5) + 6);
                for (ServerPlayer p : players(mob, 20)) {
                    if (Math.abs(p.position().subtract(mob.position()).horizontalDistance() - r) > .6 || !low(p, mob) || underBell(level, p.blockPosition()) || !mob.strike(p, .6)) continue;
                    Fx.popup(level, p.getEyePosition(), "UP!", 0xFFE2A0, 1.5f);
                    if (asleep(p)) rise(p);
                }
            }
            if (tick % 26 == 0 && tick < 60) Fx.sound(level, mob.position(), SoundEvents.BELL_BLOCK, 3, .6f + tick * .008f);
            return tick >= 84;
        });
        attack("shuffle", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                SPOT.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 9, 66, 0xC9C6CC);
            }
            Vec3 mid = SPOT.getOrDefault(mob.getUUID(), mob.position());
            double r = 9 - Math.max(0, tick - 16) * .16;
            if (tick % 2 == 0) Fx.ring(level, ParticleTypes.CLOUD, mid.add(0, .5, 0), r, (int) (r * 6) + 4);
            if (tick % 10 == 0) Fx.sound(level, mid, SoundEvents.WOOD_STEP, 2, .6f);
            for (ServerPlayer p : players(mob, 40)) {
                Vec3 d = p.position().subtract(mid);
                if (tick < 16 || Math.abs(d.horizontalDistance() - r) > .7 || Math.abs(d.y) > .8 || !mob.strike(p, .7)) continue;
                Fx.launch(p, d.multiply(-.12, 0, -.12).add(0, .25, 0));
                Fx.popup(level, p.getEyePosition(), "MIND THE LINE", 0xC9C6CC, 1);
            }
            if (tick < 66) return false;
            SPOT.remove(mob.getUUID());
            return true;
        });
        attack("snuff", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            BlockPos best = null;
            for (BlockPos q : BlockPos.betweenClosed(target.blockPosition().offset(-14, -1, -14), target.blockPosition().offset(14, 4, 14)))
                if (is(level, q, "standing_candle") && (best == null || q.distSqr(target.blockPosition()) < best.distSqr(target.blockPosition()))) best = q.immutable();
            if (best == null) return true;
            level.setBlock(best, block("snuffed_candle").withPropertiesOf(level.getBlockState(best)), 3);
            BlockPos gone = best;
            Sched.in(700, () -> {
                if (is(level, gone, "snuffed_candle")) level.setBlock(gone, block("standing_candle").defaultBlockState(), 3);
            });
            level.sendParticles(ParticleTypes.LARGE_SMOKE, best.getX() + .5, best.getY() + 1, best.getZ() + .5, 16, .2, .3, .2, .01);
            Fx.popup(level, Vec3.atCenterOf(best).add(0, 1, 0), "tsss", 0xA9A6A0, 1.2f);
            Fx.sound(level, Vec3.atCenterOf(best), SoundEvents.CANDLE_EXTINGUISH, 2, .8f);
            return true;
        });
        attack("hush", (mob, target, json, tick) -> {
            double r = tick * .8;
            if (tick == 0) Danger.wave((ServerLevel) mob.level(), mob.position(), 14.4, .8, 0xB7A3CF);
            if (tick % 2 == 0) Fx.ring((ServerLevel) mob.level(), ParticleTypes.WITCH, mob.position().add(0, 1, 0), r, 30);
            for (ServerPlayer p : players(mob, 16)) {
                if (Math.abs(p.distanceTo(mob) - r) > .9 || p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem())) continue;
                for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem())) if (!s.isEmpty()) p.getCooldowns().addCooldown(s.getItem(), 50);
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
                Fx.popup(p.serverLevel(), p.getEyePosition(), "hush", 0xB7A3CF, 1);
            }
            return tick >= 18;
        });
    }

    private static boolean underBell(ServerLevel level, BlockPos at) {
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, 1, -1), at.offset(1, 11, 1))) if (is(level, q, "watch_bell") || is(level, q, "dumb_bell")) return true;
        return false;
    }
}
