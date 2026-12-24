package dev.worldkeepers.boss;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.MobData;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The altar of a final boss. It shows the item it wants. Whoever lays that item on it calls the boss, as often as they like. */
final class Altars {
    /** Horn, bell and drum also work a few steps away. */
    private static final double REACH = 8;

    private Altars() {}

    static void init() {
        WorldSystem.onMark("altar", (level, arg, pos, site) -> add(level, Bosses.last(site.ns()), pos));
        // The old stone at the arena is the altar until the author of the world draws one.
        WorldSystem.onMark("rematch", (level, id, pos, site) -> {
            Bosses.Boss b = Bosses.by(id);
            if (b != null && b.last()) add(level, b, pos);
        });
        // Before the blocks: a throne with a text of its own would swallow the click.
        ResourceLocation first = Worldkeepers.id("altars");
        UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(first, (player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel l) || p.isSpectator()) return InteractionResult.PASS;
            BlockPos altar = near(l, hit.getBlockPos().getCenter(), 1.9);
            Bosses.Boss b = altar == null ? null : boss(l, altar);
            if (b == null) return InteractionResult.PASS;
            for (InteractionHand h : InteractionHand.values()) if (is(p.getItemInHand(h), b)) return call(p, l, altar, b, p.getItemInHand(h)) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            boolean on = hit.getBlockPos().equals(altar) || hit.getBlockPos().equals(altar.below());
            if (!on) return InteractionResult.PASS;
            p.displayClientMessage(Component.literal(MobData.of(l.getServer()).called(b.mobs().getFirst()) ? capital(the(b.name())) + " is already here." : "Lay " + the(b.summon().getHoverName().getString()) + " on this altar. Then " + the(b.name()) + " comes."), true);
            return InteractionResult.SUCCESS;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel l) || s.isEmpty() || p.isSpectator()) return InteractionResultHolder.pass(s);
            Bosses.Boss b = Bosses.all().stream().filter(x -> is(s, x)).findFirst().orElse(null);
            if (b == null) return InteractionResultHolder.pass(s);
            BlockPos altar = near(l, p.position(), REACH);
            if (altar != null && b == boss(l, altar)) call(p, l, altar, b, s);
            else p.displayClientMessage(Component.literal("Take it to the altar: " + Content.str(b.json(), "name", "") + ". Then " + the(b.name()) + " comes."), true);
            return InteractionResultHolder.success(s);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 == 0) MobData.of(server).altars.forEach((at, place) -> tick(server, at, Bosses.of(place)));
        });
    }

    static void add(ServerLevel level, Bosses.Boss b, BlockPos pos) {
        if (b == null) {
            Worldkeepers.LOG.error("An altar at {} in a world without a final boss", pos);
            return;
        }
        MobData data = MobData.of(level.getServer());
        // One altar for each boss: a mark of its own wins over the old stone.
        data.altars.entrySet().removeIf(e -> e.getValue().equals(b.place()));
        data.altars.put(GlobalPos.of(level.dimension(), pos.immutable()), b.place());
        data.setDirty();
        if (level.getBlockState(pos).canBeReplaced()) level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:arena_stone")).defaultBlockState());
    }

    private static boolean is(ItemStack s, Bosses.Boss b) {
        return !s.isEmpty() && s.is(b.summon().getItem());
    }

    private static Bosses.Boss boss(ServerLevel level, BlockPos altar) {
        return Bosses.of(MobData.of(level.getServer()).altars.get(GlobalPos.of(level.dimension(), altar)));
    }

    /** The altar that close to a point, or null. */
    private static BlockPos near(ServerLevel level, Vec3 at, double most) {
        return MobData.of(level.getServer()).altars.keySet().stream().filter(g -> g.dimension() == level.dimension() && g.pos().getCenter().closerThan(at, most)).map(GlobalPos::pos).findFirst().orElse(null);
    }

    /** False, and the item stays, when he is there already. */
    static boolean call(ServerPlayer p, ServerLevel level, BlockPos altar, Bosses.Boss b, ItemStack stack) {
        MobData data = MobData.of(level.getServer());
        String id = b.mobs().getFirst();
        if (data.called(id)) {
            p.displayClientMessage(Component.literal(capital(the(b.name())) + " is already here."), true);
            return false;
        }
        stack.consume(1, p);
        BlockPos at = data.stand(level, id, altar, 64);
        WkMob m = data.settle(level, id, at != null ? at : beside(p, level, altar));
        Pictures.hide(level, "altar:" + b.place());
        Vec3 mid = altar.getCenter();
        Fx.sound(level, mid, Sounds.get("sfx.bell"), 1.6f, .7f);
        Fx.popup(level, mid.add(0, 1.4, 0), "HERE COMES " + b.name().toUpperCase(java.util.Locale.ROOT) + "!", 0xFFD060, 1.8f);
        Fx.sphere(level, ParticleTypes.END_ROD, mid.add(0, .8, 0), .5, 40);
        for (ServerPlayer q : level.getPlayers(q -> q.distanceToSqr(mid) < 48 * 48)) Hooks.signal(q, "summon:" + b.ns());
        if (m != null) m.begin(p);
        return true;
    }

    /** Free ground a few steps behind the altar, seen from the player. */
    private static BlockPos beside(ServerPlayer p, ServerLevel level, BlockPos altar) {
        Vec3 away = altar.getCenter().subtract(p.position()).multiply(1, 0, 1), d = away.lengthSqr() < .01 ? new Vec3(1, 0, 0) : away.normalize();
        for (int i = 0; i < 24; i++) {
            BlockPos b = BlockPos.containing(altar.getCenter().add(d.yRot(i % 8 * (float) Math.PI / 4).scale(7 - i / 8 * 2))).above(3);
            for (int k = 0; k < 7; k++, b = b.below()) if (level.getBlockState(b).getCollisionShape(level, b).isEmpty() && !level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty()) return b;
        }
        return altar.above();
    }

    private static void tick(MinecraftServer server, GlobalPos g, Bosses.Boss b) {
        ServerLevel level = server.getLevel(g.dimension());
        if (b == null || level == null || !level.isLoaded(g.pos())) return;
        String id = "altar:" + b.place();
        if (MobData.of(server).called(b.mobs().getFirst())) {
            Pictures.hide(level, id);
            return;
        }
        BlockPos top = g.pos();
        for (int i = 0; i < 3 && !level.getBlockState(top).getCollisionShape(level, top).isEmpty(); i++) top = top.above();
        Vec3 at = Vec3.atBottomCenterOf(top).add(0, .75, 0);
        Pictures.show(level, id, at, b.summon());
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + .5, at.z, 4, .3, .3, .3, .4);
    }

    /** "The Road Horn" and "Road Horn" both give "the Road Horn", "Captain Hask" keeps his name. */
    static String the(String name) {
        return name.startsWith("The ") ? "the " + name.substring(4) : name.startsWith("Captain ") ? name : "the " + name;
    }

    private static String capital(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
