package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HalfWay;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlainField;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Disbelief;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Owed;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, the doctrines (Philosopher, Sequence 4). Each is a sentence about the world that holds for as long as it is believed:
 *
 *   I Think, Therefore I Am There   a second you, of thought (combat/Lure with your face, combat/Likeness), that speaks with your voice
 *   You Are Only a Thought          an enemy doubts that it exists (status/Disbelief)
 *   Materialism                     ground where only matter counts (combat/PlainField), against your own Ravings
 *   Zeno's Paradox                  what comes at you never arrives (combat/HalfWay)
 *   Stoicism                        no blow is felt, half of it comes due later (status/Owed)
 *   Nihilism                        blessings, wards, wishes: nothing means anything
 *
 * All but the body of thought take any creature as the caster, so a Beyonder mob can use them.
 */
final class EverlastingPhilosophy implements EverlastingPart {

    // =========================
    // Costs (spirituality) and Ravings
    // =========================
    static final int THERE_COST = 7000, THOUGHT_COST = 8000, MATERIALISM_COST = 6000, ZENO_COST = 8000, STOICISM_COST = 5000, NIHILISM_COST = 9000;
    /** What it costs to trade places with a body of thought. */
    static final int TRADE_COST = 2000;
    static final int MATERIALISM_RAVINGS = -50, STOICISM_RAVINGS = -30, NIHILISM_RAVINGS = 15;

    // I Think, Therefore I Am There
    static final double THERE_RANGE = 64, THERE_DRAWS = 24, THERE_LEASH = 128;
    static final int THERE_TICKS = 1200;
    static final float THERE_HEALTH = 40;
    /** After a death that one of them died, no new one can be thought of for so long (ticks); the health they keep at least. */
    static final int AFTER_DEATH = 200;
    static final float KEPT_HEALTH = 0.25f;
    static final String THERE = "everlasting_there";
    /** How far the look may miss a body (blocks), a little more the further away it is. */
    private static final double LOOK_MISS = 0.4, LOOK_MISS_FAR = 0.02;

    // You Are Only a Thought
    static final double THOUGHT_RANGE = 24, BELIEVERS = 8;
    static final int THOUGHT_TICKS = 200;
    static final float THOUGHT_WEAKER = 0.6f, THOUGHT_DRAIN = 0.03f, THOUGHT_DRAIN_BOSS = 0.007f, NEVER_UNDER = 0.15f, NEVER_UNDER_BOSS = 0.03f;
    private static final int BELIEVERS_SHOWN = 3;

    // Materialism
    static final double MATTER_RADIUS = 12, MATTER_HEIGHT = 10, EXPELLED = 16;
    static final int MATTER_TICKS = 240, MATTER_BRIEF = 100, EXPELLED_SAFE = 20;
    static final float MATTER_ABILITIES = 0.3f, MATTER_BLOWS = 1.25f, MATTER_WITHERS = 0.1f;
    static final String MATTER = "everlasting_materialism";

    // Zeno's Paradox
    static final double ZENO_RADIUS = 8;
    static final int ZENO_TICKS = 200;
    private static final String ZENO = "everlasting_zeno";

    // Stoicism
    static final double STOIC_RANGE = 20;
    static final int STOIC_TICKS = 240, STOIC_PAYS = 120;
    static final float STOIC_SHARE = 0.5f;
    static final String STOIC = "everlasting_stoicism";

    // Nihilism
    static final double NIHIL_RANGE = 16;
    static final int NIHIL_TICKS = 160, NIHIL_FORGETS = 60;
    static final float NIHIL_PRICE = 2;
    /** This close a mob knows again whom it hunted. */
    private static final double NIHIL_KNOWS = 3;
    /** A mob pays with time and not with spirituality: it can use no power in every other window of so many ticks. */
    private static final int NIHIL_WINDOW = 20;

    private static final String[] THERE_SAID = {"I think I am over there.", "Here as well.", "It is only a matter of opinion.", "I had the thought, and there I was."};
    private static final String[] THOUGHT_SAID = {"Are you quite sure you are here?", "I may have made you up.", "Who told you that you exist?", "I will stop thinking of you now."};
    private static final String[] MATTER_SAID = {"This is a stone. That is all.", "What can be weighed is real.", "Enough. Show me something I can touch."};
    private static final String[] ZENO_SAID = {"First you must come half the way.", "Take your time. You will need it.", "You are getting closer. You always will be."};
    private static final String[] STOIC_SAID = {"It is only pain.", "I will feel it later.", "It is what it is."};
    private static final String[] NIHIL_SAID = {"And what for?", "It does not matter. It never did.", "In a hundred years nobody will ask.", "Go on, then. It changes nothing."};

    /** To whom nothing means anything, until when. */
    private static final Map<UUID, Long> HOLLOW = new HashMap<>();
    /** When somebody whose body of thought died for them can think of a new one. */
    private static final Map<UUID, Long> DIED_THERE = new HashMap<>();

    @Override
    public void setUp() {
        Spells.addCostScale(player -> isHollow(player) ? NIHIL_PRICE : 1);
        Root.addHold((one, restriction) -> restriction == RootRestriction.ABILITIES && one instanceof Mob mob && isAtALoss(mob));
        Fear.addImmunity(one -> Owed.isKept(one, STOIC));
        Madness.addImmunity(one -> Owed.isKept(one, STOIC));
        // a stun is whatever keeps them from acting. Their feet can still be held
        Root.addImmunity((one, restriction) -> (restriction == RootRestriction.ABILITIES || restriction == RootRestriction.ATTACK || restriction == RootRestriction.USE_ITEMS)
                && Owed.isKept(one, STOIC));
    }

    // =========================
    // I Think, Therefore I Am There
    // =========================

    static AbilityWheel.Result iThink(ServerPlayer player, ServerLevel sl) {
        LivingEntity seen = lookedAt(player, sl);
        if (seen != null) return trade(player, sl, seen);
        long rests = DIED_THERE.getOrDefault(player.getUUID(), 0L) - sl.getGameTime();
        if (rests > 0) return Everlasting.refuse(player, "You have just died over there. Give it " + (rests + 19) / 20 + " seconds.");
        Vec3 there = Spells.blinkSpot(player, sl, THERE_RANGE);
        if (there == null || think(player, sl, there) == null) return Everlasting.refuse(player, "There is no room for you there.");
        return AbilityWheel.Result.DONE;
    }

    /** How many bodies of thought someone can have at once: 1, 2 from Sequence 2, 3 at 0. */
    static int bodiesOf(LivingEntity thinker) {
        return Beyonder.hasSequence(thinker, Everlasting.EVERLASTING) ? 3 : Beyonder.hasSequence(thinker, Everlasting.ATTENDANT) ? 2 : 1;
    }

    /** Those that stand somewhere, the oldest first. */
    static List<Mob> bodies(LivingEntity thinker) {
        return Construct.ofOwner(thinker, THERE);
    }

    /** A second them, there. Null if it cannot stand there. */
    static @Nullable Mob think(ServerPlayer player, ServerLevel sl, Vec3 there) {
        Mob body = Lure.of(EntityTypes.HUSK).health(THERE_HEALTH * Everlasting.growth(player, Everlasting.PHILOSOPHER)).lasts(THERE_TICKS)
                .radius(THERE_DRAWS).leash(THERE_LEASH).group(THERE, bodiesOf(player))
                .alsoDraw(mob -> mob instanceof Enemy && mob.getTarget() == null && !Spells.isFriend(player, mob))
                .onEnd((one, why) -> {
                    Voice.silence(one);
                    if (one.level() instanceof ServerLevel in) EverlastingFxHigher.thereGone(in, one.position());
                })
                .spawn(player, sl, there, player.getYRot());
        if (body == null) return null;
        if (Likeness.wear(body, player) == null) {
            Construct.end(body);
            return null;
        }
        speaks(player, body);
        SpokenWords.say(body, EverlastingOratory.pick(player, THERE_SAID), EverlastingOratory.SAID);
        EverlastingFxHigher.thereAppears(sl, body);
        Later.repeat(sl, 20, THERE_TICKS, tick -> {
            if (!body.isAlive() || body.isRemoved()) return false;
            speaks(player, body);
            LivingEntity hunter = Spells.nearest(Lure.drawn(body), body);
            if (hunter != null) Spells.faceNow(body, hunter.getEyePosition());
            EverlastingFxHigher.thereLives(sl, body);
            return true;
        });
        return body;
    }

    /** It is a mouth of theirs beside the Mouthpieces, and takes the place of none. */
    private static void speaks(ServerPlayer player, Mob body) {
        if (!Voice.isMouthpiece(body, player)) Voice.lend(player, body, Math.max(1, Construct.ticksLeft(body)), Integer.MAX_VALUE);
    }

    /** The body of thought they look at, or null. */
    static @Nullable LivingEntity lookedAt(ServerPlayer player, ServerLevel sl) {
        Vec3 eye = player.getEyePosition(), to = Spells.aimPoint(player, sl, THERE_RANGE + 1);
        return bodies(player).stream().filter(one -> one.level() == sl).filter(one -> {
            AABB box = one.getBoundingBox().inflate(LOOK_MISS + LOOK_MISS_FAR * one.distanceTo(player));
            return !box.contains(eye) && box.clip(eye, to).isPresent();
        }).min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    private static AbilityWheel.Result trade(ServerPlayer player, ServerLevel sl, LivingEntity body) {
        if (!canTrade(player, sl, body)) return Everlasting.refuse(player, "You cannot be there now.");
        if (!Spells.paySpirituality(player, TRADE_COST)) return AbilityWheel.Result.REFUSED;
        EverlastingRavings.casts(player);
        tradePlaces(player, sl, body);
        return AbilityWheel.Result.FREE;                                     // it is paid for already
    }

    private static boolean canTrade(ServerPlayer player, ServerLevel sl, LivingEntity body) {
        return Teleport.canGo(player) && Spells.fits(player, sl, body.position());
    }

    /** Which of the two was the thought. False when they cannot be there. */
    static boolean tradePlaces(ServerPlayer player, ServerLevel sl, LivingEntity body) {
        Vec3 mine = player.position(), its = body.position();
        if (!canTrade(player, sl, body)) return false;
        player.stopRiding();
        body.setPos(mine.x, mine.y, mine.z);
        if (!Teleport.of(player).fallGuard(40).go(sl, its)) {
            body.setPos(its.x, its.y, its.z);
            return false;
        }
        body.setYRot(player.getYRot());
        EverlastingFxHigher.tradePlaces(sl, mine, its);
        return true;
    }

    /** From Sequence 3: whoever was killed here was the thought. They stand where it stood, as well as they were before the blow. */
    @Override
    public boolean dying(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || !Everlasting.isEverlasting(player, Everlasting.MESSENGER)) return false;
        Mob body = bodies(player).stream().filter(one -> one.isAlive() && one.level() == sl).min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (body == null || !DeathSaves.check(player, event.getSource()).rules(Decree.Rule.STAND_INS).claim()) return false;
        Vec3 died = player.position(), there = body.position();
        Construct.end(body);
        DeathSaves.undoBlow(player);
        player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * KEPT_HEALTH));
        player.clearFire();
        DeathSaves.grace(player, DeathSaves.GRACE);
        if (Teleport.canGo(player)) Teleport.of(player).fallGuard(40).go(sl, there);
        DIED_THERE.put(player.getUUID(), sl.getGameTime() + AFTER_DEATH);
        EverlastingFxHigher.tradePlaces(sl, died, player.position());
        Spells.tell(player, Component.literal("The one who died was only a thought. You are here."));
        return true;
    }

    // =========================
    // You Are Only a Thought
    // =========================

    static AbilityWheel.Result onlyAThought(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, THOUGHT_RANGE);
        if (target == null) return Everlasting.refuse(player, "Look at an enemy.");
        String why = whyItIsSure(player, target);
        if (!why.isEmpty()) return Everlasting.refuse(player, why);
        return doubt(player, sl, target) ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "It cannot be talked out of itself now.");
    }

    /** Why this one cannot be made to doubt, or "". */
    static String whyItIsSure(LivingEntity caster, LivingEntity target) {
        if (!Resonance.hasMind(caster, target)) return "There is no mind in it that could doubt.";
        if (Disbelief.isDoubting(target)) return "It doubts already.";
        int now = (int) Resonance.of(caster, target);
        return Resonance.atLeast(caster, target, Resonance.Stage.MOVED) ? "" : "It is not Moved yet: " + now + " of " + Math.round(Resonance.Stage.MOVED.from) + " Resonance.";
    }

    /** For 10 seconds it doubts that it exists. False when it cannot. */
    static boolean doubt(LivingEntity caster, ServerLevel sl, LivingEntity target) {
        boolean boss = Spells.isBoss(target);
        boolean doubts = Disbelief.of(target, caster).lasts(THOUGHT_TICKS).weaker(THOUGHT_WEAKER).drain(boss ? THOUGHT_DRAIN_BOSS : THOUGHT_DRAIN)
                .vanishes(boss ? NEVER_UNDER_BOSS : NEVER_UNDER).believers(BELIEVERS, 0.5f)
                .onBeat(believers -> {
                    for (LivingEntity one : believers.subList(0, Math.min(BELIEVERS_SHOWN, believers.size()))) EverlastingFxHigher.believedIn(sl, target, one);
                })
                .onVanish(() -> EverlastingFxHigher.neverThere(sl, target))
                .start();
        if (!doubts) return false;
        SpokenWords.say(caster, EverlastingOratory.pick(caster, THOUGHT_SAID), EverlastingOratory.SAID);
        EverlastingFxHigher.onlyAThought(sl, target, THOUGHT_TICKS);
        if (target instanceof ServerPlayer player) Spells.tell(player, Component.literal("You are not sure any more that you are here. Stay close to someone who believes in you."));
        return true;
    }

    // =========================
    // Materialism
    // =========================

    static AbilityWheel.Result materialism(ServerPlayer player, ServerLevel sl) {
        onlyMatter(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Round them, and staying there. From Sequence 2 a player is no matter any more: it is brief, and throws them out. */
    static void onlyMatter(LivingEntity caster, ServerLevel sl) {
        boolean expels = caster instanceof Player && Beyonder.hasSequence(caster, Everlasting.ATTENDANT);
        int ticks = expels ? MATTER_BRIEF : MATTER_TICKS;
        Vec3 from = caster.position(), centre = Spells.groundUnder(caster, sl, caster);
        SpokenWords.say(caster, EverlastingOratory.pick(caster, MATTER_SAID), EverlastingOratory.SAID);
        if (expels) expel((ServerPlayer) caster, sl, from);                  // before it is there: nobody blinks out of it
        PlainField.at(centre, MATTER_RADIUS).height(MATTER_HEIGHT).lasts(ticks).abilities(MATTER_ABILITIES).blows(MATTER_BLOWS).noTeleports().withers(MATTER_WITHERS)
                .onFizzle(at -> EverlastingFxHigher.materialismHolds(sl, at))
                .onEnd(() -> hideTimer(caster, MATTER))
                .open(caster, sl, MATTER);
        EverlastingFxHigher.materialism(sl, centre, MATTER_RADIUS, ticks);
        timer(caster, MATTER, "Only matter", ticks);
        EverlastingRavings.add(caster, MATERIALISM_RAVINGS);
    }

    /** 16 blocks where they look, or as far as there is room, unhurt. */
    private static void expel(ServerPlayer player, ServerLevel sl, Vec3 from) {
        DeathSaves.grace(player, EXPELLED_SAFE);
        if (!Teleport.canGo(player)) return;
        Vec3 look = Spells.flatLook(player), to = Spells.blinkSpot(player, sl, EXPELLED);
        Vec3 flat = Spells.freeSpotNear(player, sl, from, look, EXPELLED);    // looking at their feet they still fly
        if (to == null || flat != null && flat.distanceToSqr(from) > to.distanceToSqr(from)) to = flat;
        if (to == null) return;
        player.stopRiding();
        if (Teleport.of(player).fallGuard(60).go(sl, to)) EverlastingFxHigher.expelled(sl, from, to);
    }

    /** What it does, and from Sequence 2 what else ('player' is null in the guide). */
    static String materialismDescription(@Nullable ServerPlayer player) {
        String what = "Within " + (int) MATTER_RADIUS + " blocks only matter counts: every ability does 70% less there, yours too, plain blows do 25% more, nobody teleports, and conjured things wither. 50 Ravings fall silent. ";
        String stays = "It lasts " + MATTER_TICKS / 20 + " seconds and stays where you cast it.";
        String expels = "it lasts only " + MATTER_BRIEF / 20 + " seconds and throws you out unhurt, " + (int) EXPELLED + " blocks where you look.";
        if (player == null) return what + stays + " From Sequence 2 there is no matter left in you: " + expels;
        return what + (Beyonder.hasSequence(player, Everlasting.ATTENDANT) ? "There is no matter left in you: " + expels : stays);
    }

    // =========================
    // Zeno's Paradox
    // =========================

    static AbilityWheel.Result zenosParadox(ServerPlayer player, ServerLevel sl) {
        return halfWay(player, sl, ZENO_TICKS) ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "Not now.");
    }

    /** For so long nothing that comes at it arrives, but whoever it strikes. */
    static boolean halfWay(LivingEntity caster, ServerLevel sl, int ticks) {
        if (!HalfWay.around(caster, ZENO_RADIUS).lasts(ticks).onHeld(thing -> EverlastingFxHigher.zenoHolds(sl, thing)).onEnd(() -> hideTimer(caster, ZENO)).start()) return false;
        SpokenWords.say(caster, EverlastingOratory.pick(caster, ZENO_SAID), EverlastingOratory.SAID);
        EverlastingFxHigher.zeno(sl, caster, ticks);
        timer(caster, ZENO, "Half the way", ticks);
        return true;
    }

    // =========================
    // Stoicism
    // =========================

    static AbilityWheel.Result stoicism(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, STOIC_RANGE);
        if (friend != null && Construct.isBuilt(friend)) friend = null;       // a body of thought has nothing to bear
        LivingEntity who = friend == null ? player : friend;
        if (Owed.isKept(who)) return Everlasting.refuse(player, who == player ? "You feel nothing already." : "It feels nothing already.");
        if (Owed.isPaying(who)) return Everlasting.refuse(player, (who == player ? "You still have" : "It still has") + " the last pain to feel.");
        return bear(player, sl, who) ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "Not now.");
    }

    /** For 12 seconds this one feels no blow. False when it cannot be. */
    static boolean bear(LivingEntity caster, ServerLevel sl, LivingEntity who) {
        boolean calm = Owed.keep(who, STOIC, STOIC_TICKS).share(STOIC_SHARE).over(STOIC_PAYS).unshaken()
                .onNoted(amount -> EverlastingFxHigher.stoicismNotes(sl, who))
                .onDue(sum -> {
                    hideTimer(who, STOIC);
                    if (sum <= 0.01f) return;
                    EverlastingFxHigher.stoicismDue(sl, who, STOIC_PAYS);
                    Spells.tell(who, Component.literal("Now you feel it: " + Math.round(sum) + " damage comes due."));
                })
                .onPaid(() -> hideTimer(who, STOIC))
                .start();
        if (!calm) return false;
        Fear.end(who);
        Madness.clear(who);
        SpokenWords.say(caster, EverlastingOratory.pick(caster, STOIC_SAID), EverlastingOratory.SAID);
        EverlastingFxHigher.stoicism(sl, who, STOIC_TICKS);
        timer(who, STOIC, "Stoicism", STOIC_TICKS);
        EverlastingRavings.add(caster, STOICISM_RAVINGS);
        return true;
    }

    // =========================
    // Nihilism
    // =========================

    static AbilityWheel.Result nihilism(ServerPlayer player, ServerLevel sl) {
        return nothingMatters(player, sl) > 0 ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "No enemy hears you.");
    }

    /** To every enemy that hears it. How many do. */
    static int nothingMatters(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> hearing = Voice.enemiesHearing(caster, sl, NIHIL_RANGE).stream().filter(one -> Resonance.hasMind(caster, one)).toList();
        if (hearing.isEmpty()) return 0;
        SpokenWords.say(caster, EverlastingOratory.pick(caster, NIHIL_SAID), EverlastingOratory.SAID);
        EverlastingFxHigher.nihilism(sl, caster, Voice.reach(caster, NIHIL_RANGE));
        for (LivingEntity one : hearing) hollow(sl, one);
        EverlastingRavings.add(caster, NIHILISM_RAVINGS);
        return hearing.size();
    }

    private static void hollow(ServerLevel sl, LivingEntity one) {
        Dispel.boons(one);
        Dispel.statuses(one);
        if (one.getAbsorptionAmount() > 0) one.setAbsorptionAmount(0);
        if (one instanceof Mob mob && mob.getTarget() != null) {
            LivingEntity hunted = mob.getTarget();
            LoseTrack.forget(mob, hunted);
            LoseTrack.ignore(mob, hunted, NIHIL_FORGETS, NIHIL_KNOWS);
        }
        NoHeal.apply(one, NIHIL_TICKS);
        HOLLOW.put(one.getUUID(), sl.getGameTime() + NIHIL_TICKS);
        EverlastingFxHigher.nihilismOn(sl, one, NIHIL_TICKS);
        Spells.tell(one, Component.literal("What for? For " + NIHIL_TICKS / 20 + " seconds nothing heals you, and your abilities cost twice as much."));
    }

    /** Nothing means anything to it now. */
    static boolean isHollow(LivingEntity one) {
        return !HOLLOW.isEmpty() && !one.level().isClientSide() && HOLLOW.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime();
    }

    /** What it has begun goes on; for something new it lacks the will half of the time. */
    private static boolean isAtALoss(Mob mob) {
        return isHollow(mob) && (mob.level().getGameTime() / NIHIL_WINDOW + mob.getId()) % 2 == 0 && Performance.of(mob) == null && Song.of(mob) == null;
    }

    // =========================
    // Moments
    // =========================

    private static void timer(LivingEntity who, String name, String label, int ticks) {
        if (who instanceof Player player) HudTimer.show(player, name, label, ticks, EverlastingFx.LILAC & 0xFFFFFF);
    }

    private static void hideTimer(LivingEntity who, String name) {
        if (who instanceof Player player) HudTimer.hide(player, name);
    }

    @Override
    public void serverTick(long time) {
        if (time % 100 != 0) return;
        HOLLOW.values().removeIf(until -> until <= time);
        DIED_THERE.values().removeIf(until -> until <= time);
    }

    @Override
    public void died(LivingDeathEvent event) {
        HOLLOW.remove(event.getEntity().getUUID());
    }

    @Override
    public void clearState(Player player) {
        HOLLOW.remove(player.getUUID());
        Construct.endAll(player, THERE);
        PlainField.close(player, MATTER);
        HalfWay.stop(player);
        Disbelief.end(player);
        if (Owed.isKept(player, STOIC)) Owed.callIn(player);
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override
    public void stops() {
        HOLLOW.clear();
        DIED_THERE.clear();
    }
}
