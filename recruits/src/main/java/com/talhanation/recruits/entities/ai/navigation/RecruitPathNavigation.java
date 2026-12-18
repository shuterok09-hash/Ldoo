package com.talhanation.recruits.entities.ai.navigation;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.pathfinding.AsyncGroundPathNavigation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.jetbrains.annotations.NotNull;


public class RecruitPathNavigation extends AsyncGroundPathNavigation {
    AbstractRecruitEntity recruit;

    public RecruitPathNavigation(AbstractRecruitEntity recruit, Level world) {
        super(recruit, world);
        this.recruit = recruit;
    }

    @Override
    protected @NotNull PathFinder createPathFinder(int range) {
        this.nodeEvaluator = new RecruitsPathNodeEvaluator();
        this.nodeEvaluator.setCanOpenDoors(true);
        this.nodeEvaluator.setCanPassDoors(true);
        this.nodeEvaluator.setCanFloat(true);

        return new PathFinder(this.nodeEvaluator, range);
    }

    public boolean moveTo(double x, double y, double z, double speed) {
        this.recruit.setMaxFallDistance(1);
        BlockPos target = this.adjustPathTarget(BlockPos.containing(x, y, z));
        ((RecruitsPathNodeEvaluator) this.nodeEvaluator).setTarget(target.getX(), target.getY(), target.getZ());
        if (this.isAsyncPathfindingEnabled()) {
            return this.moveToAsync(java.util.Set.of(target), 8, false, 0, speed, false);
        }
        return this.moveTo(this.createPath(target, 0), speed);
    }
}
