package dev.worldkeepers;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.UiSystem;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.Worlds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Worldkeepers implements ModInitializer {
    public static final String ID = "worldkeepers";
    public static final Logger LOG = LoggerFactory.getLogger("Worldkeepers");

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    /** The dimension of a world namespace. {@code firstmark}, {@code links} and {@code worldkeepers} are the Overworld. */
    public static ResourceKey<Level> dimension(String ns) {
        return switch (ns) {
            case "firstmark", "links", ID -> Level.OVERWORLD;
            default -> ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(ns, "world"));
        };
    }

    public static ServerLevel level(MinecraftServer server, String ns) {
        return server.getLevel(dimension(ns));
    }

    /** The world namespace of a level: {@code buried_sun:world} gives {@code buried_sun}, the Overworld gives {@code firstmark}. */
    public static String ns(Level level) {
        ResourceLocation id = level.dimension().location();
        return id.getPath().equals("world") ? id.getNamespace() : level.dimension() == Level.OVERWORLD ? "firstmark" : "";
    }

    /** Calls init() of a system by name, so that this file compiles before its author has handed it in. */
    private static void start(String name) {
        try {
            Class.forName("dev.worldkeepers." + name).getMethod("init").invoke(null);
        } catch (ClassNotFoundException e) {
            LOG.warn("{} is not built yet", name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name, e);
        }
    }

    @Override
    public void onInitialize() {
        Content.load();
        Net.init();
        Sounds.init();
        Sched.init();
        Facts.init();
        Keeper.init();
        Hooks.init();
        start("core.ListNames");
        BlockSystem.init();
        CombatSystem.init();
        SkillSystem.init();
        dev.worldkeepers.gear.GearSystem.init();
        dev.worldkeepers.pantry.PantrySystem.init();
        dev.worldkeepers.trades.TradesSystem.init();
        dev.worldkeepers.events.EventsSystem.init();
        dev.worldkeepers.economy.Marks.init();
        dev.worldkeepers.combat.Sets.init();
        dev.worldkeepers.gear.ToolSteps.init();
        MobSystem.init();
        WorldSystem.init();
        dev.worldkeepers.dungeon.Dungeons.init();
        dev.worldkeepers.travel.Waystations.init();
        for (String c : new String[]{"enchanting.Enchanting", "storage.Storage", "farming.Farming", "portal.Portals", "boss.Bosses", "economy.gacha.Gacha"}) start(c);
        StorySystem.init();
        UiSystem.init();
        Worlds.init();
    }
}
