package net.itsrileynj.fantasyfeudalismmobs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class Leviathans {
    public static final String NAME = "leviathan";
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(FantasyFeudalismMobs.MOD_ID, NAME);
    public static final DeferredHolder<EntityType<?>, EntityType<Leviathan>> ENTITY = FantasyFeudalismMobs.ENTITIES.register(NAME,
            () -> EntityType.Builder.of(Leviathan::new, MobCategory.MONSTER).sized(1.65F, 2.25F)
                    .eyeHeight(1.42F).clientTrackingRange(10).updateInterval(1).build(ID.toString()));
    public static final DeferredItem<DeferredSpawnEggItem> EGG =
            FantasyFeudalismMobs.ITEMS.register("leviathan_spawn_egg",
                    () -> new DeferredSpawnEggItem(ENTITY, 0x233044, 0xA6A0AB, new Item.Properties()));

    public static final int SCREECH_RANGE = 128;
    public static final DeferredHolder<SoundEvent, SoundEvent> SCREECH = sound("screech", SCREECH_RANGE);
    public static final DeferredHolder<SoundEvent, SoundEvent> GROWL = sound("growl", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGE = sound("charge", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> BITE = sound("bite", 24);

    private Leviathans() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name, int range) {
        String path = "entity.leviathan." + name;
        return FantasyFeudalismMobs.SOUNDS.register(path, () -> SoundEvent.createFixedRangeEvent(
                ResourceLocation.fromNamespaceAndPath(FantasyFeudalismMobs.MOD_ID, path), range));
    }

    static void register(IEventBus bus) {
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), Leviathan.attributes().build()));
        bus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(ENTITY.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.OCEAN_FLOOR, (type, level, reason, pos, random) ->
                        level.getDifficulty() != Difficulty.PEACEFUL
                                && isManualSpawn(reason),
                RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener((FinalizeSpawnEvent event) -> {
            if (event.getEntity() instanceof Leviathan && !isManualSpawn(event.getSpawnType())) {
                event.setSpawnCancelled(true);
            }
        });
        NeoForge.EVENT_BUS.register(LeviathanWorldSpawns.class);
    }

    private static boolean isManualSpawn(MobSpawnType reason) {
        return reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND;
    }
}
