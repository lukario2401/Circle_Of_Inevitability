package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The five eyes: questions a mind loses the answer to, one after the other, when it is fooled. For the Fool Pathway, and for any other Pathway or sealed
 * artifact that fools somebody:
 *
 *   FiveEyes.shut(you, target, 1)           // one more eye shuts because of you. How many can: rank, and what kind of mind it is
 *   FiveEyes.fallsFor(you, target, "my_pathway/mirror")      // the same, but for one trick only once every 3 seconds
 *   FiveEyes.open(target, 2)                // milk, a thought
 *   FiveEyes.of(target)    FiveEyes.of(target, you)    FiveEyes.stares(target)
 *
 *   1  Where are you?            a fifth of its blows and shots at you go past; creatures further than 12 blocks lose you
 *   2  Who are you?              no name and no health of yours; creatures you have not struck for 3 seconds let you pass
 *   3  What is dangerous?        it raises no shield, gets no warning, and the Fool's direct attacks do a quarter more
 *   4  What was I about to do?   every fourth thing it begins it forgets halfway
 *   5  Am I being fooled?        it only stands there and stares. Then it comes round with two eyes shut, and for 8 seconds cannot lose all five
 *
 * What kind of mind: beasts of instinct lose three (the entity tag fool_instinct), machines one (fool_machines), the Warden three and only to sounds,
 * everybody else all five. One line in a data pack for a creature of another mod. Not saved.
 */
public final class FiveEyes {

    public static final int ALL = FiveEyesFx.ALL;
    static final TagKey<EntityType<?>> INSTINCT = tag("fool_instinct"), MACHINES = tag("fool_machines");
    static final int LIE_EVERY = 60, THINKS = 40, QUIET = 60, SAFE = 160, AWAY = 200, STRUCK = 60, LOSES = 20;
    static final double NEAR = 24, FAR = 12, SHOWN = 48;
    static final float MISS = .2f;

    /** What one fooled mind is like. */
    private static final class Mind {
        final LivingEntity who;
        LivingEntity by;
        int shut, still, away, begun, begunFor;
        long struck, deed, stareUntil, safeUntil, thinkUntil;
        boolean warned, showsOwn;
        Vec3 at;
        final Map<String, Long> tricks = new HashMap<>();

        Mind(LivingEntity who, LivingEntity by) {
            this.who = who;
            this.by = by;
            this.at = who.position();
        }
    }

    private static final Map<UUID, Mind> MINDS = new HashMap<>();

    private FiveEyes() {}

    private static TagKey<EntityType<?>> tag(String name) { return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name)); }

    static void init() {
        Cleansing.addListener(one -> { if (!FogAndFrost.noEyeOpens(one)) open(one, 2); });
        Information.addMisreading((reader, target) -> reader instanceof LivingEntity one && target instanceof LivingEntity other && of(one, other) >= 2);
        HitForecast.addUnwarned(one -> of(one) >= 3);
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (!forgets(player)) return wanted;
            player.sendOverlayMessage(Component.literal("What were you about to do?"));
            return null;
        });
        MobCasting.addFizzle((mob, ability, target, sl) -> forgets(mob));
    }

    // ---------- asking ----------

    /** How many of its eyes are shut, whoever has shut them. */
    public static int of(@Nullable Entity who) { return who != null && MINDS.get(who.getUUID()) instanceof Mind mind ? mind.shut : 0; }

    /** The same, only when it was this one, or a friend of theirs. */
    public static int of(@Nullable Entity who, @Nullable LivingEntity you) {
        return who != null && you != null && MINDS.get(who.getUUID()) instanceof Mind mind && (mind.by == you || Spells.isFriend(mind.by, you)) ? mind.shut : 0;
    }

    /** All five are shut: it stands there and stares. */
    public static boolean stares(@Nullable Entity who) { return who instanceof LivingEntity one && MINDS.get(one.getUUID()) instanceof Mind mind && mind.stareUntil > now(one); }

    private static long now(Entity who) { return who.level().getServer() == null ? 0 : who.level().getServer().getTickCount(); }

    /** The most this one can lose to you. */
    public static int most(LivingEntity you, LivingEntity who) {
        int kind = who.getType() == EntityTypes.WARDEN || who.is(INSTINCT) ? 3 : who.is(MACHINES) || Construct.isConstruct(who) ? 1 : ALL;
        int yours = FoolPathway.sequenceOf(you), theirs = Beyonders.isBeyonder(who) ? SequenceGap.sequenceOf(who) : SequenceGap.NO_PATHWAY;
        if (yours > 7) kind = Math.min(kind, 3);
        if (theirs == yours && "White Tower".equals(Beyonders.pathwayOf(who))) kind = Math.min(kind, 3);
        int above = yours - theirs;
        return above <= 0 ? kind : above == 1 ? Math.min(kind, 3) : above == 2 ? 1 : 0;
    }

    // ---------- shutting and opening ----------

    /** One trick shuts an eye of the same mind once every 3 seconds at most. A Warden only falls for what it hears ('sound'). */
    public static boolean fallsFor(LivingEntity you, LivingEntity who, String trick, boolean sound) {
        if (who.getType() == EntityTypes.WARDEN && !sound) return false;
        Mind known = MINDS.get(who.getUUID());
        if (known != null && known.tricks.getOrDefault(trick, 0L) > now(who)) return false;
        if (!shut(you, who, 1)) return false;
        MINDS.get(who.getUUID()).tricks.put(trick, now(who) + LIE_EVERY);
        return true;
    }

    public static boolean fallsFor(LivingEntity you, LivingEntity who, String trick) { return fallsFor(you, who, trick, true); }

    /** So many more of its eyes shut (two at a time when it stands two Sequences below you or lower). False: it sees through you. */
    public static boolean shut(LivingEntity you, LivingEntity who, int many) {
        if (Beyonders.isBeyonder(who) && SequenceGap.sequenceOf(who) - FoolPathway.sequenceOf(you) >= 2) many *= 2;
        return shut(you, who, many, most(you, who));
    }

    /** Rank does not count here: Blind Stupidity. */
    static boolean shutAll(LivingEntity you, LivingEntity who) {
        Mind mind = MINDS.get(who.getUUID());
        if (mind != null) mind.safeUntil = 0;
        return shut(you, who, ALL, ALL);
    }

    private static boolean shut(LivingEntity you, LivingEntity who, int many, int most) {
        if (many <= 0 || most <= 0 || !who.isAlive() || who == you || !(who.level() instanceof ServerLevel sl) || !Spells.isEnemy(you, who) || Construct.isBuilt(who) || FoolPermissions.seesThrough(you, who)) return false;
        if (who instanceof Player player && (player.isSpectator() || player.isCreative())) return false;
        Mind mind = MINDS.computeIfAbsent(who.getUUID(), id -> new Mind(who, you));
        if (mind.stareUntil > now(who)) return false;
        if (mind.safeUntil > now(who)) most = Math.min(most, ALL - 1);
        int after = Math.min(most, mind.shut + many);
        if (after <= mind.shut) {
            if (mind.shut == 0) MINDS.remove(who.getUUID());
            return false;
        }
        mind.by = you;
        mind.shut = after;
        mind.still = mind.away = 0;
        FiveEyesFx.shuts(Eyes.all(sl), who, after);
        shows(mind);
        if (after >= 3 && !mind.warned && who instanceof ServerPlayer player) {
            mind.warned = true;
            player.sendSystemMessage(Component.literal("Something is wrong. Stand still and think."));
            FoolHud.think(player, 100);
        }
        if (after == ALL) stare(mind, sl);
        return true;
    }

    /** It does not even ask any more. */
    private static void stare(Mind mind, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(mind.by), ticks = 60 + Math.round((7 - Math.min(7, sequence)) * 60 / 7f);
        if (FoolPathway.great(mind.who)) ticks /= 2;
        mind.stareUntil = now(mind.who) + ticks;
        Intentions.breakOff(mind.who, sl, ticks);
        Statue.hold(mind.who, "fool_stares", ticks, 0);
        FiveEyesFx.stares(Eyes.all(sl), mind.who, ticks, tag(mind.who));
        if (mind.who instanceof ServerPlayer player) FoolHud.ownEyes(player, ALL);
        Lies.trueAround(mind.by, mind.who);
    }

    /** So many open again. */
    public static void open(LivingEntity who, int many) {
        Mind mind = MINDS.get(who.getUUID());
        if (mind == null || mind.shut == 0 || many <= 0) return;
        int least = mind.by.isAlive() && (mind.by instanceof Player ? FoolPermissions.FOOLING.holds(mind.by, 0) && FoolPermissions.FOOLING.binds(mind.by, who) : FoolPathway.isFool(mind.by, 0)) && most(mind.by, who) > 0 ? 1 : 0;
        int after = Math.max(least, mind.shut - many);
        if (after == mind.shut) return;
        if (mind.stareUntil > now(who)) comesRound(mind);
        mind.shut = Math.min(mind.shut, after);
        if (who.level() instanceof ServerLevel sl) FiveEyesFx.opens(Eyes.all(sl), who);
        shows(mind);
    }

    private static void comesRound(Mind mind) {
        mind.stareUntil = 0;
        mind.shut = 2;
        mind.safeUntil = now(mind.who) + SAFE;
        Statue.release(mind.who, "fool_stares");
        if (mind.who.level() instanceof ServerLevel sl) FiveEyesFx.staresEnds(Eyes.all(sl), mind.who, tag(mind.who));
        shows(mind);
    }

    // ---------- what the closed ones do ----------

    /** A blow at you, or at a friend of yours, by somebody with an eye closed: does it go past, or is it forgotten halfway? */
    static boolean goesPast(LivingEntity attacker, LivingEntity victim) {
        Mind mind = MINDS.get(attacker.getUUID());
        if (mind == null || mind.shut < 1 || FoolMatchups.neverPast(attacker) || mind.by != victim && !Spells.isFriend(mind.by, victim)) return false;
        if (forgets(attacker)) return true;
        if (attacker.getRandom().nextFloat() >= MISS) return false;
        Lies.hitInstead(mind.by, attacker, victim);
        return true;
    }

    /** With four eyes shut every fourth thing somebody begins comes to nothing. One blow counts once, however many it hits. */
    static boolean forgets(LivingEntity who) {
        Mind mind = MINDS.get(who.getUUID());
        if (mind == null || mind.shut < 4) return false;
        int now = (int) now(who);
        if (mind.begunFor == now) return mind.begun % 4 == 0;
        mind.begunFor = now;
        return ++mind.begun % 4 == 0;
    }

    /** They did something: whoever thinks has to begin again. */
    static void deed(LivingEntity who) {
        if (MINDS.get(who.getUUID()) instanceof Mind mind) {
            mind.still = 0;
            mind.deed = now(who);
        }
    }

    static void struck(LivingEntity who, @Nullable LivingEntity by) {
        if (!(MINDS.get(who.getUUID()) instanceof Mind mind) || by == null) return;
        mind.struck = now(who);
        mind.still = 0;
        if (mind.thinkUntil > now(who)) {
            mind.thinkUntil = 0;
            Root.removeOwned(who, "fool_thinks");
            if (who.level() instanceof ServerLevel sl) FiveEyesFx.thinksNoMore(Eyes.all(sl), who, tag(who));
        }
    }

    // ---------- time ----------

    static void tick(MinecraftServer server) {
        if (MINDS.isEmpty()) return;
        int now = server.getTickCount();
        for (Mind mind : new ArrayList<>(MINDS.values())) {
            if (!mind.who.isAlive() || mind.who.isRemoved() || !(mind.who.level() instanceof ServerLevel sl) || mind.by.isRemoved() && !(mind.by instanceof Player)) {
                forget(mind.who);
                continue;
            }
            if (mind.stareUntil > 0) {
                if (mind.stareUntil > now) continue;
                comesRound(mind);
            }
            thinks(mind, sl, now);
            if (mind.shut > 0 && now % 10 == mind.who.getId() % 10) loses(mind, sl, now);
            if (now % 40 == mind.who.getId() % 40) shows(mind);
            if (mind.shut == 0 && now % 200 == 0 && mind.safeUntil < now) forget(mind.who);
        }
    }

    private static void thinks(Mind mind, ServerLevel sl, int now) {
        LivingEntity who = mind.who;
        if (mind.shut == 0) {
            own(mind, 0);
            return;
        }
        if (FogAndFrost.noEyeOpens(who)) {                                                           // nobody thinks in there
            mind.still = mind.away = 0;
            mind.at = who.position();
            return;
        }
        if (mind.thinkUntil > 0) {
            if (mind.thinkUntil > now) return;
            mind.thinkUntil = 0;
            open(who, 1);
        }
        boolean moved = who.position().distanceToSqr(mind.at) > .0004, held = !(who instanceof Player) && (Root.has(who, RootRestriction.MOVE) || who instanceof Mob mob && mob.isNoAi()) || who.isSleeping();
        mind.at = who.position();
        mind.still = moved || held || who.swinging || who.isUsingItem() ? 0 : mind.still + 1;
        if (who instanceof Player) own(mind, mind.still);
        if (mind.still >= THINKS) {
            mind.still = 0;
            open(who, 1);
        } else if (who instanceof Mob mob && mind.shut >= 3 && now - mind.struck >= QUIET && !held) {
            mind.thinkUntil = now + THINKS;                                                  // you can see it think
            Root.applyOwned(mob, "fool_thinks", THINKS, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK));
            FiveEyesFx.thinks(Eyes.all(sl), mob, THINKS, tag(who));
        }
        boolean near = mind.by.isAlive() && mind.by.level() == sl && mind.by.distanceToSqr(who) < NEAR * NEAR || Lies.near(mind.by, who, NEAR);
        mind.away = near || FoolPathway.sequenceOf(mind.by) <= 1 ? 0 : mind.away + 1;
        if (mind.away >= AWAY) {
            mind.away = 0;
            open(who, 1);
        }
    }

    /** Creatures lose you far away, and with two eyes shut they let you pass. */
    private static void loses(Mind mind, ServerLevel sl, int now) {
        if (mind.shut >= 3) DeedBans.forbid(mind.who, Deeds.BLOCKS, LOSES);
        if (mind.shut >= 4 && mind.who instanceof Creeper creeper && creeper.getSwellDir() > 0 && forgets(creeper)) Intentions.breakOff(creeper, sl, 40);
        if (!(mind.who instanceof Mob mob) || !LoseTrack.isTargeting(mob, mind.by) || !mind.by.isAlive() || Provoked.within(mob, mind.by, STRUCK)) return;
        if (mind.shut >= 2) Forgotten.apply(mob, mind.by, LOSES);
        else if (mob.distanceTo(mind.by) > FAR) LoseTrack.ignore(mob, mind.by, 60, FAR);
        else return;
        LoseTrack.forget(mob, mind.by);
    }

    // ---------- what is seen ----------

    private static String tag(LivingEntity who) { return FoolPathway.tag("eyes", who); }

    /** Only the Fool sees them, over the head. */
    private static void shows(Mind mind) {
        if (mind.shut > 0 && mind.by instanceof ServerPlayer you && you.level() == mind.who.level() && you.distanceTo(mind.who) < SHOWN) FiveEyesFx.shows(you, mind.who, mind.shut, 44, tag(mind.who) + "_row");
        else if (mind.shut == 0 && mind.by instanceof ServerPlayer you) Eyes.only(you).clear(mind.who, tag(mind.who) + "_row");
    }

    /** Their own eyes, once they have stood still for a second. */
    private static void own(Mind mind, int still) {
        if (!(mind.who instanceof ServerPlayer player)) return;
        boolean shows = still >= 20 && mind.shut > 0;
        if (shows && (!mind.showsOwn || still % 20 == 0)) FoolHud.ownEyes(player, mind.shut);
        else if (!shows && mind.showsOwn) FoolHud.hideOwnEyes(player);
        mind.showsOwn = shows;
    }

    static List<LivingEntity> fooledBy(LivingEntity you) {
        List<LivingEntity> all = new ArrayList<>();
        for (Mind mind : MINDS.values()) if (mind.by == you && mind.shut > 0) all.add(mind.who);
        return all;
    }

    static void forget(LivingEntity who) {
        Mind mind = MINDS.remove(who.getUUID());
        if (mind == null) return;
        if (mind.stareUntil > 0) Statue.release(who, "fool_stares");
        if (who instanceof ServerPlayer player && mind.showsOwn) FoolHud.hideOwnEyes(player);
    }

    static void stops() { MINDS.clear(); }
}
