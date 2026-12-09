package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * One Bestiary entry: a creature whose spirit can be danced into you (25 seconds of its power) and signed into a
 * Contract (its power for good). Declared in Bestiary with one chain:
 *
 *   Bestiary.creature(EntityType.ENDERMAN, 7)
 *           .power("Ender Step", 300, "Teleport up to 16 blocks where you look.", BestiaryPowers::enderStep)
 *           .possession(SideEffect.WATER_BURNS)
 *           .price(Price.items(Items.ENDER_PEARL, 2).and(Price.blood(3)))
 *           .burden(ContractBurden.WATER_SHY);
 *
 * status: the Sequence the creature counts as. A Dancer reaches creatures at most one Sequence stronger than
 * themselves, and a contracted power never hits harder than its status allows.
 */
public final class Creature {

    /** Casts the power for this player at the creature's status: true if it went off (then it is paid). */
    @FunctionalInterface
    public interface Cast {
        boolean cast(ServerPlayer player, ServerLevel sl, int status);
    }

    /** cost: spirituality, or -1 for a power that pays its own (a Beyonder mob's spell). */
    public record Power(String name, int cost, String description, Cast cast) {}

    private final String key;
    private final String name;
    private final int status;
    private final EntityType<?> type;
    private Power power;
    private SideEffect possession = SideEffect.MADNESS;
    private Price price = Price.of();
    private ContractBurden burden = ContractBurden.SKITTISH;

    Creature(String key, String name, int status, EntityType<?> type) {
        this.key = key;
        this.name = name;
        this.status = status;
        this.type = type;
    }

    public Creature power(String name, int cost, String description, Cast cast) {
        this.power = new Power(name, cost, description, cast);
        return this;
    }

    public Creature possession(SideEffect effect) { this.possession = effect; return this; }
    public Creature price(Price price) { this.price = price; return this; }
    public Creature burden(ContractBurden burden) { this.burden = burden; return this; }

    /** "minecraft:enderman", or "beyonder|Pathway|sequence|powerId" for a Beyonder mob's spirit. */
    public String key() { return key; }
    public String name() { return name; }
    public int status() { return status; }
    /** The vanilla kind it answers for; null for a Beyonder mob's spirit. */
    public EntityType<?> type() { return type; }
    public Power power() { return power; }
    public SideEffect possession() { return possession; }
    public Price price() { return price; }
    public ContractBurden burden() { return burden; }
}
