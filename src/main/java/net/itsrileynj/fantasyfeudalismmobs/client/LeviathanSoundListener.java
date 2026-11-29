package net.itsrileynj.fantasyfeudalismmobs.client;

import java.util.List;
import net.itsrileynj.fantasyfeudalismmobs.FantasyFeudalismMobs;
import net.itsrileynj.fantasyfeudalismmobs.Leviathans;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForgeMod;

@EventBusSubscriber(modid = FantasyFeudalismMobs.MOD_ID, value = Dist.CLIENT)
final class LeviathanSoundListener {
    private static final List<ResourceLocation> SOUNDS = List.of(
            Leviathans.SCREECH.getId(), Leviathans.GROWL.getId(), Leviathans.CHARGE.getId(), Leviathans.BITE.getId());
    private static boolean wasUnderwater;

    @SubscribeEvent
    public static void playSound(PlaySoundEvent event) {
        if (SOUNDS.contains(event.getOriginalSound().getLocation()) && !underwater(Minecraft.getInstance())) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void afterClientTick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean underwater = underwater(client);
        if (wasUnderwater && !underwater) {
            for (var sound : SOUNDS) client.getSoundManager().stop(sound, null);
        }
        wasUnderwater = underwater;
    }

    private static boolean underwater(Minecraft client) {
        return client.player != null && client.player.isEyeInFluidType(NeoForgeMod.WATER_TYPE.value());
    }
}
