package com.talhanation.recruits.pathfinding;

import com.google.common.collect.ImmutableSet;
import com.talhanation.recruits.config.RecruitsServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class AsyncPathNavigation extends PathNavigation {
    @Nullable
    private BlockPos targetPos;
    private int reachRange;
    private final PathFinder pathFinder;
    @Nullable private IncrementalPathSearch pendingSearch;
    private double pendingSpeed = Double.NaN;
    private long pathRequestGeneration;

    public AsyncPathNavigation(PathfinderMob p_26515_, Level p_26516_) {
        super(p_26515_, p_26516_);
        int i = Mth.floor(p_26515_.getAttributeValue(Attributes.FOLLOW_RANGE) * 16.0D);
        this.pathFinder = this.createPathFinder(i);
    }

    protected @NotNull PathFinder createPathFinder(int p_26531_) {
        return new PathFinder(this.nodeEvaluator, p_26531_);
    }

    @Nullable
    public final Path createPathAsync(double p_26525_, double p_26526_, double p_26527_, int p_26528_) {
        return this.createPath(BlockPos.containing(p_26525_, p_26526_, p_26527_), p_26528_);
    }

    @Nullable
    public Path createPath(Stream<BlockPos> p_26557_, int p_26558_) {
        return this.createPath(p_26557_.collect(Collectors.toSet()), 8, false, p_26558_);
    }

    
    @Nullable
    public Path createPath(Set<BlockPos> p_26549_, int p_26550_) {
        return this.createPath(p_26549_, 8, false, p_26550_);
    }

    
    @Nullable
    public Path createPath(BlockPos p_26546_, int p_26547_) {
        return this.createPath(ImmutableSet.of(p_26546_), 8, false, p_26547_);
    }

    
    @Nullable
    public Path createPath(BlockPos p_148219_, int p_148220_, int p_148221_) {
        return this.createPath(ImmutableSet.of(p_148219_), 8, false, p_148220_, (float) p_148221_);
    }

    
    @Nullable
    public Path createPath(Entity p_26534_, int p_26535_) {
        return this.createPath(ImmutableSet.of(p_26534_.blockPosition()), 16, true, p_26535_);
    }


    @Nullable
    protected Path createPath(Set<BlockPos> p_26552_, int p_26553_, boolean p_26554_, int p_26555_) {
        return this.createPath(p_26552_, p_26553_, p_26554_, p_26555_, (float) this.mob.getAttributeValue(Attributes.FOLLOW_RANGE));
    }


    protected BlockPos adjustPathTarget(BlockPos target) {
        return target;
    }

    @Nullable
    protected Path createPath(Set<BlockPos> positions, int regionPadding, boolean fromAbove, int reachRange, float followRange) {
        cancelPendingSearch();
        if (positions.isEmpty() || this.mob.getY() < this.level.getMinY() || !this.canUpdatePath()) {
            return null;
        }
        BlockPos start = fromAbove ? this.mob.blockPosition().above() : this.mob.blockPosition();
        int margin = (int) (followRange + regionPadding);
        PathNavigationRegion region = new PathNavigationRegion(
                this.level,
                start.offset(-margin, -margin, -margin),
                start.offset(margin, margin, margin)
        );
        Path path = this.pathFinder.findPath(region, this.mob, positions, followRange, reachRange, 1.0F);
        if (!positions.isEmpty()) {
            this.targetPos = path != null ? path.getTarget() : positions.iterator().next();
        }
        if (path != null) {
            this.reachRange = reachRange;
            this.resetStuckTimeout();
        }
        return path;
    }

    protected boolean isAsyncPathfindingEnabled() {
        return !this.level.isClientSide()
                && RecruitsServerConfig.UseAsyncPathfinding.get()
                && AsyncPathProcessor.isRunning();
    }

    @Override
    public boolean moveTo(double x, double y, double z, double speed) {
        BlockPos target = this.adjustPathTarget(BlockPos.containing(x, y, z));
        if (this.isAsyncPathfindingEnabled()) {
            return this.moveToAsync(Set.of(target), 8, false, 1, speed, false);
        }
        return this.moveTo(this.createPath(target, 1), speed);
    }

    // Paper start - optimise pathfinding
    private long pathfindFailures = 0;
    private long lastFailure = 0;
    // Paper end

    @Override
    public boolean moveTo(@NotNull Entity target, double speed) {
        if (this.level.isClientSide() || target.level() != this.level) {
            return false;
        }
        long currentTick = this.level.getGameTime();
        if (this.pathfindFailures > 10 && this.path == null && currentTick < this.lastFailure + 40) {
            return false;
        }

        if (this.isAsyncPathfindingEnabled()) {
            return this.moveToEntityAsync(target, speed);
        }

        Path path = this.createPath(target, 1);
        if (path != null && this.moveTo(path, speed)) {
            this.lastFailure = 0;
            this.pathfindFailures = 0;
            return true;
        }
        this.pathfindFailures++;
        this.lastFailure = currentTick;
        return false;
    }

    /**
     * Selects the same search-region geometry as the synchronous Entity overload.
     * Ground navigations override this because their vanilla createPath(Entity)
     * uses an 8-block margin and a non-raised start position.
     */
    protected boolean moveToEntityAsync(@NotNull Entity target, double speed) {
        BlockPos targetPos = this.adjustPathTarget(target.blockPosition());
        return this.moveToAsync(Set.of(targetPos), 16, true, 1, speed, false);
    }

    /**
     * Requests a path for controllers that need to inspect the resulting nodes
     * themselves (ship steering and siege-vehicle movement). The callback is
     * invoked on the logical server thread after the bounded search completes.
     *
     * @return true when the request was queued; false when callers should use
     *         the synchronous createPath API instead.
     */
    public boolean requestPathAsync(Set<BlockPos> requestedTargets, int regionPadding,
                                    boolean fromAbove, int requestedReachRange,
                                    java.util.function.Consumer<Path> completion) {
        if (!this.isAsyncPathfindingEnabled()
                || requestedTargets == null || requestedTargets.isEmpty()
                || !this.canUpdatePath()
                || this.mob.getY() < this.level.getMinY()) {
            return false;
        }

        Set<BlockPos> targets = requestedTargets.stream()
                .map(this::adjustPathTarget)
                .collect(Collectors.toUnmodifiableSet());
        if (targets.isEmpty()) {
            return false;
        }

        cancelPendingSearch();
        long requestId = ++this.pathRequestGeneration;
        BlockPos start = fromAbove ? this.mob.blockPosition().above() : this.mob.blockPosition();
        float followRange = (float) this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        int maxVisitedNodes = Math.max(1, Mth.floor(followRange * 16.0F));
        int margin = Mth.ceil(followRange + regionPadding);
        PathNavigationRegion region = new PathNavigationRegion(
                this.level,
                start.offset(-margin, -margin, -margin),
                start.offset(margin, margin, margin)
        );

        this.targetPos = targets.iterator().next();
        this.reachRange = requestedReachRange;
        try {
            IncrementalPathSearch search = new IncrementalPathSearch(
                    region, this.mob, this.nodeEvaluator, targets, followRange,
                    requestedReachRange, maxVisitedNodes, path -> {
                        if (requestId != this.pathRequestGeneration) {
                            return;
                        }
                        this.pendingSearch = null;
                        this.pendingSpeed = Double.NaN;
                        if (!this.mob.isAlive() || this.mob.level() != this.level) {
                            return;
                        }
                        if (path != null) {
                            this.targetPos = path.getTarget();
                            this.reachRange = requestedReachRange;
                            this.resetStuckTimeout();
                        }
                        if (completion != null) {
                            completion.accept(path);
                        }
                    }
            );
            this.pendingSearch = search;
            this.pendingSpeed = Double.NaN;
            AsyncPathProcessor.submit(search);
            return true;
        } catch (RuntimeException exception) {
            this.pendingSearch = null;
            this.pendingSpeed = Double.NaN;
            com.talhanation.recruits.Main.LOGGER.error(
                    "Could not start controller path search", exception);
            return false;
        }
    }

    /**
     * Cancels a pending callback-based request without changing the navigation's
     * currently active vanilla path.
     */
    public void cancelAsyncPathRequest() {
        cancelPendingSearch();
    }

    /**
     * Starts a cooperative path search. NodeEvaluator and region access remain on the
     * server thread; the processor advances a bounded number of A* nodes per tick.
     */
    protected boolean moveToAsync(Set<BlockPos> requestedTargets, int regionPadding,
                                  boolean fromAbove, int requestedReachRange, double speed,
                                  boolean forceRecompute) {
        if (requestedTargets == null || requestedTargets.isEmpty()
                || this.level.isClientSide() || !this.canUpdatePath()
                || this.mob.getY() < this.level.getMinY()
                || !AsyncPathProcessor.isRunning()) {
            return false;
        }

        Set<BlockPos> targets = Set.copyOf(requestedTargets);
        if (this.pendingSearch != null && this.pendingSearch.hasSameTargets(targets)) {
            if (Double.compare(this.pendingSpeed, speed) == 0) {
                return true;
            }
            cancelPendingSearch();
        }
        if (!forceRecompute && this.path != null && !this.path.isDone()
                && this.targetPos != null && targets.contains(this.targetPos)) {
            this.speedModifier = speed;
            return true;
        }

        cancelPendingSearch();
        long requestId = ++this.pathRequestGeneration;
        BlockPos start = fromAbove ? this.mob.blockPosition().above() : this.mob.blockPosition();
        float followRange = (float) this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        int maxVisitedNodes = Math.max(1, Mth.floor(followRange * 16.0F));
        int margin = Mth.ceil(followRange + regionPadding);
        PathNavigationRegion region = new PathNavigationRegion(
                this.level,
                start.offset(-margin, -margin, -margin),
                start.offset(margin, margin, margin)
        );

        this.targetPos = targets.iterator().next();
        this.reachRange = requestedReachRange;
        try {
            IncrementalPathSearch search = new IncrementalPathSearch(
                    region, this.mob, this.nodeEvaluator, targets, followRange,
                    requestedReachRange, maxVisitedNodes, path -> {
                        if (requestId != this.pathRequestGeneration) {
                            return;
                        }
                        this.pendingSearch = null;
                        this.pendingSpeed = Double.NaN;
                        if (!this.mob.isAlive() || this.mob.level() != this.level) {
                            return;
                        }
                        if (path == null) {
                            this.pathfindFailures++;
                            this.lastFailure = this.level.getGameTime();
                            return;
                        }

                        this.targetPos = path.getTarget();
                        this.reachRange = requestedReachRange;
                        this.resetStuckTimeout();
                        if (super.moveTo(path, speed)) {
                            this.lastFailure = 0;
                            this.pathfindFailures = 0;
                        } else {
                            this.pathfindFailures++;
                            this.lastFailure = this.level.getGameTime();
                        }
                    }
            );
            this.pendingSearch = search;
            this.pendingSpeed = speed;
            this.speedModifier = speed;
            AsyncPathProcessor.submit(search);
            return true;
        } catch (RuntimeException exception) {
            this.pendingSearch = null;
            this.pathfindFailures++;
            this.lastFailure = this.level.getGameTime();
            com.talhanation.recruits.Main.LOGGER.error("Could not start incremental recruit path search", exception);
            return false;
        }
    }

    private void cancelPendingSearch() {
        this.pathRequestGeneration++;
        if (this.pendingSearch != null) {
            AsyncPathProcessor.cancel(this.pendingSearch);
            this.pendingSearch = null;
            this.pendingSpeed = Double.NaN;
        }
    }

    @Override
    public boolean moveTo(@Nullable Path path, double speed) {
        cancelPendingSearch();
        return super.moveTo(path, speed);
    }


    protected void trimPath() {
        if (this.path == null) return;

        for (int i = 0; i < this.path.getNodeCount(); ++i) {
            Node node = this.path.getNode(i);
            Node node1 = i + 1 < this.path.getNodeCount() ? this.path.getNode(i + 1) : null;
            BlockState blockstate = this.level.getBlockState(new BlockPos(node.x, node.y, node.z));
            if (blockstate.is(BlockTags.CAULDRONS)) {
                this.path.replaceNode(i, node.cloneAndMove(node.x, node.y + 1, node.z));
                if (node1 != null && node.y >= node1.y) {
                    this.path.replaceNode(i + 1, node.cloneAndMove(node1.x, node.y + 1, node1.z));
                }
            }
        }
    }

    @Override
    public void tick() {
        // Path objects are complete vanilla paths in the 26.2 port, so use the
        // base navigation lifecycle and keep custom path following only where
        // this class intentionally overrides it.
        super.tick();
    }

    protected void followThePath() {
        Vec3 vec3 = this.getTempMobPos();
        this.maxDistanceToWaypoint = this.mob.getBbWidth() > 0.75F ? this.mob.getBbWidth() / 2.0F : 0.75F - this.mob.getBbWidth() / 2.0F;
        Vec3i vec3i = this.path.getNextNodePos();
        double d0 = Math.abs(this.mob.getX() - ((double)vec3i.getX() + (this.mob.getBbWidth() + 1) / 2D)); //Forge: Fix MC-94054
        double d1 = Math.abs(this.mob.getY() - (double)vec3i.getY());
        double d2 = Math.abs(this.mob.getZ() - ((double)vec3i.getZ() + (this.mob.getBbWidth() + 1) / 2D)); //Forge: Fix MC-94054
        boolean flag = d0 <= (double)this.maxDistanceToWaypoint && d2 <= (double)this.maxDistanceToWaypoint && d1 < 1.0D; //Forge: Fix MC-94054
        if (flag || this.canCutCorner(this.path.getNextNode().type) && this.shouldTargetNextNodeInDirection(vec3)) {
            this.path.advance();
        }

        this.doStuckDetection(vec3);
    }

    private boolean shouldTargetNextNodeInDirection(Vec3 p_26560_) {
        if (this.path.getNextNodeIndex() + 1 >= this.path.getNodeCount()) {
            return false;
        } else {
            Vec3 vec3 = Vec3.atBottomCenterOf(this.path.getNextNodePos());
            if (!p_26560_.closerThan(vec3, 2.0D)) {
                return false;
            } else if (this.canMoveDirectly(p_26560_, this.path.getNextEntityPos(this.mob))) {
                return true;
            } else {
                Vec3 vec31 = Vec3.atBottomCenterOf(this.path.getNodePos(this.path.getNextNodeIndex() + 1));
                Vec3 vec32 = vec31.subtract(vec3);
                Vec3 vec33 = p_26560_.subtract(vec3);
                return vec32.dot(vec33) > 0.0D;
            }
        }
    }

    public void recomputePath() {
        if (this.level.getGameTime() - this.timeLastRecompute > 20L) {
            if (this.targetPos != null) {
                BlockPos target = this.targetPos;
                int range = this.reachRange;
                if (this.isAsyncPathfindingEnabled()) {
                    if (this.moveToAsync(Set.of(this.adjustPathTarget(target)), 8, false,
                            range, this.speedModifier, true)) {
                        this.timeLastRecompute = this.level.getGameTime();
                        this.hasDelayedRecomputation = false;
                    }
                } else {
                    this.path = null;
                    this.path = this.createPath(target, range);
                    this.timeLastRecompute = this.level.getGameTime();
                    this.hasDelayedRecomputation = false;
                }
            }
        } else {
            this.hasDelayedRecomputation = true;
        }
    }

    private void resetStuckTimeout() {
        this.timeoutCachedNode = Vec3i.ZERO;
        this.timeoutTimer = 0L;
        this.timeoutLimit = 0.0D;
    }

    @Override
    public BlockPos getTargetPos() {
        return this.targetPos;
    }

    @Override
    public void stop() {
        cancelPendingSearch();
        super.stop();
        this.targetPos = null;
        this.reachRange = 0;
        this.hasDelayedRecomputation = false;
        this.resetStuckTimeout();
    }

    @Override
    public boolean isStuck() {
        return super.isStuck();
    }
}
