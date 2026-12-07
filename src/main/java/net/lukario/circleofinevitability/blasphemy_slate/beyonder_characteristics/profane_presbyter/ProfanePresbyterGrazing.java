package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequencePassives;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.HangedManFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.menu.AbilityList;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Grazing (Profane Presbyter key 5, also in the Dark Angel's Depraved Dependents wheel), as luka asked on 2026-12-07:
 *
 * - Kill a Beyonder (a player with a Pathway or a Beyonder mob): a list opens with its abilities and its Pathway's
 *   passives at its Sequence; graze up to PICKS_PER_KILL of them. When the store is full, each pick asks what it replaces.
 * - The store holds as many as the Sequence allows (CAPACITY, from the wiki: Shepherd 7, Black Knight 9,
 *   Trinity Templar 13, Profane Presbyter 18, Dark Angel 22).
 * - Sneak + key: choose which stored ones are ready: 1 below Sequence 3, up to 3 from Trinity Templar (3) on.
 * - The key: unleashes every ready ability at once, each for COST_MULTIPLIER times its own cost (no Sequence gate,
 *   no cooldown). Ready just one to unleash just one.
 * - A grazed passive works only while it is ready, so it takes one of those slots.
 *
 * Saved on the player (kept through death): STORED, one id per line (AbilityCatalog ids, or SequencePassives ids that
 * start with "passive/"), and READY, the ids that are ready.
 */
public final class ProfanePresbyterGrazing {
    private ProfanePresbyterGrazing() {}

    /** How many grazed powers a Sequence holds: index = Sequence (Sequence 0 has no wiki number; 30 is our pick). */
    static final int[] CAPACITY = {30, 22, 18, 13, 9, 7};
    static final int PICKS_PER_KILL = 3;
    static final int READY_FROM_TEMPLAR = 3;            // Trinity Templar (Sequence 3) and stronger
    static final int TEMPLAR = 3;
    static final float COST_MULTIPLIER = 3f;
    static final int SOUL_TICKS = 600;                  // the soul hangs over the corpse while you choose

    private static final String STORED = "stored";
    private static final String READY = "ready";
    private static final String LIST_GRAZE = "profane_presbyter_graze";
    private static final String LIST_REPLACE = "profane_presbyter_graze_replace";
    private static final String LIST_READY = "profane_presbyter_graze_ready";
    static final String PASSIVE = "passive/";

    // =========================
    // Numbers by Sequence
    // =========================

    public static int capacity(Player player) {
        int sequence = net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.getSequence(player);
        return sequence < 0 || sequence >= CAPACITY.length ? 0 : CAPACITY[sequence];
    }

    public static int readyMost(Player player) {
        return Beyonder.hasSequence(player, TEMPLAR) ? READY_FROM_TEMPLAR : 1;
    }

    // =========================
    // What is stored
    // =========================

    private static CompoundTag data(LivingEntity player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(ProfanePresbyter.GRAZING)) all.put(ProfanePresbyter.GRAZING, new CompoundTag());
        CompoundTag tag = all.getCompoundOrEmpty(ProfanePresbyter.GRAZING);
        migrate(tag);
        return tag;
    }

    /** The old seven slots ("Pathway|key|sneak") become stored key abilities. */
    private static void migrate(CompoundTag tag) {
        if (tag.contains(STORED)) return;
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            String[] parts = tag.getStringOr("slot" + i, "").split("\\|");
            if (parts.length == 3) ids.add("key/" + parts[0] + "/" + parts[1] + "/" + parts[2].equals("1"));
            tag.remove("slot" + i);
        }
        tag.remove("selected");
        tag.putString(STORED, String.join("\n", ids));
        tag.putString(READY, ids.isEmpty() ? "" : ids.getFirst());
    }

    public static List<String> stored(LivingEntity player) {
        return split(data(player).getStringOr(STORED, ""));
    }

    public static List<String> ready(LivingEntity player) {
        List<String> stored = stored(player);
        return split(data(player).getStringOr(READY, "")).stream().filter(stored::contains).toList();
    }

    private static List<String> split(String saved) {
        return saved.isEmpty() ? List.of() : Arrays.stream(saved.split("\n")).filter(s -> !s.isBlank()).toList();
    }

    private static void setStored(LivingEntity player, List<String> ids) {
        data(player).putString(STORED, String.join("\n", ids));
    }

    public static void setReady(LivingEntity player, List<String> ids) {
        data(player).putString(READY, String.join("\n", new LinkedHashSet<>(ids)));
    }

    /** Stores 'id' if there is room: true if it is now stored. Tests and commands use it too. */
    public static boolean store(Player player, String id) {
        List<String> ids = new ArrayList<>(stored(player));
        if (ids.contains(id)) return true;
        if (ids.size() >= capacity(player)) return false;
        ids.add(id);
        setStored(player, ids);
        if (ready(player).isEmpty()) setReady(player, List.of(id));     // the first one is ready at once
        return true;
    }

    private static void replace(Player player, String old, String id) {
        List<String> ids = new ArrayList<>(stored(player));
        int at = ids.indexOf(old);
        if (at < 0) return;
        ids.set(at, id);
        setStored(player, ids);
        List<String> ready = new ArrayList<>(ready(player));
        ready.remove(old);
        setReady(player, ready);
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

    private static String pathwayOf(String id, Map<String, AbilityCatalog.Power> powers) {
        if (isPassive(id)) {
            SequencePassives.Passive passive = SequencePassives.byId(id);
            return passive == null ? "" : passive.pathway() + " · Sequence " + passive.sequence();
        }
        AbilityCatalog.Power power = powers.get(id);
        return power == null ? "" : "Sequence " + power.sequence();
    }

    // =========================
    // The kill
    // =========================

    /** What a Beyonder's soul offers: its abilities at its Sequence and its Pathway's passives, none already stored. */
    public static List<String> offered(Player killer, LivingEntity victim) {
        List<String> have = stored(killer);
        List<String> ids = new ArrayList<>();
        Set<String> wheelKeys = new java.util.HashSet<>();               // keys that only open a wheel: its entries are offered instead
        for (var wheel : net.lukario.circleofinevitability.menu.AbilityWheel.registered()) wheelKeys.add(wheel.pathway() + "|" + wheel.title());
        AbilityCatalog.of(victim).stream()
                .filter(p -> p.cast().copyable())
                .filter(p -> p.cast().ability() == null || p.cast().entry() != null
                        || !wheelKeys.contains(p.cast().pathway() + "|" + p.cast().ability().name()))
                .sorted(Comparator.comparingInt(AbilityCatalog.Power::sequence).reversed().thenComparing(AbilityCatalog.Power::name))
                .forEach(p -> ids.add(p.id()));
        String pathway = Beyonders.pathwayOf(victim);
        if (!pathway.equals(Beyonders.NO_PATHWAY)) {
            for (SequencePassives.Passive passive : SequencePassives.of(pathway, Beyonders.sequenceOf(victim))) ids.add(passive.id());
        }
        ids.removeIf(have::contains);
        return ids;
    }

    static void grazeKill(Player killer, LivingEntity victim, ServerLevel sl) {
        if (!(killer instanceof ServerPlayer player)) return;
        if (!ProfanePresbyter.holdsPowers(killer) || !Beyonder.hasSequence(killer, ProfanePresbyter.GRAZING_SEQUENCE)) return;
        if (!(victim instanceof Player) && !BeyonderMobs.isBeyonder(victim)) return;   // only a Beyonder has a soul to graze

        List<String> offered = offered(killer, victim);
        if (offered.isEmpty()) {
            Spells_tell(player, "Their soul holds nothing you do not already have.");
            return;
        }
        int color = Beyonders.isBeyonder(victim) ? ProfanePresbyter.pathwayColor(Beyonders.pathwayOf(victim)) : HangedManFx.SOUL;
        Vec3 corpse = victim.position();
        String soul = HangedManFx.graveSoul(sl, corpse, color, SOUL_TICKS);
        openGrazeList(player, victim.getName().getString(), offered, sl, corpse, soul, color);
    }

    private static void openGrazeList(ServerPlayer player, String victimName, List<String> offered,
                                      ServerLevel sl, Vec3 corpse, String soul, int color) {
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        AbilityList list = AbilityList.create(LIST_GRAZE).maxPicks(PICKS_PER_KILL).confirmLabel("Graze")
                .title("Graze up to " + PICKS_PER_KILL + " of " + victimName + "'s powers · "
                        + stored(player).size() + "/" + capacity(player) + " stored");
        for (String id : offered) {
            list.row(icon(id, powers), name(id, powers), pathwayOf(id, powers))
                    .description(isPassive(id) ? "A passive: it works while it is one of your ready slots." : "");
        }
        list.onPick((picker, picks) -> {
            List<String> needRoom = new ArrayList<>();
            List<String> taken = new ArrayList<>();
            for (int pick : picks) {
                String id = offered.get(pick);
                if (store(picker, id)) taken.add(name(id, powers));
                else needRoom.add(id);
            }
            HangedManFx.soulStolen(sl, corpse, soul, picker, color);
            if (!taken.isEmpty()) Spells_tell(picker, "Grazed " + String.join(", ", taken) + ".");
            replaceNext(picker, needRoom);
        });
        list.onCancel(picker -> HangedManFx.graveSoulFades(sl, corpse, soul));
        list.open(player);
    }

    /** No room: for each pick in turn, which stored power it takes the place of (Esc keeps what you have). */
    private static void replaceNext(ServerPlayer player, List<String> queue) {
        if (queue.isEmpty()) return;
        String id = queue.getFirst();
        List<String> rest = queue.subList(1, queue.size());
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        List<String> inside = stored(player);
        AbilityList list = AbilityList.create(LIST_REPLACE)
                .title("Full (" + inside.size() + "/" + capacity(player) + "): graze " + name(id, powers) + " in place of...");
        for (String old : inside) list.row(icon(old, powers), name(old, powers), pathwayOf(old, powers));
        list.onPick((picker, picks) -> {
            String old = inside.get(picks.getFirst());
            replace(picker, old, id);
            Spells_tell(picker, "Grazed " + name(id, powers) + " in place of " + name(old, powers) + ".");
            replaceNext(picker, rest);
        });
        list.onCancel(picker -> replaceNext(picker, rest));
        list.open(player);
    }

    // =========================
    // The key
    // =========================

    /** Sneak: choose what is ready (up to readyMost). */
    static void openReadyList(Player player) {
        List<String> inside = stored(player);
        if (inside.isEmpty()) {
            Spells_tell(player, "You have grazed nothing yet. Kill a Beyonder to graze its powers.");
            return;
        }
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        List<String> ready = ready(player);
        int most = readyMost(player);
        AbilityList list = AbilityList.create(LIST_READY).maxPicks(most).confirmLabel("Ready")
                .title("Grazing · " + inside.size() + "/" + capacity(player) + " stored · ready up to " + most);
        for (String id : inside) {
            list.row(icon(id, powers), name(id, powers), (ready.contains(id) ? "ready · " : "") + pathwayOf(id, powers))
                    .marked(ready.contains(id))
                    .description(isPassive(id) ? "A passive: it works while it is ready." : "The key unleashes it while it is ready.");
        }
        list.onPick((picker, picks) -> {
            List<String> chosen = picks.stream().limit(most).map(inside::get).toList();
            setReady(picker, chosen);
            Spells_tell(picker, "Ready: " + String.join(", ", chosen.stream().map(id -> name(id, powers)).toList()) + ".");
        });
        list.open(player);
    }

    /** The key: every ready ability goes off at once. True if any did. */
    public static boolean unleash(Player player, ServerLevel sl) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        Map<String, AbilityCatalog.Power> powers = AbilityCatalog.all();
        List<AbilityCatalog.Power> abilities = ready(player).stream()
                .filter(id -> !isPassive(id)).map(powers::get).filter(java.util.Objects::nonNull).toList();
        if (abilities.isEmpty()) {
            HangedManFx.emptySlot(sl, player);
            Spells_tell(player, stored(player).isEmpty()
                    ? "You have grazed nothing yet. Kill a Beyonder to graze its powers."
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
        Set<String> done = new java.util.HashSet<>();
        for (String id : ready(player)) {
            if (!isPassive(id) || !done.add(id)) continue;
            SequencePassives.Passive passive = SequencePassives.byId(id);
            if (passive != null) SequencePassives.runFor(player, passive);
        }
    }

    private static void Spells_tell(Player player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
