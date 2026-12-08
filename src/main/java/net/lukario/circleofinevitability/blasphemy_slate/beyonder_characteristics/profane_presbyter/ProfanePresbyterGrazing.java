package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequencePassives;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.HangedManFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Grazing (Profane Presbyter key 5, also in the Dark Angel's Depraved Dependents wheel), as luka asked on 2026-12-08:
 *
 * - Kill a Beyonder (a player with a Pathway or a Beyonder mob): its whole soul is grazed. A soul holds every ability
 *   that Beyonder had and its Pathway's passives at its Sequence.
 * - You hold as many souls as the Sequence allows (SOULS_AT, wiki numbers: Shepherd 7, Black Knight 9,
 *   Trinity Templar 13, Profane Presbyter 18, Dark Angel 22; Sequence 0 has none, so 30 is ours). When full, a new
 *   soul asks which one it replaces (Esc lets it go).
 * - Sneak + key: one list of every soul, and beside it your favorite abilities. Pick a soul: a second list with its
 *   abilities, where you ready up to readyMost (1, or 3 from Trinity Templar) and right-click to favorite. Click a
 *   favorite to ready (or unready) it straight away. Right-click a soul to discard it (asks first). Souls and their
 *   powers are listed strongest first (Sequence 0 at the top).
 * - The key: every ready ability goes off at once, at its own cost (no Sequence gate, no cooldown).
 * - A grazed passive works only while it is ready, so it takes one of those slots.
 *
 * Saved on the player (kept through death) under ProfanePresbyter.GRAZING: SOULS, one per line
 * (uid, name, Pathway, Sequence, ability ids, tab-separated), READY and FAVORITES (refs "uid#abilityId", one per line).
 */
public final class ProfanePresbyterGrazing {
    private ProfanePresbyterGrazing() {}

    /** How many souls a Sequence holds: index = Sequence. */
    static final int[] SOULS_AT = {30, 22, 18, 13, 9, 7};
    static final int READY_FROM_TEMPLAR = 3;            // Trinity Templar (Sequence 3) and stronger
    static final int TEMPLAR = 3;
    static final float COST_MULTIPLIER = 1f;            // a grazed ability costs what it costs its owner
    static final int SOUL_TICKS = 600;                  // a soul with no room hangs over its corpse while you choose

    private static final String SOULS = "souls";
    private static final String READY = "ready";
    private static final String FAVORITES = "favorites";
    private static final String LIST_SOULS = "profane_presbyter_souls";
    private static final String LIST_SOUL = "profane_presbyter_soul";
    private static final String LIST_REPLACE = "profane_presbyter_soul_replace";
    private static final String LIST_DISCARD = "profane_presbyter_soul_discard";
    static final String PASSIVE = "passive/";

    /** One grazed soul. 'uid' names it in READY and FAVORITES, so replacing a soul forgets what pointed at it. */
    public record Soul(String uid, String name, String pathway, int sequence, List<String> abilities) {
        String save() {
            return String.join("\t", uid, name.replace('\t', ' ').replace('\n', ' '), pathway, String.valueOf(sequence),
                    String.join(",", abilities));
        }

        static Soul load(String line) {
            String[] parts = line.split("\t", -1);
            if (parts.length != 5) return null;
            try {
                return new Soul(parts[0], parts[1], parts[2], Integer.parseInt(parts[3]),
                        parts[4].isEmpty() ? List.of() : List.of(parts[4].split(",")));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        public String ref(String abilityId) {
            return uid + "#" + abilityId;
        }
    }

    // =========================
    // Numbers by Sequence
    // =========================

    public static int capacity(Player player) {
        int sequence = SoulCore.getSequence(player);
        return sequence < 0 || sequence >= SOULS_AT.length ? 0 : SOULS_AT[sequence];
    }

    public static int readyMost(Player player) {
        return Beyonder.hasSequence(player, TEMPLAR) ? READY_FROM_TEMPLAR : 1;
    }

    // =========================
    // What is saved
    // =========================

    private static CompoundTag data(LivingEntity player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(ProfanePresbyter.GRAZING)) all.put(ProfanePresbyter.GRAZING, new CompoundTag());
        CompoundTag tag = all.getCompoundOrEmpty(ProfanePresbyter.GRAZING);
        migrate(tag);
        return tag;
    }

    /** Earlier saves (seven slots, then a flat list of abilities) become one soul named "Earlier grazing". */
    private static void migrate(CompoundTag tag) {
        if (tag.contains(SOULS)) return;
        List<String> ids = new ArrayList<>(lines(tag.getStringOr("stored", "")));
        for (int i = 0; i < 7; i++) {
            String[] parts = tag.getStringOr("slot" + i, "").split("\\|");
            if (parts.length == 3) ids.add("key/" + parts[0] + "/" + parts[1] + "/" + parts[2].equals("1"));
            tag.remove("slot" + i);
        }
        tag.remove("selected");
        tag.remove("stored");
        tag.remove(READY);
        if (ids.isEmpty()) {
            tag.putString(SOULS, "");
            return;
        }
        Soul earlier = new Soul(newUid(), "Earlier grazing", "", 9, List.copyOf(new LinkedHashSet<>(ids)));
        tag.putString(SOULS, earlier.save());
    }

    private static List<String> lines(String saved) {
        return saved.isEmpty() ? List.of() : Arrays.stream(saved.split("\n")).filter(s -> !s.isBlank()).toList();
    }

    private static String newUid() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public static List<Soul> souls(LivingEntity player) {
        return lines(data(player).getStringOr(SOULS, "")).stream().map(Soul::load).filter(Objects::nonNull).toList();
    }

    private static void setSouls(LivingEntity player, List<Soul> souls) {
        data(player).putString(SOULS, String.join("\n", souls.stream().map(Soul::save).toList()));
        Set<String> valid = new HashSet<>();
        for (Soul soul : souls) for (String id : soul.abilities()) valid.add(soul.ref(id));
        setRefs(player, READY, refs(player, READY).stream().filter(valid::contains).toList());
        setRefs(player, FAVORITES, refs(player, FAVORITES).stream().filter(valid::contains).toList());
    }

    private static List<String> refs(LivingEntity player, String key) {
        return lines(data(player).getStringOr(key, ""));
    }

    private static void setRefs(LivingEntity player, String key, List<String> refs) {
        data(player).putString(key, String.join("\n", new LinkedHashSet<>(refs)));
    }

    public static List<String> ready(LivingEntity player) {
        return refs(player, READY);
    }

    public static List<String> favorites(LivingEntity player) {
        return refs(player, FAVORITES);
    }

    /** Sets what is ready, at most readyMost, the first ones kept. */
    public static void setReady(Player player, List<String> refs) {
        setRefs(player, READY, refs.stream().distinct().limit(readyMost(player)).toList());
    }

    /** Readies 'ref', or unreadies it if it was ready. With every slot taken, the one readied first makes room. */
    public static void toggleReady(Player player, String ref) {
        List<String> ready = new ArrayList<>(ready(player));
        if (!ready.remove(ref)) {
            ready.add(ref);
            while (ready.size() > readyMost(player)) ready.removeFirst();
        }
        setRefs(player, READY, ready);
    }

    public static void toggleFavorite(Player player, String ref) {
        List<String> favorites = new ArrayList<>(favorites(player));
        if (!favorites.remove(ref)) favorites.add(ref);
        setRefs(player, FAVORITES, favorites);
    }

    /** Keeps 'soul' if there is room: true if it is kept. The first ability of the first soul is readied. */
    public static boolean keep(Player player, Soul soul) {
        List<Soul> souls = new ArrayList<>(souls(player));
        if (souls.size() >= capacity(player)) return false;
        souls.add(soul);
        setSouls(player, souls);
        if (ready(player).isEmpty() && !soul.abilities().isEmpty()) setReady(player, List.of(soul.ref(soul.abilities().getFirst())));
        return true;
    }

    private static void replace(Player player, String oldUid, Soul soul) {
        List<Soul> souls = new ArrayList<>(souls(player));
        souls.replaceAll(s -> s.uid().equals(oldUid) ? soul : s);
        setSouls(player, souls);
    }

    private static Soul soulOf(LivingEntity player, String ref) {
        String uid = ref.substring(0, Math.max(0, ref.indexOf('#')));
        return souls(player).stream().filter(s -> s.uid().equals(uid)).findFirst().orElse(null);
    }

    private static String idOf(String ref) {
        return ref.substring(ref.indexOf('#') + 1);
    }

    // =========================
    // Names and icons
    // =========================

    static boolean isPassive(String id) {
        return id.startsWith(PASSIVE);
    }

    static String name(String id, Map<String, AbilityCatalog.Power> powers) {
        if (isPassive(id)) {
            SequencePassives.Passive passive = SequencePassives.byId(id);
            return passive == null ? "A faded passive" : "Passive: " + passive.name();
        }
        AbilityCatalog.Power power = powers.get(id);
        return power == null ? "A faded ability" : power.name();
    }

    static String icon(String id, Map<String, AbilityCatalog.Power> powers) {
        if (isPassive(id)) return HangedManFx.WHEEL_SOUL;
        AbilityCatalog.Power power = powers.get(id);
        return power == null ? HangedManFx.WHEEL_EMPTY : power.icon();
    }

    /** The Sequence an ability or passive unlocks at (10 if it is gone). */
    static int sequenceOf(String id, Map<String, AbilityCatalog.Power> powers) {
        if (isPassive(id)) {
            SequencePassives.Passive passive = SequencePassives.byId(id);
            return passive == null ? 10 : passive.sequence();
        }
        AbilityCatalog.Power power = powers.get(id);
        return power == null ? 10 : power.sequence();
    }

    private static String describe(Soul soul) {
        return (soul.pathway().isEmpty() ? "" : soul.pathway() + " · Sequence " + soul.sequence() + " · ")
                + soul.abilities().size() + (soul.abilities().size() == 1 ? " power" : " powers");
    }

    // =========================
    // The kill
    // =========================

    /** A Beyonder's soul: every ability it has at its Sequence and its Pathway's passives. */
    public static Soul soulOf(LivingEntity victim) {
        Set<String> wheelKeys = new HashSet<>();              // keys that only open a wheel: its entries are listed instead
        for (AbilityWheel wheel : AbilityWheel.registered()) wheelKeys.add(wheel.pathway() + "|" + wheel.title());
        List<String> ids = new ArrayList<>();
        AbilityCatalog.of(victim).stream()
                .filter(p -> p.cast().copyable())
                .filter(p -> p.cast().ability() == null || p.cast().entry() != null
                        || !wheelKeys.contains(p.cast().pathway() + "|" + p.cast().ability().name()))
                .sorted(Comparator.comparingInt(AbilityCatalog.Power::sequence).thenComparing(AbilityCatalog.Power::name))
                .forEach(p -> ids.add(p.id()));
        String pathway = Beyonders.pathwayOf(victim);
        int sequence = Beyonders.sequenceOf(victim);
        if (!pathway.equals(Beyonders.NO_PATHWAY)) {
            for (SequencePassives.Passive passive : SequencePassives.of(pathway, sequence)) ids.add(passive.id());
        }
        String name = victim instanceof Player ? victim.getName().getString()
                : victim.getType().getDescription().getString();               // "Husk", not "Husk (Pale Emperor, Sequence 5)"
        return new Soul(newUid(), name, pathway, sequence, List.copyOf(ids));
    }

    static void grazeKill(Player killer, LivingEntity victim, ServerLevel sl) {
        if (!(killer instanceof ServerPlayer player)) return;
        if (!ProfanePresbyter.holdsPowers(killer) || !Beyonder.hasSequence(killer, ProfanePresbyter.GRAZING_SEQUENCE)) return;
        if (!(victim instanceof Player) && !BeyonderMobs.isBeyonder(victim)) return;   // only a Beyonder has a soul to graze

        Soul soul = soulOf(victim);
        if (soul.abilities().isEmpty()) {
            tell(player, "Their soul holds nothing you can use.");
            return;
        }
        int color = Beyonders.isBeyonder(victim) ? ProfanePresbyter.pathwayColor(Beyonders.pathwayOf(victim)) : HangedManFx.SOUL;
        Vec3 corpse = victim.position();
        String tag = HangedManFx.graveSoul(sl, corpse, color, SOUL_TICKS);
        if (keep(player, soul)) {
            HangedManFx.soulStolen(sl, corpse, tag, player, color);
            tell(player, "Grazed the soul of " + soul.name() + " (" + describe(soul) + "). "
                    + souls(player).size() + "/" + capacity(player) + " souls.");
            return;
        }
        openReplaceList(player, soul, sl, corpse, tag, color);
    }

    private static void openReplaceList(ServerPlayer player, Soul soul, ServerLevel sl, Vec3 corpse, String tag, int color) {
        List<Soul> souls = souls(player).stream().sorted(Comparator.comparingInt(Soul::sequence)).toList();
        AbilityList list = AbilityList.create(LIST_REPLACE)
                .title("Your " + capacity(player) + " souls are full: graze " + soul.name() + " in place of...")
                .hint("Click the soul to let go   Esc: let " + soul.name() + "'s soul go");
        for (Soul old : souls) list.row(HangedManFx.WHEEL_SOUL, old.name(), describe(old));
        list.onPick((picker, picks) -> {
            Soul old = souls.get(picks.getFirst());
            replace(picker, old.uid(), soul);
            HangedManFx.soulStolen(sl, corpse, tag, picker, color);
            tell(picker, "Grazed the soul of " + soul.name() + " in place of " + old.name() + ".");
        });
        list.onCancel(picker -> HangedManFx.graveSoulFades(sl, corpse, tag));
        list.open(player);
    }

    // =========================
    // The lists
    // =========================

    /** Sneak: every soul, with your favorites beside them. */
    public static void openSoulList(Player player) {
        List<Soul> souls = souls(player).stream()                     // the strongest (lowest Sequence) first
                .sorted(Comparator.comparingInt(Soul::sequence)).toList();
        if (souls.isEmpty()) {
            tell(player, "You have grazed no souls yet. Kill a Beyonder to graze its soul.");
            return;
        }
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        List<String> ready = ready(player);
        AbilityList list = AbilityList.create(LIST_SOULS)
                .title("Grazed souls · " + souls.size() + "/" + capacity(player) + " · ready " + ready.size() + "/" + readyMost(player))
                .hint("Click a soul: its powers   Right-click: discard")
                .side("Favorites");
        for (Soul soul : souls) {
            boolean anyReady = ready.stream().anyMatch(ref -> ref.startsWith(soul.uid() + "#"));
            list.row(HangedManFx.WHEEL_SOUL, soul.name(), (anyReady ? "ready · " : "") + describe(soul)).marked(anyReady);
        }
        List<String> favorites = favorites(player);
        for (String ref : favorites) {
            Soul soul = soulOf(player, ref);
            String id = idOf(ref);
            list.sideRow(icon(id, powers), shortName(name(id, powers)),
                    (ready.contains(ref) ? "ready · " : "") + (soul == null ? "" : soul.name()));
        }
        list.onPick((picker, picks) -> openSoul(picker, souls.get(picks.getFirst()).uid()));
        list.onAltPick((picker, index) -> openDiscard(picker, souls.get(index)));
        list.onSidePick((picker, index) -> {
            String ref = favorites.get(index);
            toggleReady(picker, ref);
            tell(picker, (ready(picker).contains(ref) ? "Ready: " : "No longer ready: ") + name(idOf(ref), powers) + ".");
            openSoulList(picker);
        });
        list.open(player);
    }

    /** Right-click a soul: asks once, then lets it go (its ready powers and favorites go with it). */
    private static void openDiscard(ServerPlayer player, Soul soul) {
        AbilityList.create(LIST_DISCARD)
                .title("Discard " + soul.name() + "'s soul? (" + describe(soul) + ")")
                .hint("This cannot be undone   Esc: keep it")
                .row(HangedManFx.WHEEL_EMPTY, "Discard it", "its powers, ready slots and favorites go with it")
                .row(HangedManFx.WHEEL_SOUL, "Keep it", "")
                .onPick((picker, picks) -> {
                    if (picks.getFirst() == 0 && discard(picker, soul.uid())) tell(picker, "Let go of " + soul.name() + "'s soul.");
                    openSoulListLater(picker);
                })
                .onCancel(ProfanePresbyterGrazing::openSoulListLater)
                .open(player);
    }

    /** Lets a soul go: true if it was held. Its ready powers and favorites are forgotten. */
    public static boolean discard(Player player, String uid) {
        List<Soul> souls = new ArrayList<>(souls(player));
        if (!souls.removeIf(s -> s.uid().equals(uid))) return false;
        setSouls(player, souls);
        return true;
    }

    /** "Pale Emperor: Grasping Spirits" fits the side panel better as "Grasping Spirits". */
    private static String shortName(String name) {
        int colon = name.indexOf(": ");
        return colon < 0 ? name : name.substring(colon + 2);
    }

    /** One soul's powers: ready up to readyMost (they replace what was ready), right-click to favorite. */
    static void openSoul(Player player, String uid) {
        Soul soul = souls(player).stream().filter(s -> s.uid().equals(uid)).findFirst().orElse(null);
        if (soul == null) return;
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        List<String> ready = ready(player);
        List<String> favorites = favorites(player);
        int most = readyMost(player);
        List<String> abilities = soul.abilities().stream()             // the strongest (lowest Sequence) first
                .sorted(Comparator.comparingInt((String id) -> sequenceOf(id, powers)).thenComparing(id -> name(id, powers)))
                .toList();
        AbilityList list = AbilityList.create(LIST_SOUL).maxPicks(most).confirmLabel("Ready")
                .title(soul.name() + "'s soul · " + describe(soul))
                .hint((most == 1 ? "Click to ready" : "Pick up to " + most + " to ready") + "   Right-click: ★   Esc: back");
        for (String id : abilities) {
            String ref = soul.ref(id);
            List<String> marks = new ArrayList<>();
            if (ready.contains(ref)) marks.add("ready");
            if (favorites.contains(ref)) marks.add("★ favorite");
            int sequence = sequenceOf(id, powers);
            if (sequence <= 9) marks.add("Sequence " + sequence);
            list.row(icon(id, powers), name(id, powers), String.join(" · ", marks))
                    .marked(ready.contains(ref))
                    .description(isPassive(id) ? "A passive: it works while it is ready, and takes a ready slot."
                            : "The Grazing key unleashes it while it is ready.");
        }
        list.onPick((picker, picks) -> {
            List<String> chosen = picks.stream().map(i -> soul.ref(abilities.get(i))).toList();
            setReady(picker, chosen);
            tell(picker, "Ready: " + String.join(", ", chosen.stream().map(ref -> name(idOf(ref), powers)).toList()) + ".");
        });
        list.onAltPick((picker, index) -> {
            toggleFavorite(picker, soul.ref(abilities.get(index)));
            openSoul(picker, uid);
        });
        list.onCancel(ProfanePresbyterGrazing::openSoulListLater);
        list.open(player);
    }

    /** Esc in a soul's list goes back to the souls (next tick, once this list has closed on the client). */
    private static void openSoulListLater(ServerPlayer player) {
        if (player.level() instanceof ServerLevel sl)
            net.lukario.circleofinevitability.combat.Later.run(sl, 1, () -> { if (player.isAlive()) openSoulList(player); });
    }

    // =========================
    // The key
    // =========================

    /** The key: every ready ability goes off at once, at its own cost. True if any did. */
    public static boolean unleash(Player player, ServerLevel sl) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        List<AbilityCatalog.Power> abilities = ready(player).stream().map(ProfanePresbyterGrazing::idOf)
                .filter(id -> !isPassive(id)).map(powers::get).filter(Objects::nonNull).toList();
        if (abilities.isEmpty()) {
            HangedManFx.emptySlot(sl, player);
            tell(player, souls(player).isEmpty()
                    ? "You have grazed no souls yet. Kill a Beyonder to graze its soul."
                    : "No grazed ability is ready. Sneak + press the key to ready one.");
            return false;
        }
        ProfanePresbyter.riseFromShadow(player, sl);
        boolean any = false;
        for (AbilityCatalog.Power power : abilities) {
            if (Casts.recastPaid(serverPlayer, power.cast(), COST_MULTIPLIER)) any = true;
        }
        if (any) HangedManFx.stolenCast(sl, player);
        return any;
    }

    /** Once a second: the ready passives work. */
    public static void passivesTick(Player player) {
        if (player.tickCount % SequencePassives.CHECK_EVERY_TICKS != 0 || !player.isAlive()) return;
        if (!player.getPersistentData().contains(ProfanePresbyter.GRAZING)) return;
        if (!ProfanePresbyter.holdsPowers(player)) return;
        Set<String> done = new HashSet<>();
        for (String ref : ready(player)) {
            String id = idOf(ref);
            if (!isPassive(id) || !done.add(id)) continue;
            SequencePassives.Passive passive = SequencePassives.byId(id);
            if (passive != null) SequencePassives.runFor(player, passive);
        }
    }

    private static void tell(Player player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
