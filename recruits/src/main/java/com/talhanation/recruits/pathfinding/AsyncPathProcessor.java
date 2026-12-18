package com.talhanation.recruits.pathfinding;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.config.RecruitsServerConfig;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.server.MinecraftServer;

/**
 * Schedules path searches in small, bounded slices on the logical server thread.
 *
 * The old implementation passed live Level/chunk and Mob-backed pathfinding state to
 * worker threads. Minecraft's pathfinding API does not provide an immutable snapshot
 * for that operation, so doing so could race world/entity ticks. This scheduler keeps
 * the caller-facing asynchronous behaviour without touching live world state off-thread.
 */
public final class AsyncPathProcessor {
    private static final int MAX_NODES_PER_JOB_SLICE = 64;
    private static final Deque<IncrementalPathSearch> QUEUE = new ArrayDeque<>();
    private static boolean running;

    private AsyncPathProcessor() {
    }

    public static synchronized void start() {
        clearQueue();
        running = true;
    }

    public static synchronized void shutdown() {
        running = false;
        clearQueue();
    }

    public static synchronized void submit(IncrementalPathSearch search) {
        if (search == null) {
            return;
        }
        if (!running) {
            search.cancel();
            return;
        }
        QUEUE.addLast(search);
    }

    /**
     * Called once per logical server tick. All NodeEvaluator/Level/Mob access remains
     * on the server thread; the global node budget prevents a burst of path requests
     * from all being expanded in a single entity tick.
     */
    public static void tick(MinecraftServer server) {
        if (server == null || !server.isSameThread()) {
            return;
        }

        final int configuredBudget = RecruitsServerConfig.AsyncPathfindingNodesPerTick.get();
        int remainingBudget = Math.max(16, configuredBudget);

        int jobsToVisit;
        synchronized (AsyncPathProcessor.class) {
            if (!running) {
                return;
            }
            jobsToVisit = QUEUE.size();
        }

        while (remainingBudget > 0 && jobsToVisit-- > 0) {
            final IncrementalPathSearch search;
            synchronized (AsyncPathProcessor.class) {
                search = QUEUE.pollFirst();
            }
            if (search == null) {
                break;
            }

            try {
                int processed = search.advance(Math.min(MAX_NODES_PER_JOB_SLICE, remainingBudget));
                remainingBudget -= Math.max(1, processed);
            } catch (RuntimeException exception) {
                Main.LOGGER.error("Incremental recruit path search failed", exception);
                search.fail(exception);
                remainingBudget = Math.max(0, remainingBudget - 1);
            }

            if (search.isDone()) {
                search.dispatchCompletion();
            } else {
                synchronized (AsyncPathProcessor.class) {
                    if (running) {
                        QUEUE.addLast(search);
                    } else {
                        search.cancel();
                    }
                }
            }
        }
    }

    private static void clearQueue() {
        IncrementalPathSearch pending;
        while ((pending = QUEUE.pollFirst()) != null) {
            pending.cancel();
        }
    }
}
