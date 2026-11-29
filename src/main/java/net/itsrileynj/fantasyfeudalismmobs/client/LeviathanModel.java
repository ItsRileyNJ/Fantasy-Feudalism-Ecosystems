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
    private static final float[] VENTRAL_TRAILING_YAW = {-.30F, -.32F, -.20F, -.08F, 0F, .04F, .10F};
    private static final float[] VENTRAL_TRAILING_PITCH = {.09F, .15F, .12F, .06F, .02F, 0F, 0F};
    private static final float[] HEAD_TENTACLE_SWEEP = {1F, .91F, .79F, .66F, .52F, .38F, .24F};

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
    private final ModelPart leftFlukeTip;
    private final ModelPart rightFlukeTip;
    private final ModelPart leftFlukeEnd;
    private final ModelPart rightFlukeEnd;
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
        leftFlukeTip = leftFluke.getChild("flex_tip");
        rightFlukeTip = rightFluke.getChild("flex_tip");
        leftFlukeEnd = leftFlukeTip.getChild("flex_end");
        rightFlukeEnd = rightFlukeTip.getChild("flex_end");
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
        body.yRot = LeviathanPose.bodyYaw(fish, partialTick);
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
        leftFlukeTip.xRot = LeviathanPose.flukeTipPitch(fish, -1F, partialTick);
        rightFlukeTip.xRot = LeviathanPose.flukeTipPitch(fish, 1F, partialTick);
        leftFlukeEnd.xRot = LeviathanPose.flukeEndPitch(fish, -1F, partialTick);
        rightFlukeEnd.xRot = LeviathanPose.flukeEndPitch(fish, 1F, partialTick);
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
        float pull = fish.tentaclePull(partialTick);
        // The longer jaw tentacles need more travel before their tips catch up.
        float jawPull = pull * .5F;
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
            // Tension runs down the tentacle as its mount moves ahead of it.
            // The tip hangs back longer and is picked up by the lunge last.
            float trailing = trailingWeight(jawPull, distance);
            yaw = Mth.lerp(trailing, yaw, side * VENTRAL_TRAILING_YAW[joint]);
            float ventralPitch = Mth.lerp(trailing, pitch, VENTRAL_TRAILING_PITCH[joint]);
            // These angles are measured from the base. Subtract the parent's
            // contribution to distribute the curl across the individual hinges.
            chain[joint].yRot = yaw - previousYaw;
            chain[joint].xRot = ventralPitch - previousPitch;
            previousYaw = yaw;
            previousPitch = ventralPitch;

            // The head pair uses the same wave and drag, with pitch sweeping
            // the trailing tip forward and yaw keeping it outside the cheek.
            float headPitch = opening * HEAD_TENTACLE_SWEEP[joint] + .72F * pitch + .42F * fluidMotion;
            float headYaw = side * Mth.clamp(.14F * fluidMotion, 0F, .13F);
            float headTrailing = trailingWeight(pull, distance);
            headPitch = Mth.lerp(headTrailing, headPitch, -.80F * LeviathanGeometry.headTentacleRestPitch(joint));
            headYaw *= 1F - headTrailing;
            headChain[joint].xRot = headPitch - previousHeadPitch;
            headChain[joint].yRot = headYaw - previousHeadYaw;
            previousHeadPitch = headPitch;
            previousHeadYaw = headYaw;
        }
        // Undo the jaw's rotation at the mount so the trailing arm stays below it.
        float rootFlex = 1F - trailingWeight(jawPull, 0F);
        chain[0].xRot -= gape + rootFlex * Mth.clamp(.05F + .17F * drag, 0F, .22F);
        chain[0].zRot += side * rootFlex * Mth.clamp(.07F + .18F * flare + .10F * drag, 0F, .33F);
    }

    private static float trailingWeight(float pull, float distance) {
        float progress = Mth.clamp((pull - .58F * distance) / (1.15F + 1.1F * distance), 0F, 1F);
        return progress * progress * (3F - 2F * progress);
    }
}
