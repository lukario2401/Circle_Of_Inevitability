package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The heads of a Tail Devourer (from Sequence 3): one for each characteristic or artifact it has eaten, eight at most, round a ninth that
 * is its own. A player's are saved with them and kept through death. A Beyonder mob's are made up from its UUID, so they are always the
 * same ones, and only which of them has fallen is remembered.
 *
 *   Heads.of(one)     Heads.grow(player, pathway, sequence, id)     Heads.drop(player, slot)     Heads.fall(one, slot)     Heads.regrow(one)
 *
 * What eats and what strikes is elsewhere: Eating, TailDevourerHydra.
 */
final class Heads {

    static final int ROOM = 8, OWN = 8;
    /** A fallen head is back after so long, and two small ones stand in for it at first. */
    static final int REGROWS = 6000, TWINS = 600;
    private static final int FEWEST = 3;

    /** The Primordial Hunger likes these best. */
    private static final Set<String> DELICACIES = Set.of("Hanged Man", "Demoness", "Red Priest", "Chaos Mist");

    private static final String HEADS = "TailDevourerHeads", PATHWAY = "pathway", SEQUENCE = "sequence", ID = "id", BACK = "back";

    /** One head. sequence: of the characteristic it grew from. id: the ability it casts ("" for none). back: the game time it is there again. */
    record Grown(String pathway, int sequence, String id, long back) {
        int rgb() {
            return 0xFF000000 | ProfanePresbyter.pathwayColor(pathway);
        }
    }

    /** When the fallen heads of a mob are back, by slot. */
    private static final Map<UUID, long[]> OF_MOBS = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    private Heads() {}

    static boolean isDelicacy(String pathway) {
        return DELICACIES.contains(pathway);
    }

    /** All of them, fallen ones too, by slot. Also those of a Sea Monster, which only show from Sequence 3. */
    static List<Grown> of(LivingEntity one) {
        return one instanceof Player player ? saved(player) : TailDevourer.isTailDevourer(one, TailDevourer.HYDRA) ? madeUp(one) : List.of();
    }

    static int left(LivingEntity one, Grown head) {
        return (int) Math.max(0, head.back - one.level().getGameTime());
    }

    // =========================
    // Changing them
    // =========================

    /** One more. False: there are eight already. */
    static boolean grow(ServerPlayer player, String pathway, int sequence, String id) {
        List<Grown> all = saved(player);
        if (all.size() >= ROOM) return false;
        all.add(new Grown(pathway, sequence, id, 0));
        save(player, all);
        return true;
    }

    /** One comes off for good. The head it was, or null. */
    static Grown drop(ServerPlayer player, int slot) {
        List<Grown> all = saved(player);
        if (slot < 0 || slot >= all.size()) return null;
        Grown gone = all.remove(slot);
        save(player, all);
        return gone;
    }

    /** It dies in its owner's place and grows back in 5 minutes. */
    static void fall(LivingEntity one, int slot) {
        setBack(one, slot, one.level().getGameTime() + REGROWS);
    }

    static void regrow(LivingEntity one) {
        for (int slot = 0; slot < of(one).size(); slot++) setBack(one, slot, 0);
    }

    private static void setBack(LivingEntity one, int slot, long time) {
        if (!(one instanceof ServerPlayer player)) {
            OF_MOBS.computeIfAbsent(one.getUUID(), id -> new long[ROOM])[slot] = time;
            return;
        }
        List<Grown> all = saved(player);
        if (slot >= all.size()) return;
        Grown head = all.get(slot);
        all.set(slot, new Grown(head.pathway, head.sequence, head.id, time));
        save(player, all);
    }

    // =========================
    // Where they are kept
    // =========================

    private static List<Grown> madeUp(LivingEntity mob) {
        Random random = new Random(mob.getUUID().getLeastSignificantBits() ^ mob.getUUID().getMostSignificantBits());
        List<String> others = SequenceCommands.PATHWAYS.stream().filter(pathway -> !pathway.equals(TailDevourer.PATHWAY)).toList();
        long[] back = OF_MOBS.get(mob.getUUID());
        List<Grown> all = new ArrayList<>();
        int count = FEWEST + random.nextInt(ROOM - FEWEST + 1);
        for (int slot = 0; slot < count; slot++)
            all.add(new Grown(others.get(random.nextInt(others.size())), TailDevourer.SEA_MONSTER + random.nextInt(6), "", back == null ? 0 : back[slot]));
        return all;
    }

    private static List<Grown> saved(Player player) {
        List<Grown> all = new ArrayList<>();
        for (var entry : player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(HEADS)) {
            if (!(entry instanceof CompoundTag tag)) continue;
            all.add(new Grown(tag.getStringOr(PATHWAY, ""), tag.getIntOr(SEQUENCE, 9), tag.getStringOr(ID, ""), tag.getLongOr(BACK, 0)));
        }
        return all;
    }

    private static void save(ServerPlayer player, List<Grown> all) {
        ListTag list = new ListTag();
        for (Grown head : all) {
            CompoundTag tag = new CompoundTag();
            tag.putString(PATHWAY, head.pathway);
            tag.putInt(SEQUENCE, head.sequence);
            tag.putString(ID, head.id);
            tag.putLong(BACK, head.back);
            list.add(tag);
        }
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        kept.put(HEADS, list);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }
}
