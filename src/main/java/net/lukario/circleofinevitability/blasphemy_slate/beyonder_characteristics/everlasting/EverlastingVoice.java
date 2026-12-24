package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Key 7, what a voice does when nothing is left of the mouth:
 *
 *   The True Name       a name nobody should hear, said to one enemy. How much of it is left afterwards stands in share(...)
 *   Listen to Him       nothing costs spirituality for a while, everything costs Ravings
 *   Voice of the Heart  heard by every enemy that thinks, wherever it is
 *   Think of Me         a list of everyone their voice sits in: step out of its heart, or speak from its mouth
 *
 * The True Name and the Voice of the Heart take any creature as the speaker. A cast that is paid from a menu of its own (and not by the
 * wheel) calls owes(player, cost) after paying, so that whoever Listens to Him pays with Ravings there too.
 */
final class EverlastingVoice implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int NAME_COST = 22000, LISTEN_COST = 1000, HEART_COST = 38000, THINK_COST = 30000;

    // The True Name
    static final double NAME_RANGE = 32;
    /** How much further away it may be when the name is finished. */
    private static final double NAME_SLACK = 8;
    static final int NAME_TICKS = 30, NAME_RAVINGS = 30;
    static final String NAMING = "everlasting_true_name";
    /** What it costs them, of their maximum health. 1: the end. */
    static final float NAME_ENDS = 1, NAME_MOST = 0.60f, NAME_ANGEL = 0.20f, NAME_BOSS = 0.10f;
    /** Mobs up to this Sequence lose control, mobs up to the next one nearly do. */
    private static final int BREAKS_TO = 5, BENDS_TO = 3;
    static final int NAME_RAVES = 80, NAME_STUNS = 40;
    private static final float RAVING_MISSES = 0.4f;
    private static final double RAVES_AT = 12;
    static final double ECHO_RANGE = 4;
    static final float ECHO = 0.25f, ECHO_MOST = 60;

    // Listen to Him
    static final int LISTEN_TICKS = 900, RAVING_FOR = 1500, RAVINGS_LEAST = 2;
    static final float LISTENING = 1.25f;

    // Voice of the Heart
    static final int HEART_TICKS = 400, HEART_BEAT = 20;
    static final double HEART_RANGE = 128;
    static final float HEART_RESONANCE = 8, HEART_SHARE = 0.02f, HEART_PLAYER = 0.01f, HEART_BOSS = 0.004f, HEART_FAILS = 0.30f;
    /** The voice drowns their own thoughts for this long at a time. */
    private static final int DROWNED = 20;

    // Think of Me
    private static final double BEHIND = 1.2, ROOM = 5;
    private static final int SOFT_LANDING = 100;

    private static final String LISTEN_TIMER = "everlasting_listen_to_him", HEART_TIMER = "everlasting_voice_of_the_heart";
    private static final int SAID = EverlastingFx.VOICE & 0xFFFFFF, LILAC = EverlastingFx.LILAC & 0xFFFFFF;
    /** Nobody can read it, and that is for the best. */
    private static final String[] NAMES = {"\u2588\u2588 \u2588\u2588\u2588\u2588\u2588 \u2588\u2588\u2588", "\u2588\u2588\u2588\u2588 \u2588 \u2588\u2588\u2588\u2588\u2588\u2588", "\u2588 \u2588\u2588\u2588 \u2588\u2588 \u2588\u2588\u2588\u2588"};

    // =========================
    // State
    // =========================

    /** Who Listens to Him, and who is the voice in every heart, until when (game time). */
    private static final Map<UUID, Long> LISTENERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final Map<UUID, Long> HEARTS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who hears such a voice, until when. */
    private static final Map<UUID, Long> HEARS = new HashMap<>();
    /** A cast of the wheels as its price is asked: once to see if there is enough, a second time when it is paid. */
    private record Priced(String cast, long at, int times) {}
    private static final Map<UUID, Priced> PRICED = PlayerMap.untilLogout();
    /** Whom each player has picked from the list. */
    private static final Map<UUID, Resonance.Heard> THOUGHT = PlayerMap.untilLogout();

    private static final AbilityMenu WAYS = AbilityMenu.create("everlasting_think_of_me").title("It thinks of you").iconSize(40).ring(56)
            .option(EverlastingFx.WHEEL + "think_of_me", "Step out", 0, 0, EverlastingVoice::stepOut)
            .description(player -> "Step out of its heart: you stand behind it, wherever it is.")
            .option(EverlastingFx.WHEEL + "mouthpiece", "Speak", 0, 0, EverlastingVoice::speakFrom)
            .description(player -> "All you say and sing sounds from its mouth too.");

    @Override public void setUp() {
        Spells.addCostScale(player -> {
            if (!isListening(player)) return 1f;
            asksPrice(player);
            return 0f;
        });
        Casts.addListener((caster, sl, cast) -> {
            Priced priced = PRICED.remove(caster.getUUID());
            if (priced != null && priced.times > 1 && cast.entry() != null && priced.cast.endsWith("/" + cast.entry().key())) owes(caster, cast.entry().cost());
        });
        EverlastingRavings.onBurst(who -> {
            if (isListening(who)) stopListening(who, "He has said what He had to say.");
        });
        Root.addHold((one, restriction) -> restriction == RootRestriction.ABILITIES && !HEARS.isEmpty() && one instanceof LivingEntity living && isDrowned(living));
    }

    // =========================
    // The True Name
    // =========================

    static AbilityWheel.Result theTrueName(ServerPlayer player, ServerLevel sl) {
        if (EverlastingBodies.isInBlock(player)) return Everlasting.refuse(player, "Not from in here. The stone would hear it first.");
        LivingEntity target = Spells.aimEnemy(player, sl, Voice.reach(player, NAME_RANGE));
        if (target == null) return Everlasting.refuse(player, "Look at an enemy.");
        if (!Voice.hears(target, player, NAME_RANGE)) return Everlasting.refuse(player, "It does not hear you.");
        if (share(target) <= 0) return Everlasting.refuse(player, "It has known that name for a long time.");
        if (!gathers(player, sl, target, NAME_TICKS, 0)) return Everlasting.refuse(player, "You are in the middle of saying something.");
        EverlastingRavings.add(player, NAME_RAVINGS);
        return AbilityWheel.Result.DONE;
    }

    /**
     * The mouth opens, and so many ticks later the name is said, if the target still hears it then. Silence breaks it off, and so does one blow
     * for this share of the speaker's health (0: none does). False: it is saying something else.
     */
    static boolean gathers(LivingEntity caster, ServerLevel sl, LivingEntity target, int ticks, float heavyBlow) {
        Performance name = Performance.of(caster, NAMING).finale(ticks).onFinale(() -> {
            if (target.isAlive() && target.level() == sl && Voice.hears(target, caster, NAME_RANGE + NAME_SLACK)) name(caster, sl, target);
            else Spells.tell(caster, Component.literal("There is nobody left to hear it."));
        }).onEnd(end -> {
            if (end == Performance.End.BROKEN) Spells.tell(caster, Component.literal("The name dies on your lips."));
        });
        if (heavyBlow > 0) name.heavyBlow(heavyBlow);
        if (!name.start()) return false;
        EverlastingFxHighest.trueNameGathers(sl, caster, target, ticks);
        return true;
    }

    /** The name is said, now. What the target lost by it. */
    static float name(LivingEntity caster, ServerLevel sl, LivingEntity target) {
        float share = share(target);
        SpokenWords.say(caster, EverlastingOratory.pick(caster, NAMES), SAID, 40, 1.8f);
        if (share <= 0) return 0;
        boolean dies = share >= NAME_ENDS;
        EverlastingFxHighest.trueName(sl, caster, target, dies);
        Vec3 at = target.position();
        List<LivingEntity> near = Spells.enemiesAround(caster, sl, at, ECHO_RANGE);
        float before = target.getHealth();
        if (dies) Spells.execute(caster, target);
        else Spells.strikeTrue(caster, target, target.getMaxHealth() * share);
        float lost = before - Math.max(0, target.getHealth());
        if (target.isAlive() && share == NAME_MOST) reels(caster, sl, target);
        for (LivingEntity one : near) {
            if (one == target || !one.isAlive() || share(one) <= 0) continue;
            EverlastingFxHighest.trueNameEcho(sl, one);
            Spells.strike(caster, one, Math.min(ECHO_MOST, lost * ECHO));
        }
        return lost;
    }

    /** How much of its health the name takes from this one: 0 for whoever serves Him, 1 for whoever ends by it. */
    static float share(LivingEntity target) {
        if (Everlasting.isEverlasting(target, Everlasting.MESSENGER)) return 0;
        int sequence = SequenceGap.sequenceOf(target);
        if (Spells.isNaturalBoss(target)) return NAME_BOSS;
        if (target instanceof Player || Beyonders.isBeyonder(target)) {
            if (sequence < BENDS_TO) return NAME_ANGEL;
            return target instanceof Player || sequence < BREAKS_TO ? NAME_MOST : NAME_ENDS;
        }
        return Spells.isBoss(target) ? NAME_BOSS : NAME_ENDS;
    }

    /** Whoever nearly broke by it: a player stands stunned, a mob raves at whatever is near. */
    private static void reels(LivingEntity caster, ServerLevel sl, LivingEntity target) {
        if (!(target instanceof Mob mob)) {
            Root.apply(target, NAME_STUNS, RootRestriction.EVERYTHING);
            return;
        }
        Falter.apply(mob, NAMING, RAVING_MISSES, NAME_RAVES);
        Spells.keepEffect(mob, MobEffects.NAUSEA, 0, NAME_RAVES);
        List<LivingEntity> near = Spells.livingAround(mob, sl, mob.position(), RAVES_AT);
        near.removeIf(one -> one == caster || !mob.hasLineOfSight(one) || Spells.isFriend(caster, one));
        LivingEntity nearest = Spells.nearest(near, mob);
        if (nearest != null) Taunt.apply(mob, nearest, NAME_RAVES);
        else mob.setTarget(null);
    }

    // =========================
    // Listen to Him
    // =========================

    /** Paid here and not by the wheel: from the next moment on nothing costs them anything. */
    static AbilityWheel.Result listenToHim(ServerPlayer player, ServerLevel sl) {
        if (isListening(player)) return Everlasting.refuse(player, "You are listening already. That is all it takes.");
        if (!Spells.paySpirituality(player, LISTEN_COST)) return AbilityWheel.Result.REFUSED;
        EverlastingRavings.casts(player);
        listen(player, sl);
        return AbilityWheel.Result.FREE;
    }

    static void listen(ServerPlayer player, ServerLevel sl) {
        LISTENERS.put(player.getUUID(), sl.getGameTime() + LISTEN_TICKS);
        HudTimer.show(player, LISTEN_TIMER, "He speaks", LISTEN_TICKS, LILAC);
        EverlastingFxHighest.listens(sl, player, LISTEN_TICKS);
        EverlastingOratory.over(player, "You listen. He gives, and He keeps count.");
    }

    static boolean isListening(Entity who) {
        Long until = LISTENERS.isEmpty() ? null : LISTENERS.get(who.getUUID());
        return until != null && who.level().getGameTime() < until;
    }

    /** 1, or 1.25 while this one Listens to Him. */
    static float listening(Entity who) {
        return isListening(who) ? LISTENING : 1f;
    }

    private static void stopListening(LivingEntity who, String why) {
        LISTENERS.remove(who.getUUID());
        if (!(who instanceof ServerPlayer player)) return;
        HudTimer.hide(player, LISTEN_TIMER);
        if (!why.isEmpty()) EverlastingOratory.over(player, why);
    }

    /** They have cast something that would have cost this much. While they Listen to Him it is Ravings they pay with. */
    static void owes(ServerPlayer player, int cost) {
        if (cost > 0 && isListening(player)) EverlastingRavings.add(player, ravingsFor(cost));
    }

    static int ravingsFor(int cost) {
        return Math.max(RAVINGS_LEAST, cost / RAVING_FOR);
    }

    /** The wheel asks what a cast costs before it, and once more when it takes it. A cast that asked only once was free, or a menu. */
    private static void asksPrice(Player player) {
        String cast = CastContext.id(player);
        if (!cast.startsWith("wheel/everlasting_")) return;
        long now = player.level().getGameTime();
        PRICED.merge(player.getUUID(), new Priced(cast, now, 1),
                (old, first) -> old.at == now && old.cast.equals(cast) ? new Priced(cast, now, old.times + 1) : first);
    }

    // =========================
    // Voice of the Heart
    // =========================

    static AbilityWheel.Result voiceOfTheHeart(ServerPlayer player, ServerLevel sl) {
        if (isInEveryHeart(player)) return Everlasting.refuse(player, "They all hear you already.");
        speakInHearts(player, sl, HEART_TICKS);
        HudTimer.show(player, HEART_TIMER, "In every heart", HEART_TICKS, SAID);
        return AbilityWheel.Result.DONE;
    }

    static boolean isInEveryHeart(LivingEntity who) {
        Long until = HEARTS.get(who.getUUID());
        return until != null && who.level().getGameTime() < until;
    }

    /** For so many ticks everyone hears this one within. */
    static void speakInHearts(LivingEntity caster, ServerLevel sl, int ticks) {
        long until = sl.getGameTime() + ticks;
        HEARTS.put(caster.getUUID(), until);
        SpokenWords.say(caster, "Listen.", SAID, 40, 1.6f);
        EverlastingFxHighest.voiceOfTheHeart(sl, caster, ticks);
        Later.repeat(sl, HEART_BEAT, ticks, tick -> {
            if (!caster.isAlive() || caster.isRemoved() || caster.level() != sl || HEARTS.getOrDefault(caster.getUUID(), 0L) != until) return false;
            heartbeat(caster, sl);
            return true;
        }, () -> {
            long now = sl.getGameTime();
            if (HEARTS.remove(caster.getUUID(), until) && caster instanceof ServerPlayer player) HudTimer.hide(player, HEART_TIMER);     // or they went to another world
            HEARTS.values().removeIf(over -> over <= now);
            HEARS.values().removeIf(over -> over <= now);
        });
    }

    /** One second of it. Whoever heard it. */
    static List<LivingEntity> heartbeat(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> hearing = inWhoseHeart(caster, sl);
        Resonance.addAll(caster, hearing, HEART_RESONANCE);
        long until = sl.getGameTime() + HEART_BEAT + 5;
        for (LivingEntity one : hearing) {
            HEARS.put(one.getUUID(), until);
            EverlastingFxHighest.inTheHeart(sl, one);
            Spells.strikeTrue(caster, one, one.getMaxHealth() * wear(one));
        }
        return hearing;
    }

    /** Every enemy that thinks, near or far. A sheep that never did anything is left in peace, unless their voice sits in it. */
    static List<LivingEntity> inWhoseHeart(LivingEntity caster, ServerLevel sl) {
        Set<LivingEntity> hearing = new LinkedHashSet<>(Voice.enemiesHearingWithin(caster, sl, HEART_RANGE));
        if (caster instanceof Player player) hearing.removeIf(one -> !Spells.isFoe(player, one));
        for (LivingEntity one : Resonance.listeners(caster, sl)) if (Resonance.of(caster, one) > 0 && Spells.isEnemy(caster, one)) hearing.add(one);
        hearing.removeIf(Voice::thinksNothing);
        return new ArrayList<>(hearing);
    }

    private static float wear(LivingEntity one) {
        return one instanceof Player ? HEART_PLAYER : Spells.isBoss(one) ? HEART_BOSS : HEART_SHARE;
    }

    /** For this second it does not hear its own thoughts, so no power comes to it. What it is in the middle of goes on. */
    static boolean isDrowned(LivingEntity one) {
        Long until = HEARS.get(one.getUUID());
        long now = one.level().getGameTime();
        if (until == null || now >= until || Performance.of(one) != null || Song.of(one) != null) return false;
        return new Random(one.getUUID().getLeastSignificantBits() * 31 + now / DROWNED * 104729).nextFloat() < HEART_FAILS;
    }

    // =========================
    // Think of Me
    // =========================

    static AbilityWheel.Result thinkOfMe(ServerPlayer player, ServerLevel sl) {
        List<Resonance.Heard> all = Resonance.heard(player).stream().filter(one -> one.value() > 0).toList();
        if (all.isEmpty()) return Everlasting.refuse(player, "Nobody thinks of you. Speak to them first.");
        AbilityList list = AbilityList.create("everlasting_who_thinks_of_me").title("Who thinks of you").hint("Pick one: step out of its heart, or speak from its mouth");
        for (Resonance.Heard one : all) list.row(EverlastingFx.WHEEL + "think_of_me", one.name(), where(player, one));
        list.onPick((who, picks) -> {
            if (picks.isEmpty()) return;
            THOUGHT.put(who.getUUID(), all.get(picks.getFirst()));
            WAYS.open(who);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** "Moved (63), 120 blocks away" or "Moved (63), the_nether". */
    static String where(ServerPlayer player, Resonance.Heard one) {
        String depth = Resonance.Stage.at(one.value()).title + " (" + Math.round(one.value()) + "), ";
        return one.level() == player.level().dimension() ? depth + Math.round(one.lastSeen().distanceTo(player.position())) + " blocks away"
                : depth + one.level().identifier().getPath();
    }

    /** They come out behind whoever they picked; if nobody is near it, where it was last. False, and nothing is paid, when that cannot be. */
    static boolean stepOut(ServerPlayer player, ServerLevel sl) {
        Resonance.Heard one = THOUGHT.remove(player.getUUID());
        if (one == null || !player.isAlive()) return false;
        if (!Teleport.canGo(player)) return no(player, "Something holds you where you are.");
        LivingEntity host = Resonance.find(sl, one.id());
        ServerLevel there = host != null && host.level() instanceof ServerLevel its ? its : sl.getServer().getLevel(one.level());
        if (there == null || host == null && Resonance.heard(player).stream().noneMatch(now -> now.id().equals(one.id()))) return no(player, "It does not think of you any more.");
        Vec3 from = host == null ? one.lastSeen() : host.getBoundingBox().getCenter();
        Vec3 behind = host == null ? from : host.position().subtract(Spells.flatLook(host).scale(BEHIND + host.getBbWidth() / 2));
        Vec3 spot = SafeSpots.landing(player, there, behind, ROOM, false);
        if (spot == null) return no(player, "There is no room for you beside it.");
        if (!Spells.paySpirituality(player, THINK_COST)) return false;
        paid(player);
        EverlastingBodies.leave(player);
        if (!Teleport.of(player).fallGuard(SOFT_LANDING).goTo(there, spot)) return false;
        Spells.faceNow(player, from);
        EverlastingFxHighest.outOfTheHeart(there, from, player, host == null ? player : host);
        SpokenWords.say(player, "You were thinking of me.", SAID);
        return true;
    }

    /** It lends them its mouth, from afar. */
    static boolean speakFrom(ServerPlayer player, ServerLevel sl) {
        Resonance.Heard one = THOUGHT.remove(player.getUUID());
        if (one == null || !player.isAlive()) return false;
        LivingEntity host = Resonance.find(sl, one.id());
        if (host == null || !host.isAlive()) return no(player, "Nobody is near it who would hear.");
        if (Voice.speakerThrough(host) != null && !Voice.isMouthpiece(host, player)) return no(player, "It speaks for somebody else.");
        if (!Spells.paySpirituality(player, THINK_COST)) return false;
        paid(player);
        return EverlastingOratory.lend(player, host);
    }

    private static void paid(ServerPlayer player) {
        EverlastingRavings.casts(player);
        owes(player, THINK_COST);
    }

    private static boolean no(ServerPlayer player, String why) {
        Everlasting.refuse(player, why);
        return false;
    }

    /** Chosen without the list (tests). */
    static void thinkOf(ServerPlayer player, Resonance.@Nullable Heard one) {
        if (one == null) THOUGHT.remove(player.getUUID());
        else THOUGHT.put(player.getUUID(), one);
    }

    // =========================
    // Coming and going
    // =========================

    @Override public void clearState(Player player) {
        stopListening((LivingEntity) player, "");
        HEARTS.remove(player.getUUID());
        PRICED.remove(player.getUUID());
        THOUGHT.remove(player.getUUID());
        if (player instanceof ServerPlayer one) HudTimer.hide(one, HEART_TIMER);
    }

    @Override public void stops() {
        LISTENERS.clear();
        HEARTS.clear();
        HEARS.clear();
        PRICED.clear();
        THOUGHT.clear();
    }
}
