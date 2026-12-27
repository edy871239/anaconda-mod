package com.example.anaconda.story;

import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.example.anaconda.client.LocatorScreen;
import com.mojang.datafixers.util.Pair;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Progresso da missão e itens da história. */
public final class Story {
    private Story() {}

    public static final int GOAL = 5;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, AnacondaMod.MODID);

    public static final Supplier<AttachmentType<Boolean>> STARTED = bool("started");
    public static final Supplier<AttachmentType<Integer>> PHOTOS = integer("photos");
    public static final Supplier<AttachmentType<Integer>> SENT = integer("sent");
    public static final Supplier<AttachmentType<Integer>> FLUTE_USES = integer("flute_uses");
    public static final Supplier<AttachmentType<Boolean>> CAMP_BUILT = bool("camp_built");
    public static final Supplier<AttachmentType<Boolean>> LAB_BUILT = bool("lab_built");
    public static final Supplier<AttachmentType<Boolean>> TAMED = bool("tamed");
    public static final Supplier<AttachmentType<Boolean>> CENTRAL_DONE = bool("central_done");
    public static final Supplier<AttachmentType<BlockPos>> CABIN = pos("cabin");
    public static final Supplier<AttachmentType<BlockPos>> CAMP = pos("camp");
    public static final Supplier<AttachmentType<BlockPos>> LAB = pos("lab");

    private static Supplier<AttachmentType<Boolean>> bool(String name) {
        return ATTACHMENTS.register(name, () -> AttachmentType.builder(() -> false)
                .serialize(com.mojang.serialization.Codec.BOOL.fieldOf("value")).copyOnDeath().build());
    }

    private static Supplier<AttachmentType<Integer>> integer(String name) {
        return ATTACHMENTS.register(name, () -> AttachmentType.builder(() -> 0)
                .serialize(com.mojang.serialization.Codec.INT.fieldOf("value")).copyOnDeath().build());
    }

    private static Supplier<AttachmentType<BlockPos>> pos(String name) {
        return ATTACHMENTS.register(name, () -> AttachmentType.builder(() -> BlockPos.ZERO)
                .serialize(BlockPos.CODEC.fieldOf("value")).copyOnDeath().build());
    }

    public static BlockPos central(Player player) {
        return player.getData(CABIN.get()).offset(500, 0, -400);
    }

    public static boolean labUnlocked(Player player) {
        return player.getData(PHOTOS.get()) + player.getData(SENT.get()) >= 3;
    }

    /** O laboratório fica a 300 blocos da casinha. */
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

    /* ---- Consulta em cache: uma única varredura por segundo em vez de várias por tick ---- */
    private static final double CACHE_RADIUS = 48.0;
    private static final long CACHE_TICKS = 20;
    private static UUID cachePlayer;
    private static Level cacheLevel;
    private static long cacheTime;
    private static final List<AnacondaEntity> cache = new ArrayList<>();

    private static List<AnacondaEntity> cached(Player player) {
        Level level = player.level();
        if (!level.equals(cacheLevel) || !player.getUUID().equals(cachePlayer)
                || level.getGameTime() - cacheTime >= CACHE_TICKS) {
            cache.clear();
            cache.addAll(nearby(player, CACHE_RADIUS));
            cachePlayer = player.getUUID();
            cacheLevel = level;
            cacheTime = level.getGameTime();
        }
        return cache;
    }

    public static boolean anyWithin(Player player, double radius) {
        double r2 = radius * radius;
        for (AnacondaEntity snake : cached(player)) {
            if (snake.distanceToSqr(player) <= r2) return true;
        }
        return false;
    }

    public static AnacondaEntity firstWithin(Player player, double radius) {
        double r2 = radius * radius;
        for (AnacondaEntity snake : cached(player)) {
            if (snake.distanceToSqr(player) <= r2) return snake;
        }
        return null;
    }

    public static boolean noneWithin(Player player, double radius) {
        return !anyWithin(player, radius);
    }

    /* ---- Pacotes de rede ---- */

    /** O cliente avisa ao servidor qual destino foi escolhido no menu do localizador. */
    public record ChooseTargetPayload(int target) implements CustomPacketPayload {
        public static final Type<ChooseTargetPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "choose_target"));
        public static final StreamCodec<ByteBuf, ChooseTargetPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, ChooseTargetPayload::target, ChooseTargetPayload::new);

        @Override public Type<ChooseTargetPayload> type() { return TYPE; }
    }

    /** O servidor envia ao cliente para onde a bússola deve apontar. */
    public record TargetPayload(BlockPos pos) implements CustomPacketPayload {
        public static final Type<TargetPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "target"));
        public static final StreamCodec<ByteBuf, TargetPayload> CODEC =
                StreamCodec.composite(BlockPos.STREAM_CODEC, TargetPayload::pos, TargetPayload::new);

        @Override public Type<TargetPayload> type() { return TYPE; }
    }

    /** Roda no servidor quando o jogador escolhe um destino. */
    public static void locate(ServerPlayer player, int target) {
        if (!player.getMainHandItem().is(AnacondaMod.LOCATOR.get())
                && !player.getOffhandItem().is(AnacondaMod.LOCATOR.get())) return;
        ServerLevel level = (ServerLevel) player.level();

        if (level.dimension() != Level.OVERWORLD) {
            say(player, "Localizador: sem sinal nesta dimensão.", ChatFormatting.RED);
            return;
        }

        BlockPos pos = switch (target) {
            case 0 -> player.getData(CABIN.get());
            case 1 -> player.getData(CAMP.get());
            case 2 -> {
                Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(
                        biome -> biome.is(AnacondaMod.AMAZONIA), player.blockPosition(), 6400, 32, 64);
                yield found == null ? BlockPos.ZERO : found.getFirst();
            }
            case 3 -> {
                List<AnacondaEntity> snakes = nearby(player, 64);
                yield snakes.isEmpty() ? BlockPos.ZERO : snakes.get(0).blockPosition();
            }
            case 4 -> {
                if (!labUnlocked(player)) {
                    say(player, "Localizador: sinal bloqueado. São necessárias 3 fotos.", ChatFormatting.RED);
                    yield BlockPos.ZERO;
                }
                yield lab(player);
            }
            default -> BlockPos.ZERO;
        };
        PacketDistributor.sendToPlayer(player, new TargetPayload(pos));
    }

    /* ---- Itens ---- */

    public static class CameraItem extends Item {
        public CameraItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 20 * 8);
            level.playSound(null, player.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.6F);

            var look = player.getViewVector(1.0F);
            for (AnacondaEntity snake : nearby(player, 32)) {
                var toSnake = snake.getEyePosition().subtract(player.getEyePosition()).normalize();
                if (look.dot(toSnake) > 0.85 && player.hasLineOfSight(snake)) {
                    int photos = player.getData(PHOTOS.get()) + 1;
                    player.setData(PHOTOS.get(), photos);
                    say(player, "*clic* Espécime 15 registrado. Fotos na câmera: " + photos, ChatFormatting.GREEN);
                    return InteractionResult.SUCCESS;
                }
            }
            say(player, "*clic* A foto não mostra nada... ou quase nada.", ChatFormatting.GRAY);
            return InteractionResult.SUCCESS;
        }
    }

    public static class LocatorItem extends Item {
        public LocatorItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) LocatorScreen.open();
            return InteractionResult.SUCCESS;
        }
    }

    public static class FluteItem extends Item {
        public FluteItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 20 * 20);
            level.playSound(null, player.blockPosition(), AnacondaMod.FLUTE_SOUND.get(), SoundSource.PLAYERS, 2.0F, 1.0F);

            List<AnacondaEntity> snakes = nearby(player, 24);
            if (snakes.isEmpty()) return InteractionResult.SUCCESS;

            for (AnacondaEntity snake : snakes) {
                if (snake.isTamed()) return InteractionResult.SUCCESS;
                if (snake.isFed()) {
                    snake.tame();
                    player.setData(TAMED.get(), true);
                    ItemStack medallion = new ItemStack(AnacondaMod.MEDALLION.get());
                    if (!player.getInventory().add(medallion)) player.drop(medallion, false);
                    say(player, "Ele abaixa a cabeça. Agora é seu. Algo cai da boca dele: um medalhão da Central.",
                            ChatFormatting.GOLD);
                    return InteractionResult.SUCCESS;
                }
            }

            // Cada uso funciona por menos tempo: 8 s, 6,5 s, 5 s... até parar de funcionar
            int uses = player.getData(FLUTE_USES.get());
            int ticks = 160 - uses * 30;
            player.setData(FLUTE_USES.get(), uses + 1);

            if (ticks <= 20) {
                say(player, "Ele ouve a música... e continua vindo.", ChatFormatting.DARK_RED);
            } else {
                snakes.forEach(snake -> snake.charm(ticks, player));
                say(player, "O Espécime 15 ergue a cabeça, hipnotizado.", ChatFormatting.LIGHT_PURPLE);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class FlareItem extends Item {
        public FlareItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 100);
            if (!level.canSeeSky(player.blockPosition().above())) {
                say(player, "Preciso de céu aberto para o sinalizador.", ChatFormatting.GRAY);
            } else {
                StoryEvents.Cutscenes.escape(server);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class ReactorItem extends Item {
        public ReactorItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);

            int photos = player.getData(PHOTOS.get());
            int sent = player.getData(SENT.get());

            if (player instanceof ServerPlayer server && player.getData(LAB_BUILT.get())
                    && player.blockPosition().closerThan(player.getData(LAB.get()), 8.0)) {
                StoryEvents.Cutscenes.title(server, "FINAL: A VERDADE", "Os arquivos foram transmitidos. O mundo agora sabe.");
                return InteractionResult.SUCCESS;
            }
            if (sent >= GOAL && !player.getInventory().contains(new ItemStack(AnacondaMod.FLARE.get()))) {
                player.getInventory().add(new ItemStack(AnacondaMod.FLARE.get()));
            }
            if (photos == 0) {
                say(player, "[Central] Nada para receber. Precisamos de imagens. (" + sent + "/" + GOAL + ")",
                        ChatFormatting.YELLOW);
                return InteractionResult.SUCCESS;
            }

            int total = sent + photos;
            player.setData(SENT.get(), total);
            player.setData(PHOTOS.get(), 0);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);

            say(player, "[Central] Recebido. (" + Math.min(total, GOAL) + "/" + GOAL + ")", ChatFormatting.YELLOW);
            if (sent < 1) {
                say(player, "[Central] É maior do que o relatório dizia. Não deixe que ela te siga.",
                        ChatFormatting.YELLOW);
            }
            if (sent < GOAL && total >= GOAL) {
                say(player, "[Central] Missão cumprida. O resgate foi cancelado... mas sobrou um sinalizador na sua mochila.",
                        ChatFormatting.DARK_RED);
                player.getInventory().add(new ItemStack(AnacondaMod.FLARE.get()));
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class MedallionItem extends Item {
        public MedallionItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            BlockPos central = central(player);
            say(player, "A Central fica em X " + central.getX() + ", Z " + central.getZ()
                    + ". Eles vão pagar.", ChatFormatting.GOLD);
            return InteractionResult.SUCCESS;
        }
    }
}
