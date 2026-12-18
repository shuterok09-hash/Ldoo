package com.talhanation.recruits.client.render;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.client.models.RecruitVillagerModel;
import com.talhanation.recruits.client.events.ClientEvent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

public class RecruitVillagerRenderer extends HumanoidMobRenderer<AbstractRecruitEntity, RecruitRenderState, RecruitVillagerModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/entity/villager/villager_1.png");

    public RecruitVillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new RecruitVillagerModel(context.bakeLayer(ClientEvent.RECRUIT)), 0.5F);
    }

    @Override
    public RecruitRenderState createRenderState() {
        return new RecruitRenderState();
    }

    @Override
    public void extractRenderState(AbstractRecruitEntity recruit, RecruitRenderState state, float partialTicks) {
        super.extractRenderState(recruit, state, partialTicks);
    }

    @Override
    public Identifier getTextureLocation(RecruitRenderState state) {
        return TEXTURE;
    }
}
