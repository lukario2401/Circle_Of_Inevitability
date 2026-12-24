package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.GreatOldOne.Letter;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.GreatOldOne.Thought;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Great Old Ones, as a table: what each writes in a Sealed Letter, and which facet of its mind can be borrowed (key 7;
 * EverlastingLetters carries the one and thinks the other). A new one is one more chain here and one picture,
 * textures/gui/everlasting/sigil_ID.png:
 *
 *   one("circle", "Circle of Inevitability", 0xDCE4F2)
 *           .letter("in a few words", "in full, for the mouse.", letter -> ...)     // letter.target(), .might(), .holds(ticks), .shows(ticks)
 *           .thought("in a few words", "in full, for the mouse.")
 *           .begins(thought -> ...).everySecond(thought -> ...).ends(thought -> ...)
 *           .suffers((thought, event) -> ...).harms((thought, event) -> ...)         // blows on them, blows of theirs
 *           .evades(0.4f).steady().carries(2).speaks((thought, player, cast) -> ...);
 *
 * Every letter also does 40 damage and gives 25 Resonance before it is read; that is the same for all (EverlastingLetters).
 */
final class GreatOldOnes {

    // =========================
    // Numbers (ticks, blocks, damage; before might)
    // =========================
    // Circle of Inevitability
    static final int AGAIN_WINDOW = 100, AGAIN_AFTER = 100, AGAIN_TIMES = 2;
    static final float UNDONE_UNDER = 0.3f;
    static final int UNDONE_SECONDS = 5;
    // Mother Goddess of Depravity
    static final float GROWS = 0.2f, GROWS_BOSS = 0.05f, GROWN_LEAST = 10, GROWN_HITS = 6;
    static final int GROWN = 2, GROWN_TICKS = 600;
    static final double NURSES_WITHIN = 16;
    static final float NURSES = 4;
    // Mother Tree of Desire
    static final int LONGS = 120;
    static final double LONGS_STRIKES = 3, LONGS_TUG = 0.4;
    static final float LONGS_LEAST = 3;
    static final double DESIRED_WITHIN = 12;
    static final float DESIRED_WEAK = 0.4f;
    // Uncertain Mist
    static final int STRAYS = 240;
    static final float STRAYS_CHANCE = 0.5f, UNCERTAIN = 0.4f;
    static final double STRAYS_WITHIN = 16;
    // Primordial Hunger
    static final float EATS = 0.12f, EATS_BOSS = 0.04f, FEEDS = 0.25f;
    // Supernova Dominator
    static final int STAR_AFTER = 30;
    static final float STAR = 70, CORONA = 10;
    static final double STAR_WITHIN = 6, CORONA_WITHIN = 6;
    static final int STAR_BURNS = 6;
    // Monarch of Decay
    static final float ROTS = 35, ROTS_BACK = 8;
    // High-Dimensional Overseer
    static final int FLAT = 80, SEEN = 1200;
    static final double SEES = 64;
    static final int SEES_MOST = 32;
    private static final String WALLS = "everlasting_borrowed_thought";
    // Goddess of Fate
    static final int FATE = 300;
    // Inextinguishable Ravings
    static final int RAVES = 3, REPEATS_AFTER = 10;

    private static final Map<String, GreatOldOne> ALL = new LinkedHashMap<>();

    /** Those who write letters and lend thoughts, in the order of the lists. */
    static List<GreatOldOne> all() { return List.copyOf(ALL.values()); }
    static @Nullable GreatOldOne byId(String id) { return ALL.get(id); }

    private static GreatOldOne one(String id, String name, int rgb) {
        GreatOldOne one = new GreatOldOne(id, name, rgb);
        ALL.put(id, one);
        return one;
    }

    // =========================
    // The table
    // =========================

    static {
        one("circle", "Circle of Inevitability", 0xDCE4F2)
                .letter("It all happens again", "Whatever it suffers in the next 5 seconds it suffers again 5 seconds later, and then once more.", GreatOldOnes::comesAgain)
                .thought("Nothing interrupts you", "No silence, stun, sleep, ice or fear takes you, and once, when a blow would leave you under 30% health, it is undone and you are who you were 5 seconds ago.")
                .steady()
                .begins(thought -> Rewind.remember(thought.who(), UNDONE_SECONDS + 1))
                .everySecond(thought -> Rewind.remember(thought.who(), UNDONE_SECONDS + 1))
                .suffers(GreatOldOnes::undoes);

        one("depravity", "Mother Goddess of Depravity", 0xDE4A50)
                .letter("Something grows out of it", "20% of its health (a boss: 5%) grows out of it as two creatures that fight for you for 30 seconds.", GreatOldOnes::growsOut)
                .thought("You nurse your own", "You and every friend within 16 blocks heal 4 health a second.")
                .everySecond(GreatOldOnes::nurses);

        one("desire", "Mother Tree of Desire", 0xE88AD0)
                .letter("It longs for you", "It drops what it holds, comes to you, does not strike you, and strikes whoever is nearest on the way instead. 6 seconds.", GreatOldOnes::longs)
                .thought("They long for you", "Enemies within 12 blocks long for you: they come to you, and all they do is 40% weaker.")
                .everySecond(GreatOldOnes::isDesired);

        one("mist", "Uncertain Mist", 0xC4CAD2)
                .letter("Half of it goes astray", "For 12 seconds half of all it does goes to somebody else, or to nobody if there is no one else.", GreatOldOnes::strays)
                .thought("You may not be there", "40% of what would hit you did not.")
                .evades(UNCERTAIN);

        one("hunger", "Primordial Hunger", 0xD07A4A)
                .letter("A bite is taken out of it", "12% of its health is eaten (a boss: 4%), past all armour, and you heal as much.", letter -> {
                    float bite = letter.target().getMaxHealth() * (Spells.isBoss(letter.target()) ? EATS_BOSS : EATS);
                    letter.shows(0);
                    Spells.strikeTrue(letter.caster(), letter.target(), bite);
                    Healing.apply(letter.caster(), letter.caster(), bite);
                })
                .thought("Everything feeds you", "Your blows and abilities heal you for a quarter of the harm they do.")
                .harms((thought, event) -> {
                    float harm = Math.min(event.getAmount(), event.getEntity().getHealth());
                    if (harm <= 0) return;
                    Healing.apply(thought.who(), thought.who(), harm * FEEDS);
                    thought.shows(event.getEntity());
                });

        one("supernova", "Supernova Dominator", 0xFFD060)
                .letter("A star goes off", "A second and a half later a star goes off where it stands: 70 damage to every enemy within 6 blocks, and they burn.", GreatOldOnes::goesOff)
                .thought("You wear a corona", "Every enemy within 6 blocks takes 10 damage a second and burns.")
                .everySecond(thought -> {
                    for (LivingEntity near : Spells.enemiesAround(thought.who(), thought.sl(), middle(thought.who()), CORONA_WITHIN)) {
                        near.igniteForSeconds(2);
                        thought.shows(near);
                        Spells.strike(thought.who(), near, CORONA * thought.mightOn(near));
                    }
                });

        one("decay", "Monarch of Decay", 0xAEB44E)
                .letter("It has been dead for years", "35 Rot: it wears out for good. From 25 it heals badly, from 50 it is weak and slow, at 100 it falls apart.", letter -> {
                    Rot.add(letter.target(), letter.caster(), ROTS);
                    letter.shows(0);
                })
                .thought("Do not touch", "Whoever strikes you gains 8 Rot.")
                .suffers((thought, event) -> {
                    if (!(event.getSource().getEntity() instanceof LivingEntity hand) || hand == thought.who()) return;
                    if (thought.who() instanceof ServerPlayer && Spells.isFriend(thought.who(), hand)) return;      // monsters are all "friends", until one strikes
                    Rot.add(hand, thought.who(), ROTS_BACK);
                    thought.shows(hand);
                });

        one("overseer", "High-Dimensional Overseer", 0xA0E4F4)
                .letter("It is folded flat", "It is folded flat for 4 seconds and can do nothing at all. For a minute you and all your friends see it through walls, and it cannot hide.", GreatOldOnes::foldsFlat)
                .thought("Walls are only lines", "You see everyone within 64 blocks through walls, and you fly and walk through walls yourself.")
                .begins(thought -> {
                    if (!(thought.who() instanceof ServerPlayer player)) return;
                    Flight.grant(player, (int) thought.left());
                    WallWalk.start(player, WALLS);
                })
                .everySecond(GreatOldOnes::sees)
                .ends(thought -> {
                    if (!(thought.who() instanceof ServerPlayer player)) return;
                    WallWalk.stop(player, WALLS);
                    if (isOurs(Flight.ticksLeft(player), thought)) Flight.end(player);        // a longer flight is somebody else's gift
                });

        one("fate", "Goddess of Fate", 0xF4DC90)
                .letter("Everything goes wrong", "For 15 seconds everything goes wrong for it: it misses, its shots curve away, it stumbles.", letter -> {
                    int ticks = letter.holds(FATE);
                    if (BentFate.wrong(letter.target(), letter.caster(), ticks)) letter.shows(ticks);
                })
                .thought("Everything goes right", "Your fate bends right: a quarter of the blows at you miss, some of yours land harder, your shots curve toward enemies, falls do not hurt.")
                .begins(thought -> BentFate.right(thought.who(), thought.who(), (int) thought.left()))
                .ends(thought -> {
                    if (BentFate.isRight(thought.who()) && isOurs(BentFate.ticksLeft(thought.who()), thought)) BentFate.end(thought.who());
                });

        one("ravings", "Inextinguishable Ravings", 0xCDBBFF)
                .letter("It never stops listening", "It is Enthralled at once (100 Resonance), and three of your Secrets are in its heart, ripe.", GreatOldOnes::raves)
                .thought("Everything is heard twice", "Everything you say is heard twice: it gives twice the Resonance, and your Words, Remarks and speeches at a target are repeated half a second later, for nothing.")
                .carries(2)
                .speaks(GreatOldOnes::saysItAgain);
    }

    /** What was lent for as long as the thought ends about when the thought would (the clocks are a tick or two apart). */
    private static boolean isOurs(int ticksLeft, Thought thought) { return ticksLeft <= Math.max(0, thought.left()) + 5; }

    private static Vec3 middle(LivingEntity one) { return one.getBoundingBox().getCenter(); }

    /** Who did something to this one with a letter, and until when it holds. */
    private record Bond(LivingEntity by, long until) {}

    private static boolean holds(Map<UUID, Bond> bonds, Entity one) {
        Bond bond = bonds.isEmpty() ? null : bonds.get(one.getUUID());
        return bond != null && bond.until > one.level().getGameTime();
    }

    // =========================
    // Circle of Inevitability
    // =========================

    private static final Map<UUID, Bond> REPEATING = new HashMap<>();
    /** It suffers something again right now: that is not written down a second time. */
    private static @Nullable LivingEntity again;

    private static void comesAgain(Letter letter) {
        REPEATING.put(letter.target().getUUID(), new Bond(letter.caster(), letter.sl().getGameTime() + AGAIN_WINDOW));
        letter.shows(AGAIN_WINDOW);
    }

    /** One blow on somebody in the Circle: it comes back, twice. */
    private static void writesDown(LivingEntity target, float harm, ServerLevel sl) {
        LivingEntity caster = REPEATING.get(target.getUUID()).by;
        Later.times(sl, AGAIN_AFTER, AGAIN_AFTER, AGAIN_TIMES, i -> {
            if (!target.isAlive() || target.level() != sl || caster.isRemoved()) return;
            LivingEntity before = again;
            Vec3 motion = target.getDeltaMovement();
            again = target;
            try {
                EverlastingFxHighest.letterWorks(sl, target, byId("circle"), 0);
                Spells.strikeTrue(caster, target, harm);                          // armour has had its say the first time
            } finally {
                again = before;
            }
            target.setDeltaMovement(motion);
        });
    }

    private static final java.util.Set<UUID> UNDONE = new java.util.HashSet<>();

    /** Once for each thought: this blow never was, and neither were the 5 seconds before it. */
    private static void undoes(Thought thought, LivingDamageEvent event) {
        LivingEntity who = thought.who();
        float left = who.getHealth() + who.getAbsorptionAmount() - event.getAmount();
        if (event.getAmount() <= 0 || left >= who.getMaxHealth() * UNDONE_UNDER || UNDONE.contains(who.getUUID())
                || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Rewind.Moment then = Rewind.moment(who, UNDONE_SECONDS);
        if (then == null || then.health() <= Math.max(0, left) || OneWay.stops(who, null)) return;
        if (!Rewind.restore(who, UNDONE_SECONDS)) return;
        event.setAmount(0);
        UNDONE.add(who.getUUID());
        thought.shows(null);
        if (who instanceof ServerPlayer player) EverlastingOratory.over(player, "That did not happen.");
    }

    /** A new thought: the next blow can be undone again. */
    static void begun(LivingEntity who) { UNDONE.remove(who.getUUID()); }

    // =========================
    // Mother Goddess of Depravity
    // =========================

    private static void growsOut(Letter letter) {
        LivingEntity target = letter.target();
        boolean boss = Spells.isBoss(target);
        float share = target.getMaxHealth() * (boss ? GROWS_BOSS : GROWS);
        letter.shows(0);
        Spells.strikeTrue(letter.caster(), target, share);
        EntityType<?> kind = target instanceof Mob && !boss ? target.getType() : EntityTypes.SPIDER;
        for (int i = 0; i < GROWN; i++) {
            Vec3 side = target.position().add(Spells.rightOf(target).scale(i % 2 == 0 ? 1 : -1));
            Vec3 feet = Teleport.standNear(target, letter.sl(), side, 2);
            if (feet == null) feet = target.position();
            Mob grown = Projection.summon(letter.sl(), letter.caster(), kind, feet, target.getYRot(), GROWN_TICKS);
            if (grown == null) grown = Projection.summon(letter.sl(), letter.caster(), EntityTypes.SPIDER, feet, target.getYRot(), GROWN_TICKS);
            if (grown != null) feeds(grown, Math.max(GROWN_LEAST, share / GROWN));
        }
    }

    /** It has the health that was taken from the other. */
    private static void feeds(Mob grown, float health) {
        AttributeInstance most = grown.getAttribute(Attributes.MAX_HEALTH), hits = grown.getAttribute(Attributes.ATTACK_DAMAGE);
        if (most != null) most.setBaseValue(health);
        if (hits != null) hits.setBaseValue(Math.max(GROWN_HITS, hits.getBaseValue()));
        grown.setHealth(grown.getMaxHealth());
    }

    private static void nurses(Thought thought) {
        List<LivingEntity> own = new ArrayList<>(Spells.alliesAround(thought.who(), thought.sl(), thought.who().position(), NURSES_WITHIN));
        own.removeIf(one -> !Spells.isFriend(thought.who(), one));
        own.add(thought.who());
        for (LivingEntity one : own) {
            if (one.getHealth() >= one.getMaxHealth()) continue;
            Healing.apply(thought.who(), one, NURSES * thought.growth());
            thought.shows(one);
        }
    }

    // =========================
    // Mother Tree of Desire
    // =========================

    private static final Map<UUID, Bond> LONGING = new HashMap<>();

    private static void longs(Letter letter) {
        LivingEntity target = letter.target(), caster = letter.caster();
        int ticks = letter.holds(LONGS);
        LONGING.put(target.getUUID(), new Bond(caster, letter.sl().getGameTime() + ticks));
        Disarm.apply(target, ticks);
        if (target instanceof Mob mob) Forgotten.apply(mob, caster, ticks);
        letter.shows(ticks);
        Later.repeat(letter.sl(), 10, ticks, tick -> {
            if (!target.isAlive() || !caster.isAlive() || target.level() != letter.sl() || caster.level() != letter.sl()) return false;
            if (Slumber.kind(target) != null || Root.has(target, RootRestriction.ATTACK)) return true;
            comes(target, caster, LONGS_TUG);
            if (tick % 20 == 0) strikesBeside(target, caster, letter.sl());
            return true;
        });
    }

    /** It wants to be where that one is. */
    private static void comes(LivingEntity one, LivingEntity to, double tug) {
        if (Root.has(one, RootRestriction.MOVE)) return;
        if (one instanceof Mob mob) mob.getNavigation().moveTo(to, 1.2);
        else Spells.pull(one, to.position(), tug, one.getDeltaMovement().y);
    }

    /** Whoever stands in its way is struck, with bare hands. The one it longs for and their friends are not in its way. */
    private static void strikesBeside(LivingEntity one, LivingEntity longedFor, ServerLevel sl) {
        List<LivingEntity> near = Spells.livingAround(one, sl, middle(one), LONGS_STRIKES);
        near.removeIf(other -> other == longedFor || Spells.isFriend(longedFor, other));
        LivingEntity other = Spells.nearest(near, one);
        if (other == null) return;
        Spells.face(one, other.getEyePosition());
        one.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        AttributeInstance hits = one.getAttribute(Attributes.ATTACK_DAMAGE);
        Spells.strike(one, other, Math.max(LONGS_LEAST, hits == null ? 0 : (float) hits.getValue()));
    }

    private static void isDesired(Thought thought) {
        for (LivingEntity near : Spells.enemiesAround(thought.who(), thought.sl(), middle(thought.who()), DESIRED_WITHIN)) {
            if (!Resonance.hasMind(thought.who(), near)) continue;
            Enfeebled.apply(near, "everlasting_desired", DESIRED_WEAK, 30);
            comes(near, thought.who(), LONGS_TUG);
            thought.shows(near);
        }
    }

    // =========================
    // Uncertain Mist
    // =========================

    private static final Map<UUID, Bond> ASTRAY = new HashMap<>();
    /** Whoever is struck by what was meant for another right now: once astray is enough. */
    private static boolean straying;

    private static void strays(Letter letter) {
        ASTRAY.put(letter.target().getUUID(), new Bond(letter.caster(), letter.sl().getGameTime() + STRAYS));
        letter.shows(STRAYS);
    }

    /** A blow of somebody in the Mist lands on another one near it, whole. Never on who sent it there or their friends. */
    private static void goesAstray(LivingEntity one, LivingAttackEvent event, ServerLevel sl) {
        LivingEntity victim = event.getEntity(), by = ASTRAY.get(one.getUUID()).by;
        List<LivingEntity> others = Spells.livingAround(one, sl, middle(one), STRAYS_WITHIN);
        others.removeIf(other -> other == victim || other == by || Spells.isFriend(by, other));
        EverlastingFxHighest.letterWorks(sl, one, byId("mist"), 0);
        if (others.isEmpty()) return;
        LivingEntity other = Util.getRandom(others, one.getRandom());
        Spells.StrikeKind kind = Spells.strikeOn(victim);
        straying = true;
        try {
            Spells.landLater(kind, other, event.getSource(), event.getAmount());
        } finally {
            straying = false;
        }
    }

    // =========================
    // Supernova Dominator
    // =========================

    private static void goesOff(Letter letter) {
        LivingEntity target = letter.target(), caster = letter.caster();
        Vec3[] at = {middle(target)};
        letter.shows(STAR_AFTER);
        Later.repeat(letter.sl(), 1, STAR_AFTER, tick -> {
            if (!target.isRemoved() && target.level() == letter.sl()) at[0] = middle(target);
            return true;
        }, () -> {
            if (caster.isRemoved()) return;
            letter.shows(0);
            for (LivingEntity near : Spells.enemiesAround(caster, letter.sl(), at[0], STAR_WITHIN)) {
                near.igniteForSeconds(STAR_BURNS);
                Spells.strike(caster, near, STAR * letter.mightOn(near));
            }
        });
    }

    // =========================
    // High-Dimensional Overseer
    // =========================

    private static void foldsFlat(Letter letter) {
        LivingEntity target = letter.target(), caster = letter.caster();
        ServerLevel sl = letter.sl();
        int ticks = letter.holds(FLAT);
        Root.apply(target, ticks, RootRestriction.EVERYTHING);
        letter.shows(ticks);
        Exposed.apply(target, SEEN);
        Later.repeat(sl, 20, SEEN, tick -> {
            if (!target.isAlive() || target.level() != sl) return false;
            for (ServerPlayer player : sl.players())
                if (player == caster || player != target && Spells.isFriend(caster, player)) SpellFx.markFor(player, target, 0xFF000000 | letter.sender().rgb(), 20);
            return true;
        });
    }

    private static void sees(Thought thought) {
        if (!(thought.who() instanceof ServerPlayer player)) return;
        if (!WallWalk.isOn(player)) WallWalk.start(player, WALLS);                 // another world: the walk ended at its door
        List<LivingEntity> seen = Spells.livingAround(player, thought.sl(), player.position(), SEES);
        seen.sort(Comparator.comparingDouble(player::distanceToSqr));
        for (LivingEntity one : seen.subList(0, Math.min(SEES_MOST, seen.size())))
            SpellFx.markFor(player, one, 0xFF000000 | (Spells.isEnemy(player, one) ? thought.of().rgb() : 0xFFFFFF), 20);
    }

    // =========================
    // Inextinguishable Ravings
    // =========================

    /** Three Secrets of gates that are not in it yet. Is its heart full, those that lie there are ripe. */
    private static void raves(Letter letter) {
        LivingEntity caster = letter.caster(), target = letter.target();
        letter.shows(0);
        if (!Resonance.hasMind(caster, target)) {
            if (caster instanceof ServerPlayer player) EverlastingOratory.over(player, "There is no mind in it that could listen.");
            return;
        }
        Resonance.set(caster, target, Resonance.MAX);
        List<Heaven> gates = new ArrayList<>(Heaven.all());
        gates.remove(Heaven.FORMLESS);                                             // that door is not given away
        Util.shuffle(gates, caster.getRandom());
        int ripe = 0;
        for (Heaven heaven : gates) {
            Implanted secret = ripe < RAVES ? EverlastingSecrets.implant(caster, target, heaven) : null;
            if (secret == null) continue;
            secret.ripen();
            ripe++;
        }
        for (Implanted old : EverlastingSecrets.in(target, caster)) {
            if (ripe >= RAVES) break;
            if (old.isRipe()) continue;
            old.ripen();
            ripe++;
        }
    }

    /** Whose words are being repeated right now. */
    private static @Nullable LivingEntity repeating;

    /** Keys 1 to 3, where they can be said again. A dash is not a word: nobody wants to be carried off twice. */
    private static void saysItAgain(Thought thought, ServerPlayer player, Casts.Cast cast) {
        boolean spoken = cast.wheel() == Everlasting.INITIATION || cast.wheel() == Everlasting.COMMENTARY || cast.wheel() == Everlasting.ORATORY;
        if (!spoken || !cast.copyable() || cast.entry() == null || cast.entry().key().equals("word_" + Heaven.IRON.id)) return;
        ServerLevel sl = thought.sl();
        Later.run(sl, REPEATS_AFTER, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            LivingEntity before = repeating;
            repeating = player;
            try {
                if (Casts.recast(player, cast)) thought.shows(null);
            } finally {
                repeating = before;
            }
        });
    }

    /** The Resonance was counted twice the first time already. */
    static boolean isRepeating(LivingEntity speaker) { return repeating == speaker; }

    // =========================
    // What the letters do to blows
    // =========================

    /** A blow is about to land. True: it does not. */
    static boolean attacked(LivingAttackEvent event) {
        if (LONGING.isEmpty() && ASTRAY.isEmpty()) return false;
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (straying || !(source.getEntity() instanceof LivingEntity one) || one == victim || LivingSecrets.isBiting(victim) || again == victim) return false;
        if (holds(LONGING, one) && LONGING.get(one.getUUID()).by == victim && !Spells.isSpellHit(victim)) return true;
        if (!holds(ASTRAY, one) || !(one.level() instanceof ServerLevel sl) || !Leaning.comes(one.getRandom(), STRAYS_CHANCE, victim, one)) return false;
        goesAstray(one, event, sl);
        return true;
    }

    /** What a blow comes to after armour. */
    static void damaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (again == victim || event.getAmount() <= 0 || !holds(REPEATING, victim) || !(victim.level() instanceof ServerLevel sl)) return;
        writesDown(victim, event.getAmount(), sl);
    }

    static void sweep(long time) {
        for (Map<UUID, Bond> bonds : List.of(REPEATING, LONGING, ASTRAY)) bonds.values().removeIf(bond -> bond.until <= time || bond.by.isRemoved());
    }

    static void forget(Entity one) {
        REPEATING.remove(one.getUUID());
        LONGING.remove(one.getUUID());
        ASTRAY.remove(one.getUUID());
        UNDONE.remove(one.getUUID());
    }

    static void stops() {
        REPEATING.clear();
        LONGING.clear();
        ASTRAY.clear();
        UNDONE.clear();
    }

    private GreatOldOnes() {}
}
