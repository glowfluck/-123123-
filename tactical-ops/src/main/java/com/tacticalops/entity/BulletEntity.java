package com.tacticalops.entity;

import com.tacticalops.RoundManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

public class BulletEntity extends ProjectileEntity {
    private float damage = 1.0F;

    public BulletEntity(EntityType<? extends BulletEntity> type, World world) {
        super(type, world);
    }

    public BulletEntity(EntityType<? extends BulletEntity> type, World world, LivingEntity owner, float damage) {
        super(type, world);
        setOwner(owner);
        this.damage = damage;
    }

    @Override
    protected void initDataTracker() {
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient && age % 2 == 0) {
            getWorld().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (getWorld().isClient) {
            return;
        }
        if (hitResult.getType() == HitResult.Type.ENTITY) {
            Entity entity = ((EntityHitResult) hitResult).getEntity();
            if (entity instanceof LivingEntity target && RoundManager.canDamage(getOwner(), target)) {
                DamageSource source = getOwner() instanceof LivingEntity owner
                        ? getDamageSources().mobAttack(owner)
                        : getDamageSources().generic();
                target.damage(source, damage);
            }
        }
        if (getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.CRIT, hitResult.getPos().x, hitResult.getPos().y, hitResult.getPos().z, 6, 0.08, 0.08, 0.08, 0.05);
        }
        discard();
    }

}
