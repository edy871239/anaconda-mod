package com.example.anaconda.story;

import com.example.anaconda.AnacondaMod;
import com.example.anaconda.Ruins;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Modo história: um mapa próprio, em outra dimensão. Comando /historia. */
@EventBusSubscriber(modid = AnacondaMod.MODID)
public final class StoryMode {
    private static final ResourceKey<Level> MAP = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "historia"));

    // Pontos da história (x, z), na ordem em que são visitados
    private static final int[][] SITES = {{0, 0}, {60, -30}, {20, -95}, {-60, -95}, {0, -155}};
    private static final String[] GOALS = {
            "Capítulo 1: siga o caminho até o acampamento.",
            "Capítulo 2: pegue a flauta e vá até a vila.",
            "Capítulo 3: atravesse o rio até o laboratório.",
            "Capítulo 4: vá até a Central. Ele está esperando."};

    private StoryMode() {
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("historia")
                .executes(context -> enter(context.getSource().getPlayerOrException()))
                .then(Commands.literal("sair")
                        .executes(context -> leave(context.getSource().getPlayerOrException()))));
    }

    private static int enter(ServerPlayer player) {
        ServerLevel map = ((ServerLevel) player.level()).getServer().getLevel(MAP);
        if (map == null) {
            Story.say(player, "O mapa da história não carregou.", ChatFormatting.RED);
            return 0;
        }
        BlockPos marker = new BlockPos(0, -20, 0);
        if (!map.getBlockState(marker).is(Blocks.LODESTONE)) {
            build(map);
            map.setBlock(marker, Blocks.LODESTONE.defaultBlockState(), 2);
        }
        BlockPos start = Ruins.ground(map, 0, 10, 0);
        player.teleportTo(map, 0.5, start.getY() + 1, 10.5, Set.<Relative>of(), 180.0F, 0.0F, true);
        player.setData(Story.CHAPTER.get(), 0); // recomeça os capítulos
        Story.say(player, GOALS[0], ChatFormatting.YELLOW);
        return 1;
    }

    private static int leave(ServerPlayer player) {
        if (player.level().dimension() != MAP) return 0;
        ServerLevel world = ((ServerLevel) player.level()).getServer().overworld();
        BlockPos cabin = player.getData(Story.CABIN.get());
        player.teleportTo(world, cabin.getX() + 0.5, cabin.getY() + 1, cabin.getZ() + 0.5,
                Set.<Relative>of(), 0.0F, 0.0F, true);
        return 1;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                || player.level().dimension() != MAP) return;
        int chapter = player.getData(Story.CHAPTER.get());
        if (chapter >= SITES.length - 1) return;
        int[] next = SITES[chapter + 1];
        double dx = next[0] - player.getX();
        double dz = next[1] - player.getZ();
        if (dx * dx + dz * dz > 100) return;
        chapter++;
        player.setData(Story.CHAPTER.get(), chapter);
        if (chapter < GOALS.length) {
            Story.say(player, GOALS[chapter], ChatFormatting.YELLOW);
        } else {
            ServerLevel map = (ServerLevel) player.level();
            BlockPos lair = Ruins.ground(map, 0, -175, 0).above();
            AnacondaMod.ANACONDA.get().spawn(map, lair, EntitySpawnReason.EVENT);
            Story.say(player, "Capítulo final: o Espécime 15 chegou. Use a flauta e a carne.", ChatFormatting.DARK_RED);
        }
    }

    private static void set(ServerLevel map, int x, int y, int z, BlockState state) {
        map.setBlock(new BlockPos(x, y, z), state, 2);
    }

    private static double distance(int x, int z, int[] a, int[] b) {
        double vx = b[0] - a[0];
        double vz = b[1] - a[1];
        double t = Math.max(0, Math.min(1, ((x - a[0]) * vx + (z - a[1]) * vz) / (vx * vx + vz * vz)));
        return Math.hypot(x - a[0] - vx * t, z - a[1] - vz * t);
    }

    private static void build(ServerLevel map) {
        RandomSource random = RandomSource.create(15);
        int g = Ruins.ground(map, 0, 0, 0).getY();
        // Rio, caminhos e borda da mata
        for (int x = -100; x <= 100; x++) {
            for (int z = -200; z <= 45; z++) {
                boolean river = Math.abs(z - (-62 + (int) (5 * Math.sin(x / 14.0)))) <= 4;
                boolean path = false;
                for (int i = 0; i + 1 < SITES.length; i++) path |= distance(x, z, SITES[i], SITES[i + 1]) < 1.8;
                if (river) {
                    set(map, x, g, z, Blocks.WATER.defaultBlockState());
                    set(map, x, g - 1, z, Blocks.WATER.defaultBlockState());
                    if (path) set(map, x, g, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                } else if (path) {
                    set(map, x, g, z, Blocks.DIRT_PATH.defaultBlockState());
                }
                if (x == -100 || x == 100 || z == -200 || z == 45) {
                    for (int y = 1; y <= 8; y++) set(map, x, g + y, z, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                }
            }
        }
        // Árvores, longe dos caminhos e das construções
        BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int tree = 0; tree < 450; tree++) {
            int x = random.nextInt(190) - 95;
            int z = random.nextInt(235) - 195;
            boolean free = Math.abs(z + 62) > 14 && Math.hypot(x, z + 175) > 14;
            for (int i = 0; i < SITES.length; i++) free &= Math.hypot(x - SITES[i][0], z - SITES[i][1]) > 16;
            for (int i = 0; i + 1 < SITES.length; i++) free &= distance(x, z, SITES[i], SITES[i + 1]) > 5;
            if (!free) continue;
            int height = 6 + random.nextInt(6);
            for (int ox = -2; ox <= 2; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    for (int y = height - 1; y <= height + 1; y++) {
                        if (Math.abs(ox) + Math.abs(oz) < (y > height ? 2 : 4)) set(map, x + ox, g + y, z + oz, leaves);
                    }
                }
            }
            for (int y = 1; y <= height; y++) set(map, x, g + y, z, Blocks.JUNGLE_LOG.defaultBlockState());
        }
        Ruins.cabin(map, new BlockPos(0, g, 0));
        Ruins.camp(map, new BlockPos(60, g, -30), random, new ItemStack(AnacondaMod.FLUTE.get()),
                new ItemStack(AnacondaMod.MEAT.get(), 8));
        Ruins.village(map, new BlockPos(20, g, -95), random);
        Ruins.lab(map, new BlockPos(-60, g, -95), random);
        Ruins.central(map, new BlockPos(0, g, -155));
    }
}
