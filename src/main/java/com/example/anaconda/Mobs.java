package com.example.anaconda;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Capivara (presa) e helicóptero (cenas). */
public final class Mobs {
    private Mobs() {}

    public static class CapybaraEntity extends PathfinderMob {
        public CapybaraEntity(EntityType<? extends CapybaraEntity> type, Level level) {
            super(type, level);
        }

        public static AttributeSupplier.Builder createAttributes() {
            return Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, 12.0)
                    .add(Attributes.MOVEMENT_SPEED, 0.2);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new PanicGoal(this, 1.6));
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, AnacondaEntity.class, 10.0F, 1.2, 1.6));
            goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
            goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F));
            goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        }
    }

    /** Helicóptero das cenas: movido pelo roteiro em Cutscenes. */
    public static class HelicopterEntity extends PathfinderMob {
        public HelicopterEntity(EntityType<? extends HelicopterEntity> type, Level level) {
            super(type, level);
            setNoAi(true);
            setNoGravity(true);
            setInvulnerable(true);
            noPhysics = true;
        }

        public static AttributeSupplier.Builder createAttributes() {
            return Mob.createMobAttributes();
        }

        @Override
        public void tick() {
            super.tick();
            // Resto de um mundo salvo no meio de uma cena
            if (!level().isClientSide() && tickCount > 900) discard();
        }
    }
}
