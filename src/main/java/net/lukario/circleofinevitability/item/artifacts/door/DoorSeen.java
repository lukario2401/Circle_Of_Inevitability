package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.StudyRules;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The Door Uniqueness, part 2: every ability its bearer has seen cast, and casting any of them again.
 * Contract: /mnt/project-files/door/CONTRACT.md. Docs: docs/SEALED_ARTIFACTS.md, "Door".
 *
 *   List<DoorSeen.Seen> all = DoorSeen.seen(player);          // what the sneak + R picker lists (castable ones only)
 *   boolean went = DoorSeen.cast(player, seen, 1f);           // R: a deliberate cast, whole, with its own recovery
 *   boolean went = DoorSeen.cast(player, seen, 0.6f);         // a wild cast (DoorWildCasting): weaker, no recovery, no chat
 *   Component why = DoorSeen.blocked(player, seen);           // null when it can be cast right now (ask before casting)
 *   UniquePower power = DoorSeen.power(seen);                 // the same as a Uniqueness power, for the picker
 *
 * How something is seen: combat/Casts tells every cast that went off, a player's or a Beyonder mob's, of any Pathway,
 * single key or wheel entry. A bearer who carries the Door (DoorUniqueness.carried) and witnesses it the way the
 * Omniscient Eye's Codex does (StudyRules.witnesses: within 32 blocks, in line of sight, facing the caster) learns it,
 * unless they are blinded or the caster is invisible to them. Their own casts and copies (Replay, echoes, the Door's own
 * casts) are never told, so they teach nothing. Learning happens while hidden in the spirit world too: the hidden see.
 *
 * What is kept: under the soul tag (circle_of_inevitability/door_seen) on the bearer, which is saved with the player
 * (relog, restart) and copied by SoulCore on death. The Door remembers for the person, not the item: give the Door to
 * someone else and they start with what they have seen while carrying it. Each entry keeps its Pathway, Sequence and
 * name, how often it was seen, the strongest Sequence it was seen cast at (the copy works as that caster's did, never
 * stronger than the ability itself allows) and how often it was cast through the Door.
 *
 * What cannot be copied (Casts.Cast.copyable() false: an ability that works only for its own Pathway, a wheel entry
 * marked AbilityWheel.notCopyable, a key combination) is remembered too, as sealed: the bearer is told once that the
 * Door saw it but will not open it, and it never shows in seen() (sealed() lists them, for a greyed-out row). If a later
 * version makes it copyable, it opens by itself the next time it is seen, or at once if the catalog lists it.
 *
 * Casting: a free copy (Casts.recast: no Pathway check, no spirituality, no Pathway cooldown) run as if the bearer were
 * at the Sequence it was seen cast at (Beyonder.castAs), its hits at 'strength' (combat/Echo). A deliberate cast
 * (strength 1 or more) then waits RECOVERY ticks for that one ability (deeper Sequences longer; other seen abilities
 * stay ready). Nothing is cast while hidden in the spirit world (DoorHidden: you touch nothing), while abilities are
 * locked (AbilityLock) or while held by a Root that stops abilities.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorSeen {

    // =========================
    // Settings (ticks: 20 = 1 second)
    // =========================

    /** Recovery of one ability after a deliberate cast, by its Sequence (index 0 = Sequence 0 ... 9 = Sequence 9). */
    static final int[] RECOVERY = {600, 400, 300, 200, 140, 100, 70, 50, 30, 20};
    /**
     * False: seen abilities cast from R have no recovery at all (luka, 2026-12-16: "remove the cd"); the key's 0.2 s
     * between any two casts is the only wait. Set true to bring RECOVERY back.
     */
    static final boolean RECOVERY_ON = false;
    /** An ability of this Sequence or stronger is Angel-level (gold page, gold name). */
    static final int ANGEL_LEVEL = 2;
    /** Strength is kept inside these bounds (wild casts below 1, deliberate casts 1). */
    static final float WEAKEST = 0.05f;
    static final float STRONGEST = 2f;
    /** A known ability seen again: one small glint on the caster at most this often. */
    static final int GLINT_REST = 40;

    // =========================
    // Names
    // =========================

    static final String SOUL = "circle_of_inevitability";
    static final String BOOK = "door_seen";
    static final String COOLDOWN = "door_seen/";             // + abilityId (combat/Cooldowns)
    static final String PATHWAY = "p", SEQUENCE = "s", NAME = "n", TIMES = "c", DEPTH = "d", FIRST = "f", LAST = "l",
            BY = "by", USED = "u", SEALED = "sealed", WHY = "why";

    /** One ability the bearer has seen and can cast through the Door. abilityId is AbilityCatalog.id (stable). */
    public record Seen(String abilityId, String pathwayId, int sequence, Component name) {
        /** Angel-level: Sequence 2 or stronger. */
        public boolean angel() {
            return sequence <= ANGEL_LEVEL;
        }

        /** "Blink · Key Of Stars, Sequence 7". */
        public String label() {
            return name.getString() + " · " + pathwayLabel(pathwayId) + ", Sequence " + sequence;
        }
    }

    /** One ability the bearer saw that the Door will not open for another (why: a short reason, for the picker). */
    public record Sealed(String abilityId, String pathwayId, int sequence, Component name, String why) {}

    /** What one sighting did. */
    enum Learned { NEW, AGAIN, SEALED_NEW, SEALED_AGAIN }

    private static Map<String, AbilityCatalog.Power> catalog;
    private static final Map<UUID, Long> GLINT_READY = new HashMap<>();
    private static boolean registered;

    static {
        register();
    }

    private DoorSeen() {}

    /** Once (the static block calls it; safe to call again). */
    public static void register() {
        if (registered) return;
        registered = true;
        Casts.addAnyCasterListener(DoorSeen::observed);
    }

    // =========================
    // The contract
    // =========================

    /**
     * Every ability this player has seen that the Door can cast, sorted by Pathway, then weakest Sequence first, then
     * name. Abilities the catalog no longer lists (a removed ability) are skipped but kept, in case they come back.
     */
    public static List<Seen> seen(Player player) {
        if (player == null) return List.of();
        CompoundTag book = book(player, false);
        if (book == null || book.isEmpty()) return List.of();
        Map<String, AbilityCatalog.Power> powers = catalog();
        List<Seen> result = new ArrayList<>();
        for (String id : book.keySet()) {
            AbilityCatalog.Power power = powers.get(id);
            if (power == null) continue;                              // sealed (never in the catalog) or removed
            result.add(seen(id, power));
        }
        result.sort(ORDER);
        return List.copyOf(result);
    }

    /** Casts 's' for 'player': deliberate (recovery, messages) when strength is 1 or more, wild below. True if it went off. */
    public static boolean cast(ServerPlayer player, Seen s, float strength) {
        return cast(player, s, strength, strength >= 1f);
    }

    /**
     * The same with deliberate chosen by the caller. Deliberate: refusals are told in chat, it waits for and starts the
     * ability's recovery, and a cast that went off says so. Not deliberate (wild): silent, ignores and starts no
     * recovery; only the page that flies out shows it.
     */
    public static boolean cast(ServerPlayer player, Seen s, float strength, boolean deliberate) {
        if (player == null || s == null || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return false;
        Component refusal = blocked(player, s, deliberate);
        if (refusal != null) {
            if (deliberate) player.sendSystemMessage(refusal);
            return false;
        }
        AbilityCatalog.Power power = catalog().get(s.abilityId());
        float st = Math.max(WEAKEST, Math.min(STRONGEST, Float.isFinite(strength) ? strength : 1f));
        int at = castAt(player, s.abilityId(), power.sequence());
        boolean went;
        try {
            went = Beyonder.castAs(player, at, () -> Echo.weaker(player, st, () -> Casts.recast(player, power.cast())));
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Door could not open {}", s.abilityId(), e);
            went = false;
        }
        if (!went) {
            if (deliberate) player.sendSystemMessage(Component.literal(s.name().getString() + " found nothing to act on from here.")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (deliberate && recovery(power.sequence()) > 0) Cooldowns.start(player, COOLDOWN + s.abilityId(), recovery(power.sequence()));
        CompoundTag entry = entry(player, s.abilityId());
        if (entry != null) entry.putInt(USED, entry.getIntOr(USED, 0) + 1);
        KeyOfStarsFx.replication(sl, player);
        return true;
    }

    // =========================
    // More for the core, the picker and the wild casts
    // =========================

    /** Why 's' cannot be cast by a deliberate cast right now, or null if it can. */
    public static Component blocked(ServerPlayer player, Seen s) {
        return blocked(player, s, true);
    }

    static Component blocked(ServerPlayer player, Seen s, boolean deliberate) {
        AbilityCatalog.Power power = s == null ? null : catalog().get(s.abilityId());
        if (power == null || !knows(player, s.abilityId())) {
            return Component.literal("The Door does not remember " + (s == null ? "that" : s.name().getString()) + ".")
                    .withStyle(ChatFormatting.GRAY);
        }
        if (DoorHidden.isHidden(player)) {
            return Component.literal("Nothing you cast can leave the spirit world. Step out first.").withStyle(ChatFormatting.GRAY);
        }
        if (AbilityLock.isLocked(player)) {
            return Component.literal("Your abilities are locked. The Door will not open.").withStyle(ChatFormatting.GRAY);
        }
        if (Root.has(player, RootRestriction.ABILITIES)) {
            return Component.literal("You are held fast: no ability can be cast.").withStyle(ChatFormatting.GRAY);
        }
        if (deliberate) {
            int left = recoveryLeft(player, s);
            if (left > 0) {
                return Component.literal(s.name().getString() + " is ready again in " + Cooldowns.seconds(left) + ".")
                        .withStyle(ChatFormatting.GRAY);
            }
        }
        return null;
    }

    /** Ticks until a deliberate cast of 's' is ready again (0 = ready). */
    public static int recoveryLeft(ServerPlayer player, Seen s) {
        return s == null || !RECOVERY_ON ? 0 : Cooldowns.left(player, COOLDOWN + s.abilityId());
    }

    /** The recovery a deliberate cast of an ability of this Sequence starts. */
    public static int recovery(int sequence) {
        return RECOVERY_ON ? RECOVERY[Math.max(0, Math.min(RECOVERY.length - 1, sequence))] : 0;
    }

    /** One seen ability by its id, if this player has seen it and it can be cast. */
    public static Optional<Seen> find(Player player, String abilityId) {
        AbilityCatalog.Power power = abilityId == null ? null : catalog().get(abilityId);
        if (power == null || !knows(player, abilityId)) return Optional.empty();
        return Optional.of(seen(abilityId, power));
    }

    /** Casts the seen ability with this id (see cast(player, seen, strength)). */
    public static boolean cast(ServerPlayer player, String abilityId, float strength) {
        Optional<Seen> s = find(player, abilityId);
        if (s.isEmpty()) {
            if (strength >= 1f) player.sendSystemMessage(Component.literal("The Door does not remember that.").withStyle(ChatFormatting.GRAY));
            return false;
        }
        return cast(player, s.get(), strength);
    }

    /** True if this player has seen it and the Door can cast it. */
    public static boolean knows(Player player, String abilityId) {
        CompoundTag entry = entry(player, abilityId);
        return entry != null && !entry.getBooleanOr(SEALED, false) && catalog().containsKey(abilityId);
    }

    /** How many castable abilities they have seen. */
    public static int count(Player player) {
        return seen(player).size();
    }

    /** How often they saw it cast (0: never). */
    public static int timesSeen(Player player, String abilityId) {
        CompoundTag entry = entry(player, abilityId);
        return entry == null ? 0 : entry.getIntOr(TIMES, 0);
    }

    /** How often they cast it through the Door. */
    public static int timesCast(Player player, String abilityId) {
        CompoundTag entry = entry(player, abilityId);
        return entry == null ? 0 : entry.getIntOr(USED, 0);
    }

    /** Who they saw cast it last ("" if unknown). */
    public static String seenFrom(Player player, String abilityId) {
        CompoundTag entry = entry(player, abilityId);
        return entry == null ? "" : entry.getStringOr(BY, "");
    }

    /** What they saw that the Door will not open (for greyed-out picker rows), sorted like seen(). */
    public static List<Sealed> sealed(Player player) {
        CompoundTag book = player == null ? null : book(player, false);
        if (book == null || book.isEmpty()) return List.of();
        Map<String, AbilityCatalog.Power> powers = catalog();
        List<Sealed> result = new ArrayList<>();
        for (String id : book.keySet()) {
            if (powers.containsKey(id)) continue;
            CompoundTag entry = book.getCompoundOrEmpty(id);
            if (!entry.getBooleanOr(SEALED, false)) continue;           // removed from the catalog: neither list
            result.add(new Sealed(id, entry.getStringOr(PATHWAY, ""), entry.getIntOr(SEQUENCE, 9),
                    Component.literal(entry.getStringOr(NAME, id)), entry.getStringOr(WHY, "it answers only its own Pathway")));
        }
        result.sort(Comparator.comparing(Sealed::pathwayId, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Comparator.comparingInt(Sealed::sequence).reversed())
                .thenComparing(x -> x.name().getString(), String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(result);
    }

    /** The picture for its picker row: the catalog's icon if the mod has it, else the generic one. */
    public static String icon(Seen s) {
        AbilityCatalog.Power power = s == null ? null : catalog().get(s.abilityId());
        return UniquenessItem.icon(power == null ? UniquenessItem.DEFAULT_ICON : power.icon());
    }

    /** The second line of its picker row: "Key Of Stars · Sequence 7 · seen 3 times · ready". */
    public static String detail(ServerPlayer player, Seen s) {
        int times = timesSeen(player, s.abilityId());
        int left = recoveryLeft(player, s);
        String from = seenFrom(player, s.abilityId());
        return pathwayLabel(s.pathwayId()) + " · Sequence " + s.sequence()
                + " · seen " + (times == 1 ? "once" : times + " times")
                + (from.isEmpty() ? "" : " (last from " + from + ")")
                + " · " + (left > 0 ? "ready in " + Cooldowns.seconds(left) : "ready")
                + (recovery(s.sequence()) > 0 ? " · " + Cooldowns.seconds(recovery(s.sequence())) + " recovery" : "");
    }

    /** The same as a Uniqueness power (id "door/seen/" + abilityId): it casts deliberately at full strength. */
    public static UniquePower power(Seen s) {
        return UniquePower.of("door/seen/" + s.abilityId(), s.name().getString(), icon(s), s.sequence(), 0,
                "Seen cast by a " + pathwayLabel(s.pathwayId()) + " Beyonder. Opened through the Door, whole, as it was cast.",
                (player, level) -> cast(player, s, 1f));
    }

    /** How many abilities there are to see (every copyable key form and wheel entry of every Pathway). */
    public static int catalogSize() {
        return catalog().size();
    }

    /** Forgets one ability (and its recovery). True if it was known. */
    public static boolean forget(Player player, String abilityId) {
        CompoundTag book = book(player, false);
        if (book == null || !book.contains(abilityId)) return false;
        book.remove(abilityId);
        Cooldowns.reset(player, COOLDOWN + abilityId);
        return true;
    }

    /** Forgets everything the Door remembers for this player. Returns how many entries were dropped. */
    public static int forgetAll(Player player) {
        CompoundTag book = book(player, false);
        if (book == null) return 0;
        int count = book.keySet().size();
        for (String id : List.copyOf(book.keySet())) Cooldowns.reset(player, COOLDOWN + id);
        CompoundTag soul = player.getPersistentData().getCompoundOrEmpty(SOUL);
        soul.remove(BOOK);
        return count;
    }

    // =========================
    // Seeing (combat/Casts tells every cast that went off)
    // =========================

    /** Every bearer who carries the Door and witnesses the cast learns it. */
    static void observed(LivingEntity caster, ServerLevel sl, Casts.Cast cast) {
        if (caster == null || cast == null) return;
        for (ServerPlayer bearer : List.copyOf(sl.players())) {
            if (bearer == caster || !bearer.isAlive() || bearer.isSpectator()) continue;
            if (!DoorUniqueness.carried(bearer) || !witnesses(bearer, caster)) continue;
            Learned learned = learnQuietly(bearer, cast, caster);
            tell(bearer, sl, caster, cast, learned);
        }
    }

    /** Sees it the way the Codex does, and is not blinded, and the caster is not invisible to them. */
    static boolean witnesses(ServerPlayer bearer, LivingEntity caster) {
        if (bearer.hasEffect(MobEffects.BLINDNESS)) return false;
        if (caster.isInvisibleTo(bearer)) return false;
        return StudyRules.witnesses(bearer, caster);
    }

    /**
     * Writes 'cast' into this player's book as seen once more (no witness check, no message): commands, tests and other
     * Door code. 'caster' (may be null) sets who it was seen from and at what Sequence it works.
     */
    public static boolean learn(ServerPlayer player, Casts.Cast cast, LivingEntity caster) {
        if (player == null || cast == null) return false;
        Learned learned = learnQuietly(player, cast, caster);
        return learned == Learned.NEW;
    }

    static Learned learnQuietly(Player player, Casts.Cast cast, LivingEntity caster) {
        if (cast.entry() != null && cast.wheel() == null) return Learned.SEALED_AGAIN;   // a wheel pick with no wheel: no id
        String id = AbilityCatalog.id(cast);
        boolean copyable = cast.copyable() && catalog().containsKey(id);
        CompoundTag book = book(player, true);
        boolean known = book.contains(id);
        CompoundTag entry = known ? book.getCompoundOrEmpty(id) : new CompoundTag();
        boolean wasSealed = known && entry.getBooleanOr(SEALED, false);
        long now = player.level().getGameTime();

        entry.putString(PATHWAY, cast.pathway());
        entry.putInt(SEQUENCE, cast.sequence());
        entry.putString(NAME, cast.name());
        entry.putInt(TIMES, entry.getIntOr(TIMES, 0) + 1);
        if (!known) entry.putLong(FIRST, now);
        entry.putLong(LAST, now);
        if (caster != null) entry.putString(BY, caster.getName().getString());
        int depth = depthOf(caster, cast.sequence());
        entry.putInt(DEPTH, known && entry.contains(DEPTH) ? Math.min(entry.getIntOr(DEPTH, depth), depth) : depth);
        if (copyable) {
            entry.remove(SEALED);
            entry.remove(WHY);
        } else {
            entry.putBoolean(SEALED, true);
            entry.putString(WHY, whySealed(cast));
        }
        book.put(id, entry);

        if (!copyable) return known ? Learned.SEALED_AGAIN : Learned.SEALED_NEW;
        return !known || wasSealed ? Learned.NEW : Learned.AGAIN;
    }

    /** The Sequence it works at: the caster's if they are a Beyonder, never weaker than the ability itself needs. */
    static int depthOf(LivingEntity caster, int abilitySequence) {
        int own = caster == null ? Beyonders.NO_SEQUENCE : Beyonders.sequenceOf(caster);
        if (own < Beyonder.STRONGEST_SEQUENCE || own > Beyonder.WEAKEST_SEQUENCE) own = abilitySequence;
        return Math.max(Beyonder.STRONGEST_SEQUENCE, Math.min(abilitySequence, own));
    }

    private static String whySealed(Casts.Cast cast) {
        if (cast.combo() != null) return "a chain of keys, not one power";
        if (cast.entry() == null && cast.ability() == null) return "an unknown power";
        return "it answers only its own Pathway";
    }

    /** What the bearer sees and hears for one sighting. */
    private static void tell(ServerPlayer bearer, ServerLevel sl, LivingEntity caster, Casts.Cast cast, Learned learned) {
        switch (learned) {
            case NEW -> {
                boolean angel = cast.sequence() <= ANGEL_LEVEL;
                KeyOfStarsFx.recorded(sl, bearer, caster.getEyePosition(), angel);
                boolean first = count(bearer) == 1;
                MutableComponent line = Component.literal("The Door remembers ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(cast.name()).withStyle(angel ? ChatFormatting.GOLD : ChatFormatting.AQUA))
                        .append(Component.literal(" (" + pathwayLabel(cast.pathway()) + ", Sequence " + cast.sequence() + ")."
                                + (first ? " Sneak + R to choose it, R to cast it." : "")).withStyle(ChatFormatting.GRAY));
                bearer.sendSystemMessage(line);
                bearer.sendOverlayMessage(Component.literal("Seen: " + cast.name()).withStyle(angel ? ChatFormatting.GOLD : ChatFormatting.AQUA));
            }
            case SEALED_NEW -> {
                KeyOfStarsFx.recordFailed(sl, bearer);
                bearer.sendSystemMessage(Component.literal("The Door saw " + cast.name() + ", but will not open it: "
                        + whySealed(cast) + ".").withStyle(ChatFormatting.DARK_GRAY));
            }
            case AGAIN -> {
                long now = sl.getGameTime();
                if (GLINT_READY.getOrDefault(bearer.getUUID(), 0L) > now) return;
                GLINT_READY.put(bearer.getUUID(), now + GLINT_REST);
                KeyOfStarsFx.quickStudy(bearer, caster);              // a glint: known already
            }
            case SEALED_AGAIN -> { }
        }
    }

    // =========================
    // Commands (operators): /doorseen
    // =========================

    @SubscribeEvent
    public static void onDoorSeenCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        DoorSeenCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onDoorSeenLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GLINT_READY.remove(event.getEntity().getUUID());
    }

    // =========================
    // Keeping
    // =========================

    /** The book under the soul tag (copied on death by SoulCore). create false: null when there is none yet. */
    static CompoundTag book(Player player, boolean create) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(SOUL)) {
            if (!create) return null;
            all.put(SOUL, new CompoundTag());
        }
        CompoundTag soul = all.getCompoundOrEmpty(SOUL);
        if (!soul.contains(BOOK)) {
            if (!create) return null;
            soul.put(BOOK, new CompoundTag());
        }
        return soul.getCompoundOrEmpty(BOOK);
    }

    private static CompoundTag entry(Player player, String abilityId) {
        if (player == null || abilityId == null) return null;
        CompoundTag book = book(player, false);
        return book == null || !book.contains(abilityId) ? null : book.getCompoundOrEmpty(abilityId);
    }

    /** The Sequence a cast of it runs at: the strongest it was seen cast at, never stronger than its caster allowed. */
    static int castAt(Player player, String abilityId, int abilitySequence) {
        CompoundTag entry = entry(player, abilityId);
        int depth = entry == null ? abilitySequence : entry.getIntOr(DEPTH, abilitySequence);
        return Math.max(Beyonder.STRONGEST_SEQUENCE, Math.min(abilitySequence, depth));
    }

    /** Every copyable key form and wheel entry (AbilityCatalog.all), built once. */
    static Map<String, AbilityCatalog.Power> catalog() {
        if (catalog == null || catalog.isEmpty()) catalog = AbilityCatalog.all();
        return catalog;
    }

    private static Seen seen(String id, AbilityCatalog.Power power) {
        return new Seen(id, power.cast().pathway(), power.sequence(), Component.literal(power.cast().name()));
    }

    private static final Comparator<Seen> ORDER = Comparator
            .comparing((Seen s) -> pathwayLabel(s.pathwayId()), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Comparator.comparingInt(Seen::sequence).reversed())
            .thenComparing(s -> s.name().getString(), String.CASE_INSENSITIVE_ORDER);

    /** "Key Of Stars"; wheels that belong to no Pathway read as "shared". */
    static String pathwayLabel(String pathway) {
        if (pathway == null || pathway.isEmpty() || pathway.toLowerCase(Locale.ROOT).equals(Beyonders.NO_PATHWAY)) return "shared";
        return pathway;
    }
}
