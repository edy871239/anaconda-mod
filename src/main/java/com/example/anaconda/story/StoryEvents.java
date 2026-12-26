package com.example.anaconda.story;

import com.example.anaconda.AmazoniaRegion;
import com.example.anaconda.AnacondaMod;
import com.example.anaconda.Ruins;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
        Ruins.cabin(level, floor);
        player.setData(Story.CABIN.get(), floor);
        // O acampamento fica a 180 blocos, em direção aleatória; é montado quando o jogador chega perto
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        player.setData(Story.CAMP.get(), floor.offset((int) (Math.cos(angle) * 180), 0, (int) (Math.sin(angle) * 180)));
        player.teleportTo(x + 0.5, floor.getY() + 1, z + 0.5);

        Cutscenes.intro(player, floor);

        give(player, new ItemStack(AnacondaMod.CAMERA.get()));
        give(player, new ItemStack(AnacondaMod.REACTOR.get()));
        give(player, new ItemStack(AnacondaMod.LOCATOR.get()));
        give(player, Ruins.tutorial());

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
        buildLabIfClose(player, level);
        if (Cutscenes.busy(player)) return;
        if (level.dimension() == Level.OVERWORLD && player.getData(Story.TAMED.get())
                && !player.getData(Story.CENTRAL_DONE.get())) {
            BlockPos central = Story.central(player);
            double dx = central.getX() - player.getX();
            double dz = central.getZ() - player.getZ();
            if (dx * dx + dz * dz < 48 * 48 && level.isLoaded(central)) {
                BlockPos floor = new BlockPos(central.getX(), level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, central.getX(), central.getZ()) - 1, central.getZ());
                Ruins.central(level, floor);
                player.setData(Story.CENTRAL_DONE.get(), true);
                Cutscenes.revenge(player, floor);
                return;
            }
        }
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

    private static void buildLabIfClose(ServerPlayer player, ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !Story.labUnlocked(player)
                || player.getData(Story.LAB_BUILT.get())) return;
        BlockPos lab = Story.lab(player);
        double dx = lab.getX() - player.getX();
        double dz = lab.getZ() - player.getZ();
        if (dx * dx + dz * dz > 48 * 48 || !level.isLoaded(lab)) return;
        BlockPos floor = new BlockPos(lab.getX(),
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lab.getX(), lab.getZ()) - 1, lab.getZ());
        Ruins.lab(level, floor, player.getRandom());
        player.setData(Story.LAB.get(), floor);
        player.setData(Story.LAB_BUILT.get(), true);
    }

    private static void buildCampIfClose(ServerPlayer player, ServerLevel level) {
        BlockPos camp = player.getData(Story.CAMP.get());
        if (level.dimension() != Level.OVERWORLD || camp.equals(BlockPos.ZERO)
                || player.getData(Story.CAMP_BUILT.get())) return;
        double dx = camp.getX() - player.getX();
        double dz = camp.getZ() - player.getZ();
        if (dx * dx + dz * dz > 48 * 48 || !level.isLoaded(camp)) return;

        BlockPos floor = new BlockPos(camp.getX(),
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, camp.getX(), camp.getZ()) - 1, camp.getZ());
        Ruins.camp(level, floor, player.getRandom(), new ItemStack(AnacondaMod.FLUTE.get()));

        player.setData(Story.CAMP.get(), floor);
        player.setData(Story.CAMP_BUILT.get(), true);
        Story.say(player, "[Diário rasgado] A flauta faz ele parar. Mas cada vez para por menos tempo...",
                ChatFormatting.GRAY);
    }
}
