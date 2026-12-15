package net.itsrileynj.fantasyfeudalismmobs;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Butterfly extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<String> VARIANT =
            SynchedEntityData.defineId(Butterfly.class, EntityDataSerializers.STRING);
    private static final Variant[] VARIANTS = Variant.values();

    public enum Variant {
        ORANGE("orange"), BLUE("blue"), YELLOW("yellow");

        private final String id;

        Variant(String id) {
            this.id = id;
        }

        private static Variant byId(String id) {
            for (Variant variant : VARIANTS) {
                if (variant.id.equals(id)) return variant;
            }
            return ORANGE;
        }
    }

    public Butterfly(EntityType<? extends Butterfly> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, Variant.ORANGE.id);
    }

    public Variant variant() {
        return Variant.byId(entityData.get(VARIANT));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                       @Nullable SpawnGroupData group) {
        entityData.set(VARIANT, VARIANTS[random.nextInt(VARIANTS.length)].id);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", entityData.get(VARIANT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, Variant.byId(tag.getString("Variant")).id);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2)
                .add(Attributes.MOVEMENT_SPEED, .15)
                .add(Attributes.FLYING_SPEED, .16);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return Butterflies.GROUP_SIZE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FlutterGoal());
    }

    private final class FlutterGoal extends Goal {
        private int ticksUntilTurn;
        private Vec3 destination;

        FlutterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            destination = null;
        }

        @Override
        public void tick() {
            if (destination == null || --ticksUntilTurn <= 0 || position().distanceToSqr(destination) < .12
                    || horizontalCollision || verticalCollision && !onGround()) {
                destination = chooseDestination();
                ticksUntilTurn = 18 + random.nextInt(17);
            }
            Vec3 course = destination == null ? Vec3.ZERO
                    : destination.subtract(position()).normalize().scale(getAttributeValue(Attributes.FLYING_SPEED));
            Vec3 motion = getDeltaMovement().lerp(course, .22);
            setDeltaMovement(motion);
            if (motion.horizontalDistanceSqr() > .0004) {
                float heading = (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90F;
                setYRot(Mth.approachDegrees(getYRot(), heading, 18F));
            }
        }

        private Vec3 chooseDestination() {
            if (onGround() && level().noCollision(Butterfly.this, getBoundingBox().move(0, .85, 0))) {
                return position().add(0, .85, 0);
            }
            for (int attempt = 0; attempt < 5; attempt++) {
                double x = getX() + (random.nextDouble() - .5) * 7;
                double z = getZ() + (random.nextDouble() - .5) * 7;
                BlockPos column = BlockPos.containing(x, getY(), z);
                if (!level().hasChunkAt(column)) continue;
                int surface = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        column.getX(), column.getZ());
                double y = Mth.clamp(surface + .6 + random.nextDouble() * 2, getY() - 2, getY() + 2);
                Vec3 target = new Vec3(x, y, z);
                Vec3 step = target.subtract(position());
                if (!level().getFluidState(BlockPos.containing(target)).isEmpty()
                        || !level().noCollision(Butterfly.this, getBoundingBox().move(step))) continue;
                Vec3 eye = getEyePosition();
                if (level().clip(new ClipContext(eye, eye.add(step), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.ANY, Butterfly.this)).getType() == HitResult.Type.MISS) {
                    return target;
                }
            }
            return null;
        }
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double distance, boolean ground, BlockState state, BlockPos pos) {
    }
}
