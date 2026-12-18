package com.talhanation.recruits.entities.ai;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.ArrayList;
import java.util.List;

import static com.talhanation.recruits.entities.ai.RecruitPickupWantedItemGoal.State.*;

public class RecruitPickupWantedItemGoal extends Goal {

    public AbstractRecruitEntity recruit;
    public State state;
    public List<ItemEntity> itemEntityList = new ArrayList<>();
    public ItemEntity itemEntity;
    private byte timer;

    public RecruitPickupWantedItemGoal(AbstractRecruitEntity recruit) {
        this.recruit = recruit;
    }

    @Override
    public boolean canUse() {
        return recruit.getTarget() == null && !this.recruit.isFollowing() && !recruit.getFleeing() && !recruit.needsToGetFood() && !recruit.getShouldMount() && !recruit.getShouldMovePos() && !recruit.getShouldHoldPos();
    }

    @Override
    public void start() {
        super.start();
        timer = 0;
        itemEntity = null;
        itemEntityList.clear();
        state = SEARCH;
    }

    @Override
    public void stop() {
        super.stop();
        recruit.setCanPickUpLoot(false);
        itemEntity = null;
        itemEntityList.clear();
    }

    @Override
    public void tick() {
        switch (state) {
            case SEARCH -> {
                itemEntityList.clear();
                recruit.level().getEntitiesOfClass(
                        ItemEntity.class,
                        recruit.getBoundingBox().inflate(16.0D, 3.0D, 16.0D),
                        item -> {
                            if (!item.isAlive() || !recruit.getAllowedItems().test(item) || recruit.distanceTo(item) >= 25.0D) {
                                return false;
                            }

                            boolean foodWanted = item.getItem().has(net.minecraft.core.component.DataComponents.FOOD)
                                    && recruit.getHunger() < 30;
                            boolean otherwiseWanted = recruit.level() instanceof ServerLevel serverLevel
                                    && recruit.wantsToPickUp(serverLevel, item.getItem());
                            return foodWanted || otherwiseWanted;
                        }
                ).forEach(itemEntityList::add);

                state = itemEntityList.isEmpty() ? SEARCH : SELECT;
            }

            case SELECT -> {
                if (!itemEntityList.isEmpty()) {
                    ItemEntity result = null;
                    double closestDistance = Double.MAX_VALUE;

                    for (ItemEntity item : itemEntityList) {
                        if (item != null && item.isAlive()) {
                            double distance = recruit.distanceToSqr(item);
                            if (distance < closestDistance) {
                                result = item;
                                closestDistance = distance;
                            }
                        }
                    }

                    itemEntity = result;
                    state = itemEntity == null ? SEARCH : MOVE;
                } else {
                    state = SEARCH;
                }
            }

            case MOVE -> {
                if (itemEntity != null && itemEntity.isAlive()) {
                    recruit.getNavigation().moveTo(itemEntity, 1F);
                    recruit.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(1.25F);
                    if (recruit.distanceTo(itemEntity) < 3F) {
                        state = PICKUP;
                        recruit.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(1F);
                    }
                } else {
                    state = SEARCH;
                    itemEntity = null;
                }
            }

            case PICKUP -> {
                if (itemEntity == null || !itemEntity.isAlive()) {
                    recruit.setCanPickUpLoot(false);
                    itemEntity = null;
                    state = SEARCH;
                    return;
                }

                recruit.getNavigation().moveTo(itemEntity, 1F);
                recruit.setCanPickUpLoot(true);
                if (++timer > 30) {
                    recruit.setCanPickUpLoot(false);
                    itemEntityList.clear();
                    itemEntity = null;
                    timer = 0;
                    state = SEARCH;
                }
            }
        }
    }

    enum State {
        SEARCH,
        SELECT,
        MOVE,
        PICKUP
    }
}
