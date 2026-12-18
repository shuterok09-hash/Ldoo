package com.talhanation.recruits.pathfinding;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BinaryHeap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.Target;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.AbstractMap;
import java.util.function.Consumer;

/**
 * Vanilla-style A* path search which can be advanced by a bounded number of nodes
 * each server tick. It deliberately runs only on the logical server thread.
 */
public final class IncrementalPathSearch {
    private final NodeEvaluator evaluator;
    private final Mob mob;
    private final Node start;
    private final BinaryHeap openSet = new BinaryHeap();
    private final Node[] neighbours = new Node[32];
    private final List<Map.Entry<Target, BlockPos>> targets = new ArrayList<>();
    private final Set<BlockPos> requestedTargets;
    private final List<Map.Entry<Target, BlockPos>> reachedTargets = new ArrayList<>();
    private final float maxPathLength;
    private final int reachRange;
    private final int maxVisitedNodes;
    private final Consumer<Path> completion;

    private int visitedNodes;
    private boolean done;
    private boolean cancelled;
    private boolean evaluatorPrepared;
    private boolean completionDispatched;
    private Path result;

    public IncrementalPathSearch(
            PathNavigationRegion region,
            Mob mob,
            NodeEvaluator evaluator,
            Set<BlockPos> targetPositions,
            float maxPathLength,
            int reachRange,
            int maxVisitedNodes,
            Consumer<Path> completion
    ) {
        this.evaluator = evaluator;
        this.mob = mob;
        this.requestedTargets = targetPositions == null ? Set.of() : Set.copyOf(targetPositions);
        this.maxPathLength = Math.max(1.0F, maxPathLength);
        this.reachRange = Math.max(0, reachRange);
        this.maxVisitedNodes = Math.max(1, maxVisitedNodes);
        this.completion = completion;

        evaluator.prepare(region, mob);
        evaluatorPrepared = true;
        start = evaluator.getStart();

        if (start == null || targetPositions == null || targetPositions.isEmpty()) {
            finish(null);
            return;
        }

        for (BlockPos targetPosition : targetPositions) {
            Target target = evaluator.getTarget(
                    targetPosition.getX(),
                    targetPosition.getY(),
                    targetPosition.getZ()
            );
            targets.add(new AbstractMap.SimpleImmutableEntry<>(target, targetPosition.immutable()));
        }

        if (targets.isEmpty()) {
            finish(null);
            return;
        }

        start.g = 0.0F;
        start.h = getBestHeuristic(start);
        start.f = start.h;
        openSet.insert(start);
    }

    /**
     * Processes at most {@code nodeBudget} expanded nodes and returns the number
     * actually expanded during this slice.
     */
    public int advance(int nodeBudget) {
        if (done || cancelled || nodeBudget <= 0) {
            return 0;
        }
        if (!mob.isAlive() || mob.isRemoved()) {
            cancel();
            return 0;
        }

        int processed = 0;
        while (processed < nodeBudget && !openSet.isEmpty() && visitedNodes < maxVisitedNodes) {
            Node current = openSet.pop();
            current.closed = true;
            visitedNodes++;
            processed++;

            for (Map.Entry<Target, BlockPos> entry : targets) {
                Target target = entry.getKey();
                if (current.distanceManhattan(target) <= reachRange) {
                    target.setReached();
                    reachedTargets.add(entry);
                }
            }

            if (!reachedTargets.isEmpty()) {
                finish(selectBestPath());
                return processed;
            }

            if (current.distanceTo(start) < maxPathLength) {
                int neighbourCount = evaluator.getNeighbors(neighbours, current);
                for (int i = 0; i < neighbourCount; i++) {
                    Node neighbour = neighbours[i];
                    float stepCost = current.distanceTo(neighbour);
                    neighbour.walkedDistance = current.walkedDistance + stepCost;
                    float candidateCost = current.g + stepCost + neighbour.costMalus;

                    if (neighbour.walkedDistance < maxPathLength
                            && (!neighbour.inOpenSet() || candidateCost < neighbour.g)) {
                        neighbour.cameFrom = current;
                        neighbour.g = candidateCost;
                        neighbour.h = getBestHeuristic(neighbour) * 1.5F;
                        if (neighbour.inOpenSet()) {
                            openSet.changeCost(neighbour, neighbour.g + neighbour.h);
                        } else {
                            neighbour.f = neighbour.g + neighbour.h;
                            openSet.insert(neighbour);
                        }
                    }
                }
            }
        }

        if (openSet.isEmpty() || visitedNodes >= maxVisitedNodes) {
            finish(selectBestPath());
        }
        return processed;
    }

    private float getBestHeuristic(Node node) {
        float best = Float.MAX_VALUE;
        for (Map.Entry<Target, BlockPos> entry : targets) {
            Target target = entry.getKey();
            float heuristic = node.distanceTo(target);
            target.updateBest(heuristic, node);
            best = Math.min(best, heuristic);
        }
        return best;
    }

    private Path selectBestPath() {
        if (targets.isEmpty()) {
            return null;
        }

        boolean reached = !reachedTargets.isEmpty();
        List<Map.Entry<Target, BlockPos>> candidates = reached ? reachedTargets : targets;
        Comparator<Path> comparator = reached
                ? Comparator.comparingDouble(Path::getDistToTarget).thenComparingInt(Path::getNodeCount)
                : Comparator.comparingInt(Path::getNodeCount);

        Path best = null;
        for (Map.Entry<Target, BlockPos> entry : candidates) {
            Node bestNode = entry.getKey().getBestNode();
            if (bestNode == null) {
                continue;
            }

            List<Node> nodes = new ArrayList<>();
            for (Node node = bestNode; node != null; node = node.cameFrom) {
                nodes.add(0, node);
            }
            Path candidate = new Path(nodes, entry.getValue(), reached);
            if (best == null || comparator.compare(candidate, best) < 0) {
                best = candidate;
            }
        }
        return best;
    }

    private void finish(Path path) {
        if (done || cancelled) {
            return;
        }
        result = path;
        done = true;
        releaseEvaluator();
    }

    public void fail(RuntimeException exception) {
        if (done || cancelled) {
            return;
        }
        result = null;
        done = true;
        releaseEvaluator();
    }

    public void cancel() {
        if (done || cancelled) {
            return;
        }
        cancelled = true;
        done = true;
        openSet.clear();
        releaseEvaluator();
    }

    private void releaseEvaluator() {
        if (evaluatorPrepared) {
            evaluatorPrepared = false;
            evaluator.done();
        }
    }

    public boolean hasSameTargets(Set<BlockPos> positions) {
        return this.requestedTargets.equals(positions);
    }

    public boolean isDone() {
        return done;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void dispatchCompletion() {
        if (completionDispatched || cancelled || !done) {
            return;
        }
        completionDispatched = true;
        if (completion != null) {
            completion.accept(result);
        }
    }
}
