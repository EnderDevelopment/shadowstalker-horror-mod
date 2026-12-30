package com.enderdevelopment.stalker;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/**
 * The stalker: invulnerable, stares at the player, vanishes when approached.
 */
public class StalkerEntity extends Monster {
    private boolean vanished;

    public StalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 64.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && !vanished) {
            // Face the nearest player creepily and drip particles
            Player nearest = level.getNearestPlayer(this, 64.0);
            if (nearest != null) {
                getLookControl().setLookAt(nearest);
                if (tickCount % 5 == 0) {
                    level.sendParticles(ParticleTypes.LARGE_SMOKE,
                            getX(), getY() + 1.2, getZ(), 2, 0.2, 0.3, 0.2, 0.01);
                }
            }
            if (tickCount % 200 == 0 && nearest != null) {
                // Occasional dark-purple stutter chat line, mostly ignored
            }
        }
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.damagesource.DamageSource source, float amount) {
        // Ignore damage entirely; it simply despawns when touched
        if (level.getNearestPlayer(this, 24.0) instanceof net.minecraft.server.level.ServerPlayer sp) {
            StalkerNetworking.sendGlitch(sp, 2, 30);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    /** Vanishes with smoke, a chat line and a DIE glitch. */
    public void vanish() {
        if (vanished) return;
        vanished = true;
        if (level() instanceof ServerLevel level) {
            Player nearest = level.getNearestPlayer(this, 64.0);
            level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 1, 0, 0, 0, 0);
            if (nearest instanceof net.minecraft.server.level.ServerPlayer sp) {
                sp.sendSystemMessage(Component.literal("[???]: DIE")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                StalkerNetworking.sendGlitch(sp, 5, 60);
            }
        }
        discard();
    }
}
