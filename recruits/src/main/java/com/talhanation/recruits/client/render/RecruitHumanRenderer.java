package com.talhanation.recruits.client.render;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class RecruitHumanRenderer extends HumanoidMobRenderer<AbstractRecruitEntity, RecruitRenderState, HumanoidModel<RecruitRenderState>> {
    private static final Identifier[] TEXTURES = {
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_0.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_1.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_2.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_3.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_4.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_5.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_6.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_7.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_8.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_9.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_10.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_11.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_12.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_13.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_14.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_15.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_16.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_17.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_18.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/human/human_19.png")
    };

    public RecruitHumanRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public RecruitRenderState createRenderState() {
        return new RecruitRenderState();
    }

    @Override
    public void extractRenderState(AbstractRecruitEntity recruit, RecruitRenderState state, float partialTicks) {
        super.extractRenderState(recruit, state, partialTicks);
        state.variant = Mth.clamp(recruit.getVariant(), 0, TEXTURES.length - 1);
    }

    @Override
    public Identifier getTextureLocation(RecruitRenderState state) {
        return TEXTURES[state.variant];
    }
}
