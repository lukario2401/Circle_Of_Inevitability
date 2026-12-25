package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The rules behind the Edicts (part 5): whom a law binds, who has heard it, which deed breaks it, when it answers, and how it ends. Edicts is
 * the way in, for every other part too; nothing outside this class touches a law that stands. Numbers: SpindleTuning, part 5.
 *
 * WHO IS BOUND (sideOf). ENEMIES are SpindleFoes.isFoe. FRIENDS are the writer's friends, their servants and the writer's own. EVERYONE is
 * all of these, every other player, the creatures that are nobody's enemy but can fight, and the writer. Never a harmless animal, a
 * villager, an armour stand, a spectator, a player in creative, nor whoever a Zone shelter keeps out of fields. (A friend, too, has to be
 * able to fight: a horse is not judged for jumping.)
 *
 * WHO HAS HEARD IT. Only they are bound: whoever is within EDICT_HEARD blocks of the writer, sees them, or is hunting somebody already.
 * What was heard stays heard while that law stands, and a player reads its words once over the hotbar.
 *
 * WHAT COUNTS. A deed (combat/Deeds) that began after its doer heard the law, within EDICT_RANGE blocks of the writer, once in
 * EDICT_PAUSE. One deed is answered once, however often it is told (a shield that stops ten blows went up once).
 *
 * WHEN IT ANSWERS. At the end of the tick, never inside the event that told of the deed: nobody is hurt in the middle of their own heal or
 * blow. EDICT_ANSWERS of them in a tick for each writer, the rest in the next ones. Whether the breaker is still bound is asked again
 * then, and whether something lets them slip it (Zone.escapes, which may use itself up) last of all.
 *
 * NOTHING GOES ROUND. All a law does runs in Deeds.quietly, which holds for what it leaves behind too, and whoever it struck reels for
 * EDICT_REELS ticks: nothing of that is a deed, for no law of anybody's.
 *
 * THE THIRD TIME (EDICT_BREACHES) a foe is answered and then the Judge's blade comes down (SpindleBlade.judge), for one boss at most once in
 * STROKE_BOSS_EVERY_SECONDS, whichever law and whoever's; until then its count goes on. The Judge does not come for a friend, a servant or a
 * neutral creature: that time the law itself strikes EDICT_THIRD times as hard, and it never kills one of the writer's own. The writer's
 * third time unmakes the law. After it the count starts over.
 *
 * WHILE THE RIVER HAS THE WRITER (EternalLife.isAway) the laws stand and answer nothing. Their time goes on.
 *
 * HOW IT ENDS. Its time, the writer's word, the same words spoken again, the writer's third breach, whatever ends or wears the fields of
 * others (all laws of one writer hang on one small Zone round them), the closed eye, the spindle put away, death, logout, another world, a
 * server that stops. Each law tells its end once.
 *
 * WHAT IT COSTS THE SERVER. One look round for each writer every EDICT_BEAT ticks, however many laws they have, with EDICT_LOOKS sight
 * lines at most; it keeps Deeds.watch going only on those bound by a law that needs it. Everything else is one map lookup when Deeds
 * tells something, and Deeds tells nothing while no law stands anywhere.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class EdictRules {

    /** The Zone all laws of one writer hang on. It has no ground of its own: the looking round is done here. */
    static final String ZONE = "fate_spindle_edicts";
    /** In the spindle's saved state on the player: the game time from which they can write again. */
    private static final String READY = "fate_spindle/edict_ready";
    /** On a boss: the Judge came for it because of a law, whoever's. */
    static final String JUDGED = "circle_of_inevitability_fate_spindle_edict_judged";
    /** What began no later than this after a deed that was counted is that same deed: how long a shield is up is counted a little unevenly. */
    private static final int SAME = 2;
    /** A player who comes into range of several laws at once reads them one after another, so many ticks apart. */
    private static final int READS = 40;
    /** No more often than this (ticks) the writer is told of somebody's third breach. */
    private static final int TOLD_EVERY = 20;

    /** Long before any game time, and far from where a long ends. */
    private static final long NEVER = Long.MIN_VALUE / 2;

    /** What one law remembers of one who has heard it. Times are game times. */
    private static final class Ear {
        /** Since when it has heard the law, from when on it can break it again, and when the last deed that counted began. */
        long since, next = NEVER, counted = NEVER;
        int times;

        Ear(long since) { this.since = since; }
    }

    private static final class Law {
        final int id, slot;
        final Edict edict;
        final Edicts.When when;
        final Edicts.Then then;
        final String words;
        final int ticks;
        final Map<UUID, Ear> heard = new HashMap<>();
        long until;
        int breaches;
        boolean stands = true;

        Law(int id, int slot, Edict edict, Edicts.When when, Edicts.Then then, long now) {
            this.id = id;
            this.slot = slot;
            this.edict = edict;
            this.when = when;
            this.then = then;
            words = Edicts.sentence(edict);
            ticks = SpindleTuning.EDICT_LASTS;
            until = now + ticks;
        }

        boolean needsWatching() { return Deeds.needsWatching(when.deed()); }

        Edicts.Standing standing(long now) {
            return new Edicts.Standing(id, slot, edict, words, (int) Math.clamp(until - now, 0, ticks), ticks, breaches);
        }
    }

    /** A deed that waits for its answer. */
    private record Broken(Law law, Ear ear, LivingEntity who, @Nullable LivingEntity other) {}

    /** All laws of one writer. There is none without a law. */
    private static final class Book {
        final ServerPlayer writer;
        final ServerLevel level;
        final double range = SpindleTuning.EDICT_RANGE;
        final List<Law> laws = new ArrayList<>();
        final Deque<Broken> waiting = new ArrayDeque<>();
        final long opened;
        /** When the writer was last told of somebody's third breach. */
        long told = NEVER;
        /** Ticks its zone was worn by, already taken from its laws; and whose turn it is to be looked for. */
        int worn, turn;

        Book(ServerPlayer writer, ServerLevel level) {
            this.writer = writer;
            this.level = level;
            opened = level.getGameTime();
        }

        long now() { return level.getGameTime(); }
    }

    private static final Map<UUID, Book> BOOKS = new HashMap<>();
    private static int numbers;

    static {
        Deeds.addListener(() -> !BOOKS.isEmpty(), EdictRules::did);
    }

    private EdictRules() {}

    /** Once, from SpindleWiring. (The deeds are heard from the moment this class is there.) */
    static void connect() {
        FateSpindle.onEnd((player, why) -> close(player, Edicts.End.valueOf(why.name())));      // the names are the same
    }

    // =========================
    // Writing
    // =========================

    static @Nullable String refusal(ServerPlayer player, @Nullable Edict edict) {
        String why = Edicts.whyNot(edict);
        if (why != null) return why;
        if (!player.isAlive() || player.isSpectator() || EternalLife.isAway(player)) return "Nobody hears you now.";
        if (!FateSpindle.carries(player)) return "Without the spindle your word is no law.";
        if (!FateSpindle.unsealed(player)) return "The eye of the spindle is closed.";
        // whatever keeps the spindle's R from them keeps them from this too: a page that was open before is no way round
        if (DeedBans.forbids(player, Deeds.ABILITY)) return "You can use no power now.";
        Component guarded = FateSpindle.UNIQUENESS.refusal(player, FateSpindle.UNIQUENESS.power(SpindlePowers.key("write_an_edict")));
        if (guarded != null) return guarded.getString();
        // ...and so do a silence, a root on their powers or hands and a lock on artifacts (SealedArtifactItem.isLocked: then R does nothing)
        if (ArtifactLock.has(player) || AbilityLock.isLocked(player) || Root.has(player, RootRestriction.ABILITIES) || Root.has(player, RootRestriction.USE_ITEMS)) return "You can use no power now.";
        int left = cooldownLeft(player);
        if (left > 0) return "Fate still weighs your last word. " + (left + 19) / 20 + " s more.";
        Book book = book(player);
        if (book != null && same(book, edict) == null && freeSlot(book) < 0) return "Your laws are as many as can stand. Strike one out first.";
        return null;
    }

    static @Nullable String write(ServerPlayer player, @Nullable Edict edict) {
        String why = refusal(player, edict);
        if (why != null) return why;
        ServerLevel level = player.level();
        long now = level.getGameTime();
        Law old = book(player) instanceof Book has ? same(has, edict) : null;
        if (old != null) end(book(player), old, Edicts.End.REPLACED);
        Book book = book(player);
        if (book == null) BOOKS.put(player.getUUID(), book = new Book(player, level));
        else wears(book);                                                   // what was worn until now is not taken from the new one
        int slot = old != null && isFree(book, old.slot) ? old.slot : freeSlot(book);
        if (slot < 0) return "Your laws are as many as can stand. Strike one out first.";       // (somebody told of the old one's end wrote another)

        Law law = new Law(++numbers, slot, edict, Edicts.when(edict.when()), Edicts.then(edict.then()), now);
        if (edict.who().bindsWriter()) law.heard.put(player.getUUID(), new Ear(now + 1));        // to speak it is no deed of theirs under it
        book.laws.add(law);
        FateSpindle.UNIQUENESS.state(player).putLong(READY, now + SpindleTuning.EDICT_WAIT);
        FateDebt.add(player, SpindleTuning.DEBT_LAW);
        FateSpindleFx.edictSpoken(player, slot, law.words, book.range, law.ticks, edict.who() == Edict.Who.EVERYONE);
        holdZone(book, law);
        if (law.stands) Edicts.tellWritten(player, law.standing(now));
        return null;
    }

    /** The zone lasts as long as the last of the laws, and whoever is there hears this one at once. */
    private static void holdZone(Book book, Law law) {
        int needs = law.ticks + 1, left = Zone.ticksLeft(book.writer, ZONE);
        if (left > 0) {
            if (left < needs) Zone.extend(book.writer, ZONE, needs - left);
            looksRound(book);
        } else Zone.around(book.writer, 1).lasts(needs).every(SpindleTuning.EDICT_BEAT).affects(one -> false)
                .onPulse(ticks -> looksRound(book)).onEnd(() -> zoneEnded(book)).open(book.writer, book.level, ZONE);
    }

    private static @Nullable Law same(Book book, Edict edict) {
        for (Law law : book.laws) if (law.edict.equals(edict)) return law;
        return null;
    }

    private static boolean isFree(Book book, int slot) {
        for (Law law : book.laws) if (law.slot == slot) return false;
        return true;
    }

    /** The first empty place, or -1. */
    private static int freeSlot(Book book) {
        for (int slot = 0; slot < SpindleTuning.EDICT_MOST; slot++) if (isFree(book, slot)) return slot;
        return -1;
    }

    static int cooldownLeft(ServerPlayer player) {
        long left = FateSpindle.UNIQUENESS.state(player).getLongOr(READY, 0L) - player.level().getGameTime();
        return left <= 0 || left > SpindleTuning.EDICT_WAIT ? 0 : (int) left;                   // more: another world's clock
    }

    // =========================
    // Asking, and ending
    // =========================

    /** Their book, if they have laws and are still who and where they were when they wrote them. */
    private static @Nullable Book book(ServerPlayer player) {
        Book book = BOOKS.get(player.getUUID());
        if (book == null || book.writer == player && book.level == player.level()) return book;
        zoneEnded(book);                                                    // a new body, another world, and nobody said so
        return null;
    }

    static List<Edicts.Standing> standing(ServerPlayer player) {
        Book book = book(player);
        if (book == null) return List.of();
        long now = book.now();
        return book.laws.stream().map(law -> law.standing(now)).toList();
    }

    private static @Nullable Law find(@Nullable Book book, int id) {
        if (book != null) for (Law law : book.laws) if (law.id == id) return law;
        return null;
    }

    static boolean strikeOut(ServerPlayer player, int id) {
        Book book = book(player);
        Law law = find(book, id);
        return law != null && end(book, law, Edicts.End.STRUCK_OUT);
    }

    static void close(ServerPlayer player, Edicts.End why) {
        Book book = BOOKS.get(player.getUUID());
        if (book != null) for (Law law : List.copyOf(book.laws)) end(book, law, why);
    }

    /** It stands no longer. The last one closes the book. False when it had ended already. */
    private static boolean end(Book book, Law law, Edicts.End why) {
        if (!law.stands) return false;
        Edicts.Standing was = law.standing(book.now());
        law.stands = false;
        book.laws.remove(law);
        if (book.laws.isEmpty()) {
            book.waiting.clear();
            if (BOOKS.remove(book.writer.getUUID(), book)) Zone.close(book.writer, ZONE);
        }
        try {
            FateSpindleFx.edictEnds(book.writer, law.slot);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Fate Spindle: the look of an Edict failed to end", e);
        }
        Edicts.tellEnded(book.writer, was, why);
        return true;
    }

    /** Whatever still stands when the zone is gone: its time was over, the writer is not there, or something tore it. */
    private static void zoneEnded(Book book) {
        ServerPlayer writer = book.writer;
        Edicts.End why = writer.getHealth() <= 0 ? Edicts.End.DEATH
                : writer.isRemoved() ? writer.hasDisconnected() ? Edicts.End.LOGOUT : Edicts.End.DIMENSION      // (gone, or in a new body)
                : writer.level() != book.level ? Edicts.End.DIMENSION : Edicts.End.TORN;
        long now = book.now();
        for (Law law : List.copyOf(book.laws)) end(book, law, why == Edicts.End.TORN && law.until <= now ? Edicts.End.TIME : why);
    }

    /** The open spindle is still on them. If not, everything of it that ended with it is told now, not a second from now. */
    private static boolean holds(Book book) {
        ServerPlayer writer = book.writer;
        if (!Spells.casterStillHere(writer, book.level)) return false;                          // (the zone sees to that)
        if (FateSpindle.unsealed(writer)) return true;
        boolean carried = FateSpindle.carries(writer);
        FateSpindle.watch(writer);
        close(writer, carried ? Edicts.End.SEALED : Edicts.End.PUT_AWAY);
        return false;
    }

    // =========================
    // Whom a law binds, and who has heard it
    // =========================

    /** What this one is to the writer. NONE: nothing that a law could bind. */
    static Breach.Side sideOf(ServerPlayer writer, LivingEntity one) {
        if (one == writer) return Breach.Side.ME;
        if (one.getUUID().equals(writer.getUUID()) || !one.isAlive() || !canFight(one)
                || one instanceof Player player && (player.isCreative() || player.isSpectator())) return Breach.Side.NONE;
        if (Spells.isFriend(writer, one) || Organisations.masterOf(one) instanceof Player master && Spells.isFriend(writer, master)) return Breach.Side.FRIEND;
        if (SpindleFoes.isFoe(writer, one)) return Breach.Side.FOE;
        return Spells.isEnemy(writer, one) ? Breach.Side.OTHER : Breach.Side.NONE;              // (hidden from them, or in a sealed place)
    }

    /** Players, monsters, whatever fights back or fights for somebody, and whatever has somebody to fight now. No cattle, no villagers. */
    private static boolean canFight(LivingEntity one) {
        return one instanceof Player || one instanceof Enemy || one instanceof Mob mob
                && (mob instanceof NeutralMob || mob instanceof RangedAttackMob || mob.getTarget() != null || Beyonders.isBeyonder(mob)
                || Marionette.masterId(mob) != null || Construct.ownerOf(mob) != null || Companion.ownerOf(mob) != null || MobFriends.isFriendMob(mob));
    }

    private static boolean binds(Law law, Breach.Side side) {
        return switch (law.edict.who()) {
            case ENEMIES -> side == Breach.Side.FOE;
            case FRIENDS -> side == Breach.Side.FRIEND;
            case EVERYONE -> side != Breach.Side.NONE;
            case ME -> side == Breach.Side.ME;
        };
    }

    /** Whether their own harm can reach the writer now: not in creative, nor whoever is spared the prices. A blessing always can. */
    private static boolean suffers(Book book, Law law) {
        if (!law.then.harm()) return true;
        Wielder wielder = SpindlePrices.wielder(book.writer);
        return wielder != null && UniquenessItem.active(Edicts.PRICE, wielder);
    }

    /** The one look round for all laws of this writer: who hears what is new to them, and who has to be watched (Deeds.watch). */
    private static void looksRound(Book book) {
        if (book.laws.isEmpty() || !holds(book)) return;
        wears(book);
        ServerPlayer writer = book.writer;
        int watch = SpindleTuning.EDICT_BEAT * 2;
        if (needsWatching(book, writer)) Deeds.watch(writer, watch);
        double reach = book.range * book.range, near = SpindleTuning.EDICT_HEARD * SpindleTuning.EDICT_HEARD;
        List<LivingEntity> unseen = new ArrayList<>();
        for (LivingEntity one : book.level.getEntitiesOfClass(LivingEntity.class, new AABB(writer.position(), writer.position()).inflate(book.range),
                one -> one != writer && one.isAlive() && canFight(one) && one.distanceToSqr(writer) <= reach)) {
            if (needsWatching(book, one)) Deeds.watch(one, watch);
            if (!hasNews(book, one)) continue;
            if (one.distanceToSqr(writer) <= near || one instanceof Mob mob && mob.getTarget() != null) hears(book, one);
            else unseen.add(one);
        }
        // a line of sight is the dear part: so many each time, and everybody in turn
        int looks = Math.min(SpindleTuning.EDICT_LOOKS, unseen.size());
        for (int i = 0; i < looks; i++) {
            LivingEntity one = unseen.get((book.turn + i) % unseen.size());
            if (writer.hasLineOfSight(one)) hears(book, one);
        }
        book.turn = unseen.isEmpty() ? 0 : (book.turn + looks) % unseen.size();
    }

    /** Whatever makes the fields of others age or wear (combat/Weathering) wears the zone, and so the laws. */
    private static void wears(Book book) {
        int more = Zone.ticksOpen(book.writer, ZONE) - (int) (book.now() - book.opened) - book.worn;
        if (more <= 1) return;                                              // (one tick more or less is only where in the tick it was opened)
        book.worn += more;
        for (Law law : book.laws) law.until -= more;
    }

    /** One of the laws it has heard is about a deed that nobody would tell of otherwise. */
    private static boolean needsWatching(Book book, LivingEntity one) {
        for (Law law : book.laws) if (law.needsWatching() && law.heard.containsKey(one.getUUID())) return true;
        return false;
    }

    /** There is a law that binds it and that it has not heard yet. */
    private static boolean hasNews(Book book, LivingEntity one) {
        Breach.Side side = null;
        for (Law law : book.laws) {
            if (law.heard.containsKey(one.getUUID())) continue;
            if (side == null) side = sideOf(book.writer, one);
            if (binds(law, side)) return !Zone.isSheltered(book.writer, one);
        }
        return false;
    }

    private static void hears(Book book, LivingEntity one) {
        Breach.Side side = sideOf(book.writer, one);
        long now = book.now();
        int read = 0;
        for (Law law : book.laws) {
            if (!binds(law, side) || law.heard.putIfAbsent(one.getUUID(), new Ear(now)) != null) continue;
            if (law.needsWatching()) Deeds.watch(one, SpindleTuning.EDICT_BEAT * 2);
            if (one instanceof ServerPlayer they) Later.run(book.level, READS * read++, () -> {
                if (law.stands && Spells.casterStillHere(they, book.level)) say(they, law.words, ChatFormatting.WHITE);
            });
        }
    }

    // =========================
    // Deeds
    // =========================

    private static void did(LivingEntity who, String deed, @Nullable LivingEntity other, ServerLevel sl) {
        for (Book book : BOOKS.values()) {
            if (book.level != sl) continue;
            for (Law law : book.laws) if (law.when.deed().equals(deed)) counts(book, law, who, other, beganAt(who, deed), law.when.counts());
        }
    }

    /** When what was just told of began: before they heard the law it is no breach. */
    private static long beganAt(LivingEntity who, String deed) {
        return deed.equals(Deeds.STILL) ? who.level().getGameTime() - Deeds.STILL_TICKS : Deeds.began(who, deed);
    }

    static boolean broken(ServerPlayer writer, int id, LivingEntity breaker, @Nullable LivingEntity other) {
        Book book = book(writer);
        Law law = find(book, id);
        return law != null && breaker.level() == book.level && !Deeds.isQuiet() && !Deeds.isExcused(breaker) && counts(book, law, breaker, other, book.now(), null);
    }

    /** Whether this deed is one that the law answers. Then it waits for the end of the tick. The cheap questions come first. */
    private static boolean counts(Book book, Law law, LivingEntity who, @Nullable LivingEntity other, long began, Edicts.@Nullable Counts also) {
        Ear ear = law.heard.get(who.getUUID());
        long now = book.now();
        if (ear == null || now < ear.next || began < ear.since || began <= ear.counted + SAME || EternalLife.isAway(book.writer)
                || who.distanceToSqr(book.writer) > book.range * book.range || book.waiting.size() >= SpindleTuning.EDICT_WAITING) return false;
        if (!binds(law, sideOf(book.writer, who)) || who == book.writer && !suffers(book, law) || Zone.isSheltered(book.writer, who)) return false;
        if (also != null && !also.counts(book.writer, who, other)) return false;
        ear.next = now + (SpindleFoes.isBoss(who) ? SpindleTuning.EDICT_PAUSE_BOSS : SpindleTuning.EDICT_PAUSE);
        ear.counted = began;
        book.waiting.add(new Broken(law, ear, who, other));
        return true;
    }

    /** Last in the tick: what Deeds told in this one is answered in this one. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onEdictsTick(TickEvent.ServerTickEvent.Post event) {
        if (!BOOKS.isEmpty()) for (Book book : new ArrayList<>(BOOKS.values())) tick(book);
    }

    private static void tick(Book book) {
        long now = book.now();
        for (Law law : List.copyOf(book.laws)) if (law.until <= now) end(book, law, Edicts.End.TIME);
        if (book.waiting.isEmpty() || !holds(book)) return;
        // (an answer may end laws, or all of them: then nothing waits any more)
        for (int i = 0; i < SpindleTuning.EDICT_ANSWERS && !book.waiting.isEmpty(); i++) {
            Broken one = book.waiting.poll();
            try {
                answers(book, one);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Fate Spindle: the Edict \"{}\" failed", one.law.words, e);
            }
        }
    }

    // =========================
    // The answer
    // =========================

    private static void answers(Book book, Broken one) {
        Law law = one.law;
        LivingEntity who = one.who;
        ServerPlayer writer = book.writer;
        if (!law.stands || !Spells.casterStillHere(who, book.level) || !Spells.casterStillHere(writer, book.level) || EternalLife.isAway(writer)) return;
        Breach.Side side = sideOf(writer, who);
        if (!binds(law, side) || Zone.isSheltered(writer, who) || Zone.escapes(writer, who)) return;
        if (law.then.harm()) punishes(book, one, side);
        else Deeds.quietly(() -> {
            Breach blessing = new Breach(writer, who, one.other, book.level, law.edict, law.when, law.then, side, 0, 1);
            if (!law.then.action().happen(blessing)) return;
            FateSpindleFx.edictBlesses(writer, who, law.then.id());
            Edicts.tellKept(writer, law.edict, who);
        });
    }

    private static void punishes(Book book, Broken one, Breach.Side side) {
        Law law = one.law;
        LivingEntity who = one.who;
        ServerPlayer writer = book.writer;
        boolean me = side == Breach.Side.ME, foe = side == Breach.Side.FOE;
        Wielder price = me ? SpindlePrices.bitten(writer, Edicts.PRICE) : null;
        if (me && price == null) return;                                    // spared this time
        int of = SpindleTuning.EDICT_BREACHES, times = ++one.ear.times;
        law.breaches++;
        boolean last = times >= of && (!foe || judgeComes(who));
        if (last) one.ear.times = 0;
        if (foe) SpindleFoes.fought(writer);                                // it is a fight, also when nobody loses health
        Deeds.quietly(() -> {
            SpindleEdictWords.of(law.slot, () -> FateSpindleFx.edictStruck(writer, who, law.then.id(), Math.min(times, of), of));     // only its own words are jerked
            law.then.action().happen(new Breach(writer, who, one.other, book.level, law.edict, law.when, law.then, side, times, last && !foe && !me ? SpindleTuning.EDICT_THIRD : 1));
            if (me) {
                price.reveal(Edicts.PRICE);
                SpindleEdictWords.of(law.slot, () -> FateSpindleFx.edictBindsWriter(writer));
                if (writer.isAlive()) Backlash.take(writer, writer.getMaxHealth() * SpindleTuning.EDICT_OWN_PRICE, Backlash.Kind.HEALTH);
            } else if (last && foe && who.isAlive()) {
                FateSpindleFx.edictPunishes(writer, who);
                Later.run(book.level, FateSpindleFx.LAW_BLADE_LANDS, () -> {    // as her blade is seen to land
                    if (Spells.casterStillHere(writer, book.level) && who.isAlive() && who.level() == book.level && !EternalLife.isAway(writer)) SpindleBlade.judge(writer, who);
                });
            }
        });
        if (who.isAlive()) Deeds.excuse(who, SpindleTuning.EDICT_REELS);
        tellsThem(book, law, who, side, Math.min(times, of), of, last);
        Deeds.quietly(() -> Edicts.tellBroken(writer, law.edict, who, times));
        if (me && last) end(book, law, Edicts.End.UNMADE);
    }

    /** The Judge has better to do than to stand by one boss: its share is the whole stroke, but not again and again for every law. */
    private static boolean judgeComes(LivingEntity foe) {
        if (!SpindleFoes.isBoss(foe)) return true;
        if (Timers.active(foe, JUDGED)) return false;
        Timers.start(foe, JUDGED, SpindleTuning.STROKE_BOSS_EVERY_SECONDS * 20);
        return true;
    }

    /** One short line over the hotbar for the breaker, and for the writer when it is their own breach or somebody's third. */
    private static void tellsThem(Book book, Law law, LivingEntity who, Breach.Side side, int times, int of, boolean last) {
        String count = " (" + times + " of " + of + ").";
        if (side == Breach.Side.ME) {
            say(book.writer, "You broke your own Edict" + count + (last ? " It is law no longer." : ""), ChatFormatting.RED);
            return;
        }
        boolean foe = side == Breach.Side.FOE;
        if (who instanceof ServerPlayer they)
            say(they, "You broke an Edict" + count + (!last ? "" : foe ? " The Judge comes for you." : " It strikes harder now."), ChatFormatting.RED);
        if (!last || book.now() - book.told < TOLD_EVERY) return;
        book.told = book.now();
        say(book.writer, who.getName().getString() + " broke your Edict" + count + (foe ? " The Judge answers." : ""), ChatFormatting.GRAY);
    }

    private static void say(ServerPlayer player, String text, ChatFormatting colour) {
        player.sendOverlayMessage(Component.literal(text).withStyle(colour));
    }

    // =========================
    // Endings, and what tests need
    // =========================

    @SubscribeEvent
    public static void onEdictsServerStops(ServerStoppingEvent event) {
        for (Book book : new ArrayList<>(BOOKS.values())) for (Law law : List.copyOf(book.laws)) end(book, law, Edicts.End.SERVER_STOPS);
        BOOKS.clear();
    }

    /** The end of a tick, now, and a look round after it. For the game tests, which do in one tick what takes minutes. */
    static void settle(ServerPlayer player) {
        if (BOOKS.get(player.getUUID()) instanceof Book book) tick(book);
        if (BOOKS.get(player.getUUID()) instanceof Book book) looksRound(book);
    }

    /** As if they had written, and everybody heard and done, all of it so many ticks earlier. For the game tests. */
    static void rest(ServerPlayer player, int ticks) {
        CompoundTag state = FateSpindle.UNIQUENESS.state(player);
        if (state.contains(READY)) state.putLong(READY, state.getLongOr(READY, 0L) - ticks);
        if (!(BOOKS.get(player.getUUID()) instanceof Book book)) return;
        book.told -= ticks;
        for (Law law : book.laws) {
            law.until -= ticks;
            for (Ear ear : law.heard.values()) {
                ear.since -= ticks;
                ear.next -= ticks;
                ear.counted -= ticks;
            }
        }
    }

    /** They may write again now. For the game tests. */
    static void forgetWait(ServerPlayer player) {
        FateSpindle.UNIQUENESS.state(player).remove(READY);
    }

    /** Somebody has heard this law. For the game tests. */
    static boolean hasHeard(ServerPlayer writer, int id, LivingEntity one) {
        Law law = find(BOOKS.get(writer.getUUID()), id);
        return law != null && law.heard.containsKey(one.getUUID());
    }

    /** How many deeds wait for an answer. For the game tests. */
    static int waiting(ServerPlayer writer) {
        return BOOKS.get(writer.getUUID()) instanceof Book book ? book.waiting.size() : 0;
    }
}
