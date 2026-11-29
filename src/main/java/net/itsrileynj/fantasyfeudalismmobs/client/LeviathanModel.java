package net.itsrileynj.fantasyfeudalismmobs.client;

import net.itsrileynj.fantasyfeudalismmobs.Leviathan;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

final class LeviathanModel extends HierarchicalModel<Leviathan> {
    private static final float[] SHARP_TURN_ANGLES = {.38F, .44F, .49F, .43F, .46F, .37F, .34F, .29F, .22F, .16F};
    private static final float MAX_TAIL_ROLL = 60F * Mth.DEG_TO_RAD;
    private static final float[] TAIL_ROLL_SHARES = {0F, 0F, 0F, 0F, 0F, .04F, .07F, .11F, .17F, .61F};
    private static final int[] CURL_DELAYS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 10};
    private static final float[] STROKE_STRENGTHS = {.30F, .43F, .51F, .49F, .62F, .58F, .69F, .65F, .73F, .68F};
    private static final int[] TENTACLE_DELAYS = {0, 1, 2, 4, 6, 8, 9};
    private static final float[] TENTACLE_SPREAD = {.32F, .58F, .88F, 1.15F, 1.43F, 1.67F, 1.89F};

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart upperJaw;
    private final ModelPart jaw;
    private final ModelPart throat;
    private final ModelPart[] spine;
    private final ModelPart[] dorsalRibbons;
    private final ModelPart[] ventralRibbons;
    private final ModelPart leftFluke;
    private final ModelPart rightFluke;
    private final ModelPart leftFin;
    private final ModelPart rightFin;
    private final ModelPart[] leftTentacle;
    private final ModelPart[] rightTentacle;

    LeviathanModel(ModelPart root) {
        super(RenderType::entityTranslucentCull);
        this.root = root;
        body = root.getChild("body");
        upperJaw = body.getChild("upperJaw");
        jaw = body.getChild("jaw");
        throat = body.getChild("throat");
        var shoulder = body.getChild("shoulder");
        var trunk = shoulder.getChild("trunk");
        var tail = trunk.getChild("tail");
        var tailLink = tail.getChild("tailLink");
        var tailMid = tailLink.getChild("tailMid");
        var tailMidLink = tailMid.getChild("tailMidLink");
        var tailRear = tailMidLink.getChild("tailRear");
        var tailRearLink = tailRear.getChild("tailRearLink");
        var tailTip = tailRearLink.getChild("tailTip");
        spine = new ModelPart[]{shoulder, trunk, tail, tailLink, tailMid, tailMidLink,
                tailRear, tailRearLink, tailTip, tailTip.getChild("tailTipLink")};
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
        float pushOffAge = fish.pushOffTick() - 1F + partialTick;
        body.xRot = Mth.lerp(partialTick, fish.xRotO, fish.getXRot()) * Mth.DEG_TO_RAD;
        float curl = -fish.swimCurve(0, partialTick);
        body.zRot = curl * .27F;
        // Bank the flukes as the turn reaches the tail, then ease them level.
        float tailTurn = Mth.lerp(.55F, curl, -fish.swimCurve(3, partialTick));
        float rollProgress = Mth.clamp(Math.abs(tailTurn) / .65F, 0F, 1F);
        float rollWeight = rollProgress * rollProgress * (3F - 2F * rollProgress);
        float tailRoll = Math.copySign(MAX_TAIL_ROLL * rollWeight, tailTurn);
        float totalBend = 0F;
        for (int joint = 0; joint < spine.length; joint++) {
            // Carry the turn down the spine. The immediate component keeps
            // the whole tail under load while the delayed component catches up.
            float curve = Mth.lerp(.74F, curl, -fish.swimCurve(CURL_DELAYS[joint], partialTick));
            float jointStroke = stroke + .8F - joint * .43F;
            float strength = amplitude * STROKE_STRENGTHS[joint] * (1F - .72F * Math.abs(curve));
            ModelPart section = spine[joint];
            float pushOff = tailPushOff(pushOffAge - joint * .34F) * STROKE_STRENGTHS[joint];
            // The horizontal flukes drive a pitch wave. Yaw carries the turn down the spine.
            section.yRot = curve * SHARP_TURN_ANGLES[joint];
            section.xRot += Mth.sin(jointStroke) * strength * .65F + pushOff * .20F;
            section.zRot += tailRoll * TAIL_ROLL_SHARES[joint];
            totalBend += Math.abs(section.yRot);
        }
        // Limit the full chain, so a reversal cannot fold the tip into the body.
        float bendLimit = 3.05F + .25F * Math.abs(curl);
        if (totalBend > bendLimit) {
            for (ModelPart section : spine) section.yRot *= bendLimit / totalBend;
        }
        for (int i = 0; i < dorsalRibbons.length; i++) {
            float wave = stroke - (i + 2) * .62F;
            float wake = fish.swimCurve(CURL_DELAYS[i + 2], partialTick) * .18F;
            dorsalRibbons[i].zRot = Mth.sin(wave) * amplitude * 1.75F + wake;
            ventralRibbons[i].zRot = -Mth.sin(wave - .48F) * amplitude * 1.65F - wake;
        }
        animateFluke(leftFluke, -1F, fish.flukeDrag(-1F, partialTick), stroke, amplitude);
        animateFluke(rightFluke, 1F, fish.flukeDrag(1F, partialTick), stroke, amplitude);
        // Remove shared roll from individual fluke flex as the tail takes over banking.
        float sharedFlukeRoll = (leftFluke.zRot + rightFluke.zRot) * .5F * rollWeight;
        leftFluke.zRot -= sharedFlukeRoll;
        rightFluke.zRot -= sharedFlukeRoll;
        float flukePushOff = tailPushOff(pushOffAge - spine.length * .34F);
        leftFluke.xRot += flukePushOff * .19F;
        rightFluke.xRot += flukePushOff * .19F;
        float flare = fish.flare(0, partialTick);
        animateFin(leftFin, -1F, fish.finDrag(-1F, partialTick), stroke, amplitude, flare);
        animateFin(rightFin, 1F, fish.finDrag(1F, partialTick), stroke, amplitude, flare);
        float gape = fish.gape(partialTick);
        throat.visible = gape > .12F;
        jaw.xRot = gape;
        upperJaw.xRot = -.34F * gape;
        animateTentacle(leftTentacle, fish, -1F, partialTick, stroke, amplitude, gape, flare);
        animateTentacle(rightTentacle, fish, 1F, partialTick, stroke, amplitude, gape, flare);
    }

    private static float tailPushOff(float age) {
        // Lift the tail, drive it down, and taper into the normal swim cycle.
        float time = Mth.clamp(age, 0F, 11F);
        return Mth.sin(time * .58F) * Mth.sin(time * (Mth.PI / 11F));
    }

    private static void animateFin(ModelPart fin, float side, float drag, float stroke,
                                   float amplitude, float flare) {
        float lift = Mth.sin(stroke + .6F * side) * amplitude;
        // The web extends aft and outboard from its attachment.
        fin.xRot = Mth.clamp(-.11F + .18F * drag - .09F * flare, -.20F, .13F);
        fin.yRot = side * (.40F + .27F * flare + .11F * drag);
        fin.zRot = side * Mth.clamp(.35F + lift * .50F + flare * .45F - drag * .41F, .08F, .82F);
    }

    private static void animateFluke(ModelPart lobe, float side, float drag, float stroke, float amplitude) {
        lobe.xRot += .43F * drag + Mth.sin(stroke - 4F + .45F * side) * amplitude * .6F;
        lobe.yRot = -side * .10F;
        lobe.zRot = side * .48F * drag;
    }

    private static void animateTentacle(ModelPart[] chain, Leviathan fish, float side, float partialTick,
                                        float stroke, float amplitude, float gape, float flare) {
        float drag = fish.tentacleDrag(side, partialTick);
        float previousYaw = 0F;
        float previousPitch = 0F;
        for (int joint = 0; joint < chain.length; joint++) {
            int delay = TENTACLE_DELAYS[joint];
            float opening = fish.flare(delay, partialTick);
            float drift = opening - fish.flare(delay + 3, partialTick);
            float distance = (float) joint / (chain.length - 1);
            float wake = fish.swimCurve(delay, partialTick) * side;
            float sway = Mth.sin(stroke - 1.6F - .45F * side - .5F * joint) * amplitude * .52F;
            float outward = opening * TENTACLE_SPREAD[joint] + distance * (.3F * drift + .20F * wake - .33F * drag + sway);
            float yaw = side * Mth.clamp(outward, -.10F * distance, TENTACLE_SPREAD[joint]);
            float pitch = Mth.clamp(-.37F * (fish.flare(delay / 2, partialTick) - opening)
                    + distance * (.18F * drift - .23F * drag + .15F * sway), -.38F, .12F);
            // These angles are measured from the base. Subtract the parent's
            // contribution to distribute the curl across the individual hinges.
            chain[joint].yRot = yaw - previousYaw;
            chain[joint].xRot = pitch - previousPitch;
            previousYaw = yaw;
            previousPitch = pitch;
        }
        // Undo the jaw's rotation at the mount so the trailing arm stays below it.
        chain[0].xRot -= gape + Mth.clamp(.05F + .17F * drag, 0F, .22F);
        chain[0].zRot += side * Mth.clamp(.07F + .18F * flare + .10F * drag, 0F, .33F);
    }
}
