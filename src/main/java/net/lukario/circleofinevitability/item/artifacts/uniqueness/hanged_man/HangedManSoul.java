package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * One soul in The Hanged Man (the glove): the Beyonder mob it was taken from and what it is doing now. Two zombies are two
 * souls. Immutable: HangedManSouls swaps in a changed copy (out(), in(), guarding()) and saves the list.
 *
 *  id         this soul's own id: stable while it lives, so screens and packets name a soul by it (an index shifts
 *             when an earlier soul is lost)
 *  type       the mob's entity type id ("minecraft:zombie"); entityType() looks it up (null: a removed mod's mob)
 *  name       what to call it: its custom name if it had one, else the type's name ("Zombie")
 *  maxHealth  its maximum health when it died (powers built from stats read it)
 *  baby       it was a baby
 *  pathway    the Beyonder Pathway it carried ("Hanged Man"; BeyonderMobs.pathway): souls come only from Beyonder
 *             mobs (luka 2026-12-18), and its powers come from this Pathway
 *  sequence   its Sequence (9 weakest .. 0)
 *  state      IN (inside the glove) or OUT (a servant in the world; it still powers its slot). LOST is only ever
 *             seen on the copy lose() returns: a lost soul leaves the list
 *  servant    the servant's entity id while OUT, else null
 *  guard      the servant's mode: false Attack (hunts), true Guard (stays by its owner)
 *  caught     game time it was taken
 *  body       the mob as it was saved when it died (Entity.saveWithoutId): its variant, profession, colour, gear...,
 *             for bringing it out as itself. Server only (never sent to the client). Do not change it in place.
 */
public record HangedManSoul(UUID id, String type, String name, float maxHealth, boolean baby, String pathway,
                            int sequence, State state,
                            @Nullable UUID servant, boolean guard, long caught, CompoundTag body) {

    /** IN: inside the glove. OUT: a servant in the world. LOST: its servant died (only on the copy lose() returns). */
    public enum State { IN, OUT, LOST }

    private static final String ID = "id", TYPE = "type", NAME = "name", MAX_HEALTH = "max_health", BABY = "baby", PATHWAY = "pathway", SEQUENCE = "sequence",
            STATE = "state", SERVANT = "servant", GUARD = "guard", CAUGHT = "caught", BODY = "body";

    /** The mob's entity type, or null if it no longer exists (a removed mod). */
    public @Nullable EntityType<?> entityType() {
        Identifier key = Identifier.tryParse(type);
        return key == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(key) ? null : BuiltInRegistries.ENTITY_TYPE.getValue(key);
    }

    /** True if it is inside the glove. */
    public boolean in() {
        return state == State.IN;
    }

    /** True if it is out as a servant. */
    public boolean out() {
        return state == State.OUT;
    }

    /** This soul, out in the world as 'servantId'. */
    public HangedManSoul releasedAs(UUID servantId) {
        return new HangedManSoul(id, type, name, maxHealth, baby, pathway, sequence, State.OUT, servantId, guard, caught, body);
    }

    /** This soul, back inside the glove. */
    public HangedManSoul recalled() {
        return new HangedManSoul(id, type, name, maxHealth, baby, pathway, sequence, State.IN, null, guard, caught, body);
    }

    /** This soul, lost (its servant died). */
    public HangedManSoul lost() {
        return new HangedManSoul(id, type, name, maxHealth, baby, pathway, sequence, State.LOST, null, guard, caught, body);
    }

    /** This soul with its servant in Guard mode (true) or Attack mode (false). */
    public HangedManSoul guarding(boolean guarding) {
        return new HangedManSoul(id, type, name, maxHealth, baby, pathway, sequence, state, servant, guarding, caught, body);
    }

    // ---------- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString(ID, id.toString());
        tag.putString(TYPE, type);
        tag.putString(NAME, name);
        tag.putFloat(MAX_HEALTH, maxHealth);
        tag.putBoolean(BABY, baby);
        tag.putString(PATHWAY, pathway);
        tag.putInt(SEQUENCE, sequence);
        tag.putString(STATE, state.name());
        if (servant != null) tag.putString(SERVANT, servant.toString());
        tag.putBoolean(GUARD, guard);
        tag.putLong(CAUGHT, caught);
        tag.put(BODY, body.copy());
        return tag;
    }

    /** The soul saved in 'tag', or null if the tag is not one (or it was lost). */
    public static @Nullable HangedManSoul load(CompoundTag tag) {
        UUID id = uuid(tag.getStringOr(ID, ""));
        String type = tag.getStringOr(TYPE, "");
        if (id == null || type.isEmpty()) return null;
        State state;
        try {
            state = State.valueOf(tag.getStringOr(STATE, State.IN.name()));
        } catch (IllegalArgumentException e) {
            state = State.IN;
        }
        if (state == State.LOST) return null;
        return new HangedManSoul(id, type, tag.getStringOr(NAME, type), tag.getFloatOr(MAX_HEALTH, 20f),
                tag.getBooleanOr(BABY, false), tag.getStringOr(PATHWAY, ""), tag.getIntOr(SEQUENCE, 9), state, uuid(tag.getStringOr(SERVANT, "")), tag.getBooleanOr(GUARD, false),
                tag.getLongOr(CAUGHT, 0L), tag.getCompoundOrEmpty(BODY).copy());
    }

    static @Nullable UUID uuid(String text) {
        if (text == null || text.isEmpty()) return null;
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
