package com.example.anaconda.client;

import com.example.anaconda.story.ChooseTargetPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class LocatorScreen extends Screen {
    private static final String[] OPTIONS =
            {"Casinha inicial", "Acampamento abandonado", "Habitat (Amazônia)", "Espécime 15"};

    private LocatorScreen() {
        super(Component.literal("Localizador"));
    }

    public static void open() {
        Minecraft.getInstance().setScreenAndShow(new LocatorScreen());
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int top = height / 2 - 55;
        for (int i = 0; i < OPTIONS.length; i++) {
            int target = i;
            addRenderableWidget(Button.builder(Component.literal(OPTIONS[i]), button -> {
                ClientPacketDistributor.sendToServer(new ChooseTargetPayload(target));
                onClose();
            }).bounds(left, top + i * 24, 200, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Fechar"), button -> onClose())
                .bounds(left, top + OPTIONS.length * 24 + 8, 200, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
