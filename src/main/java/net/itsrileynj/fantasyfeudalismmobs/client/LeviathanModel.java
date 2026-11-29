package net.itsrileynj.fantasyfeudalismmobs.client;

import net.itsrileynj.fantasyfeudalismmobs.Leviathan;
import net.itsrileynj.fantasyfeudalismmobs.LeviathanPose;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class LeviathanModel extends HierarchicalModel<Leviathan> {
    private static final int[] TENTACLE_DELAYS = {0, 1, 2, 4, 6, 8, 9};
    private static final float[] TENTACLE_SPREAD = {.32F, .58F, .88F, 1.15F, 1.43F, 1.67F, 1.89F};
    private static final float[] HEAD_TENTACLE_SWEEP = {.20F, .36F, .52F, .69F, .86F, 1.02F, 1.16F};

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart upperJaw;
    private final ModelPart jaw;
    private final ModelPart throat;
    private final ModelPart[] spine = new ModelPart[LeviathanPose.SPINE.size()];
    private final Vector3f[] spineAngles = new Vector3f[spine.length];
    private final Vector3f finAngles = new Vector3f();
    private final ModelPart[] dorsalRibbons;
    private final ModelPart[] ventralRibbons;
    private final ModelPart leftFluke;
    private final ModelPart rightFluke;
    private final ModelPart leftFin;
    private final ModelPart rightFin;
    private final ModelPart[] leftTentacle;
    private final ModelPart[] rightTentacle;
    private final ModelPart[] leftHeadTentacle;
    private final ModelPart[] rightHeadTentacle;

    LeviathanModel(ModelPart root) {
        super(RenderType::entityTranslucentCull);
        this.root = root;
        body = root.getChild("body");
        upperJaw = body.getChild("upperJaw");
        jaw = body.getChild("jaw");
        throat = body.getChild("throat");
        ModelPart section = body;
        for (int i = 0; i < spine.length; i++) {
            section = section.getChild(LeviathanPose.SPINE.get(i).name());
            spine[i] = section;
            spineAngles[i] = new Vector3f();
        }
        dorsalRibbons = new ModelPart[spine.length - 2];
        ventralRibbons = new ModelPart[dorsalRibbons.length];
        for (int i = 0; i < dorsalRibbons.length; i++) {
            dorsalRibbons[i] = spine[i + 2].getChild("dorsal_ribbon");
            ventralRibbons[i] = spine[i + 2].getChild("ventral_ribbon");
        }
        leftFluke = spine[spine.length - 1].getChild("left_fluke");
        rightFluke = spine[spine.length - 1].getChild("right_fluke");
        leftFin = body.getChild("leftFin");
        rightFin = body.getChild("rightFin");
        leftTentacle = tentacleChain(jaw.getChild("leftVentral"));
        rightTentacle = tentacleChain(jaw.getChild("rightVentral"));
        leftHeadTentacle = tentacleChain(body.getChild("leftHeadTentacle"));
        rightHeadTentacle = tentacleChain(body.getChild("rightHeadTentacle"));
    }

    private static ModelPart[] tentacleChain(ModelPart base) {
        var chain = new ModelPart[TENTACLE_DELAYS.length];
        chain[0] = base;
        for (int joint = 1; joint < chain.length; joint++) {
            chain[joint] = chain[joint - 1].getChild("segment_" + joint);
        }
        return chain;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Leviathan fish, float limbSwing, float limbSwingAmount, float age,
                          float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.clamp(age - fish.tickCount, 0, 1);
        float stroke = fish.swimStroke(partialTick);
        float amplitude = fish.swimAmplitude(partialTick);
        body.xRot = LeviathanPose.bodyPitch(fish, partialTick);
        body.zRot = LeviathanPose.bodyRoll(fish, partialTick);
        LeviathanPose.spineAngles(fish, partialTick, spineAngles);
        for (int i = 0; i < spine.length; i++) {
            applyAngles(spine[i], spineAngles[i]);
        }
        for (int i = 0; i < dorsalRibbons.length; i++) {
            float wave = stroke - (i + 2) * .62F;
            float wake = fish.swimCurve(LeviathanPose.SPINE.get(i + 2).delay(), partialTick) * .18F;
            dorsalRibbons[i].zRot = Mth.sin(wave) * amplitude * 1.75F + wake;
            ventralRibbons[i].zRot = -Mth.sin(wave - .48F) * amplitude * 1.65F - wake;
        }
        LeviathanPose.flukeAngles(fish, -1F, partialTick, finAngles);
        applyAngles(leftFluke, finAngles);
        LeviathanPose.flukeAngles(fish, 1F, partialTick, finAngles);
        applyAngles(rightFluke, finAngles);
        LeviathanPose.finAngles(fish, -1F, partialTick, finAngles);
        applyAngles(leftFin, finAngles);
        LeviathanPose.finAngles(fish, 1F, partialTick, finAngles);
        applyAngles(rightFin, finAngles);
        float flare = fish.flare(0, partialTick);
        float gape = fish.gape(partialTick);
        throat.visible = gape > .12F;
        jaw.xRot = gape;
        upperJaw.xRot = -.34F * gape;
        animateTentacle(leftTentacle, leftHeadTentacle, fish, -1F, partialTick, stroke, amplitude, gape, flare);
        animateTentacle(rightTentacle, rightHeadTentacle, fish, 1F, partialTick, stroke, amplitude, gape, flare);
    }

    private static void applyAngles(ModelPart part, Vector3f angles) {
        part.xRot = angles.x;
        part.yRot = angles.y;
        part.zRot = angles.z;
    }

    private static void animateTentacle(ModelPart[] chain, ModelPart[] headChain, Leviathan fish, float side,
                                        float partialTick, float stroke, float amplitude, float gape, float flare) {
        float drag = fish.tentacleDrag(side, partialTick);
        float previousYaw = 0F;
        float previousPitch = 0F;
        float previousHeadYaw = 0F;
        float previousHeadPitch = 0F;
        for (int joint = 0; joint < chain.length; joint++) {
            int delay = TENTACLE_DELAYS[joint];
            float opening = fish.flare(delay, partialTick);
            float drift = opening - fish.flare(delay + 3, partialTick);
            float distance = (float) joint / (chain.length - 1);
            float wake = fish.swimCurve(delay, partialTick) * side;
            float sway = Mth.sin(stroke - 1.6F - .45F * side - .5F * joint) * amplitude * .52F;
            float fluidMotion = distance * (.3F * drift + .20F * wake - .33F * drag + sway);
            float outward = opening * TENTACLE_SPREAD[joint] + fluidMotion;
            float yaw = side * Mth.clamp(outward, -.10F * distance, TENTACLE_SPREAD[joint]);
            float pitch = Mth.clamp(-.37F * (fish.flare(delay / 2, partialTick) - opening)
                    + distance * (.18F * drift - .23F * drag + .15F * sway), -.38F, .12F);
            // These angles are measured from the base. Subtract the parent's
            // contribution to distribute the curl across the individual hinges.
            chain[joint].yRot = yaw - previousYaw;
            chain[joint].xRot = pitch - previousPitch;
            previousYaw = yaw;
            previousPitch = pitch;

            // The head pair uses the same wave and drag, with pitch sweeping
            // the trailing tip forward and yaw keeping it outside the cheek.
            float headPitch = opening * HEAD_TENTACLE_SWEEP[joint] + .72F * pitch + .42F * fluidMotion;
            float headYaw = side * Mth.clamp(.14F * fluidMotion, 0F, .13F);
            headChain[joint].xRot = headPitch - previousHeadPitch;
            headChain[joint].yRot = headYaw - previousHeadYaw;
            previousHeadPitch = headPitch;
            previousHeadYaw = headYaw;
        }
        // Undo the jaw's rotation at the mount so the trailing arm stays below it.
        chain[0].xRot -= gape + Mth.clamp(.05F + .17F * drag, 0F, .22F);
        chain[0].zRot += side * Mth.clamp(.07F + .18F * flare + .10F * drag, 0F, .33F);
    }
}
