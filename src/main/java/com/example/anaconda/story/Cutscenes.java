package com.example.anaconda.story;

import com.example.anaconda.AmazoniaRegion;
import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.example.anaconda.HelicopterEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Cenas do helicóptero, dos finais e a trilha sonora. */
@EventBusSubscriber(modid = AnacondaMod.MODID)
public class Cutscenes {
    private enum Kind { INTRO, ESCAPE, SWALLOW, REVENGE }

    private static final class Scene {
        final Kind kind;
        int tick;
        HelicopterEntity heli;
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
        AMBIENT_AT.remove(player.getUUID());
        CHASE_AT.remove(player.getUUID());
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

    private static HelicopterEntity spawnHeli(ServerPlayer player, Vec3 at) {
        HelicopterEntity heli = AnacondaMod.HELICOPTER.get().spawn((ServerLevel) player.level(),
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
        if (scene.tick == 2) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
            title(player, "40 dias sem contato", "A Central enviou mais um agente. Você.");
            sound(player, AnacondaMod.AMBIENT_TERROR.get(), 1.0F);
        }
        if (scene.tick == 110) title(player, "Catorze morreram", "O décimo quinto escapou.");
        if (scene.tick == 190) title(player, "Não faça barulho", "A mata está quieta demais.");
        if (scene.tick == 300) {
            sound(player, AnacondaMod.HISS_SOUND.get(), 2.5F);
            title(player, "Ele sabe que você chegou", "");
        }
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

    private static final Map<UUID, Integer> AMBIENT_AT = new HashMap<>();
    private static final Map<UUID, Integer> CHASE_AT = new HashMap<>();

    // Trilha de terror e batidas do coração
    private static void soundtrack(ServerPlayer player) {
        if (player.isSpectator()) return;
        ServerLevel level = (ServerLevel) player.level();
        UUID id = player.getUUID();
        int now = player.tickCount;
        boolean hunted = now % 10 == 0 ? Story.nearby(player, 28).stream().anyMatch(s -> !s.isTamed())
                : CHASE_AT.getOrDefault(id, 0) > now;
        if (hunted) {
            if (CHASE_AT.getOrDefault(id, 0) <= now) {
                stop(player, "terror_ambiente");
                AMBIENT_AT.remove(id);
                sound(player, AnacondaMod.CHASE_TERROR.get(), 1.0F);
                CHASE_AT.put(id, now + 240); // 12 s
            }
        } else if (now % 20 == 0 && CHASE_AT.getOrDefault(id, 0) <= now && AMBIENT_AT.getOrDefault(id, 0) <= now
                && (level.isDarkOutside() || level.getBiome(player.blockPosition()).is(AmazoniaRegion.AMAZONIA))) {
            sound(player, AnacondaMod.AMBIENT_TERROR.get(), 0.8F);
            AMBIENT_AT.put(id, now + 800); // 40 s
        }
        if (now % 25 == 0 && Story.nearby(player, 16).stream().anyMatch(snake -> !snake.isTamed())) {
            sound(player, AnacondaMod.HEART_SOUND.get(), 1.0F);
        }
    }

    private static void stop(ServerPlayer player, String name) {
        player.connection.send(new ClientboundStopSoundPacket(
                Identifier.fromNamespaceAndPath(AnacondaMod.MODID, name), SoundSource.AMBIENT));
    }
}
