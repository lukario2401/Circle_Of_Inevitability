package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Illusions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Phantoms;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.ToDoubleFunction;

/**
 * The living Secrets of the gates, as a table (key 5; what plants, wakes and shows them is EverlastingSecrets). Each lies still for
 * four seconds, then lives, and is ripe twelve seconds later; what it does to its host is one block below. A new gate's Secret is
 * one more block:
 *
 *   secret(Heaven.MIXED)
 *           .describes("...")                                   // the hover text of the wheel
 *           .told("...")                                        // what is whispered as it is planted
 *           .living("...", "...").ripe("...", "...")            // what the host hears in its head; a mob mutters it
 *           .acts(one -> ...)                                   // once a second from living on (.often(): twice)
 *           .strikes((one, victim, harm) -> ...)                // the host has done harm to somebody
 *           .deed(one -> ...)                                   // the host has struck, shot or cast
 *           .gentle(one -> 0.5)                                 // what is left of its blows on the one who planted it
 *           .loses(one -> 0.35)                                 // how many of its casts and shots come to nothing
 *           .wakes((one, strength) -> ...);                     // its worst, once; strength 1 is all of it
 *
 * by(one, living, ripe) picks the number of its stage, hurt(one, damage) is a blow from within (might included), past(...) the same
 * past all armour. A blow from within never pushes and is no deed of anyone's (isBiting). A Secret rests while its host sleeps.
 */
final class LivingSecrets {

    /** Their kinds are called this and the gate's id. Words and songs find them by it. */
    static final String ID = EverlastingSongs.SECRET;

    // =========================
    // Numbers (ticks, blocks, damage)
    // =========================
    static final int SEED = 80, RIPENS = 240, LASTS = 800;
    static final double LEAPS = 10;
    /** The beat they live by, and how long what they renew each second lasts. */
    static final int BEAT = 10, LEASE = 30;

    // The Weight
    static final float WEIGHT = 0.8f, WEIGHT_RIPE = 1.6f, WEIGHT_WAKES = 20;
    static final int WEIGHT_HOLD = 40;
    /** Further than this in half a second nobody walks: they were carried or sent there. */
    static final double WEIGHT_STEP = 8;
    // The Beloved
    static final float BELOVED = 0.5f, BELOVED_GUARDS = 0.5f;
    static final int BELOVED_TICKS = 120;
    static final double BELOVED_COMES = 48, BELOVED_NEAR = 2.5, BELOVED_TUG = 0.22, BELOVED_FAR = 32;
    // The Judge
    static final float JUDGE = 0.4f, JUDGE_RIPE = 0.8f, JUDGE_WAKES = 10, JUDGE_SHARE = 0.25f, JUDGE_MOST = 60;
    static final int JUDGE_REMEMBERS = 600;
    // The Thief of Words
    static final float THIEF = 0.35f, THIEF_RIPE = 0.6f, THIEF_FEEDS = 0.02f;
    static final int THIEF_DROPS = 80, THIEF_SPEAKS = 2;
    // The Butcher
    static final float BUTCHER = 2, BUTCHER_RIPE = 4, BUTCHER_WAKES = 25, BUTCHER_BLEEDS = 3;
    static final int BUTCHER_TICKS = 160;
    // The Dreamer
    static final float DREAMER = 0.35f;
    static final double DREAMER_REACH = 8;
    static final int DREAMER_BRAWL = 40, DREAMER_SLEEP = 80, DREAMER_FEAR = 80;
    /** A boss turns on its neighbours only this often (seconds), a player sees something that is not there this often. */
    static final int DREAMER_BOSS = 4, DREAMER_SEES = 4;
    // The Second Sun
    static final float SUN = 3, SUN_WAKES = 22;
    static final double SUN_NEAR = 3, SUN_BURST = 5;
    static final int SUN_BLIND = 40;
    // The Door
    static final float DOOR = 4, DOOR_RIPE = 12, DOOR_WAKES = 80, DOOR_UNDER = 0.5f, DOOR_BOSS = 0.08f;
    /** However much it does at once: the door opens a crack this often at most. */
    static final int DOOR_REST = 10;

    // =========================
    // What one is made of
    // =========================

    @FunctionalInterface interface Act { void run(Implanted one, ServerLevel sl); }
    @FunctionalInterface interface Wake { void run(Implanted one, ServerLevel sl, float strength); }
    @FunctionalInterface interface Strike { void run(Implanted one, ServerLevel sl, LivingEntity victim, float harm); }

    static final class Secret {
        final Heaven heaven;
        String description = "", told = "";
        List<String> living = List.of(), ripe = List.of();
        boolean often;
        Act acts = (one, sl) -> {};
        @Nullable Act deed;
        @Nullable Strike strikes;
        Wake wakes = (one, sl, strength) -> {};
        ToDoubleFunction<Implanted> gentle = one -> 1, loses = one -> 0;

        private Secret(Heaven heaven) { this.heaven = heaven; }

        private Secret describes(String text) { description = text; return this; }
        private Secret told(String words) { told = words; return this; }
        private Secret living(String... thoughts) { living = List.of(thoughts); return this; }
        private Secret ripe(String... thoughts) { ripe = List.of(thoughts); return this; }
        private Secret acts(Act act) { acts = act; return this; }
        private Secret often() { often = true; return this; }
        private Secret deed(Act act) { deed = act; return this; }
        private Secret strikes(Strike act) { strikes = act; return this; }
        private Secret gentle(ToDoubleFunction<Implanted> left) { gentle = left; return this; }
        private Secret loses(ToDoubleFunction<Implanted> chance) { loses = chance; return this; }
        private Secret wakes(Wake wake) { wakes = wake; return this; }

        Implanted.Kind kind() { return KINDS.get(heaven); }
        /** Is this its half-second, or only the whole one. */
        boolean isDue(Implanted one) { return often || isSecond(one); }
    }

    private static final Map<Heaven, Secret> ALL = new LinkedHashMap<>();
    private static final Map<Heaven, Implanted.Kind> KINDS = new HashMap<>();

    private static Secret secret(Heaven heaven) {
        Secret secret = new Secret(heaven);
        ALL.put(heaven, secret);
        return secret;
    }

    /** The Secret of this gate, or null when it has none. */
    static @Nullable Secret of(Heaven heaven) { return ALL.get(heaven); }

    /** Which living Secret this is, or null: something else is planted there. */
    static @Nullable Secret of(Implanted one) {
        String id = one.kind().id;
        Heaven heaven = id.startsWith(ID) ? Heaven.byId(id.substring(ID.length())) : null;
        return heaven == null ? null : ALL.get(heaven);
    }

    // =========================
    // The Secrets
    // =========================

    static {
        secret(Heaven.LEAD)
                .describes("Every block it walks costs it 0.8 health. Ripe: 1.6, and it can neither run nor jump. Woken: crushed for 20, and held for 2 seconds.")
                .told("Do you know what you weigh?")
                .living("Was it always this far?", "You could put it down. You would not get it up again.", "Every step is a number.")
                .ripe("Stay where you are. It is easier on both of us.", "You were lighter this morning.")
                .often().acts((one, sl) -> {
                    if (one.isRipe()) press(one.host());
                    double walked = walked(one);
                    if (walked < 0.2) return;
                    hurt(one, (float) walked * by(one, WEIGHT, WEIGHT_RIPE));
                    EverlastingFxHigher.secretActs(sl, one.host(), Heaven.LEAD);
                })
                .wakes((one, sl, strength) -> {
                    Root.apply(one.host(), held(one, WEIGHT_HOLD, strength), RootRestriction.MOVE, RootRestriction.JUMP);
                    hurt(one, WEIGHT_WAKES * strength);
                });

        secret(Heaven.TIN)
                .describes("It cannot bring itself to hurt you: its blows on you do half. Ripe: they do not land at all, and it walks towards you. Woken: for 6 seconds it stands before you and takes half of what is meant for you.")
                .told("Somebody was asking about you.")
                .living("They looked at you once. Properly.", "You would not hurt them. Would you?", "What are they thinking of right now?")
                .ripe("Go to them.", "They are waiting. They said so.")
                .gentle(one -> by(one, BELOVED, 0))
                .often().acts((one, sl) -> {
                    if (one.isRipe()) longs(one, sl);
                })
                .wakes((one, sl, strength) -> standsBefore(one, sl, held(one, BELOVED_TICKS, strength)));

        secret(Heaven.BRONZE)
                .describes("Whatever harm it does costs it 40% of that. Ripe: 80%. Woken: it is sentenced to 10 and a quarter of all the harm it did in the last 30 seconds (60 at most).")
                .told("It is all being written down.")
                .living("Noted.", "And who gave you the right?", "That one counts as well.")
                .ripe("What do you say in your defence?", "The court is in session.")
                .strikes((one, sl, victim, harm) -> {
                    bite(one, one.host(), harm * by(one, JUDGE, JUDGE_RIPE), false);
                    EverlastingFxHigher.secretActs(sl, one.host(), Heaven.BRONZE);
                })
                .wakes((one, sl, strength) -> {
                    float share = Math.min(JUDGE_MOST, EverlastingSecrets.harmBy(one.host(), JUDGE_REMEMBERS) * JUDGE_SHARE);
                    bite(one, one.host(), (JUDGE_WAKES * might(one) + share) * strength, false);
                });

        secret(Heaven.IRON)
                .describes("It loses its words: 35% of what it casts and shoots comes to nothing, and each lost word gives you 2% of your spirituality. Ripe: 60%. Woken: you cast the last ability it used, for nothing. If it knows none, it drops its weapon for 4 seconds.")
                .told("Say that again, I was not listening.")
                .living("What was the word?", "It was on the tip of your tongue.", "Begins with an S. Or not.")
                .ripe("I have said it already. It sounded better.", "Go on, look for it.")
                .loses(one -> by(one, THIEF, THIEF_RIPE))
                .acts((one, sl) -> {
                    // its powers are held back for whole seconds: each one it would have liked to use is a word stolen
                    if (EverlastingSecrets.isSpeechless(one.host()) && reachesForPower(one.host(), sl)) stolen(one, sl);
                })
                .wakes((one, sl, strength) -> {
                    if (!saysItsWords(one, sl, strength)) emptiesItsHands(one, sl, strength);
                });

        secret(Heaven.MIXED)
                .describes("It is cut from inside: 2 damage a second. Ripe: 4, and nothing heals it. Woken: 25 damage, and it bleeds for 8 seconds.")
                .told("I know what you are made of.")
                .living("Something is at work in there.", "It prefers the left side.", "Do you hear chopping?")
                .ripe("Hold still, it is nearly through.", "It has started on the good part.")
                .acts((one, sl) -> {
                    if (one.isRipe()) NoHeal.apply(one.host(), LEASE);
                    hurt(one, by(one, BUTCHER, BUTCHER_RIPE));
                    EverlastingFxHigher.secretActs(sl, one.host(), Heaven.MIXED);
                })
                .wakes((one, sl, strength) -> {
                    Bleeding.apply(one.host(), one.owner(), BUTCHER_TICKS, BUTCHER_BLEEDS * might(one) * strength);
                    hurt(one, BUTCHER_WAKES * strength);
                });

        secret(Heaven.SILVER)
                .describes("35% of its blows go to things that are not there. Ripe: a creature turns on its neighbours, a player sees and hears enemies. Woken: it sleeps for 4 seconds and wakes in fear of you.")
                .told("You are still asleep, you know.")
                .living("Did that one just blink?", "Pinch yourself.", "You have been in this room before.")
                .ripe("They are all looking at you.", "That one was never your friend.")
                .acts((one, sl) -> {
                    Falter.apply(one.host(), "everlasting_dreamer", DREAMER, LEASE);
                    if (one.isRipe()) dreams(one, sl);
                })
                .wakes((one, sl, strength) -> {
                    int fear = held(one, DREAMER_FEAR, strength);
                    if (Slumber.put(one.host(), held(one, DREAMER_SLEEP, strength), Slumber.Kind.SLEEP)) EverlastingSecrets.wakesAfraid(one.host(), one.owner(), fear);
                    else Fear.apply(one.host(), one.owner(), fear);
                });

        secret(Heaven.GOLD)
                .describes("It burns from inside for 3 a second, no water helps, and you see it through walls. Ripe: whoever stands within 3 blocks of it burns as well. Woken: it bursts, 22 damage to every enemy within 5 blocks, blind for 2 seconds.")
                .told("It comes up at noon.")
                .living("Is it warm in here?", "You see it even with your eyes shut.", "It is getting brighter.")
                .ripe("It is noon.", "Come closer, everyone.")
                .acts((one, sl) -> {
                    LivingEntity host = one.host();
                    if (one.owner() instanceof ServerPlayer player && player.level() == sl) SpellFx.markFor(player, host, 0xFF000000 | Heaven.GOLD.rgb, 20);
                    hurt(one, SUN);
                    if (one.isRipe()) for (LivingEntity near : beside(one, sl, SUN_NEAR)) bite(one, near, SUN * mightOn(one, near), false);
                    EverlastingFxHigher.secretActs(sl, host, Heaven.GOLD);
                })
                .wakes((one, sl, strength) -> {
                    List<LivingEntity> near = beside(one, sl, SUN_BURST);
                    near.add(one.host());
                    for (LivingEntity each : near) {
                        Blind.apply(each, Math.max(1, Math.round(Everlasting.hold(one.owner(), each, SUN_BLIND) * strength)));
                        bite(one, each, SUN_WAKES * mightOn(one, each) * strength, false);
                    }
                });

        secret(Heaven.FORMLESS)
                .describes("There is a door in it. Every blow, shot and power of its opens it a crack: 4 damage past all armour. Ripe: 12. Woken: it opens. Whatever is under half its health walks out and does not come back (a boss loses 8% of its health), the rest take 80.")
                .told("It was never locked.")
                .living("Something turned the handle.", "Do not move. It moves when you do.", "There is a draught in here.")
                .ripe("It is open. Do not look round.", "They know your name in there.")
                .deed((one, sl) -> {
                    if (!isRested(one, DOOR_REST)) return;
                    past(one, by(one, DOOR, DOOR_RIPE));
                    EverlastingFxHigher.secretActs(sl, one.host(), Heaven.FORMLESS);
                })
                .wakes((one, sl, strength) -> opens(one, strength));

        for (Secret secret : ALL.values()) KINDS.put(secret.heaven, EverlastingSecrets.kindOf(secret));
    }

    // =========================
    // What the table is written with
    // =========================

    static float by(Implanted one, float living, float ripe) { return one.isRipe() ? ripe : living; }

    /** What every blow of it is multiplied by: the owner's Sequence, Ravings, and how deep they sit in the host. */
    static float might(Implanted one) { return mightOn(one, one.host()); }

    private static float mightOn(Implanted one, LivingEntity who) {
        Secret secret = of(one);
        return Everlasting.might(one.owner(), who, secret == null ? Everlasting.SECRET_TRANSMITTER : secret.heaven.sequenceOr(Everlasting.SECRET_TRANSMITTER));
    }

    /** A blow from within, might included. */
    static void hurt(Implanted one, float damage) { bite(one, one.host(), damage * might(one), false); }
    /** The same, past everything that would soften it. */
    static void past(Implanted one, float damage) { bite(one, one.host(), damage * might(one), true); }

    /** How long it holds its host. */
    private static int held(Implanted one, int ticks, float strength) {
        return Math.max(1, Math.round(Everlasting.hold(one.owner(), one.host(), ticks) * strength));
    }

    /** Whom a Secret is hurting right now. */
    private static @Nullable LivingEntity bitten;

    /** True while a living Secret hurts this one from within: no blow anybody dealt it with their hands. */
    static boolean isBiting(Entity who) { return bitten != null && bitten == who; }

    /** Harm that comes from inside: it counts as the owner's, and does not push. */
    static void bite(Implanted one, LivingEntity who, float damage, boolean pastArmour) {
        if (damage <= 0 || !who.isAlive()) return;
        LivingEntity before = bitten;
        Vec3 motion = who.getDeltaMovement();
        boolean marked = who.hurtMarked;
        bitten = who;
        try {
            if (pastArmour) Spells.strikeTrue(one.owner(), who, damage);
            else Spells.strike(one.owner(), who, damage);
        } finally {
            bitten = before;
        }
        who.setDeltaMovement(motion);
        who.hurtMarked = marked;
    }

    /** Every enemy of the owner's this close to the host. */
    private static List<LivingEntity> beside(Implanted one, ServerLevel sl, double radius) {
        List<LivingEntity> near = new java.util.ArrayList<>(Spells.enemiesAround(one.owner(), sl, one.host().getBoundingBox().getCenter(), radius));
        near.remove(one.host());
        return near;
    }

    /** They beat twice a second; this is the whole second. */
    static boolean isSecond(Implanted one) { return one.age() / BEAT % 2 == 0; }

    /** Its age when it did something last. */
    private static final Map<Implanted, Integer> DID = new WeakHashMap<>();

    /** At most once in so many ticks. */
    private static boolean isRested(Implanted one, int ticks) {
        Integer last = DID.get(one);
        if (last != null && one.age() - last < ticks) return false;
        DID.put(one, one.age());
        return true;
    }

    // =========================
    // The Weight
    // =========================

    /** Where the host stood half a second ago. */
    private static final Map<Implanted, Vec3> STOOD = new WeakHashMap<>();

    /** How many blocks it has walked since then. Being carried, thrown far or sent somewhere is no walking. */
    private static double walked(Implanted one) {
        LivingEntity host = one.host();
        Vec3 now = host.position(), before = STOOD.put(one, now);
        if (before == null || host.isPassenger()) return 0;
        double way = Math.hypot(now.x - before.x, now.z - before.z);
        return way > WEIGHT_STEP ? 0 : way;
    }

    /** Another host now: it has not walked yet. */
    static void moved(Implanted one) { STOOD.remove(one); }

    private static void press(LivingEntity host) {
        Weight.put(host, 1, LEASE);
        host.setSprinting(false);
    }

    // =========================
    // The Beloved
    // =========================

    /** Who stands before whom, and until when. */
    private record Guard(UUID before, long until) {}
    private static final Map<UUID, Guard> GUARDS = new HashMap<>();

    /** It wants to be where the owner is. Nothing else it is held by gives way to that. */
    private static void longs(Implanted one, ServerLevel sl) {
        LivingEntity host = one.host(), owner = one.owner();
        if (owner.level() != sl || Root.has(host, RootRestriction.MOVE) || Slumber.kind(host) != null) return;
        double distance = host.distanceTo(owner);
        if (host instanceof Mob mob) {
            Forgotten.apply(mob, owner, LEASE);
            if (distance < BELOVED_NEAR) mob.getNavigation().stop();
            else if (distance <= BELOVED_COMES) mob.getNavigation().moveTo(owner, 1);
        } else if (distance >= BELOVED_NEAR && distance <= BELOVED_COMES) {
            Spells.pull(host, owner.position(), BELOVED_TUG, host.getDeltaMovement().y);
        }
        if (isSecond(one)) EverlastingFxHigher.secretActs(sl, host, Heaven.TIN);
    }

    /** It steps in front of the owner, takes half of what is meant for them, and does not lift a hand against them. */
    private static void standsBefore(Implanted one, ServerLevel sl, int ticks) {
        LivingEntity host = one.host(), owner = one.owner();
        if (owner.level() != sl) return;
        GUARDS.put(host.getUUID(), new Guard(owner.getUUID(), sl.getGameTime() + ticks));
        DamageLink.redirectWhen(owner, host, BELOVED_GUARDS, ticks, () -> host.distanceToSqr(owner) <= BELOVED_FAR * BELOVED_FAR);
        if (host instanceof Mob mob) Forgotten.apply(mob, owner, ticks);
        Later.repeat(sl, BEAT / 2, ticks, tick -> {
            if (!host.isAlive() || !owner.isAlive() || host.level() != owner.level()) return false;
            if (Root.has(host, RootRestriction.MOVE)) return true;
            LivingEntity danger = Spells.nearest(Spells.enemiesAround(owner, sl, owner.position(), 16).stream().filter(it -> it != host).toList(), owner);
            Vec3 way = danger == null ? Spells.flatLook(owner) : danger.position().subtract(owner.position()).multiply(1, 0, 1).normalize();
            Vec3 spot = owner.position().add(way.scale(1.6));
            if (host instanceof Mob mob) mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.4);
            else Spells.pull(host, spot, BELOVED_TUG * 1.5, host.getDeltaMovement().y);
            return true;
        });
    }

    /** It stands before this one and does it no harm. */
    static boolean guards(LivingEntity host, LivingEntity owner) {
        Guard guard = GUARDS.isEmpty() ? null : GUARDS.get(host.getUUID());
        return guard != null && guard.before.equals(owner.getUUID()) && guard.until > host.level().getGameTime();
    }

    // =========================
    // The Thief of Words
    // =========================

    /** Is it about to use a power: a Beyonder mob in a fight, a player who cast something a moment ago. */
    private static boolean reachesForPower(LivingEntity host, ServerLevel sl) {
        if (host instanceof Mob mob) return Beyonders.isBeyonder(mob) && MobSpells.fightTarget(mob) != null;
        Casts.Cast last = Casts.last(host);
        return last != null && last.age(sl) < 200;
    }

    /** One of its words has come to nothing: the owner has it now. */
    static void stolen(Implanted one, ServerLevel sl) {
        if (!isRested(one, 1)) return;                                                    // a volley is one word
        Spells.giveSpirituality(one.owner(), Spells.maxSpiritualityOf(one.owner()) * THIEF_FEEDS);
        EverlastingFxHigher.secretActs(sl, one.host(), Heaven.IRON);
        if (one.host() instanceof ServerPlayer player) EverlastingOratory.over(player, "You had the word a moment ago.");
    }

    /** The owner casts what the host cast last. False: it has cast nothing anybody else could say. */
    private static boolean saysItsWords(Implanted one, ServerLevel sl, float strength) {
        LivingEntity host = one.host();
        Casts.Cast last = Casts.last(host);
        if (last == null) return false;
        if (one.owner() instanceof ServerPlayer player) {
            if (!last.copyable()) return false;
            // a moment later: the word that woke it is still being said
            Later.run(sl, THIEF_SPEAKS, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                if (Echo.weaker(player, strength, () -> Casts.recast(player, last))) EverlastingOratory.over(player, last.name() + ": your words now.");
                else if (host.isAlive()) emptiesItsHands(one, sl, strength);
            });
            return true;
        }
        MobAbility ability = one.owner() instanceof Mob ? MobAbilities.forCast(last) : null;
        if (ability == null || !(one.owner() instanceof Mob mob) || !MobCasting.inReach(mob, ability, host)) return false;
        MobSpirituality.prepaid(mob, Float.MAX_VALUE);
        try {
            return Echo.weaker(mob, strength, () -> ability.cast().run(mob, host, sl));
        } finally {
            MobSpirituality.endPrepaid(mob);
        }
    }

    /** Its weapon falls and it cannot take it up for a while. With nothing to drop, it forgets how one strikes. */
    private static void emptiesItsHands(Implanted one, ServerLevel sl, float strength) {
        LivingEntity host = one.host();
        int ticks = held(one, THIEF_DROPS, strength);
        ItemStack held = host.getMainHandItem();
        if (held.isEmpty() && host.getOffhandItem().isEmpty()) {
            Root.apply(host, ticks, RootRestriction.ATTACK);
        } else if (!(host instanceof Mob mob)) {
            Disarm.apply(host, ticks);
        } else if (!held.isEmpty()) {
            mob.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Vec3 front = mob.getEyePosition().add(Spells.flatLook(mob).scale(0.6)).add(0, -0.4, 0);
            ItemEntity item = new ItemEntity(sl, front.x, front.y, front.z, held);
            item.setPickUpDelay(ticks + 5);
            sl.addFreshEntity(item);
            Later.run(sl, ticks, () -> {
                if (item.isRemoved() || !mob.isAlive() || !mob.getMainHandItem().isEmpty()) return;
                mob.setItemInHand(InteractionHand.MAIN_HAND, item.getItem());
                item.discard();
            });
        }
    }

    // =========================
    // The Dreamer
    // =========================

    private static void dreams(Implanted one, ServerLevel sl) {
        int second = one.age() / (BEAT * 2);
        if (one.host() instanceof ServerPlayer player) {
            if (second % DREAMER_SEES != 0) return;
            Phantoms.send(player);
            Illusions.footsteps(player, 3);
            EverlastingFxHigher.secretActs(sl, player, Heaven.SILVER);
        } else if (one.host() instanceof Mob mob && !Taunt.isTaunted(mob)) {
            if (Spells.isBoss(mob) && second % DREAMER_BOSS != 0) return;
            LivingEntity other = Spells.nearest(beside(one, sl, DREAMER_REACH), mob);
            if (other != null && Taunt.apply(mob, other, DREAMER_BRAWL)) EverlastingFxHigher.secretActs(sl, mob, Heaven.SILVER);
        }
    }

    // =========================
    // The Door
    // =========================

    /** At half strength it takes only who is under a quarter of its health. */
    private static void opens(Implanted one, float strength) {
        LivingEntity host = one.host();
        boolean weak = host.getHealth() < host.getMaxHealth() * DOOR_UNDER * strength;
        float blow = DOOR_WAKES * might(one) * strength;
        if (!weak) {
            bite(one, host, blow, true);
        } else if (Spells.isBoss(host) && !(host instanceof Player)) {
            bite(one, host, Math.max(blow, host.getMaxHealth() * DOOR_BOSS * strength), true);
        } else {
            bite(one, host, Spells.lethal(host), !(host instanceof Player));                    // what saves a player from death still can
            if (host.isAlive() && !(host instanceof Player) && host.level() instanceof ServerLevel sl) host.kill(sl);
        }
    }

    // =========================
    // Forgetting
    // =========================

    static void sweep(long time) {
        GUARDS.values().removeIf(guard -> guard.until <= time);
    }

    static void forget(Entity who) {
        GUARDS.remove(who.getUUID());
    }

    static void stops() {
        GUARDS.clear();
        STOOD.clear();
        DID.clear();
    }

    private LivingSecrets() {}
}
