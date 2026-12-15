package net.itsrileynj.fantasyfeudalismmobs;

import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;

public final class Leviathan extends WaterAnimal implements Enemy {
    public static final byte CIRCLE = 0, STARE = 1, LUNGE = 2, SNAP = 3;
    private static final int STARE_TICKS = 44;
    private static final int PUSH_OFF_TICKS = 9;
    private static final int PUSH_OFF_LOAD_TICKS = 4;
    private static final int PUSH_OFF_FOLLOW_THROUGH_TICKS = 7;
    private static final int FLARE_TICKS = 34;
    private static final int FLARE_FOLLOW_THROUGH_TICKS = 6;
    private static final float FLARE_OPEN_STEP = 1F / 45F;
    private static final float FLARE_CLOSE_STEP = 1F / 24F;
    private static final int CIRCLE_TICKS = 160;
    private static final int BETWEEN_BITES_CIRCLE_TICKS = 260;
    private static final int FAST_EXIT_TICKS = 6;
    private static final int BITE_EXIT_TICKS = 9;
    private static final int DROWNED_HUNT_COOLDOWN = 60 * 20;
    private static final int DROWNED_HUNT_RANGE = 24;
    private static final double ORBIT_RADIUS = 20;
    private static final double CRUISE_SPEED = .17;
    private static final double BOAT_FOLLOW_DISTANCE = 8;
    private static final double BOAT_FOLLOW_DEPTH = 10.5;
    private static final double BOAT_FOLLOW_SPEED = .48;
    private static final double BOAT_DIVE_SPEED = .18;
    private static final int BOAT_NOTICE_RANGE = 44;
    private static final int[][] DEEP_OCEAN_EDGE_SAMPLES = {
            {0, 0}, {10, 0}, {-10, 0}, {0, 10}, {0, -10}, {7, 7}, {7, -7}, {-7, 7}, {-7, -7}
    };
    private static final float SWIM_STROKE_RATE_SCALE = .90F;
    private static final int MIN_HUNT_WATER_DEPTH = 6;
    private static final int PREFERRED_WATER_DEPTH = 24;
    private static final int PREFERRED_SUBMERGENCE = 18;
    private static final int[] PATROL_TURN_OPTIONS = {0, 45, -45, 90, -90, 135, -135, 180};
    private static final double PUSH_OFF_SPEED = .14;
    private static final Vec3 SURFACE_DIVE = new Vec3(0, -.23, 0);
    private static final double LUNGE_SPEED = 1.30;
    private static final double MOUTH_OFFSET = 4.25;
    private static final float CRUISE_TURN_SPEED = 3.2F;
    private static final float WANDER_TURN_SPEED = 1.35F;
    private static final float AIM_TURN_SPEED = 13F;
    private static final float CHARGE_TURN_SPEED = 25F;
    private static final EntityDataAccessor<Byte> PHASE =
            SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> FLARING =
            SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> PUSH_OFF_TICK =
            SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> WANDERING =
            SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.BOOLEAN);

    private final LeviathanHitboxes hitboxes = new LeviathanHitboxes(this);
    private boolean creativeSpawn;
    private int phaseTicks;
    private int circleDuration = CIRCLE_TICKS;
    private int scanDelay;
    private long nextDrownedBite;
    private long nextDrownedScan;
    private int screechDelay = -1;
    @Nullable
    private Player followedBoatRider;
    private int nextBoatScan;
    private int lastBoatMovement;
    private BoatBreakoff boatBreakoff = BoatBreakoff.NONE;
    private Vec3 escapeHeading = Vec3.ZERO;
    private double boatDiveY;

    private Vec3 charge = Vec3.ZERO;
    private Vec3 idleHeading = Vec3.ZERO;
    private int nextIdleTurn;
    private int nextDepthCheck;
    private double patrolDive;
    private int orbitDirection = 1;
    private Vec3 previousMouth;
    private float previousGape;
    private float gape;
    private final float[] flareProgress = new float[14];
    private int flareIndex;
    private int flareFollowThrough;
    private final float[] swimCurves = new float[13];
    private int curveIndex;
    private boolean hasSwimHeading;
    private float previousSwimHeading;
    private float swimHeading;
    private float swimStroke;
    private float previousSwimStroke;
    private float swimStrokeSpeed = .14F;
    private float swimAmplitude = .19F;
    private float previousSwimAmplitude = .19F;
    private float wanderSwayWeight;
    private float previousWanderSwayWeight;
    private Vec3 previousSwimPosition;
    private float swimSpeed;
    private float previousSwimSpeed;
    private float swimAcceleration;
    private float previousTentaclePull;
    private float tentaclePull;
    private float curveVelocity;
    // These channels are updated per entity, so each lobe and fin keeps its own momentum.
    private final SwimSpring leftFinDrag = new SwimSpring(.25F, .67F);
    private final SwimSpring rightFinDrag = new SwimSpring(.25F, .67F);
    private final SwimSpring leftTentacleDrag = new SwimSpring(.15F, .76F);
    private final SwimSpring rightTentacleDrag = new SwimSpring(.15F, .76F);
    private final SwimSpring leftFlukeDrag = new SwimSpring(.20F, .72F);
    private final SwimSpring rightFlukeDrag = new SwimSpring(.20F, .72F);

    public Leviathan(EntityType<? extends Leviathan> type, Level level) {
        super(type, level);
        xpReward = 12;
        lookControl = new LookControl(this) {
            @Override
            protected boolean resetXRotOnTick() {
                // Preserve the pitch set by the charge or the dive after following a boat.
                return huntPhase() != LUNGE && huntPhase() != SNAP && boatBreakoff != BoatBreakoff.DIVING;
            }
        };
        setId(ENTITY_COUNTER.getAndAdd(getParts().length + 1) + 1);
        hitboxes.update(false);
    }

    public void markCreativeSpawn() {
        creativeSpawn = true;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || (creativeSpawn && FeudalConfig.CREATIVE_LEVIATHANS_PERSIST.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CreativeSpawn", creativeSpawn);
        tag.putLong("NextDrownedBite", nextDrownedBite);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        creativeSpawn = tag.getBoolean("CreativeSpawn");
        nextDrownedBite = tag.getLong("NextDrownedBite");
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 240)
                .add(Attributes.ATTACK_DAMAGE, 16.8).add(Attributes.KNOCKBACK_RESISTANCE, .8)
                .add(Attributes.FOLLOW_RANGE, 44);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, CIRCLE);
        builder.define(FLARING, false);
        builder.define(PUSH_OFF_TICK, (byte) 0);
        builder.define(WANDERING, false);
    }

    public byte huntPhase() {
        return entityData.get(PHASE);
    }

    public boolean isFlaring() {
        return entityData.get(FLARING);
    }

    public int pushOffTick() {
        return entityData.get(PUSH_OFF_TICK);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        // Keep the fast-moving mouth aligned with the server's bite during a charge.
        boolean charging = huntPhase() == LUNGE || huntPhase() == SNAP;
        super.lerpTo(x, y, z, yaw, pitch, charging ? Math.min(steps, 1) : steps);
    }

    @Override
    public void tick() {
        super.tick();
        updateSwimAnimation();
        previousGape = gape;
        boolean lunging = huntPhase() == LUNGE;
        gape = Mth.approach(gape, lunging ? .78F : 0F, lunging ? .30F : .42F);
        if (isFlaring()) flareFollowThrough = FLARE_FOLLOW_THROUGH_TICKS;
        boolean opening = isFlaring() || lunging && flareFollowThrough > 0;
        if (lunging && flareFollowThrough > 0) flareFollowThrough--;
        float progress = Mth.approach(flareProgress[flareIndex], opening ? 1F : 0F,
                opening ? FLARE_OPEN_STEP : FLARE_CLOSE_STEP);
        flareIndex = (flareIndex + 1) % flareProgress.length;
        flareProgress[flareIndex] = progress;
        hitboxes.update(true);
    }

    private void updateSwimAnimation() {
        if (!hasSwimHeading) {
            swimHeading = getYRot();
            hasSwimHeading = true;
        }
        // Filter the entity yaw before rendering it so movement packets and
        // vanilla's separate body-yaw controller cannot kick the pose sideways.
        previousSwimHeading = swimHeading;
        float turn = Mth.wrapDegrees(getYRot() - swimHeading) * .62F;
        swimHeading = Mth.wrapDegrees(swimHeading + turn);

        float targetCurve = Mth.clamp(turn / 8F, -1F, 1F);
        float previousCurve = swimCurves[curveIndex];
        curveVelocity = (curveVelocity + (targetCurve - previousCurve) * .25F) * .69F;
        curveIndex = (curveIndex + 1) % swimCurves.length;
        swimCurves[curveIndex] = Mth.clamp(previousCurve + curveVelocity, -1F, 1F);

        Vec3 position = position();
        Vec3 movement = previousSwimPosition == null ? Vec3.ZERO : position.subtract(previousSwimPosition);
        previousSwimPosition = position;
        previousSwimSpeed = swimSpeed;
        swimSpeed = Mth.lerp(.40F, swimSpeed, (float) Math.min(movement.length(), LUNGE_SPEED));
        swimAcceleration = Mth.lerp(.40F, swimAcceleration, swimSpeed - previousSwimSpeed);
        previousWanderSwayWeight = wanderSwayWeight;
        float swayWeight = entityData.get(WANDERING) ? Mth.clamp(swimSpeed / .08F, 0F, 1F) : 0F;
        wanderSwayWeight = Mth.lerp(.22F, wanderSwayWeight, swayWeight);
        Vec3 forward = Vec3.directionFromRotation(getXRot(), swimHeading);
        previousTentaclePull = tentaclePull;
        if (huntPhase() == LUNGE || huntPhase() == SNAP) {
            // The mounts move with the fish. The rest of each tentacle only
            // straightens once the body has pulled forward through the water.
            float advance = (float) Mth.clamp(movement.dot(forward), 0, LUNGE_SPEED);
            tentaclePull = Math.min(5.75F, tentaclePull + advance);
        } else {
            tentaclePull = Mth.approach(tentaclePull, 0F, .46F);
        }
        Vec3 sideways = Vec3.directionFromRotation(0, swimHeading + 90F);
        float sideSlip = Mth.clamp((float) movement.dot(sideways) * 2F, -1F, 1F);
        float lift = Mth.clamp((float) (movement.y - forward.y * swimSpeed) * 2F, -1F, 1F);
        float load = Mth.clamp(swimSpeed * .55F + swimAcceleration * 2.7F - lift * .45F, -.75F, 1F);
        float differential = .48F * targetCurve + .42F * sideSlip;
        leftFinDrag.tick(load + differential);
        rightFinDrag.tick(load - differential);
        leftTentacleDrag.tick(load + .9F * differential);
        rightTentacleDrag.tick(load - .9F * differential);
        float tailWake = swimCurves[Math.floorMod(curveIndex - 5, swimCurves.length)];
        float tailStroke = Mth.cos(swimStroke - 3.4F) * swimAmplitude;
        leftFlukeDrag.tick(load + .8F * tailWake + tailStroke);
        rightFlukeDrag.tick(load - .8F * tailWake - tailStroke);

        swimStrokeSpeed = Mth.lerp(.32F, swimStrokeSpeed, .09F + .30F * Mth.clamp(swimSpeed, 0F, 1.3F));
        previousSwimStroke = swimStroke;
        swimStroke += swimStrokeSpeed * SWIM_STROKE_RATE_SCALE;
        if (swimStroke >= Mth.TWO_PI) {
            swimStroke -= Mth.TWO_PI;
            previousSwimStroke -= Mth.TWO_PI;
        }
        previousSwimAmplitude = swimAmplitude;
        float amplitude = .025F + .31F * Mth.clamp(swimSpeed * 2.35F, 0F, 1F);
        swimAmplitude = Mth.lerp(.24F, swimAmplitude, amplitude);
    }

    public float finDrag(float side, float partialTick) {
        return (side < 0 ? leftFinDrag : rightFinDrag).sample(partialTick);
    }

    public float tentaclePull(float partialTick) {
        return Mth.lerp(partialTick, previousTentaclePull, tentaclePull);
    }

    public float tentacleDrag(float side, float partialTick) {
        return (side < 0 ? leftTentacleDrag : rightTentacleDrag).sample(partialTick);
    }

    float tailStrokeSlope(float partialTick) {
        return hitboxes.tailStrokeSlope(partialTick);
    }

    public float flukeDrag(float side, float partialTick) {
        return (side < 0 ? leftFlukeDrag : rightFlukeDrag).sample(partialTick);
    }

    private static final class SwimSpring {
        private final float stiffness;
        private final float damping;
        private float position;
        private float previousPosition;
        private float velocity;

        private SwimSpring(float stiffness, float damping) {
            this.stiffness = stiffness;
            this.damping = damping;
        }

        private void tick(float load) {
            previousPosition = position;
            velocity = (velocity + (Mth.clamp(load, -1F, 1F) - position) * stiffness) * damping;
            position = Mth.clamp(position + velocity, -1F, 1F);
        }

        private float sample(float partialTick) {
            return Mth.lerp(partialTick, previousPosition, position);
        }
    }

    public float swimHeading(float partialTick, float fallback) {
        return hasSwimHeading ? Mth.rotLerp(partialTick, previousSwimHeading, swimHeading) : fallback;
    }

    public float swimCurve(int delay, float partialTick) {
        int index = Math.floorMod(curveIndex - delay, swimCurves.length);
        int previous = Math.floorMod(index - 1, swimCurves.length);
        return Mth.lerp(partialTick, swimCurves[previous], swimCurves[index]);
    }

    public float swimStroke(float partialTick) {
        return Mth.lerp(partialTick, previousSwimStroke, swimStroke);
    }

    public float wanderSway(float partialTick) {
        float weight = Mth.lerp(partialTick, previousWanderSwayWeight, wanderSwayWeight);
        return Mth.sin(swimStroke(partialTick)) * weight;
    }

    public float swimSpeed(float partialTick) {
        return Mth.lerp(partialTick, previousSwimSpeed, swimSpeed);
    }

    public float swimAmplitude(float partialTick) {
        return Mth.lerp(partialTick, previousSwimAmplitude, swimAmplitude);
    }

    public float gape(float partialTick) {
        return Mth.lerp(partialTick, previousGape, gape);
    }

    public float flare(int delay, float partialTick) {
        int index = Math.floorMod(flareIndex - delay, flareProgress.length);
        int previous = Math.floorMod(index - 1, flareProgress.length);
        float progress = Mth.lerp(partialTick, flareProgress[previous], flareProgress[index]);
        float remaining = 1F - progress;
        return 1F - remaining * remaining;
    }

    private void enter(byte phase) {
        entityData.set(PHASE, phase);
        entityData.set(FLARING, false);
        if (phase != LUNGE) entityData.set(PUSH_OFF_TICK, (byte) 0);
        phaseTicks = 0;
        previousMouth = null;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return hitboxes.parts();
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        var parts = getParts();
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void moveTo(double x, double y, double z, float yaw, float pitch) {
        super.moveTo(x, y, z, yaw, pitch);
        if (hitboxes != null) hitboxes.update(false);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB bounds = hitboxes == null ? null : hitboxes.bounds();
        return bounds == null ? getBoundingBox() : bounds.inflate(1.2);
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && isInWater()) {
            move(MoverType.SELF, getDeltaMovement());
            LivingEntity prey = getTarget();
            if (previousMouth != null && huntPhase() == LUNGE && (prey instanceof Player || prey instanceof Drowned)) {
                checkBite(prey);
            }
            setDeltaMovement(getDeltaMovement().scale(huntPhase() == SNAP ? .98 : .91));
        } else {
            super.travel(input);
        }
    }

    @Override
    protected void customServerAiStep() {
        if (!isInWater() || level().getDifficulty() == Difficulty.PEACEFUL) {
            followedBoatRider = null;
            boatBreakoff = BoatBreakoff.NONE;
            stopPatrol();
            if (huntPhase() != CIRCLE) enter(CIRCLE);
            return;
        }
        if (!hasWaterAtSwimHeight(position())) {
            if (huntPhase() != CIRCLE) enter(CIRCLE);
            // A surface spawn needs to descend before its whole body fits underwater.
            if (canSwim(SURFACE_DIVE, false)) {
                stopPatrol();
                pointAlong(SURFACE_DIVE, AIM_TURN_SPEED);
                setDeltaMovement(SURFACE_DIVE);
            } else {
                patrol(false);
            }
            return;
        }
        // Finish swimming past the bite even if the target dies or leaves the water.
        if (huntPhase() == SNAP) {
            swimPastBite();
            return;
        }
        if (huntPhase() == STARE || huntPhase() == LUNGE) {
            LivingEntity prey = null;
            if (getTarget() instanceof Drowned drowned) {
                if (!canHuntDrowned(drowned)) {
                    setTarget(null);
                    enter(CIRCLE);
                    return;
                }
                prey = drowned;
            } else if (getTarget() instanceof Player player
                    && isHuntableChargeTarget(player) && hasLineOfSight(attackTarget(player))) {
                prey = player;
            }
            phaseTicks++;
            if (huntPhase() == STARE) stare(prey);
            else lunge(prey);
            return;
        }
        tickScreech();
        if (followSurfaceBoat()) return;
        Player prey = getTarget() instanceof Player player && validPrey(player) ? player : null;
        if (prey == null) {
            if (getTarget() instanceof Player) setTarget(null);
            if (huntPhase() != CIRCLE) enter(CIRCLE);
            if (--scanDelay <= 0) {
                scanDelay = 12;
                prey = level().getNearestPlayer(getX(), getY(), getZ(), 44,
                        entity -> entity instanceof Player player && validPrey(player));
                if (prey != null) {
                    setTarget(prey);
                    enter(CIRCLE);
                }
            }
            if (prey == null) {
                if (!huntDrowned()) patrol(true);
                return;
            }
        }

        stopPatrol();
        phaseTicks++;
        circle(prey);
    }

    private boolean huntDrowned() {
        long now = level().getGameTime();
        if (now < nextDrownedBite) return false;

        Drowned prey = getTarget() instanceof Drowned drowned && canHuntDrowned(drowned) ? drowned : null;
        if (prey == null && now >= nextDrownedScan) {
            nextDrownedScan = now + 20;
            prey = level().getEntitiesOfClass(Drowned.class, getBoundingBox().inflate(DROWNED_HUNT_RANGE),
                    this::canHuntDrowned).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (prey != null) {
                setTarget(prey);
                if (getTarget() != prey) return false;
            }
        }
        if (prey == null) {
            if (getTarget() instanceof Drowned) setTarget(null);
            return false;
        }

        stopPatrol();
        Vec3 aim = aimAt(prey);
        if (aim.lengthSqr() > 14 * 14) {
            swim(aim, CRUISE_SPEED * 1.5, true);
        } else {
            startWindup(prey, aim);
        }
        return true;
    }

    private boolean canHuntDrowned(Drowned drowned) {
        return drowned.isAlive() && drowned.level() == level() && drowned.isInWater()
                && distanceToSqr(drowned) <= DROWNED_HUNT_RANGE * DROWNED_HUNT_RANGE
                && hasWaterDepth(drowned.position(), MIN_HUNT_WATER_DEPTH) && hasLineOfSight(drowned);
    }

    private enum BoatBreakoff { NONE, BRAKING, TURNING, DIVING }

    private boolean followSurfaceBoat() {
        if (boatBreakoff != BoatBreakoff.NONE) return breakOffBoatPursuit();
        if (followedBoatRider == null && tickCount >= nextBoatScan) {
            nextBoatScan = tickCount + 12;
            if (!isDeepOcean(blockPosition())) return false;
            followedBoatRider = level().getNearestPlayer(getX(), getY(), getZ(), BOAT_NOTICE_RANGE,
                    entity -> entity instanceof Player player && canHuntPlayer(player)
                            && player.getVehicle() instanceof Boat boat && boatIsMoving(boat)
                            && safeBoatColumn(boat) != null && hasLineOfSight(boat));
            if (followedBoatRider != null) {
                lastBoatMovement = tickCount;
                setTarget(null);
                enter(CIRCLE);
                stopPatrol();
            }
        }
        if (followedBoatRider == null) return false;

        if (canHuntPlayer(followedBoatRider) && followedBoatRider.getVehicle() instanceof Boat boat
                && distanceToSqr(boat) <= BOAT_NOTICE_RANGE * BOAT_NOTICE_RANGE) {
            if (boatIsMoving(boat)) lastBoatMovement = tickCount;
            WaterColumn column = safeBoatColumn(boat);
            if (column != null && tickCount - lastBoatMovement <= 20 && swimBehindBoat(boat, column)) return true;
        }
        followedBoatRider = null;
        WaterColumn here = waterColumn(position());
        if (here == null) return false;
        boatDiveY = Math.max(here.floor() + 3, here.surface() - PREFERRED_SUBMERGENCE);
        escapeHeading = Vec3.directionFromRotation(0F, getYRot()).reverse();
        boatBreakoff = BoatBreakoff.BRAKING;
        return breakOffBoatPursuit();
    }

    private static boolean boatIsMoving(Boat boat) {
        double dx = boat.getX() - boat.xOld;
        double dz = boat.getZ() - boat.zOld;
        return dx * dx + dz * dz > .0025 || boat.getDeltaMovement().horizontalDistanceSqr() > .0025;
    }

    @Nullable
    private WaterColumn safeBoatColumn(Boat boat) {
        Vec3 keel = boat.position().add(0, -.35, 0);
        WaterColumn column = waterColumn(keel);
        if (column == null || column.depth() < BOAT_FOLLOW_DEPTH + 1
                || Math.abs(boat.getY() - column.surface()) > 1.5) return null;
        BlockPos sample = BlockPos.containing(keel.x, column.surface() - 2, keel.z);
        for (int[] offset : DEEP_OCEAN_EDGE_SAMPLES) {
            if (!isDeepOcean(sample.offset(offset[0], 0, offset[1]))) return null;
        }
        return column;
    }

    private boolean isDeepOcean(BlockPos pos) {
        return level().hasChunkAt(pos) && level().getBiome(pos).is(BiomeTags.IS_DEEP_OCEAN);
    }

    private boolean swimBehindBoat(Boat boat, WaterColumn column) {
        Vec3 toward = boat.position().subtract(position()).multiply(1, 0, 1);
        float headingError = pointAlong(toward, AIM_TURN_SPEED);
        double speed = Mth.clamp((toward.length() - BOAT_FOLLOW_DISTANCE) * .11, 0, BOAT_FOLLOW_SPEED);
        speed *= Mth.clamp(1 - headingError / 90F, 0F, 1F);
        // Leave clearance for the full tail stroke while following a boat.
        double followY = column.surface() - BOAT_FOLLOW_DEPTH;
        double vertical = Mth.clamp((followY - getY()) * .23, -.24, .24);
        Vec3 step = Vec3.directionFromRotation(0, getYRot()).scale(speed).add(0, vertical, 0);
        Vec3 motion = getDeltaMovement().lerp(step, .45);
        if (!isDeepOcean(BlockPos.containing(position().add(motion)))) return false;
        if (!canSwim(motion)) {
            motion = new Vec3(0, vertical, 0);
            if (!canSwim(motion)) return false;
        }
        setDeltaMovement(motion);
        return true;
    }

    private boolean breakOffBoatPursuit() {
        switch (boatBreakoff) {
            case BRAKING -> {
                Vec3 brake = getDeltaMovement().multiply(.76, .55, .76);
                if (brake.lengthSqr() > .035 * .035 && canSwim(brake)) {
                    setDeltaMovement(brake);
                } else {
                    setDeltaMovement(Vec3.ZERO);
                    boatBreakoff = BoatBreakoff.TURNING;
                }
                return true;
            }
            case TURNING -> {
                setDeltaMovement(Vec3.ZERO);
                if (pointAlong(escapeHeading, 9F) <= 5F) boatBreakoff = BoatBreakoff.DIVING;
                return true;
            }
            case DIVING -> {
                double distance = Math.max(0, getY() - boatDiveY);
                double sinkSpeed = Math.min(BOAT_DIVE_SPEED, distance * .13);
                Vec3 course = escapeHeading.scale(.10);
                Vec3 motion = getDeltaMovement().lerp(course.add(0, -sinkSpeed, 0), .22);
                motion = new Vec3(motion.x, Mth.clamp(motion.y, -distance, 0), motion.z);
                if (!canSwim(motion)) motion = motion.multiply(0, 1, 0);
                if (canSwim(motion)) {
                    // Ease back to level as the descent slows near patrol depth.
                    pointAlong(course.add(0, motion.y, 0), CRUISE_TURN_SPEED);
                    setDeltaMovement(motion);
                    if (distance > .10 || motion.y < -.015 || Math.abs(getXRot()) > 8F) return true;
                }
                boatBreakoff = BoatBreakoff.NONE;
                nextBoatScan = tickCount + 20;
            }
            default -> {}
        }
        return false;
    }

    private boolean validPrey(Player player) {
        return distanceToSqr(player) <= 44 * 44 && canHuntPlayer(player)
                && hasWaterDepth(player.position(), MIN_HUNT_WATER_DEPTH);
    }

    private boolean isHuntableChargeTarget(Player player) {
        if (!canHuntPlayer(player)) return false;
        Entity target = attackTarget(player);
        Vec3 water = target instanceof Boat ? target.position().add(0, -.35, 0) : target.position();
        return hasWaterDepth(water, MIN_HUNT_WATER_DEPTH);
    }

    private boolean canHuntPlayer(Player player) {
        return player.level() == level() && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private static Entity attackTarget(LivingEntity prey) {
        return prey instanceof Player player && player.getVehicle() instanceof Boat boat ? boat : prey;
    }

    private void tickScreech() {
        if (screechDelay < 0) screechDelay = 900 + random.nextInt(901);
        if (--screechDelay > 0) return;
        var listener = level().getNearestPlayer(getX(), getY(), getZ(), Leviathans.SCREECH_RANGE,
                entity -> entity.isEyeInFluidType(NeoForgeMod.WATER_TYPE.value()));
        if (listener == null) {
            screechDelay = 40;
            return;
        }
        playSound(Leviathans.SCREECH.get(), 1F, 1F);
        screechDelay = 900 + random.nextInt(901);
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (isSilent() || !(level() instanceof ServerLevel server)) return;
        var event = EventHooks.onPlaySoundAtPosition(server, getX(), getY(), getZ(),
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), getSoundSource(), volume, pitch);
        if (event.isCanceled() || event.getSound() == null) return;
        float range = event.getSound().value().getRange(event.getNewVolume());
        var packet = new ClientboundSoundPacket(event.getSound(), event.getSource(), getX(), getY(), getZ(),
                event.getNewVolume(), event.getNewPitch(), server.getRandom().nextLong());
        for (var listener : server.players()) {
            if (distanceToSqr(listener) <= range * range && listener.isEyeInFluidType(NeoForgeMod.WATER_TYPE.value())) {
                listener.connection.send(packet);
            }
        }
    }

    private Vec3 aimAt(LivingEntity prey) {
        Entity target = attackTarget(prey);
        return target.position().add(0, target.getBbHeight() * .55, 0).subtract(position().add(0, 1.1, 0));
    }

    private void circle(Player prey) {
        Vec3 aim = aimAt(prey);
        double distance = aim.length();
        if (phaseTicks >= circleDuration && distance >= 17 && distance <= 22 && hasLineOfSight(prey)) {
            circleDuration = CIRCLE_TICKS;
            startWindup(prey, aim);
            return;
        }
        Vec3 outward = new Vec3(-aim.x, 0, -aim.z).normalize();
        if (outward.lengthSqr() == 0) outward = new Vec3(1, 0, 0);
        Vec3 tangent = new Vec3(-outward.z, 0, outward.x).scale(orbitDirection);
        double correction = Mth.clamp((ORBIT_RADIUS - aim.horizontalDistance()) / 6, -1, 1);
        Vec3 course = tangent.scale(1 - .78 * Math.abs(correction)).add(outward.scale(correction))
                .add(0, Mth.clamp(aim.y * .14, -.48, .48), 0);
        if (!swim(course, CRUISE_SPEED, true) && phaseTicks % 20 == 0) orbitDirection = -orbitDirection;
    }

    private void startWindup(LivingEntity prey, Vec3 aim) {
        charge = aim.normalize();
        enter(STARE);
        playSound(Leviathans.GROWL.get(), 1F, 1F);
        stare(prey);
    }

    private void stare(@Nullable LivingEntity prey) {
        if (prey != null) {
            Vec3 aim = aimAt(prey).normalize();
            if (aim.lengthSqr() > 0) charge = aim;
        }
        float headingError = pointAlong(charge, AIM_TURN_SPEED);
        // Turn first. Once the windup starts, the swimmer cannot reset it by changing course.
        if (phaseTicks <= 1 && headingError > 5F) phaseTicks = 0;
        if (phaseTicks < STARE_TICKS) {
            entityData.set(FLARING, phaseTicks >= STARE_TICKS - FLARE_TICKS);
            int pushTick = Math.max(0, phaseTicks - (STARE_TICKS - PUSH_OFF_TICKS - 1));
            entityData.set(PUSH_OFF_TICK, (byte) pushTick);

            // Give the tail time to load before the power stroke moves the body.
            Vec3 step = getDeltaMovement().scale(.22);
            if (pushTick > PUSH_OFF_LOAD_TICKS) {
                double progress = (double) (pushTick - PUSH_OFF_LOAD_TICKS) / (PUSH_OFF_TICKS - PUSH_OFF_LOAD_TICKS);
                Vec3 thrust = charge.scale(PUSH_OFF_SPEED * progress);
                step = canSwim(thrust) ? thrust : Vec3.ZERO;
            }
            setDeltaMovement(step);
            return;
        }
        enter(LUNGE);
    }

    private void lunge(@Nullable LivingEntity prey) {
        if (phaseTicks <= PUSH_OFF_FOLLOW_THROUGH_TICKS) {
            entityData.set(PUSH_OFF_TICK, (byte) (PUSH_OFF_TICKS + phaseTicks));
        } else {
            entityData.set(PUSH_OFF_TICK, (byte) 0);
        }
        Vec3 mouthBeforeTurn = mouthPosition();
        Vec3 heading = charge;
        if (prey != null) {
            Vec3 aim = aimAt(prey);
            double lead = Mth.clamp((aim.length() - MOUTH_OFFSET) / LUNGE_SPEED, 0, 5);
            Vec3 intercept = aim.add(attackTarget(prey).getDeltaMovement().scale(lead));
            if (intercept.lengthSqr() > 1.0e-5) heading = intercept;
        }
        pointAlong(heading, CHARGE_TURN_SPEED);
        charge = Vec3.directionFromRotation(getXRot(), getYRot());
        double speed = Math.min(LUNGE_SPEED, .20 + .23 * phaseTicks);
        Vec3 step = attackStep(charge.scale(speed));
        if (phaseTicks > 35 || step.lengthSqr() == 0 || (phaseTicks > 2 && horizontalCollision)) {
            setDeltaMovement(getDeltaMovement().scale(.23));
            enter(CIRCLE);
            return;
        }
        if (phaseTicks == 1) playSound(Leviathans.CHARGE.get(), 1F, 1F);
        previousMouth = prey != null ? mouthBeforeTurn : null;
        setDeltaMovement(step);
    }

    private Vec3 mouthPosition() {
        Vec3 forward = Vec3.directionFromRotation(getXRot(), getYRot());
        return position().add(0, 1.1, 0).add(forward.scale(MOUTH_OFFSET));
    }

    private void checkBite(LivingEntity prey) {
        Vec3 mouth = mouthPosition();
        Entity target = attackTarget(prey);
        AABB hitbox = target.getBoundingBox().inflate(.44, .67, .44);
        Vec3 contact = hitbox.contains(previousMouth) ? previousMouth
                : hitbox.clip(previousMouth, mouth).orElse(null);
        Vec3 jawBase = position().add(0, 1.1, 0);
        if (contact == null && prey instanceof Drowned) {
            // Small prey can swim between the Leviathan's mouth and the base of its jaws.
            contact = hitbox.contains(jawBase) ? jawBase : hitbox.clip(jawBase, mouth).orElse(null);
        }
        Vec3 momentum = getDeltaMovement();
        if (contact != null && level().clip(new ClipContext(jawBase, contact,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
            boolean hitPrey;
            if (prey instanceof Drowned drowned) {
                long now = level().getGameTime();
                if (now < nextDrownedBite || !drowned.isAlive()) return;
                var source = damageSources().mobAttack(this);
                drowned.hurt(source, 1000F);
                if (drowned.isAlive()) {
                    // Finish the bite even through armor, effects or the normal damage immunity window.
                    drowned.setHealth(0);
                    drowned.die(source);
                }
                nextDrownedBite = now + DROWNED_HUNT_COOLDOWN;
                setTarget(null);
                hitPrey = true;
            } else {
                hitPrey = doHurtTarget(prey);
            }
            boolean hitBoat = target instanceof Boat boat
                    && boat.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            if (!hitPrey && !hitBoat) return;
            playSound(Leviathans.BITE.get(), 1F, .65F);
            setDeltaMovement(momentum);
            if (prey instanceof Player) circleDuration = BETWEEN_BITES_CIRCLE_TICKS;
            enter(SNAP);
        }
    }

    private void swimPastBite() {
        Vec3 motion = getDeltaMovement();
        // Keep the lunge heading through contact and brake only after clearing the bite.
        if (++phaseTicks > FAST_EXIT_TICKS) motion = motion.scale(.78);
        motion = attackStep(motion);
        if (horizontalCollision || motion.lengthSqr() == 0) {
            setDeltaMovement(Vec3.ZERO);
            enter(CIRCLE);
            return;
        }
        setDeltaMovement(motion);
        if (phaseTicks >= BITE_EXIT_TICKS) enter(CIRCLE);
    }

    private Vec3 attackStep(Vec3 step) {
        if (canSwim(step)) return step;
        // Keep the body in the water and carry its momentum forward while the
        // head stays aimed at a swimmer above the Leviathan.
        if (step.y > 0 && !hasWaterAtSwimHeight(position().add(step))) {
            Vec3 levelStep = step.multiply(1, 0, 1).normalize().scale(step.length());
            if (canSwim(levelStep)) return levelStep;
        }
        return Vec3.ZERO;
    }

    private void patrol(boolean requireSubmerged) {
        entityData.set(WANDERING, true);
        if (idleHeading.lengthSqr() == 0) {
            idleHeading = Vec3.directionFromRotation(0F, getYRot());
            nextIdleTurn = tickCount + 180 + random.nextInt(121);
        } else if (tickCount >= nextIdleTurn) {
            float yaw = getYRot() + 40F * (random.nextFloat() - .5F);
            idleHeading = Vec3.directionFromRotation(0F, yaw);
            nextIdleTurn = tickCount + 180 + random.nextInt(121);
        }
        if (tickCount >= nextDepthCheck) {
            nextDepthCheck = tickCount + 12;
            findDeeperPatrolCourse(requireSubmerged);
        }
        if (!swim(new Vec3(idleHeading.x, patrolDive, idleHeading.z), .09, requireSubmerged)) {
            idleHeading = Vec3.directionFromRotation(0F, getYRot() + 180F);
            nextDepthCheck = tickCount;
        }
    }

    private void findDeeperPatrolCourse(boolean requireSubmerged) {
        Vec3 origin = position();
        WaterColumn here = waterColumn(origin);
        patrolDive = 0;
        if (here != null && requireSubmerged) {
            double depth = Math.max(here.floor() + 3, here.surface() - PREFERRED_SUBMERGENCE);
            double patrolY = Math.min(depth, here.surface() - getBbHeight());
            patrolDive = Mth.clamp((patrolY - getY()) * .16, -.55, .35);
        }

        Vec3 heading = new Vec3(idleHeading.x, 0, idleHeading.z).normalize();
        if (heading.lengthSqr() == 0) heading = Vec3.directionFromRotation(0F, getYRot());
        Vec3 best = heading;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int turn : PATROL_TURN_OPTIONS) {
            Vec3 direction = heading.yRot(turn * Mth.DEG_TO_RAD);
            if (!canSwim(direction.scale(1.4), requireSubmerged)) continue;
            WaterColumn near = waterColumn(origin.add(direction.scale(3)));
            WaterColumn far = waterColumn(origin.add(direction.scale(7)));
            if (near == null || far == null) continue;

            // Score the shallower point along the route so a deep spot on the
            // far side of a sandbar cannot make that route look safe.
            int depth = Math.min(near.depth(), far.depth());
            double score = 2 * Math.min(depth, PREFERRED_WATER_DEPTH) - Math.abs(turn) / 30.0;
            if (score > bestScore) {
                best = direction;
                bestScore = score;
            }
            if (turn == 0 && depth >= PREFERRED_WATER_DEPTH) break;
        }
        idleHeading = best;
    }

    private WaterColumn waterColumn(Vec3 point) {
        BlockPos start = BlockPos.containing(point.add(0, .15, 0));
        if (!level().hasChunkAt(start) || !level().getFluidState(start).is(FluidTags.WATER)) return null;
        return new WaterColumn(start.getY() - countWater(start, -1, PREFERRED_WATER_DEPTH),
                start.getY() + countWater(start, 1, PREFERRED_WATER_DEPTH) + 1);
    }

    private boolean hasWaterDepth(Vec3 point, int minimum) {
        BlockPos start = BlockPos.containing(point);
        if (!level().hasChunkAt(start) || !level().getFluidState(start).is(FluidTags.WATER)) return false;
        int remaining = minimum - 1 - countWater(start, -1, minimum - 1);
        return remaining == 0 || countWater(start, 1, remaining) >= remaining;
    }

    private int countWater(BlockPos start, int direction, int limit) {
        var cursor = start.mutable();
        int count = 0;
        while (count < limit && level().getFluidState(cursor.move(0, direction, 0)).is(FluidTags.WATER)) {
            count++;
        }
        return count;
    }

    private record WaterColumn(int floor, int surface) {
        int depth() {
            return surface - floor;
        }
    }

    private void stopPatrol() {
        entityData.set(WANDERING, false);
        idleHeading = Vec3.ZERO;
        nextDepthCheck = 0;
    }

    private boolean swim(Vec3 course, double speed, boolean requireSubmerged) {
        Vec3 direct = course.normalize();
        Vec3 step = direct.scale(speed);
        boolean wandering = entityData.get(WANDERING);
        float turnSpeed = wandering ? WANDER_TURN_SPEED : CRUISE_TURN_SPEED;
        if (!canSwim(direct.scale(1.4), requireSubmerged)) {
            Vec3 left = direct.yRot(.95F);
            Vec3 right = direct.yRot(-.95F);
            if (canSwim(left.scale(1.2), requireSubmerged)) step = left.scale(speed);
            else if (canSwim(right.scale(1.2), requireSubmerged)) step = right.scale(speed);
            else if (canSwim(new Vec3(0, 1, 0), requireSubmerged)) step = new Vec3(0, speed, 0);
            else if (canSwim(new Vec3(0, -1, 0), requireSubmerged)) step = new Vec3(0, -speed, 0);
            else {
                setDeltaMovement(Vec3.ZERO);
                return false;
            }
            if (wandering) idleHeading = step.normalize();
            turnSpeed = CRUISE_TURN_SPEED;
        }
        float headingError = pointAlong(step, turnSpeed);
        if (step.horizontalDistanceSqr() > 1.0e-5) {
            // Curve along the current heading and ease off the thrust through sharp turns.
            double thrust = Mth.clamp(1 - headingError / 100F, .13F, 1F);
            step = Vec3.directionFromRotation(getXRot(), getYRot()).scale(speed * thrust);
            if (wandering) {
                // Keep the chosen dive rate while the head eases into its new heading.
                step = new Vec3(step.x, direct.y * speed, step.z);
            }
        }
        Vec3 motion = getDeltaMovement().lerp(step, .34);
        setDeltaMovement(canSwim(motion, requireSubmerged) ? motion : Vec3.ZERO);
        return true;
    }

    private boolean canSwim(Vec3 step) {
        return canSwim(step, true);
    }

    private boolean canSwim(Vec3 step, boolean requireSubmerged) {
        Vec3 next = position().add(step);
        BlockPos bottom = BlockPos.containing(next.add(0, .15, 0));
        return level().hasChunkAt(bottom) && level().getFluidState(bottom).is(FluidTags.WATER)
                && (!requireSubmerged || hasWaterAtSwimHeight(next))
                && (!requireSubmerged || entityData.get(WANDERING) || hasWaterDepth(next.add(0, .15, 0), MIN_HUNT_WATER_DEPTH))
                && level().noCollision(this, getBoundingBox().move(step));
    }

    private boolean hasWaterAtSwimHeight(Vec3 center) {
        BlockPos top = BlockPos.containing(center.add(0, getBbHeight() - .1, 0));
        return level().getFluidState(top).is(FluidTags.WATER);
    }

    private float pointAlong(Vec3 course, float maxTurn) {
        float headingError = 0;
        if (course.horizontalDistanceSqr() > 1.0e-5) {
            float yaw = (float)(Mth.atan2(-course.x, course.z) * Mth.RAD_TO_DEG);
            float remaining = Mth.wrapDegrees(yaw - getYRot());
            float turn = Mth.clamp(remaining * .43F, -maxTurn, maxTurn);
            setYRot(getYRot() + turn);
            setYHeadRot(getYRot());
            yBodyRot = getYRot();
            headingError = Math.abs(Mth.wrapDegrees(yaw - getYRot()));
        }
        float pitch = (float)(-Mth.atan2(course.y, course.horizontalDistance()) * Mth.RAD_TO_DEG);
        setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -45, 45), maxTurn));
        return headingError;
    }
}
