package com.talhanation.recruits.client.render.corpse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.talhanation.recruits.compat.corpse.RecruitCorpseAppearance;
import com.talhanation.recruits.compat.corpse.RecruitCorpseEntityTypeResolver;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import de.maxhenkel.corpse.CorpseMod;
import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.entities.CorpseRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class RecruitCorpseClientRenderer {

    private static final String DUMMY_TEAM_NAME = "recruits_corpse_dummy_team";
    private static final Map<RecruitCorpseAppearance.Data, AbstractRecruitEntity> DUMMY_RECRUITS = new HashMap<>();
    private static final Map<CorpseRenderState, RenderData> RENDER_DATA = new WeakHashMap<>();

    @Nullable
    private static ClientLevel cachedLevel;

    private RecruitCorpseClientRenderer() {
    }

    /**
     * Called after Corpse has extracted its own render state. Recruits stores its
     * custom appearance data in the corpse UUID, so we build a normal recruit
     * entity render state and keep it paired with Corpse's state for the submit phase.
     */
    public static void extractRecruitCorpse(CorpseEntity corpse, CorpseRenderState corpseState, float partialTicks) {
        if (corpse.isSkeleton() || !(corpse.level() instanceof ClientLevel level)) {
            RENDER_DATA.remove(corpseState);
            return;
        }

        RecruitCorpseAppearance.Data appearance = RecruitCorpseAppearance.decode(corpse.getPlayerUuid());
        if (appearance == null) {
            RENDER_DATA.remove(corpseState);
            return;
        }

        AbstractRecruitEntity recruit = getOrCreateDummyRecruit(level, appearance);
        if (recruit == null) {
            RENDER_DATA.remove(corpseState);
            return;
        }

        syncDummyRecruit(recruit, corpse, appearance);

        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(recruit);
        EntityRenderState recruitState = (EntityRenderState) renderer.createRenderState();
        renderer.extractRenderState(recruit, recruitState, partialTicks);

        RENDER_DATA.put(corpseState, new RenderData(recruitState, appearance));
    }

    /**
     * Submits the recruit model through Minecraft 26.2's deferred entity-render
     * pipeline. The Corpse renderer mixin still submits Corpse's base shadow/name
     * state and then cancels its default player model.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static boolean submitRecruitCorpse(
            CorpseRenderState corpseState,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState
    ) {
        RenderData data = RENDER_DATA.get(corpseState);
        if (data == null) {
            return false;
        }

        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(data.recruitState());
        poseStack.pushPose();
        try {
            poseStack.mulPose(Axis.YP.rotationDegrees(-corpseState.yRot));

            byte poseType = data.appearance().poseType();
            if (poseType == 1) {
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.translate(0.0D, -1.05D, 0.14375D);
                poseStack.scale(1.06F, 1.0F, 1.06F);
            } else if (poseType == 2) {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.translate(0.0D, -1.05D, -0.14375D);
                poseStack.scale(1.06F, 1.0F, 1.06F);
            } else if (CorpseMod.SERVER_CONFIG.spawnCorpseOnFace.get()) {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.translate(0.0D, -1.0D, -0.125625D);
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.translate(0.0D, -1.0D, 0.125625D);
            }

            renderer.submit(data.recruitState(), poseStack, collector, cameraState);
        } finally {
            poseStack.popPose();
        }
        return true;
    }

    @Nullable
    private static AbstractRecruitEntity getOrCreateDummyRecruit(ClientLevel level, RecruitCorpseAppearance.Data appearance) {
        if (cachedLevel != level) {
            cachedLevel = level;
            DUMMY_RECRUITS.clear();
            RENDER_DATA.clear();
        }

        AbstractRecruitEntity recruit = DUMMY_RECRUITS.get(appearance);
        if (recruit != null) {
            return recruit;
        }

        EntityType<? extends AbstractRecruitEntity> type = RecruitCorpseEntityTypeResolver.resolveEntityType(
                appearance.entityTypeHash(),
                appearance.companion(),
                level
        );
        if (type == null) {
            return null;
        }

        recruit = type.create(level, EntitySpawnReason.COMMAND);
        if (recruit == null) {
            return null;
        }

        recruit.setNoGravity(true);
        recruit.setSilent(true);
        recruit.setNoAi(true);
        recruit.setInvulnerable(true);
        DUMMY_RECRUITS.put(appearance, recruit);
        return recruit;
    }

    private static void syncDummyRecruit(
            AbstractRecruitEntity recruit,
            CorpseEntity corpse,
            RecruitCorpseAppearance.Data appearance
    ) {
        recruit.setVariant(appearance.variant());
        recruit.setBiome(appearance.biome());
        recruit.setColor(appearance.color());
        recruit.setPos(corpse.getX(), corpse.getY(), corpse.getZ());
        recruit.setYRot(0.0F);
        recruit.yBodyRot = 0.0F;
        recruit.yBodyRotO = 0.0F;
        recruit.yHeadRot = 0.0F;
        recruit.yHeadRotO = 0.0F;

        boolean renderEquipment = CorpseMod.SERVER_CONFIG.renderEquipment.get();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = renderEquipment ? corpse.getEquipment().get(slot) : ItemStack.EMPTY;
            recruit.setItemSlot(slot, stack == null ? ItemStack.EMPTY : stack.copy());
        }

        syncDummyTeam(recruit, appearance.hasTeam());
    }

    private static void syncDummyTeam(AbstractRecruitEntity recruit, boolean hasTeam) {
        Scoreboard scoreboard = recruit.level().getScoreboard();
        Team currentTeam = recruit.getTeam();

        if (currentTeam instanceof PlayerTeam playerTeam
                && DUMMY_TEAM_NAME.equals(playerTeam.getName())
                && !hasTeam) {
            scoreboard.removePlayerFromTeam(recruit.getStringUUID(), playerTeam);
            return;
        }

        if (!hasTeam) {
            return;
        }

        PlayerTeam dummyTeam = scoreboard.getPlayerTeam(DUMMY_TEAM_NAME);
        if (dummyTeam == null) {
            dummyTeam = scoreboard.addPlayerTeam(DUMMY_TEAM_NAME);
        }

        if (currentTeam instanceof PlayerTeam playerTeam && !DUMMY_TEAM_NAME.equals(playerTeam.getName())) {
            scoreboard.removePlayerFromTeam(recruit.getStringUUID(), playerTeam);
        }

        scoreboard.addPlayerToTeam(recruit.getStringUUID(), dummyTeam);
    }

    private record RenderData(EntityRenderState recruitState, RecruitCorpseAppearance.Data appearance) {
    }
}
