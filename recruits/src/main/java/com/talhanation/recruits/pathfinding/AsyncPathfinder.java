package com.talhanation.recruits.pathfinding;

import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.Level;

/** Compatibility wrapper: 26.2 paths are produced by the supported synchronous PathFinder. */
@Deprecated(forRemoval = false)
public class AsyncPathfinder extends PathFinder {
    public AsyncPathfinder(NodeEvaluator evaluator, int maxVisitedNodes) {
        super(evaluator, maxVisitedNodes);
    }

    public AsyncPathfinder(NodeEvaluator evaluator, int maxVisitedNodes, Level level) {
        super(evaluator, maxVisitedNodes);
    }

    public AsyncPathfinder(NodeEvaluator evaluator, int maxVisitedNodes, NodeEvaluatorGenerator generator, Level level) {
        super(evaluator, maxVisitedNodes);
    }
}
