package dev.aicompanion.mod.entity;

import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.World;

/**
 * Custom navigation that uses {@link CompanionPathNodeMaker} so the companion
 * can path through doors, fence gates, ladders, vines, and water.
 *
 * <p>Layer 1 (tactical) of the 2-layer pathfinding system.
 * {@link dev.aicompanion.mod.ai.PathfindingEngine} is Layer 2 (strategic/async).
 */
public final class CompanionNavigation extends MobNavigation {

    public CompanionNavigation(MobEntity entity, World world) {
        super(entity, world);
        setCanPathThroughDoors(true);
        setCanSwim(true);
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        CompanionPathNodeMaker nodeMaker = new CompanionPathNodeMaker();
        nodeMaker.setCanEnterOpenDoors(true);
        nodeMaker.setCanOpenDoors(true);
        nodeMaker.setCanSwim(true);
        nodeMaker.setCanWalkOverFences(false);
        this.nodeMaker = nodeMaker;
        return new PathNodeNavigator(nodeMaker, range);
    }
}
