package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Where contracts are kept, on both sides of the deal.
 *
 * The player's side: their open contracts and the last few closed ones (for the Gray Ledger), in the part of their
 * persistent data that is kept through death (as Timers.kept), under TAG. Read and written whole; a player has a few
 * contracts at most, so that is cheap.
 *
 * The mob's side (in its own persistent data, saved with it): the one contract it is bound by (BOUND: party, id, kind,
 * until), and what it remembers of each player it dealt with (DEALINGS: refusals, burned until, deals kept).
 * Contracts reads the mob's side to keep a truce through a reload, and to know a bound mob at a glance.
 */
public final class ContractStore {
    static final String TAG = "circle_of_inevitability_chaos_mist_contracts";
    static final String OPEN = "Open", HISTORY = "History";

    static final String BOUND = "circle_of_inevitability_chaos_mist_bound";
    static final String DEALINGS = "circle_of_inevitability_chaos_mist_dealings";

    private ContractStore() {}

    // =========================
    // The player's side
    // =========================

    private static CompoundTag kept(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    private static CompoundTag root(Player player) {
        return kept(player).getCompoundOrEmpty(TAG);
    }

    private static void writeRoot(Player player, CompoundTag root) {
        CompoundTag kept = kept(player);
        kept.put(TAG, root);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    private static List<Contract> list(CompoundTag root, String key) {
        List<Contract> result = new ArrayList<>();
        ListTag list = root.getListOrEmpty(key);
        for (int i = 0; i < list.size(); i++) {
            Contract contract = Contract.load(list.getCompoundOrEmpty(i));
            if (contract != null) result.add(contract);
        }
        return result;
    }

    private static ListTag listTag(List<Contract> contracts) {
        ListTag list = new ListTag();
        for (Contract contract : contracts) list.add(contract.save());
        return list;
    }

    /** The player's open contracts, oldest first. */
    public static List<Contract> open(Player player) {
        return list(root(player), OPEN);
    }

    /** The player's closed contracts, newest last (at most ChaosMistTuning.CONTRACT_HISTORY). */
    public static List<Contract> history(Player player) {
        return list(root(player), HISTORY);
    }

    /** The open contract with this id, or null. */
    public static @Nullable Contract find(Player player, UUID id) {
        for (Contract contract : open(player)) if (contract.id().equals(id)) return contract;
        return null;
    }

    /** The open contract the player has with this mob, or null. */
    public static @Nullable Contract with(Player player, UUID mob) {
        for (Contract contract : open(player)) if (contract.mob().equals(mob)) return contract;
        return null;
    }

    /** Adds (or replaces, by id) an open contract. */
    public static void put(Player player, Contract contract) {
        CompoundTag root = root(player);
        List<Contract> open = list(root, OPEN);
        open.removeIf(one -> one.id().equals(contract.id()));
        open.add(contract);
        root.put(OPEN, listTag(open));
        writeRoot(player, root);
    }

    /** Changes the open contract with this id (when there is one); returns the new one or null. */
    public static @Nullable Contract update(Player player, UUID id, UnaryOperator<Contract> change) {
        CompoundTag root = root(player);
        List<Contract> open = list(root, OPEN);
        Contract changed = null;
        for (int i = 0; i < open.size(); i++) {
            if (open.get(i).id().equals(id)) {
                changed = change.apply(open.get(i));
                open.set(i, changed);
            }
        }
        if (changed == null) return null;
        root.put(OPEN, listTag(open));
        writeRoot(player, root);
        return changed;
    }

    /** Moves a contract out of the open list into the history, closed as 'closed' (already closed). */
    public static void close(Player player, Contract closed) {
        CompoundTag root = root(player);
        List<Contract> open = list(root, OPEN);
        open.removeIf(one -> one.id().equals(closed.id()));
        List<Contract> history = list(root, HISTORY);
        history.add(closed);
        while (history.size() > ChaosMistTuning.CONTRACT_HISTORY) history.removeFirst();
        root.put(OPEN, listTag(open));
        root.put(HISTORY, listTag(history));
        writeRoot(player, root);
    }

    /** Forgets every contract of the player, open and closed (tests; an admin reset). Mobs keep their side. */
    public static void wipe(Player player) {
        CompoundTag kept = kept(player);
        kept.remove(TAG);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    // =========================
    // The mob's side: the contract it is bound by
    // =========================

    /** What a mob knows of the deal it is bound by. */
    public record Bound(UUID party, UUID id, Contract.Kind kind, long until) {}

    public static void bind(Entity mob, Contract contract) {
        CompoundTag tag = new CompoundTag();
        tag.store("Party", UUIDUtil.CODEC, contract.party());
        tag.store("Id", UUIDUtil.CODEC, contract.id());
        tag.putString("Kind", contract.kind().name());
        tag.putLong("Until", contract.until());
        mob.getPersistentData().put(BOUND, tag);
    }

    public static void unbind(Entity mob) {
        mob.getPersistentData().remove(BOUND);
    }

    /** The deal this mob is bound by, or null (none, or its term is long over by the mob's clock). */
    public static @Nullable Bound bound(Entity mob) {
        CompoundTag data = mob.getPersistentData();
        if (!data.contains(BOUND)) return null;
        CompoundTag tag = data.getCompoundOrEmpty(BOUND);
        UUID party = tag.read("Party", UUIDUtil.CODEC).orElse(null);
        UUID id = tag.read("Id", UUIDUtil.CODEC).orElse(null);
        if (party == null || id == null) return null;
        long until = tag.getLongOr("Until", 0L);
        // its party never came back to close it: the mob lets it go a while after the term
        if (mob.level().getGameTime() > until + ChaosMistTuning.CONTRACT_STALE_TICKS) return null;
        return new Bound(party, id, Contract.Kind.named(tag.getStringOr("Kind", "TRUCE")), until);
    }

    // =========================
    // The mob's side: what it remembers of each player
    // =========================

    private static CompoundTag dealings(Entity mob, UUID party) {
        return mob.getPersistentData().getCompoundOrEmpty(DEALINGS).getCompoundOrEmpty(party.toString());
    }

    private static void writeDealings(Entity mob, UUID party, CompoundTag one) {
        CompoundTag all = mob.getPersistentData().getCompoundOrEmpty(DEALINGS);
        all.put(party.toString(), one);
        mob.getPersistentData().put(DEALINGS, all);
    }

    /** Offers it refused from this player that it still remembers (each makes it dearer: stubbornness). */
    public static int refusals(Entity mob, UUID party) {
        CompoundTag one = dealings(mob, party);
        return mob.level().getGameTime() < one.getLongOr("RefusedUntil", 0L) ? one.getIntOr("Refusals", 0) : 0;
    }

    public static void noteRefusal(Entity mob, UUID party) {
        CompoundTag one = dealings(mob, party);
        int refusals = Math.min(ChaosMistTuning.STUBBORN_MAX_STACKS, refusals(mob, party) + 1);
        one.putInt("Refusals", refusals);
        one.putLong("RefusedUntil", mob.level().getGameTime() + ChaosMistTuning.STUBBORN_MEMORY_TICKS);
        writeDealings(mob, party, one);
    }

    public static void forgetRefusals(Entity mob, UUID party) {
        CompoundTag one = dealings(mob, party);
        one.remove("Refusals");
        one.remove("RefusedUntil");
        writeDealings(mob, party, one);
    }

    /** True while this mob will not deal with this player at all (they broke a deal with it). */
    public static boolean burned(Entity mob, UUID party) {
        return mob.level().getGameTime() < dealings(mob, party).getLongOr("BurnedUntil", 0L);
    }

    public static void burn(Entity mob, UUID party, int ticks) {
        CompoundTag one = dealings(mob, party);
        one.putLong("BurnedUntil", mob.level().getGameTime() + ticks);
        writeDealings(mob, party, one);
    }

    /** Deals with this player it saw through to their term (it trusts them: cheaper next time). */
    public static int keptWith(Entity mob, UUID party) {
        return dealings(mob, party).getIntOr("Kept", 0);
    }

    public static void noteKept(Entity mob, UUID party) {
        CompoundTag one = dealings(mob, party);
        one.putInt("Kept", one.getIntOr("Kept", 0) + 1);
        writeDealings(mob, party, one);
    }
}
