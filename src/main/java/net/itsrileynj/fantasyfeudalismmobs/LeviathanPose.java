package net.itsrileynj.fantasyfeudalismmobs;

import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Shared model-space joint transforms for rendering and multipart hitboxes. */
public final class LeviathanPose {
    public static final float SCALE = 3F;
    public static final float BODY_ORIGIN_Y = 18F;
    public static final float PECTORAL_HINGE_X = 3.65F;
    public static final int FLUKE_ROOT_LENGTH = 11;
    public static final int FLUKE_MIDDLE_LENGTH = 6;
    public static final int FLUKE_END_LENGTH = 5;
    private static final float VERTICAL_STROKE_SCALE = .95F;
    private static final float MAX_TAIL_ROLL = 72F * Mth.DEG_TO_RAD;
    private static final float WANDER_SWAY_YAW = 4F * Mth.DEG_TO_RAD;
    private static final float WANDER_SWAY_ROLL = 2.5F * Mth.DEG_TO_RAD;

    public record Joint(String name, float y, float z, float restPitch,
                        float turn, int delay, float stroke, float rollShare) {}

    public static final List<Joint> SPINE = List.of(
            new Joint("shoulder", 0F, -1F, 0F, .38F, 0, .30F, 0F),
            new Joint("trunk", 0F, 5F, 0F, .44F, 1, .43F, 0F),
            new Joint("tail", -2F, 5F, -.045F, .49F, 2, .51F, 0F),
            new Joint("tailLink", 0F, 6F, 0F, .43F, 3, .49F, 0F),
            new Joint("tailMid", 0F, 2F, .035F, .46F, 4, .62F, 0F),
            new Joint("tailMidLink", 0F, 7F, 0F, .37F, 5, .58F, .04F),
            new Joint("tailRear", 0F, 3F, .1F, .34F, 6, .69F, .07F),
            new Joint("tailRearLink", 0F, 7F, 0F, .29F, 7, .65F, .11F),
            new Joint("tailTip", 0F, 3F, .125F, .22F, 8, .73F, .17F),
            new Joint("tailTipLink", 0F, 6F, 0F, .16F, 10, .68F, .61F)
    );

    private LeviathanPose() {}

    public static float bodyPitch(Leviathan fish, float partialTick) {
        return Mth.lerp(partialTick, fish.xRotO, fish.getXRot()) * Mth.DEG_TO_RAD;
    }

    public static float bodyYaw(Leviathan fish, float partialTick) {
        return -fish.wanderSway(partialTick) * WANDER_SWAY_YAW;
    }

    public static float bodyRoll(Leviathan fish, float partialTick) {
        return -fish.swimCurve(0, partialTick) * .27F + swayRoll(fish, partialTick);
    }

    private static float swayRoll(Leviathan fish, float partialTick) {
        return -fish.wanderSway(partialTick) * WANDER_SWAY_ROLL;
    }

    public static void spineAngles(Leviathan fish, float partialTick, Vector3f[] angles) {
        spineAngles(fish, partialTick, fish.swimStroke(partialTick), angles);
    }

    static void spineAngles(Leviathan fish, float partialTick, float stroke, Vector3f[] angles) {
        float amplitude = fish.swimAmplitude(partialTick);
        float pushOffAge = fish.pushOffTick() - 1F + partialTick;
        float curl = -fish.swimCurve(0, partialTick);
        float turn = tailTurn(fish, partialTick);
        float roll = Math.copySign(MAX_TAIL_ROLL * rollWeight(turn), turn);
        float tailStrokeBoost = straightStrokeBoost(turn);
        // The rest pose rises toward the tail. Carry the falling stroke past
        // that baseline across the whole chain, even at slow patrol speeds.
        float falling = Math.max(0F, Mth.cos(stroke - 5.50F));
        float moving = Mth.clamp(fish.swimSpeed(partialTick) / .075F, 0F, 1F);
        float kickSpeed = Mth.clamp((amplitude - .08F) / .25F, 0F, 1F);
        float drop = falling * falling * moving * (1F - rollWeight(turn))
                * Mth.lerp(kickSpeed, .064F, .030F);
        float totalBend = 0F;
        for (int index = 0; index < SPINE.size(); index++) {
            Joint joint = SPINE.get(index);
            float curve = Mth.lerp(.74F, curl, -fish.swimCurve(joint.delay(), partialTick));
            float wave = stroke + .8F - index * .43F;
            float strength = amplitude * joint.stroke() * (1F - .72F * Math.abs(curve));
            float pushOff = tailPushOff(pushOffAge - index * .34F) * joint.stroke();
            // Pitch drives the horizontal flukes. Yaw carries the turn down the spine.
            float strokePitch = Mth.sin(wave) * strength * .65F;
            if (index >= 2) {
                float towardTip = (float) (index - 1) / (SPINE.size() - 2);
                strokePitch -= strength * .24F * towardTip * downstrokeWeight(wave);
                strokePitch *= tailStrokeBoost;
                strokePitch -= drop * (.35F + .65F * towardTip);
            }
            float pitch = joint.restPitch() + strokePitch * VERTICAL_STROKE_SCALE + pushOff * .20F;
            float yaw = curve * joint.turn();
            angles[index].set(pitch, yaw, roll * joint.rollShare());
            totalBend += Math.abs(yaw);
        }
        // Limit the full chain so a reversal cannot fold the tip into the body.
        float bendLimit = 3.05F + .25F * Math.abs(curl);
        if (totalBend > bendLimit) {
            for (Vector3f angle : angles) angle.y *= bendLimit / totalBend;
        }
        // Counter the sway at the shoulder so the head moves relative to the tail.
        angles[0].y -= bodyYaw(fish, partialTick);
        angles[0].z -= swayRoll(fish, partialTick);
    }

    public static void finAngles(Leviathan fish, float side, float partialTick, Vector3f angles) {
        float drag = fish.finDrag(side, partialTick);
        float flare = fish.flare(0, partialTick);
        float lift = Mth.sin(fish.swimStroke(partialTick) + .6F * side) * fish.swimAmplitude(partialTick);
        float pitch = Mth.clamp(-.11F + .18F * drag - .09F * flare, -.20F, .13F);
        float yaw = side * (.40F + .27F * flare + .11F * drag);
        float roll = side * Mth.clamp(.35F + lift * .50F + flare * .45F - drag * .41F, .08F, .82F);
        angles.set(pitch, yaw, roll);
    }

    public static void flukeAngles(Leviathan fish, float side, float partialTick, Vector3f angles) {
        float drag = fish.flukeDrag(side, partialTick);
        float wave = flukeWave(fish, side, partialTick);
        float turn = tailTurn(fish, partialTick);
        float amplitude = fish.swimAmplitude(partialTick);
        float pushOffAge = fish.pushOffTick() - 1F + partialTick;
        float pushOff = tailPushOff(pushOffAge - SPINE.size() * .34F) * .19F;
        float sharedRoll = .24F * (fish.flukeDrag(1F, partialTick) - fish.flukeDrag(-1F, partialTick));
        float strokePitch = Mth.sin(wave) * amplitude * .6F * straightStrokeBoost(turn);
        float pitch = -.215F + .43F * drag + strokePitch * VERTICAL_STROKE_SCALE + pushOff;
        float roll = side * .48F * drag - sharedRoll * rollWeight(turn);
        angles.set(pitch, -side * .10F, roll);
    }

    public static float flukeTipPitch(Leviathan fish, float side, float partialTick) {
        return flukeCounterFlex(fish, side, partialTick);
    }

    public static float flukeEndPitch(Leviathan fish, float side, float partialTick) {
        float flex = flukeCounterFlex(fish, side, partialTick);
        // The ends load more deeply once the water pushes against the blade.
        return flex * (.72F + .95F * Math.abs(flex));
    }

    private static float flukeCounterFlex(Leviathan fish, float side, float partialTick) {
        // Positive local pitch tips the fluke up when its attachment moves down.
        float load = fish.tailStrokeSlope(partialTick) / .95F;
        float counterPitch = load / Mth.sqrt(1F + load * load);
        float speed = fish.swimSpeed(partialTick);
        float engaging = Mth.clamp(speed / .08F, 0F, 1F);
        float kicking = Mth.clamp((speed - .08F) / .35F, 0F, 1F);
        float banking = Math.abs(tailTurn(fish, partialTick));
        float sideLoad = 1F + .16F * fish.flukeDrag(side, partialTick);
        return counterPitch * Mth.lerp(kicking, .35F, .46F) * engaging * (1F - .65F * banking) * sideLoad;
    }

    private static float downstrokeWeight(float wave) {
        float load = Math.max(0F, -Mth.cos(wave));
        return load * load;
    }

    private static float flukeWave(Leviathan fish, float side, float partialTick) {
        return fish.swimStroke(partialTick) - 4F + .45F * side;
    }

    private static float straightStrokeBoost(float turn) {
        return 1F + .15F * (1F - Mth.clamp(Math.abs(turn) / .24F, 0F, 1F));
    }

    private static float tailTurn(Leviathan fish, float partialTick) {
        return Mth.lerp(.55F, -fish.swimCurve(0, partialTick), -fish.swimCurve(3, partialTick));
    }

    private static float rollWeight(float turn) {
        float progress = Mth.clamp(Math.abs(turn) / .65F, 0F, 1F);
        return progress * progress * (3F - 2F * progress);
    }

    private static float tailPushOff(float age) {
        float time = Mth.clamp(age, 0F, 11F);
        return Mth.sin(time * .58F) * Mth.sin(time * (Mth.PI / 11F));
    }
}
