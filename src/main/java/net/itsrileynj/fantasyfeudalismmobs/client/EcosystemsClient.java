package net.itsrileynj.fantasyfeudalismmobs.client;

import net.itsrileynj.fantasyfeudalismmobs.*;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = FantasyFeudalismMobs.MOD_ID, value = Dist.CLIENT)
public final class EcosystemsClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(FantasyFeudalismMobs.BAT_ENCLOSURE_ENTITY.get(),BatEnclosureRenderer::new);
        event.registerEntityRenderer(FantasyFeudalismMobs.FIELD_MOUSE.get(),FieldMouseRenderer::new);
        event.registerEntityRenderer(SlimeVariants.FLAME.get(), context -> new VariantSlimeRenderer(context, true));
        event.registerEntityRenderer(SlimeVariants.SNOW.get(), context -> new VariantSlimeRenderer(context, false));
        event.registerEntityRenderer(Leviathans.ENTITY.get(), LeviathanRenderer::new);
        event.registerEntityRenderer(Butterflies.ENTITY.get(), ButterflyRenderer::new);
        event.registerEntityRenderer(net.itsrileynj.fantasyfeudalismmobs.rootworm.RootWormModule.ROOT_WORM.get(),net.itsrileynj.fantasyfeudalismmobs.rootworm.client.RootWormRenderer::new);
        event.registerEntityRenderer(net.itsrileynj.fantasyfeudalismmobs.scorpion.ScorpionModule.SCORPION.get(),net.itsrileynj.fantasyfeudalismmobs.scorpion.client.ScorpionRenderer::new);
        event.registerEntityRenderer(net.itsrileynj.fantasyfeudalismmobs.scorpion.ScorpionModule.CRYSTAPID.get(),context->new net.itsrileynj.fantasyfeudalismmobs.scorpion.client.ScorpionRenderer(context,true));
        for(var type:Birds.TYPES) {
            BirdKind kind=Birds.kind(type.get());event.registerEntityRenderer(type.get(),context->new ForestBirdRenderer(context,kind));
        }
    }
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(net.itsrileynj.fantasyfeudalismmobs.scorpion.client.ScorpionModel.CRYSTAPID_LAYER,net.itsrileynj.fantasyfeudalismmobs.scorpion.client.ScorpionModel::crystapidLayer);event.registerLayerDefinition(net.itsrileynj.fantasyfeudalismmobs.scorpion.client.ScorpionModel.LAYER,net.itsrileynj.fantasyfeudalismmobs.scorpion.client.ScorpionModel::layer);event.registerLayerDefinition(net.itsrileynj.fantasyfeudalismmobs.rootworm.client.RootWormModel.LAYER,net.itsrileynj.fantasyfeudalismmobs.rootworm.client.RootWormModel::createLayer);event.registerLayerDefinition(FieldMouseRenderer.LAYER,FieldMouseModel::layer);
        for(BirdKind kind:BirdKind.values())event.registerLayerDefinition(ForestBirdRenderer.layer(kind),()->ForestBirdGeometry.layer(kind));
        event.registerLayerDefinition(LeviathanRenderer.LAYER, LeviathanGeometry::layer);
        event.registerLayerDefinition(ButterflyRenderer.LAYER, ButterflyRenderer::layer);
    }
    @SubscribeEvent public static void colors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event){
        event.register((stack,tint)->0xFFE3C447,FantasyFeudalismMobs.FERTILIZER.get());
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(VariantSlimeRenderer::registerTextures);
        event.enqueueWork(()->net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(FantasyFeudalismMobs.BAT_ENCLOSURE.get(),net.minecraft.client.renderer.RenderType.cutout()));
        event.enqueueWork(()->ItemProperties.register(FantasyFeudalismMobs.BAT_NET.get(),
                ResourceLocation.fromNamespaceAndPath(FantasyFeudalismMobs.MOD_ID,"occupied"),
                (stack,level,entity,seed)->BatNetItem.captured(stack)==null?0:1));
    }
}
