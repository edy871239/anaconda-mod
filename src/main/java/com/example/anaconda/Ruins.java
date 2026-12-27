package com.example.anaconda;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Construções da história e os diários. */
public final class Ruins {
    private Ruins() {
    }

    public static ItemStack book(String title, String author, String... pages) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> content = Arrays.stream(pages)
                .map(page -> Filterable.passThrough((Component) Component.literal(page))).toList();
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough(title), author, 0, content, true));
        return stack;
    }

    /** Livrinho entregue na chegada. */
    public static ItemStack tutorial() {
        return book("Manual do Agente", "Central",
                "SOBREVIVÊNCIA\n\nEle caça à noite. Se sentir que está sendo observado, você tem 5 segundos.",
                "CÂMERA\n\nAponte para a cobra e use. Junte 5 fotos.\n\nREATOR\n\nUse para enviar as fotos.",
                "LOCALIZADOR\n\nEscolha um destino e siga a agulha. O laboratório abre com 3 fotos.",
                "FLAUTA\n\nEstá no acampamento abandonado. Cada uso dura menos que o anterior.",
                "DOMAR\n\nJogue carne de capivara (tecla Q). Quando ele comer, toque a flauta em até 30 segundos.",
                "SAÍDAS\n\nFuga: envie 5 fotos e use o sinalizador.\n\nOu descubra o que a Central esconde...");
    }

    // Diários de quem acampou na mata
    public static ItemStack randomDiary(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> book("Diário de Rosa", "Rosa, botânica",
                    "Dia 3. As sumaúmas daqui são maiores que qualquer registro. De noite, os cogumelos acendem.",
                    "Dia 9. Os sapos pararam de cantar. Não um por um. Todos juntos.",
                    "Dia 11. Achei uma casca de pele. Contei os passos ao lado dela. Vinte e dois.");
            case 1 -> book("Caderno do Tião", "Tião, barqueiro",
                    "Trouxe os doutores rio acima. Pagaram adiantado. Devia ter desconfiado.",
                    "Minha avó dizia: quando a mata fica quieta, não é que o bicho foi embora.",
                    "Vi um galho se mexer. Não ventava. O galho tinha olhos.");
            case 2 -> book("Registro 7", "Dr. Amaral",
                    "A Central quer imagens, não relatórios. Cinco fotos. Por que sempre cinco?",
                    "O Espécime não ataca de imediato. Ele observa. Está aprendendo a nossa rotina.",
                    "Os outros catorze espécimes não sobreviveram. Este sobreviveu aos outros catorze.");
            default -> book("Carta sem envio", "Lia",
                    "Mãe, volto em duas semanas. O trabalho é simples, só fotografar.",
                    "Não conta pro pai, mas tenho dormido na árvore. No chão dá pra ouvir ele passando.",
                    "Se o helicóptero não vier, eu desço o rio até a vila dos pescadores.");
        };
    }

    /** Altura do chão de verdade: ignora árvores e usa a mediana da área. */
    public static BlockPos ground(WorldGenLevel level, int x, int z, int radius) {
        int[] heights = new int[9];
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) heights[n++] = top(level, x + dx * radius, z + dz * radius);
        }
        Arrays.sort(heights);
        return new BlockPos(x, heights[4], z);
    }

    private static int top(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(
                x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (int i = 0; i < 48; i++) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) break;
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    // Alicerce que desce até terreno firme, sem deixar a construção flutuando
    private static void support(WorldGenLevel level, BlockPos from, BlockState state) {
        BlockPos pos = from;
        for (int i = 0; i < 12; i++) {
            BlockState here = level.getBlockState(pos);
            if (!here.isAir() && here.getFluidState().isEmpty() && !here.canBeReplaced()) return;
            set(level, pos, state);
            pos = pos.below();
        }
    }

    private static void lamp(WorldGenLevel level, BlockPos base) {
        set(level, base.above(1), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(level, base.above(2), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(level, base.above(3), Blocks.LANTERN.defaultBlockState());
    }

    public static void chest(WorldGenLevel level, BlockPos pos, ItemStack... items) {
        set(level, pos, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            for (int i = 0; i < items.length; i++) chest.setItem(12 + i, items[i]);
        }
    }

    /** Casa de início: 9x9 com varanda, telhado inclinado e chaminé. */
    public static void cabin(WorldGenLevel level, BlockPos c) {
        clear(level, c, 6, 9, Blocks.COBBLESTONE.defaultBlockState(), Blocks.PODZOL.defaultBlockState());
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean wall = Math.abs(x) == 4 || Math.abs(z) == 4;
                boolean post = (Math.abs(x) == 4 && (Math.abs(z) == 4 || z == 0)) || (Math.abs(z) == 4 && Math.abs(x) == 2);
                set(level, c.offset(x, 0, z), (wall ? Blocks.COBBLESTONE : Blocks.SPRUCE_PLANKS).defaultBlockState());
                for (int y = 1; y <= 3; y++) {
                    if (!wall) continue;
                    BlockState state = (post ? Blocks.STRIPPED_SPRUCE_LOG
                            : y == 1 ? Blocks.MOSSY_COBBLESTONE : Blocks.SPRUCE_PLANKS).defaultBlockState();
                    if (!post && y == 2 && (Math.abs(x) <= 1 || Math.abs(z) == 2)) state = Blocks.GLASS.defaultBlockState();
                    set(level, c.offset(x, y, z), state);
                }
            }
        }
        // Telhado de duas águas, com beiral
        for (int x = -5; x <= 5; x++) {
            int y = 4 + (5 - Math.abs(x)) / 2;
            for (int z = -5; z <= 5; z++) {
                BlockState roof = x == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                        : Blocks.DARK_OAK_STAIRS.defaultBlockState()
                                .setValue(StairBlock.FACING, x < 0 ? Direction.EAST : Direction.WEST);
                set(level, c.offset(x, y, z), roof);
                if (Math.abs(z) == 4 && Math.abs(x) <= 4) {
                    for (int fill = 4; fill < y; fill++) set(level, c.offset(x, fill, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        set(level, c.offset(0, 1, 4), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, c.offset(0, 2, 4), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // Varanda
        for (int x = -4; x <= 4; x++) {
            for (int z = 5; z <= 6; z++) set(level, c.offset(x, 0, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for (int x : new int[] {-4, -2, 2, 4}) set(level, c.offset(x, 1, 6), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(level, c.offset(-4, 2, 6), Blocks.LANTERN.defaultBlockState());
        // Caminho iluminado na entrada
        for (int z = 7; z <= 9; z++) set(level, c.offset(0, 0, z), Blocks.GRAVEL.defaultBlockState());
        lamp(level, c.offset(-2, 0, 8));
        lamp(level, c.offset(2, 0, 8));
        // Interior: estante, mesa, cama de campanha, lareira
        for (int x = -3; x <= -1; x++) {
            set(level, c.offset(x, 1, -3), Blocks.BOOKSHELF.defaultBlockState());
            if (x != -2) set(level, c.offset(x, 2, -3), Blocks.BOOKSHELF.defaultBlockState());
        }
        set(level, c.offset(3, 1, -3), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, c.offset(2, 1, -3), Blocks.BARREL.defaultBlockState());
        set(level, c.offset(3, 1, 0), Blocks.WOOL.green().defaultBlockState());
        set(level, c.offset(3, 1, 1), Blocks.SPRUCE_SLAB.defaultBlockState());
        set(level, c.offset(-3, 1, 0), Blocks.FURNACE.defaultBlockState());
        for (int y = 2; y <= 7; y++) set(level, c.offset(-3, y, 0), Blocks.COBBLESTONE.defaultBlockState());
        set(level, c.offset(3, 2, -3), Blocks.LANTERN.defaultBlockState());
        set(level, c.offset(-3, 1, 3), Blocks.LANTERN.defaultBlockState());
        chest(level, c.offset(1, 1, -3), book("Dossiê: Espécime 15", "Central",
                "Agente: a base de análise foi abandonada há 40 dias. Não há outros sobreviventes confirmados.",
                "Regra 1: não corra à noite. Regra 2: se sentir que está sendo observado, você está.",
                "Procure o acampamento da primeira equipe. Eles levaram um instrumento que o acalmava."));
    }

    /** Acampamento abandonado, com um diário no baú. */
    public static void camp(WorldGenLevel level, BlockPos c, RandomSource random, ItemStack... extra) {
        clear(level, c, 5, 5, Blocks.DIRT.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState());
        // Duas barracas em A, uma delas rasgada
        for (int side : new int[] {-3, 3}) {
            for (int z = -3; z <= 0; z++) {
                for (int[] p : new int[][] {{-1, 1}, {0, 2}, {1, 1}}) {
                    if (side > 0 && random.nextInt(3) == 0) continue;
                    set(level, c.offset(side + p[0], p[1], z), Blocks.WOOL.green().defaultBlockState());
                }
            }
            set(level, c.offset(side, 1, -2), Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        set(level, c.offset(0, 1, 1), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        set(level, c.offset(-2, 1, 2), Blocks.SPRUCE_LOG.defaultBlockState());
        set(level, c.offset(2, 1, 2), Blocks.SPRUCE_LOG.defaultBlockState());
        set(level, c.offset(0, 1, -3), Blocks.BARREL.defaultBlockState());
        set(level, c.offset(1, 1, -3), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, c.offset(4, 1, 3), Blocks.COBWEB.defaultBlockState());
        set(level, c.offset(-4, 1, 3), Blocks.SOUL_LANTERN.defaultBlockState());
        for (int x : new int[] {-5, 5}) {
            for (int z : new int[] {-5, 5}) lamp(level, c.offset(x, 0, z));
        }
        for (int z = 2; z <= 6; z++) set(level, c.offset(0, 0, z), Blocks.GRAVEL.defaultBlockState());
        for (int side : new int[] {-3, 3}) {
            for (int z : new int[] {-3, 0}) set(level, c.offset(side, 3, z), Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        blood(level, c.offset(2, 1, -1), random, 9);
        ItemStack[] items = Arrays.copyOf(extra, extra.length + 1);
        items[extra.length] = randomDiary(random);
        chest(level, c.offset(-1, 1, -3), items);
    }

    /** Laboratório escondido, liberado após 3 fotos. */
    public static void lab(WorldGenLevel level, BlockPos c, RandomSource random) {
        clear(level, c, 6, 6, Blocks.COBBLESTONE.defaultBlockState(), Blocks.SMOOTH_STONE.defaultBlockState());
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean wall = Math.abs(x) == 5 || Math.abs(z) == 5;
                for (int y = 1; y <= 4; y++) {
                    if (!wall || (z == 5 && Math.abs(x) <= 1 && y <= 3)) continue;
                    set(level, c.offset(x, y, z), (y == 2 && (x + z) % 3 == 0 ? Blocks.GLASS
                            : Blocks.SMOOTH_STONE).defaultBlockState());
                }
                // Teto desabado em parte
                if (random.nextInt(5) != 0) set(level, c.offset(x, 5, z), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            }
        }
        // Pilares e piso em quadrados
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if ((x + z) % 2 == 0) set(level, c.offset(x, 0, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
                if (Math.abs(x) == 5 && (Math.abs(z) == 5 || z == 0) || Math.abs(z) == 5 && Math.abs(x) == 2) {
                    for (int y = 1; y <= 5; y++) set(level, c.offset(x, y, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                }
            }
        }
        // Tanque de contenção quebrado
        for (int x = -3; x <= -1; x++) {
            for (int z = -3; z <= -1; z++) {
                set(level, c.offset(x, 1, z), Blocks.IRON_BLOCK.defaultBlockState());
                for (int y = 2; y <= 3; y++) {
                    if ((x != -2 || z != -2) && random.nextInt(3) != 0) set(level, c.offset(x, y, z), Blocks.GLASS.defaultBlockState());
                }
            }
        }
        set(level, c.offset(3, 1, -3), Blocks.BREWING_STAND.defaultBlockState());
        set(level, c.offset(2, 1, -3), Blocks.CAULDRON.defaultBlockState());
        set(level, c.offset(4, 1, 4), Blocks.COBWEB.defaultBlockState());
        set(level, c.offset(-4, 1, 4), Blocks.SOUL_LANTERN.defaultBlockState());
        set(level, c.offset(4, 1, -4), Blocks.SOUL_LANTERN.defaultBlockState());
        blood(level, c.offset(0, 1, -1), random, 18);
        chest(level, c.offset(1, 1, -4), book("Projeto Sucuri", "Laboratório da Central",
                "Os Espécimes 1 a 14 foram criados neste tanque. O 15 foi o primeiro a quebrar o vidro.",
                "As fotos não são para estudo. Servem para medir quanto ele cresceu depois de cada agente enviado.",
                "Os agentes não são observadores. São a alimentação. Nenhum resgate está previsto."));
    }

    /** Base da Central, alvo da vingança. */
    public static void central(WorldGenLevel level, BlockPos c) {
        clear(level, c, 8, 10, Blocks.COBBLESTONE.defaultBlockState(), Blocks.SMOOTH_STONE.defaultBlockState());
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                if (Math.abs(x) != 7 && Math.abs(z) != 7) continue;
                boolean tower = Math.abs(x) == 7 && Math.abs(z) == 7;
                for (int y = 1; y <= (tower ? 8 : 5); y++) {
                    set(level, c.offset(x, y, z), (tower || y == 5 ? Blocks.IRON_BLOCK
                            : y == 3 ? Blocks.GLASS : Blocks.SMOOTH_STONE).defaultBlockState());
                }
                if (tower) set(level, c.offset(x, 9, z), Blocks.LANTERN.defaultBlockState());
            }
        }
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                if (x % 3 == 0 || z % 3 == 0) set(level, c.offset(x, 0, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
        // Portão e mesa de comando
        for (int x = -1; x <= 1; x++) {
            for (int y = 1; y <= 3; y++) set(level, c.offset(x, y, 7), Blocks.AIR.defaultBlockState());
            set(level, c.offset(x, 1, -4), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        set(level, c.offset(0, 2, -4), Blocks.LANTERN.defaultBlockState());
    }

    /** Vila de pescadores atacada: palafitas quebradas, sangue e um píer. */
    public static void village(WorldGenLevel level, BlockPos c, RandomSource random) {
        int[][] houses = {{-8, -6}, {5, -7}, {-6, 5}};
        for (int h = 0; h < houses.length; h++) {
            BlockPos base = c.offset(houses[h][0], 0, houses[h][1]);
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
                    boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    set(level, base.offset(x, 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                    for (int y = 2; y <= 4; y++) {
                        boolean hole = !corner && (random.nextInt(6) == 0 || (x == 0 && z == 3 && y < 4));
                        set(level, base.offset(x, y, z), !edge || hole ? Blocks.AIR.defaultBlockState()
                                : (corner ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState());
                    }
                    if (corner) {
                        support(level, base.offset(x, 0, z), Blocks.SPRUCE_LOG.defaultBlockState());
                    }
                }
            }
            for (int x = -4; x <= 4; x++) {
                int y = 5 + (4 - Math.abs(x)) / 2;
                for (int z = -4; z <= 4; z++) {
                    if (random.nextInt(9) != 0) set(level, base.offset(x, y, z), x == 0
                            ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                            : Blocks.DARK_OAK_STAIRS.defaultBlockState()
                                    .setValue(StairBlock.FACING, x < 0 ? Direction.EAST : Direction.WEST));
                    if (Math.abs(z) == 3 && Math.abs(x) <= 3) {
                        for (int fill = 5; fill < y; fill++) set(level, base.offset(x, fill, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                    }
                }
            }
            blood(level, base.offset(0, 2, 0), random, 14);
            set(level, base.offset(-2, 2, -2), Blocks.BARREL.defaultBlockState());
            set(level, base.offset(2, 2, -2), Blocks.COBWEB.defaultBlockState());
            if (h == 0) chest(level, base.offset(0, 2, -2), book("Lista de nomes", "Dona Cida",
                    "Vila do Remanso. Éramos 23.",
                    "Primeiro sumiram os cachorros. Depois o Bento, que foi puxar a rede de noite.",
                    "Ela não arrombou a porta. Esperou a gente abrir."));
            if (h == 1) chest(level, base.offset(0, 2, -2), randomDiary(random));
        }
        // Píer partido e rastro de sangue até a água
        for (int z = -2; z <= 12; z++) {
            if (z == 8 || z == 9) continue;
            for (int x = 7; x <= 8; x++) set(level, c.offset(x, 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
            if (z % 4 == 0) {
                support(level, c.offset(7, 0, z), Blocks.SPRUCE_LOG.defaultBlockState());
                lamp(level, c.offset(8, 1, z));
            }
        }
        for (int z = -1; z <= 7; z++) blood(level, c.offset(7, 2, z), random, 2);
    }

    // Manchas espalhadas sobre blocos sólidos
    private static void blood(WorldGenLevel level, BlockPos center, RandomSource random, int tries) {
        for (int i = 0; i < tries; i++) {
            BlockPos pos = center.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) {
                set(level, pos, AmazonBlocks.BLOOD.get().defaultBlockState());
            }
        }
    }

    // Aterra o chão e abre espaço acima
    private static void clear(WorldGenLevel level, BlockPos c, int radius, int height, BlockState under, BlockState top) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius + 1; z++) {
                support(level, c.offset(x, -1, z), under);
                set(level, c.offset(x, 0, z), top);
                for (int y = 1; y <= height; y++) set(level, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        // 2 = avisa o cliente; 16 = não atualiza os vizinhos (a porta não quebra)
        level.setBlock(pos, state, 18);
    }
}
