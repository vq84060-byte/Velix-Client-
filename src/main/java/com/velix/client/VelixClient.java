package com.velix.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class VelixClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Updater.start();
        com.velix.client.menu.InGameMenu.register();
        // Trên giao diện Minecraft gốc có nút nhỏ góc trên trái để quay lại giao diện Velix.
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen.getClass() == TitleScreen.class) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Velix"), b -> {
                    VelixState.vanilla = false;
                    client.setScreen(new TitleScreen());
                }).dimensions(6, 6, 44, 18).build());
            }
        });
    }
}
