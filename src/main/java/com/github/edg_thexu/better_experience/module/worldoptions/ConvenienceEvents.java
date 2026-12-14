package com.github.edg_thexu.better_experience.module.worldoptions;

import com.github.edg_thexu.better_experience.Better_experience;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = Better_experience.MODID)
public final class ConvenienceEvents {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void target(LivingChangeTargetEvent event) {
        var target = event.getNewTarget();
        if (target != null && !event.getEntity().level().isClientSide && ConvenienceRules.blocksAttack(event.getEntity(), target)) {
            event.setNewTarget(null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide && event.getSource().getEntity() instanceof LivingEntity attacker
            && ConvenienceRules.blocksAttack(attacker, event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void protectPet(LivingDamageEvent event) {
        var pet = event.getEntity();
        if (pet.level().isClientSide || !ConvenienceRules.isPet(pet)
            || !WorldOptions.enabled(pet.level(), WorldOptions.Feature.PROTECTED_PETS)) return;
        float limit = Math.max(0.0F, pet.getHealth() - 1.0F);
        if (event.getAmount() >= limit) {
            event.setAmount(limit);
            ConvenienceRules.forgetCombat((Mob) pet);
            if (event.getSource().getEntity() instanceof Mob attacker) ConvenienceRules.forgetCombat(attacker);
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
        if (ConvenienceRules.downedPet(mob)) {
            ConvenienceRules.forgetCombat(mob);
            return;
        }
        var target = mob.getTarget();
        if (target != null && ConvenienceRules.blocksAttack(mob, target)) ConvenienceRules.forgetCombat(mob);
        var brain = mob.getBrain();
        var attackMemory = MemoryModuleType.ATTACK_TARGET;
        if (brain.hasMemoryValue(attackMemory) && ConvenienceRules.blocksAttack(mob, brain.getMemory(attackMemory).orElseThrow())) {
            ConvenienceRules.forgetCombat(mob);
        }
    }

}
