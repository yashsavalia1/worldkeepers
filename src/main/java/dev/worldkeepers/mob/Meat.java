package dev.worldkeepers.mob;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import java.util.Set;

/** The animals of the other worlds that can be eaten. What they drop stands in content, what that becomes in fire in its furnace recipe. */
public final class Meat {
    /** Added in 0.4.5. Others would lose their places if these took up room meant for bats, snails, cats and moths. */
    private static final Set<String> NEW = Set.of("museum:dodo", "workshop:doughling", "bone_orchard:gourd_snail", "borrowed_moon:dust_ray");
    private static final Set<String> OLD = Set.of("buried_sun:soot_hen", "last_migration:hurrybeast", "last_migration:bellwether", "sleeping_kingdom:eider", "seventh_expedition:swatch_sheep", "false_heaven:still_lamb", "empty_throne:queue_goose");

    static {
        // The Workshop is full of berry bushes, whole herds died in them within two minutes.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> !source.is(DamageTypes.SWEET_BERRY_BUSH) || !(e instanceof WkMob m) || !has(m.def()));
    }

    private Meat() {}

    public static boolean has(MobDef d) {
        return NEW.contains(d.id) || OLD.contains(d.id);
    }

    static boolean extra(MobDef d) {
        return NEW.contains(d.id);
    }

    /** Runs right after the drops fell. The meat of a burning animal is cooked, like in Minecraft. */
    static void died(LivingEntity e, DamageSource source) {
        if (!(e instanceof WkMob m) || !(m.level() instanceof ServerLevel level) || !has(m.def())) return;
        if (m.natural) Spawner.rest(level, m.blockPosition());
        if (!m.isOnFire()) return;
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(.5), i -> i.tickCount == 0))
            level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(i.getItem()), level).map(r -> r.value().getResultItem(level.registryAccess()))
                .filter(s -> s.has(DataComponents.FOOD)).ifPresent(s -> i.setItem(s.copyWithCount(i.getItem().getCount())));
    }
}
