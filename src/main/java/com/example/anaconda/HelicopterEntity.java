package com.example.anaconda;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/** Helicóptero das cenas: é movido pelo roteiro em Cutscenes. */
public class HelicopterEntity extends PathfinderMob {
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
        // Sobra de um mundo salvo no meio de uma cena
        if (!level().isClientSide() && tickCount > 900) discard();
    }
}
