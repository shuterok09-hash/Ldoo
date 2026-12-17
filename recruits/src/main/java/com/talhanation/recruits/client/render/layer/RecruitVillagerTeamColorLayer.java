package com.talhanation.recruits.client.render.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

;


public class RecruitVillagerTeamColorLayer extends RenderLayer<AbstractRecruitEntity, HumanoidModel<AbstractRecruitEntity>> {

    private static final Identifier[] TEXTURE = {
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_white.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_black.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_light_grey.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_grey.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_dark_grey.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_light_blue.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_blue.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_dark_blue.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_light_green.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_green.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_dark_green.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_light_red.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_red.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_dark_red.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_light_brown.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_brown.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_dark_brown.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_light_cyan.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_cyan.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_dark_cyan.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_yellow.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_orange.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_magenta.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_purple.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_team_gold.png")
    };
    private static final Identifier TEXTURE2 = Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/entity/villager/villager_base_cloth.png");

    public RecruitVillagerTeamColorLayer(LivingEntityRenderer<AbstractRecruitEntity, HumanoidModel<AbstractRecruitEntity>> renderer) {
        super(renderer);
    }

    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int p_117722_, AbstractRecruitEntity recruit, float p_117724_, float p_117725_, float p_117726_, float p_117727_, float p_117728_, float p_117729_) {
        if(!recruit.isInvisible()){
            if (recruit.getTeam() != null) {
                this.getParentModel().renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutout(TEXTURE[recruit.getColor()])), p_117722_, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
            else{
                this.getParentModel().renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityCutout(TEXTURE2)), p_117722_, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        }
    }

}
