package com.example.anaconda.client;

import com.example.anaconda.AnacondaMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Tela inicial: mata à noite, chuva e dois olhos observando. */
@EventBusSubscriber(modid = AnacondaMod.MODID, value = Dist.CLIENT)
public class JungleMenuScreen extends Screen {
    // Ligado quando o jogador pede o menu original
    private static boolean classic;

    private JungleMenuScreen() {
        super(Component.literal("Espécime 15"));
    }

    @SubscribeEvent
    public static void onOpen(ScreenEvent.Opening event) {
        if (!classic && event.getNewScreen() instanceof TitleScreen) event.setNewScreen(new JungleMenuScreen());
    }

    @Override
    protected void init() {
        int left = width / 2 - 90;
        int top = height / 2;
        addRenderableWidget(Button.builder(Component.literal("Entrar na mata"),
                button -> Minecraft.getInstance().setScreenAndShow(new SelectWorldScreen(this)))
                .bounds(left, top, 180, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Menu clássico e opções"), button -> {
            classic = true;
            Minecraft.getInstance().setScreenAndShow(new TitleScreen());
        }).bounds(left, top + 24, 180, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Sair"), button -> Minecraft.getInstance().stop())
                .bounds(left, top + 48, 180, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        long time = System.currentTimeMillis();
        // Céu em degradê
        for (int y = 0; y < height; y += 4) {
            int shade = y * 30 / Math.max(1, height);
            graphics.fill(0, y, width, y + 4, 0xFF000000 | (6 << 16) | ((14 + shade) << 8) | (16 + shade / 2));
        }
        // Árvores em duas camadas
        for (int layer = 0; layer < 2; layer++) {
            int color = layer == 0 ? 0xFF0B1F14 : 0xFF040C07;
            for (int x = layer * 23; x < width + 40; x += 46) {
                int top = height / 4 + layer * 40 + (x * 37 % 41);
                graphics.fill(x - 4, top, x + 4, height, color);
                for (int r = 0; r < 4; r++) {
                    graphics.fill(x - 26 + r * 6, top - r * 7, x + 26 - r * 6, top - r * 7 + 8, color);
                }
            }
        }
        // Os olhos aparecem de tempos em tempos e piscam
        long cycle = time % 9000;
        if (cycle > 2500 && (cycle < 5200 || cycle > 5400) && cycle < 8000) {
            int x = width - 70;
            int y = height - 45;
            for (int eye : new int[] {0, 26}) {
                graphics.fill(x + eye, y, x + eye + 10, y + 5, 0xFFE8C020);
                graphics.fill(x + eye + 4, y, x + eye + 6, y + 5, 0xFF100800);
            }
        }
        // Chuva
        for (int i = 0; i < 90; i++) {
            int x = (i * 97) % Math.max(1, width);
            int y = (int) ((i * 53 + time / 3) % Math.max(1, height));
            graphics.fill(x, y, x + 1, y + 7, 0x506A90A0);
        }
        graphics.centeredText(font, "E S P É C I M E   1 5", width / 2, height / 2 - 50, 0xFFE04040);
        graphics.centeredText(font, "Algo na Amazônia está te esperando", width / 2, height / 2 - 34, 0xFF9AB8A0);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
