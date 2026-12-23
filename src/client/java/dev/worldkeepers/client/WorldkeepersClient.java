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
        StoryClient.init();
        UiClient.init();
        TitleClient.init();
    }
}
