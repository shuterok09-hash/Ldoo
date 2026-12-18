package com.talhanation.recruits.client.network;

import com.talhanation.recruits.client.gui.faction.TakeOverScreen;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Client-only handler for opening the recruit takeover screen.
 * Loaded reflectively so dedicated servers do not resolve client GUI classes.
 */
public final class TakeOverScreenHandler {
    private TakeOverScreenHandler() {
    }

    public static void open(UUID recruitId) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.level() == null) {
            return;
        }

        player.level().getEntitiesOfClass(
                        AbstractRecruitEntity.class,
                        player.getBoundingBox().inflate(16.0D),
                        recruit -> recruit.getUUID().equals(recruitId))
                .stream()
                .filter(Entity::isAlive)
                .findAny()
                .ifPresent(recruit -> minecraft.gui.setScreen(new TakeOverScreen(recruit, player)));
    }
}
