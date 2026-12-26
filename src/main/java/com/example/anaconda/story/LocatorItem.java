package com.example.anaconda.story;

import com.example.anaconda.AmazoniaRegion;
import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.example.anaconda.client.LocatorScreen;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public class LocatorItem extends Item {
    private static final String[] DIRECTIONS =
            {"sul", "sudoeste", "oeste", "noroeste", "norte", "nordeste", "leste", "sudeste"};

    public LocatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // A classe da tela só é carregada no cliente
        if (level.isClientSide()) LocatorScreen.open();
        return InteractionResult.SUCCESS;
    }

    /** Roda no servidor quando o jogador escolhe um destino. */
    public static void locate(ServerPlayer player, int target) {
        if (!player.getMainHandItem().is(AnacondaMod.LOCATOR.get())
                && !player.getOffhandItem().is(AnacondaMod.LOCATOR.get())) return;
        ServerLevel level = (ServerLevel) player.level();

        // Casinha e acampamento ficam no mundo normal
        if (level.dimension() != Level.OVERWORLD) {
            Story.say(player, "Localizador: sem sinal nesta dimensão.", ChatFormatting.RED);
            return;
        }

        switch (target) {
            case 0 -> report(player, "Casinha", player.getData(Story.CABIN.get()));
            case 1 -> report(player, "Acampamento", player.getData(Story.CAMP.get()));
            case 2 -> {
                if (level.getBiome(player.blockPosition()).is(AmazoniaRegion.AMAZONIA)) {
                    Story.say(player, "Você já está na Amazônia.", ChatFormatting.AQUA);
                    return;
                }
                Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(
                        biome -> biome.is(AmazoniaRegion.AMAZONIA), player.blockPosition(), 6400, 32, 64);
                report(player, "Amazônia", found == null ? BlockPos.ZERO : found.getFirst());
            }
            case 3 -> {
                List<AnacondaEntity> snakes = Story.nearby(player, 128);
                if (snakes.isEmpty()) {
                    Story.say(player, "Sem sinal do Espécime 15... por enquanto.", ChatFormatting.GRAY);
                } else {
                    report(player, "Espécime 15", snakes.get(0).blockPosition());
                }
            }
            default -> {
            }
        }
    }

    private static void report(Player player, String what, BlockPos target) {
        if (target.equals(BlockPos.ZERO)) {
            Story.say(player, what + ": local não encontrado.", ChatFormatting.RED);
            return;
        }
        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        double angle = Math.toDegrees(Math.atan2(-dx, dz));
        String direction = DIRECTIONS[Math.floorMod((int) Math.round(angle / 45.0), 8)];
        Story.say(player, what + ": " + (int) Math.sqrt(dx * dx + dz * dz) + " blocos a " + direction,
                ChatFormatting.AQUA);
    }
}
