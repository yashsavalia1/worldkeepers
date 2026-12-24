package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Pictures;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The air of a place: too cold in the snow, too hot beside burning slag. Sunwort Soup helps for minutes, the Sun Lantern for good. */
final class BuriedSun {
    static final String NS = "buried_sun:";
    static final int ORANGE = 0xF26A1B, GOLD = 0xFFC24A, ICE = 0xA9CFE0;
    /** Seconds in bad air before it hurts, and what one second of good air gives back. */
    static final int COLD_AFTER = 8, HOT_AFTER = 4, BACK = 3;
    static final int SOUP = 5 * 60 * 20, PAUSE = 200, NEXT_STOP = 400, STOP = 90;
    private static final String LANTERN = NS + "sun_lantern", SOUP_ITEM = NS + "pipe_soup";
    /** Bosses that stand still for a moment when somebody clicks the lantern beside them. */
    private static final Set<String> STOPS = Set.of(NS + "king_upstairs", NS + "sunkeeper");
    private static final Map<UUID, Map<String, Long>> TIMES = new HashMap<>();
    /** When each boss can be stopped again. */
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    static Holder<MobEffect> fed;

    private BuriedSun() {}

    static void init() {
        fed = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("sunwort_soup"), new MobEffect(MobEffectCategory.BENEFICIAL, GOLD) {});
        Hooks.rule("buried_sun", new Air());
        Hooks.use(LANTERN, (p, l, pos, s) -> lantern(p, l));
        Hooks.use(NS + "ice_door", (p, l, pos, s) -> {
            if (carries(p)) return lantern(p, l);
            word(p, "ONLY THE SUN LANTERN MELTS IT", ICE);
            Fx.sound(l, p.position(), Sounds.get("sfx.deny"), .6f, 1);
            return true;
        });
        Hooks.use(NS + "lift_up", (p, l, pos, s) -> lift(p, l, pos, 1));
        Hooks.use(NS + "lift_down", (p, l, pos, s) -> lift(p, l, pos, -1));
        Hooks.attack(NS + "rings", BuriedSun::rings);
        Hooks.attack(NS + "draught", BuriedSun::draught);
        BuriedSunRelics.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            TIMES.clear();
            NEXT.clear();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> TIMES.remove(h.player.getUUID()));
    }

    // --- the air ------------------------------------------------------------------------------------------------------

    static boolean here(ServerPlayer p) {
        return Worldkeepers.ns(p.level()).equals("buried_sun");
    }

    private static final class Air implements Hooks.Rule {
        @Override
        public void leave(ServerPlayer p) {
            TIMES.remove(p.getUUID());
            Fx.tint(p, 0);
        }

        @Override
        public void second(ServerPlayer p) {
            soup(p);
            if (!here(p)) return;
            breathe(p, p.serverLevel());
            spots(p, p.serverLevel());
        }
    }

    /** Whoever ate a bowl since the last look, in any world, has the soup inside. */
    static void soup(ServerPlayer p) {
        Item soup = BuiltInRegistries.ITEM.get(ResourceLocation.parse(SOUP_ITEM));
        int eaten = p.getStats().getValue(Stats.ITEM_USED.get(soup));
        var mine = Keeper.of(p).sub("buried_sun");
        if (mine.contains("soup") && eaten > mine.getInt("soup")) p.addEffect(new MobEffectInstance(fed, Sets.wears(p, "buried_sun", 3) ? 2 * SOUP : SOUP, 0, false, false, true));
        mine.putInt("soup", eaten);
    }

    static boolean carries(ServerPlayer p) {
        Item lantern = BuiltInRegistries.ITEM.get(ResourceLocation.parse(LANTERN));
        return p.getInventory().contains(s -> s.is(lantern));
    }

    static boolean safe(ServerPlayer p) {
        return !p.gameMode.isSurvival() || p.hasEffect(fed) || carries(p) || Waystations.shelter(p);
    }

    static boolean cold(ServerPlayer p, ServerLevel l) {
        return zone(p, l).equals("ice_edge") && !warm(p, l);
    }

    /** Only the open lakes: down in the mines the slag runs in channels. */
    static boolean hot(ServerPlayer p, ServerLevel l) {
        if (!zone(p, l).equals("slag_fields") || Dungeons.at(l, p.blockPosition()) != null && Dungeons.at(l, p.blockPosition()).dungeon()) return false;
        int lava = 0;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-4, -3, -4), p.blockPosition().offset(4, 2, 4))) if (l.getFluidState(b).is(FluidTags.LAVA) && ++lava >= 6) return true;
        return false;
    }

    /** Beside a fire nobody freezes. */
    private static boolean warm(ServerPlayer p, ServerLevel l) {
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-3, -2, -3), p.blockPosition().offset(3, 2, 3))) {
            BlockState s = l.getBlockState(b);
            if (s.is(BlockTags.FIRE) || s.getFluidState().is(FluidTags.LAVA) || s.getOptionalValue(BlockStateProperties.LIT).orElse(false) && !s.is(BlockTags.CANDLES)) return true;
        }
        return false;
    }

    private static String zone(ServerPlayer p, ServerLevel l) {
        JsonObject z = WorldSystem.zone(l, p.blockPosition());
        return z == null ? "" : Content.str(z, "id", "").replace(NS, "");
    }

    private static void breathe(ServerPlayer p, ServerLevel l) {
        boolean safe = safe(p), cold = cold(p, l), hot = !cold && hot(p, l);
        // One sees what the air is like, also when it cannot hurt.
        if (cold) {
            Vec3 mouth = p.getEyePosition().add(p.getLookAngle().scale(.6)).subtract(0, .2, 0);
            l.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 2, .05, .02, .05, .005);
        } else if (hot) l.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 2, 1.5, .5, 1.5, 0);
        long c = count(p, "cold", cold && !safe, COLD_AFTER), h = count(p, "hot", hot && !safe, HOT_AFTER);
        tint(p, c > 0 ? 0x30A9CFE0 : h > 0 ? 0x38F23A10 : 0);
        if (c > 0) hurts(p, c, COLD_AFTER, "You are freezing! Eat Sunwort Soup, or stand beside a fire.", true);
        if (h > 0) hurts(p, h, HOT_AFTER, "Too hot! Eat Sunwort Soup, or step back from the slag.", false);
    }

    private static long count(ServerPlayer p, String what, boolean bad, int most) {
        long n = Math.clamp(times(p).getOrDefault(what, 0L) + (bad ? 1 : -BACK), 0, most + 2);
        times(p).put(what, n);
        return bad ? n : 0;
    }

    private static void hurts(ServerPlayer p, long n, int after, String text, boolean cold) {
        if (n == 2 && ready(p, text, 200)) p.displayClientMessage(Component.literal(text), true);
        if (n < after || p.tickCount / 20 % 2 != 0) return;
        p.hurt(cold ? p.damageSources().freeze() : p.damageSources().onFire(), 2);
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void tint(ServerPlayer p, int color) {
        Long old = times(p).put("tint", (long) color);
        if ((old == null ? 0 : old) != color) Fx.tint(p, color);
    }

    // --- the Sun Lantern ----------------------------------------------------------------------------------------------

    /** Hot air: pushes enemies back, melts ice doors, and stops the king and the Sunkeeper for a moment. */
    static boolean lantern(ServerPlayer p, ServerLevel l) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(LANTERN));
        if (p.getCooldowns().isOnCooldown(item)) return true;
        p.getCooldowns().addCooldown(item, PAUSE);
        Vec3 at = p.position().add(0, .4, 0);
        for (int r = 1; r <= 6; r++) {
            int n = r;
            Sched.in(r, () -> Fx.ring(l, n % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.CLOUD, at, n, 10 + n * 6));
        }
        Fx.sound(l, at, Sounds.get("sfx.steam"), 1, .9f);
        Fx.shake(l, at, 6, .4f, 5);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), e -> e != p && Hooks.mayHurt(p, e))) {
            if (e instanceof WkMob m && STOPS.contains(m.contentId())) stop(p, l, m);
            else if (e.getBbWidth() < 2.2) Fx.launch(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, .4, 0));
        }
        melt(p, l);
        Hooks.signal(p, "used:" + LANTERN);
        return true;
    }

    private static void stop(ServerPlayer p, ServerLevel l, WkMob m) {
        // For everybody together, or four lanterns would hold a boss for good.
        long now = p.server.getTickCount(), next = NEXT.getOrDefault(m.getUUID(), 0L);
        if (now < next) {
            word(p, "NOT YET AGAIN", ICE);
            return;
        }
        m.stagger(STOP);
        if (m.state() != WkMob.State.STUN) return;
        NEXT.put(m.getUUID(), now + NEXT_STOP);
        Fx.popup(l, m.position().add(0, m.getBbHeight() + .5, 0), "TOO BRIGHT!", GOLD, 1.5f);
    }

    /** Takes the whole ice door away, wherever one stands before it. */
    static boolean melt(ServerPlayer p, ServerLevel l) {
        Deque<BlockPos> todo = new ArrayDeque<>();
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-6, -2, -6), p.blockPosition().offset(6, 4, 6))) if (is(l.getBlockState(b), "ice_door")) {
            todo.add(b.immutable());
            break;
        }
        if (todo.isEmpty()) return false;
        Fx.popup(l, todo.peek().getCenter().add(0, 1, 0), "DRIP", ICE, 1.6f);
        Fx.sound(l, todo.peek().getCenter(), Sounds.get("sfx.steam"), 1.3f, .7f);
        while (!todo.isEmpty()) {
            BlockPos b = todo.poll();
            if (!is(l.getBlockState(b), "ice_door")) continue;
            l.removeBlock(b, false);
            puff(l, ParticleTypes.CLOUD, b.getCenter(), 6, .4);
            puff(l, ParticleTypes.DRIPPING_WATER, b.getCenter(), 6, .4);
            for (Direction d : Direction.values()) todo.add(b.relative(d));
        }
        return true;
    }

    // --- the city and the temple --------------------------------------------------------------------------------------

    /** The two gaps in the pipes show what belongs there, until somebody puts it in. */
    private static void spots(ServerPlayer p, ServerLevel l) {
        for (String[] s : new String[][]{{"spot_drain", "create:item_drain"}, {"spot_spout", "create:spout"}}) {
            BlockPos at = WorldSystem.find(p.server, NS + s[0]);
            Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(s[1])).orElse(null);
            if (at == null || item == null || !at.closerThan(p.blockPosition(), 32) || !l.isLoaded(at)) continue;
            if (l.getBlockState(at).isAir()) Pictures.show(l, NS + s[0], at.getCenter().subtract(0, .2, 0), new ItemStack(item));
            else Pictures.hide(l, NS + s[0]);
        }
    }

    /** The next panel in the same column is the next stop. */
    private static boolean lift(ServerPlayer p, ServerLevel l, BlockPos pos, int dir) {
        if (pos == null) return false;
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
            });
            return true;
        }
        word(p, dir > 0 ? "THIS IS THE TOP" : "THIS IS THE BOTTOM", GOLD);
        return true;
    }

    // --- the big ones -------------------------------------------------------------------------------------------------

    /** The Sunkeeper's floor. Each ring glows for a second and a half before it burns, from the middle outwards or back. */
    private static boolean rings(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel l = (ServerLevel) mob.level();
        WorldSystem.Site temple = WorldSystem.siteAt(l, mob.blockPosition(), 0);
        BlockPos c = temple == null || !temple.id().equals(NS + "temple") ? mob.blockPosition() : temple.center();
        int y = target != null && target.onGround() ? target.getOnPos().getY() : floor(l, mob.blockPosition());
        int part = tick / 30, in = tick % 30;
        if (tick == 0) hint(mob, "The glowing ring burns next. Stand on a dark one.");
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
        for (ServerPlayer p : l.players()) if (inRing(p.position(), c, k) && Math.abs(p.getY() - y - 1) < 1.3 && mob.mayHit(p)) mob.strike(p, Content.num(attack, "power", 1));
    }

    /** The wind blows from the king to everybody. Whoever has something solid between themselves and him stays where they are. */
    private static boolean draught(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel l = (ServerLevel) mob.level();
        if (tick == 0) {
            Fx.sound(l, mob.position(), Sounds.get("sfx.whistle"), 2, .6f);
            hint(mob, "The wind comes from the king. Get behind a pillar.");
        }
        for (ServerPlayer p : l.players()) {
            Vec3 way = p.position().subtract(mob.position()).multiply(1, 0, 1);
            if (way.length() > 40 || !mob.mayHit(p)) continue;
            Vec3 dir = way.lengthSqr() < .01 ? mob.getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
            boolean cover = false;
            for (int i = 1; i <= 5 && i < way.length(); i++) {
                BlockPos b = BlockPos.containing(p.getEyePosition().subtract(dir.scale(i)).subtract(0, .5, 0));
                cover |= l.getBlockState(b).isSolidRender(l, b);
            }
            l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, p.getX() - dir.x * 4, p.getY() + 1.5, p.getZ() - dir.z * 4, 14, 2, 1.5, 2, .02);
            if (cover) continue;
            Fx.push(p, dir.scale(.11));
            // The first second only pushes: time to get behind something.
            if (tick % 20 == 10 && tick > 20) mob.strike(p, Content.num(attack, "power", .7) * .5);
        }
        return tick >= 64;
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("buried_sun", path);
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    static boolean is(BlockState s, String path) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(id(path));
    }

    static Map<String, Long> times(ServerPlayer p) {
        return TIMES.computeIfAbsent(p.getUUID(), u -> new HashMap<>());
    }

    /** True at most once in so many ticks. */
    static boolean ready(ServerPlayer p, String key, int ticks) {
        long now = p.server.getTickCount();
        Long last = times(p).get("cd_" + key);
        if (last != null && now - last < ticks) return false;
        times(p).put("cd_" + key, now);
        return true;
    }

    static void word(ServerPlayer p, String text, int color) {
        Fx.popup(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(1.6)).add(0, .5, 0), text, color, .9f);
    }

    static void puff(ServerLevel l, ParticleOptions what, Vec3 at, int n, double spread) {
        l.sendParticles(what, at.x, at.y, at.z, n, spread, spread, spread, .03);
    }
}
