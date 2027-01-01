package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Throw a Card, the basic attack: an invisible tarot deck. A new card is a value in CardsFx.Card (its picture, its name, the Sequence it joins the deck at) and
 * one card(...) below: what it does in words, and what happens when it comes true.
 */
final class Deck {

    static final double REACH = 20, EACH = 2, BEND = 30, ANYWHERE = 64, FOR_ALL = 8, HERMIT = 32;
    static final int BURNS = 80, GLOWS = 160, RUNS = 80, UNSEEN = 60, HANGS = 30, DEVIL = 80, FEET = 40, NAKED = 120, JUDGED = 200, WATCHES = 200;

    /** A card that comes true: who threw it, on whom, what it did to them, and how strong it is (1, or a half as an echo). */
    record Hit(LivingEntity you, LivingEntity target, ServerLevel sl, float damage, float did, float strength) {
        int ticks(int full) { return Math.max(1, Math.round((target != you && FoolPathway.great(target) ? full / 2f : full) * strength)); }
        void strikes(LivingEntity one, float amount) { FoolPathway.strikeFlat(you, one, amount * strength, FoolPathway.How.PLAIN); }
    }

    @FunctionalInterface interface True { void comes(Hit hit); }

    private record One(String does, True effect) {}

    private record Done(long tick, float damage) {}

    /** What one Fool holds. */
    private static final class Hand {
        final List<CardsFx.Card> pile = new ArrayList<>(), last = new ArrayList<>();
        final List<Done> done = new ArrayList<>();
        int thrown, sequence = -1;
        boolean half, wished;
        float next = 1;
        long used, watchUntil;
        @Nullable LivingEntity watched;
        final Map<UUID, Float> hurtBy = new HashMap<>();
    }

    private static final Map<UUID, Hand> HANDS = new HashMap<>();
    private static final Map<CardsFx.Card, One> CARDS = new EnumMap<>(CardsFx.Card.class);
    /** The key was held: the second card. */
    static boolean second;
    private static final net.minecraft.resources.Identifier BARE = Physique.id("fool_the_emperor");

    static {
        card(CardsFx.Card.THE_MAGICIAN, "Your next card costs half.", hit -> of(hit.you).half = true);
        card(CardsFx.Card.THE_MOON, "It closes an eye.", hit -> FiveEyes.shut(hit.you, hit.target, 1));
        card(CardsFx.Card.THE_SUN, "It burns for 4 seconds.", hit -> hit.target.igniteForTicks(hit.ticks(BURNS)));
        card(CardsFx.Card.THE_STAR, "The enemy glows for 8 seconds, through walls too.", hit -> hit.target.addEffect(new MobEffectInstance(MobEffects.GLOWING, hit.ticks(GLOWS), 0, false, false), hit.you));
        card(CardsFx.Card.STRENGTH, "It flies 4 blocks back.", hit -> Spells.push(hit.target, hit.you.position(), .95 * hit.strength, .32));
        card(CardsFx.Card.THE_CHARIOT, "You run 40% faster for 4 seconds.", hit -> Tempo.apply(hit.you, "fool_the_chariot", 1.4, Math.round(RUNS * hit.strength)));
        card(CardsFx.Card.THE_HERMIT, "All others lose sight of you for 3 seconds.", hit -> {
            int ticks = Math.round(UNSEEN * hit.strength);
            for (LivingEntity one : Spells.enemiesAround(hit.you, hit.sl, hit.you.position(), HERMIT)) if (one != hit.target && one instanceof Mob mob) {
                LoseTrack.forget(mob, hit.you);
                Forgotten.apply(mob, hit.you, ticks);
            }
            Unreadable.apply(hit.you, ticks, 3);
        });
        card(CardsFx.Card.TEMPERANCE, "You heal by half of the damage.", hit -> Healing.apply(hit.you, hit.did * .5f * hit.strength));
        card(CardsFx.Card.THE_LOVERS, "Whoever stands nearest to it takes the same.", hit -> { if (FoolPathway.nextTo(hit.you, hit.target, hit.sl, 12) instanceof LivingEntity other) hit.strikes(other, hit.damage); });
        card(CardsFx.Card.THE_HIGH_PRIESTESS, "You see its next attack before it comes, and your next hit does a fifth more.", hit -> {
            Hand hand = of(hit.you);
            hand.next = 1 + .2f * hit.strength;
            hand.watched = hit.target;
            hand.watchUntil = hit.sl.getGameTime() + WATCHES;
        });
        card(CardsFx.Card.THE_HANGED_MAN, "It hangs head down in the air for 1.5 seconds.", hit -> {
            int ticks = FoolPathway.holdFor(hit.target, "hanged_man", hit.ticks(HANGS));
            if (ticks > 0) Root.applyOwned(hit.target, "fool_hangs", ticks, RootRestriction.EVERYTHING);
        });
        card(CardsFx.Card.WHEEL_OF_FORTUNE, "Anything from no damage to three times as much.", hit -> {});                        // it turns before it hits: turns(...)
        card(CardsFx.Card.THE_TOWER, "A second later lightning strikes it for the same damage.", hit -> Later.run(hit.sl, CardsFx.TOWER_STRIKES - CardsFx.COMES_TRUE, () -> hit.strikes(hit.target, hit.damage)));
        card(CardsFx.Card.THE_DEVIL, "For 4 seconds it strikes whoever stands nearest.", hit -> {
            int ticks = hit.ticks(DEVIL);
            if (hit.target instanceof Mob mob) {
                if (FoolPathway.nextTo(hit.you, mob, hit.sl, 16) instanceof LivingEntity other) Taunt.apply(mob, other, ticks);
            } else Later.repeat(hit.sl, 20, ticks, tick -> {
                if (!hit.target.isAlive()) return false;
                if (FoolPathway.nextTo(hit.you, hit.target, hit.sl, 5) instanceof LivingEntity other) Spells.strike(hit.target, other, (float) hit.target.getAttributeValue(Attributes.ATTACK_DAMAGE));
                return true;
            });
        });
        card(CardsFx.Card.JUSTICE, "It takes half of what it last did to you.", hit -> hit.strikes(hit.target, of(hit.you).hurtBy.getOrDefault(hit.target.getUUID(), 0f) * .5f));
        card(CardsFx.Card.THE_EMPRESS, "Flowers hold its feet for 2 seconds.", hit -> {
            int ticks = FoolPathway.holdFor(hit.target, "empress", hit.ticks(FEET));
            if (ticks > 0) Root.applyOwned(hit.target, "fool_empress", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        });
        card(CardsFx.Card.DEATH, "A creature with less than a fifth of its health dies, players and bosses lose a tenth.", hit -> {
            if (FoolPathway.great(hit.target)) FoolPathway.strikeFlat(hit.you, hit.target, hit.target.getMaxHealth() * .1f * hit.strength, FoolPathway.How.TRUE);
            else if (hit.target.getHealth() < hit.target.getMaxHealth() * .2f * hit.strength) Spells.execute(hit.you, hit.target);
        });
        card(CardsFx.Card.THE_EMPEROR, "For 6 seconds its armour counts for nothing and its servants do not obey.", hit -> {
            int ticks = hit.ticks(NAKED);
            Physique.keep(hit.target, Attributes.ARMOR, BARE, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
            Later.run(hit.sl, ticks, () -> Physique.remove(hit.target, Attributes.ARMOR, BARE));
            for (Mob servant : Marionette.of(hit.target)) Marionette.turnOn(servant, ticks);
        });
        card(CardsFx.Card.THE_HIEROPHANT, "Its strongest good effect moves to you.", hit -> hit.target.getActiveEffects().stream().filter(one -> one.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL && !one.isInfiniteDuration())
                .max(Comparator.comparingInt(MobEffectInstance::getAmplifier)).ifPresent(best -> {
                    MobEffectInstance taken = new MobEffectInstance(best);
                    if (hit.target.removeEffect(best.getEffect())) hit.you.addEffect(taken);
                }));
        card(CardsFx.Card.JUDGEMENT, "40% of what your cards did in the last 10 seconds, once more.", hit -> {
            float sum = 0;
            for (Done done : of(hit.you).done) if (hit.sl.getGameTime() - done.tick <= JUDGED) sum += done.damage;
            hit.strikes(hit.target, sum * .4f);
        });
        card(CardsFx.Card.THE_WORLD, "The card hits every enemy you can see.", hit -> { for (LivingEntity one : Spells.enemiesInSight(hit.you, hit.sl, ANYWHERE, 180)) if (one != hit.target && !FoolPathway.onlyLivesHere(hit.you, one)) hit.strikes(one, hit.damage); });
        card(CardsFx.Card.THE_FOOL, "Your last three cards come true again, and it closes an eye.", hit -> {
            FiveEyes.shut(hit.you, hit.target, 1);
            List<CardsFx.Card> last = new ArrayList<>(of(hit.you).last);
            last.removeIf(card -> card == CardsFx.Card.THE_FOOL);
            for (int i = 0; i < last.size(); i++) {
                CardsFx.Card card = last.get(i);
                Later.run(hit.sl, 6 + 6 * i, () -> comesTrue(card, hit));
            }
        });
    }

    private Deck() {}

    private static void card(CardsFx.Card card, String does, True effect) { CARDS.put(card, new One(does, effect)); }

    static String says(CardsFx.Card card) { return CARDS.get(card).does; }

    // ---------- the pile ----------

    private static Hand of(LivingEntity you) {
        Hand hand = HANDS.computeIfAbsent(you.getUUID(), id -> new Hand());
        int sequence = FoolPathway.sequenceOf(you);
        if (hand.sequence != sequence) {                                                    // two more cards: the deck is made anew
            hand.sequence = sequence;
            hand.pile.clear();
        }
        hand.used = you.level().getGameTime();
        while (hand.pile.size() < 2) shuffle(you, hand);
        return hand;
    }

    private static void shuffle(LivingEntity you, Hand hand) {
        List<CardsFx.Card> fresh = new ArrayList<>(CardsFx.Card.deck(hand.sequence));
        fresh.removeAll(hand.pile);
        Collections.shuffle(fresh, new java.util.Random(you.getRandom().nextLong()));
        hand.pile.addAll(fresh);
        hand.wished = false;
    }

    static CardsFx.Card first(LivingEntity you) { return of(you).pile.getFirst(); }

    /** For a test, a wish and a creature: this one lies on top. */
    static void puts(LivingEntity you, CardsFx.Card card) {
        Hand hand = of(you);
        hand.pile.remove(card);
        hand.pile.addFirst(card);
        shows(you);
    }

    private static CardsFx.Card draw(LivingEntity you, boolean second) {
        Hand hand = of(you);
        boolean last = hand.pile.size() <= 2;
        CardsFx.Card card = hand.pile.remove(second ? 1 : 0);
        if (last) shuffle(you, hand);
        return card;
    }

    static void shows(LivingEntity you) {
        if (!(you instanceof ServerPlayer player) || !FoolPathway.isFool(player, 9)) return;
        Hand hand = of(you);
        FoolHud.nextCards(player, hand.pile.get(0), hand.sequence <= 7 ? hand.pile.get(1) : null);
    }

    /** The High Priestess makes the next hit stronger, once. */
    static float next(LivingEntity you) {
        Hand hand = HANDS.get(you.getUUID());
        if (hand == null) return 1;
        float next = hand.next;
        hand.next = 1;
        return next;
    }

    /** Whose next attack the High Priestess shows you, or null. */
    static @Nullable LivingEntity watched(LivingEntity you) {
        Hand hand = HANDS.get(you.getUUID());
        return hand != null && hand.watched != null && hand.watchUntil > you.level().getGameTime() && hand.watched.isAlive() ? hand.watched : null;
    }

    static void hurt(LivingEntity you, LivingEntity attacker, float amount) { if (HANDS.get(you.getUUID()) instanceof Hand hand) hand.hurtBy.put(attacker.getUUID(), amount); }

    static int price(Player player, double price) {
        int full = FoolPathway.price(player, "throw_a_card", price);
        return HANDS.get(player.getUUID()) instanceof Hand hand && hand.half ? Math.max(1, full / 2) : full;
    }

    // ---------- the list ----------

    /** What is in the deck. From Sequence 2 on you say once in every deck which card comes next. */
    static void choose(ServerPlayer player) {
        Hand hand = of(player);
        boolean may = hand.sequence <= 2 && !hand.wished;
        AbilityList list = AbilityList.create("fool_cards").title("Your deck").hint(may ? "Pick the card that comes next. Once in every deck" : hand.sequence <= 2 ? "You have wished for one already" : "What each of your cards does");
        List<CardsFx.Card> all = List.of(CardsFx.Card.values());
        for (CardsFx.Card card : all) list.row(card.icon(), card.title, hand.sequence > card.from ? "Sequence " + card.from : hand.pile.contains(card) ? "" : "thrown").description(CARDS.get(card).does).locked(hand.sequence > card.from).marked(hand.pile.getFirst() == card);
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            wish(you, all.get(picks.getFirst()));
        }).open(player);
    }

    static boolean wish(ServerPlayer you, CardsFx.Card card) {
        Hand hand = of(you);
        if (hand.sequence > 2 || hand.wished || hand.sequence > card.from) return false;
        puts(you, card);
        hand.wished = true;
        return true;
    }

    // ---------- throwing ----------

    static double reach(LivingEntity you) { return REACH + EACH * (9 - FoolPathway.sequenceOf(you)); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        boolean held = second && FoolPathway.sequenceOf(player) <= 7;
        Hand hand = of(player);
        hand.half = false;
        if (player.getXRot() > 60 && Spells.aimEnemy(player, sl, reach(player)) == null) {                 // thrown at the ground
            hand.pile.addLast(hand.pile.remove(held ? 1 : 0));
            CardsFx.under(Eyes.all(sl), player);
            shows(player);
            return AbilityWheel.Result.DONE;
        }
        int size = hand.pile.size();
        throwsOne(player, sl, draw(player, held), 1);
        if (++hand.thrown % 3 == 0 && hand.sequence <= 4) Later.run(sl, 4, () -> { if (player.isAlive()) throwsOne(player, sl, draw(player, false), 1); });       // and pulls one along
        if (hand.pile.size() > size) {
            CardsFx.shuffles(Eyes.all(sl), player);
            FoolHud.deckEmpty(player);
            Later.run(sl, CardsFx.SHUFFLED, () -> shows(player));
        } else shows(player);
        return AbilityWheel.Result.DONE;
    }

    /** One card leaves a hand toward whoever is aimed at. */
    static void throwsOne(LivingEntity you, ServerLevel sl, CardsFx.Card card, float share) {
        int sequence = FoolPathway.sequenceOf(you);
        Eyes all = Eyes.all(sl);
        Vec3 from = you.getEyePosition().add(0, -.25, 0), look = you.getLookAngle();
        if (sequence <= 1) {
            LivingEntity target = Spells.aimLiving(you, sl, ANYWHERE, true, one -> Spells.isEnemy(you, one));
            if (target != null) {
                CardsFx.arrives(all, card, you, target);
                hits(you, target, sl, card, share, from);
                return;
            }
        }
        double reach = reach(you);
        LivingEntity target = Spells.aimEnemy(you, sl, reach);
        if (target == null && sequence <= 8) target = Spells.enemiesInSight(you, sl, reach, BEND).stream().filter(one -> !FoolPathway.onlyLivesHere(you, one))
                .min(Comparator.comparingDouble(one -> -one.getBoundingBox().getCenter().subtract(from).normalize().dot(look))).orElse(null);
        if (target == null) {
            Vec3 end = FoolPathway.aimedEnd(you, sl, from, reach);
            CardsFx.flies(all, card, from, look, Math.max(1, from.distanceTo(end)));
            return;
        }
        Vec3 body = target.getBoundingBox().getCenter(), way = body.subtract(from);
        boolean bends = sequence <= 8 && (target.isBlocking() || way.normalize().dot(look) < .985);
        if (bends) {
            Vec3 side = look.scale(way.length() * .5).add(target.isBlocking() ? Spells.rightOf(you).scale(1.5) : Vec3.ZERO);
            CardsFx.bends(all, card, List.of(from, from.add(side), body));
        } else CardsFx.flies(all, card, from, way.normalize(), way.length());
        LivingEntity struck = target;
        Later.run(sl, Math.max(1, CardsFx.ticks(way.length())), () -> {
            if (!struck.isAlive() || struck.level() != sl || sequence > 8 && struck.getBoundingBox().getCenter().distanceTo(body) > 2) return;
            if (bends) struck.stopUsingItem();
            hits(you, struck, sl, card, share, from);
        });
    }

    /** It cuts, and then it comes true. */
    static void hits(LivingEntity you, LivingEntity target, ServerLevel sl, CardsFx.Card card, float share, Vec3 from) {
        if (FoolMatchups.stealsIt(you, target)) return;
        int sequence = FoolPathway.sequenceOf(you), turn = card == CardsFx.Card.WHEEL_OF_FORTUNE ? you.getRandom().nextInt(4) : 0;
        Eyes all = Eyes.all(sl);
        Hand hand = of(you);
        float damage = FoolGrowth.CARD.floatAt(sequence) * share * (card == CardsFx.Card.WHEEL_OF_FORTUNE ? turn : 1);
        CardsFx.hits(all, card, target, from);
        LivingEntity other = sequence <= 6 ? FoolPathway.nextTo(you, target, sl, 16) : null;
        float[] did = {0};
        if (sequence <= 6) {
            FoolPathway.blaming(other == null ? target : other, () -> did[0] = FoolPathway.strike(you, target, damage, FoolPathway.How.PLAIN));
            if (other != null) CardsFx.somebodyElseDidIt(all, target, other);
        } else did[0] = FoolPathway.strike(you, target, damage, FoolPathway.How.PLAIN);
        hand.done.add(new Done(sl.getGameTime(), did[0]));
        hand.done.removeIf(done -> sl.getGameTime() - done.tick > JUDGED);
        CardsFx.Card before = hand.last.isEmpty() ? null : hand.last.getLast();
        Hit hit = new Hit(you, target, sl, damage, did[0], 1);
        CardsFx.comesTrue(all, card, you, target, card == CardsFx.Card.THE_LOVERS ? FoolPathway.nextTo(you, target, sl, 12) : target, turn);
        Later.run(sl, CardsFx.COMES_TRUE, () -> {
            comesTrue(card, hit);
            if (sequence == 0) {
                CardsFx.forEverybody(all, target.position(), FOR_ALL);
                for (LivingEntity one : FoolPathway.foes(you, sl, target.position(), FOR_ALL)) if (one != target) comesTrue(card, new Hit(you, one, sl, damage, 0, 1));
            }
        });
        if (sequence <= 3 && before != null) Later.run(sl, CardsFx.COMES_TRUE + 8, () -> {
            CardsFx.remembers(all, before, you, target, target);
            comesTrue(before, new Hit(you, target, sl, damage, did[0], .5f));
        });
        hand.last.add(card);
        if (hand.last.size() > 3) hand.last.removeFirst();
        if (sequence <= 5 && sequence > 1) comesBack(you, target, sl, card, damage / 2);
        else if (sequence <= 1) for (LivingEntity one : line(you, target, sl)) FoolPathway.strike(you, one, damage / 2, FoolPathway.How.PLAIN);
    }

    private static void comesTrue(CardsFx.Card card, Hit hit) { if (hit.target.isAlive() && hit.you.isAlive() && hit.target.level() == hit.sl) CARDS.get(card).effect.comes(hit); }

    private static Set<LivingEntity> line(LivingEntity you, LivingEntity target, ServerLevel sl) {
        Set<LivingEntity> met = new HashSet<>(Spells.enemiesOnLine(you, sl, target.getBoundingBox().getCenter(), you.getEyePosition(), .3));
        met.remove(target);
        return met;
    }

    /** On a thread, through everybody in the way. */
    private static void comesBack(LivingEntity you, LivingEntity target, ServerLevel sl, CardsFx.Card card, float damage) {
        Later.run(sl, 4, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            CardsFx.back(Eyes.all(sl), card, target.getBoundingBox().getCenter(), you);
            for (LivingEntity one : line(you, target, sl)) FoolPathway.strike(you, one, damage, FoolPathway.How.PLAIN);
        });
    }

    // ---------- the end ----------

    static void sweep(long now) { HANDS.values().removeIf(hand -> now - hand.used > 12000); }

    static void forget(UUID who) { HANDS.remove(who); }

    static void stops() { HANDS.clear(); }
}
