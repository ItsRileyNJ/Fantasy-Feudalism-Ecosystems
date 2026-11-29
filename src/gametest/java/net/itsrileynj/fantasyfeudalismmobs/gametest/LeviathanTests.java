package net.itsrileynj.fantasyfeudalismmobs.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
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
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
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

    @GameTest(template = "test_empty", batch = "leviathan_hunt", timeoutTicks = 380)
    public static void leviathanHuntPausesLungesBitesAndStartsAgain(GameTestHelper h) {
        for (int x = 1; x < 39; x++) for (int z = 1; z < 39; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 8; y++) h.setBlock(x, y, z, Blocks.WATER);
        }
        var level = h.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "LeviathanPrey"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        Vec3 playerPos = h.absoluteVec(new Vec3(29.5, 4, 19.5));
        player.teleportTo(playerPos.x, playerPos.y, playerPos.z);
        var fish = h.spawn(Leviathans.ENTITY.get(), 10, 4, 19);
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
            if (fish.huntPhase() == Leviathan.SNAP) seen.bit = true;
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
            h.assertTrue(seen.flaredBeforeLunge && !seen.flaredOutsideStare && seen.flareTicks == 34,
                    "The fish flares for the final thirty-four ticks before it lunges");
        });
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
    }
}
