package com.example.anaconda.story;

import net.minecraft.ChatFormatting;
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
            Story.say(player, "[Central] Missão cumprida. O resgate... foi cancelado. Sinto muito.",
                    ChatFormatting.DARK_RED);
        }
        return InteractionResult.SUCCESS;
    }
}
