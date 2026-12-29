package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Indictment (round 2 part B, the Accusation aspect; the Interrogator and the Judge of the Son of Chaos). An Accusation
 * carried to the end becomes a charge before everyone: when a foe reaches full guilt (Guilt.maxStacks(), 3) toward a
 * holder, it is indicted for INDICT_SECONDS (10 s, longer the bigger the Sequence gap; nothing for a target so far
 * above that it resists). While indicted:
 *
 *  - Everyone can see it: it glows.
 *  - It takes INDICT_VULNERABLE (20%) more damage from everything (Vulnerable, INDICT_VULNERABLE_MAX at most).
 *  - The crowd turns on it: up to INDICT_CROWD (2) other mobs within INDICT_CROWD_RANGE (10 blocks) of it, each that
 *    fails a roll of INDICT_CROWD_CHANCE (50%) x the gap's scale (holder to that mob), go after it for the time
 *    (Taunt). Friends of the holder and mobs bound to them by a deal are never stirred.
 *  - Cross-examination: the holder's hits on it may hold it in place to answer (CROSS_EXAM_CHANCE, 20%, x scale x
 *    power): no moving, attacking or casting for CROSS_EXAM_TICKS (1 s).
 *
 * The same foe can be indicted again INDICT_REST_SECONDS (30 s) after an indictment ends. Pays GRAY_PER_INDICTMENT.
 * Joined in ChaosMistWiring (Indictment.connect: a Guilt.onChange listener); the boon on the sphere gives the
 * tooltip line and the cross-examination (struck).
 *
 *   Indictment.indicted(e)    Indictment.ticksLeft(e)    Indictment.by(e)
 *   Indictment.indict(player, target)              // lays one now (no guilt needed): true when it took hold
 */
public final class Indictment implements UniquenessBoon {

    public static final Indictment BOON = new Indictment();

    private static final String TAG = "circle_of_inevitability_chaos_mist_indicted";   // {Until, By, Rest}
    private static final String UNTIL = "Until";
    private static final String BY = "By";
    private static final String REST = "Rest";

    private static boolean connected;

    private Indictment() {}

    @Override
    public Component describe() {
        return Component.literal("Indictment: a foe at full guilt is indicted for " + WhiteMistBoon.seconds(ChaosMistTuning.INDICT_SECONDS)
                + ": it glows, takes " + WhiteMistBoon.percent(ChaosMistTuning.INDICT_VULNERABLE)
                + " more damage, mobs near it turn on it, and your hits may hold it in place to answer. Higher Sequences shrug off more.");
    }

    /** Listens for full guilt. Safe to call more than once (ChaosMistWiring). */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;
        Guilt.onChange(Indictment::onGuilt);
    }

    private static void onGuilt(LivingEntity target, UUID accuser, int before, int after) {
        if (after < Guilt.maxStacks() || before >= after || !(target.level() instanceof ServerLevel sl)) return;
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(accuser);
        if (player == null || player.level() != sl || !MistOdds.holds(player)) return;
        if (Contracts.isBound(player, target)) return;              // (join) a deal partner, a caught swindler too, is not indicted
        indict(player, target);
    }

    // =========================
    // Asking
    // =========================

    public static boolean indicted(@Nullable LivingEntity e) {
        return ticksLeft(e) > 0;
    }

    public static int ticksLeft(@Nullable LivingEntity e) {
        if (e == null || !e.getPersistentData().contains(TAG)) return 0;
        long left = e.getPersistentData().getCompoundOrEmpty(TAG).getLongOr(UNTIL, 0L) - e.level().getGameTime();
        return left <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, left);
    }

    /** The holder who indicted it (null when it is not indicted). */
    public static @Nullable UUID by(@Nullable LivingEntity e) {
        if (!indicted(e)) return null;
        String id = e.getPersistentData().getCompoundOrEmpty(TAG).getStringOr(BY, "");
        try {
            return id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /** True when 'e' is indicted by this player. */
    public static boolean indictedBy(@Nullable LivingEntity e, @Nullable ServerPlayer player) {
        UUID who = by(e);
        return who != null && player != null && who.equals(player.getUUID());
    }

    /** True while 'e' may not be indicted again yet. */
    public static boolean resting(LivingEntity e) {
        return e.getPersistentData().getCompoundOrEmpty(TAG).getLongOr(REST, 0L) > e.level().getGameTime();
    }

    // =========================
    // The charge
    // =========================

    /** Indicts 'target' now (the rules above, no guilt needed). True when it took hold. */
    public static boolean indict(ServerPlayer player, LivingEntity target) {
        if (target == null || target == player || !target.isAlive() || !(target.level() instanceof ServerLevel sl)) return false;
        if (indicted(target) || resting(target) || Spells.isFriend(player, target)) return false;
        int ticks = MistOdds.ticks(ChaosMistTuning.INDICT_SECONDS, player, target);
        if (ticks <= 0) return false;
        long now = sl.getGameTime();
        CompoundTag tag = new CompoundTag();
        tag.putLong(UNTIL, now + ticks);
        tag.putString(BY, player.getUUID().toString());
        tag.putLong(REST, now + ticks + Math.max(0, ChaosMistTuning.INDICT_REST_SECONDS) * 20L);
        target.getPersistentData().put(TAG, tag);

        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
        float extra = (float) MistOdds.amount(ChaosMistTuning.INDICT_VULNERABLE, player, target);
        if (extra > 0) Vulnerable.add(target, extra, (float) ChaosMistTuning.INDICT_VULNERABLE_MAX, ticks);
        int stirred = stirCrowd(player, target, sl, ticks);
        ChaosAspectFx.indicted(target);
        player.sendOverlayMessage(Component.literal(target.getDisplayName().getString() + " stands indicted"
                + (stirred > 0 ? "; " + stirred + " turn on it" : "")));
        MistOdds.gray(player, ChaosMistTuning.GRAY_PER_INDICTMENT);
        return true;
    }

    /** Sets up to INDICT_CROWD mobs near the indicted on it. Returns how many. */
    static int stirCrowd(ServerPlayer player, LivingEntity target, ServerLevel sl, int ticks) {
        List<LivingEntity> near = new ArrayList<>(Spells.livingAround(player, sl, target.position(), ChaosMistTuning.INDICT_CROWD_RANGE));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(target)));
        int stirred = 0;
        for (LivingEntity e : near) {
            if (stirred >= Math.max(0, ChaosMistTuning.INDICT_CROWD)) break;
            if (e == target || e == player || !(e instanceof Mob) || Spells.isFriend(player, e) || Contracts.isBound(player, e)) continue;
            if (!MistOdds.roll(MistOdds.chance(ChaosMistTuning.INDICT_CROWD_CHANCE, player, e))) continue;
            if (Taunt.apply(e, target, ticks)) {
                stirred++;
                ChaosAspectFx.crowd(e, target);
            }
        }
        return stirred;
    }

    /** Cross-examination: the holder's hit on one they indicted may hold it in place. */
    @Override
    public void struck(Wielder w, LivingEntity victim) {
        ServerPlayer player = w.player();
        if (!indictedBy(victim, player) || !victim.isAlive()) return;
        if (!MistOdds.roll(MistOdds.chance(ChaosMistTuning.CROSS_EXAM_CHANCE, player, victim))) return;
        Root.apply(victim, Math.max(1, ChaosMistTuning.CROSS_EXAM_TICKS), RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES);
        ChaosAspectFx.crossExamined(victim);
    }

    /** Ends an indictment now (its glow and its vulnerability run out by themselves). It still rests before the next one. */
    public static void clear(LivingEntity e) {
        if (e == null || !e.getPersistentData().contains(TAG)) return;
        CompoundTag tag = e.getPersistentData().getCompoundOrEmpty(TAG);
        tag.remove(UNTIL);
        tag.remove(BY);
        e.getPersistentData().put(TAG, tag);
    }
}
