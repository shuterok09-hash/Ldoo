package com.talhanation.recruits.client.events;


































































import com.talhanation.recruits.Main;
import com.talhanation.recruits.client.models.RecruitVillagerModel;
import com.talhanation.recruits.client.gui.worldmap.storage.WorldMapCacheManager;
import com.talhanation.recruits.client.render.RecruitHumanRenderer;
import com.talhanation.recruits.client.render.RecruitVillagerRenderer;
import com.talhanation.recruits.config.RecruitsClientConfig;
import com.talhanation.recruits.init.ModEntityTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import javax.annotation.Nullable;

public class ClientEvent {

    public static ModelLayerLocation RECRUIT = new ModelLayerLocation(Identifier.parse(Main.MOD_ID + "recruit"), "recruit");
    public static ModelLayerLocation RECRUIT_OUTER_ARMOR = new ModelLayerLocation(Identifier.parse(Main.MOD_ID + "recruit_outer_layer"), "recruit_outer_layer");
    public static ModelLayerLocation RECRUIT_INNER_ARMOR = new ModelLayerLocation(Identifier.parse(Main.MOD_ID + "recruit_inner_layer"), "recruit_inner_layer");

    @OnlyIn(Dist.CLIENT)
    public static void entityRenderersEvent(EntityRenderersEvent.RegisterRenderers event){
        if(RecruitsClientConfig.RecruitsLookLikeVillagers.get()){
            event.registerEntityRenderer(ModEntityTypes.RECRUIT.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.BOWMAN.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.NOMAD.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.HORSEMAN.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.CROSSBOWMAN.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.RECRUIT_SHIELDMAN.get(), RecruitVillagerRenderer::new );

            //COMPANIONS
            event.registerEntityRenderer(ModEntityTypes.MESSENGER.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.SCOUT.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.PATROL_LEADER.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.CAPTAIN.get(), RecruitVillagerRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.SIEGE_ENGINEER.get(), RecruitVillagerRenderer::new );

            //OTHER
            event.registerEntityRenderer(ModEntityTypes.VILLAGER_NOBLE.get(), RecruitVillagerRenderer::new );

        }
        else{
            event.registerEntityRenderer(ModEntityTypes.RECRUIT.get(), RecruitHumanRenderer::new);
            event.registerEntityRenderer(ModEntityTypes.BOWMAN.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.NOMAD.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.HORSEMAN.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.CROSSBOWMAN.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.RECRUIT_SHIELDMAN.get(), RecruitHumanRenderer::new );

            //COMPANIONS
            event.registerEntityRenderer(ModEntityTypes.MESSENGER.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.SCOUT.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.PATROL_LEADER.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.CAPTAIN.get(), RecruitHumanRenderer::new );
            event.registerEntityRenderer(ModEntityTypes.SIEGE_ENGINEER.get(), RecruitHumanRenderer::new );
			
            //OTHER
            event.registerEntityRenderer(ModEntityTypes.VILLAGER_NOBLE.get(), RecruitHumanRenderer::new );

  

        }
    }

    public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ClientEvent.RECRUIT, RecruitVillagerModel::createLayerDefinition);

    }

    public static void modelBakingCompleted(ModelEvent.BakingCompleted event) {
        WorldMapCacheManager.getInstance().onClientModelsReloaded();
    }

    public static void textureStitchCompleted(net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent event) {
        if (net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location())) {
            WorldMapCacheManager.getInstance().onClientBlockAtlasStitched();
        }
    }

    @Nullable
    public static Entity getEntityByLooking() {
        HitResult hit = Minecraft.getInstance().hitResult;

        if (hit instanceof EntityHitResult entityHitResult){
            return entityHitResult.getEntity();
        }
        return null;
    }
}
