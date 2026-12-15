package net.itsrileynj.fantasyfeudalismmobs.client;

import net.itsrileynj.fantasyfeudalismmobs.Butterfly;
import net.itsrileynj.fantasyfeudalismmobs.FantasyFeudalismMobs;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class ButterflyRenderer extends MobRenderer<Butterfly, ButterflyRenderer.Model> {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(FantasyFeudalismMobs.MOD_ID, "butterfly");
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ID, "main");
    private static final ResourceLocation ORANGE_TEXTURE = ID.withPath("textures/entity/butterfly.png");
    private static final ResourceLocation BLUE_TEXTURE = ID.withPath("textures/entity/butterfly_blue.png");
    private static final ResourceLocation YELLOW_TEXTURE = ID.withPath("textures/entity/butterfly_yellow.png");

    public ButterflyRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), .07F);
    }

    @Override
    public ResourceLocation getTextureLocation(Butterfly butterfly) {
        return switch (butterfly.variant()) {
            case ORANGE -> ORANGE_TEXTURE;
            case BLUE -> BLUE_TEXTURE;
            case YELLOW -> YELLOW_TEXTURE;
        };
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-.5F, -.5F, -2, 1, 1, 4)
                .texOffs(0, 6).addBox(-.75F, -.75F, -3, 1.5F, 1.5F, 1)
                .texOffs(0, 11).addBox(-1, -1.1F, -4, .35F, .35F, 1.25F)
                .texOffs(0, 11).addBox(.65F, -1.1F, -4, .35F, .35F, 1.25F),
                PartPose.offset(0, 22, 0));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(0, 16).addBox(0, -.5F, -4, 4, 1, 4)
                .texOffs(16, 16).addBox(4, -.5F, -3, 1, 1, 3)
                .texOffs(24, 16).addBox(0, -.5F, 0, 3, 1, 3), PartPose.offset(.45F, 0, 0));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 16).addBox(-4, -.5F, -4, 4, 1, 4)
                .texOffs(16, 16).addBox(-5, -.5F, -3, 1, 1, 3)
                .texOffs(24, 16).addBox(-3, -.5F, 0, 3, 1, 3), PartPose.offset(-.45F, 0, 0));
        return LayerDefinition.create(mesh, 40, 24);
    }

    static final class Model extends HierarchicalModel<Butterfly> {
        private static final float WING_DEPTH_SCALE = .65F;
        private static final float WING_THICKNESS_SCALE = .55F;
        private final ModelPart root;
        private final ModelPart leftWing;
        private final ModelPart rightWing;

        Model(ModelPart root) {
            this.root = root;
            ModelPart body = root.getChild("body");
            leftWing = body.getChild("left_wing");
            rightWing = body.getChild("right_wing");
            leftWing.zScale = rightWing.zScale = WING_DEPTH_SCALE;
            leftWing.yScale = rightWing.yScale = WING_THICKNESS_SCALE;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Butterfly butterfly, float walk, float amount, float age, float yaw, float pitch) {
            float wingAngle = butterfly.isFlying()
                    ? -.3F + .9F * Mth.sin(age * 2.1F + butterfly.getId())
                    : -1.15F;
            leftWing.zRot = wingAngle;
            rightWing.zRot = -wingAngle;
        }
    }
}
