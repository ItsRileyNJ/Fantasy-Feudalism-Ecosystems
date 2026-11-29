package net.itsrileynj.fantasyfeudalismmobs.client;

import java.util.Set;
import net.itsrileynj.fantasyfeudalismmobs.LeviathanPose;
import net.minecraft.core.Direction;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Native layer built from the supplied Leviathian Blockbench geometry. */
final class LeviathanGeometry {
    // Rise off the cheek and flatten the upward arc toward the tip.
    private static final float[][] HEAD_TENTACLE_SECTIONS = {
            {.92F, -1.46F, 2.35F, 1.5F},
            {.58F, -1.20F, 2.75F, 1.27F},
            {.37F, -.94F, 3F, 1.03F},
            {.24F, -.73F, 3F, .80F},
            {.10F, -.49F, 2.8F, .59F},
            {.06F, -.26F, 2.4F, .39F},
            {.04F, -.09F, 2.1F, .21F}
    };

    private static final float[] HEAD_TENTACLE_REST_PITCH = new float[HEAD_TENTACLE_SECTIONS.length];

    static {
        for (int i = 0; i < HEAD_TENTACLE_SECTIONS.length; i++) {
            float[] section = HEAD_TENTACLE_SECTIONS[i];
            HEAD_TENTACLE_REST_PITCH[i] = (float) -Math.atan2(section[1], Math.hypot(section[0], section[2]));
        }
    }

    private LeviathanGeometry() {}

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, LeviathanPose.BODY_ORIGIN_Y, 0));
        var upperJaw = body.addOrReplaceChild("upperJaw", CubeListBuilder.create(), PartPose.offset(0F, -2F, -13F));
        var jaw = body.addOrReplaceChild("jaw", CubeListBuilder.create(), PartPose.offset(0F, -1F, -13F));
        var spine = new PartDefinition[LeviathanPose.SPINE.size()];
        PartDefinition parent = body;
        for (int i = 0; i < spine.length; i++) {
            var joint = LeviathanPose.SPINE.get(i);
            parent = parent.addOrReplaceChild(joint.name(), CubeListBuilder.create(),
                    PartPose.offsetAndRotation(0F, joint.y(), joint.z(), joint.restPitch(), 0F, 0F));
            spine[i] = parent;
        }
        var shoulder = spine[0];
        var trunk = spine[1];
        var tail = spine[2];
        var tailLink = spine[3];
        var tailMid = spine[4];
        var tailMidLink = spine[5];
        var tailRear = spine[6];
        var tailRearLink = spine[7];
        var tailTip = spine[8];
        var tailTipLink = spine[9];
        var rightFin = body.addOrReplaceChild("rightFin", CubeListBuilder.create(), PartPose.offset(LeviathanPose.PECTORAL_HINGE_X, -1.4F, -8F));
        var leftFin = body.addOrReplaceChild("leftFin", CubeListBuilder.create(), PartPose.offset(-LeviathanPose.PECTORAL_HINGE_X, -1.4F, -8F));
        // Overlap the short sections across each hinge so they stay joined in a bend.
        cube(shoulder, "shoulder_skin", 0, 0, -2F, -5F, -.9F, 4F, 6F, 6.65F, PartPose.ZERO);
        cube(shoulder, "right_shoulder", 0, 64, 2F, -3F, -.55F, 1F, 2F, 6.2F, PartPose.ZERO);
        cube(shoulder, "left_shoulder", 64, 64, -3F, -3F, -.55F, 1F, 2F, 6.2F, PartPose.ZERO);
        cube(trunk, "trunk_skin", 0, 0, -1.97F, -4.97F, -.9F, 3.94F, 5.94F, 6.9F, PartPose.ZERO);
        cube(trunk, "right_trunk", 0, 64, 1.96F, -2.96F, -.65F, 1F, 1.92F, 6.65F, PartPose.ZERO);
        cube(trunk, "left_trunk", 64, 64, -2.96F, -2.96F, -.65F, 1F, 1.92F, 6.65F, PartPose.ZERO);
        cube(body, "original_20", 256, 64, -3F, -6F, -14F, 6F, 8F, 13F, PartPose.ZERO);
        cube(jaw, "original_21", 320, 64, -2F, -0.025F, -11F, 4F, 2.025F, 10F, PartPose.ZERO);
        cube(body, "original_22", 384, 64, 3F, -3F, -14F, 1F, 2F, 13F, PartPose.ZERO);
        cube(body, "original_23", 448, 64, -4F, -3F, -14F, 1F, 2F, 13F, PartPose.ZERO);
        cube(body, "original_29", 320, 96, -0.5F, -10F, -9F, 1F, 4F, 4F, PartPose.ZERO);
        cube(body, "original_30", 384, 96, -0.5F, -10F, -5F, 1F, 4F, 1F, PartPose.ZERO);
        cube(body, "original_31", 448, 96, -0.5F, -8F, -10F, 1F, 2F, 1F, PartPose.ZERO);
        cube(body, "original_32", 0, 128, -0.5F, -11F, -8F, 1F, 1F, 4F, PartPose.ZERO);
        cube(body, "original_33", 64, 128, -0.5F, -12F, -6F, 1F, 1F, 4F, PartPose.ZERO);
        cube(body, "original_34", 128, 128, -0.5F, -7F, -4F, 1F, 1F, 2F, PartPose.ZERO);
        cube(body, "original_35", 192, 128, -0.5F, -7F, -11F, 1F, 1F, 1F, PartPose.ZERO);
        cube(upperJaw, "original_36", 256, 128, -2F, -2F, -11F, 4F, 3F, 10F, PartPose.ZERO);
        cube(upperJaw, "original_50", 128, 192, -1F, -2.5F, -11F, 2F, 0.5F, 3F, PartPose.ZERO);
        cube(upperJaw, "original_51", 192, 192, -1F, -3.5F, -3F, 2F, 1.5F, 2F, PartPose.ZERO);
        cube(upperJaw, "original_52", 256, 192, -0.5F, -9F, 9F, 1F, 1F, 1F, PartPose.ZERO);
        cube(body, "original_53", 320, 192, -0.5F, -8F, -4F, 1F, 1F, 1F, PartPose.ZERO);
        cube(upperJaw, "mouth_roof", 384, 192, -1.63F, 0.86F, -10.8F, 3.26F, 0.26F, 9.8F, PartPose.ZERO);
        cube(jaw, "mouth_floor", 448, 192, -1.58F, -0.12F, -10.1F, 3.16F, 0.3F, 9.1F, PartPose.ZERO);
        cube(upperJaw, "left_gum", 0, 224, -1.99F, 0.81F, -10.75F, 0.32F, 0.26F, 9.55F, PartPose.ZERO);
        cube(upperJaw, "left_tooth_0", 64, 224, -0.14F, -0.27F, 0F, 0.28F, 0.68F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -10.4F, -0.226893F, 0F, 0F));
        cube(upperJaw, "left_tooth_1", 128, 224, -0.14F, -0.27F, 0F, 0.28F, 0.92F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -9.46F, 0.122173F, 0F, 0F));
        cube(upperJaw, "left_tooth_2", 192, 224, -0.14F, -0.27F, 0F, 0.28F, 0.63F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -8.52F, 0.122173F, 0F, 0F));
        cube(upperJaw, "left_tooth_3", 256, 224, -0.14F, -0.27F, 0F, 0.28F, 0.8F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -7.58F, -0.226893F, 0F, 0F));
        cube(upperJaw, "left_tooth_4", 320, 224, -0.14F, -0.27F, 0F, 0.28F, 1F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -6.64F, 0.122173F, 0F, 0F));
        cube(upperJaw, "left_tooth_5", 384, 224, -0.14F, -0.27F, 0F, 0.28F, 0.7F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -5.7F, 0.122173F, 0F, 0F));
        cube(upperJaw, "left_tooth_6", 448, 224, -0.14F, -0.27F, 0F, 0.28F, 0.94F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -4.76F, -0.226893F, 0F, 0F));
        cube(upperJaw, "left_tooth_7", 0, 256, -0.14F, -0.27F, 0F, 0.28F, 0.58F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -3.82F, 0.122173F, 0F, 0F));
        cube(upperJaw, "left_tooth_8", 64, 256, -0.14F, -0.27F, 0F, 0.28F, 0.73F, 0.25F, PartPose.offsetAndRotation(-1.77F, 1F, -2.88F, 0.122173F, 0F, 0F));
        cube(jaw, "left_gum", 128, 256, -1.95F, -0.08F, -10.75F, 0.32F, 0.32F, 9.55F, PartPose.ZERO);
        cube(jaw, "left_tooth_0", 192, 256, -0.14F, -0.41F, 0F, 0.28F, 0.68F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -10.09F, 0.226893F, 0F, 0F));
        cube(jaw, "left_tooth_1", 256, 256, -0.14F, -0.65F, 0F, 0.28F, 0.92F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -9.15F, -0.122173F, 0F, 0F));
        cube(jaw, "left_tooth_2", 320, 256, -0.14F, -0.36F, 0F, 0.28F, 0.63F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -8.21F, -0.122173F, 0F, 0F));
        cube(jaw, "left_tooth_3", 384, 256, -0.14F, -0.53F, 0F, 0.28F, 0.8F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -7.27F, 0.226893F, 0F, 0F));
        cube(jaw, "left_tooth_4", 448, 256, -0.14F, -0.73F, 0F, 0.28F, 1F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -6.33F, -0.122173F, 0F, 0F));
        cube(jaw, "left_tooth_5", 0, 288, -0.14F, -0.43F, 0F, 0.28F, 0.7F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -5.39F, -0.122173F, 0F, 0F));
        cube(jaw, "left_tooth_6", 64, 288, -0.14F, -0.67F, 0F, 0.28F, 0.94F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -4.45F, 0.226893F, 0F, 0F));
        cube(jaw, "left_tooth_7", 128, 288, -0.14F, -0.31F, 0F, 0.28F, 0.58F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -3.51F, -0.122173F, 0F, 0F));
        cube(jaw, "left_tooth_8", 192, 288, -0.14F, -0.46F, 0F, 0.28F, 0.73F, 0.25F, PartPose.offsetAndRotation(-1.73F, 0F, -2.57F, -0.122173F, 0F, 0F));
        cube(upperJaw, "right_gum", 256, 288, 1.67F, 0.81F, -10.75F, 0.32F, 0.26F, 9.55F, PartPose.ZERO);
        cube(upperJaw, "right_tooth_0", 320, 288, -0.14F, -0.27F, 0F, 0.28F, 0.68F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -10.4F, -0.226893F, 0F, 0F));
        cube(upperJaw, "right_tooth_1", 384, 288, -0.14F, -0.27F, 0F, 0.28F, 0.92F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -9.46F, 0.122173F, 0F, 0F));
        cube(upperJaw, "right_tooth_2", 448, 288, -0.14F, -0.27F, 0F, 0.28F, 0.63F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -8.52F, 0.122173F, 0F, 0F));
        cube(upperJaw, "right_tooth_3", 0, 320, -0.14F, -0.27F, 0F, 0.28F, 0.8F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -7.58F, -0.226893F, 0F, 0F));
        cube(upperJaw, "right_tooth_4", 64, 320, -0.14F, -0.27F, 0F, 0.28F, 1F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -6.64F, 0.122173F, 0F, 0F));
        cube(upperJaw, "right_tooth_5", 128, 320, -0.14F, -0.27F, 0F, 0.28F, 0.7F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -5.7F, 0.122173F, 0F, 0F));
        cube(upperJaw, "right_tooth_6", 192, 320, -0.14F, -0.27F, 0F, 0.28F, 0.94F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -4.76F, -0.226893F, 0F, 0F));
        cube(upperJaw, "right_tooth_7", 256, 320, -0.14F, -0.27F, 0F, 0.28F, 0.58F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -3.82F, 0.122173F, 0F, 0F));
        cube(upperJaw, "right_tooth_8", 320, 320, -0.14F, -0.27F, 0F, 0.28F, 0.73F, 0.25F, PartPose.offsetAndRotation(1.77F, 1F, -2.88F, 0.122173F, 0F, 0F));
        cube(jaw, "right_gum", 384, 320, 1.63F, -0.08F, -10.75F, 0.32F, 0.32F, 9.55F, PartPose.ZERO);
        cube(jaw, "right_tooth_0", 448, 320, -0.14F, -0.41F, 0F, 0.28F, 0.68F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -10.09F, 0.226893F, 0F, 0F));
        cube(jaw, "right_tooth_1", 0, 352, -0.14F, -0.65F, 0F, 0.28F, 0.92F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -9.15F, -0.122173F, 0F, 0F));
        cube(jaw, "right_tooth_2", 64, 352, -0.14F, -0.36F, 0F, 0.28F, 0.63F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -8.21F, -0.122173F, 0F, 0F));
        cube(jaw, "right_tooth_3", 128, 352, -0.14F, -0.53F, 0F, 0.28F, 0.8F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -7.27F, 0.226893F, 0F, 0F));
        cube(jaw, "right_tooth_4", 192, 352, -0.14F, -0.73F, 0F, 0.28F, 1F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -6.33F, -0.122173F, 0F, 0F));
        cube(jaw, "right_tooth_5", 256, 352, -0.14F, -0.43F, 0F, 0.28F, 0.7F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -5.39F, -0.122173F, 0F, 0F));
        cube(jaw, "right_tooth_6", 320, 352, -0.14F, -0.67F, 0F, 0.28F, 0.94F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -4.45F, 0.226893F, 0F, 0F));
        cube(jaw, "right_tooth_7", 384, 352, -0.14F, -0.31F, 0F, 0.28F, 0.58F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -3.51F, -0.122173F, 0F, 0F));
        cube(jaw, "right_tooth_8", 448, 352, -0.14F, -0.46F, 0F, 0.28F, 0.73F, 0.25F, PartPose.offsetAndRotation(1.73F, 0F, -2.57F, -0.122173F, 0F, 0F));
        tentacle(jaw, "leftVentral", -1F, 384);
        tentacle(jaw, "rightVentral", 1F, 416);
        headTentacle(body, "leftHeadTentacle", -1F, 384);
        headTentacle(body, "rightHeadTentacle", 1F, 416);
        // The solid roots overlap the body and reach the first opaque area of the fin web.
        cube(leftFin, "pectoral_root", 256, 64, -1.25F, -.28F, -.45F, 1.80F, .56F, 6.45F, PartPose.ZERO);
        cube(rightFin, "pectoral_root", 256, 64, -.55F, -.28F, -.45F, 1.80F, .56F, 6.45F, PartPose.ZERO);
        leftFin.addOrReplaceChild("pectoral_web", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-13F, 0F, 0F, 13F, 0F, 15F, Set.of(Direction.UP, Direction.DOWN)),
                PartPose.ZERO);
        rightFin.addOrReplaceChild("pectoral_web", CubeListBuilder.create()
                .texOffs(128, 0).addBox(0F, 0F, 0F, 13F, 0F, 15F, Set.of(Direction.UP, Direction.DOWN)),
                PartPose.ZERO);
        cube(tail, "body_section_0", 192, 0, -1.8F, -2.2F, -0.3F, 3.6F, 4.4F, 3.3F, PartPose.ZERO);
        cube(tail, "body_section_1", 256, 0, -1.5F, -1.9F, 2.8F, 3F, 3.8F, 3.2F, PartPose.ZERO);
        cube(tailLink, "body_section_2", 320, 0, -1.2F, -1.575F, -.45F, 2.4F, 3.15F, 3.05F, PartPose.ZERO);
        cube(tailMid, "body_section_0", 384, 0, -1.06F, -1.425F, -0.6F, 2.12F, 2.85F, 4.4F, PartPose.ZERO);
        cube(tailMid, "body_section_1", 448, 0, -0.91F, -1.255F, 3.5F, 1.82F, 2.51F, 3.6F, PartPose.ZERO);
        cube(tailMidLink, "body_section_2", 0, 32, -0.765F, -1.09F, -.3F, 1.53F, 2.18F, 4.15F, PartPose.ZERO);
        cube(tailRear, "body_section_0", 64, 32, -0.67F, -0.98F, -0.7F, 1.34F, 1.96F, 4.3F, PartPose.ZERO);
        cube(tailRear, "body_section_1", 128, 32, -0.56F, -0.855F, 3.35F, 1.12F, 1.71F, 3.75F, PartPose.ZERO);
        cube(tailRearLink, "body_section_2", 192, 32, -0.44F, -0.695F, -.25F, 0.88F, 1.39F, 4.05F, PartPose.ZERO);
        cube(tailTip, "body_section_0", 256, 32, -0.37F, -0.595F, -0.65F, 0.74F, 1.19F, 3.8F, PartPose.ZERO);
        cube(tailTip, "body_section_1", 320, 32, -0.27F, -0.455F, 2.9F, 0.54F, 0.91F, 3.45F, PartPose.ZERO);
        cube(tailTipLink, "body_section_2", 384, 32, -0.18F, -0.325F, -.22F, 0.36F, 0.65F, 3.52F, PartPose.ZERO);
        cube(tailTipLink, "body_section_3", 448, 32, -0.08F, -0.18F, 3.1F, 0.16F, 0.36F, 2.9F, PartPose.ZERO);
        bodyRibbons(body, 64, -5F, 5F);
        bodyRibbons(shoulder, 128, 0F, 6F);
        bodyRibbons(trunk, 192, 0F, 6F);
        tailRibbons(tail, 0, 96, 64, 96, 7F, 2.15F);
        tailRibbons(tailLink, 256, 448, 256, 480, 3F, 1.50F);
        tailRibbons(tailMid, 128, 96, 192, 96, 8F, 1.37F);
        tailRibbons(tailMidLink, 320, 448, 320, 480, 4F, 1.04F);
        tailRibbons(tailRear, 256, 96, 320, 128, 8F, .93F);
        tailRibbons(tailRearLink, 384, 448, 384, 480, 4F, .65F);
        tailRibbons(tailTip, 384, 128, 448, 128, 7F, .55F);
        tailRibbons(tailTipLink, 448, 448, 448, 480, 6F, .29F);
        fluke(tailTipLink, "left_fluke", -10F, 10);
        fluke(tailTipLink, "right_fluke", 0F, 74);
        body.addOrReplaceChild("throat", CubeListBuilder.create()
                .texOffs(0, 160).addBox(-2F, -2F, -14.02F, 4F, 4F, 0F, Set.of(Direction.NORTH)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 512, 512);
    }

    private static void fluke(PartDefinition tailTip, String name, float x, int u) {
        int rootLength = LeviathanPose.FLUKE_ROOT_LENGTH;
        int middleLength = LeviathanPose.FLUKE_MIDDLE_LENGTH;
        int endLength = LeviathanPose.FLUKE_END_LENGTH;
        int totalLength = rootLength + middleLength + endLength;
        // Each joint uses its original strip of the same continuous fluke texture.
        var blade = flukeSection(tailTip, name, x, u, totalLength, 0, rootLength,
                PartPose.offsetAndRotation(0F, 0F, 5.85F, -.215F, 0F, 0F));
        var middle = flukeSection(blade, "flex_tip", x, u, totalLength, rootLength, middleLength,
                PartPose.offset(0F, 0F, rootLength));
        flukeSection(middle, "flex_end", x, u, totalLength, rootLength + middleLength, endLength,
                PartPose.offset(0F, 0F, middleLength));
    }

    private static PartDefinition flukeSection(PartDefinition parent, String name, float x, int u,
                                               int totalLength, int start, int length, PartPose pose) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(u + totalLength - length, 416 + totalLength - start - length)
                .addBox(x, 0F, 0F, 10F, 0F, length, Set.of(Direction.UP, Direction.DOWN)), pose);
    }

    private static void tentacle(PartDefinition jaw, String name, float side, int v) {
        var mount = PartPose.offset(side * 2.38F, 3.13F, -3.25F);
        // Keep the root seated in the jaw while the chain rotates around it.
        cube(jaw, name + "_mount", 320, 64, -.62F, -1.83F, -.75F, 1.24F, 2.38F, 1.5F, mount);
        var base = jaw.addOrReplaceChild(name, CubeListBuilder.create(), mount);
        base.addOrReplaceChild("web", CubeListBuilder.create()
                .texOffs(0, v).addBox(Math.min(0F, side * 8F), 0F, 0F, 8F, 0F, 14F, Set.of(Direction.UP, Direction.DOWN)),
                PartPose.offsetAndRotation(0F, 0F, 0F, -.32F, 0F, side * .43F));
        var first = tentacleJoint(base, 1, side * 2.45F, 1.4F, 1.85F);
        var second = tentacleJoint(first, 2, side * 2.60F, 2.13F, 2.78F);
        var third = tentacleJoint(second, 3, side * 1.85F, 1.83F, 4.12F);
        var fourth = tentacleJoint(third, 4, side, 1F, 5.5F);
        var fifth = tentacleJoint(fourth, 5, side * .15F, .71F, 5.4F);
        var sixth = tentacleJoint(fifth, 6, -side * .7F, .30F, 5.7F);
        cube(base, "sweep", 64, v, -.595F, -.465F, -.11F, 1.19F, .93F, 3.594167F,
                PartPose.offsetAndRotation(0F, 0F, 0F, -.427852F, side * .924038F, 0F));
        cube(first, "sweep", 128, v, -.47F, -.35F, -.11F, .94F, .7F, 4.5818F,
                PartPose.offsetAndRotation(0F, 0F, 0F, -.510176F, side * .751953F, 0F));
        cube(second, "sweep", 192, v, -.355F, -.27F, -.11F, .71F, .54F, 5.092966F,
                PartPose.offsetAndRotation(0F, 0F, 0F, -.384981F, side * .422046F, 0F));
        cube(third, "sweep", 256, v, -.28F, -.21F, -.11F, .56F, .42F, 5.898908F,
                PartPose.offsetAndRotation(0F, 0F, 0F, -.177013F, side * .179853F, 0F));
        cube(fourth, "sweep", 320, v, -.19F, -.155F, -.11F, .38F, .31F, 5.668541F,
                PartPose.offsetAndRotation(0F, 0F, 0F, -.130682F, side * .027771F, 0F));
        cube(fifth, "sweep", 384, v, -.12F, -.1F, -.11F, .24F, .2F, 5.970652F,
                PartPose.offsetAndRotation(0F, 0F, 0F, -.052192F, -side * .122195F, 0F));
        cube(sixth, "sweep", 448, v, -.07F, -.06F, -.11F, .14F, .12F, 4.374323F,
                PartPose.offsetAndRotation(0F, 0F, 0F, .052982F, -side * .268366F, 0F));
    }

    private static void headTentacle(PartDefinition body, String name, float side, int v) {
        var mount = PartPose.offset(side * 3.30F, -4.50F, -12.25F);
        // The fixed collar overlaps both the cheek and the animated root pivot.
        cube(body, name + "_mount", 256, 64, -.62F, -.53F, -.64F, 1.24F, 1.06F, 1.28F, mount);
        var joint = body.addOrReplaceChild(name, CubeListBuilder.create(), mount);
        for (int i = 0; i < HEAD_TENTACLE_SECTIONS.length; i++) {
            float x = side * HEAD_TENTACLE_SECTIONS[i][0];
            float y = HEAD_TENTACLE_SECTIONS[i][1];
            float z = HEAD_TENTACLE_SECTIONS[i][2];
            float width = HEAD_TENTACLE_SECTIONS[i][3];
            float height = width * .72F;
            float length = (float) Math.sqrt(x * x + y * y + z * z);
            float pitch = headTentacleRestPitch(i);
            float yaw = (float) Math.atan2(x, z);
            cube(joint, "sweep", (i + 1) * 64, v, -width / 2F, -height / 2F, -.12F,
                    width, height, length + .24F, PartPose.offsetAndRotation(0F, 0F, 0F, pitch, yaw, 0F));
            if (i + 1 < HEAD_TENTACLE_SECTIONS.length) joint = tentacleJoint(joint, i + 1, x, y, z);
        }
    }

    static float headTentacleRestPitch(int joint) {
        return HEAD_TENTACLE_REST_PITCH[joint];
    }

    private static PartDefinition tentacleJoint(PartDefinition parent, int index, float x, float y, float z) {
        return parent.addOrReplaceChild("segment_" + index, CubeListBuilder.create(), PartPose.offset(x, y, z));
    }

    private static void bodyRibbons(PartDefinition section, int u, float z, float length) {
        section.addOrReplaceChild("dorsal_ribbon", CubeListBuilder.create()
                .texOffs(u, 448).addBox(0F, -13F, z, 0F, 11F, length, Set.of(Direction.WEST, Direction.EAST)),
                PartPose.ZERO);
        section.addOrReplaceChild("ventral_ribbon", CubeListBuilder.create()
                .texOffs(u, 480).addBox(0F, -2F, z, 0F, 11F, length, Set.of(Direction.WEST, Direction.EAST)),
                PartPose.ZERO);
    }

    private static void tailRibbons(PartDefinition section, int dorsalU, int dorsalV,
                                    int ventralU, int ventralV, float length, float rootHeight) {
        section.addOrReplaceChild("dorsal_ribbon", CubeListBuilder.create()
                .texOffs(dorsalU, dorsalV).addBox(0F, -11F, 0F, 0F, 11F, length, Set.of(Direction.WEST, Direction.EAST)),
                PartPose.offset(0F, -rootHeight, 0F));
        section.addOrReplaceChild("ventral_ribbon", CubeListBuilder.create()
                .texOffs(ventralU, ventralV).addBox(0F, 0F, 0F, 0F, 11F, length, Set.of(Direction.WEST, Direction.EAST)),
                PartPose.offset(0F, rootHeight, 0F));
    }

    private static void cube(PartDefinition part, String name, int u, int v, float x, float y, float z,
                             float width, float height, float length, PartPose pose) {
        part.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, length), pose);
    }
}
