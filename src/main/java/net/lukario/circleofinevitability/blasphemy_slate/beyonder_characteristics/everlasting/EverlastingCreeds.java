package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Creed;
import net.lukario.circleofinevitability.combat.Creed.Belief;
import net.lukario.circleofinevitability.combat.Creed.Blow;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Key 7: Creed (Everlasting, Sequence 0). They decide what everybody within 96 blocks believes for a minute, and so it is true there
 * (combat/Creed holds it, this is the table of what can be believed). One creed at a time; choosing the one that is held ends it.
 *
 * A new creed is one more chain in the table below and one picture, textures/gui/ability_menus/everlasting/creed_ID.png:
 *
 *   faith("peace", "Peace", "in a few words", "in full, for the mouse.", "What they say aloud.", EverlastingCreeds::isFoe)   // whose heads get its sign
 *           .onBlow((belief, blow) -> ...)          // and every other line of combat/Creed that takes no look of its own:
 *           .weighs(...).onDeath(...).sideless(...).bare(...).onBeat(...).onLeave(...);
 *
 * onBegin, onEnter, onPulse and onEnd are taken: they show it, and are the same for all.
 */
final class EverlastingCreeds implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int CREED_COST = 65000;

    static final double RADIUS = 96;
    static final int TICKS = 1200;
    private static final int PULSE = 40;

    // Each for Himself: whoever is near is the next enemy
    static final double BRAWL_RANGE = 24;
    private static final int BRAWL_TICKS = 60, BRAWL_AGAIN = 20;
    // Devotion
    static final double SERVE_RANGE = 32;
    private static final int SERVE_TICKS = 45;
    // Despair
    static final float DESPAIR = 0.4f;
    static final int STOPS_EVERY = 60, STOPS = 20;
    private static final int SLOWED = 1;
    // Martyrdom (shares of maximum health)
    static final float RISES = 0.25f, HEALS = 0.40f;
    /** Whoever rose does not rise again this soon, by whichever creed: preaching it anew does not make anybody immortal (ticks). */
    static final int RISES_AGAIN = 1200;
    private static final Map<UUID, Long> RISEN = new HashMap<>();

    private static final String HUD = "everlasting_creed";
    private static final int SAID = EverlastingFx.VOICE & 0xFFFFFF;
    /** Nobody's sign is shown more often than this (ticks). */
    private static final int SIGN_GAP = 20;

    /** One thing that can be believed. */
    record Faith(String id, String name, String brief, String text, String said, BiPredicate<Belief, LivingEntity> concerns, Creed creed) {
        String icon() { return EverlastingFx.WHEEL + "creed_" + id; }
    }

    private static final Map<String, Faith> ALL = new LinkedHashMap<>();
    /** Mobs that are pointed at somebody by a creed. */
    private static final Set<UUID> STEERED = new HashSet<>();
    private static final Map<UUID, Long> SIGNED = new HashMap<>();

    // =========================
    // The table
    // =========================

    static {
        faith("peace", "Peace", "Whoever harms another suffers it themselves",
                "Whoever strikes, shoots or casts at another suffers it instead. You and your friends are held to it too, but gently: your blows only come to nothing.",
                "Nobody will raise a hand.", (belief, one) -> one instanceof Player || isFoe(belief, one))
                .onBlow(EverlastingCreeds::keepsThePeace);

        faith("each", "Each for Himself", "No enemy has allies",
                "No enemy has allies. They cannot help each other, whatever serves them walks away, and they fight whoever of them is nearest (within 24 blocks).",
                "Nobody ever stood beside you.", EverlastingCreeds::isThinkingFoe)
                .sideless(EverlastingCreeds::isThinkingFoe)
                .onBeat(EverlastingCreeds::standsAlone)
                .onLeave(EverlastingCreeds::letGo);

        faith("devotion", "Devotion", "They take the blows meant for you",
                "The nearest creature that thinks and is no friend of yours takes every blow meant for you. The one who strikes does not count: be careful with a single enemy. Whoever is Moved (50 Resonance) cannot hurt you and fights for you; bosses do not.",
                "You would do anything for me.", EverlastingCreeds::isThinkingFoe)
                .onBlow(EverlastingCreeds::stepsInFront)
                .onBeat(EverlastingCreeds::serves)
                .onLeave(EverlastingCreeds::letGo);

        faith("asceticism", "Asceticism", "Nothing they own counts",
                "The armour of your enemies, their enchantments, blessings, wards and golden hearts do nothing.",
                "What do you need all that for?", EverlastingCreeds::isFoe)
                .bare(EverlastingCreeds::isFoe);

        faith("despair", "Despair", "There is no point",
                "Your enemies are 60% weaker and slow, and every 3 seconds they stop for one. Bosses and players are not held so long.",
                "What for?", EverlastingCreeds::isThinkingFoe)
                .weighs((belief, by, to) -> belief.holds(by) && isThinkingFoe(belief, by) ? DESPAIR : 1)
                .onBeat(EverlastingCreeds::despairs);

        faith("martyrdom", "Martyrdom", "Your friends fall once and rise",
                "You and each of your friends cannot die, once each: whoever falls stands again with a quarter of their health, and all the others heal 40% of theirs.",
                "Falling is not the end of it.", Belief::isFriend)
                .onDeath(EverlastingCreeds::falls);
    }

    private static Creed faith(String id, String name, String brief, String text, String said, BiPredicate<Belief, LivingEntity> concerns) {
        Creed creed = Creed.create("everlasting_creed_" + id)
                .onBegin(belief -> EverlastingFxHighest.creed(belief.sl(), belief.owner(), id, belief.radius(), belief.ticksLeft()))
                .onEnter((belief, one) -> hears(belief, one, id))
                .onPulse(PULSE, belief -> EverlastingFxHighest.creedPulse(belief.sl(), belief.centre(), id, belief.radius()))
                .onEnd((belief, why) -> ends(belief, id));
        ALL.put(id, new Faith(id, name, brief, text, said, concerns, creed));
        return creed;
    }

    static List<Faith> all() { return List.copyOf(ALL.values()); }
    static Faith byId(String id) { return ALL.get(id); }

    // =========================
    // The choice
    // =========================

    /** Opens the list. It is paid for when one is chosen. */
    static AbilityWheel.Result creed(ServerPlayer player, ServerLevel sl) {
        List<Faith> all = all();
        Faith held = held(player);
        AbilityList list = AbilityList.create("everlasting_creed").title("What do they believe?")
                .hint(held == null ? "Within 96 blocks of here, for one minute" : "A new creed replaces the old one. Choose the one that is held to end it");
        for (Faith one : all) list.row(one.icon(), one.name, one == held ? "They believe it now" : one.brief).description(one.text).marked(one == held);
        list.onPick((one, picks) -> choose(one, all.get(picks.getFirst()))).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** Preached and paid, or taken back for nothing. False: nothing has happened. */
    static boolean choose(ServerPlayer player, Faith faith) {
        if (!player.isAlive() || !(player.level() instanceof ServerLevel sl)) return false;
        if (held(player) == faith) {
            Creed.of(player).end();
            EverlastingOratory.over(player, "They begin to doubt it.");
            return true;
        }
        if (!Spells.paySpirituality(player, CREED_COST)) return false;
        EverlastingVoice.owes(player, CREED_COST);
        EverlastingRavings.casts(player);
        preach(player, sl, faith);
        return true;
    }

    /** Any creature decides what is believed round here. */
    static Belief preach(LivingEntity caster, ServerLevel sl, Faith faith) {
        SpokenWords.say(caster, faith.said, SAID, 60, 2);
        Belief belief = faith.creed.proclaim(caster, sl, caster.position(), RADIUS, TICKS);
        if (caster instanceof ServerPlayer player) HudTimer.show(player, HUD, faith.name, TICKS, SAID);
        return belief;
    }

    /** Which of these creeds this one preaches now, or null. */
    static @Nullable Faith held(LivingEntity caster) {
        Belief belief = Creed.of(caster);
        if (belief != null) for (Faith one : ALL.values()) if (one.creed == belief.creed()) return one;
        return null;
    }

    // =========================
    // The same for all of them
    // =========================

    private static void hears(Belief belief, LivingEntity one, String id) {
        Faith faith = byId(id);
        if (one instanceof ServerPlayer player && player != belief.owner()) EverlastingOratory.over(player, "Everyone here believes: " + faith.brief + ".");
        if (faith.concerns.test(belief, one)) sign(belief, one, id);
    }

    /** Its sign over their head, now and then. */
    private static void sign(Belief belief, LivingEntity one, String id) {
        long now = belief.sl().getGameTime();
        Long last = SIGNED.get(one.getUUID());
        if (last != null && now - last < SIGN_GAP && now >= last) return;
        SIGNED.put(one.getUUID(), now);
        EverlastingFxHighest.believes(belief.sl(), one, id);
    }

    private static void ends(Belief belief, String id) {
        SIGNED.clear();
        EverlastingFxHighest.creedEnds(belief.sl(), belief.centre(), id);
        if (belief.owner() instanceof ServerPlayer player) HudTimer.hide(player, HUD);
    }

    private static boolean isFoe(Belief belief, LivingEntity one) { return isAgainst(belief.owner(), one); }

    /** What was made and not born believes nothing. */
    private static boolean isThinkingFoe(Belief belief, LivingEntity one) { return isFoe(belief, one) && Resonance.hasMind(belief.owner(), one); }

    /** Worth a word that carries this far: an enemy worth the name, or anyone not a friend in whom their voice sits already. */
    static boolean isAgainst(LivingEntity caster, LivingEntity one) {
        return Creed.isFoe(caster, one) || caster instanceof Player && Resonance.of(caster, one) > 0 && Spells.isEnemy(caster, one);
    }

    /** A creed no longer tells it whom to fight. */
    private static void letGo(Belief belief, LivingEntity one) {
        if (!STEERED.remove(one.getUUID()) || !(one instanceof Mob mob)) return;
        Taunt.remove(mob);
        Forgotten.remember(mob, belief.owner());
        if (mob.getTarget() != null && Spells.isFriend(mob, mob.getTarget())) Forgotten.apply(mob, mob.getTarget(), 1);   // its own again: no more of that
    }

    // =========================
    // Peace
    // =========================

    private static void keepsThePeace(Belief belief, Blow blow) {
        if (belief.isFriend(blow.by())) blow.stop();
        else blow.turnBack();
        sign(belief, blow.by(), "peace");
    }

    // =========================
    // Each for Himself
    // =========================

    private static void standsAlone(Belief belief, LivingEntity one) {
        if (!isThinkingFoe(belief, one)) return;
        for (Mob servant : Marionette.of(one)) Marionette.release(servant);
        if (!(one instanceof Mob mob) || Taunt.ticksLeft(mob) > BRAWL_AGAIN) return;
        LivingEntity nearest = nearest(belief, mob, BRAWL_RANGE, other -> isThinkingFoe(belief, other));
        if (nearest != null && Taunt.apply(mob, nearest, BRAWL_TICKS)) STEERED.add(mob.getUUID());
    }

    private static @Nullable LivingEntity nearest(Belief belief, LivingEntity to, double range, Predicate<LivingEntity> which) {
        LivingEntity best = null;
        double least = range * range;
        for (LivingEntity one : belief.inside()) {
            double far = one.distanceToSqr(to);
            if (one == to || far > least || !which.test(one)) continue;
            best = one;
            least = far;
        }
        return best;
    }

    // =========================
    // Devotion
    // =========================

    private static void stepsInFront(Belief belief, Blow blow) {
        if (blow.to() != belief.owner() || belief.isFriend(blow.by())) return;
        if (isDevoted(belief, blow.by())) {
            blow.stop();
            sign(belief, blow.by(), "devotion");
            return;
        }
        LivingEntity believer = nearest(belief, blow.to(), belief.radius() * 2, one -> one != blow.by() && mayStepInFront(belief, one));
        if (believer == null) return;
        blow.passTo(believer);
        sign(belief, believer, "devotion");
    }

    private static boolean mayStepInFront(Belief belief, LivingEntity one) {
        return Spells.isEnemy(belief.owner(), one) && Resonance.hasMind(belief.owner(), one) && !(one instanceof Player player && player.getAbilities().invulnerable);
    }

    /** Their voice sits deep enough in it. No boss gives itself up like that. */
    private static boolean isDevoted(Belief belief, LivingEntity one) {
        return Resonance.atLeast(belief.owner(), one, Resonance.Stage.MOVED) && !Spells.isBoss(one);
    }

    /** It goes for whoever is still against them; with nobody left it only leaves them alone. */
    private static void serves(Belief belief, LivingEntity one) {
        if (!(one instanceof Mob mob) || !Spells.isEnemy(belief.owner(), mob) || Marionette.isMarionette(mob)) return;
        if (!isDevoted(belief, mob)) {
            letGo(belief, mob);
            return;
        }
        STEERED.add(mob.getUUID());
        Forgotten.apply(mob, belief.owner(), SERVE_TICKS);
        LivingEntity foe = nearest(belief, mob, SERVE_RANGE, other -> isFoe(belief, other) && !isDevoted(belief, other));
        if (foe != null) Taunt.apply(mob, foe, SERVE_TICKS);
        else if (mob.getTarget() != null && belief.isFriend(mob.getTarget())) mob.setTarget(null);
    }

    // =========================
    // Despair
    // =========================

    private static void despairs(Belief belief, LivingEntity one) {
        if (!isThinkingFoe(belief, one)) return;
        Spells.keepEffect(one, MobEffects.SLOWNESS, SLOWED, Creed.BEAT * 2);
        if (belief.age() == 0 || belief.age() % STOPS_EVERY != 0) return;
        Root.apply(one, Everlasting.hold(belief.owner(), one, STOPS), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES);
        EverlastingFx.hesitates(belief.sl(), one);
        sign(belief, one, "despair");
    }

    // =========================
    // Martyrdom
    // =========================

    private static float falls(Belief belief, LivingEntity one, DamageSource source) {
        long now = belief.sl().getGameTime();
        RISEN.values().removeIf(at -> now - at >= RISES_AGAIN || at > now);
        if (!belief.isFriend(one) || RISEN.containsKey(one.getUUID()) || !belief.first(one)) return 0;
        RISEN.put(one.getUUID(), now);
        sign(belief, one, "martyrdom");
        if (one instanceof ServerPlayer player) EverlastingOratory.over(player, "You have fallen. Once.");
        for (LivingEntity other : belief.inside()) {
            if (other == one || !belief.isFriend(other) || other.getHealth() >= other.getMaxHealth()) continue;
            Healing.apply(belief.owner(), other, other.getMaxHealth() * HEALS);
            sign(belief, other, "martyrdom");
        }
        return RISES;
    }

    // =========================
    // Coming and going
    // =========================

    @Override public void clearState(Player player) {
        if (held(player) != null) Creed.of(player).end();
        HudTimer.hide(player, HUD);
    }

    @Override public void leaves(ServerPlayer player) { clearState(player); }

    @Override public void stops() {
        STEERED.clear();
        SIGNED.clear();
        RISEN.clear();
    }
}
