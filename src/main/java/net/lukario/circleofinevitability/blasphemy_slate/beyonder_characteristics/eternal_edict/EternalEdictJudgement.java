package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.fate.LuckUse;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What only the Goddess of Fate does (key 7 of the Eternal Edict Pathway, Sequence 0): Final Judgement, a blade that
 * falls on everyone she holds threads of; the River of Fate, in which her side cannot die and the others are carried
 * away; the Eternal Edict, the named end of one creature; and the passive Eternal Life: killed, she comes back out of
 * the river as long as enough others live near.
 */
public final class EternalEdictJudgement {

    static final int JUDGEMENT_COST = 70000;
    static final double JUDGEMENT_RADIUS = 64;
    static final int JUDGEMENT_MOST = 24, JUDGEMENT_FIRST = 20, JUDGEMENT_GAP = 4, JUDGEMENT_FALL = 10;
    static final float JUDGEMENT_DAMAGE = 120, JUDGEMENT_PER_THREAD = 40;
    static final float JUDGEMENT_ENDS = 1f / 3, JUDGEMENT_ENDS_BOSS = 0.1f;             // with a full hold

    static final int RIVER_COST = 60000;
    static final double RIVER_RADIUS = 48;
    static final double RIVER_DEEP = 16, RIVER_HIGH = 24;       // how far below and above the caster it still runs
    static final int RIVER_TICKS = 600, RIVER_BEAT = 5;
    static final int RIVER_GATHERS = 40;
    static final int RIVER_BEADS = 8;                           // so many threads are seen running into their hand at once, however many are gathered
    static final float RIVER_HEALS = 4;                         // a second
    static final double CURRENT = 0.3, CURRENT_BOSS = 0.08;     // blocks a tick, given again every beat
    static final int RIVER_SAVES_EVERY = 60;
    static final float HALF_A_HEART = 1;

    static final int EDICT_COST = 78000;
    static final int EDICT_TICKS = 600;
    static final int EDICT_WAITS = 6000;                        // for a creature nobody is near, after its time has come
    static final float EDICT_DEATH = 1000, EDICT_DEATH_BOSS = 0.35f;
    static final int EDICT_SLEEP = 1200, EDICT_SLEEP_BOSS = 200;
    static final int EDICT_EXILE = 1200;
    static final int EDICT_SERVICE = 3600, EDICT_SERVICE_PLAYER = 1200, EDICT_CALM = 300;
    static final int EDICT_PEACE = 24000;

    static final double LIVES_RADIUS = 64;
    /** By how often they came back within RETURNS_COUNT: the lives the river needs, and how long it keeps them. */
    static final int[] LIVES = {4, 8, 16, 32}, RETURN_TICKS = {100, 200, 400, 800};
    static final int RETURNS_COUNT = 12000;
    static final float RETURN_HEALTH = 0.5f;
    static final double RETURN_RANGE = 12;
    static final int RETURN_GRACE = 40;

    static final String RIVER = "blade_of_fate_river";
    private static final String EDICT = "blade_of_fate_edict", RETURNING_TIMER = "blade_of_fate_returning";
    static final String RETURNED = "blade_of_fate_returned", RETURNS = "blade_of_fate_returns";
    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF, BLUE = EternalEdictFx.RIVER & 0xFFFFFF;

    private EternalEdictJudgement() {}

    static {
        Spells.addAllyCheck((caster, other) -> atPeace(caster, other));
    }

    // =========================
    // Final Judgement
    // =========================

    /** One who is judged: the threads held of it are spent when the judgement begins. */
    record Judged(LivingEntity target, int threads, boolean held) {}

    static AbilityWheel.Result finalJudgement(ServerPlayer player, ServerLevel sl) {
        List<Judged> judged = judged(player, sl);
        if (judged.isEmpty()) return EternalEdict.refuse(player, "You hold no thread of any enemy within 64 blocks.");
        for (Judged one : judged) FateThreads.takeAll(player, one.target);
        EternalEdictFxHighest.judgementBegins(sl, player, JUDGEMENT_RADIUS, JUDGEMENT_FIRST + judged.size() * JUDGEMENT_GAP + JUDGEMENT_FALL);
        Later.each(sl, judged, JUDGEMENT_FIRST, JUDGEMENT_GAP, one -> shadow(player, one, sl));
        player.sendOverlayMessage(Component.literal(judged.size() == 1 ? "One is judged." : judged.size() + " are judged.").withStyle(ChatFormatting.GRAY));
        return AbilityWheel.Result.DONE;
    }

    /** Every enemy within reach the player holds threads of, most threads first. */
    static List<Judged> judged(ServerPlayer player, ServerLevel sl) {
        List<Judged> all = new ArrayList<>();
        int full = FateThreads.cap(player);
        for (FateThreads.Hold hold : FateThreads.of(player)) {
            if (all.size() >= JUDGEMENT_MOST) break;
            if (sl.getEntity(hold.target()) instanceof LivingEntity one && canBeJudged(player, one, sl)
                    && Spells.distanceToBody(one, player.position()) <= JUDGEMENT_RADIUS) all.add(new Judged(one, hold.count(), hold.count() >= full));
        }
        return all;
    }

    private static boolean canBeJudged(LivingEntity judge, LivingEntity one, ServerLevel sl) {
        return one.isAlive() && !one.isRemoved() && one.level() == sl && Spells.isEnemy(judge, one);
    }

    private static void shadow(LivingEntity judge, Judged one, ServerLevel sl) {
        if (!Spells.casterStillHere(judge, sl) || !canBeJudged(judge, one.target, sl)) return;
        EternalEdictFxHighest.judgementFalls(sl, judge, one.target, one.threads, JUDGEMENT_FALL, ends(one));
        Later.run(sl, JUDGEMENT_FALL, () -> {
            if (Spells.casterStillHere(judge, sl) && canBeJudged(judge, one.target, sl)) judge(judge, one);
        });
    }

    private static boolean ends(Judged one) {
        return one.held && EternalEdictBlade.isBelow(one.target, JUDGEMENT_ENDS, JUDGEMENT_ENDS_BOSS);
    }

    /** The blade lands on one of them. */
    static void judge(LivingEntity judge, Judged one) {
        if (ends(one)) Spells.execute(judge, one.target);
        else Spells.strikeThrough(judge, one.target, JUDGEMENT_DAMAGE + JUDGEMENT_PER_THREAD * one.threads);
    }

    // =========================
    // The River of Fate
    // =========================

    /** A river: where it runs, and which way. */
    private static final class River {
        final ServerPlayer owner;
        final ServerLevel level;
        final Vec3 center;
        Vec3 flow;
        int beads;                                              // shown in this beat

        River(ServerPlayer owner, ServerLevel level, Vec3 center, Vec3 flow) {
            this.owner = owner;
            this.level = level;
            this.center = center;
            this.flow = flow;
        }
    }

    private static final PlayerMap<River> RIVERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Whom a river kept alive, and when. */
    private static final Map<UUID, Long> KEPT_ALIVE = new HashMap<>();

    static AbilityWheel.Result river(ServerPlayer player, ServerLevel sl) {
        if (riverRuns(player)) {
            Zone.close(player, RIVER);
            return AbilityWheel.Result.FREE;
        }
        Vec3 center = Spells.groundUnder(player, sl, player);
        river(player, center == null ? player.position() : center, RIVER_RADIUS, sl);
        HudTimer.show(player, RIVER, "The River of Fate", RIVER_TICKS, BLUE);
        return AbilityWheel.Result.DONE;
    }

    static void river(ServerPlayer player, Vec3 center, double radius, ServerLevel sl) {
        Zone.close(player, RIVER);
        River river = new River(player, sl, center, Spells.flatLook(player));
        RIVERS.put(player, river);
        EternalEdictFxHighest.riverRises(sl, center, radius, RIVER_TICKS);
        // a zone reaches up from its middle, so its middle lies deep
        Zone.at(center.subtract(0, RIVER_DEEP, 0), radius).height(RIVER_DEEP + RIVER_HIGH).lasts(RIVER_TICKS).every(RIVER_BEAT)
                .affects(one -> one.isAlive() && !one.isSpectator() && !(one instanceof ArmorStand))
                .onInside((one, ticks) -> carried(river, one, ticks))
                .onPulse(left -> flows(river, radius, left))
                .onEnd(() -> {
                    if (RIVERS.get(player) == river) RIVERS.remove(player);
                    HudTimer.hide(player, RIVER);
                    EternalEdictFxHighest.riverEnds(sl, center);
                })
                .open(player, sl, RIVER);
    }

    /** True while their river runs: every weave they lay is as light as water. */
    static boolean riverRuns(ServerPlayer player) {
        return Zone.isOpen(player, RIVER);
    }

    /** As riverRuns, for whoever has a river of their own that should lie still meanwhile. */
    public static boolean greatRiverRuns(ServerPlayer player) {
        return riverRuns(player);
    }

    private static void flows(River river, double radius, int left) {
        river.flow = Spells.flatLook(river.owner);
        river.beads = 0;
        if (left % 10 == 0) EternalEdictFxHighest.riverBeat(river.level, river.center, radius, river.flow);
        if (left % 20 == 0 && isIn(river, river.owner)) Healing.apply(river.owner, RIVER_HEALS);
    }

    /** One beat for one in the river: friends are healed, enemies give up a thread now and then and are carried along. */
    private static void carried(River river, LivingEntity one, int ticks) {
        if (Spells.isFriend(river.owner, one)) {
            if (ticks % 20 == 0 && !Support.blocked(river.owner, one)) Healing.apply(river.owner, one, RIVER_HEALS);
            return;
        }
        if (!Spells.isEnemy(river.owner, one)) return;
        if (ticks % RIVER_GATHERS == 0) gathers(river, one);
        push(one, river.flow);
    }

    /** A whole herd gives up its threads in the same tick: only the first few are shown and heard. */
    private static void gathers(River river, LivingEntity one) {
        int before = FateThreads.count(river.owner, one);
        int now = river.beads < RIVER_BEADS ? EternalEdict.gather(river.owner, one, 1) : FateThreads.gather(river.owner, one, 1);
        if (now > before) river.beads++;
    }

    /** The current takes hold: it is never faster than the current itself. */
    static void push(LivingEntity one, Vec3 flow) {
        current(one, flow, Spells.isBoss(one) ? CURRENT_BOSS : CURRENT);
    }

    /** The same current for other rivers of fate (the Fate Spindle's small one): 'strength' blocks a tick along 'flow' (flat, of length 1), given anew each beat. */
    public static void current(LivingEntity one, Vec3 flow, double strength) {
        if (strength <= 0 || Spells.cannotBeMoved(one) || one.isPassenger()) return;
        Vec3 now = one.getDeltaMovement();
        double along = now.x * flow.x + now.z * flow.z;
        if (along >= strength) return;
        one.setDeltaMovement(now.add(flow.scale(strength - Math.max(0, along))));
        one.hurtMarked = true;
    }

    private static boolean isIn(River river, LivingEntity one) {
        return one.level() == river.level && Zone.covers(river.owner, RIVER, one.position());
    }

    /** A killing blow in the river of a friend, or their own: they are left on half a heart, once every 3 seconds. */
    static boolean keptAlive(LivingEntity one, @Nullable DamageSource source) {
        if (RIVERS.isEmpty() || !(one.level() instanceof ServerLevel sl)) return false;
        boolean inside = false;
        for (River river : List.copyOf(RIVERS.values())) inside |= isIn(river, one) && Spells.isFriend(river.owner, one) && !Support.blocked(river.owner, one);
        long now = sl.getGameTime();
        KEPT_ALIVE.values().removeIf(at -> now - at >= RIVER_SAVES_EVERY);
        if (!inside || KEPT_ALIVE.containsKey(one.getUUID())) return false;
        if (!DeathSaves.check(one, source).rules(Decree.Rule.RESURRECTION).claim()) return false;
        KEPT_ALIVE.put(one.getUUID(), now);
        one.setHealth(HALF_A_HEART);
        one.clearFire();
        one.resetFallDistance();
        DeathSaves.grace(one, DeathSaves.GRACE);
        EternalEdictFx.lived(sl, one);
        if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("The river does not let you die.").withStyle(ChatFormatting.AQUA));
        return true;
    }

    // =========================
    // The Eternal Edict
    // =========================

    /** The ends that can be named: the id its look knows, what the timers say, its picture and its words in the menu. */
    public enum End {
        DEATH("death", " dies", "death", "It dies"), SLEEP("sleep", " sleeps", "sleep", "It sleeps"), EXILE("exile", " leaves the world", "exile", "It leaves"),
        SERVICE("service", " serves", "service", "It serves"), FORGIVEN("forgiveness", " is forgiven", "forgiven", "It is forgiven");

        final String id, words, icon, label;

        End(String id, String words, String icon, String label) {
            this.id = id;
            this.words = words;
            this.icon = icon;
            this.label = label;
        }
    }

    /** An end that is on its way. */
    static final class Edict {
        final UUID target;
        final String name;
        final End end;
        final long due;
        boolean waits;

        Edict(LivingEntity target, End end, long due) {
            this.target = target.getUUID();
            this.name = target.getDisplayName().getString();
            this.end = end;
            this.due = due;
        }
    }

    /** The Pathway's own word. What each voice has named is kept with it (EternalEdictVoice.spoken); all of them together are one record. */
    public static final EternalEdictVoice OWN = new EternalEdictVoice(EDICT);

    private record Service(UUID master, long until) {}

    private record Peace(UUID goddess, UUID forgiven, long until) {}

    /** Players who cannot harm someone for now. */
    private static final Map<UUID, Service> SERVING = new HashMap<>();
    private static final List<Peace> PEACE = new ArrayList<>();

    static AbilityWheel.Result eternalEdict(ServerPlayer player, ServerLevel sl) {
        return open(OWN, player, sl) ? AbilityWheel.Result.FREE : AbilityWheel.Result.REFUSED;          // paid when the end is named
    }

    static boolean open(EternalEdictVoice voice, ServerPlayer player, ServerLevel sl) {
        Edict running = voice.spoken.get(player);
        String refusal = running == null ? voice.refuses(player) : null;
        if (refusal != null) return refuses(player, refusal);
        List<EternalEdictBending.Chosen> all = new ArrayList<>();
        AbilityList list = AbilityList.create(voice.id + "_list").title("Whose end do you name?")
                .hint(running == null ? "One end at a time. It comes after 30 seconds" : "Choose " + running.name + " to take your word back");
        if (running != null) {
            all.add(new EternalEdictBending.Chosen(running.target, running.name));
            list.row(EternalEdictFx.SMALL + "lead_creature", running.name, "take your word back").marked(true);
        }
        for (FateThreads.Hold hold : FateThreads.of(player)) {
            if (running != null && hold.target().equals(running.target)) continue;
            LivingEntity one = Connection.find(sl.getServer(), hold.target());
            boolean here = one != null && one.isAlive() && one.level() == sl, enough = hold.count() >= voice.threads();
            all.add(new EternalEdictBending.Chosen(hold.target(), hold.name()));
            list.row(EternalEdictFx.SMALL + "lead_creature", hold.name(), hold.count() + (hold.count() == 1 ? " thread" : " threads") + (enough ? "" : " of " + voice.threads())
                    + (!here ? ", too far away or in another world" : isTaken(voice, hold.target()) ? ", its end is already named" : ", " + Math.round(one.distanceTo(player)) + " blocks away"))
                    .locked(running != null || !here || !enough);
        }
        if (all.isEmpty()) return refuses(player, "You hold no thread of anyone whose end you could name.");
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !p.isAlive()) return;
            EternalEdictBending.Chosen chosen = all.get(picks.getFirst());
            Edict now = voice.spoken.get(p);
            if (now != null) {
                if (now.target.equals(chosen.id())) takeBack(voice, p, "You take your word back. " + now.name + " keeps its fate.");
                return;
            }
            if (chosenOne(voice, p, chosen) == null) return;
            voice.chosen.put(p, chosen);
            voice.menu.open(p);
        }).open(player);
        return true;
    }

    private static boolean refuses(ServerPlayer player, String why) {
        EternalEdict.refuse(player, why);
        return false;
    }

    /**
     * Somebody has already named this one's end, and this voice cannot name another: a lent voice never beside any other word, the
     * Pathway's own never beside a lent one. (Two Goddesses may each name an end for the same creature.)
     */
    static boolean isTaken(EternalEdictVoice voice, UUID target) {
        for (EternalEdictVoice other : EternalEdictVoice.ALL)
            if (other != OWN || voice != OWN) for (Edict edict : other.spoken.values()) if (edict.target.equals(target)) return true;
        return false;
    }

    /** isTaken, and they are told so. */
    private static boolean refusesTaken(EternalEdictVoice voice, ServerPlayer player, UUID target, String name) {
        if (!isTaken(voice, target)) return false;
        EternalEdict.refuse(player, "The end of " + name + " has already been named, and nobody can meet two. Wait until it has come, or is undone.");
        return true;
    }

    /** The one chosen, if its end can still be named; else it says why. */
    private static @Nullable LivingEntity chosenOne(EternalEdictVoice voice, ServerPlayer player, EternalEdictBending.Chosen chosen) {
        LivingEntity one = Connection.find(player.level().getServer(), chosen.id());
        if (one != null && one.isAlive() && one.level() == player.level() && FateThreads.count(player, one) >= voice.threads())
            return refusesTaken(voice, player, chosen.id(), chosen.name()) ? null : one;
        EternalEdict.refuse(player, one != null && FateThreads.count(player, one) > 0 && voice.threads() > 1
                ? "You hold too few threads of " + chosen.name() + " now. It takes " + voice.threads() + "." : "The thread to " + chosen.name() + " has slipped out of your hand.");
        return null;
    }

    static boolean choseFriend(EternalEdictVoice voice, Player player) {
        EternalEdictBending.Chosen chosen = voice.chosen.get(player);
        LivingEntity one = chosen == null || !(player.level() instanceof ServerLevel sl) ? null : Connection.find(sl.getServer(), chosen.id());
        return one != null && Spells.isFriend(player, one);
    }

    static void name(EternalEdictVoice voice, ServerPlayer player, End end) {
        EternalEdictBending.Chosen chosen = voice.chosen.remove(player);
        LivingEntity one = chosen == null || voice.spoken.has(player) ? null : chosenOne(voice, player, chosen);
        if (one == null || end != End.FORGIVEN && Spells.isFriend(player, one)) return;
        if (voice.pays(player, one, end)) speak(voice, player, one, end);
    }

    static void speak(ServerPlayer player, LivingEntity target, End end) {
        speak(OWN, player, target, end);
    }

    /** The end is named: both see it coming. */
    static boolean speak(EternalEdictVoice voice, ServerPlayer player, LivingEntity target, End end) {
        if (!(target.level() instanceof ServerLevel sl) || refusesTaken(voice, player, target.getUUID(), target.getDisplayName().getString())) return false;
        Edict edict = new Edict(target, end, sl.getGameTime() + EDICT_TICKS);
        voice.spoken.put(player, edict);
        EternalEdictFxHighest.edictSpoken(sl, player, target, end.id, EDICT_TICKS);
        voice.named(player, target, end, EDICT_TICKS);
        HudTimer.show(player, voice.id, edict.name + end.words, EDICT_TICKS, end == End.FORGIVEN ? RGB : RED);
        if (!(target instanceof ServerPlayer they)) return true;
        HudTimer.show(they, voice.onYou(), "Your named end", EDICT_TICKS, end == End.FORGIVEN ? RGB : RED);
        Spells.tell(they, Component.literal(player.getDisplayName().getString() + " has named your end. In 30 seconds " + switch (end) {
            case DEATH -> "you die.";
            case SLEEP -> "you fall asleep.";
            case EXILE -> "you leave this world for a while.";
            case SERVICE -> "you can no longer harm them.";
            case FORGIVEN -> "you are forgiven.";
        } + (end == End.FORGIVEN ? "" : " " + voice.undoes())));
        return true;
    }

    static boolean takeBack(ServerPlayer player, @Nullable String words) {
        return takeBack(OWN, player, words);
    }

    /** The named end is undone. False: there was none. */
    static boolean takeBack(EternalEdictVoice voice, ServerPlayer player, @Nullable String words) {
        Edict edict = voice.spoken.remove(player);
        if (edict == null) return false;
        HudTimer.hide(player, voice.id);
        if (words != null) Spells.tell(player, Component.literal(words));
        LivingEntity target = Connection.find(player.level().getServer(), edict.target);
        if (target != null && target.level() instanceof ServerLevel sl) EternalEdictFxHighest.edictUndone(sl, target);
        voice.undone(player, target);
        if (target instanceof ServerPlayer they) {
            HudTimer.hide(they, voice.onYou());
            Spells.tell(they, Component.literal("The end that was named for you is undone."));
        }
        return true;
    }

    /** Whatever they have named, with any voice, is undone. */
    static void takeAllBack(ServerPlayer player, @Nullable String words) {
        for (EternalEdictVoice voice : EternalEdictVoice.ALL) takeBack(voice, player, words);
    }

    private static void edictTick(EternalEdictVoice voice, ServerPlayer player, ServerLevel sl) {
        Edict edict = voice.spoken.get(player);
        if (edict == null) return;
        LivingEntity target = Connection.find(sl.getServer(), edict.target);
        long late = sl.getGameTime() - edict.due;
        if (late < 0) return;
        if (target != null) {
            arrives(voice, player, target, edict);
        } else if (late > EDICT_WAITS) {
            takeBack(voice, player, edict.name + " was never found again. The end you named fades.");
        } else if (!edict.waits) {
            edict.waits = true;
            Spells.tell(player, Component.literal(edict.name + " is nowhere to be found. Its end comes as soon as it is."));
        }
    }

    private static void arrives(EternalEdictVoice voice, ServerPlayer player, LivingEntity target, Edict edict) {
        voice.spoken.remove(player);
        HudTimer.hide(player, voice.id);
        if (target instanceof ServerPlayer they) HudTimer.hide(they, voice.onYou());
        comes(voice, player, target, edict.end);
    }

    /** What they named comes now, without the rest of the wait. False: there is none, or whoever it is for can't be found. */
    static boolean hasten(EternalEdictVoice voice, ServerPlayer player) {
        Edict edict = voice.spoken.get(player);
        LivingEntity target = edict == null ? null : Connection.find(player.level().getServer(), edict.target);
        if (target == null) return false;
        arrives(voice, player, target, edict);
        return true;
    }

    /** One whose end was named died before it came. */
    private static void metAnotherEnd(LivingEntity dead) {
        if (!(dead.level() instanceof ServerLevel sl)) return;
        for (EternalEdictVoice voice : EternalEdictVoice.ALL) {
            if (voice.spoken.isEmpty()) continue;
            for (Map.Entry<UUID, Edict> entry : List.copyOf(voice.spoken.entrySet())) {
                if (entry.getValue().target.equals(dead.getUUID()) && sl.getServer().getPlayerList().getPlayer(entry.getKey()) instanceof ServerPlayer player)
                    takeBack(voice, player, entry.getValue().name + " has met another end.");
            }
        }
    }

    static void comes(ServerPlayer player, LivingEntity target, End end) {
        comes(OWN, player, target, end);
    }

    /** The named end comes. */
    static void comes(EternalEdictVoice voice, ServerPlayer player, LivingEntity target, End end) {
        if (!(target.level() instanceof ServerLevel sl)) return;
        String name = target.getDisplayName().getString();
        if (end != End.FORGIVEN && Spells.isFriend(player, target)) {
            Spells.tell(player, Component.literal(name + " is your friend now. The end you named fades."));
            return;
        }
        EternalEdictFxHighest.edictComes(sl, target, end.id);
        voice.comes(player, target, end);
        boolean came = switch (end) {
            case DEATH -> voice.kills(player, target);
            case SLEEP -> sleeps(voice, player, target);
            case EXILE -> Exile.banish(target, voice.lasts(player, target, Spells.holdLength(target, EDICT_EXILE)));
            case SERVICE -> serves(voice, player, target);
            case FORGIVEN -> forgiven(player, target);
        };
        Spells.tell(player, Component.literal(!came ? "The end you named finds no hold on " + name + "." : name + switch (end) {
            case DEATH -> target.isAlive() ? " was struck by its end, and still lives." : " is dead, as it was said.";
            case SLEEP -> " sleeps, as it was said.";
            case EXILE -> " has left the world, as it was said.";
            case SERVICE -> target instanceof Player ? " cannot harm you, as it was said." : " serves you, as it was said.";
            case FORGIVEN -> " is forgiven.";
        }));
    }

    /** A player's death can still be cheated by whatever cheats death; a mortal creature's cannot. */
    static boolean dies(ServerPlayer player, LivingEntity target) {
        if (target instanceof Player) {
            target.stopUsingItem();                             // no raised shield stops it
            Spells.strike(player, target, Math.max(EDICT_DEATH, target.getMaxHealth() * 5));
        } else Spells.strikeTrue(player, target, Spells.isBoss(target) ? target.getMaxHealth() * EDICT_DEATH_BOSS : EDICT_DEATH);
        return true;
    }

    private static boolean sleeps(EternalEdictVoice voice, ServerPlayer player, LivingEntity target) {
        if (target instanceof Player) return Slumber.put(target, voice.lasts(player, target, Spells.holdLength(target, EDICT_SLEEP)), Slumber.Kind.DEEP);
        return Slumber.put(target, voice.lasts(player, target, Spells.isBoss(target) ? EDICT_SLEEP_BOSS : EDICT_SLEEP), Slumber.Kind.ETERNAL);
    }

    private static boolean serves(EternalEdictVoice voice, ServerPlayer player, LivingEntity target) {
        if (target instanceof ServerPlayer they) {
            int bound = voice.lasts(player, target, EDICT_SERVICE_PLAYER);
            SERVING.put(they.getUUID(), new Service(player.getUUID(), they.level().getGameTime() + bound));
            HudTimer.show(they, voice.onYou(), "You cannot harm " + player.getDisplayName().getString(), bound, RED);
            Spells.tell(they, Component.literal("As it was said: you cannot harm " + player.getDisplayName().getString() + "."));
            return true;
        }
        if (!(target instanceof Mob mob)) return false;
        if (Marionette.isMarionette(mob) && !Marionette.isSummoned(mob)) Marionette.release(mob);
        int ticks = voice.lasts(player, mob, Spells.holdLength(mob, EDICT_SERVICE));
        if (HelpingHand.send(mob, player, player.getLastHurtByMob(), ticks, EDICT_CALM)) return true;
        LoseTrack.forget(mob, player);                          // it cannot follow them, but it does not raise a hand against them
        Forgotten.apply(mob, player, ticks);
        return true;
    }

    private static boolean forgiven(ServerPlayer player, LivingEntity target) {
        Healing.apply(player, target, target.getMaxHealth());
        Spells.cleanse(target);
        LuckUse.purify(target);
        long now = target.level().getGameTime();
        PEACE.removeIf(peace -> peace.until <= now || peace.goddess.equals(player.getUUID()) && peace.forgiven.equals(target.getUUID()));
        PEACE.add(new Peace(player.getUUID(), target.getUUID(), now + EDICT_PEACE));
        if (target instanceof Mob mob) {
            LoseTrack.forget(mob, player);
            Forgotten.apply(mob, player, EDICT_PEACE);
        }
        if (target instanceof ServerPlayer they) Spells.tell(they, Component.literal("You are forgiven. There is peace between you and "
                + player.getDisplayName().getString() + " for a day, until one of you strikes the other."));
        return true;
    }

    static boolean atPeace(LivingEntity one, LivingEntity other) {
        return peaceBetween(one, other) != null;
    }

    private static @Nullable Peace peaceBetween(LivingEntity one, LivingEntity other) {
        if (PEACE.isEmpty()) return null;
        UUID a = one.getUUID(), b = other.getUUID();
        long now = one.level().getGameTime();
        for (Peace peace : PEACE)
            if (peace.until > now && (peace.goddess.equals(a) && peace.forgiven.equals(b) || peace.goddess.equals(b) && peace.forgiven.equals(a))) return peace;
        return null;
    }

    /** Whoever strikes the other ends it, for both. */
    private static void peaceBroken(LivingEntity striker, LivingEntity struck) {
        Peace peace = peaceBetween(striker, struck);
        if (peace == null) return;
        PEACE.remove(peace);
        if (struck instanceof Mob mob) Forgotten.remember(mob, striker);
        if (striker instanceof Mob mob) Forgotten.remember(mob, struck);
        for (LivingEntity one : List.of(striker, struck))
            if (one instanceof ServerPlayer player) Spells.tell(player, Component.literal("The peace between you and "
                    + (one == striker ? struck : striker).getDisplayName().getString() + " is broken."));
    }

    // =========================
    // Eternal Life
    // =========================

    private record Returning(long due, ServerLevel level, Vec3 died) {}

    private static final PlayerMap<Returning> RETURNING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    /** True: the death did not happen. */
    static boolean diedNot(LivingDeathEvent event) {
        return event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel sl
                && EternalEdict.isEternalEdict(player, EternalEdict.ETERNAL_EDICT) && diedNot(player, event.getSource(), livesAround(player, sl), sl);
    }

    /** The same with so many lives near: they go into the river, and come out of it again. */
    static boolean diedNot(ServerPlayer player, @Nullable DamageSource source, int lives, ServerLevel sl) {
        DeathSaves.Check save = DeathSaves.check(player, source).rules(Decree.Rule.RESURRECTION);
        if (!save.ok()) return false;
        int step = step(player);
        if (lives < LIVES[step]) {
            Spells.tell(player, Component.literal("The river needs " + LIVES[step] + " lives near you to bring you back. It found " + lives + "."));
            return false;
        }
        if (!save.claim()) return false;
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        kept.putInt(RETURNS, step + 1);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        int ticks = RETURN_TICKS[step];
        Timers.kept(player).start(RETURNED, ticks + RETURNS_COUNT);
        player.stopRiding();
        StandBack.up(player, RETURN_HEALTH, 0);
        RETURNING.put(player, new Returning(sl.getGameTime() + ticks, sl, player.position()));
        // out of the world: unseen, unhurt, unable to do anything, and brought back even after a restart
        if (!Exile.banish(player, ticks + 20)) Invulnerable.grant(player, ticks);
        DeathSaves.grace(player, ticks);                        // a Decree against concealment leaves them in plain sight, unable to move
        HudTimer.show(player, RETURNING_TIMER, "The river carries you", ticks, BLUE);
        EternalEdictFxHighest.intoTheRiver(sl, player, ticks);
        Spells.tell(player, Component.literal("You die, and the river of fate carries you on."));
        return true;
    }

    /**
     * Eternal Life would catch this blow: she is the Goddess, enough others live near, and nothing forbids it. Only asks. For a save that
     * is asked before this one and would rather not be spent (The Fate Spindle's own).
     */
    public static boolean wouldNotDie(ServerPlayer player, @Nullable DamageSource source) {
        return player.level() instanceof ServerLevel sl && EternalEdict.isEternalEdict(player, EternalEdict.ETERNAL_EDICT)
                && DeathSaves.check(player, source).rules(Decree.Rule.RESURRECTION).ok() && livesAround(player, sl) >= LIVES[step(player)];
    }

    /** How often they came back lately (the last step holds for every later one). */
    static int step(Player player) {
        if (!Timers.kept(player).active(RETURNED)) return 0;
        int returns = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getIntOr(RETURNS, 0);
        return Math.clamp(returns, 0, LIVES.length - 1);
    }

    /** Everything near that truly lives: nothing built, called up or feigned. */
    static int livesAround(LivingEntity who, ServerLevel sl) {
        int lives = 0;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(LIVES_RADIUS), one -> isALife(who, one)))
            if (one.distanceToSqr(who) <= LIVES_RADIUS * LIVES_RADIUS) lives++;
        return lives;
    }

    static boolean isALife(LivingEntity who, LivingEntity one) {
        return one != who && one.isAlive() && !one.isSpectator() && !(one instanceof ArmorStand) && !FalseBody.isFalse(one)
                && !Construct.isConstruct(one) && !Dispel.isConjured(one);
    }

    static boolean isReturning(Player player) {
        return RETURNING.has(player);
    }

    /** They step out of the river again, as far from their enemies as they can near by. */
    static void comeBack(ServerPlayer player, ServerLevel sl) {
        Returning from = RETURNING.remove(player);
        if (from == null) return;
        HudTimer.hide(player, RETURNING_TIMER);
        Vec3 at = from.level == sl ? from.died : player.position();         // a portal took them meanwhile: not to the old place's numbers in this world
        Exile.bringBack(player);
        Invulnerable.end(player);
        Vec3 spot = SafeSpots.safest(player, sl, at, RETURN_RANGE, Spells.enemiesAround(player, sl, at, RETURN_RANGE * 2));
        if (spot == null) spot = StandBack.spotNear(player, at);
        Teleport.of(player).ignoringTeleportRoots().fallGuard(100).go(sl, spot == null ? at : spot);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        StandBack.up(player, RETURN_HEALTH, RETURN_GRACE);
        DeathSaves.grace(player, RETURN_GRACE);
        EternalEdictFxHighest.outOfTheRiver(sl, player);
        Spells.tell(player, Component.literal("You step out of the river. If you die again within ten minutes, it needs " + LIVES[step(player)] + " lives near you."));
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        Returning returning = RETURNING.get(player);
        if (returning != null && returning.due <= sl.getGameTime()) comeBack(player, sl);
        for (EternalEdictVoice voice : EternalEdictVoice.ALL) edictTick(voice, player, sl);
    }

    /** True stops the blow: one who serves cannot harm the one they serve. */
    static boolean attacked(LivingAttackEvent event) {
        if (SERVING.isEmpty() || !(event.getSource().getEntity() instanceof ServerPlayer striker)) return false;
        Service service = SERVING.get(striker.getUUID());
        if (service == null) return false;
        if (service.until <= striker.level().getGameTime()) {
            SERVING.remove(striker.getUUID());
            return false;
        }
        if (!service.master.equals(event.getEntity().getUUID())) return false;
        striker.sendOverlayMessage(Component.literal("You cannot raise your hand against them.").withStyle(ChatFormatting.RED));
        return true;
    }

    static void hurt(LivingHurtEvent event) {
        if (!PEACE.isEmpty() && event.getSource().getEntity() instanceof LivingEntity striker && striker != event.getEntity()) peaceBroken(striker, event.getEntity());
    }

    static void clearState(Player player) {
        Zone.close(player, RIVER);
        for (EternalEdictVoice voice : EternalEdictVoice.ALL) voice.chosen.remove(player);
        RETURNING.remove(player);
        if (player instanceof ServerPlayer one) takeAllBack(one, null);
        for (String timer : List.of(RIVER, EDICT, RETURNING_TIMER)) HudTimer.hide(player, timer);
    }

    /** What only this class listens to. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class JudgementEvents {

        private JudgementEvents() {}

        /** HIGHEST: the river costs nothing, so it is asked before the deaths that were arranged. */
        @SubscribeEvent(priority = Priority.HIGHEST)
        public static boolean onRiverDeath(LivingDeathEvent event) {
            return !event.getEntity().level().isClientSide() && keptAlive(event.getEntity(), event.getSource());
        }

        /** LOWEST: they are really dead. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onNamedDeath(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) metAnotherEnd(event.getEntity());
        }

        @SubscribeEvent
        public static void onJudgementServerStops(ServerStoppingEvent event) {
            SERVING.clear();
            PEACE.clear();
            KEPT_ALIVE.clear();
        }
    }
}
