package com.nav.entity;

import com.nav.NavState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Навий дух: бледная сущность, агрится на игрока ночью. При ударе — сглаз
 * (слепота + паранойя). Тает на открытом солнце (дым + урон). Не трогает
 * благословлённых в капище. Дроп — гниль.
 */
public class NavSpiritEntity extends HostileEntity {
    private static final float BASE_PARANOIA_ON_HIT = 0.25f;

    public NavSpiritEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 12.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, this::canTarget));
    }

    private boolean canTarget(PlayerEntity player) {
        return NavState.get((ServerPlayerEntity) player).blessingTicks <= 0;
    }

    /**
     * Благословённый игрок неприкасаем целиком: RevengeGoal и прочие цели
     * ставят таргет через setTarget, поэтому режем здесь, а не только в
     * предикате ActiveTargetGoal.
     */
    @Override
    public void setTarget(@org.jetbrains.annotations.Nullable net.minecraft.entity.LivingEntity target) {
        if (target instanceof PlayerEntity player
                && NavState.get((ServerPlayerEntity) player).blessingTicks > 0) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getWorld().isClient) {
            // Сбрасываем уже взятую цель, если игрок благословлён после того,
            // как дух успел заагриться (setTarget-гейт не трогает текущую цель).
            net.minecraft.entity.LivingEntity current = this.getTarget();
            if (current instanceof PlayerEntity player
                    && NavState.get((ServerPlayerEntity) player).blessingTicks > 0) {
                super.setTarget(null);
            }
        }
        if (!this.getWorld().isClient && this.getWorld().isDay()) {
            if (this.getWorld().isSkyVisible(this.getBlockPos())) {
                ServerWorld sw = (ServerWorld) this.getWorld();
                sw.spawnParticles(ParticleTypes.SMOKE, this.getX(), this.getBodyY(0.5), this.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
                if (this.age % 40 == 0) {
                    this.damage(this.getDamageSources().generic(), 2.0f);
                }
            }
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof PlayerEntity player && !this.getWorld().isClient) {
            NavState.PlayerState state = NavState.get((ServerPlayerEntity) player);
            state.paranoia = Math.min(1.0f, state.paranoia + BASE_PARANOIA_ON_HIT);
            // Сглаз: тьма (пульсация, как у вардена — видна сквозь мглу) + скованность.
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 80, 0));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 0));
            this.getWorld().playSound(null, this.getBlockPos(), SoundEvents.ENTITY_VEX_HURT, SoundCategory.HOSTILE, 0.8f, 0.6f);
        }
        return hit;
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        if (causedByPlayer && this.getRandom().nextInt(2) == 0) {
            this.dropStack(new ItemStack(com.nav.NavItems.ROT, 1 + this.getRandom().nextInt(2)));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_VEX_DEATH;
    }

}
