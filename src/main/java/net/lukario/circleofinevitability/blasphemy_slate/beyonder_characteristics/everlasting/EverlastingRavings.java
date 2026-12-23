package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Ravings: how loud He is in whoever has listened too long, 0 to 100, from Sequence 5. The price of the higher keys, and a part of
 * their strength (Everlasting.raving: up to half again as much done to a mind).
 *
 * It rises with what they cast (add), falls by 1 every FALL ticks once they have cast nothing for CALM ticks, and a night in a bed
 * empties it. Saved, also through a relog; a death ends it. At 100, at the end of that tick, He speaks through them:
 *
 *   Sequence 5, 4   everyone within BURST_RANGE who hears it, friends too, is hurt and hears Him; they cannot act for 3 seconds, lose a
 *                   quarter of their health and gain corruption. Back to 40.
 *   Sequence 3      only enemies are hurt, and it costs nothing. Back to 40.
 *   Sequence 2, 1   the next ability cannot be resisted and does half again as much. Back to 0.
 *   Sequence 0      they are the Ravings: always 100, and no burst.
 *
 * Shown as a counter by the hotbar, a whisper from LOUD on and red script at the edge of the screen from RED on. Beyonder mobs of this
 * Pathway have it too.
 */
final class EverlastingRavings implements EverlastingPart {

    static final int MOST = 100;
    /** Cast nothing for this long and it falls by 1 every FALL ticks. */
    private static final int CALM = 100, FALL = 40;
    /** From here whispers, from there red script (EverlastingFx.ravingsLoud every WHISPER ticks). */
    private static final int LOUD = 60, RED = 85, WHISPER = 40;

    /** What He does when He speaks through them, and what is left of it after that. */
    static final double BURST_RANGE = 16;
    static final float BURST_DAMAGE = 12, BURST_RESONANCE = 30;
    static final int BURST_STUN = 60, BURST_CORRUPTION = 5, AFTER_BURST = 40;
    static final float BURST_HEALTH = 0.25f, LAST_HEART = 2;

    /** Sequence 2 and 1: the next ability does this much more, also what of it lands within WINDOW ticks after the cast. */
    static final float IRRESISTIBLE = 1.5f;
    private static final int WINDOW = 40;

    private static final String TAG = "everlasting_ravings", HUD = "everlasting_ravings";
    private static final int RGB = EverlastingFx.LILAC & 0xFFFFFF, RED_RGB = 0xE0484F;

    /** When they cast last (game time). */
    private static final Map<UUID, Long> CAST = PlayerMap.untilLogout();
    /** What the counter of each player shows. */
    private static final Map<UUID, Integer> SHOWN = PlayerMap.untilLogout();
    /** Whose next ability cannot be resisted: 0 while it waits, then the game time it is over. */
    private static final Map<UUID, Long> ARMED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who is at 100 and bursts at the end of this tick, and the mobs it has to fall in. */
    private static final Map<UUID, LivingEntity> FULL = new HashMap<>(), MOBS = new HashMap<>();
    private static final List<Consumer<LivingEntity>> BURSTS = new ArrayList<>();

    // =========================
    // The meter
    // =========================

    /** 0 to 100; always 100 at Sequence 0, always 0 before Sequence 5. */
    static int of(LivingEntity who) {
        if (!Everlasting.isEverlasting(who, Everlasting.SECRET_TRANSMITTER)) return 0;
        return Everlasting.isEverlasting(who, Everlasting.EVERLASTING) ? MOST : Math.clamp(kept(who).getIntOr(TAG, 0), 0, MOST);
    }

    /** More of it (or less). At 100 He speaks through them. */
    static void add(LivingEntity who, int amount) {
        if (amount == 0 || who.level().isClientSide() || !who.isAlive()) return;
        if (!Everlasting.isEverlasting(who, Everlasting.SECRET_TRANSMITTER) || Everlasting.isEverlasting(who, Everlasting.EVERLASTING)) return;
        set(who, of(who) + amount);
        if (amount > 0) CAST.put(who.getUUID(), who.level().getGameTime());
        if (of(who) >= MOST) FULL.put(who.getUUID(), who);
    }

    private static void set(LivingEntity who, int value) {
        int now = Math.clamp(value, 0, MOST);
        if (who instanceof Player player) {
            CompoundTag kept = kept(player);
            kept.putInt(TAG, now);
            player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        } else {
            who.getPersistentData().putInt(TAG, now);
            if (now > 0) MOBS.put(who.getUUID(), who);
            else MOBS.remove(who.getUUID());
        }
        if (who instanceof ServerPlayer player) show(player);
    }

    /** Where it is saved: for a player the part that also survives the way out of the End. */
    private static CompoundTag kept(LivingEntity who) {
        return who instanceof Player ? who.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG) : who.getPersistentData();
    }

    /** An ability of this Pathway was cast: the meter does not fall for a while. */
    static void casts(ServerPlayer player) {
        long now = player.level().getGameTime();
        CAST.put(player.getUUID(), now);
        ARMED.computeIfPresent(player.getUUID(), (id, until) -> until == 0 ? now + WINDOW : until);
    }

    /** Told each time He speaks through someone (whoever Listens to Him stops). */
    static void onBurst(Consumer<LivingEntity> listener) { BURSTS.add(listener); }

    // =========================
    // He speaks through them
    // =========================

    private static void burst(LivingEntity who, ServerLevel sl) {
        int sequence = Everlasting.sequenceOf(who);
        if (sequence <= Everlasting.ATTENDANT) {
            set(who, 0);
            ARMED.put(who.getUUID(), 0L);
            EverlastingFx.irresistible(sl, who);
        } else {
            set(who, AFTER_BURST);
            boolean harmsFriends = sequence > Everlasting.MESSENGER;
            EverlastingFx.ravingsBurst(sl, who, BURST_RANGE, harmsFriends);
            List<LivingEntity> hearing = new ArrayList<>(Voice.enemiesHearing(who, sl, BURST_RANGE));
            if (harmsFriends) hearing.addAll(Voice.alliesHearing(who, sl, BURST_RANGE));
            for (LivingEntity one : new HashSet<>(hearing)) {
                Everlasting.resound(who, one, BURST_RESONANCE);
                Spells.strike(who, one, BURST_DAMAGE * Everlasting.growth(who, Everlasting.SECRET_TRANSMITTER));
            }
            if (harmsFriends) {
                Root.apply(who, BURST_STUN, RootRestriction.EVERYTHING);
                if (who.getHealth() > LAST_HEART) who.setHealth(Math.max(LAST_HEART, who.getHealth() * (1 - BURST_HEALTH)));
                SoulCore.setCorruption(who, SoulCore.getCorruption(who) + BURST_CORRUPTION);
            }
        }
        for (Consumer<LivingEntity> listener : BURSTS) listener.accept(who);
    }

    /**
     * What they do now cannot be resisted (Sequence 2 and 1, after 100): true all through the next ability they cast and for WINDOW
     * ticks after it, so what flies or lasts a moment counts too, and gone then. A mob's first question begins the window.
     */
    static boolean irresistible(LivingEntity who) {
        Long until = ARMED.get(who.getUUID());
        if (until == null) return false;
        long now = who.level().getGameTime();
        if (until == 0) {
            if (who instanceof Player player) return !CastContext.id(player).isEmpty();
            ARMED.put(who.getUUID(), now + WINDOW);
            return true;
        }
        if (now < until) return true;
        ARMED.remove(who.getUUID());
        return false;
    }

    /** Half again as much from an ability that cannot be resisted. */
    @Override public void hurt(LivingHurtEvent event) {
        if (ARMED.isEmpty() || !Spells.isSpellHit(event.getEntity())) return;
        if (event.getSource().getEntity() instanceof LivingEntity caster && irresistible(caster)) event.setAmount(event.getAmount() * IRRESISTIBLE);
    }

    // =========================
    // Every tick and every second
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        int now = of(player);
        if (now == 0 || Everlasting.isEverlasting(player, Everlasting.EVERLASTING)) {
            show(player);
            return;
        }
        if (player.isSleepingLongEnough()) set(player, 0);
        else if (player.tickCount % FALL == 0 && isCalm(player)) set(player, now - 1);
        show(player);
        if (now >= LOUD && player.tickCount % WHISPER == 0) EverlastingFx.ravingsLoud(player, now);
    }

    @Override public void serverTick(long time) {
        if (!FULL.isEmpty()) {
            List<LivingEntity> full = List.copyOf(FULL.values());
            FULL.clear();
            for (LivingEntity who : full) if (who.isAlive() && who.level() instanceof ServerLevel sl && of(who) >= MOST) burst(who, sl);
        }
        if (MOBS.isEmpty() || time % FALL != 0) return;
        for (LivingEntity mob : List.copyOf(MOBS.values())) {
            if (mob.isRemoved() || !mob.isAlive()) MOBS.remove(mob.getUUID());
            else if (isCalm(mob)) set(mob, kept(mob).getIntOr(TAG, 0) - 1);
        }
    }

    private static boolean isCalm(LivingEntity who) {
        return who.level().getGameTime() - CAST.getOrDefault(who.getUUID(), 0L) >= CALM;
    }

    /** "Ravings 34/100", red from RED on; nothing at 0 and nothing for the Ravings themselves. Sent only when it changes. */
    private static void show(ServerPlayer player) {
        int now = Everlasting.isEverlasting(player, Everlasting.EVERLASTING) ? 0 : of(player);
        if (now == SHOWN.getOrDefault(player.getUUID(), 0)) return;
        SHOWN.put(player.getUUID(), now);
        if (now > 0) HudCounter.show(player, HUD, EverlastingFx.SMALL + "ravings", "Ravings", now, MOST, now >= RED ? RED_RGB : RGB);
        else HudCounter.hide(player, HUD);
    }

    // =========================
    // Coming and going
    // =========================

    /** A death ends it. */
    @Override public void died(LivingDeathEvent event) {
        LivingEntity who = event.getEntity();
        if (kept(who).getIntOr(TAG, 0) > 0) set(who, 0);
        if (!(who instanceof Player)) CAST.remove(who.getUUID());
    }

    /** The number itself stays; the counter is drawn anew. */
    @Override public void clearState(Player player) {
        ARMED.remove(player.getUUID());
        FULL.remove(player.getUUID());
        SHOWN.remove(player.getUUID());
        HudCounter.hide(player, HUD);
    }

    @Override public void leaves(ServerPlayer player) {
        FULL.remove(player.getUUID());
    }

    @Override public void stops() {
        FULL.clear();
        MOBS.clear();
        CAST.clear();
        ARMED.clear();
        SHOWN.clear();
    }
}
