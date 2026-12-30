package com.enderdevelopment.stalker;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks how many in-game days each player survived and spawns the stalker
 * after a few days, then drives chat whispers, vanish-on-approach and glitches.
 */
public final class StalkerManager {
    private static final int DAYS_BEFORE_FIRST_APPEARANCE = 3;
    private static final double VANISH_DISTANCE_SQ = 8.0 * 8.0;
    private static final int VANISH_COOLDOWN_TICKS = 20 * 45; // 45s before it can reappear
    private static final int CHAT_MIN_DELAY = 20 * 60;
    private static final int CHAT_MAX_DELAY = 20 * 180;

    private static final String[] WHISPERS = {
            "i see you",
            "you cannot run",
            "behind you",
            "i am always watching",
            "why do you keep building? it changes nothing",
            "die",
            "i know where you sleep",
            "do not turn around"
    };

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static class State {
        long lastSeenDay = -1;
        StalkerEntity stalker;
        int vanishCooldown;
        int nextChatIn = 20 * 90;
        boolean announced;
    }

    private StalkerManager() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.level() instanceof ServerLevel level) {
                    tickPlayer(player, level);
                }
            }
        });
    }

    private static void tickPlayer(ServerPlayer player, ServerLevel level) {
        State state = STATES.computeIfAbsent(player.getUUID(), k -> new State());

        // Once per in-game day bookkeeping
        long day = level.getDayCount();
        if (day != state.lastSeenDay) {
            state.lastSeenDay = day;
            if (!state.announced && day >= DAYS_BEFORE_FIRST_APPEARANCE) {
                state.announced = true;
                whisper(player, "you should not have stayed this long...");
                state.nextChatIn = 20 * 20;
            }
        }

        // Vanish countdown
        if (state.vanishCooldown > 0) state.vanishCooldown--;

        // Chat whispers
        if (state.announced && --state.nextChatIn <= 0) {
            whisper(player, WHISPERS[player.getRandom().nextInt(WHISPERS.length)]);
            state.nextChatIn = CHAT_MIN_DELAY
                    + player.getRandom().nextInt(CHAT_MAX_DELAY - CHAT_MIN_DELAY);
        }

        if (!state.announced) return;

        StalkerEntity stalker = state.stalker;
        boolean alive = stalker != null && stalker.isAlive() && !stalker.isRemoved();

        // Spawn logic: spawn at night, away from the player
        if (!alive && state.vanishCooldown == 0 && level.isDarkOutside()) {
            if (player.getRandom().nextInt(20 * 30) == 0) {
                BlockPos pos = findSpawnPos(level, player.blockPosition(), player.getRandom());
                if (pos != null) {
                    StalkerEntity spawned = StalkerMod.STALKER.create(level, EntitySpawnReason.COMMAND);
                    if (spawned != null) {
                        spawned.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        if (level.addFreshEntity(spawned)) {
                            state.stalker = spawned;
                            stalker = spawned;
                            alive = true;
                        }
                    }
                }
            }
        }

        if (alive && stalker != null) {
            // Vanish when approached
            if (stalker.distanceToSqr(player) < VANISH_DISTANCE_SQ) {
                stalker.vanish();
                state.stalker = null;
                state.vanishCooldown = VANISH_COOLDOWN_TICKS;
                whisper(player, "gone again.");
                StalkerNetworking.sendGlitch(player, 3, 40);
            }
        }
    }

    private static BlockPos findSpawnPos(ServerLevel level, BlockPos center, RandomSource random) {
        for (int i = 0; i < 16; i++) {
            int dx = random.nextInt(24) + 16;
            int dz = random.nextInt(24) + 16;
            if (random.nextBoolean()) dx = -dx;
            if (random.nextBoolean()) dz = -dz;
            BlockPos pos = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    center.offset(dx, 0, dz));
            if (level.getBlockState(pos.below()).isSolid() && level.getBlockState(pos).isAir()) {
                return pos;
            }
        }
        return null;
    }

    private static void whisper(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[???] whispers: " + message)
                .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE, net.minecraft.ChatFormatting.ITALIC));
    }
}
