package com.example.anaconda.story;

import com.example.anaconda.AnacondaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class ReactorItem extends Item {
    public ReactorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);

        int photos = player.getData(Story.PHOTOS.get());
        int sent = player.getData(Story.SENT.get());

        // Dentro do laboratório, o reator transmite a verdade
        if (player instanceof ServerPlayer server && player.getData(Story.LAB_BUILT.get())
                && player.blockPosition().closerThan(player.getData(Story.LAB.get()), 8.0)) {
            Cutscenes.title(server, "FINAL: A VERDADE", "Os arquivos foram transmitidos. O mundo agora sabe.");
            return InteractionResult.SUCCESS;
        }
        // Missão já cumprida: garante que o jogador tenha o sinalizador
        if (sent >= Story.GOAL && !player.getInventory().contains(new ItemStack(AnacondaMod.FLARE.get()))) {
            player.getInventory().add(new ItemStack(AnacondaMod.FLARE.get()));
        }
        if (photos == 0) {
            Story.say(player, "[Central] Nada para receber. Precisamos de imagens. (" + sent + "/" + Story.GOAL + ")",
                    ChatFormatting.YELLOW);
            return InteractionResult.SUCCESS;
        }

        int total = sent + photos;
        player.setData(Story.SENT.get(), total);
        player.setData(Story.PHOTOS.get(), 0);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);

        Story.say(player, "[Central] Recebido. (" + Math.min(total, Story.GOAL) + "/" + Story.GOAL + ")",
                ChatFormatting.YELLOW);
        if (sent < 1) {
            Story.say(player, "[Central] É maior do que o relatório dizia. Não deixe que ela te siga.",
                    ChatFormatting.YELLOW);
        }
        if (sent < Story.GOAL && total >= Story.GOAL) {
            Story.say(player, "[Central] Missão cumprida. O resgate foi cancelado... mas sobrou um sinalizador na sua mochila.",
                    ChatFormatting.DARK_RED);
            player.getInventory().add(new ItemStack(AnacondaMod.FLARE.get()));
        }
        return InteractionResult.SUCCESS;
    }
}
