package com.talhanation.recruits.pathfinding;


import net.minecraft.world.entity.EntityTypes;
import com.talhanation.recruits.config.RecruitsServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.SwimNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class AsyncWaterBoundPathNavigation extends AsyncPathNavigation {
    @Override
    protected boolean canNavigateGround() {
        return false;
    }

    private boolean allowBreaching;

    private static final NodeEvaluatorGenerator nodeEvaluatorGenerator = () -> {
        NodeEvaluator nodeEvaluator = new SwimNodeEvaluator(false);
        nodeEvaluator.setCanPassDoors(true);
        return nodeEvaluator;
    };

    public AsyncWaterBoundPathNavigation(AsyncPathfinderMob p_26515_, Level p_26516_) {
        super(p_26515_, p_26516_);
    }

    protected @NotNull PathFinder createPathFinder(int p_26598_) {
        this.allowBreaching = this.mob.getType() == EntityTypes.DOLPHIN;
        this.nodeEvaluator = new SwimNodeEvaluator(this.allowBreaching);
        if (RecruitsServerConfig.UseAsyncPathfinding.get()) {
            return new AsyncPathfinder(this.nodeEvaluator, p_26598_, nodeEvaluatorGenerator, this.level);
        }
        return new PathFinder(this.nodeEvaluator, p_26598_);
    }

    protected boolean canUpdatePath() {
        return this.allowBreaching || this.mob.isInLiquid();
    }

    protected @NotNull Vec3 getTempMobPos() {
        return new Vec3(this.mob.getX(), this.mob.getY(0.5D), this.mob.getZ());
    }

    protected double getGroundY(Vec3 p_186136_) {
        return p_186136_.y;
    }

    protected boolean canMoveDirectly(@NotNull Vec3 p_186138_, @NotNull Vec3 p_186139_) {
        return isClearForMovementBetween(this.mob, p_186138_, p_186139_, false);
    }

    public boolean isStableDestination(@NotNull BlockPos p_26608_) {
        return !this.level.getBlockState(p_26608_).isSolidRender();
    }

    public void setCanFloat(boolean p_26612_) {
    }
}
