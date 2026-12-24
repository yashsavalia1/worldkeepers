package dev.worldkeepers.farming;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonObject;
import com.li64.tide.Tide;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.conditions.FishingCondition;
import com.li64.tide.data.fishing.conditions.FishingConditionType;
import com.li64.tide.data.fishing.mediums.FishingMedium;
import com.li64.tide.data.item.TideItemData;
import com.li64.tide.registries.entities.misc.fishing.TideFishingHook;
import com.li64.tide.registries.items.TideFishingRodItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Predicate;

/** Our waters and fish in Tide 2. The fish are data/tide/fishing/fish/worldkeepers. Only loaded when Tide is there. */
final class Waters {
    /** What one fishes in besides water, by world: blocks of the ground, the deep below an edge, the sky. */
    private record Water(List<String> on, boolean drop, boolean sky) {}

    private static final Map<String, Water> WATERS = new HashMap<>();
    private static final Water PLAIN = new Water(List.of(), false, false);
    private static final int NEAR = 24, AROUND = 64;
    /** Where a bobber floats in the air. Without it a biting fish pulls it down until the line is too long. */
    private static final ConcurrentMap<TideFishingHook, Double> FLOATS = new MapMaker().weakKeys().makeMap();
    private static FishingConditionType<Bites> bites;

    private Waters() {}

    static void init() {
        for (JsonObject g : Content.objects(Content.file("trades"), "gear")) if (Content.str(g, "kind", "").equals("water"))
            WATERS.put(Content.str(g, "ns", ""), new Water(Content.strings(g, "on"), Content.flag(g, "drop", false), Content.flag(g, "sky", false)));
        Tide.setupConfigs();
        bites = FishingConditionType.register(Farming.id("bites"), Bites.CODEC);
        FishingMedium.register(new Medium("ground", h -> ground(h) != null));
        FishingMedium.register(new Medium("edge", Waters::edge));
        FishingMedium.register(new Medium("sky", Waters::sky));
        // Rods never wear out, like all our gear. false: no line about it in the tooltip.
        DefaultItemComponentEvents.MODIFY.register(c -> c.modify(i -> i instanceof TideFishingRodItem, (b, i) -> b.set(DataComponents.UNBREAKABLE, new Unbreakable(false))));
        // The Sunstream has words of its own for a click. A rod goes first.
        ResourceLocation first = Farming.id("rod_first");
        UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(first, (p, level, hand, hit) -> {
            ItemStack s = p.getItemInHand(hand);
            if (!(s.getItem() instanceof FishingRodItem) || p.isSpectator() || !on(level, hit.getBlockPos())) return InteractionResult.PASS;
            s.use(level, p, hand);
            return InteractionResult.SUCCESS;
        });
    }

    static double length(ItemStack s) {
        return TideItemData.FISH_LENGTH.getOrDefault(s, 0.0);
    }

    private static Water water(Level level) {
        return WATERS.getOrDefault(Worldkeepers.ns(level), PLAIN);
    }

    // ---- where the bobber may swim

    private static boolean on(Level level, BlockPos pos) {
        return water(level).on.contains(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString());
    }

    /** The block of ours the bobber lies in or on, or null. */
    private static BlockPos ground(TideFishingHook h) {
        BlockPos pos = h.blockPosition();
        if (on(h.level(), pos)) return pos;
        return h.getY() - pos.getY() < .3 && on(h.level(), pos.below()) ? pos.below() : null;
    }

    private static boolean edge(TideFishingHook h) {
        Player p = h.getPlayerOwner();
        if (p == null || !water(h.level()).drop || h.getY() > p.getY() - 5) return false;
        BlockPos.MutableBlockPos b = h.blockPosition().mutable();
        for (int y = b.getY(); y >= h.level().getMinBuildHeight(); y--) if (!h.level().getBlockState(b.setY(y)).isAir()) return false;
        return true;
    }

    private static boolean sky(TideFishingHook h) {
        Player p = h.getPlayerOwner();
        return p != null && water(h.level()).sky && h.getY() > p.getEyeY() + 4 && h.getDeltaMovement().y < .15 && h.level().getBlockState(h.blockPosition()).isAir();
    }

    private record Medium(ResourceLocation id, Predicate<TideFishingHook> here) implements FishingMedium {
        Medium(String name, Predicate<TideFishingHook> here) {
            this(Farming.id(name), here);
        }

        @Override
        public boolean canFishIn(TideFishingHook h) {
            return here.test(h);
        }

        @Override
        public boolean isAt(BlockPos pos, ServerLevel level) {
            return id.getPath().equals("ground") && on(level, pos);
        }

        /** Never 0, that means dry. In the air it stays where it is. */
        @Override
        public float getHeight(TideFishingHook h) {
            if (on(h.level(), h.blockPosition())) return .9f;
            double y = h.getY(), at = id.getPath().equals("ground") ? y : FLOATS.merge(h, y, (old, now) -> Math.abs(old - now) > 3 ? now : old);
            return (float) Math.max(.05, Math.min(at, y + 1) - h.blockPosition().getY());
        }

        private void puff(TideFishingHook h, double x, double y, double z, int n) {
            if (!(h.level() instanceof ServerLevel level)) return;
            BlockPos under = ground(h);
            BlockState s = under == null ? null : level.getBlockState(under);
            ParticleOptions what = s == null ? ParticleTypes.CLOUD : new BlockParticleOption(ParticleTypes.BLOCK, s);
            level.sendParticles(what, x, y, z, n, .1, .02, .1, .02);
        }

        @Override
        public void drawAmbientSplash(TideFishingHook h, float angle, float far, double x, double y, double z) {
            puff(h, x, h.getY() + .1, z, 2);
        }

        @Override
        public void drawFishTrail(TideFishingHook h, float angle, float sin, float cos, double x, double y, double z) {
            puff(h, x, h.getY() + .1, z, 1);
        }

        @Override
        public void onFishBite(TideFishingHook h) {
            h.playSound(SoundEvents.FISHING_BOBBER_SPLASH, .4f, 1);
            puff(h, h.getX(), h.getY() + .2, h.getZ(), 14);
        }
    }

    // ---- which fish bites

    /** world: where it lives. fish: its id if the plan names it, then place and rod come from there. in: water, lava, ground, edge or sky, empty for all but lava. */
    private static final class Bites extends FishingCondition {
        static final MapCodec<Bites> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("world").forGetter(b -> b.world),
                Codec.STRING.optionalFieldOf("fish", "").forGetter(b -> b.fish),
                Codec.STRING.optionalFieldOf("in", "").forGetter(b -> b.in)).apply(i, Bites::new));
        private final String world, fish, in;

        Bites(String world, String fish, String in) {
            this.world = world;
            this.fish = fish;
            this.in = in;
        }

        @Override
        public FishingConditionType<?> type() {
            return bites;
        }

        @Override
        public boolean test(FishingContext c) {
            if (!Worldkeepers.ns(c.level()).equals(world) || (in.isEmpty() ? c.medium().equals("lava") || c.medium().equals("void") : !in.equals(c.medium()))) return false;
            JsonObject plan = fish.isEmpty() ? null : Farming.planned(fish);
            if (plan == null) return true;
            for (String need : Content.strings(plan, "need"))
                if (need.endsWith("_fishing_rod") && (c.rod() == null || !need.equals(BuiltInRegistries.ITEM.getKey(c.rod().getItem()).toString()))) return false;
            return at(c.level(), c.blockPos(), world, Content.str(plan, "where", ""));
        }
    }

    /** At a place of the plan. A place that is no building, area or point of its world is everywhere in it, so nobody fishes for nothing. */
    static boolean at(ServerLevel level, BlockPos pos, String ns, String place) {
        JsonObject plan = Content.objects(Design.world(ns), "places").stream().filter(p -> Content.str(p, "id", "").equals(place)).findFirst().orElse(null);
        if (plan == null) return true;
        String full = ns + ":" + place;
        List<String> names = List.of(Content.str(plan, "name", ""), Content.str(plan, "was", ""));
        List<WorldSystem.Site> sites = WorldSystem.sites(level.getServer(), ns).stream().filter(s -> s.id().equals(full) || names.contains(Content.str(s.json(), "name", ""))).toList();
        if (!sites.isEmpty()) return sites.stream().anyMatch(s -> s.box().inflatedBy(NEAR).isInside(pos));
        BlockPos point = WorldSystem.find(level.getServer(), full);
        if (point != null) return point.closerThan(pos, AROUND);
        Predicate<JsonObject> named = z -> Content.str(z, "id", "").equals(full) || names.contains(Content.str(z, "name", ""));
        if (Content.objects(Content.world(ns), "zones").stream().noneMatch(named)) return true;
        JsonObject zone = WorldSystem.zone(level, pos);
        return zone != null && named.test(zone);
    }
}
