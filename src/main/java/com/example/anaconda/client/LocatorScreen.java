package com.example.anaconda.client;

import com.example.anaconda.story.ChooseTargetPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class LocatorScreen extends Screen {
    private static final String[] OPTIONS =
            {"Casinha", "Acampamento", "Amazônia", "Espécime 15", "Laboratório [3 fotos]"};
    // Desenhos de 9x9: casa, barraca, árvore, cobra, frasco
    private static final String[][] ICONS = {
            {"....#....", "...###...", "..#####..", ".#######.", "#########", ".##...##.", ".##...##.", ".##...##.", "........."},
            {".........", "....#....", "...###...", "...#.#...", "..##.##..", "..#...#..", ".##...##.", "#########", "........."},
            {"..#####..", ".#######.", "#########", ".#######.", "...###...", "....#....", "....#....", "...###...", "........."},
            {"..####...", ".#....#..", ".#.......", "..###....", ".....##..", ".......#.", ".#....#..", "..####...", "........."},
            {"...###...", "....#....", "....#....", "...#.#...", "..#...#..", ".#######.", ".#######.", "..#####..", "........."}};

    private static BlockPos target = BlockPos.ZERO;
    private int selected = -1;
    private float needle;

    private LocatorScreen() {
        super(Component.literal("Localizador"));
    }

    public static void open() {
        Minecraft.getInstance().setScreenAndShow(new LocatorScreen());
    }

    public static BlockPos target() {
        return target;
    }

    public static void point(BlockPos pos) {
        target = pos;
    }

    @Override
    protected void init() {
        int left = width / 2 - 140;
        int top = height / 2 - 65;
        for (int i = 0; i < OPTIONS.length; i++) {
            int option = i;
            addRenderableWidget(Button.builder(Component.literal(OPTIONS[i]), button -> {
                selected = option;
                target = BlockPos.ZERO;
                ClientPacketDistributor.sendToServer(new ChooseTargetPayload(option));
            }).bounds(left, top + i * 22, 130, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Fechar"), button -> onClose())
                .bounds(left, top + OPTIONS.length * 22 + 6, 130, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int cx = width / 2 + 70;
        int cy = height / 2 - 10;
        graphics.fill(width / 2 - 150, height / 2 - 90, width / 2 + 150, height / 2 + 85, 0xE0101C14);
        graphics.centeredText(font, "LOCALIZADOR  -  CENTRAL", width / 2, height / 2 - 82, 0xFF7CFFB0);
        // Mostrador redondo
        for (int y = -55; y <= 55; y++) {
            int half = (int) Math.sqrt(55 * 55 - y * y);
            graphics.fill(cx - half, cy + y, cx + half, cy + y + 1, 0xFF06120A);
            graphics.fill(cx - half - 2, cy + y, cx - half, cy + y + 1, 0xFF4A7A58);
            graphics.fill(cx + half, cy + y, cx + half + 2, cy + y + 1, 0xFF4A7A58);
        }
        graphics.centeredText(font, "frente", cx, cy - 50, 0xFF4A7A58);

        if (selected >= 0) {
            String[] icon = ICONS[selected];
            for (int y = 0; y < 9; y++) {
                for (int x = 0; x < 9; x++) {
                    if (icon[y].charAt(x) == '#') {
                        graphics.fill(cx - 9 + x * 2, cy + 14 + y * 2, cx - 7 + x * 2, cy + 16 + y * 2, 0xFFD8C878);
                    }
                }
            }
        }

        var player = Minecraft.getInstance().player;
        String info = selected < 0 ? "Escolha um destino" : "Sem sinal";
        float wanted = needle + 7.0F; // sem destino, a agulha gira
        if (player != null && !target.equals(BlockPos.ZERO)) {
            double dx = target.getX() + 0.5 - player.getX();
            double dz = target.getZ() + 0.5 - player.getZ();
            wanted = (float) Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot();
            info = (int) Math.sqrt(dx * dx + dz * dz) + " blocos";
        }
        float turn = ((wanted - needle) % 360.0F + 540.0F) % 360.0F - 180.0F;
        needle += turn * 0.15F;
        double angle = Math.toRadians(needle);
        for (int r = -14; r <= 42; r += 2) {
            int x = cx + (int) Math.round(Math.sin(angle) * r);
            int y = cy - (int) Math.round(Math.cos(angle) * r);
            int size = r > 34 ? 3 : 2;
            graphics.fill(x - size, y - size, x + size, y + size, r > 0 ? 0xFFE04040 : 0xFF909090);
        }
        graphics.centeredText(font, info, cx, cy + 62, 0xFFFFFFFF);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
