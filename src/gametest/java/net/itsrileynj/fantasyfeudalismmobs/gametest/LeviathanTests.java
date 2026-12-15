package net.itsrileynj.fantasyfeudalismmobs.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.itsrileynj.fantasyfeudalismmobs.FantasyFeudalismMobs;
import net.itsrileynj.fantasyfeudalismmobs.FeudalConfig;
import net.itsrileynj.fantasyfeudalismmobs.Leviathan;
import net.itsrileynj.fantasyfeudalismmobs.Leviathans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder(FantasyFeudalismMobs.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeviathanTests {
    @GameTest(template = "test_empty")
    public static void leviathanStaysOffVanillaSpawnLists(GameTestHelper h) {
        var level = h.getLevel();
        var type = Leviathans.ENTITY.get();
        var pos = h.absolutePos(BlockPos.ZERO);
        var random = level.getRandom();
        h.assertFalse(SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, pos, random),
                "Natural Leviathan spawns must be rejected");
        h.assertFalse(SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.CHUNK_GENERATION, pos, random),
                "Chunk generation must not spawn Leviathans");
        var spawnerMob = type.create(level);
        EventHooks.finalizeMobSpawn(spawnerMob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWNER, null);
        h.assertTrue(spawnerMob.isSpawnCancelled(), "Spawner-based Leviathan creation must be rejected");
        h.assertTrue(SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.SPAWN_EGG, pos, random)
                        && SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.COMMAND, pos, random),
                "Spawn eggs and summon commands remain available");
        for (var biome : level.registryAccess().registryOrThrow(Registries.BIOME)) {
            h.assertFalse(biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                            .anyMatch(spawn -> spawn.type == type),
                    "Biome monster spawn lists must not include Leviathans");
        }
        h.succeed();
    }

    @GameTest(template = "test_empty")
    public static void leviathanCreativeEggPersistenceCanBeDisabled(GameTestHelper h) {
        var type = Leviathans.ENTITY.get();
        var level = h.getLevel();
        var egg = Leviathans.EGG.get().getDefaultInstance();
        var position = h.absolutePos(new BlockPos(8, 4, 8));
        var creative = h.makeMockPlayer(GameType.CREATIVE);
        var survival = h.makeMockPlayer(GameType.SURVIVAL);
        var config = FeudalConfig.CREATIVE_LEVIATHANS_PERSIST;
        h.assertTrue(config.getDefault(), "Creative persistence is enabled by default");
        boolean initial = config.get();
        try {
            config.set(true);
            var creativeSpawn = type.spawn(level, egg, creative, position, MobSpawnType.SPAWN_EGG, false, false);
            var ordinary = type.spawn(level, egg, survival, position.east(3), MobSpawnType.SPAWN_EGG, false, false);
            h.assertTrue(creativeSpawn != null && creativeSpawn.requiresCustomPersistence(),
                    "A creative spawn egg marks the Leviathan as persistent");
            h.assertTrue(ordinary != null && !ordinary.requiresCustomPersistence(),
                    "A survival spawn egg does not grant creative persistence");
            var restored = type.create(level);
            restored.load(creativeSpawn.saveWithoutId(new CompoundTag()));
            h.assertTrue(restored.requiresCustomPersistence(),
                    "Creative spawning is remembered when the entity is saved and loaded");
            config.set(false);
            h.assertFalse(restored.requiresCustomPersistence(),
                    "Disabling the setting removes creative despawn protection");
        } finally {
            config.set(initial);
        }
        h.succeed();
    }

    @GameTest(template = "test_empty", batch = "leviathan_world_spawns")
    public static void leviathanWorldSpawnsAreLimitedToOnePerDeepOceanBiome(GameTestHelper h) {
        var level = h.getLevel();
        var firstPos = new ChunkPos(h.absolutePos(new BlockPos(12, 4, 12)));
        var secondPos = new ChunkPos(firstPos.x + 1, firstPos.z);
        var otherBiomePos = new ChunkPos(firstPos.x + 3, firstPos.z);
        var shallowOceanPos = new ChunkPos(firstPos.x, firstPos.z + 1);
        var first = oceanTestChunk(level, firstPos, Biomes.DEEP_OCEAN);
        var second = oceanTestChunk(level, secondPos, Biomes.DEEP_OCEAN);
        var other = oceanTestChunk(level, otherBiomePos, Biomes.DEEP_COLD_OCEAN);
        var shallow = oceanTestChunk(level, shallowOceanPos, Biomes.OCEAN);

        NeoForge.EVENT_BUS.post(new ChunkEvent.Load(first, false));
        NeoForge.EVENT_BUS.post(new ChunkEvent.Load(shallow, true));
        h.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    h.assertTrue(inChunk(level, firstPos).isEmpty(), "Old ocean chunks do not spawn Leviathans");
                    h.assertTrue(inChunk(level, shallowOceanPos).isEmpty(), "Regular ocean biomes never spawn Leviathans");
                    NeoForge.EVENT_BUS.post(new ChunkEvent.Load(first, true));
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    var spawns = inChunk(level, firstPos);
                    h.assertTrue(spawns.size() == 1 && spawns.getFirst().isPersistenceRequired(),
                            "A newly generated deep ocean spawns one persistent Leviathan");
                    spawns.getFirst().discard();
                    NeoForge.EVENT_BUS.post(new ChunkEvent.Load(second, true));
                    NeoForge.EVENT_BUS.post(new ChunkEvent.Load(other, true));
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    h.assertTrue(inChunk(level, secondPos).isEmpty(), "Death or removal does not release a biome's spawn slot");
                    h.assertTrue(inChunk(level, otherBiomePos).size() == 1, "A distinct deep-ocean biome has its own spawn slot");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "leviathan_world_spawns")
    public static void enableWorldSpawns(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
    }

    @AfterBatch(batch = "leviathan_world_spawns")
    public static void disableWorldSpawns(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
    }

    private static LevelChunk oceanTestChunk(ServerLevel level, ChunkPos pos, ResourceKey<Biome> biomeKey) {
        var chunk = level.getChunk(pos.x, pos.z);
        var biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biomeKey);
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> biome, level.getChunkSource().randomState().sampler());
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = 90; y < 118; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 18);
                }
            }
        }
        return chunk;
    }

    private static List<Leviathan> inChunk(ServerLevel level, ChunkPos pos) {
        return level.getEntitiesOfClass(Leviathan.class, new AABB(pos.getMinBlockX(), 90, pos.getMinBlockZ(),
                pos.getMaxBlockX() + 1, 118, pos.getMaxBlockZ() + 1));
    }

    @GameTest(template = "test_empty", timeoutTicks = 100)
    public static void leviathanDivesWhenSpawnedAtWaterSurface(GameTestHelper h) {
        for (int x = 3; x <= 21; x++) for (int z = 3; z <= 21; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 7; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        var fish = h.spawn(Leviathans.ENTITY.get(), 12, 8, 12);
        Vec3 spawn = fish.position();
        h.succeedWhen(() -> {
            h.assertTrue(fish.isInWater() && fish.getY() < spawn.y - 2.15,
                    "A Leviathan spawned above the surface dives into the water");
            h.assertTrue(fish.position().subtract(spawn).horizontalDistance() > .5,
                    "The Leviathan resumes swimming after diving");
        });
    }

    @GameTest(template = "test_empty", timeoutTicks = 320)
    public static void leviathanDivesAwayFromShallows(GameTestHelper h) {
        for (int x = 4; x <= 27; x++) for (int z = 5; z <= 23; z++) {
            int floor = x >= 18 ? 22 : 1;
            for (int y = 1; y <= 26; y++) h.setBlock(x, y, z, y <= floor ? Blocks.STONE : Blocks.WATER);
        }
        var fish = h.spawn(Leviathans.ENTITY.get(), 15, 24, 14);
        fish.moveTo(fish.getX(), fish.getY(), fish.getZ(), -90F, 0F);
        double shoalEdge = h.absoluteVec(new Vec3(18, 0, 14)).x;
        double diveDepth = h.absoluteVec(new Vec3(15, 20, 14)).y;
        h.onEachTick(() -> h.assertTrue(fish.getX() < shoalEdge,
                "The Leviathan should avoid entering the shallow shelf ahead"));
        h.succeedWhen(() -> h.assertTrue(fish.getY() < diveDepth && fish.isInWater(),
                "The Leviathan should dive in the deeper water beside the shelf. Position " + fish.position()
                        + ", target depth " + diveDepth + ", movement " + fish.getDeltaMovement()));
    }

    @GameTest(template = "test_empty", timeoutTicks = 40)
    public static void leviathanTailCanBeHitBeyondItsCenter(GameTestHelper h) {
        var fish = h.spawn(Leviathans.ENTITY.get(), 19, 6, 19);
        fish.setNoAi(true);
        fish.setNoGravity(true);
        fish.moveTo(fish.getX(), fish.getY(), fish.getZ(), 0F, 0F);
        h.runAfterDelay(2, () -> {
            var tail = Arrays.stream(fish.getParts()).max(Comparator.comparingDouble(fish::distanceToSqr)).orElseThrow();
            Vec3 target = tail.getBoundingBox().getCenter();
            h.assertTrue(target.z < fish.getZ() - 8 && !fish.getBoundingBox().contains(target),
                    "The tail hitbox follows the fish's heading and extends beyond the center");
            h.assertTrue(h.getLevel().getEntityOrPart(tail.getId()) == tail,
                    "Tail hits can be resolved by the server");
            var arrow = new Arrow(EntityType.ARROW, h.getLevel());
            arrow.setPos(target.add(-2, 0, 0));
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(2.5, 0, 0);
            h.getLevel().addFreshEntity(arrow);
            h.succeedWhen(() -> h.assertTrue(fish.getHealth() < fish.getMaxHealth(),
                    "An arrow hitting the tail damages the Leviathan"));
        });
    }

    @GameTest(template = "test_empty", timeoutTicks = 300)
    public static void leviathanKillsDrownedInOneBiteAndStartsCooldown(GameTestHelper h) {
        for (int x = 1; x < 34; x++) for (int z = 1; z < 26; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 9; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        var fish = h.spawn(Leviathans.ENTITY.get(), 10, 4, 13);
        var first = h.spawn(EntityType.DROWNED, 20, 4, 13);
        var second = h.spawn(EntityType.DROWNED, 23, 4, 13);
        for (var drowned : List.of(first, second)) {
            drowned.setNoAi(true);
            drowned.setNoGravity(true);
            drowned.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60);
            drowned.setHealth(60);
        }
        h.succeedWhen(() -> {
            h.assertFalse(first.isAlive(), "The closest drowned dies from a single bite at full health");
            h.assertTrue(second.getHealth() == 60 && fish.getTarget() == null,
                    "The Leviathan leaves other drowned alone during its cooldown");
            long cooldown = fish.saveWithoutId(new CompoundTag()).getLong("NextDrownedBite")
                    - h.getLevel().getGameTime();
            h.assertTrue(cooldown >= 1199 && cooldown <= 1200, "The bite starts a saved one-minute cooldown");
        });
    }

    @GameTest(template = "test_empty", batch = "leviathan_hunt", timeoutTicks = 750)
    public static void leviathanHuntPausesLungesBitesAndStartsAgain(GameTestHelper h) {
        for (int x = 1; x < 39; x++) for (int z = 1; z < 39; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 8; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        Vec3 playerPos = h.absoluteVec(new Vec3(29.5, 4, 19.5));
        var player = spawnPrey(h, "LeviathanPrey", playerPos);
        var fish = h.spawn(Leviathans.ENTITY.get(), 10, 4, 19);
        h.assertTrue(fish.getHealth() == 240F && fish.getMaxHealth() == 240F,
                "The Leviathan spawns with 120 hearts");
        h.assertTrue(Math.abs(fish.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) - 16.8) < .001,
                "The Leviathan has 16.8 base bite damage");
        var seen = new HuntObservation();
        h.succeedWhen(() -> {
            if (fish.getTarget() == player) {
                seen.acquired = true;
                if (!seen.bit && seen.stareTicks == 0 && fish.huntPhase() == Leviathan.CIRCLE) seen.initialCircleTicks++;
            }
            if (fish.isFlaring() && fish.huntPhase() != Leviathan.STARE) seen.flaredOutsideStare = true;
            if (fish.huntPhase() == Leviathan.STARE) {
                if (seen.bit) seen.secondStare = true;
                else {
                    seen.stareTicks++;
                    if (fish.isFlaring()) seen.flareTicks++;
                    seen.flaredLastTick = fish.isFlaring();
                    var direction = player.position().subtract(fish.position()).multiply(1, 0, 1).normalize();
                    int pushTick = fish.pushOffTick();
                    double motion = fish.getDeltaMovement().length();
                    if (pushTick == 0) {
                        seen.maximumStareMotion = Math.max(seen.maximumStareMotion, motion);
                    } else {
                        if (pushTick == 1) seen.pushOffStart = fish.position();
                        if (motion > .01 && seen.firstThrustTick == 0) seen.firstThrustTick = pushTick;
                        if (seen.pushOffStart != null) {
                            seen.forwardPush = fish.position().subtract(seen.pushOffStart).dot(direction);
                        }
                    }
                    if (seen.stareTicks >= 6) seen.facing = Vec3.directionFromRotation(0, fish.getYRot()).dot(direction);
                }
            }
            if (fish.huntPhase() == Leviathan.LUNGE) {
                if (!seen.bit) {
                    seen.flaredBeforeLunge |= seen.flaredLastTick;
                    // Cross the original charge line while the fish is in motion.
                    player.teleportTo(playerPos.x, playerPos.y, player.getZ() + .18);
                    seen.preyStrafe = player.getZ() - playerPos.z;
                }
                seen.maximumLungeSpeed = Math.max(seen.maximumLungeSpeed, fish.getDeltaMovement().length());
            }
            if (fish.huntPhase() == Leviathan.SNAP) {
                if (!seen.bit) {
                    seen.bit = true;
                    seen.biteHeading = fish.getDeltaMovement().multiply(1, 0, 1).normalize();
                    seen.biteTarget = player.position();
                } else {
                    double advance = fish.position().subtract(seen.lastPosition).dot(seen.biteHeading);
                    if (seen.exitTicks++ < 5) seen.minimumExitAdvance = Math.min(seen.minimumExitAdvance, advance);
                    double clearance = fish.position().subtract(seen.biteTarget).dot(seen.biteHeading);
                    seen.biteClearance = Math.max(seen.biteClearance, clearance);
                }
            }
            if (seen.bit && !seen.secondStare && fish.huntPhase() == Leviathan.CIRCLE) seen.recoveryCircleTicks++;
            seen.lastPosition = fish.position();
            h.assertTrue(seen.acquired && seen.secondStare,
                    "The fish should find a submerged player, bite, then begin a second hunt. Phase "
                            + fish.huntPhase() + ", acquired " + seen.acquired + ", stare ticks " + seen.stareTicks
                            + ", bite " + seen.bit + ", fish " + fish.position() + " (water " + fish.isInWater()
                            + "), prey " + player.position() + " (water " + player.isInWater() + ")");
            h.assertTrue(seen.stareTicks >= 43 && seen.maximumStareMotion < .05 && seen.facing > .95,
                    "The fish pauses facing the player before the tail push-off");
            h.assertTrue(seen.firstThrustTick > 1 && seen.forwardPush > .25 && seen.forwardPush < .8,
                    "The tail starts moving before a small forward push during the windup");
            h.assertTrue(seen.maximumLungeSpeed > .95 && seen.preyStrafe > 2
                            && player.getHealth() > 0 && player.getHealth() < 12,
                    "The fish accelerates and bites a player strafing across its initial charge line");
            h.assertTrue(seen.exitTicks >= 5 && seen.minimumExitAdvance > .85 && seen.biteClearance > 2,
                    "The fish carries its speed through the bite and swims past the player");
            h.assertTrue(seen.initialCircleTicks >= 159 && seen.recoveryCircleTicks >= 260,
                    "The fish circles for eight seconds initially and thirteen seconds after biting");
            h.assertTrue(seen.flaredBeforeLunge && !seen.flaredOutsideStare && seen.flareTicks == 34,
                    "The fish flares for the final thirty-four ticks before it lunges");
        });
    }

    @GameTest(template = "test_empty", batch = "leviathan_surface_hunt", timeoutTicks = 500)
    public static void leviathanBitesPreyThatSurfacesDuringLunge(GameTestHelper h) {
        for (int x = 1; x < 50; x++) for (int z = 1; z < 43; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 8; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        Vec3 playerPos = h.absoluteVec(new Vec3(29.5, 6, 19.5));
        var player = spawnPrey(h, "SurfacePrey", playerPos);
        var fish = h.spawn(Leviathans.ENTITY.get(), 10, 5, 19);
        long[] retreatTick = {0};
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(fish.huntPhase() == Leviathan.STARE && fish.isFlaring(),
                        "The Leviathan starts its windup before the player swims away"))
                .thenExecute(() -> {
                    Vec3 away = player.position().subtract(fish.position()).multiply(1, 0, 1).normalize();
                    Vec3 retreat = fish.position().add(away.scale(30));
                    player.teleportTo(retreat.x, playerPos.y, retreat.z);
                    retreatTick[0] = h.getTick();
                })
                .thenWaitUntil(() -> h.assertTrue(fish.huntPhase() == Leviathan.LUNGE
                                && fish.getDeltaMovement().length() > .3,
                        "The Leviathan begins its lunge before the player surfaces"))
                .thenExecute(() -> {
                    h.assertTrue(h.getTick() - retreatTick[0] <= 44, "Retreating does not reset the original charge windup");
                    double surface = h.absoluteVec(new Vec3(0, 8.8, 0)).y;
                    player.teleportTo(player.getX(), surface, player.getZ());
                })
                .thenIdle(1)
                .thenWaitUntil(() -> {
                    h.assertTrue(h.getLevel().getFluidState(BlockPos.containing(player.position())).is(FluidTags.WATER)
                                    && !h.getLevel().getFluidState(BlockPos.containing(player.getEyePosition())).is(FluidTags.WATER),
                            "The player is treading water at the surface");
                    h.assertTrue(fish.getTarget() == player && player.getHealth() < player.getMaxHealth(),
                            "The Leviathan should finish its attack on the surface swimmer. Phase "
                                    + fish.huntPhase() + ", fish " + fish.position() + ", prey " + player.position());
                })
                .thenSucceed();
    }

    @GameTest(template = "test_empty", batch = "leviathan_boat_hunt", timeoutTicks = 500)
    public static void leviathanTurnsDuringChargeAndBreaksPreysBoat(GameTestHelper h) {
        for (int x = 1; x < 50; x++) for (int z = 1; z < 43; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 8; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        var level = h.getLevel();
        var player = spawnPrey(h, "BoatPrey", h.absoluteVec(new Vec3(29.5, 5, 19.5)));
        var fish = h.spawn(Leviathans.ENTITY.get(), 10, 5, 19);
        var boat = EntityType.BOAT.create(level);
        float[] initialHeading = {0};
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(fish.huntPhase() == Leviathan.LUNGE
                                && fish.getDeltaMovement().length() > .6,
                        "The Leviathan has already started charging"))
                .thenExecute(() -> {
                    initialHeading[0] = fish.getYRot();
                    Vec3 forward = Vec3.directionFromRotation(0F, initialHeading[0]);
                    Vec3 sideways = new Vec3(-forward.z, 0, forward.x).scale(6);
                    Vec3 mount = player.position().add(sideways);
                    double surface = h.absoluteVec(new Vec3(0, 8.95, 0)).y;
                    boat.moveTo(mount.x, surface, mount.z, 0F, 0F);
                    level.addFreshEntity(boat);
                    player.teleportTo(mount.x, surface, mount.z);
                    player.setHealth(12F);
                    h.assertTrue(player.startRiding(boat, true), "The prey mounts the boat during the charge");
                })
                .thenWaitUntil(() -> {
                    h.assertTrue(boat.isRemoved() && !player.isAlive(),
                            "The charge breaks the boat and deals a lethal bite to the rider");
                    h.assertTrue(Math.abs(Mth.wrapDegrees(fish.getYRot() - initialHeading[0])) >= 12,
                            "The Leviathan turns off its original line to catch the rider");
                })
                .thenSucceed();
    }

    @AfterBatch(batch = "leviathan_boat_hunt")
    public static void removeBoatPrey(ServerLevel level) {
        var players = level.getServer().getPlayerList();
        var player = players.getPlayerByName("BoatPrey");
        if (player != null) players.remove(player);
    }

    @GameTest(template = "test_empty", batch = "leviathan_follow_boat", timeoutTicks = 360)
    public static void leviathanFollowsSurfaceBoatAndDivesBeforeBiomeEdge(GameTestHelper h) {
        var level = h.getLevel();
        var origin = new ChunkPos(h.absolutePos(new BlockPos(12, 4, 12)));
        for (int x = -1; x <= 4; x++) for (int z = -1; z <= 1; z++) {
            oceanTestChunk(level, new ChunkPos(origin.x + x, origin.z + z), x < 4 ? Biomes.DEEP_OCEAN : Biomes.OCEAN);
        }
        double startX = origin.getMinBlockX() + 4.5;
        double z = origin.getMinBlockZ() + 8.5;
        var player = spawnPrey(h, "BoatFollowPrey", new Vec3(startX + 15, 117.75, z));
        var boat = new Boat(EntityType.BOAT, level) {
            @Override
            public boolean isControlledByLocalInstance() {
                return true;
            }
        };
        boat.moveTo(startX + 15, 117.75, z, 0F, 0F);
        boat.setNoGravity(true);
        level.addFreshEntity(boat);
        h.assertTrue(player.startRiding(boat, true), "The player boards a boat in deep ocean");
        var fish = Leviathans.ENTITY.get().create(level);
        fish.moveTo(startX, 106, z, -90F, 0F);
        level.addFreshEntity(fish);

        float[] followYaw = {0};
        long[] diveStart = {0};
        h.onEachTick(() -> boat.setPos(boat.getX(), 117.75, z));
        h.startSequence()
                .thenIdle(25)
                .thenExecute(() -> {
                    h.assertTrue(fish.getY() < 107, "A stationary boat does not draw the Leviathan to the surface");
                    h.onEachTick(() -> boat.setDeltaMovement(.20, 0, 0));
                })
                .thenWaitUntil(() -> h.assertTrue(fish.getY() > 107.30 && fish.getY() < 107.8 && fish.getX() > startX + 10
                                && boat.getX() - fish.getX() > 6 && boat.getX() - fish.getX() < 14,
                        "The Leviathan follows the moving boat just below the surface. Fish "
                                + fish.position() + ", boat " + boat.position()))
                .thenExecuteFor(55, () -> {
                    h.assertTrue(fish.getY() > 107.25 && fish.getY() < 107.8,
                            "The Leviathan holds its submerged following depth");
                    double highestPart = Arrays.stream(fish.getParts())
                            .mapToDouble(part -> part.getBoundingBox().maxY).max().orElseThrow();
                    h.assertTrue(highestPart < 117.88,
                            "The Leviathan's tail and fins remain underwater through a full stroke. Highest part: " + highestPart);
                })
                .thenExecute(() -> {
                    followYaw[0] = fish.getYRot();
                    boat.setPos(origin.getMinBlockX() + 58, 117.75, z);
                    h.assertTrue(boat.distanceToSqr(fish) < 44 * 44, "The boat is still within pursuit range");
                })
                .thenWaitUntil(() -> {
                    h.assertTrue(fish.getDeltaMovement().horizontalDistance() < .13
                                    && Math.abs(Mth.wrapDegrees(fish.getYRot() - followYaw[0])) < 4,
                            "The Leviathan brakes before turning");
                    h.assertTrue(level.getBiome(boat.blockPosition()).is(BiomeTags.IS_DEEP_OCEAN),
                            "It breaks off before the boat crosses the biome border");
                })
                .thenWaitUntil(() -> h.assertTrue(Math.abs(Mth.wrapDegrees(fish.getYRot() - followYaw[0])) > 45
                                && fish.getDeltaMovement().length() < .06,
                        "It turns before diving"))
                .thenWaitUntil(() -> h.assertTrue(fish.getDeltaMovement().y < -.02
                                && Math.abs(Mth.wrapDegrees(fish.getYRot() - followYaw[0])) > 160,
                        "It starts to descend once it faces away from the boat"))
                .thenExecute(() -> {
                    h.assertTrue(fish.getDeltaMovement().y > -.075, "The descent starts gently");
                    diveStart[0] = h.getTick();
                    h.onEachTick(() -> h.assertTrue(fish.getDeltaMovement().y >= -.18,
                            "The Leviathan stays within its slower descent speed"));
                })
                .thenWaitUntil(() -> h.assertTrue(fish.getY() <= 100.15
                                && fish.getDeltaMovement().y > -.04 && Math.abs(fish.getXRot()) <= 18,
                        "It levels out as it settles at patrol depth"))
                .thenExecute(() -> h.assertTrue(h.getTick() - diveStart[0] >= 40,
                        "The Leviathan takes more time to return to patrol depth"))
                .thenSucceed();
    }

    @AfterBatch(batch = "leviathan_follow_boat")
    public static void removeFollowingBoatPrey(ServerLevel level) {
        var players = level.getServer().getPlayerList();
        var player = players.getPlayerByName("BoatFollowPrey");
        if (player != null) players.remove(player);
    }

    private static ServerPlayer spawnPrey(GameTestHelper h, String name, Vec3 position) {
        var level = h.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.teleportTo(position.x, position.y, position.z);
        return player;
    }

    @AfterBatch(batch = "leviathan_surface_hunt")
    public static void removeSurfacePrey(ServerLevel level) {
        var players = level.getServer().getPlayerList();
        var player = players.getPlayerByName("SurfacePrey");
        if (player != null) players.remove(player);
    }

    @AfterBatch(batch = "leviathan_hunt")
    public static void removePlayer(ServerLevel level) {
        var players = level.getServer().getPlayerList();
        var player = players.getPlayerByName("LeviathanPrey");
        if (player != null) players.remove(player);
    }

    private static final class HuntObservation {
        boolean acquired;
        boolean bit;
        boolean secondStare;
        int stareTicks;
        int flareTicks;
        boolean flaredLastTick;
        boolean flaredBeforeLunge;
        boolean flaredOutsideStare;
        double facing;
        double maximumStareMotion;
        Vec3 pushOffStart;
        int firstThrustTick;
        double forwardPush;
        double maximumLungeSpeed;
        double preyStrafe;
        Vec3 biteHeading;
        Vec3 biteTarget;
        Vec3 lastPosition;
        int exitTicks;
        double minimumExitAdvance = Double.POSITIVE_INFINITY;
        double biteClearance;
        int initialCircleTicks;
        int recoveryCircleTicks;
    }
}
