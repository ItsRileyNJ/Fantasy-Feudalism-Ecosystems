package net.itsrileynj.fantasyfeudalismmobs.mixin;

import java.util.function.Consumer;
import net.itsrileynj.fantasyfeudalismmobs.Leviathan;
import net.itsrileynj.fantasyfeudalismmobs.Leviathans;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityType.class)
abstract class LeviathanSpawnEggMixin {
    @Inject(method = "createDefaultStackConfig", at = @At("RETURN"), cancellable = true)
    private static void ffm$recordCreativeLeviathanSpawn(ServerLevel level, ItemStack stack, Player player,
                                                        CallbackInfoReturnable<Consumer<Entity>> result) {
        if (player != null && player.isCreative() && stack.is(Leviathans.EGG.get())) {
            result.setReturnValue(result.getReturnValue().andThen(entity -> {
                if (entity instanceof Leviathan leviathan) leviathan.markCreativeSpawn();
            }));
        }
    }
}
