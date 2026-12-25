package com.caxar72.forestdrop.client;

import com.caxar72.forestdrop.ForestAirdrop;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class ForestAirdropClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HandledScreens.register(ForestAirdrop.BARREL_SCREEN, ForestAirdropScreen::new);
    }
}
