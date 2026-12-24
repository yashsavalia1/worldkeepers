package dev.worldkeepers.client;

import dev.worldkeepers.client.block.BlockClient;
import dev.worldkeepers.client.combat.CombatClient;
import dev.worldkeepers.client.mob.MobClient;
import dev.worldkeepers.client.skills.SkillClient;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.title.TitleClient;
import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.client.world.WorldClient;
import net.fabricmc.api.ClientModInitializer;

public final class WorldkeepersClient implements ClientModInitializer {
    /** Calls init() of a client system by name, so that this file compiles before its author has handed it in. */
    private static void start(String name) {
        try {
            Class.forName("dev.worldkeepers.client." + name).getMethod("init").invoke(null);
        } catch (ClassNotFoundException e) {
            dev.worldkeepers.Worldkeepers.LOG.warn("client.{} is not built yet", name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name, e);
        }
    }

    @Override
    public void onInitializeClient() {
        ClientFx.init();
        BlockClient.init();
        MobClient.init();
        WorldClient.init();
        CombatClient.init();
        SkillClient.init();
        dev.worldkeepers.client.gear.GearClient.init();
        dev.worldkeepers.client.pantry.PantryClient.init();
        dev.worldkeepers.client.trades.TradesClient.init();
        dev.worldkeepers.client.events.EventsClient.init();
        for (String c : new String[]{"portal.PortalClient", "economy.EconomyClient", "economy.gacha.GachaClient", "travel.TravelClient", "enchanting.EnchantingClient", "storage.StorageClient", "dungeon.DungeonClient", "farming.FarmingClient"}) start(c);
        StoryClient.init();
        UiClient.init();
        TitleClient.init();
    }
}
