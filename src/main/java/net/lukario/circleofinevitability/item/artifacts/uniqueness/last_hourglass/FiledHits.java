package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.UseWard;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.BigHits;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * Pending Approval (part 5): a big hit (FILED_FLOOR and FILED_SHARE of your max health, as it was struck, before armour)
 * is held back whole and lands FILED_TICKS later with the same source and amount, or never, if you are
 * FILED_DODGE_BLOCKS from where it found you by then. Only that denies it: a dead attacker's blow still comes due, and
 * so does one filed before the hourglass was put away. Dormant, it waits half as long.
 *
 * Passed Down (unsealed): when it comes due, half of it lands on the sickest enemy near instead of you. Nobody sick
 * near, or something keeps it off them: all of it is yours. A boss loses a little at most and never dies of it.
 *
 * All the filing is combat/FiledDamage.over(player). It is opened by the first blow that comes and closes by itself soon
 * after the last, so nothing has to be cleaned up; whether a blow is filed is asked anew for each one. A filed hit that
 * lands is an ordinary blow: armour, wards, part 6's saves and HealthDrop all see it then, and never before.
 *
 * Not filed: small hits, whatever has no living attacker (falls, fire, poison, the void), disease, thorns, any
 * uniqueness's own price, and what a save's grace keeps off anyway. A Second Law player's own Pending Approval, cast at
 * the attacker, comes first: its rules are kinder.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FiledHits {
    private FiledHits() {}

    /** Ticks a filing stays open after the last blow: longer than any blow waits. */
    private static final int KEPT_OPEN = 200;

    private static final PlayerMap<FiledDamage> FILINGS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static boolean passing;

    /** The damage still waiting to land on them (as it was struck, before armour). */
    public static float pending(@Nullable Player player) {
        float sum = 0f;
        if (player != null) for (FiledDamage.Blow blow : FiledDamage.waiting(player)) sum += blow.amount();
        return sum;
    }

    /** True while Passed Down's half is landing on an enemy: it is credited to the holder, but it is no blow of theirs. */
    public static boolean isPassingDown() {
        return passing;
    }

    // =========================
    // Filing
    // =========================

    /** Whether this blow is one the hourglass holds back now. */
    static boolean isFiled(ServerPlayer player, DamageSource source, float amount) {
        if (LastHourglass.power(player) <= 0f || !(source.getEntity() instanceof LivingEntity by) || by == player) return false;
        if (!BigHits.is(player, amount, HourglassTuning.FILED_FLOOR, HourglassTuning.FILED_SHARE)) return false;
        if (Cases.isOfADisease(source) || source.is(DamageTypes.THORNS) || DeathSaves.inGrace(player)) return false;
        for (Uniqueness uniqueness : Uniqueness.all()) if (source.is(uniqueness.damageType())) return false;
        return true;
    }

    /** It files what comes at them from now on, for a while. Each blow that comes calls it. */
    static void open(ServerPlayer player) {
        float power = LastHourglass.power(player);
        if (power <= 0f) return;
        FiledDamage filing = FILINGS.get(player);
        if (filing == null || !filing.isOpen() || filing.victim() != player) {
            if (filing != null) filing.stop();
            filing = FiledDamage.over(player)
                    .when((source, amount) -> isFiled(player, source, amount))
                    .deniedIf(FiledHits::isDenied)
                    .onFiled(FiledHits::filed)
                    .onDenied(blow -> HourglassFx.filedDropped(player))
                    .onDue(blow -> HourglassFx.filedLands(player))
                    .lands(FiledHits::lands);
            FILINGS.put(player, filing);
        }
        filing.due(Math.round(HourglassTuning.FILED_TICKS * power)).lasts(KEPT_OPEN).start();
    }

    // HIGHEST: before FiledDamage itself (HIGH) looks for someone who files the blow
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onFiledHitsAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof LivingEntity) open(player);
    }

    private static void filed(FiledDamage.Blow blow) {
        if (!(blow.victim() instanceof ServerPlayer player)) return;
        HourglassFx.filed(player, blow.ticksLeft());
        if (!HourglassFoes.isFoe(player, blow.attacker())) return;
        HourglassFoes.fought(player);                                  // struck, though it has not landed
        HourglassEntropy.acted(blow.attacker());
    }

    /** FILED_DODGE_BLOCKS from where it found them, or in another world: nothing else counts. */
    static boolean isDenied(FiledDamage.Blow blow) {
        return blow.victim().level() != blow.level() || blow.moved() >= HourglassTuning.FILED_DODGE_BLOCKS;
    }

    // =========================
    // Passed Down
    // =========================

    /** What of it is left for the holder. */
    private static double lands(FiledDamage.Blow blow) {
        float amount = blow.amount();
        if (!(blow.victim() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || !LastHourglass.unsealed(player)) return amount;
        LivingEntity heir = sickest(player);
        if (heir == null) return amount;
        // of a blow that only partly gets through to them (Obsolete, a boss's) only that part is there to pass down
        WhatHit.Use use = WhatHit.by(blow.source(), player);
        float share = Math.max(.01f, use == null ? 1 : UseWard.through(player, use));
        return amount - passDown(player, sl, heir, amount * share) / share;
    }

    /**
     * The share of a blow of 'amount' that goes to 'heir' lands on it. A higher Sequence than the holder's takes less of
     * it. Returns how much of the blow the holder is rid of: 0 if it did not land.
     */
    static float passDown(ServerPlayer player, ServerLevel sl, LivingEntity heir, float amount) {
        float passed = amount * HourglassTuning.PASSED_DOWN_SHARE * LastHourglass.power(player)
                * (float) Math.min(1, SequenceGap.scale(SequenceGap.of(player, heir)));
        if (HourglassFoes.isBoss(heir)) {
            passed = Math.min(passed, Math.min(heir.getMaxHealth() * HourglassTuning.PASSED_DOWN_BOSS, heir.getHealth() - 1f));
            if (passed <= 0f) return 0f;
            heir.setHealth(heir.getHealth() - passed);                 // simply gone: nothing makes it more, so it can't kill
            sl.broadcastDamageEvent(heir, sl.damageSources().indirectMagic(player, player));
        } else {
            boolean before = passing;
            passing = true;
            try {
                heir.invulnerableTime = 0;
                if (passed <= 0f || !heir.hurtServer(sl, sl.damageSources().indirectMagic(player, player), passed)) return 0f;
            } finally {
                passing = before;
            }
        }
        HourglassFx.passedDown(player, heir);
        return passed;
    }

    /** The one near whom the disease has furthest: in Crisis before others, then the most Rot, then the nearest. Null: nobody is sick. */
    static @Nullable LivingEntity sickest(ServerPlayer player) {
        LivingEntity worst = null;
        float most = -1f;
        for (LivingEntity one : LivingSand.sick(player, HourglassTuning.PASSED_DOWN_RANGE)) {
            if (!HourglassFoes.isFoe(player, one) || one.isInvulnerable() || illness(one) <= most) continue;
            worst = one;
            most = illness(one);
        }
        return worst;
    }

    /** How ill it is: its worst case (2 in Crisis, 1 with symptoms), and its Rot between those. */
    private static float illness(LivingEntity one) {
        int stage = 0;
        for (Case c : Cases.of(one)) stage = Math.max(stage, c.power());
        return stage * (Rot.FULL + 1f) + Rot.of(one);
    }

    // =========================
    // Tooltip lines
    // =========================

    /** Pending Approval's line. */
    static final class PendingApprovalBoon implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Pending Approval: a big hit lands " + HourglassTuning.FILED_TICKS / 20 + " s late, and never if you have moved "
                    + Math.round(HourglassTuning.FILED_DODGE_BLOCKS) + " blocks from where it struck you.");
        }
    }

    /** Passed Down's line. */
    static final class PassedDownBoon implements UniquenessBoon {
        @Override
        public int minLevel() { return LastHourglass.UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Passed Down: half of a big hit that comes due lands on the sickest enemy near instead of you.");
        }
    }
}
