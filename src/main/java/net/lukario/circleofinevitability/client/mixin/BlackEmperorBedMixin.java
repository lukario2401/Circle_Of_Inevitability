package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLoopholes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** No monster near the bed keeps a Black Emperor awake (WorldLaw.BEDTIME), and who has kept their things finds them again (DEATH_TAKES). */
@Mixin(ServerPlayer.class)
abstract class BlackEmperorBedMixin {
    @Redirect(method = "startSleepInBed", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"))
    private boolean coi$blackEmperorSleeps(List<?> monsters) {
        return monsters.isEmpty() || WorldLoopholes.finds((ServerPlayer) (Object) this, WorldLaw.BEDTIME);
    }

    @Redirect(method = "restoreFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private Object coi$blackEmperorKept(GameRules rules, GameRule<?> rule, ServerPlayer oldPlayer, boolean restoreAll) {
        return WorldLoopholes.kept(oldPlayer) ? Boolean.TRUE : rules.get(rule);
    }
}
