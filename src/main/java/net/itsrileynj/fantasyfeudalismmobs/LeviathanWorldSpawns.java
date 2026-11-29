package net.itsrileynj.fantasyfeudalismmobs;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class LeviathanWorldSpawns extends SavedData {
    private static final int MIN_WATER_DEPTH = 24;
    private static final int SPAWN_DEPTH = 18;
    private static final Factory<LeviathanWorldSpawns> FACTORY =
            new Factory<>(LeviathanWorldSpawns::new, LeviathanWorldSpawns::load);
    private static final Map<ServerLevel, Set<ChunkPos>> NEW_OCEAN_CHUNKS = new WeakHashMap<>();

    private final Set<ResourceLocation> spawnedBiomes = new HashSet<>();

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)) return;
        var chunk = event.getChunk();
        for (var section : chunk.getSections()) {
            if (section.getBiomes().maybeHas(biome -> biome.is(BiomeTags.IS_DEEP_OCEAN))) {
                // The load event can run before the chunk is available at FULL status.
                NEW_OCEAN_CHUNKS.computeIfAbsent(level, ignored -> new LinkedHashSet<>()).add(chunk.getPos());
                return;
            }
        }
    }

    @SubscribeEvent
    public static void afterLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var pending = NEW_OCEAN_CHUNKS.remove(level);
        if (pending == null || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        var data = level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "ffm_leviathan_spawns");
        for (var pos : pending) {
            var chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null) data.populate(level, chunk);
        }
    }

    private void populate(ServerLevel level, LevelChunk chunk) {
        var pos = new BlockPos.MutableBlockPos();
        // Scan the centers of the 4x4 biome cells with room for the Leviathan's body.
        for (int z = 2; z < 16; z += 4) {
            for (int x = 2; x < 16; x += 4) {
                int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1;
                pos.set(chunk.getPos().getBlockX(x), surface - 1, chunk.getPos().getBlockZ(z));
                if (chunk.getBlockState(pos).is(BlockTags.ICE)) surface--;
                if (surface - MIN_WATER_DEPTH < level.getMinBuildHeight()) continue;
                int y = surface - SPAWN_DEPTH;
                pos.setY(y);
                var biome = level.getBiome(pos);
                var key = biome.unwrapKey().orElse(null);
                if (key == null || !biome.is(BiomeTags.IS_DEEP_OCEAN) || spawnedBiomes.contains(key.location())) continue;
                if (!level.getWorldBorder().isWithinBounds(pos) || !hasDeepWater(chunk, pos, surface)) continue;
                var leviathan = Leviathans.ENTITY.get().create(level);
                if (leviathan == null) return;
                leviathan.moveTo(pos.getX() + .5, y, pos.getZ() + .5, level.random.nextFloat() * 360F, 0F);
                if (!level.noCollision(leviathan)) continue;
                leviathan.setPersistenceRequired();
                if (level.addFreshEntity(leviathan)) {
                    spawnedBiomes.add(key.location());
                    setDirty();
                }
            }
        }
    }

    private static boolean hasDeepWater(LevelChunk chunk, BlockPos pos, int surface) {
        var cursor = pos.mutable();
        for (int y = surface - 1; y >= surface - MIN_WATER_DEPTH; y--) {
            if (!chunk.getFluidState(cursor.setY(y)).is(FluidTags.WATER)) return false;
        }
        return true;
    }

    private static LeviathanWorldSpawns load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new LeviathanWorldSpawns();
        for (Tag entry : tag.getList("SpawnedBiomes", Tag.TAG_STRING)) {
            var biome = ResourceLocation.tryParse(entry.getAsString());
            if (biome != null) data.spawnedBiomes.add(biome);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var biomes = new ListTag();
        spawnedBiomes.stream().sorted().forEach(biome -> biomes.add(StringTag.valueOf(biome.toString())));
        tag.put("SpawnedBiomes", biomes);
        return tag;
    }
}
