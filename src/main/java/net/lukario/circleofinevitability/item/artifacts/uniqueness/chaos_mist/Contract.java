package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * One deal made Under the Table (Contracts): who made it with whom, what kind, what was paid, when it started and when
 * its term ends, and how it ended. Immutable: a change makes a new one (with...). Saved in the player's kept data
 * (ContractStore), so it lasts through death, a relog and a restart.
 *
 * Kinds (luka's plan, Dec 21):
 *  - TRUCE  the mob stops fighting you for the term (it cannot target or hurt you)
 *  - HIRE   the mob fights for you for the term (a Marionette in the "chaos_mist_hire" group)
 *  - BRIBE  the mob walks away from you, then leaves you alone for the term
 *
 * States: OPEN while it runs; KEPT when its term ran out with no breach (pays Gray), or a hired mob died in your
 * service; BROKEN when you hit the mob (a Breach); CANCELLED when you ended it early from the Gray Ledger (a fair end:
 * no breach, no Gray); VOID when the other party died or was lost before the term, through nobody's fault.
 */
public record Contract(UUID id, UUID party, UUID mob, String mobName, Kind kind, State state,
                       double paid, double price, long start, long until, boolean hiddenCost, long ended) {

    public enum Kind {
        TRUCE("Truce"), HIRE("Hire"), BRIBE("Bribe to leave");

        public final String label;

        Kind(String label) {
            this.label = label;
        }

        public static Kind named(String name) {
            try {
                return valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return TRUCE;
            }
        }
    }

    public enum State {
        OPEN, KEPT, BROKEN, CANCELLED, VOID;

        public boolean open() {
            return this == OPEN;
        }

        public static State named(String name) {
            try {
                return valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return VOID;
            }
        }
    }

    /** A new open contract. */
    public static Contract open(UUID party, UUID mob, String mobName, Kind kind, double paid, double price,
                                long start, int ticks, boolean hiddenCost) {
        return new Contract(UUID.randomUUID(), party, mob, mobName, kind, State.OPEN, paid, price, start,
                start + Math.max(1, ticks), hiddenCost, 0L);
    }

    public boolean isOpen() {
        return state.open();
    }

    /** Ticks left of its term at game time 'now' (0 once it is over or closed). */
    public int ticksLeft(long now) {
        return isOpen() ? (int) Math.clamp(until - now, 0L, Integer.MAX_VALUE) : 0;
    }

    /** Its whole term in ticks. */
    public int term() {
        return (int) Math.clamp(until - start, 0L, Integer.MAX_VALUE);
    }

    /** True when its term is over at 'now' (an open one is then kept). */
    public boolean due(long now) {
        return isOpen() && now >= until;
    }

    /** How much more was paid than the mob's price (0 when it was not overpaid): what a Favour is made of (part 7). */
    public double surplus() {
        return Math.max(0, paid - price);
    }

    /** paid / price (1 = exactly the price). */
    public double ratio() {
        return price <= 0 ? 0 : paid / price;
    }

    /** The same contract, closed in 'state' at game time 'now'. */
    public Contract closed(State state, long now) {
        return new Contract(id, party, mob, mobName, kind, state, paid, price, start, until, hiddenCost, now);
    }

    /** The same open contract with its term ending at 'newUntil' (a renewal), and 'morePaid' added to what was paid. */
    public Contract renewed(long newUntil, double morePaid, double newPrice) {
        return new Contract(id, party, mob, mobName, kind, state, paid + morePaid, newPrice, start, newUntil, hiddenCost, ended);
    }

    /** The same open contract as another kind (a truce turned into a hire by a big enough renewal). */
    public Contract as(Kind newKind) {
        return new Contract(id, party, mob, mobName, newKind, state, paid, price, start, until, hiddenCost, ended);
    }

    // =========================
    // Saving
    // =========================

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("Id", UUIDUtil.CODEC, id);
        tag.store("Party", UUIDUtil.CODEC, party);
        tag.store("Mob", UUIDUtil.CODEC, mob);
        tag.putString("MobName", mobName);
        tag.putString("Kind", kind.name());
        tag.putString("State", state.name());
        tag.putDouble("Paid", paid);
        tag.putDouble("Price", price);
        tag.putLong("Start", start);
        tag.putLong("Until", until);
        tag.putBoolean("HiddenCost", hiddenCost);
        tag.putLong("Ended", ended);
        return tag;
    }

    /** Reads one back, or null when the tag is not a contract (no ids). */
    public static @Nullable Contract load(CompoundTag tag) {
        UUID id = tag.read("Id", UUIDUtil.CODEC).orElse(null);
        UUID party = tag.read("Party", UUIDUtil.CODEC).orElse(null);
        UUID mob = tag.read("Mob", UUIDUtil.CODEC).orElse(null);
        if (id == null || party == null || mob == null) return null;
        return new Contract(id, party, mob, tag.getStringOr("MobName", "?"), Kind.named(tag.getStringOr("Kind", "TRUCE")),
                State.named(tag.getStringOr("State", "VOID")), tag.getDoubleOr("Paid", 0), tag.getDoubleOr("Price", 0),
                tag.getLongOr("Start", 0L), tag.getLongOr("Until", 0L), tag.getBooleanOr("HiddenCost", false),
                tag.getLongOr("Ended", 0L));
    }
}
