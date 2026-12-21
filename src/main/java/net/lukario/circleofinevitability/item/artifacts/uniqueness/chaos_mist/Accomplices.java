package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Accomplices (round 2 part B, the Accusation aspect). Guilt does not die with the guilty. When a foe dies guilty toward
 * a holder within ACCOMPLICE_HOLDER_RANGE (24 blocks), its guilt passes on: up to ACCOMPLICE_COUNT (2) other enemies of
 * that holder within ACCOMPLICE_RADIUS (8 blocks) of it, the ones fighting the holder first, then the nearest, each
 * rolling ACCOMPLICE_CHANCE (60%) x the Sequence gap's scale x power, are named its accomplices: they take its stacks
 * less ACCOMPLICE_STACK_LOSS (1), at least 1. A stack that brings one to full guilt indicts it (Indictment). Pays
 * GRAY_PER_ACCOMPLICE for each one named.
 *
 *   Accomplices.pass(player, dead, stacks, at)    // passes it now; returns how many were named
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Accomplices implements UniquenessBoon {

    public static final Accomplices BOON = new Accomplices();

    private Accomplices() {}

    @Override
    public Component describe() {
        return Component.literal("Accomplices: when a guilty foe dies, its guilt passes to up to " + ChaosMistTuning.ACCOMPLICE_COUNT
                + " enemies near it (" + WhiteMistBoon.percent(ChaosMistTuning.ACCOMPLICE_CHANCE) + " each, less for higher Sequences).");
    }

    /** Names accomplices of 'dead' (it had 'stacks' toward 'player'). Returns how many. */
    public static int pass(ServerPlayer player, LivingEntity dead, int stacks, Vec3 at) {
        if (stacks <= 0 || !(player.level() instanceof ServerLevel sl)) return 0;
        int give = Math.max(1, stacks - Math.max(0, ChaosMistTuning.ACCOMPLICE_STACK_LOSS));
        double r = ChaosMistTuning.ACCOMPLICE_RADIUS;
        List<LivingEntity> near = new ArrayList<>(Spells.livingAround(player, sl, at, r));
        near.removeIf(e -> e == dead || e == player || !e.isAlive() || Spells.isFriend(player, e)
                || Contracts.isBound(player, e) || !ChaosMistKeys.Hooks.isEnemy.test(player, e));
        near.sort(Comparator.<LivingEntity>comparingInt(e -> e instanceof Mob m && m.getTarget() == player ? 0 : 1)
                .thenComparingDouble(e -> e.distanceToSqr(at)));
        int named = 0;
        for (LivingEntity e : near) {
            if (named >= Math.max(0, ChaosMistTuning.ACCOMPLICE_COUNT)) break;
            if (!MistOdds.roll(MistOdds.chance(ChaosMistTuning.ACCOMPLICE_CHANCE, player, e))) continue;
            int before = Guilt.stacks(e, player);
            if (Guilt.mark(e, player, give) <= before) continue;
            named++;
            ChaosAspectFx.accomplice(sl, at, e);
            ChaosMistFx.accused(e, Guilt.stacks(e, player));
            MistOdds.gray(player, ChaosMistTuning.GRAY_PER_ACCOMPLICE);
        }
        return named;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onChaosMistAccomplices(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl) || dead instanceof ServerPlayer || !Guilt.isGuilty(dead)) return;
        double r2 = ChaosMistTuning.ACCOMPLICE_HOLDER_RANGE * ChaosMistTuning.ACCOMPLICE_HOLDER_RANGE;
        Vec3 at = dead.position().add(0, dead.getBbHeight() * .5, 0);
        for (UUID id : Guilt.accusers(dead)) {
            ServerPlayer player = sl.getServer().getPlayerList().getPlayer(id);
            if (player == null || player.level() != sl || player.distanceToSqr(dead) > r2 || !MistOdds.holds(player)) continue;
            pass(player, dead, Guilt.stacks(dead, id), at);
        }
    }
}
