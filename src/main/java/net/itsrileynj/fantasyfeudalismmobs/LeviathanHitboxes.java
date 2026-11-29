package net.itsrileynj.fantasyfeudalismmobs;

import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class LeviathanHitboxes {
    private static final float STROKE_SAMPLE_OFFSET = .06F;

    private record Box(Vector3f min, Vector3f max) {
        Box(float x0, float y0, float z0, float x1, float y1, float z1) {
            this(new Vector3f(x0, y0, z0), new Vector3f(x1, y1, z1));
        }
    }

    // Bounds are in the same local model units as the corresponding joints.
    private static final Box HEAD = new Box(-4, -6, -14, 4, 2, 0);
    private static final Box UPPER_JAW = new Box(-2, -2.5F, -11, 2, 1.3F, -1);
    private static final Box LOWER_JAW = new Box(-2, -.55F, -11, 2, 2, -1);
    private static final Box[] SPINE = {
            new Box(-3, -5, -.9F, 3, 1, 5.8F),
            new Box(-3, -5, -.9F, 3, 1, 6),
            new Box(-1.8F, -2.2F, -.3F, 1.8F, 2.2F, 6),
            new Box(-1.2F, -1.58F, -.45F, 1.2F, 1.58F, 2.6F),
            new Box(-1.06F, -1.43F, -.6F, 1.06F, 1.43F, 7.15F),
            new Box(-.77F, -1.09F, -.3F, .77F, 1.09F, 3.85F),
            new Box(-.67F, -.98F, -.7F, .67F, .98F, 7.1F),
            new Box(-.44F, -.70F, -.25F, .44F, .70F, 3.8F),
            new Box(-.37F, -.60F, -.65F, .37F, .60F, 6.35F),
            new Box(-.18F, -.33F, -.22F, .18F, .33F, 6)
    };
    private static final Box[] PECTORAL = {
            new Box(-.55F, -.5F, -.45F, 8, .5F, 9),
            new Box(5, -.5F, 5, 13, .5F, 15)
    };
    private static final Box[] FLUKE = {
            new Box(0, -.5F, 0, 10, .5F, LeviathanPose.FLUKE_ROOT_LENGTH),
            new Box(2, -.5F, 0, 10, .5F, LeviathanPose.FLUKE_MIDDLE_LENGTH),
            new Box(2, -.5F, 0, 10, .5F, LeviathanPose.FLUKE_END_LENGTH)
    };

    private final Leviathan fish;
    private final Part[] parts;
    private final Vector3f[] spineAngles = new Vector3f[SPINE.length];
    private final Matrix4f body = new Matrix4f();
    private final Matrix4f spine = new Matrix4f();
    private final Matrix4f branch = new Matrix4f();
    private final Vector3f angles = new Vector3f();
    private final Vector3f min = new Vector3f();
    private final Vector3f max = new Vector3f();
    private AABB bounds;
    private float previousTailStrokeSlope;
    private float tailStrokeSlope;

    LeviathanHitboxes(Leviathan fish) {
        this.fish = fish;
        parts = new Part[3 + SPINE.length + 2 * (PECTORAL.length + FLUKE.length)];
        Arrays.setAll(parts, index -> new Part(fish));
        Arrays.setAll(spineAngles, index -> new Vector3f());
    }

    PartEntity<?>[] parts() {
        return parts;
    }

    AABB bounds() {
        return bounds;
    }

    float tailStrokeSlope(float partialTick) {
        return Mth.lerp(partialTick, previousTailStrokeSlope, tailStrokeSlope);
    }

    void update(boolean trackMotion) {
        // Match the renderer's model-space transform. Keep the world position in
        // double precision so the small tail boxes stay accurate far from spawn.
        float scale = LeviathanPose.SCALE * fish.getScale();
        float yaw = fish.swimHeading(1F, fish.getYRot());
        body.rotationY((180F - yaw) * Mth.DEG_TO_RAD)
                .scale(-scale, -scale, scale)
                .translate(0F, -1.501F, 0F)
                .scale(1F / 16F)
                .translate(0F, LeviathanPose.BODY_ORIGIN_Y, 0F)
                .rotateZYX(LeviathanPose.bodyRoll(fish, 1F), LeviathanPose.bodyYaw(fish, 1F),
                        LeviathanPose.bodyPitch(fish, 1F));
        bounds = fish.getBoundingBox();
        float gape = fish.gape(1F);
        place(0, body, HEAD, 1F);
        place(1, branch.set(body).translate(0F, -2F, -13F).rotateX(-.34F * gape), UPPER_JAW, 1F);
        place(2, branch.set(body).translate(0F, -1F, -13F).rotateX(gape), LOWER_JAW, 1F);

        updateTailStroke(trackMotion);
        LeviathanPose.spineAngles(fish, 1F, spineAngles);
        spine.set(body);
        for (int i = 0; i < SPINE.length; i++) {
            var joint = LeviathanPose.SPINE.get(i);
            Vector3f angle = spineAngles[i];
            spine.translate(0F, joint.y(), joint.z()).rotateZYX(angle.z, angle.y, angle.x);
            place(i + 3, spine, SPINE[i], 1F);
        }

        int part = 3 + SPINE.length;
        for (float side = -1F; side <= 1F; side += 2F) {
            LeviathanPose.finAngles(fish, side, 1F, angles);
            branch.set(body).translate(side * LeviathanPose.PECTORAL_HINGE_X, -1.4F, -8F).rotateZYX(angles.z, angles.y, angles.x);
            for (Box box : PECTORAL) place(part++, branch, box, side);

            LeviathanPose.flukeAngles(fish, side, 1F, angles);
            branch.set(spine).translate(0F, 0F, 5.85F).rotateZYX(angles.z, angles.y, angles.x);
            place(part++, branch, FLUKE[0], side);
            branch.translate(0F, 0F, LeviathanPose.FLUKE_ROOT_LENGTH)
                    .rotateX(LeviathanPose.flukeTipPitch(fish, side, 1F));
            place(part++, branch, FLUKE[1], side);
            branch.translate(0F, 0F, LeviathanPose.FLUKE_MIDDLE_LENGTH)
                    .rotateX(LeviathanPose.flukeEndPitch(fish, side, 1F));
            place(part++, branch, FLUKE[2], side);
        }
    }

    private void updateTailStroke(boolean trackMotion) {
        if (!trackMotion) {
            previousTailStrokeSlope = 0F;
            tailStrokeSlope = 0F;
            return;
        }
        // Measure the motion caused by the stroke alone, holding the current
        // steering and speed fixed across both samples.
        float stroke = fish.swimStroke(1F);
        float before = tailRootY(stroke - STROKE_SAMPLE_OFFSET);
        float after = tailRootY(stroke + STROKE_SAMPLE_OFFSET);
        float slope = (after - before) * LeviathanPose.SCALE / (32F * STROKE_SAMPLE_OFFSET);
        previousTailStrokeSlope = tailStrokeSlope;
        tailStrokeSlope = Mth.lerp(.7F, tailStrokeSlope, slope);
    }

    private float tailRootY(float stroke) {
        LeviathanPose.spineAngles(fish, 1F, stroke, spineAngles);
        branch.identity();
        for (int i = 0; i < SPINE.length; i++) {
            var joint = LeviathanPose.SPINE.get(i);
            Vector3f angle = spineAngles[i];
            branch.translate(0F, joint.y(), joint.z()).rotateZYX(angle.z, angle.y, angle.x);
        }
        return branch.translate(0F, 0F, 5.85F).m31();
    }

    private void place(int index, Matrix4f transform, Box box, float side) {
        Vector3f from = box.min();
        Vector3f to = box.max();
        float x0 = side < 0F ? -to.x : from.x;
        float x1 = side < 0F ? -from.x : to.x;
        transform.transformAab(x0, from.y, from.z, x1, to.y, to.z, min, max);
        AABB boxInWorld = new AABB(min.x, min.y, min.z, max.x, max.y, max.z).move(fish.position());
        parts[index].place(boxInWorld);
        bounds = bounds.minmax(boxInWorld);
    }

    private static final class Part extends PartEntity<Leviathan> {
        private Part(Leviathan parent) {
            super(parent);
        }

        private void place(AABB box) {
            xOld = getX();
            yOld = getY();
            zOld = getZ();
            setPosRaw((box.minX + box.maxX) * .5, box.minY, (box.minZ + box.maxZ) * .5);
            setBoundingBox(box);
        }

        @Override
        public boolean isPickable() {
            return getParent().isAlive();
        }

        @Override
        public boolean is(Entity entity) {
            return this == entity || getParent() == entity;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return getParent().hurt(source, amount);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            return player.interactOn(getParent(), hand);
        }

        @Override
        public ItemStack getPickResult() {
            return getParent().getPickResult();
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {}

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}
    }
}
