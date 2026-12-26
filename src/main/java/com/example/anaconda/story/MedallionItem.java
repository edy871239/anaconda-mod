package com.example.anaconda.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Recompensa por domar: revela onde fica a Central. */
public class MedallionItem extends Item {
    public MedallionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos central = Story.central(player);
        Story.say(player, "A Central fica em X " + central.getX() + ", Z " + central.getZ()
                + ". Eles vão pagar.", ChatFormatting.GOLD);
        return InteractionResult.SUCCESS;
    }
}
