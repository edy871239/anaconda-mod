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
import net.neoforged.neoforge.network.PacketDistributor;

public class LocatorItem extends Item {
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

        BlockPos pos = switch (target) {
            case 0 -> player.getData(Story.CABIN.get());
            case 1 -> player.getData(Story.CAMP.get());
            case 2 -> {
                Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(
                        biome -> biome.is(AmazoniaRegion.AMAZONIA), player.blockPosition(), 6400, 32, 64);
                yield found == null ? BlockPos.ZERO : found.getFirst();
            }
            case 3 -> {
                List<AnacondaEntity> snakes = Story.nearby(player, 128);
                yield snakes.isEmpty() ? BlockPos.ZERO : snakes.get(0).blockPosition();
            }
            case 4 -> {
                if (!Story.labUnlocked(player)) {
                    Story.say(player, "Localizador: sinal bloqueado. São necessárias 3 fotos.", ChatFormatting.RED);
                    yield BlockPos.ZERO;
                }
                yield Story.lab(player);
            }
            default -> BlockPos.ZERO;
        };
        PacketDistributor.sendToPlayer(player, new TargetPayload(pos));
    }
}
