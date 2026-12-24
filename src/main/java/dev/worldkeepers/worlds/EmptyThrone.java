package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The three courts of the Royal Palace (cold, doors, sleep), the Palace Soup and the Helper Bell. The fights are in EmptyThroneExtra. */
final class EmptyThrone {
    static final String NS = "empty_throne:";
    static final String SKY = "empty_throne/court_sky", ROADS = "empty_throne/court_roads", NIGHT = "empty_throne/court_night";
    /** Seconds until the cold hurts, until one falls asleep, and what one good second gives back. */
    static final int COLD_AFTER = 20, SLEEP_AFTER = 6, BACK = 4;
    static final int SOUP = 10 * 60 * 20, FIRE = 90 * 20, HELP = 20 * 20, REST = 60 * 20;
    static final int FROST = 0xBFE6F2, NIGHTBLUE = 0x6F7FC8, GILT = 0xF0D090, CHALK = 0xF4F1E8;
    private static final Map<UUID, int[]> BAD = new HashMap<>();
    /** Courts whose doors have their lamps, and courts whose windows are lit, since the server started. */
    private static final Set<String> SIGNED = new HashSet<>(), WON = new HashSet<>();
    static Holder<MobEffect> fed;

    private EmptyThrone() {}

    static void init() {
        fed = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("palace_soup"), new MobEffect(MobEffectCategory.BENEFICIAL, 0x7FA86F) {});
        Hooks.rule("empty_throne", new Hooks.Rule() {
            @Override
            public void second(ServerPlayer p) {
                soup(p);
                if (Worldkeepers.ns(p.level()).equals("empty_throne")) court(p, p.serverLevel());
            }

            /** The first look goes up to the throne, which stands in the north. */
            @Override
            public void enter(ServerPlayer p) {
                var mine = Keeper.of(p).sub("empty_throne");
                BlockPos gate = mine.getBoolean("looked") ? null : WorldSystem.site(p.server, NS + "gatehouse").center();
                if (gate == null || !gate.closerThan(p.blockPosition(), 60)) return;
                mine.putBoolean("looked", true);
                Sched.in(2, () -> {
                    if (Worldkeepers.ns(p.level()).equals("empty_throne") && !p.hasDisconnected()) p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 180, -16);
                });
            }

            @Override
            public void leave(ServerPlayer p) {
                BAD.remove(p.getUUID());
                Fx.tint(p, 0);
            }
        });
        Hooks.use(NS + "light_fire", (p, l, pos, s) -> pos != null && light(l, pos));
        Hooks.use(NS + "helper_bell", (p, l, pos, s) -> bell(p, l));
        Hooks.onSignal((p, id, n) -> {
            Bosses.Boss b = id.startsWith("won:") ? Bosses.of(id.substring(4)) : null;
            if (b != null && !b.last()) Keeper.of(p).sub("empty_throne").putString("helper", b.mobs().getFirst());
        });
        Bosses.WON.add((server, who, place, at) -> {
            ServerPlayer p = server.getPlayerList().getPlayer(who);
            if (p != null && place.startsWith("empty_throne/court_")) windows(p.serverLevel(), Dungeons.at(p.serverLevel(), at));
        });
        EmptyThroneExtra.init();
        EmptyThroneRelics.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            BAD.clear();
            SIGNED.clear();
            WON.clear();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> BAD.remove(h.player.getUUID()));
    }

    // --- the courts ---------------------------------------------------------------------------------------------------

    static Spread.Room room(Spread.Spot s, BlockPos pos) {
        return s == null ? null : s.rooms().stream().filter(r -> r.box().isInside(pos)).findFirst().orElse(null);
    }

    private static void court(ServerPlayer p, ServerLevel l) {
        Spread.Spot s = Dungeons.at(l, p.blockPosition());
        Spread.Room room = room(s, p.blockPosition());
        if (room != null && s.place().equals(ROADS)) signs(l, s);
        if (room != null && p.hasEffect(fed)) p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        boolean safe = room == null || p.isCreative() || p.isSpectator() || p.hasEffect(fed) || Dungeons.done(p, s);
        boolean cold = !safe && s.place().equals(SKY) && !warm(l, p.blockPosition()), dark = !safe && s.place().equals(NIGHT) && dark(l, p, room);
        int[] bad = BAD.computeIfAbsent(p.getUUID(), u -> new int[3]);
        bad[0] = Math.clamp(bad[0] + (cold ? 1 : -BACK), 0, COLD_AFTER + 2);
        bad[1] = Math.clamp(bad[1] + (dark ? 1 : -BACK), 0, SLEEP_AFTER);
        int tint = cold && bad[0] > COLD_AFTER / 2 ? 0x38BFE6F2 : dark && bad[1] > 1 ? 0x60101830 : 0;
        if (tint != bad[2]) Fx.tint(p, bad[2] = tint);
        if (cold) l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, p.getX(), p.getY() + 2, p.getZ(), 6, 2, 1, 2, .01);
        if (cold && (bad[0] == COLD_AFTER / 2 || bad[0] >= COLD_AFTER)) bar(p, "You are freezing! Click a cold fireplace and stand beside it.", FROST);
        if (cold && bad[0] >= COLD_AFTER && p.tickCount / 20 % 2 == 0) p.hurt(p.damageSources().freeze(), 2);
        if (!dark) return;
        if (bad[1] >= 2) bar(p, "You are getting sleepy! Run to a burning lamp.", NIGHTBLUE);
        if (bad[1] < SLEEP_AFTER) return;
        bad[1] = 1;
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5, false, false));
        Fx.popup(l, p.getEyePosition().add(0, .6, 0), "ZZZ", NIGHTBLUE, 1.6f);
    }

    static boolean warm(ServerLevel l, BlockPos at) {
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 2, 5))) if (is(l, b, "lit_fire")) return true;
        return false;
    }

    /** In the great ward the lamps count, elsewhere the light. */
    static boolean dark(ServerLevel l, ServerPlayer p, Spread.Room room) {
        if (!room.kind().equals("miniboss")) return l.getBrightness(LightLayer.BLOCK, p.blockPosition()) < 6;
        EmptyThroneExtra.relight(l, room);
        return EmptyThroneExtra.lamps(l, room).stream().noneMatch(b -> is(l, b, "hall_light") && b.distToCenterSqr(p.getX(), b.getY() + .5, p.getZ()) < 110);
    }

    static boolean light(ServerLevel l, BlockPos pos) {
        if (is(l, pos, "lit_fire")) return true;
        turn(l, pos, "lit_fire");
        Fx.popup(l, pos.getCenter().add(0, 1.2, 0), "FWOOMP!", 0xFF9A3C);
        Fx.sound(l, pos.getCenter(), Sounds.get("sfx.fire"), 1, 1);
        Spread.Spot s = Dungeons.at(l, pos);
        // At home, and once the rulers are beaten, a fire burns on.
        if (s != null && s.place().equals(SKY) && !WON.contains(s.key())) Sched.undo(FIRE, () -> {
            if (l.isLoaded(pos) && is(l, pos, "lit_fire") && !WON.contains(s.key())) turn(l, pos, "cold_fire");
        });
        return true;
    }

    /** The lamp above a door place burns when there is a way through. */
    static void signs(ServerLevel l, Spread.Spot s) {
        if (SIGNED.contains(s.key())) return;
        boolean all = true;
        for (Spread.Room r : s.rooms()) {
            BoundingBox b = r.box();
            if (!l.hasChunksAt(b.minX(), b.minZ(), b.maxX(), b.maxZ())) {
                all = false;
                continue;
            }
            for (int y = b.minY() + 4; y < b.maxY(); y += 8) {
                for (int x = b.minX() + 7; x < b.maxX(); x += 15) for (int z : new int[]{b.minZ(), b.maxZ()}) sign(l, new BlockPos(x, y, z));
                for (int z = b.minZ() + 7; z < b.maxZ(); z += 15) for (int x : new int[]{b.minX(), b.maxX()}) sign(l, new BlockPos(x, y, z));
            }
        }
        if (all) SIGNED.add(s.key());
    }

    private static void sign(ServerLevel l, BlockPos lamp) {
        BlockState door = l.getBlockState(lamp.below(2));
        boolean way = door.getCollisionShape(l, lamp.below(2)).isEmpty() || BuiltInRegistries.BLOCK.getKey(door.getBlock()).getPath().equals("dungeon_door");
        if (way && is(l, lamp, "hall_light_out")) l.setBlock(lamp, block("hall_light").defaultBlockState(), 2);
    }

    /** One sees from outside which courts are done: slice by slice all windows light up. */
    static void windows(ServerLevel l, Spread.Spot s) {
        if (s == null || !WON.add(s.key())) return;
        BoundingBox b = s.box();
        Block dark = block("dark_window");
        BlockState lit = block("lit_window").defaultBlockState();
        Sched.repeat(b.getXSpan(), 1, i -> {
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int z = b.minZ(); z <= b.maxZ(); z++) if (l.isLoaded(at.set(b.minX() + i, b.minY(), z))) for (int y = b.minY(); y <= b.maxY(); y++) if (l.getBlockState(at.set(b.minX() + i, y, z)).is(dark)) l.setBlock(at.immutable(), lit, 2 | 16);
        });
    }

    // --- soup and bell ------------------------------------------------------------------------------------------------

    /** Whoever ate a bowl since the last look, in any world, has the soup inside. */
    static void soup(ServerPlayer p) {
        int eaten = p.getStats().getValue(Stats.ITEM_USED.get(item("dock_soup")));
        var mine = Keeper.of(p).sub("empty_throne");
        if (mine.contains("soup") && eaten > mine.getInt("soup")) p.addEffect(new MobEffectInstance(fed, SOUP, 0, false, false, true));
        mine.putInt("soup", eaten);
    }

    /** The last miniboss this player has beaten, as a drawing on their side. */
    static boolean bell(ServerPlayer p, ServerLevel l) {
        Item bell = item("helper_bell");
        if (p.getCooldowns().isOnCooldown(bell)) return true;
        p.getCooldowns().addCooldown(bell, REST);
        String who = Keeper.of(p).sub("empty_throne").getString("helper");
        if (!MobDef.ALL.containsKey(who)) who = NS + "understudy";
        Vec3 at = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 50).scale(2.4));
        if (!l.noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))) at = p.position();
        Helper h = new Helper(p, at).look("mob:" + who);
        h.tint(0xE0D8E8F4);
        h.life = HELP;
        h.taunt = 9;
        h.power = (float) (Balance.weapon(Balance.step("empty_throne")) * .9);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        h.setHealth(200);
        h.onTick = x -> {
            if (x.tickCount % 8 == 0) l.sendParticles(dust(CHALK, 1.2f), x.getX(), x.getY() + 1, x.getZ(), 4, .5, .7, .5, 0);
        };
        l.addFreshEntity(h);
        Fx.sound(l, at, Sounds.get("sfx.bell_small"), 1.4f, 1);
        Fx.sphere(l, dust(CHALK, 1.4f), at.add(0, 1, 0), 1.4, 40);
        String name = Bosses.by(who) == null ? "" : Bosses.by(who).name(who);
        Fx.popup(l, at.add(0, 2.6, 0), name.toUpperCase(Locale.ROOT) + " HELPS YOU!", GILT, 1.3f);
        Hooks.signal(p, "used:" + NS + "helper_bell");
        return true;
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("empty_throne", path);
    }

    static Item item(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    static boolean is(ServerLevel l, BlockPos at, String path) {
        return l.getBlockState(at).is(block(path));
    }

    /** Swaps one block and keeps the way it faces. */
    static void turn(ServerLevel l, BlockPos at, String path) {
        BlockState old = l.getBlockState(at), now = block(path).defaultBlockState();
        if (old.hasProperty(HorizontalDirectionalBlock.FACING) && now.hasProperty(HorizontalDirectionalBlock.FACING)) now = now.setValue(HorizontalDirectionalBlock.FACING, old.getValue(HorizontalDirectionalBlock.FACING));
        l.setBlock(at, now, 3);
    }

    static void bar(ServerPlayer p, String text, int color) {
        p.displayClientMessage(Component.literal(text).withColor(color), true);
    }

    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), size);
    }
}
