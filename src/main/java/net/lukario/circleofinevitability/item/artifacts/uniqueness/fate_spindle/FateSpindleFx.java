package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Everything The Fate Spindle looks and sounds like in the world (part 9): one method for each moment, called on the server by
 * the part whose moment it is. All of it is looks: nothing here hurts, moves or changes anyone, and a call with null or on
 * the client does nothing.
 *
 * The names are final; the bodies are being drawn (part 9). A moment that has no method: ask for it in the contract's notes.
 */
public final class FateSpindleFx {

    /** The three women, as Turning.Lady.ordinal(). */
    public static final int GATHERER = 0, WEAVER = 1, JUDGE = 2;

    private FateSpindleFx() {}

    // =========================
    // The spindle itself: unsealing and sealing (part 1)
    // =========================

    /** The eye opens and the threads come loose. The three women step out behind the bearer (ladiesStand follows by itself). */
    public static void unsealed(Player player) {}

    /** It is being sealed: the threads wind back on and the eye closes for so long. */
    public static void sealingBegins(Player player, int ticks) {}

    /** It would not be sealed: a fight is still on. */
    public static void sealingBroken(Player player) {}

    /** The eye is closed; the women are gone. */
    public static void sealed(Player player) {}

    /** Another power was picked in the list: a thread runs once round the spindle. Only the bearer. */
    public static void picked(Player player) {}

    /** A power that could not be cast (no target, cooldown, silenced): a slack thread. Only the bearer. */
    public static void fails(Player player) {}

    // =========================
    // Threads and sight (part 2)
    // =========================

    /** A thread of this foe was drawn onto the spindle; the bearer now holds 'now' of at most 'max'. */
    public static void threadGathered(Player player, LivingEntity foe, int now, int max) {}

    /** So many threads of this foe were used up. */
    public static void threadsSpent(Player player, LivingEntity foe, int used) {}

    /** Fate Prying: the bearer looks along every thread near. */
    public static void pryingBegins(Player player, double radius, int ticks) {}

    /** One line of it, only for this viewer: from a hunter to what it goes after (red when that is the viewer, silver otherwise). */
    public static void pryingLine(ServerPlayer viewer, LivingEntity hunter, Entity prey, int ticks) {}

    /** Fate Sensation: a shiver before a big hit (danger 0..1) from there. Only the bearer. */
    public static void sensation(ServerPlayer player, @Nullable Vec3 from, float danger) {}

    /** Danger Premonition: this one, or this shot, is aimed at the bearer. Only the bearer sees it glow. */
    public static void premonition(ServerPlayer player, Entity aimer, int ticks) {}

    /** Read Ahead: the blow misses, one thread of the striker is used up. */
    public static void readAhead(Player player, LivingEntity striker) {}

    /** Fated Meeting: a foe that fled is brought back. */
    public static void fatedMeeting(Player player, LivingEntity foe, Vec3 from, Vec3 to) {}

    // =========================
    // Weaving (part 3)
    // =========================

    /** Fate Weaving: a fate is woven into it, on the spindle and round the foe. */
    public static void weavingBegins(Player player, LivingEntity foe) {}

    /** A When + Then was laid on someone (also by the Weaver's sewing blows). */
    public static void weaveLaid(Player player, LivingEntity on, boolean good) {}

    /** A weave came true. */
    public static void weaveCameTrue(Player player, LivingEntity on, boolean good) {}

    /** The fate that falls from the sky: a warning on the ground, then the blow after so many ticks. */
    public static void skyFalls(Player player, Vec3 ground, int ticks) {}

    /** The fate that burns. */
    public static void catchesFire(Player player, LivingEntity foe) {}

    /** The fate that strikes from the sky (the bolt itself is the caller's). */
    public static void lightning(Player player, LivingEntity foe) {}

    /** Web of Fate: these share their damage for so long. */
    public static void web(Player player, List<? extends LivingEntity> caught, int ticks) {}

    /** A blow on one ran along the web to the others. */
    public static void webShares(LivingEntity from, List<? extends LivingEntity> to) {}

    /** This one is no longer in the web. */
    public static void webEnds(LivingEntity one) {}

    /** Tangle: what one does the other suffers. */
    public static void tangled(Player player, LivingEntity one, LivingEntity other, int ticks) {}

    /** The knot pulled: one did something and the other suffered it. */
    public static void tangleTells(LivingEntity one, LivingEntity other) {}

    /** Tangle: the next death near is tied to this foe. */
    public static void tangledToDeath(Player player, LivingEntity foe, int ticks) {}

    /** That death came: it runs along the thread. */
    public static void tangledDeathComes(LivingEntity died, LivingEntity foe) {}

    /** A tangle came undone. */
    public static void tangleEnds(LivingEntity one) {}

    /** Scar the Past: an old wound opens in it. */
    public static void scarred(Player player, LivingEntity foe, int ticks) {}

    /** It was hit from behind, into the scar. */
    public static void scarStruck(Player player, LivingEntity foe) {}

    /** The scar is gone. */
    public static void scarFades(LivingEntity foe) {}

    // =========================
    // The Turning (part 4)
    // =========================

    /** The three women stand behind the bearer (call it when the spindle is unsealed in hand; it goes on until ladiesLeave). */
    public static void ladiesStand(Player player) {}

    /** They fade. */
    public static void ladiesLeave(Player player) {}

    /** This woman steps forward and is lit: GATHERER, WEAVER or JUDGE (Turning.Lady.ordinal()); round 0..5. */
    public static void ladyLeads(Player player, int lady, int round) {}

    /** A piece of her work is done, 'done' of 'of'. */
    public static void ladyWorks(Player player, int lady, int done, int of) {}

    /** A full round: every gift is stronger now. */
    public static void roundTurns(Player player, int round) {}

    /** The small River of Fate runs round the bearer; call it when it starts, it follows them until riverEnds. */
    public static void river(Player player, double radius) {}

    /** Where it drifts now (the bearer's look). Any time; cheap. */
    public static void riverFlow(Player player, Vec3 flow) {}

    /** The river pulled a thread out of a foe. */
    public static void riverTakes(Player player, LivingEntity foe) {}

    /** The river healed a friend. */
    public static void riverHeals(Player player, LivingEntity friend) {}

    /** It runs dry. */
    public static void riverEnds(Player player) {}

    /** A blow sewed a random weave into the foe (weaveLaid is called too). */
    public static void blowSews(Player player, LivingEntity foe) {}

    // =========================
    // The Edicts (part 5)
    // =========================

    /** The bearer opens the page an Edict is written on. */
    public static void edictOpens(Player player) {}

    /** The Edict is law: the words are spoken to everyone in range and hang as threads over the bearer (slot 0..2) for so long. */
    public static void edictSpoken(Player player, int slot, String words, double radius, int ticks, boolean everyone) {}

    /** Someone broke it for the 'times'-th time of 'of' and the law answers with this Then (its id). */
    public static void edictStruck(Player player, LivingEntity breaker, String then, int times, int of) {}

    /** Broken three times: the Judge's blade comes down on the breaker. */
    public static void edictPunishes(Player player, LivingEntity breaker) {}

    /** A law that blesses came true on this one (the bearer or a friend, or a foe under a law for everyone), with this Then (its id). */
    public static void edictBlesses(Player player, LivingEntity blessed, String then) {}

    /** This Edict no longer stands. */
    public static void edictEnds(Player player, int slot) {}

    /** The bearer broke their own Edict. */
    public static void edictBindsWriter(Player player) {}

    // =========================
    // Escaping death (part 6)
    // =========================

    /** False Death: the bearer drops dead there and is gone. */
    public static void falseDeath(Player player, Vec3 body) {}

    /** They are seen again. */
    public static void falseDeathEnds(Player player) {}

    /** Prepared Death: the killing blow took a false one; the bearer stands elsewhere. */
    public static void preparedDeath(Player player, Vec3 died, Vec3 stands) {}

    /** The Fork: this moment is marked for so long. */
    public static void forkMarked(Player player, int ticks) {}

    /** Time forks back: from here to there. byDeath: a killing blow took it. */
    public static void forkTaken(Player player, Vec3 from, Vec3 to, boolean byDeath) {}

    /** The mark went unused. */
    public static void forkFades(Player player) {}

    /** The fate anchor is set here. */
    public static void anchorSet(Player player, Vec3 at) {}

    /** It shows itself to its owner for a second (call it once a second while they are near). */
    public static void anchorBeat(ServerPlayer viewer, Vec3 at) {}

    /** Eternal Life: they died, and return after so long. */
    public static void eternalLifeBegins(Player player, Vec3 died, int ticks) {}

    /** They step out of the river at the anchor. */
    public static void eternalLifeReturns(Player player, Vec3 at) {}

    // =========================
    // Music and bending (part 7)
    // =========================

    /** Fate Symphony: R is held, the music rises for so long. */
    public static void symphonyBegins(Player player, int ticks) {}

    /** It is played back at the foe. */
    public static void symphonyPlays(Player player, LivingEntity foe) {}

    /** Let go too early. */
    public static void symphonyBroken(Player player) {}

    /** Grand Symphony: it begins and goes with the bearer. */
    public static void grandBegins(Player player, double radius) {}

    /** Movement 1, 2 or 3 in the colour of the leading woman (-1: none). */
    public static void grandMovement(Player player, int movement, double radius, int lady) {}

    /** The last movement. */
    public static void grandCrescendo(Player player, double radius, int lady) {}

    /** It is over. */
    public static void grandEnds(Player player, boolean broken) {}

    /** Words of Fate: it freezes in fear for so long. */
    public static void wordOfFate(Player player, LivingEntity foe, int ticks) {}

    /** The bearer is silenced for it. */
    public static void silenced(Player player, int ticks) {}

    /** They can speak again. */
    public static void silenceEnds(Player player) {}

    /** Fatebender: the two fates changed places. */
    public static void fatesSwapped(Player player, LivingEntity foe) {}

    /** New Fate: three futures lie open. */
    public static void threeFates(Player player) {}

    /** One was taken (its name). */
    public static void newFate(Player player, String fate, int ticks) {}

    /** It has been lived. */
    public static void newFateEnds(Player player) {}

    // =========================
    // Judgement (part 8)
    // =========================

    /** Blade of Fate, the sealed power: one huge cut. */
    public static void bladeOfFate(Player player, LivingEntity foe) {}

    /** So many blessings were cut from it. */
    public static void blessingsCut(LivingEntity foe, int count) {}

    /** Nothing heals it for so long. */
    public static void noHealing(LivingEntity foe, int ticks) {}

    /** While the Judge leads: her blade is in the bearer's hand until bladeAway. */
    public static void bladeInHand(Player player) {}

    /** A blow with it. */
    public static void bladeSwings(Player player, LivingEntity foe) {}

    /** It is gone from the hand. */
    public static void bladeAway(Player player) {}

    /** A judgement: 'ends' when it was the end of the foe. */
    public static void judged(Player player, LivingEntity foe, boolean ends) {}

    /** The Last Edict: its end is named (dies, sleeps, leaves, serves, forgiven) and comes after so long. */
    public static void lastEdictNamed(Player player, LivingEntity foe, String end, int ticks) {}

    /** It comes. */
    public static void lastEdictComes(Player player, LivingEntity foe, String end) {}

    /** It will not come. */
    public static void lastEdictUndone(LivingEntity foe) {}

    // =========================
    // Prices (part 10). Most of these only the bearer sees and hears
    // =========================

    /** Fate Debt grew to this fraction (0..1) of full. */
    public static void debtGrows(Player player, float fraction) {}

    /** A strong kill paid some of it back. */
    public static void debtPaid(Player player, float fraction) {}

    /** It is full: Fate collects after so long. Everyone hears it. */
    public static void debtCalls(Player player, int ticks) {}

    /** One second of that countdown. */
    public static void debtTick(Player player, int secondsLeft) {}

    /** Fate collects. */
    public static void debtCollected(Player player) {}

    /** Fate's Backlash took so much health. */
    public static void backlash(Player player, float health) {}

    /** Half a heart of max health is torn away. */
    public static void heartTorn(Player player) {}

    /** Slept without the spindle: they are back. */
    public static void heartsMended(Player player) {}

    /** The bearer tried to sleep. */
    public static void dreamless(Player player) {}

    /** Blind Musician: dark for so long. */
    public static void blind(Player player, int ticks) {}

    /** The Weaver leads: only outlines far away, on or off. */
    public static void eyeless(Player player, boolean on) {}

    /** A Fated Hunter comes for the bearer. */
    public static void hunterComes(Player player, LivingEntity hunter) {}

    /** A Fated Hunter's time is up, or it lost its prey: it fades where it stands (it is gone right after). */
    public static void hunterLeaves(LivingEntity hunter) {}

    /** It stopped working for this player (put away, death, logout, another world): everything of it ends at once. */
    public static void ended(Player player) {}
}
