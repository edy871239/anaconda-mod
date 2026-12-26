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
        BlockPos cabin = player.getData(Story.CABIN.get());
        Story.say(player, "A Central fica em X " + (cabin.getX() + 500) + ", Z " + (cabin.getZ() - 400)
                + ". Eles vão pagar.", ChatFormatting.GOLD);
        return InteractionResult.SUCCESS;
    }
}
