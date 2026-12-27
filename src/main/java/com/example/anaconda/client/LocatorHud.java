package com.example.anaconda.client;

import com.example.anaconda.AnacondaMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;

/** Mostrador do localizador no canto superior direito. */
public final class LocatorHud {
    private LocatorHud() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        BlockPos target = LocatorScreen.target();
        if (player == null || target.equals(BlockPos.ZERO)
                || !player.getInventory().contains(stack -> stack.is(AnacondaMod.LOCATOR.get()))) return;

        int cx = graphics.guiWidth() - 34;
        int cy = 34;
        for (int y = -26; y <= 26; y++) {
            int half = (int) Math.sqrt(26 * 26 - y * y);
            graphics.fill(cx - half - 2, cy + y, cx + half + 2, cy + y + 1, 0xFF4A7A58);
            graphics.fill(cx - half, cy + y, cx + half, cy + y + 1, 0xE006120A);
        }
        double dx = target.getX() + 0.5 - player.getX();
        double dz = target.getZ() + 0.5 - player.getZ();
        double angle = Math.toRadians(Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot());
        for (int r = -8; r <= 20; r += 2) {
            int x = cx + (int) Math.round(Math.sin(angle) * r);
            int y = cy - (int) Math.round(Math.cos(angle) * r);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, r > 0 ? 0xFFE04040 : 0xFF909090);
        }
        graphics.centeredText(minecraft.font, (int) Math.sqrt(dx * dx + dz * dz) + " m", cx, cy + 31, 0xFFFFFFFF);
    }
}
