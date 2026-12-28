package com.tacticalops.item;

import com.tacticalops.RoundManager;
import com.tacticalops.TacticalEntities;
import com.tacticalops.entity.BulletEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class GunItem extends Item {
    private final float damage;
    private final double speed;
    private final int cooldownTicks;

    public GunItem(Settings settings, float damage, double speed, int cooldownTicks) {
        super(settings);
        this.damage = damage;
        this.speed = speed;
        this.cooldownTicks = cooldownTicks;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!RoundManager.canShoot(user)) {
            if (!world.isClient) {
                user.sendMessage(Text.translatable("message.tacticalops.cannot_shoot"), true);
            }
            return TypedActionResult.fail(stack);
        }
        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        if (!world.isClient) {
            BulletEntity bullet = new BulletEntity(TacticalEntities.BULLET, world, user, damage);
            bullet.setPosition(user.getX(), user.getEyeY() - 0.1, user.getZ());
            bullet.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, (float) speed, 1.0F);
            world.spawnEntity(bullet);
            user.getItemCooldownManager().set(this, cooldownTicks);
            world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_CROSSBOW_SHOOT, SoundCategory.PLAYERS, 0.7F, 1.2F);
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
