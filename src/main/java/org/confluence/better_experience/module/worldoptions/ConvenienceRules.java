package org.confluence.better_experience.module.worldoptions;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.confluence.better_experience.init.ModDataMaps;

public final class ConvenienceRules {
    public static final String LEATHER_GROUP = "better_experience:optional_leather";
    public static final String APPLE_GROUP = "better_experience:optional_enchanted_apple";

    private ConvenienceRules() {
    }

    public static boolean isPet(LivingEntity entity) {
        if (!(entity instanceof Mob)) return false;
        Boolean requiresOwner = entity.getType().builtInRegistryHolder().getData(ModDataMaps.PET_PROTECTION);
        boolean hasOwner = entity instanceof OwnableEntity owned && owned.getOwnerUUID() != null;
        return requiresOwner == null ? hasOwner : !requiresOwner || hasOwner;
    }

    public static boolean downedPet(LivingEntity entity) {
        return isPet(entity) && entity.getHealth() <= 1.0F
            && WorldOptions.enabled(entity.level(), WorldOptions.Feature.PROTECTED_PETS);
    }

    public static boolean blocksAttack(LivingEntity attacker, LivingEntity target) {
        return downedPet(attacker) || downedPet(target);
    }

    public static void forgetCombat(Mob mob) {
        boolean chasing = mob.getTarget() != null || mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET);
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setLastHurtByPlayer(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        mob.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
        if (chasing) {
            mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            mob.getNavigation().stop();
        }
        if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
    }

    public static boolean recipeEnabled(String group, Level level) {
        return switch (group) {
            case LEATHER_GROUP -> WorldOptions.enabled(level, WorldOptions.Feature.LEATHER_RECIPE);
            case APPLE_GROUP -> WorldOptions.enabled(level, WorldOptions.Feature.ENCHANTED_APPLE_RECIPE);
            default -> true;
        };
    }

    public static boolean fullSpeedBow(ItemStack stack) {
        return stack.getUseAnimation() == UseAnim.BOW && WorldOptions.clientEnabled(WorldOptions.Feature.FULL_SPEED_BOWS);
    }
}
