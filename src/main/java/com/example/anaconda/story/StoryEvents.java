package com.example.anaconda.story;

import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.example.anaconda.Mobs;
import com.example.anaconda.Ruins;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Eventos da história e cenas do helicóptero / finais. */
public final class StoryEvents {
    private StoryEvents() {}

    /** Quem já recebeu o aviso de que está sendo vigiado. */
    private static final Set<UUID> WATCHED = new HashSet<>();
    /** Evita surgir um Espécime 15 novo a cada meio segundo. */
    private static final Map<UUID, Long> LAST_SPAWN = new HashMap<>();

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
        Story.say(player, "[Central] Ele caça só à noite. Não faça barulho.", ChatFormatting.RED);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        WATCHED.remove(id);
        LAST_SPAWN.remove(id);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 60 != 0 || player.isSpectator()) return;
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

        // Uma única consulta em cache (1 Hz) para vigia e surgimento
        boolean close = Story.anyWithin(player, 24);
        if (close && !WATCHED.contains(player.getUUID())) {
            WATCHED.add(player.getUUID());
            Story.say(player, "Algo está te vigiando...", ChatFormatting.DARK_RED);
            level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(),
                    SoundSource.HOSTILE, 1.0F, 0.6F);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
        } else if (!close && Story.noneWithin(player, 40)) {
            WATCHED.remove(player.getUUID());
        }

        // Só existe um Espécime 15: ele surge à noite, pelas costas de quem entra no habitat
        long last = LAST_SPAWN.getOrDefault(player.getUUID(), -1000L);
        if (level.isDarkOutside()
                && level.getBiome(player.blockPosition()).is(AnacondaMod.AMAZONIA)
                && Story.noneWithin(player, 64)
                && level.getGameTime() - last >= 200
                && player.getRandom().nextInt(5) == 0) {
            double yaw = Math.toRadians(player.getYRot());
            int x = (int) Math.floor(player.getX() + Math.sin(yaw) * 30);
            int z = (int) Math.floor(player.getZ() - Math.cos(yaw) * 30);
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (level.isLoaded(pos) && AnacondaMod.ANACONDA.get().spawn(level, pos, EntitySpawnReason.EVENT) != null) {
                LAST_SPAWN.put(player.getUUID(), level.getGameTime());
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

    /** Cenas do helicóptero, dos finais e a trilha sonora. */
    public static final class Cutscenes {
        private Cutscenes() {}

        private enum Kind { INTRO, ESCAPE, SWALLOW, REVENGE }

        private static final class Scene {
            final Kind kind;
            int tick;
            Mobs.HelicopterEntity heli;
            AnacondaEntity snake;
            Vec3 spot;
            GameType mode;

            Scene(Kind kind, Vec3 spot) {
                this.kind = kind;
                this.spot = spot;
            }
        }

        private static final Map<UUID, Scene> SCENES = new HashMap<>();

        public static boolean busy(ServerPlayer player) {
            return SCENES.containsKey(player.getUUID());
        }

        public static void intro(ServerPlayer player, BlockPos cabin) {
            SCENES.put(player.getUUID(), new Scene(Kind.INTRO, Vec3.atBottomCenterOf(cabin.offset(0, 1, 9))));
        }

        public static void escape(ServerPlayer player) {
            if (!busy(player)) SCENES.put(player.getUUID(), new Scene(Kind.ESCAPE, player.position()));
        }

        public static void revenge(ServerPlayer player, BlockPos central) {
            if (!busy(player)) SCENES.put(player.getUUID(), new Scene(Kind.REVENGE, Vec3.atBottomCenterOf(central.above())));
        }

        public static void title(ServerPlayer player, String title, String subtitle) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.literal(subtitle).withStyle(ChatFormatting.GRAY)));
            player.connection.send(new ClientboundSetTitleTextPacket(
                    Component.literal(title).withStyle(ChatFormatting.DARK_RED)));
        }

        private static void sound(ServerPlayer player, SoundEvent sound, float volume) {
            player.level().playSound(null, player.blockPosition(), sound, SoundSource.AMBIENT, volume, 1.0F);
        }

        // Ser morto pela cobra vira o final original: ela engole o jogador
        @SubscribeEvent
        public static void onDeath(LivingDeathEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)
                    || !(event.getSource().getEntity() instanceof AnacondaEntity snake) || snake.isTamed()) return;
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
            player.stopRiding();
            Scene scene = new Scene(Kind.SWALLOW, player.position());
            scene.snake = snake;
            scene.mode = player.gameMode();
            player.setGameMode(GameType.SPECTATOR);
            snake.setNoAi(true);
            snake.swallow();
            SCENES.put(player.getUUID(), scene);
            sound(player, AnacondaMod.SWALLOW_SOUND.get(), 2.0F);
        }

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            Scene scene = SCENES.remove(player.getUUID());
            if (scene != null) finish(player, scene);
        }

        @SubscribeEvent
        public static void onTick(PlayerTickEvent.Post event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            Scene scene = SCENES.get(player.getUUID());
            if (scene == null) {
                soundtrack(player);
                return;
            }
            scene.tick++;
            boolean done = switch (scene.kind) {
                case INTRO -> tickIntro(player, scene);
                case ESCAPE -> tickEscape(player, scene);
                case SWALLOW -> tickSwallow(player, scene);
                case REVENGE -> tickRevenge(player, scene);
            };
            if (done) {
                SCENES.remove(player.getUUID());
                finish(player, scene);
            }
        }

        private static void finish(ServerPlayer player, Scene scene) {
            player.stopRiding();
            if (scene.heli != null) scene.heli.discard();
            if (scene.kind == Kind.SWALLOW) {
                player.setGameMode(scene.mode);
                scene.snake.setNoAi(false);
                scene.snake.setTarget(null);
            }
            if (scene.kind == Kind.SWALLOW || scene.kind == Kind.ESCAPE) {
                BlockPos cabin = player.getData(Story.CABIN.get());
                player.teleportTo(cabin.getX() + 0.5, cabin.getY() + 1, cabin.getZ() + 0.5);
            }
        }

        private static Mobs.HelicopterEntity spawnHeli(ServerPlayer player, Vec3 at) {
            Mobs.HelicopterEntity heli = AnacondaMod.HELICOPTER.get().spawn((ServerLevel) player.level(),
                    BlockPos.containing(at), EntitySpawnReason.EVENT);
            if (heli != null) heli.setPos(at.x, at.y, at.z);
            return heli;
        }

        // Aceleração suave no começo e no fim
        private static double ease(double value) {
            double x = Math.max(0, Math.min(1, value));
            return x * x * (3 - 2 * x);
        }

        private static void fly(Scene scene, Vec3 from, Vec3 to, double progress) {
            Vec3 pos = from.lerp(to, ease(progress));
            scene.heli.setPos(pos.x, pos.y, pos.z);
            float yaw = (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
            scene.heli.setYRot(yaw);
            scene.heli.setYBodyRot(yaw);
        }

        private static boolean tickIntro(ServerPlayer player, Scene scene) {
            Vec3 sky = scene.spot.add(70, 30, 40);
            if (scene.tick == 20) {
                scene.heli = spawnHeli(player, sky);
                if (scene.heli == null) return true;
                player.startRiding(scene.heli);
                title(player, "ESPÉCIME 15", "Base de análise, Amazônia");
            }
            if (scene.heli == null) return false;
            if (scene.tick % 40 == 0) sound(player, AnacondaMod.HELICOPTER_SOUND.get(), 1.5F);
            if (scene.tick <= 240) {
                fly(scene, sky, scene.spot.add(0, 0.5, 0), (scene.tick - 20) / 220.0);
                if (!player.isPassenger()) player.startRiding(scene.heli);
            } else if (scene.tick == 250) {
                player.stopRiding();
                player.teleportTo(scene.spot.x - 2, scene.spot.y, scene.spot.z);
                Story.say(player, "[Piloto] Não fico aqui depois que escurece. Boa sorte.", ChatFormatting.YELLOW);
            } else if (scene.tick > 270) {
                fly(scene, scene.spot.add(0, 0.5, 0), sky, (scene.tick - 270) / 120.0);
            }
            return scene.tick >= 390;
        }

        private static boolean tickEscape(ServerPlayer player, Scene scene) {
            Vec3 sky = scene.spot.add(-60, 30, -30);
            Vec3 land = scene.spot.add(4, 0.5, 0);
            if (scene.tick == 1) {
                scene.heli = spawnHeli(player, sky);
                if (scene.heli == null) return true;
                Story.say(player, "[Piloto] Estou vendo o sinal! Fica aí!", ChatFormatting.YELLOW);
            }
            if (scene.tick % 40 == 1) sound(player, AnacondaMod.HELICOPTER_SOUND.get(), 1.5F);
            if (scene.tick <= 160) {
                fly(scene, sky, land, scene.tick / 160.0);
            } else {
                if (!player.isPassenger()) player.startRiding(scene.heli);
                if (scene.tick > 200) fly(scene, land, land.add(80, 50, 0), (scene.tick - 200) / 200.0);
            }
            if (scene.tick == 320) title(player, "FINAL: FUGA", "Você saiu vivo. Algo na mata viu você partir.");
            return scene.tick >= 420;
        }

        private static boolean tickSwallow(ServerPlayer player, Scene scene) {
            AnacondaEntity snake = scene.snake;
            if (!snake.isAlive()) return true;
            double yaw = Math.toRadians(snake.yBodyRot);
            // Câmera de lado, olhando para o meio do corpo
            Vec3 middle = snake.position().add(Math.sin(yaw) * 2, 0.5, -Math.cos(yaw) * 2);
            player.teleportTo(middle.x + Math.cos(yaw) * 6, middle.y + 2, middle.z + Math.sin(yaw) * 6);
            if (scene.tick % 10 == 2) player.lookAt(EntityAnchorArgument.Anchor.EYES, middle);
            if (scene.tick == 60) sound(player, AnacondaMod.SWALLOW_SOUND.get(), 2.0F);
            if (scene.tick % 30 == 0) sound(player, AnacondaMod.HEART_SOUND.get(), 1.5F);
            if (scene.tick == 120) title(player, "FINAL: ENGOLIDO", "Espécime 15 está de barriga cheia.");
            return scene.tick >= 240;
        }

        private static boolean tickRevenge(ServerPlayer player, Scene scene) {
            ServerLevel level = (ServerLevel) player.level();
            BlockPos center = BlockPos.containing(scene.spot);
            if (scene.tick == 1) {
                scene.snake = AnacondaMod.ANACONDA.get().spawn(level, center, EntitySpawnReason.EVENT);
                if (scene.snake == null) return true;
                scene.snake.tame();
                sound(player, AnacondaMod.HISS_SOUND.get(), 3.0F);
                title(player, "Ele veio com você", "A Central não esperava visitas.");
            }
            // As paredes vão caindo
            if (scene.tick % 4 == 0 && scene.tick < 200) {
                for (int i = 0; i < 5; i++) {
                    int side = player.getRandom().nextBoolean() ? 7 : -7;
                    int along = player.getRandom().nextInt(15) - 7;
                    boolean alongX = player.getRandom().nextBoolean();
                    BlockPos pos = center.offset(alongX ? along : side, player.getRandom().nextInt(5), alongX ? side : along);
                    level.destroyBlock(pos, false);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX(), pos.getY(), pos.getZ(), 6, 0.5, 0.5, 0.5, 0.02);
                }
            }
            if (scene.tick == 210) title(player, "FINAL: VINGANÇA", "Ninguém mais será enviado para alimentá-lo.");
            return scene.tick >= 260;
        }

        // Música e batidas do coração (usa o cache de entidades, sem nova varredura)
        private static void soundtrack(ServerPlayer player) {
            if (player.isSpectator()) return;
            ServerLevel level = (ServerLevel) player.level();
            if (player.tickCount % 960 == 100 && level.getBiome(player.blockPosition()).is(AnacondaMod.AMAZONIA)) {
                sound(player, AnacondaMod.MUSIC_SOUND.get(), 0.7F);
            }
            if (player.tickCount % 40 == 0 && Story.anyWithin(player, 16)) {
                sound(player, AnacondaMod.HEART_SOUND.get(), 1.0F);
            }
        }
    }
}
