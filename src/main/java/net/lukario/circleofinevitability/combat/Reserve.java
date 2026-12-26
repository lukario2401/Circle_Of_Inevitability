package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Reserve: a second pool next to spirituality, for any Pathway: life, blood, faith, heat, hunger. It has a cap that can depend on
 * the Sequence, a counter by the hotbar, and says what happens when it is empty. Made once, in a static field:
 *
 *   static final Reserve BLOOD = Reserve.of("my_pathway_blood")
 *           .cap(who -> isMine(who) ? 60 : 0)                     // 0: this one has no such pool, and sees no counter
 *           .counter("Blood", 0x8E1B2B, "my_pathway/blood")       // word, colour, picture (textures/gui/, "" for none)
 *           .pictures("my_pathway/blood_full", "my_pathway/blood_low", 0.2)     // at the cap, and at a fifth of it or less
 *           .restsAt(0.5, 60)                                     // out of a fight it falls to half of the cap within a minute
 *           .perSecond((who) -> inFight(who) ? -1 : 0)            // what comes or goes by itself, every second
 *           .bloodPays(3, 4)                                      // empty: 1 health for every 3 missing, never the last 4 health
 *           .register();
 *
 *   BLOOD.give(player, 12.5f);     BLOOD.amount(player)     BLOOD.cap(player)     BLOOD.share(player)
 *   String why = BLOOD.lacks(player, 20);                         // "" when it can be paid: for AbilityWheel.needs(...)
 *   if (BLOOD.pay(player, 20)) ...                                // all of it, or nothing (false)
 *   float had = BLOOD.drain(player, 5);                           // whatever there is, up to 5; never blood
 *   Reserve.inFight(player)                                       // a blow between them and a foe in the last 8 seconds
 *
 * Without bloodPays an empty pool simply refuses. It lasts through logging out; death empties it (keepsThroughDeath() if not).
 * Players in creative mode pay nothing. A mob can have one too when cap(...) gives it one, but nothing ticks for it.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Reserve {

    /** How long a blow given or taken counts as a fight. */
    public static final int FIGHT_TICKS = 160;

    private static final String TAG = "circle_of_inevitability_reserve";
    private static final Map<String, Reserve> ALL = new LinkedHashMap<>();
    private static final Map<UUID, Long> LAST_BLOW = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private final String id;
    private ToIntFunction<LivingEntity> cap = who -> 0;
    private ToDoubleFunction<LivingEntity> perSecond = who -> 0;
    private String label = "", picture = "", pictureFull = "", pictureLow = "";
    private int rgb = 0xFFFFFF;
    private ToDoubleFunction<LivingEntity> rest = who -> 1;
    private double low = 0.2, restSeconds = 60;
    private float worth, leaves;
    private boolean pastDeath;
    private BiConsumer<LivingEntity, Float> onBlood = (who, health) -> {};
    /** What stands on each player's screen now. */
    private final Map<UUID, String> shown = PlayerMap.untilLogout();

    private Reserve(String id) { this.id = id; }

    // =========================
    // Making one
    // =========================

    /** 'id' is its name in the save data and of its counter: start it with your Pathway. */
    public static Reserve of(String id) { return new Reserve(id); }

    /** What it holds at most, asked every time: usually by the Sequence. 0: none. */
    public Reserve cap(ToIntFunction<LivingEntity> cap) { this.cap = cap; return this; }

    /** The counter left of the hotbar. 'picture' is under textures/gui/, without .png. */
    public Reserve counter(String label, int rgb, String picture) {
        this.label = label;
        this.rgb = rgb;
        this.picture = pictureFull = pictureLow = picture;
        return this;
    }

    /** Another picture while it is full, and while it holds no more than 'low' (0.2: a fifth) of its cap. */
    public Reserve pictures(String full, String empty, double low) {
        pictureFull = full;
        pictureLow = empty;
        this.low = low;
        return this;
    }

    /** Out of a fight it falls to this share of its cap, in so many seconds from full. */
    public Reserve restsAt(double share, double seconds) { return restsAt(who -> share, seconds); }

    /** The same with a share that depends on who it is, asked every second. 1: it never falls. */
    public Reserve restsAt(ToDoubleFunction<LivingEntity> share, double seconds) {
        rest = share;
        restSeconds = Math.max(1, seconds);
        return this;
    }

    /** What comes (or with a minus goes) by itself every second. */
    public Reserve perSecond(ToDoubleFunction<LivingEntity> rule) { perSecond = rule; return this; }

    /** What it lacks is paid in health: 1 for every 'worth' that are missing, and never so that less than 'leaves' health is left. */
    public Reserve bloodPays(float worth, float leaves) {
        this.worth = worth;
        this.leaves = leaves;
        return this;
    }

    /** When health was taken: (who, how much), for a look. */
    public Reserve onBlood(BiConsumer<LivingEntity, Float> action) { onBlood = action; return this; }

    /** Death does not empty it. */
    public Reserve keepsThroughDeath() { pastDeath = true; return this; }

    /** From now on it ticks and is shown. */
    public Reserve register() {
        if (ALL.put(id, this) != null) CircleOfInevitability.LOGGER.warn("Two Reserves are called {}", id);
        return this;
    }

    // =========================
    // Using it
    // =========================

    public int cap(LivingEntity who) { return Math.max(0, cap.applyAsInt(who)); }

    public float amount(LivingEntity who) {
        if (!who.getPersistentData().contains(TAG)) return 0;
        return Mth.clamp(who.getPersistentData().getCompoundOrEmpty(TAG).getFloatOr(id, 0), 0, cap(who));
    }

    /** 0 (empty) to 1 (full). 0 for whoever has none. */
    public float share(LivingEntity who) {
        int cap = cap(who);
        return cap == 0 ? 0 : amount(who) / cap;
    }

    /** Never over the cap. Nothing for whoever has no such pool. */
    public void give(LivingEntity who, float amount) {
        if (amount > 0) set(who, amount(who) + amount);
    }

    public void set(LivingEntity who, float amount) {
        int cap = cap(who);
        if (cap == 0 || who.level().isClientSide()) return;
        CompoundTag all = who.getPersistentData().getCompoundOrEmpty(TAG);
        all.putFloat(id, Mth.clamp(amount, 0, cap));
        who.getPersistentData().put(TAG, all);
        show(who);
    }

    /** Takes up to so much out of the pool and says how much that was. Health is never touched. */
    public float drain(LivingEntity who, float amount) {
        float taken = Math.min(amount, amount(who));
        if (taken <= 0) return 0;
        set(who, amount(who) - taken);
        return taken;
    }

    /** How much health it would cost them to pay that now. */
    public float bloodFor(LivingEntity who, float price) {
        float missing = price - amount(who);
        return missing <= 0 || worth <= 0 ? 0 : missing / worth;
    }

    /** Why they cannot pay that, or "" when they can. */
    public String lacks(LivingEntity who, float price) {
        if (price <= 0 || isFree(who) || amount(who) >= price) return "";
        if (worth <= 0) return "Not enough " + label + ".";
        return who.getHealth() - bloodFor(who, price) >= leaves ? "" : "Not enough " + label + ", and not enough blood.";
    }

    /** Pays the whole price, out of the pool first and then in blood if it takes any. False, and nothing is taken: they cannot. */
    public boolean pay(LivingEntity who, float price) {
        if (price <= 0 || isFree(who)) return true;
        if (!lacks(who, price).isEmpty()) return false;
        float blood = bloodFor(who, price);
        drain(who, price);
        if (blood > 0) {
            who.setHealth(who.getHealth() - blood);
            onBlood.accept(who, blood);
        }
        return true;
    }

    private static boolean isFree(LivingEntity who) {
        return who instanceof Player player && player.getAbilities().instabuild;
    }

    // =========================
    // A fight
    // =========================

    /** A blow between them and a foe in the last FIGHT_TICKS. For a mob: it has a target, or was struck a moment ago. */
    public static boolean inFight(LivingEntity who) {
        if (who instanceof Mob mob) return mob.getTarget() != null || mob.getLastHurtByMob() != null;
        Long at = LAST_BLOW.get(who.getUUID());
        return at != null && who.level().getGameTime() - at <= FIGHT_TICKS;
    }

    /** It counts as a fight of theirs, though the blow was not (their servant struck). */
    public static void fights(LivingEntity who) {
        if (who instanceof ServerPlayer) LAST_BLOW.put(who.getUUID(), who.level().getGameTime());
    }

    private static void fights(LivingEntity one, LivingEntity other) {
        if (one instanceof ServerPlayer player && Spells.isFoe(player, other) && !Spells.isFriend(player, other)) fights(player);
    }

    // =========================
    // By itself
    // =========================

    /** One second of it: what comes and goes, and out of a fight it falls to where it rests. Players get it every second; call it for a mob, or in a test. */
    public void second(LivingEntity who) {
        int cap = cap(who);
        if (cap > 0 && who.isAlive()) {
            float before = amount(who), now = before + (float) perSecond.applyAsDouble(who);
            float still = (float) (cap * rest.applyAsDouble(who));
            if (still < cap && now > still && !inFight(who)) now = Math.max(still, now - (float) ((cap - still) / restSeconds));
            if (now != before) set(who, now);
        }
        show(who);
    }

    private void show(LivingEntity who) {
        if (!(who instanceof ServerPlayer player) || label.isEmpty()) return;
        int cap = cap(who), value = Mth.floor(amount(who) + 1.0E-3f);
        String now = cap == 0 ? "" : value + "/" + cap, before = shown.getOrDefault(who.getUUID(), "");
        if (now.equals(before)) return;
        shown.put(who.getUUID(), now);
        if (cap == 0) HudCounter.hide(player, id);
        else HudCounter.show(player, id, value >= cap ? pictureFull : value <= cap * low ? pictureLow : picture, label, value, cap, rgb);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onReservePlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        for (Reserve one : ALL.values()) one.second(player);
    }

    @SubscribeEvent
    public static void onReserveHurt(LivingHurtEvent event) {
        LivingEntity struck = event.getEntity();
        if (ALL.isEmpty() || struck.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity by) || by == struck) return;
        fights(struck, by);
        fights(by, struck);
    }

    /** A new body: out of the End it has what the old one had, after a death only what outlasts one. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onReserveClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData().getCompoundOrEmpty(TAG), kept = new CompoundTag();
        for (Reserve one : ALL.values()) {
            if (old.contains(one.id) && (one.pastDeath || !event.isWasDeath())) kept.putFloat(one.id, old.getFloatOr(one.id, 0));
            one.shown.remove(event.getEntity().getUUID());
        }
        event.getEntity().getPersistentData().put(TAG, kept);
    }
}
