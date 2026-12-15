package net.itsrileynj.fantasyfeudalismmobs.gametest;

import java.util.EnumSet;
import java.util.List;
import net.itsrileynj.fantasyfeudalismmobs.Butterflies;
import net.itsrileynj.fantasyfeudalismmobs.Butterfly;
import net.itsrileynj.fantasyfeudalismmobs.FantasyFeudalismMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FantasyFeudalismMobs.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ButterflyTests {
    @GameTest(template = "test_empty")
    public static void butterfliesSpawnInFlowerBiomes(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.MEADOW, Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS)) {
            var spawns = biomes.getHolderOrThrow(key).value().getMobSettings().getMobs(MobCategory.AMBIENT).unwrap();
            h.assertTrue(spawns.stream().anyMatch(spawn -> spawn.type == Butterflies.ENTITY.get()
                            && spawn.minCount == 5 && spawn.maxCount == 5),
                    "Butterflies spawn in groups of five in " + key.location());
        }
        var butterfly = Butterflies.ENTITY.get().create(h.getLevel());
        h.assertTrue(butterfly.getMaxSpawnClusterSize() == 5, "The mob spawn cap allows all five butterflies");
        var desertSpawns = biomes.getHolderOrThrow(Biomes.DESERT).value()
                .getMobSettings().getMobs(MobCategory.AMBIENT).unwrap();
        h.assertFalse(desertSpawns.stream().anyMatch(spawn -> spawn.type == Butterflies.ENTITY.get()),
                "Butterflies do not spawn in deserts");
        h.succeed();
    }

    @GameTest(template = "test_empty")
    public static void butterflyVariantsSpawnAndPersist(GameTestHelper h) {
        var level = h.getLevel();
        var difficulty = level.getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO));
        var found = EnumSet.noneOf(Butterfly.Variant.class);

        for (int seed = 0; seed < 24; seed++) {
            var butterfly = Butterflies.ENTITY.get().create(level);
            butterfly.getRandom().setSeed(seed);
            butterfly.finalizeSpawn(level, difficulty, MobSpawnType.NATURAL, null);
            found.add(butterfly.variant());

            var saved = butterfly.saveWithoutId(new CompoundTag());
            var loaded = Butterflies.ENTITY.get().create(level);
            loaded.load(saved);
            h.assertTrue(loaded.variant() == butterfly.variant(), "Reloading preserves the wing color");

            saved.remove("Variant");
            loaded.load(saved);
            h.assertTrue(loaded.variant() == Butterfly.Variant.ORANGE, "Butterflies from older saves stay orange");
        }
        h.assertTrue(found.equals(EnumSet.allOf(Butterfly.Variant.class)), "All three colors can spawn naturally");
        h.succeed();
    }

    @GameTest(template = "test_empty", timeoutTicks = 100)
    public static void butterflyFliesAboveGround(GameTestHelper h) {
        for (int x = 2; x <= 18; x++) for (int z = 2; z <= 18; z++) {
            h.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
        }
        var butterfly = h.spawn(Butterflies.ENTITY.get(), 10, 2, 10);
        var origin = butterfly.position();
        h.succeedWhen(() -> h.assertTrue(butterfly.isFlying()
                        && butterfly.getY() > origin.y + .2
                        && butterfly.position().subtract(origin).horizontalDistanceSqr() > .25,
                "Butterflies lift off and flutter through the air. Started at " + origin
                        + ", now at " + butterfly.position() + ", velocity " + butterfly.getDeltaMovement()));
    }
}
