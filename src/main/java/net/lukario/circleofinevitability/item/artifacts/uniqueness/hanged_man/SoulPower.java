package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Hanged Man glove: what one captured Beyonder soul lets its wielder do while it sits in one of the three slots.
 * HangedManPowers.of(soul) builds it from the soul's Pathway and Sequence:
 *
 *   name, description: what the soul screen and the HUD show ("Door Opening", "Key Of Stars, Sequence 8: ...").
 *   ability:           the Pathway ability R casts (null when the Pathway has none a soul can lend at that Sequence).
 *   passives:          the names of the Pathway's passives the slotted soul gives, up to its Sequence.
 *   cooldown:          ticks before R can cast this soul again.
 *   tick:              runs every tick while it is slotted (the passives, once a second).
 *   cast:              R on its slot. True when it went off.
 */
public record SoulPower(String name, String description, @Nullable String ability, List<String> passives,
                        int cooldown, Tick tick, Cast cast) {

    /** Every tick while slotted (server side). */
    @FunctionalInterface
    public interface Tick {
        void tick(ServerPlayer player, ServerLevel sl, Soul soul);
    }

    /** R on the selected slot. True when it went off (the cooldown starts); false refuses and costs nothing. */
    @FunctionalInterface
    public interface Cast {
        boolean cast(ServerPlayer player, ServerLevel sl, Soul soul);
    }

    /** True when R does something with it. */
    public boolean castable() {
        return ability != null;
    }

    /** True when it gives at least one passive while slotted. */
    public boolean hasPassives() {
        return !passives.isEmpty();
    }

    /**
     * What a power knows about the soul behind it. The glove's core (part 1) keeps its own soul entries and hands
     * HangedManPowers one of these for each slotted soul.
     *
     * type:     the mob kind the soul came from (a husk, a zombie...): for its name and its servant.
     * maxHealth: the mob's max health when it died (its Beyonder extra health counts).
     * pathway:  the Beyonder mob's Pathway (the exact name, as in SequenceCommands.PATHWAYS); null for no Beyonder.
     * sequence: its Sequence (9 weakest .. 0 strongest); -1 for no Beyonder.
     * choice:   which of its abilities R casts: an index into HangedManPowers.abilitiesOf(soul), or -1 for its best one
     *           (the strongest it knows). The soul screen can let the player pick and store it with the soul.
     * slot:     0, 1 or 2: the glove slot it sits in (-1 when it is not slotted, as in a test).
     */
    public record Soul(EntityType<?> type, float maxHealth, @Nullable String pathway, int sequence, int choice, int slot) {

        /** A Beyonder soul of 'type': its Pathway and Sequence, its best ability on R. */
        public static Soul of(EntityType<?> type, float maxHealth, String pathway, int sequence, int slot) {
            return new Soul(type, maxHealth, pathway, sequence, -1, slot);
        }

        /** The soul of this mob as it is now: its max health, and its Pathway and Sequence if it is a Beyonder. */
        public static Soul of(LivingEntity mob, int slot) {
            String pathway = null;
            int sequence = -1;
            if (BeyonderMobs.isBeyonder(mob)) {
                pathway = BeyonderMobs.pathway(mob);
                sequence = BeyonderMobs.sequence(mob);
            }
            return new Soul(mob.getType(), mob.getMaxHealth(), pathway, sequence, -1, slot);
        }

        /** True for the soul of a Beyonder mob (the only souls the glove takes). */
        public boolean isBeyonder() {
            return pathway != null && !pathway.isEmpty() && sequence >= 0 && sequence <= 9;
        }

        /** "minecraft:zombie" */
        public String id() {
            return idOf(type);
        }

        /** The same soul in another slot. */
        public Soul inSlot(int newSlot) {
            return new Soul(type, maxHealth, pathway, sequence, choice, newSlot);
        }

        /** The same soul with another of its abilities on R (-1: its best one). */
        public Soul choosing(int newChoice) {
            return new Soul(type, maxHealth, pathway, sequence, newChoice, slot);
        }
    }

    /** "minecraft:zombie" for a kind. */
    public static String idOf(@Nullable EntityType<?> type) {
        if (type == null) return "minecraft:pig";
        return String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }
}
