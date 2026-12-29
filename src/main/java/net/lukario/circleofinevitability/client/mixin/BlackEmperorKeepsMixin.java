package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLoopholes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A Black Emperor of Sequence 2 keeps their things when they die (WorldLaw.DEATH_TAKES). */
@Mixin(Player.class)
abstract class BlackEmperorKeepsMixin {
    @Redirect(method = {"dropEquipment", "getBaseExperienceReward"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private Object coi$blackEmperorKeeps(GameRules rules, GameRule<?> rule) {
        return WorldLoopholes.keeps((Player) (Object) this) ? Boolean.TRUE : rules.get(rule);
    }
}
