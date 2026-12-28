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

    private static final Path LANG_CONFIG =
            FabricLoader.getInstance().getConfigDir().resolve("crafterpreset_lang.txt");

    // Mac dinh la tieng Anh
    private static boolean useVietnamese = loadLanguage();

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

            // Ba nut xep doc ben trai luoi 3x3
            Button saveButton = Button.builder(Component.empty(), btn -> save(client, menu))
                    .bounds(x, y + 17, 22, 18).build();
            Button applyButton = Button.builder(Component.empty(), btn -> apply(client, menu))
                    .bounds(x, y + 35, 22, 18).build();
            Button langButton = Button.builder(Component.empty(), btn -> {
                        toggleLanguage(client);
                        refresh(saveButton, applyButton, btn);
                    })
                    .bounds(x, y + 53, 22, 18).build();
            refresh(saveButton, applyButton, langButton);

            Screens.getButtons(screen).add(saveButton);
            Screens.getButtons(screen).add(applyButton);
            Screens.getButtons(screen).add(langButton);
        });
    }

    private static void refresh(Button save, Button apply, Button lang) {
        save.setMessage(text("Save", "Lưu"));
        save.setTooltip(Tooltip.create(text("Save the current slot layout", "Lưu cấu hình các ô hiện tại")));
        apply.setMessage(text("Set", "Đặt"));
        apply.setTooltip(Tooltip.create(text("Apply the saved layout to this crafter", "Đặt cấu hình đã lưu cho crafter này")));
        lang.setMessage(text("EN", "VI"));
        lang.setTooltip(Tooltip.create(text("Language: English (click for Tiếng Việt)", "Ngôn ngữ: Tiếng Việt (bấm để đổi sang English)")));
    }

    private static Component text(String english, String vietnamese) {
        return Component.literal(useVietnamese ? vietnamese : english);
    }

    private static boolean loadLanguage() {
        try {
            return Files.exists(LANG_CONFIG) && Files.readString(LANG_CONFIG).trim().equals("vi");
        } catch (IOException e) {
            return false;
        }
    }

    private static void toggleLanguage(Minecraft client) {
        useVietnamese = !useVietnamese;
        try {
            Files.writeString(LANG_CONFIG, useVietnamese ? "vi" : "en");
        } catch (IOException e) {
            notify(client, text("Could not save the language", "Không lưu được ngôn ngữ"));
        }
    }

    /** Luu 9 o thanh chuoi 9 ky tu: 1 = o bi khoa, 0 = o mo. */
    private static void save(Minecraft client, CrafterMenu menu) {
        StringBuilder layout = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            layout.append(menu.isSlotDisabled(i) ? '1' : '0');
        }
        try {
            Files.writeString(CONFIG, layout.toString());
            notify(client, text("Layout saved", "Đã lưu cấu hình"));
        } catch (IOException e) {
            notify(client, text("Config file error", "Lỗi đọc/ghi file cấu hình"));
        }
    }

    private static void apply(Minecraft client, CrafterMenu menu) {
        if (client.player == null || client.gameMode == null || client.player.isSpectator()) return;

        if (!Files.exists(CONFIG)) {
            notify(client, text("No saved layout yet", "Chưa lưu cấu hình nào"));
            return;
        }
        String layout;
        try {
            layout = Files.readString(CONFIG).trim();
        } catch (IOException e) {
            notify(client, text("Config file error", "Lỗi đọc/ghi file cấu hình"));
            return;
        }
        if (!layout.matches("[01]{9}")) {
            notify(client, text("Config file error", "Lỗi đọc/ghi file cấu hình"));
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
                ? text("Layout applied", "Đã đặt cấu hình")
                : text("Skipped filled slots: " + skipped, "Số ô có đồ bị bỏ qua: " + skipped));
    }

    private static void notify(Minecraft client, Component message) {
        SystemToast.addOrUpdate(client.getToastManager(),
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.literal("Crafter Preset"), message);
    }
}
