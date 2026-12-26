package com.example.anaconda.story;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Sinalizador: chama o helicóptero de resgate. */
public class FlareItem extends Item {
    public FlareItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 100);
        if (!level.canSeeSky(player.blockPosition().above())) {
            Story.say(player, "Preciso de céu aberto para o sinalizador.", ChatFormatting.GRAY);
        } else {
            Cutscenes.escape(server);
        }
        return InteractionResult.SUCCESS;
    }
}
