package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.GoodFortune;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * Woven fate: "when X happens to this one, then Y". Two halves, freely combined, laid on any living creature by any
 * other. A trap that waits in someone's future, a blessing that wakes when it is needed, a curse with a condition, an
 * artifact that answers a blow. Works for every Pathway, artifact and mob, on players and mobs:
 *
 *   FateWeave.on(husk).by(player).when("strikes_me").then("sky").lay();        // once, within two minutes
 *
 *   FateWeave.Weave weave = FateWeave.on(friend).by(player)
 *           .when("half").then("heal")
 *           .times(3)                        // it may come true 3 times (default 1; 0 = as often as it happens)
 *           .lasts(3600)                     // ticks it waits (default LASTS)
 *           .every(100)                      // ticks at least between two times (default EVERY)
 *           .strength(1.5f)                  // half again as much of everything (default 1)
 *           .bossShare(.08f)                 // a boss loses 8% of its health at most to one blow of it (default: no such limit)
 *           .onTrue(h -> ...)                // it came true (h: who, by whom, what it was)
 *           .onEnd(end -> ...)               // it is over, and why; exactly once
 *           .lay();                          // null: the target is dead, or immune
 *
 *   FateWeave.of(target)      FateWeave.byWeaver(weaver)      FateWeave.count(target)
 *   FateWeave.unpick(weave)                  // taken out again
 *   FateWeave.clear(target)                  // everything woven into it is gone (a cleansing, a slipped fate)
 *   FateWeave.sentence(when, then, "the Husk", false, false)     // "When the Husk strikes me, the sky falls on it."
 *
 * "Me" in the words is always the weaver. The same When and Then laid by the same weaver on the same target again
 * replaces the older one.
 *
 * A new When is one line, once, in a static block. Its words name the target as {it} and {its}; the second text is for
 * a weaver who lays it on themself (null: it makes no sense there); then a tooltip, the icon (under textures/gui/), and
 * how much it takes off a price (1: it is sure to happen soon; 0.7: it may never). Asked with a check every CHECK_EVERY
 * ticks, it comes true when the check turns from false to true:
 *
 *   FateWeave.addWhen(new When("burns", "{it} burns", "I burn", "It is on fire.", "my_pathway/when_burns", 0.9f,
 *           (weave, who, sl) -> who.isOnFire()));
 *
 * or told by an event of yours, without a check. "other" is who else had a part in it (or null):
 *
 *   FateWeave.addWhen(new When("prays", "{it} prays", "I pray", "At any altar.", "my_pathway/when_prays", 0.8f, null));
 *   Worship.onPrayer((player, deity) -> FateWeave.tell(player, "prays", null));
 *
 * A new Then is one line too: words, words for oneself (null: not for oneself), tooltip, icon, price in spirituality,
 * whether it is good for the target, the Sequence that can weave it, and what happens. True when it did; false (it could
 * not take hold) does not use the weave up, it waits for the next time:
 *
 *   FateWeave.addThen(new Then("burn", "{it} burns", null, "8 seconds of fire.", "my_pathway/then_burn", 22000, false, 3,
 *           h -> { h.target.igniteForSeconds(8 * h.strength); return true; }));
 *
 * Every When and Then added this way shows on the Eternal Edict Pathway's Loom. A half that should not (an artifact's own)
 * is kept in a field and handed to the builder itself: .when(MY_WHEN).then(MY_THEN).
 *
 * The Happening 'h' knows the weaver, the target, the other, the level, the strength, and, when it was a blow that did
 * it, how hard it was (h.blow) and how to stop it (h.stopBlow()).
 *
 * The weaver answers for all damage. While the weaver is gone (logged out, dead, in an unloaded chunk) nothing comes true,
 * and after WEAVER_GONE ticks of that the weave ends. An unloaded target is waited for. The target's death ends it: a
 * When with the id DIES hears of it first. Nothing woven makes itself happen again while it is happening.
 *
 * The helper has no looks of its own: FateWeave.addListener hears when one is laid, comes true or ends, and
 * FateWeave.addLook("sky", ...) draws what a Then needs drawn. Prices, limits and who may weave are the caller's;
 * the Eternal Edict Pathway's Loom (EternalEdictLoom) is the example. Kept in memory only: a restart unravels everything.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FateWeave {

    /** What a weave waits, and the least time between two times it comes true, unless it says otherwise (ticks). */
    public static final int LASTS = 2400, EVERY = 40;
    /** How often the Whens with a check are asked. */
    public static final int CHECK_EVERY = 5;
    /** A weave whose weaver has been gone this long comes apart. */
    public static final int WEAVER_GONE = 6000;
    /** The id for a When about the target's own death (none is built in): told before the weaves on it end. */
    public static final String DIES = "dies";

    public static final double RUNS = 2.5, CARRIED = 20;        // blocks away from the weaver in a second; more than the second is no running
    public static final int STILL_TICKS = 60, TIME_TICKS = 200;
    public static final double NEAR = 10;                       // "something dies near it"
    public static final double LOOK_RANGE = 32, LOOK_ANGLE = 8;

    public static final int SKY_TICKS = 20;
    public static final double SKY_RADIUS = 3;
    public static final float SKY_DAMAGE = 120, SKY_BESIDE = 60, GROUND_DAMAGE = 50, OWN_BLOW_LEAST = 60, OWN_BLOW_MOST = 150;
    public static final float FAILED_DAMAGE = 60, WOUND_DAMAGE = 20, WOUND_PER_SECOND = 7, WOUND_OPEN = 0.25f, BROUGHT_DAMAGE = 40;
    public static final float HEART_SHARE = 0.25f, HEART_MOST = 120;
    public static final int GROUND_TICKS = 80, DISARM_TICKS = 120, FAILS_TICKS = 120, SLEEP_TICKS = 120, FEAR_TICKS = 120;
    public static final int WOUND_TICKS = 200, BETRAY_TICKS = 200, BROUGHT_TICKS = 40, HEART_TICKS = 30, OWN_BLOWS_TICKS = 200;
    /** How far "its allies" reaches. */
    public static double ALLIES = 16;
    public static final float HEAL = 40, SHIELD = 30, LUCK = 6, LIVE_HEALTH = 0.2f;
    public static final int LIVE_TICKS = 200, LIVE_GRACE = 30, SHIELD_TICKS = 300, STUMBLE_TICKS = 50;
    private static final String LIVE = "spellkit_weave_live", SHIELD_NAME = "spellkit_weave_shield";

    // =========================
    // The two halves
    // =========================

    /** Whether it is so now. Asked every CHECK_EVERY ticks; it comes true when this turns from false to true. */
    @FunctionalInterface
    public interface Check {
        boolean isSo(Weave weave, LivingEntity who, ServerLevel sl);
    }

    /** What happens. True when it did; false leaves the weave waiting for the next time. */
    @FunctionalInterface
    public interface Action {
        boolean happen(Happening h);
    }

    /**
     * One "when". words: "{it} strikes me"; selfWords: "I strike anyone", or null when it cannot be laid on oneself;
     * rarity: its part of the price (0.7 to 1); check: null when an event tells it; begins: what is so already when the
     * weave is laid does not count, it has to begin.
     */
    public record When(String id, String words, @Nullable String selfWords, String tip, String icon, float rarity, @Nullable Check check, boolean begins) {
        public When(String id, String words, @Nullable String selfWords, String tip, String icon, float rarity, @Nullable Check check) {
            this(id, words, selfWords, tip, icon, rarity, check, false);
        }
    }

    /** One "then". sequence: the weakest Sequence that can weave it (the caller asks); good: it helps the target. */
    public record Then(String id, String words, @Nullable String selfWords, String tip, String icon, int price, boolean good, int sequence, Action action) {}

    private static final Map<String, When> WHENS = new LinkedHashMap<>();
    private static final Map<String, Then> THENS = new LinkedHashMap<>();

    /** Once, in a static block. The same id again replaces the old one. */
    public static void addWhen(When when) {
        WHENS.put(when.id, when);
    }

    /** Once, in a static block. The same id again replaces the old one. */
    public static void addThen(Then then) {
        THENS.put(then.id, then);
    }

    public static Collection<When> whens() { return Collections.unmodifiableCollection(WHENS.values()); }
    public static Collection<Then> thens() { return Collections.unmodifiableCollection(THENS.values()); }
    public static @Nullable When when(String id) { return WHENS.get(id); }
    public static @Nullable Then then(String id) { return THENS.get(id); }

    private static void when(String id, String words, @Nullable String selfWords, String tip, double rarity, @Nullable Check check) {
        addWhen(new When(id, words, selfWords, tip, "blade_of_fate/when_" + id, (float) rarity, check));
    }

    private static void bad(String id, String words, String tip, int price, int sequence, Action action) {
        addThen(new Then(id, words, null, tip, "blade_of_fate/then_" + id, price, false, sequence, action));
    }

    private static void good(String id, String words, String selfWords, String tip, int price, Action action) {
        addThen(new Then(id, words, selfWords, tip, "blade_of_fate/then_" + id, price, true, 3, action));
    }

    static {
        when("strikes_me", "{it} strikes me", null, "Its blow, shot or power lands on you.", 1, null);
        when("strikes", "{it} strikes anyone", "I strike anyone", "A blow, shot or power, on whomever.", 1, null);
        when("power", "{it} uses a power", "I use a power", "An ability, a shot, a spell, or a burning fuse.", 0.95, FateWeave::usesPower);
        when("half", "{it} falls below half health", "I fall below half health", "It counts at once if it is so already.", 0.95,
                (w, who, sl) -> who.getHealth() < who.getMaxHealth() / 2);
        when("runs", "{it} runs", "I run", "Quickly away from the weaver, or anywhere if it is the weaver.", 0.9, FateWeave::runs);
        when("healed", "{it} is healed", "I am healed", "By anything: food, a potion, a power, its own body.", 0.9, null);
        when("jumps", "{it} leaves the ground", "I leave the ground", "A jump, a fall, flying.", 0.95,
                (w, who, sl) -> !who.onGround() && !who.isPassenger() && !who.isInWater());
        when("still", "{it} stands still", "I stand still", "For 3 seconds.", 0.95, FateWeave::standsStill);
        when("death_near", "something dies near {it}", "something dies near me", "Anything alive, within 10 blocks.", 0.85, null);
        when("kills", "{it} kills", "I kill", "Anything at all.", 0.8, null);
        when("looks", "{it} looks at me", null, "Straight at you, within 32 blocks.", 1, (w, who, sl) -> {
            LivingEntity weaver = w.weaver();
            return weaver != null && Gaze.lookingAt(who, weaver, LOOK_ANGLE, LOOK_RANGE);
        });
        when("time", "ten seconds pass", "ten seconds pass", "And each ten seconds after, if it may come true again.", 1, FateWeave::timePasses);
        addWhen(new When("night", "night falls", "night falls", "Dusk has to come first: a night that is here already does not count.",
                "blade_of_fate/when_night", 0.7f, (w, who, sl) -> sl.isDarkOutside() || Nocturnality.isForcedNight(who), true));
        when("sun", "{it} steps into the sun", "I step into the sun", "Daylight under the open sky. It counts at once if it stands there already.", 0.9,
                (w, who, sl) -> Spells.inDaylight(sl, who.blockPosition()));
        when("water", "{it} touches water", "I touch water", "Any water, rain too.", 0.85, (w, who, sl) -> who.isInWaterOrRain());

        bad("sky", "the sky falls on {it}", "A second later, on the place where it stands: 120 damage, and 60 to its friends within 3 blocks.", 39000, 3, FateWeave::skyFalls);
        bad("ground", "the ground takes {it}", "It is dragged under for 4 seconds, and takes 50 damage. What is too big is held fast.", 34000, 3, FateWeave::groundTakes);
        bad("disarm", "{its} weapon slips", "What it holds falls, and for 6 seconds it cannot pick anything up. Bare hands cannot strike for 3.", 24000, 3, FateWeave::weaponSlips);
        bad("self", "{its} blow turns back", "The blow it strikes lands on itself instead, half again as hard (60 to 150). If it is not striking then: its next 3 blows do.", 36000, 3, FateWeave::blowTurns);
        bad("backfire", "{its} power fails", "60 damage, and it has no powers for 6 seconds.", 32000, 3, FateWeave::powerFails);
        bad("sleep", "{it} sleeps", "6 seconds; two blows do not wake it.", 32000, 3,
                h -> Slumber.put(h.target, h.hold(SLEEP_TICKS), Slumber.Kind.DEEP));
        bad("fear", "{its} worst fear comes", "It flees from you for 6 seconds, and its mind strains.", 26000, 3, h -> {
            boolean afraid = Fear.apply(h.target, h.weaver, h.hold(FEAR_TICKS));
            int before = Madness.get(h.target);
            return Madness.add(h.weaver, h.target, 4) != before | afraid;
        });
        bad("wound", "a wound opens in {it}", "20 damage, 7 more each second for 10 seconds, and it takes 25% more from everyone.", 34000, 3, h -> {
            h.damage(WOUND_DAMAGE);
            if (!h.target.isAlive()) return true;
            Bleeding.apply(h.target, h.weaver, WOUND_TICKS, Math.min(WOUND_PER_SECOND * h.strength, h.most(h.target) / (WOUND_TICKS / 20f)));
            Vulnerable.add(h.target, WOUND_OPEN, WOUND_OPEN, WOUND_TICKS);
            return true;
        });
        bad("betray", "{its} allies turn on {it}", "Its servants, and up to 6 creatures within 16 blocks of it, fight it for 10 seconds. It waits until there is someone.", 30000, 3, FateWeave::alliesTurn);
        bad("brought", "{it} is brought to me", "It stands before you, held for 2 seconds. What cannot be moved takes 40 damage instead.", 26000, 3, FateWeave::brought);
        bad("heart", "{its} heart stops", "A quarter of its full health, 120 at most, through everything. A boss does not die of it.", 45000, 2, FateWeave::heartStops);

        good("heal", "{it} is healed", "I am healed", "40 health.", 30000, h -> !Support.blocked(h.weaver, h.target) && Healing.apply(h.weaver, h.target, HEAL * h.strength) > 0);
        good("live", "{it} does not die", "I do not die", "For 10 seconds after, a killing blow leaves a fifth of all health.", 38000, FateWeave::doesNotDie);
        good("step", "{it} steps away", "I step away", "To the safest place within 12 blocks.", 22000, FateWeave::stepsAway);
        good("luck", "good luck finds {it}", "good luck finds me", "Six levels of good fortune, and a steady body now.", 24000, h -> {
            FortuneBars.add(h.target, FortuneBars.Bar.FORTUNE, LUCK * h.strength);
            GoodFortune.befall(h.target, GoodFortune.Boon.STEADY);
            return true;
        });
        good("shield", "a shield closes round {it}", "a shield closes round me", "It takes 30 damage, for 15 seconds.", 30000, h -> {
            ConjuredArmor.of(SHIELD_NAME).lasts(SHIELD_TICKS).absorption(SHIELD * h.strength).wear(h.target);
            return true;
        });
        good("stumble", "whoever did it stumbles", "whoever did it stumbles", "The enemy who had a part in it, or who hurt them last: 40 damage, and it can neither walk nor strike for 2.5 seconds.", 26000, FateWeave::stumbles);

        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (caster instanceof LivingEntity one) tell(one, "power", null);
        });
    }

    private FateWeave() {}

    // =========================
    // One weave
    // =========================

    /** Why a weave is over. */
    public enum End { FULFILLED, TIME, TARGET_DIED, WEAVER_GONE, UNPICKED }

    /** What a listener hears of. */
    public enum Moment { LAID, CAME_TRUE, ENDED }

    /** One sentence, laid on one creature. */
    public static final class Weave {
        private final UUID id = UUID.randomUUID(), targetId, weaverId;
        private final When when;
        private final Then then;
        private final MinecraftServer server;
        private final int times, every;
        private final float strength, bossShare;
        private final long until;
        private final @Nullable Consumer<Happening> onTrue;
        private final @Nullable Consumer<End> onEnd;
        private LivingEntity target, weaver;
        private int cameTrue;
        private long readyAt, goneSince;
        private @Nullable End end;
        private boolean happening, asked, was;
        private @Nullable Vec3 place;                           // what a check has seen, and when
        private long since;

        private Weave(Builder b, ServerLevel sl) {
            target = b.target;
            weaver = b.weaver;
            targetId = target.getUUID();
            weaverId = weaver.getUUID();
            when = b.when;
            then = b.then;
            server = sl.getServer();
            times = b.times;
            every = b.every;
            strength = b.strength;
            bossShare = b.bossShare;
            until = sl.getGameTime() + b.lasts;
            onTrue = b.onTrue;
            onEnd = b.onEnd;
        }

        public UUID id() { return id; }
        public UUID targetId() { return targetId; }
        public UUID weaverId() { return weaverId; }
        public When when() { return when; }
        public Then then() { return then; }
        public float strength() { return strength; }
        public boolean isOver() { return end != null; }
        /** How often it has come true. */
        public int cameTrue() { return cameTrue; }
        /** How often it may still come true (-1: as often as it happens). */
        public int timesLeft() { return times == 0 ? -1 : Math.max(0, times - cameTrue); }
        public int ticksLeft() { return isOver() ? 0 : (int) Math.max(0, until - now()); }

        /** Whom it is woven into, or null while it is nowhere to be found. */
        public @Nullable LivingEntity target() {
            LivingEntity one = find(server, targetId, target);
            if (one != null) target = one;
            return one;
        }

        /** Who wove it, or null while they are gone or dead. */
        public @Nullable LivingEntity weaver() {
            LivingEntity one = find(server, weaverId, weaver);
            if (one != null) weaver = one;
            return one != null && one.isAlive() ? one : null;
        }

        private long now() { return server.overworld().getGameTime(); }
    }

    /** Someone by id: the body known last if it is still in a world, else wherever they are now. */
    private static @Nullable LivingEntity find(MinecraftServer server, UUID id, LivingEntity last) {
        if (!last.isRemoved()) return last;
        LivingEntity player = server.getPlayerList().getPlayer(id);
        if (player != null) return player.isRemoved() ? null : player;
        for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) instanceof LivingEntity one && !one.isRemoved()) return one;
        return null;
    }

    /** One time a weave comes true: everything its Then needs to know. */
    public static final class Happening {
        public final Weave weave;
        public final LivingEntity weaver, target;
        /** Who else had a part in it: whom it struck, who healed it, what died. Null when nobody did. */
        public final @Nullable LivingEntity other;
        public final ServerLevel sl;
        public final float strength;
        /** How hard the blow is that made it come true (0: it was no blow). */
        public final float blow;
        private boolean stopped;

        private Happening(Weave weave, LivingEntity weaver, LivingEntity target, @Nullable LivingEntity other, ServerLevel sl, float blow) {
            this.weave = weave;
            this.weaver = weaver;
            this.target = target;
            this.other = other;
            this.sl = sl;
            this.strength = weave.strength;
            this.blow = blow;
        }

        /** The blow that made it come true does not land. */
        public void stopBlow() { stopped = blow > 0; }

        /** Damage to the target, times the strength of the weave, in the weaver's name. */
        public void damage(float amount) { damage(target, amount); }

        /** The same to someone else the weave catches. Nothing a weave does is a blow of its own: PassedOn. */
        public void damage(LivingEntity one, float amount) {
            DamageLimit.run(one, most(one), () -> PassedOn.run(() -> Spells.strike(weaver, one, amount * strength)));
        }

        /** The most one blow of this weave may take from this one: a share of a boss's full health (Builder.bossShare), else no limit. */
        public float most(LivingEntity one) {
            return weave.bossShare > 0 && Executions.isBoss(one) ? one.getMaxHealth() * weave.bossShare : Float.MAX_VALUE;
        }

        /** A hold on the target: longer the stronger the weave (half again at most), shorter on bosses and players. */
        public int hold(int ticks) { return Spells.holdLength(target, Math.round(ticks * Math.clamp(strength, 0.25f, 1.5f))); }
    }

    /** 'target' is null when it was nowhere to be found as the weave ended. */
    @FunctionalInterface
    public interface Listener {
        void heard(Weave weave, Moment moment, @Nullable LivingEntity target);
    }

    /** What a Then looks like where it happens; it lands after 'ticks'. */
    @FunctionalInterface
    public interface Look {
        void show(Happening h, Vec3 at, int ticks);
    }

    private static final Map<UUID, List<Weave>> WOVEN = new HashMap<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final Map<String, Look> LOOKS = new HashMap<>();
    private static final List<BiPredicate<LivingEntity, LivingEntity>> IMMUNE = new ArrayList<>();

    /** Once, in a static block: every weave as it is laid, comes true, and ends. */
    public static void addListener(Listener listener) { LISTENERS.add(listener); }

    /** Once, in a static block: the look of one Then ("sky" and "heart" ask for one). */
    public static void addLook(String then, Look look) { LOOKS.put(then, look); }

    /** Some have no fate to weave into. (weaver, target) */
    public static void addImmunity(BiPredicate<LivingEntity, LivingEntity> rule) { IMMUNE.add(rule); }

    /** Whether anything of this weaver's can be woven into this one. */
    public static boolean canLay(@Nullable LivingEntity weaver, @Nullable LivingEntity target) {
        if (weaver == null || target == null || !target.isAlive() || target.isRemoved() || target.isSpectator() || !(target.level() instanceof ServerLevel)) return false;
        for (var rule : IMMUNE) if (rule.test(weaver, target)) return false;
        return true;
    }

    // =========================
    // Laying
    // =========================

    public static Builder on(LivingEntity target) {
        return new Builder(target);
    }

    public static final class Builder {
        private final LivingEntity target;
        private LivingEntity weaver;
        private When when;
        private Then then;
        private int times = 1, lasts = LASTS, every = EVERY;
        private float strength = 1, bossShare;
        private @Nullable Consumer<Happening> onTrue;
        private @Nullable Consumer<End> onEnd;

        private Builder(LivingEntity target) {
            this.target = target;
            this.weaver = target;
        }

        /** Who weaves it, and answers for it (default: the target itself). */
        public Builder by(LivingEntity weaver) { this.weaver = weaver; return this; }

        public Builder when(String id) {
            when = WHENS.get(id);
            if (when == null) throw new IllegalArgumentException("No such When: " + id);
            return this;
        }

        public Builder then(String id) {
            then = THENS.get(id);
            if (then == null) throw new IllegalArgumentException("No such Then: " + id);
            return this;
        }

        /** A half of your own that is not on the Loom (never given to addWhen). */
        public Builder when(When when) { this.when = when; return this; }

        /** A half of your own that is not on the Loom (never given to addThen). */
        public Builder then(Then then) { this.then = then; return this; }

        /** How often it may come true; 0: as often as it happens, as long as it lasts. */
        public Builder times(int times) { this.times = Math.max(0, times); return this; }

        public Builder lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }

        /** At least this many ticks between two times. */
        public Builder every(int ticks) { this.every = Math.max(1, ticks); return this; }

        public Builder strength(float strength) { this.strength = Math.max(0, strength); return this; }

        /** One blow of it takes at most this share of a boss's full health, and so does the bleeding of a wound (0, as it is: no limit). */
        public Builder bossShare(float share) { this.bossShare = Math.max(0, share); return this; }

        public Builder onTrue(Consumer<Happening> action) { this.onTrue = action; return this; }

        public Builder onEnd(Consumer<End> action) { this.onEnd = action; return this; }

        /** It is woven in. Null: the target is dead, gone or immune. */
        public @Nullable Weave lay() {
            if (when == null || then == null) throw new IllegalStateException("A weave needs a when and a then");
            if (!canLay(weaver, target) || !(target.level() instanceof ServerLevel sl)) return null;
            for (Weave old : of(target))
                if (old.when == when && old.then == then && old.weaverId.equals(weaver.getUUID())) unpick(old);
            Weave weave = new Weave(this, sl);
            WOVEN.computeIfAbsent(weave.targetId, id -> new ArrayList<>()).add(weave);
            heard(weave, Moment.LAID, target);
            return weave;
        }
    }

    private static void heard(Weave weave, Moment moment, @Nullable LivingEntity target) {
        for (Listener listener : LISTENERS) listener.heard(weave, moment, target);
    }

    // =========================
    // Asking, and taking out
    // =========================

    /** What is woven into this one, oldest first. */
    public static List<Weave> of(Entity target) {
        List<Weave> all = WOVEN.isEmpty() ? null : WOVEN.get(target.getUUID());
        return all == null ? List.of() : List.copyOf(all);
    }

    /** What this one has woven, into whomever. */
    public static List<Weave> byWeaver(Entity weaver) {
        List<Weave> all = new ArrayList<>();
        for (List<Weave> some : WOVEN.values()) for (Weave weave : some) if (weave.weaverId.equals(weaver.getUUID())) all.add(weave);
        return all;
    }

    public static int count(Entity target) {
        return of(target).size();
    }

    /** Takes it out again. False: it was over already. */
    public static boolean unpick(Weave weave) {
        return end(weave, End.UNPICKED);
    }

    /** Everything woven into this one comes out. Returns how many there were. */
    public static int clear(LivingEntity target) {
        List<Weave> all = of(target);
        all.forEach(FateWeave::unpick);
        return all.size();
    }

    private static boolean end(Weave weave, End why) {
        if (weave.end != null) return false;
        weave.end = why;
        List<Weave> all = WOVEN.get(weave.targetId);
        if (all != null && all.remove(weave) && all.isEmpty()) WOVEN.remove(weave.targetId);
        if (weave.onEnd != null) weave.onEnd.accept(why);
        heard(weave, Moment.ENDED, find(weave.server, weave.targetId, weave.target));
        return true;
    }

    // =========================
    // The words
    // =========================

    /**
     * The whole sentence, from the weaver's mouth: "When the Husk strikes me, the sky falls on it."
     * name: how the target is called ("the Husk", "Steve"); self: it is the weaver; person: a player, who is never "it".
     */
    public static String sentence(When when, Then then, String name, boolean self, boolean person) {
        String first = self && when.selfWords != null ? when.selfWords : named(when.words, name);
        boolean known = when.words.contains("{it}") || when.words.contains("{its}");
        String second = self && then.selfWords != null ? then.selfWords
                : known && !person ? then.words.replace("{it}", "it").replace("{its}", "its") : named(then.words, name);
        return "When " + first + ", " + second + ".";
    }

    /** One half with the target's name in it: "the sky falls on the Husk". */
    public static String named(String words, String name) {
        return words.replace("{it}", name).replace("{its}", name + (name.endsWith("s") ? "'" : "'s"));
    }

    // =========================
    // Coming true
    // =========================

    /**
     * Something happened to this one that a When without a check waits for. For events of your own. Returns true when a
     * weave came true.
     */
    public static boolean tell(LivingEntity who, String when, @Nullable LivingEntity other) {
        boolean any = false;
        for (Weave weave : of(who)) if (weave.when.id.equals(when)) any |= comesTrue(weave, who, other, 0) != null;
        return any;
    }

    /** A blow is about to land. True: it does not. */
    private static boolean struck(LivingEntity attacker, LivingEntity victim, float amount) {
        boolean stopped = false;
        for (Weave weave : of(attacker)) {
            if (!weave.when.id.equals("strikes") && !(weave.when.id.equals("strikes_me") && weave.weaverId.equals(victim.getUUID()))) continue;
            Happening h = comesTrue(weave, attacker, victim, stopped ? 0 : amount);
            stopped |= h != null && h.stopped;
        }
        return stopped;
    }

    /** Null: it did not, it goes on waiting. */
    private static @Nullable Happening comesTrue(Weave weave, LivingEntity who, @Nullable LivingEntity other, float blow) {
        if (weave.isOver() || weave.happening || !(who.level() instanceof ServerLevel sl)) return null;
        long now = weave.now();
        if (now < weave.readyAt || now >= weave.until || !who.isAlive() && !weave.when.id.equals(DIES)) return null;
        LivingEntity weaver = weave.weaver();
        if (weaver == null) return null;
        weave.readyAt = now + weave.every;
        weave.happening = true;
        Happening h = new Happening(weave, weaver, who, other, sl, blow);
        try {
            if (!weave.then.action.happen(h)) return null;
        } finally {
            weave.happening = false;
        }
        weave.cameTrue++;
        if (weave.onTrue != null) weave.onTrue.accept(h);
        heard(weave, Moment.CAME_TRUE, who);
        if (weave.times > 0 && weave.cameTrue >= weave.times) end(weave, End.FULFILLED);
        return h;
    }

    /** Every CHECK_EVERY ticks: whose time is up, whose weaver is gone, and what has become so. */
    private static void look(Weave weave) {
        if (weave.isOver()) return;
        long now = weave.now();
        if (now >= weave.until) {
            end(weave, End.TIME);
            return;
        }
        if (weave.weaver() == null) {
            if (weave.goneSince == 0) weave.goneSince = now;
            else if (now - weave.goneSince >= WEAVER_GONE) end(weave, End.WEAVER_GONE);
            return;
        }
        weave.goneSince = 0;
        LivingEntity who = weave.when.check == null ? null : weave.target();
        if (who == null || !who.isAlive() || !(who.level() instanceof ServerLevel sl)) return;
        boolean first = !weave.asked, was = weave.was, is = weave.when.check.isSo(weave, who, sl);
        weave.asked = true;
        weave.was = is;
        // what could not happen now (too soon, nothing to take hold of) is tried again
        if (is && !was && !(first && weave.when.begins) && comesTrue(weave, who, null, 0) == null) weave.was = false;
    }

    // =========================
    // Whens
    // =========================

    private static boolean usesPower(Weave w, LivingEntity who, ServerLevel sl) {
        return who instanceof Creeper creeper && creeper.getSwellDir() > 0
                || who instanceof SpellcasterIllager caster && caster.isCastingSpell()
                || who instanceof Guardian guardian && guardian.hasActiveAttackTarget();
    }

    /** Measured once a second. Its own steps count, not the weaver's. */
    private static boolean runs(Weave w, LivingEntity who, ServerLevel sl) {
        long now = sl.getGameTime();
        if (w.place != null && now - w.since < 20) return w.was;
        Vec3 before = w.place, moved = before == null ? Vec3.ZERO : who.position().subtract(before).multiply(1, 0, 1);
        w.place = who.position();
        w.since = now;
        double far = moved.length();
        if (before == null || far < RUNS || far > CARRIED) return false;
        LivingEntity weaver = w.weaver();
        if (weaver == null || weaver == who || weaver.level() != sl || Spells.isFriend(weaver, who)) return !(who instanceof Player) || who.isSprinting() || far >= 5;
        Vec3 away = before.subtract(weaver.position()).multiply(1, 0, 1);
        return away.lengthSqr() < 0.01 || moved.dot(away.normalize()) >= RUNS;
    }

    private static boolean standsStill(Weave w, LivingEntity who, ServerLevel sl) {
        long now = sl.getGameTime();
        if (w.place == null || w.place.distanceToSqr(who.position()) > 0.09) {
            w.place = who.position();
            w.since = now;
        }
        return now - w.since >= STILL_TICKS && again(w, now);
    }

    private static boolean timePasses(Weave w, LivingEntity who, ServerLevel sl) {
        long now = sl.getGameTime();
        if (w.since == 0) w.since = now;
        return now - w.since >= TIME_TICKS && again(w, now);
    }

    /** It is so for one moment, and counts from the start again. */
    private static boolean again(Weave w, long now) {
        w.since = now;
        return true;
    }

    // =========================
    // Thens
    // =========================

    private static void show(Happening h, Vec3 at, int ticks) {
        Look look = LOOKS.get(h.weave.then.id);
        if (look != null) look.show(h, at, ticks);
    }

    /** Whom a wide Then may catch besides its target. */
    private static List<LivingEntity> besides(Happening h, Vec3 at, double radius) {
        List<LivingEntity> all = Spells.enemiesAround(h.weaver, h.sl, at, radius);
        all.remove(h.target);
        return all;
    }

    private static boolean skyFalls(Happening h) {
        Vec3 at = Spells.groundAt(h.weaver, h.sl, h.target.position());
        show(h, at, SKY_TICKS);
        Later.run(h.sl, SKY_TICKS, () -> {
            for (LivingEntity one : besides(h, at, SKY_RADIUS)) h.damage(one, SKY_BESIDE);
            if (h.target.isAlive() && h.target.level() == h.sl && Spells.distanceToBody(h.target, at) <= SKY_RADIUS) h.damage(SKY_DAMAGE);
        });
        return true;
    }

    private static boolean groundTakes(Happening h) {
        int ticks = h.hold(GROUND_TICKS);
        h.damage(GROUND_DAMAGE);
        if (h.target.isAlive() && (Spells.isBoss(h.target) || !Burial.bury(h.target, 10, ticks))) Root.apply(h.target, ticks, RootRestriction.MOVEMENT);
        return true;
    }

    private static boolean weaponSlips(Happening h) {
        if (Disarm.apply(h.target, h.hold(DISARM_TICKS)) == 0) Root.apply(h.target, h.hold(DISARM_TICKS / 2), RootRestriction.ATTACK);
        return true;
    }

    private static boolean blowTurns(Happening h) {
        if (h.blow <= 0) {
            Betrayal.weapon(h.target, 3, OWN_BLOWS_TICKS);
            return true;
        }
        h.stopBlow();
        h.damage(Math.clamp(h.blow * 1.5f, OWN_BLOW_LEAST, OWN_BLOW_MOST));
        return true;
    }

    private static boolean powerFails(Happening h) {
        AbilityLock.apply(h.target, h.hold(FAILS_TICKS));
        h.target.stopUsingItem();
        if (h.target instanceof Creeper creeper) Later.times(h.sl, 0, 1, h.hold(FAILS_TICKS), i -> {
            if (creeper.isAlive()) creeper.setSwellDir(-1);
        });
        h.damage(FAILED_DAMAGE);
        return true;
    }

    private static boolean alliesTurn(Happening h) {
        int turned = 0;
        List<Mob> near = new ArrayList<>(h.sl.getEntitiesOfClass(Mob.class, h.target.getBoundingBox().inflate(ALLIES),
                m -> m != h.target && m != h.weaver && m.isAlive() && m.distanceTo(h.target) <= ALLIES));
        near.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(h.target)));
        for (Mob mob : near) {
            if (turned >= 6) break;
            if (Betrayal.ownerOf(mob) == h.target ? Betrayal.turnOnOwner(mob, BETRAY_TICKS)
                    : !Spells.isBoss(mob) && Spells.isEnemy(h.weaver, mob) && Taunt.apply(mob, h.target, BETRAY_TICKS)) turned++;
        }
        return turned > 0;
    }

    private static boolean brought(Happening h) {
        if (h.weaver.level() != h.sl) return false;
        LivingEntity one = h.target;
        Vec3 before = h.weaver.position().add(Spells.flatLook(h.weaver).scale(1.5 + one.getBbWidth() / 2));
        if (!Spells.clearLine(h.weaver, h.sl, h.weaver.getEyePosition(), before.add(0, 1, 0))) before = h.weaver.position();
        Vec3 spot = Spells.isBoss(one) || Spells.cannotBeMoved(one) || !Teleport.canGo(one) ? null : SafeSpots.landing(one, h.sl, before, 4, true);
        if (spot != null) one.stopRiding();
        if (spot == null || !Teleport.of(one).fallGuard(BROUGHT_TICKS).go(h.sl, spot)) {
            h.damage(BROUGHT_DAMAGE);
            return true;
        }
        one.setDeltaMovement(Vec3.ZERO);
        one.hurtMarked = true;
        Root.apply(one, h.hold(BROUGHT_TICKS), RootRestriction.MOVEMENT);
        return true;
    }

    private static boolean heartStops(Happening h) {
        float damage = Math.min(HEART_MOST, h.target.getMaxHealth() * HEART_SHARE * h.strength);
        if (Spells.isBoss(h.target)) damage = Math.min(damage, h.target.getHealth() / 2);     // whatever else makes the blow greater
        damage = Math.min(damage, h.most(h.target));
        show(h, h.target.position(), 0);
        Root.apply(h.target, h.hold(HEART_TICKS), RootRestriction.EVERYTHING);
        float taken = damage;
        if (taken > 0) DamageLimit.run(h.target, h.most(h.target), () -> PassedOn.run(() -> Spells.strikeTrue(h.weaver, h.target, taken)));
        return true;
    }

    private static boolean doesNotDie(Happening h) {
        if (DeathWard.isArmed(h.target)) return false;          // it may be the better one
        return DeathWard.armWhen(h.target, LIVE, LIVE_TICKS, Math.min(1, LIVE_HEALTH * h.strength), LIVE_GRACE, () -> true, null) != null;
    }

    private static boolean stepsAway(Happening h) {
        if (!Teleport.canGo(h.target)) return false;
        List<LivingEntity> threats = Spells.enemiesAround(h.weaver, h.sl, h.target.position(), 24);
        Vec3 spot = SafeSpots.safest(h.target, h.sl, h.target.position(), 12, threats);
        return spot != null && spot.distanceToSqr(h.target.position()) > 1 && Teleport.of(h.target).fallGuard(40).go(h.sl, spot);
    }

    private static boolean stumbles(Happening h) {
        LivingEntity who = h.other != null && Spells.isEnemy(h.weaver, h.other) ? h.other : h.target.getLastHurtByMob();
        if (who == null || !who.isAlive() || who.level() != h.sl || !Spells.isEnemy(h.weaver, who)) return false;
        Root.apply(who, Spells.holdLength(who, STUMBLE_TICKS), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
        h.damage(who, BROUGHT_DAMAGE);
        return true;
    }

    // =========================
    // Events
    // =========================

    /** Last of all: a blow that something else has stopped has not been struck. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static boolean onWeaveAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (WOVEN.isEmpty() || victim.level().isClientSide() || event.getAmount() <= 0 || victim.invulnerableTime > 10 || !victim.isAlive()) return false;
        return event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim && struck(attacker, victim, event.getAmount());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onWeaveHeal(LivingHealEvent event) {
        LivingEntity one = event.getEntity();
        if (WOVEN.isEmpty() || one.level().isClientSide() || event.getAmount() <= 0 || one.getHealth() >= one.getMaxHealth()) return;
        tell(one, "healed", null);
    }

    @SubscribeEvent
    public static void onWeaveJump(LivingEvent.LivingJumpEvent event) {
        if (!WOVEN.isEmpty() && !event.getEntity().level().isClientSide()) for (Weave weave : of(event.getEntity()))
            if (weave.when.id.equals("jumps") && comesTrue(weave, event.getEntity(), null, 0) != null) weave.asked = weave.was = true;   // its check does not count the same jump again
    }

    /** A shot leaves someone's hand: that is a power too. */
    @SubscribeEvent
    public static void onWeaveShot(VanillaGameEvent event) {
        if (!WOVEN.isEmpty() && !event.getLevel().isClientSide() && event.getVanillaEvent() == GameEvent.PROJECTILE_SHOOT.value()
                && event.getCause() instanceof LivingEntity one) tell(one, "power", null);
    }

    /** Last of all: whoever was saved has not died. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onWeaveDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (WOVEN.isEmpty() || dead.level().isClientSide()) return;
        LivingEntity killer = event.getSource().getEntity() instanceof LivingEntity one && one != dead ? one : null;
        if (killer != null) tell(killer, "kills", dead);
        for (List<Weave> some : List.copyOf(WOVEN.values())) for (Weave weave : List.copyOf(some)) {
            if (!weave.when.id.equals("death_near") || weave.targetId.equals(dead.getUUID())) continue;
            LivingEntity who = weave.target();
            if (who != null && who.level() == dead.level() && who.distanceTo(dead) <= NEAR) comesTrue(weave, who, dead, 0);
        }
        tell(dead, DIES, killer);
        for (Weave weave : of(dead)) end(weave, End.TARGET_DIED);
    }

    @SubscribeEvent
    public static void onWeaveTick(TickEvent.ServerTickEvent.Post event) {
        if (WOVEN.isEmpty() || event.server().getTickCount() % CHECK_EVERY != 0) return;
        for (List<Weave> some : List.copyOf(WOVEN.values())) for (Weave weave : List.copyOf(some)) look(weave);
    }

    @SubscribeEvent
    public static void onWeaveServerStops(ServerStoppingEvent event) {
        // ended, not only forgotten: whoever keeps a Weave (the Loom's list) must not count it in the next world
        for (List<Weave> some : List.copyOf(WOVEN.values())) for (Weave weave : List.copyOf(some)) end(weave, End.UNPICKED);
        WOVEN.clear();
    }
}
