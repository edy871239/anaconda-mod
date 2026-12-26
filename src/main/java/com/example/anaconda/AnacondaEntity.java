package com.example.anaconda;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AnacondaEntity extends Monster {
    // Rastro usado sÃ³ no cliente: o corpo passa por onde a cabeÃ§a passou
    public final Deque<Vec3> trail = new ArrayDeque<>();
    public double travelled;

    private static final EntityDataAccessor<Boolean> CHARMED =
            SynchedEntityData.defineId(AnacondaEntity.class, EntityDataSerializers.BOOLEAN);
    private int charmTicks;
    private Player charmer;

    private static final EntityDataAccessor<Integer> SWALLOW =
            SynchedEntityData.defineId(AnacondaEntity.class, EntityDataSerializers.INT);
    private boolean tamed;
    private int fedTicks;

    public boolean isTamed() {
        return tamed;
    }

    public boolean isFed() {
        return fedTicks > 0;
    }

    public int getSwallowTicks() {
        return entityData.get(SWALLOW);
    }

    public void swallow() {
        entityData.set(SWALLOW, 1);
    }

    public void tame() {
        tamed = true;
        fedTicks = 0;
        setTarget(null);
        setPersistenceRequired();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Tamed", tamed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        tamed = input.getBooleanOr("Tamed", false);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARMED, false);
        builder.define(SWALLOW, 0);
    }

    public boolean isCharmed() {
        return entityData.get(CHARMED);
    }

    public void charm(int ticks, Player player) {
        charmTicks = ticks;
        charmer = player;
        entityData.set(CHARMED, true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) {
            // Barriga cheia por 2 minutos
            int swallow = getSwallowTicks();
            if (swallow > 0) entityData.set(SWALLOW, swallow < 2400 ? swallow + 1 : 0);
            if (fedTicks > 0) fedTicks--;
            if (tamed && getTarget() instanceof Player) setTarget(null);
        }
        if (level().isClientSide() || charmTicks <= 0) return;
        setTarget(null);
        getNavigation().stop();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (--charmTicks == 0) {
            // A mÃºsica acabou: ataca com mais raiva
            entityData.set(CHARMED, false);
            addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
            if (charmer != null && charmer.isAlive()) {
                setLastHurtByMob(charmer);
                setTarget(charmer);
            }
        }
    }


    public AnacondaEntity(EntityType<? extends AnacondaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.SAFE_FALL_DISTANCE, 20.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    // Sobe qualquer parede ou tronco em que encostar
    @Override
    public boolean onClimbable() {
        return horizontalCollision;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new EatMeatGoal());
        goalSelector.addGoal(1, new StalkGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, false));
        goalSelector.addGoal(3, new ClimbTreeGoal());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // SÃ³ comeÃ§a a caÃ§ar quando estÃ¡ escuro lÃ¡ fora
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return AnacondaEntity.this.level().isDarkOutside() && super.canUse();
            }
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            Vec3 now = position();
            Vec3 last = trail.peekFirst();
            if (last != null && last.distanceToSqr(now) > 64.0) {
                trail.clear(); // teleporte
                last = null;
            }
            if (last == null || last.distanceToSqr(now) > 0.0225) {
                if (last != null) travelled += last.distanceTo(now);
                trail.addFirst(now);
                if (trail.size() > 160) trail.removeLast();
            }
        } else if (tickCount % 40 == 0 && level().isBrightOutside()
                && getTarget() != null && getTarget() != getLastHurtByMob()) {
            setTarget(null); // amanheceu: desiste da caÃ§ada
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (isCharmed() || (tamed && target instanceof Player)) return false;
        boolean hit = super.doHurtTarget(level, target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3), this);
        }
        return hit;
    }

    // Carne jogada no chao: vai ate ela, come e fica saciada por 30 segundos
    private class EatMeatGoal extends Goal {
        private ItemEntity meat;
        private int chewing;

        EatMeatGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (tamed || isFed() || tickCount % 10 > 1) return false;
            meat = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(16.0),
                    item -> item.isAlive() && !item.getItem().isEmpty() && item.getItem().is(AnacondaMod.MEAT.get()))
                    .stream().findFirst().orElse(null);
            return meat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !tamed && !isFed() && meat != null && meat.isAlive() && !meat.getItem().isEmpty();
        }

        @Override
        public void start() {
            chewing = 0;
        }

        @Override
        public void stop() {
            meat = null;
            chewing = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (meat == null || !meat.isAlive() || meat.getItem().isEmpty()) {
                meat = null;
                return;
            }
            getLookControl().setLookAt(meat, 30.0F, 30.0F);
            if (distanceToSqr(meat) > 6.0) {
                chewing = 0;
                if (tickCount % 10 == 0) {
                    getNavigation().moveTo(meat, 1.0);
                }
            } else {
                getNavigation().stop();
                if (++chewing >= 60) {
                    ItemEntity target = meat;
                    meat = null;
                    chewing = 0;
                    target.getItem().shrink(1);
                    if (target.getItem().isEmpty()) {
                        target.discard();
                    } else {
                        target.setItem(target.getItem().copy());
                    }
                    fedTicks = 600;
                    getNavigation().stop();
                }
            }
        }
    }
    // Ao ver a presa, fica 5 segundos Ã  espreita antes de atacar
    private class StalkGoal extends Goal {
        private LivingEntity stalked; // presa que jÃ¡ foi espreitada
        private int time;

        StalkGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null) {
                stalked = null;
                return false;
            }
            // Se foi atacada pela presa, reage na hora
            return target != stalked && target != getLastHurtByMob() && !isCharmed();
        }

        @Override
        public boolean canContinueToUse() {
            return time > 0 && canUse();
        }

        @Override
        public void start() {
            time = 100; // 5 segundos
            level().playSound(null, blockPosition(), AnacondaMod.HISS_SOUND.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            // Longe: rasteja devagar. Perto: fica imÃ³vel, observando
            if (distanceToSqr(target) > 144.0) getNavigation().moveTo(target, 0.5);
            else getNavigation().stop();
            if (--time <= 0) stalked = target;
        }
    }

    // De vez em quando procura um galho ou copa por perto e sobe
    private class ClimbTreeGoal extends Goal {
        private BlockPos branch;
        private int time;

        ClimbTreeGoal() {
            // Sem isto, o passeio aleatÃ³rio troca o caminho no meio da subida
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || getRandom().nextInt(100) != 0) return false;
            for (int i = 0; i < 80; i++) {
                BlockPos pos = blockPosition().offset(
                        getRandom().nextInt(21) - 10,
                        3 + getRandom().nextInt(8),
                        getRandom().nextInt(21) - 10);
                if (level().getBlockState(pos.below()).is(BlockTags.LOGS)
                        && level().getBlockState(pos).isAir()) {
                    branch = pos;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            time = 200;
            getNavigation().moveTo(branch.getX() + 0.5, branch.getY(), branch.getZ() + 0.5, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && getTarget() == null
                    && distanceToSqr(Vec3.atBottomCenterOf(branch)) > 2.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            // O caminho acaba no pÃ© do tronco: continua empurrando contra ele para escalar
            if (getNavigation().isDone()) {
                getMoveControl().setWantedPosition(branch.getX() + 0.5, branch.getY(), branch.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
