package com.talhanation.recruits.pathfinding;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.config.RecruitsServerConfig;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Cooperative path processing. Each job advances for a bounded number of nodes on
 * the server thread, avoiding unsafe access to live Level/chunk/Mob state off-thread.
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

    public static synchronized boolean isRunning() {
        return running;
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
     * Removes cancelled searches immediately so obsolete requests cannot build up
     * ahead of live requests when many units change orders in a short time.
     */
    public static synchronized void cancel(IncrementalPathSearch search) {
        if (search == null) {
            return;
        }
        QUEUE.remove(search);
        search.cancel();
    }

    public static void tick(MinecraftServer server) {
        if (server == null || !server.isSameThread()) {
            return;
        }

        int remainingBudget = Math.max(16, RecruitsServerConfig.AsyncPathfindingNodesPerTick.get());
        int jobsToVisit;
        synchronized (AsyncPathProcessor.class) {
            if (!running) {
                return;
            }
            jobsToVisit = QUEUE.size();
        }

        while (remainingBudget > 0 && jobsToVisit-- > 0) {
            IncrementalPathSearch search;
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
