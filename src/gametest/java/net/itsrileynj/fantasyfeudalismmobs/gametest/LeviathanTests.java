package net.itsrileynj.fantasyfeudalismmobs.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Arrays;
import java.util.Comparator;
import java.util.UUID;
import net.itsrileynj.fantasyfeudalismmobs.FantasyFeudalismMobs;
import net.itsrileynj.fantasyfeudalismmobs.Leviathan;
import net.itsrileynj.fantasyfeudalismmobs.Leviathans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@GameTestHolder(FantasyFeudalismMobs.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeviathanTests {
    @GameTest(template = "test_empty")
    public static void leviathanRequiresManualSpawning(GameTestHelper h) {
        var level = h.getLevel();
        var type = Leviathans.ENTITY.get();
        var pos = h.absolutePos(BlockPos.ZERO);
        var random = level.getRandom();
        h.assertFalse(SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, pos, random),
                "Natural Leviathan spawns must be rejected");
        h.assertFalse(SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.CHUNK_GENERATION, pos, random),
                "Chunk generation must not spawn Leviathans");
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

    @GameTest(template = "test_empty", batch = "leviathan_hunt", timeoutTicks = 520)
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
            if (fish.getTarget() == player) seen.acquired = true;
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
            h.assertTrue(seen.recoveryCircleTicks >= 180,
                    "The fish circles for at least nine seconds before starting the next windup");
            h.assertTrue(seen.flaredBeforeLunge && !seen.flaredOutsideStare && seen.flareTicks == 34,
                    "The fish flares for the final thirty-four ticks before it lunges");
        });
    }

    @GameTest(template = "test_empty", batch = "leviathan_surface_hunt", timeoutTicks = 400)
    public static void leviathanBitesPreyThatSurfacesDuringLunge(GameTestHelper h) {
        for (int x = 1; x < 39; x++) for (int z = 1; z < 39; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 8; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        Vec3 playerPos = h.absoluteVec(new Vec3(29.5, 6, 19.5));
        Vec3 surface = h.absoluteVec(new Vec3(29.5, 8.8, 19.5));
        var player = spawnPrey(h, "SurfacePrey", playerPos);
        var fish = h.spawn(Leviathans.ENTITY.get(), 10, 5, 19);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(fish.huntPhase() == Leviathan.LUNGE
                                && fish.getDeltaMovement().length() > .3,
                        "The Leviathan begins its lunge before the player surfaces"))
                .thenExecute(() -> player.teleportTo(surface.x, surface.y, surface.z))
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
        int recoveryCircleTicks;
    }
}
