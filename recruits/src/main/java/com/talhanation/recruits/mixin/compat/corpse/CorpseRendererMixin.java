package com.talhanation.recruits.mixin.compat.corpse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.talhanation.recruits.client.render.corpse.RecruitCorpseClientRenderer;
import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.entities.CorpseRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.maxhenkel.corpse.entities.CorpseRenderer", remap = false)
public abstract class CorpseRendererMixin extends EntityRenderer<CorpseEntity, CorpseRenderState> {

    protected CorpseRendererMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(
            method = "extractRenderState(Lde/maxhenkel/corpse/entities/CorpseEntity;Lde/maxhenkel/corpse/entities/CorpseRenderState;F)V",
            at = @At("RETURN"),
            remap = false
    )
    private void recruits$extractRecruitCorpse(
            CorpseEntity corpse,
            CorpseRenderState renderState,
            float partialTicks,
            CallbackInfo ci
    ) {
        RecruitCorpseClientRenderer.extractRecruitCorpse(corpse, renderState, partialTicks);
    }

    @Inject(
            method = "submit(Lde/maxhenkel/corpse/entities/CorpseRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void recruits$submitRecruitCorpse(
            CorpseRenderState renderState,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState,
            CallbackInfo ci
    ) {
        if (RecruitCorpseClientRenderer.submitRecruitCorpse(renderState, poseStack, collector, cameraState)) {
            super.submit(renderState, poseStack, collector, cameraState);
            ci.cancel();
        }
    }
}
