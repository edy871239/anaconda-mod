package com.example.anaconda.story;

import com.example.anaconda.AnacondaEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CameraItem extends Item {
    public CameraItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        player.getCooldowns().addCooldown(player.getItemInHand(hand), 20 * 8);
        level.playSound(null, player.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.6F);

        Vec3 look = player.getViewVector(1.0F);
        for (AnacondaEntity snake : Story.nearby(player, 32)) {
            Vec3 toSnake = snake.getEyePosition().subtract(player.getEyePosition()).normalize();
            if (look.dot(toSnake) > 0.85 && player.hasLineOfSight(snake)) {
                int photos = player.getData(Story.PHOTOS.get()) + 1;
                player.setData(Story.PHOTOS.get(), photos);
                Story.say(player, "*clic* Espécime 15 registrado. Fotos na câmera: " + photos, ChatFormatting.GREEN);
                return InteractionResult.SUCCESS;
            }
        }
        Story.say(player, "*clic* A foto não mostra nada... ou quase nada.", ChatFormatting.GRAY);
        return InteractionResult.SUCCESS;
    }
}
