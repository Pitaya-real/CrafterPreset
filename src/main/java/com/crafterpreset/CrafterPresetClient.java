package com.crafterpreset;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.CrafterMenu;

public class CrafterPresetClient implements ClientModInitializer {
    private static final Path CONFIG =
            FabricLoader.getInstance().getConfigDir().resolve("crafterpreset.txt");

    // Kich thuoc GUI crafter cua Minecraft
    private static final int GUI_WIDTH = 176;
    private static final int GUI_HEIGHT = 166;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof CrafterScreen crafter)) return;

            CrafterMenu menu = crafter.getMenu();
            int x = (width - GUI_WIDTH) / 2 + 2;
            int y = (height - GUI_HEIGHT) / 2;

            Screens.getButtons(screen).add(Button
                    .builder(Component.translatable("crafterpreset.save"), b -> save(client, menu))
                    .bounds(x, y + 22, 22, 20)
                    .tooltip(Tooltip.create(Component.translatable("crafterpreset.save.tooltip")))
                    .build());

            Screens.getButtons(screen).add(Button
                    .builder(Component.translatable("crafterpreset.apply"), b -> apply(client, menu))
                    .bounds(x, y + 46, 22, 20)
                    .tooltip(Tooltip.create(Component.translatable("crafterpreset.apply.tooltip")))
                    .build());
        });
    }

    /** Luu 9 o thanh chuoi 9 ky tu: 1 = o bi khoa, 0 = o mo. */
    private static void save(Minecraft client, CrafterMenu menu) {
        StringBuilder layout = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            layout.append(menu.isSlotDisabled(i) ? '1' : '0');
        }
        try {
            Files.writeString(CONFIG, layout.toString());
            notify(client, Component.translatable("crafterpreset.saved"));
        } catch (IOException e) {
            notify(client, Component.translatable("crafterpreset.error"));
        }
    }

    private static void apply(Minecraft client, CrafterMenu menu) {
        if (client.player == null || client.gameMode == null || client.player.isSpectator()) return;

        if (!Files.exists(CONFIG)) {
            notify(client, Component.translatable("crafterpreset.empty"));
            return;
        }
        String layout;
        try {
            layout = Files.readString(CONFIG).trim();
        } catch (IOException e) {
            notify(client, Component.translatable("crafterpreset.error"));
            return;
        }
        if (!layout.matches("[01]{9}")) {
            notify(client, Component.translatable("crafterpreset.error"));
            return;
        }

        int skipped = 0;
        for (int i = 0; i < 9; i++) {
            boolean disable = layout.charAt(i) == '1';
            if (disable == menu.isSlotDisabled(i)) continue;
            // Game khong cho khoa o dang co do
            if (disable && menu.getSlot(i).hasItem()) {
                skipped++;
                continue;
            }
            menu.setSlotState(i, !disable);
            client.gameMode.handleSlotStateChanged(i, menu.containerId, !disable);
        }
        notify(client, skipped == 0
                ? Component.translatable("crafterpreset.applied")
                : Component.translatable("crafterpreset.skipped", skipped));
    }

    private static void notify(Minecraft client, Component message) {
        SystemToast.addOrUpdate(client.getToastManager(),
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.literal("Crafter Preset"), message);
    }
}
