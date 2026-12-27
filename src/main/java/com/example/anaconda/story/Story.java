package com.example.anaconda.story;

import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Progresso da missão, salvo em cada jogador. */
public class Story {
    public static final int GOAL = 5;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, AnacondaMod.MODID);

    public static final Supplier<AttachmentType<Boolean>> STARTED = ATTACHMENTS.register("started",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());
    // Fotos na câmera, ainda não enviadas
    public static final Supplier<AttachmentType<Integer>> PHOTOS = ATTACHMENTS.register("photos",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).copyOnDeath().build());
    public static final Supplier<AttachmentType<Integer>> SENT = ATTACHMENTS.register("sent",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).copyOnDeath().build());

    public static final Supplier<AttachmentType<Integer>> FLUTE_USES = ATTACHMENTS.register("flute_uses",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).copyOnDeath().build());
    public static final Supplier<AttachmentType<BlockPos>> CABIN = ATTACHMENTS.register("cabin",
            () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC.fieldOf("value")).copyOnDeath().build());
    public static final Supplier<AttachmentType<BlockPos>> CAMP = ATTACHMENTS.register("camp",
            () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC.fieldOf("value")).copyOnDeath().build());
    public static final Supplier<AttachmentType<Boolean>> CAMP_BUILT = ATTACHMENTS.register("camp_built",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());

    public static final Supplier<AttachmentType<BlockPos>> LAB = ATTACHMENTS.register("lab",
            () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC.fieldOf("value")).copyOnDeath().build());
    public static final Supplier<AttachmentType<Boolean>> LAB_BUILT = ATTACHMENTS.register("lab_built",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());

    public static final Supplier<AttachmentType<Boolean>> TAMED = ATTACHMENTS.register("tamed",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());
    public static final Supplier<AttachmentType<Boolean>> CENTRAL_DONE = ATTACHMENTS.register("central_done",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());

    public static final Supplier<AttachmentType<Integer>> CHAPTER = ATTACHMENTS.register("chapter",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).copyOnDeath().build());

    public static BlockPos central(Player player) {
        return player.getData(CABIN.get()).offset(500, 0, -400);
    }

    public static boolean labUnlocked(Player player) {
        return player.getData(PHOTOS.get()) + player.getData(SENT.get()) >= 3;
    }

    // O laboratório fica a 300 blocos da casinha
    public static BlockPos lab(Player player) {
        BlockPos pos = player.getData(LAB.get());
        if (pos.equals(BlockPos.ZERO)) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            pos = player.getData(CABIN.get()).offset((int) (Math.cos(angle) * 300), 0, (int) (Math.sin(angle) * 300));
            player.setData(LAB.get(), pos);
        }
        return pos;
    }

    public static void say(Player player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(text).withStyle(color));
    }

    public static List<AnacondaEntity> nearby(Player player, double radius) {
        return player.level().getEntitiesOfClass(AnacondaEntity.class,
                player.getBoundingBox().inflate(radius), AnacondaEntity::isAlive);
    }
}
