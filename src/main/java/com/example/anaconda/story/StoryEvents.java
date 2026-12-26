package com.example.anaconda.story;

import com.example.anaconda.AmazoniaRegion;
import com.example.anaconda.AnacondaMod;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = AnacondaMod.MODID)
public class StoryEvents {
    // Quem já recebeu o aviso de que está sendo vigiado
    private static final Set<UUID> WATCHED = new HashSet<>();

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.getData(Story.STARTED.get())) return;
        player.setData(Story.STARTED.get(), true);

        ServerLevel level = (ServerLevel) player.level();
        int x = player.getBlockX();
        int z = player.getBlockZ();
        BlockPos floor = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        buildCabin(level, floor);
        player.setData(Story.CABIN.get(), floor);
        // O acampamento fica a 180 blocos, em direção aleatória; é montado quando o jogador chega perto
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        player.setData(Story.CAMP.get(), floor.offset((int) (Math.cos(angle) * 180), 0, (int) (Math.sin(angle) * 180)));
        player.teleportTo(x + 0.5, floor.getY() + 1, z + 0.5);

        give(player, new ItemStack(AnacondaMod.CAMERA.get()));
        give(player, new ItemStack(AnacondaMod.REACTOR.get()));
        give(player, new ItemStack(AnacondaMod.LOCATOR.get()));

        Story.say(player, "[Central] Agente, se está lendo isto, o transporte já foi embora.", ChatFormatting.YELLOW);
        Story.say(player, "[Central] Fotografe o Espécime 15 (" + Story.GOAL + " fotos) e envie pelo Reator.",
                ChatFormatting.YELLOW);
        Story.say(player, "[Central] Ele caça à noite. Não faça barulho.", ChatFormatting.RED);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 40 != 0 || player.isSpectator()) return;
        ServerLevel level = (ServerLevel) player.level();
        buildCampIfClose(player, level);
        if (player.isCreative()) return;

        boolean close = !Story.nearby(player, 24).isEmpty();
        if (close && !WATCHED.contains(player.getUUID())) {
            WATCHED.add(player.getUUID());
            Story.say(player, "Algo está te vigiando...", ChatFormatting.DARK_RED);
            level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(),
                    SoundSource.HOSTILE, 1.0F, 0.6F);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
        } else if (!close && Story.nearby(player, 40).isEmpty()) {
            WATCHED.remove(player.getUUID());
        }

        // Só existe um Espécime 15: ele surge à noite, pelas costas de quem entra no habitat
        if (level.isDarkOutside()
                && level.getBiome(player.blockPosition()).is(AmazoniaRegion.AMAZONIA)
                && Story.nearby(player, 128).isEmpty()
                && player.getRandom().nextInt(5) == 0) {
            double yaw = Math.toRadians(player.getYRot());
            int x = (int) Math.floor(player.getX() + Math.sin(yaw) * 30);
            int z = (int) Math.floor(player.getZ() - Math.cos(yaw) * 30);
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (level.isLoaded(pos)) {
                AnacondaMod.ANACONDA.get().spawn(level, pos, EntitySpawnReason.EVENT);
            }
        }
    }

    private static void buildCampIfClose(ServerPlayer player, ServerLevel level) {
        BlockPos camp = player.getData(Story.CAMP.get());
        if (level.dimension() != Level.OVERWORLD || camp.equals(BlockPos.ZERO)
                || player.getData(Story.CAMP_BUILT.get())) return;
        double dx = camp.getX() - player.getX();
        double dz = camp.getZ() - player.getZ();
        if (dx * dx + dz * dz > 48 * 48 || !level.isLoaded(camp)) return;

        BlockPos floor = new BlockPos(camp.getX(),
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, camp.getX(), camp.getZ()), camp.getZ());
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                for (int y = -3; y < 0; y++) set(level, floor.offset(x, y, z), Blocks.COARSE_DIRT.defaultBlockState());
                for (int y = 0; y <= 3; y++) set(level, floor.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
        // Barraca rasgada
        for (int z = -2; z <= 0; z++) {
            set(level, floor.offset(-2, 0, z), Blocks.WOOL.green().defaultBlockState());
            set(level, floor.offset(0, 0, z), Blocks.WOOL.green().defaultBlockState());
            if (z != -1) set(level, floor.offset(-1, 1, z), Blocks.WOOL.green().defaultBlockState());
        }
        set(level, floor.offset(2, 0, 2), Blocks.COBWEB.defaultBlockState());
        set(level, floor.offset(1, 0, -2), Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(floor.offset(1, 0, -2)) instanceof ChestBlockEntity chest) {
            chest.setItem(13, new ItemStack(AnacondaMod.FLUTE.get()));
        }
        set(level, floor.offset(1, 0, 1), Blocks.SOUL_LANTERN.defaultBlockState());

        player.setData(Story.CAMP.get(), floor);
        player.setData(Story.CAMP_BUILT.get(), true);
        Story.say(player, "[Diário rasgado] A flauta faz ele parar. Mas cada vez para por menos tempo...",
                ChatFormatting.GRAY);
    }

    // Casinha de madeira 7x7, com porta voltada para o sul
    private static void buildCabin(ServerLevel level, BlockPos center) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean wall = Math.abs(x) == 3 || Math.abs(z) == 3;
                boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                for (int y = -4; y < 0; y++) set(level, center.offset(x, y, z), Blocks.COBBLESTONE.defaultBlockState());
                set(level, center.offset(x, 0, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = 1; y <= 3; y++) {
                    BlockState state = corner ? Blocks.SPRUCE_LOG.defaultBlockState()
                            : wall ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                            : Blocks.AIR.defaultBlockState();
                    if (wall && !corner && y == 2 && (x == 0 || z == 0)) state = Blocks.GLASS.defaultBlockState();
                    set(level, center.offset(x, y, z), state);
                }
                set(level, center.offset(x, 4, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        set(level, center.offset(0, 1, 3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, center.offset(0, 2, 3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(level, center.offset(-2, 1, -2), Blocks.LANTERN.defaultBlockState());
        set(level, center.offset(2, 1, -2), Blocks.CRAFTING_TABLE.defaultBlockState());
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        // 2 = avisa o cliente; 16 = não atualiza os vizinhos (a porta não quebra)
        level.setBlock(pos, state, 18);
    }
}
