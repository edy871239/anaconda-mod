package com.example.anaconda.story;

import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class FluteItem extends Item {
    public FluteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 20 * 20);
        level.playSound(null, player.blockPosition(), AnacondaMod.FLUTE_SOUND.get(), SoundSource.PLAYERS, 2.0F, 1.0F);

        List<AnacondaEntity> snakes = Story.nearby(player, 24);
        if (snakes.isEmpty()) return InteractionResult.SUCCESS;

        for (AnacondaEntity snake : snakes) {
            if (snake.isTamed()) return InteractionResult.SUCCESS;
            if (snake.isFed()) {
                snake.tame();
                player.setData(Story.TAMED.get(), true);
                ItemStack medallion = new ItemStack(AnacondaMod.MEDALLION.get());
                if (!player.getInventory().add(medallion)) player.drop(medallion, false);
                Story.say(player, "Ele abaixa a cabeça. Agora é seu. Algo cai da boca dele: um medalhão da Central.",
                        ChatFormatting.GOLD);
                return InteractionResult.SUCCESS;
            }
        }

        // Cada uso funciona por menos tempo: 8 s, 6,5 s, 5 s... até parar de funcionar
        int uses = player.getData(Story.FLUTE_USES.get());
        int ticks = 160 - uses * 30;
        player.setData(Story.FLUTE_USES.get(), uses + 1);

        if (ticks <= 20) {
            Story.say(player, "Ele ouve a música... e continua vindo.", ChatFormatting.DARK_RED);
        } else {
            snakes.forEach(snake -> snake.charm(ticks, player));
            Story.say(player, "O Espécime 15 ergue a cabeça, hipnotizado.", ChatFormatting.LIGHT_PURPLE);
        }
        return InteractionResult.SUCCESS;
    }
}
