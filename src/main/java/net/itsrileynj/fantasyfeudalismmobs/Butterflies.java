package net.itsrileynj.fantasyfeudalismmobs;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Butterflies {
    static final int GROUP_SIZE = 5;

    public static final DeferredHolder<EntityType<?>, EntityType<Butterfly>> ENTITY =
            FantasyFeudalismMobs.ENTITIES.register("butterfly", () -> EntityType.Builder
                    .of(Butterfly::new, MobCategory.AMBIENT).sized(.28F, .16F).eyeHeight(.10F)
                    .clientTrackingRange(6).build(FantasyFeudalismMobs.MOD_ID + ":butterfly"));
    public static final DeferredItem<DeferredSpawnEggItem> EGG = FantasyFeudalismMobs.ITEMS.register(
            "butterfly_spawn_egg", () -> new DeferredSpawnEggItem(ENTITY, 0x30251D, 0xF39B30, new Item.Properties()));

    private static final ResourceLocation SUNFLOWER_PATCH = ResourceLocation.withDefaultNamespace("patch_sunflower");
    private static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, FantasyFeudalismMobs.MOD_ID);
    private static final DeferredHolder<MapCodec<? extends BiomeModifier>, MapCodec<Spawns>> SPAWN_MODIFIER =
            BIOME_MODIFIERS.register("butterfly_spawns", () -> RecordCodecBuilder.mapCodec(instance ->
                    instance.group(Biome.LIST_CODEC.fieldOf("biomes").forGetter(Spawns::biomes))
                            .apply(instance, Spawns::new)));

    private Butterflies() {}

    public static void register(IEventBus bus) {
        BIOME_MODIFIERS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), Butterfly.attributes().build()));
        bus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(ENTITY.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> (reason != MobSpawnType.NATURAL
                        && reason != MobSpawnType.CHUNK_GENERATION) || (level.getRawBrightness(pos, 0) > 8
                        && level.getFluidState(pos).isEmpty() && level.getFluidState(pos.below()).isEmpty()
                        && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()),
                RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    public record Spawns(HolderSet<Biome> biomes) implements BiomeModifier {
        @Override
        public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            // Look at the vegetation after other biome modifiers have added or removed features.
            if (phase != Phase.MODIFY) return;
            boolean growsSunflowers = builder.getGenerationSettings().getFeatures(GenerationStep.Decoration.VEGETAL_DECORATION)
                    .stream().anyMatch(feature -> feature.unwrapKey().map(key -> key.location().equals(SUNFLOWER_PATCH)).orElse(false)
                            || feature.value().feature().unwrapKey().map(key -> key.location().equals(SUNFLOWER_PATCH)).orElse(false));
            if (biomes.contains(biome) || growsSunflowers) {
                builder.getMobSpawnSettings().addSpawn(MobCategory.AMBIENT,
                        new MobSpawnSettings.SpawnerData(ENTITY.get(), 10, GROUP_SIZE, GROUP_SIZE));
            }
        }

        @Override
        public MapCodec<? extends BiomeModifier> codec() {
            return SPAWN_MODIFIER.get();
        }
    }
}
