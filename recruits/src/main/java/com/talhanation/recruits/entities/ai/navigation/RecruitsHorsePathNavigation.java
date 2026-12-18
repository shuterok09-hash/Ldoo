package com.talhanation.recruits.entities.ai.navigation;

import com.talhanation.recruits.pathfinding.AsyncGroundPathNavigation;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.jetbrains.annotations.NotNull;

public class RecruitsHorsePathNavigation extends AsyncGroundPathNavigation {
    AbstractHorse horse;

    public RecruitsHorsePathNavigation(AbstractHorse horse, Level world) {
        super(horse, world);
        this.horse = horse;
    }

    protected @NotNull PathFinder createPathFinder(int range) {
        this.nodeEvaluator = new RecruitsPathNodeEvaluator();
        this.nodeEvaluator.setCanOpenDoors(true);
        this.nodeEvaluator.setCanPassDoors(true);
        this.nodeEvaluator.setCanFloat(true);
        return new PathFinder(this.nodeEvaluator, range);
    }

    public boolean moveTo(double x, double y, double z, double speed) {
        ((RecruitsPathNodeEvaluator) this.nodeEvaluator).setTarget(
                net.minecraft.util.Mth.floor(x),
                net.minecraft.util.Mth.floor(y),
                net.minecraft.util.Mth.floor(z)
        );
        net.minecraft.core.BlockPos target = this.adjustPathTarget(net.minecraft.core.BlockPos.containing(x, y, z));
        if (this.isAsyncPathfindingEnabled()) {
            return this.moveToAsync(java.util.Set.of(target), 8, false, 0, speed, false);
        }
        return this.moveTo(this.createPath(target, 0), speed);
    }
}
