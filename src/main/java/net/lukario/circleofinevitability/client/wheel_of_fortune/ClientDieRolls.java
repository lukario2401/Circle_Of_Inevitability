package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * The die rolls this client has seen, by creature: the face each last rolled and when (in that creature's own
 * tickCount, the clock the hand renderer passes as age), so WheelOfFortuneDie can toss and land it (DieMotion).
 * Filled from WheelRollPacket through ClientWheelRolls' listener (listen() is called once at client setup).
 * Client only.
 */
public final class ClientDieRolls {

    /** One creature's last roll: the face (1..6), when (its tickCount; less than 0: not seen), and a seed for the spin. */
    public static final class Roll {
        int face = 1;
        float start = -1;
        int seed;
        boolean landed = true;

        public int face() {
            return face;
        }

        public float start() {
            return start;
        }

        public int seed() {
            return seed;
        }
    }

    /** Above this many creatures, rolls that finished are forgotten (entity ids are reused). */
    static final int LIMIT = 256;
    private static final Map<Integer, Roll> ROLLS = new HashMap<>();
    private static final Roll NONE = new Roll();
    private static boolean listening;

    private ClientDieRolls() {}

    /** Starts hearing rolls from ClientWheelRolls. Once (client setup); a second call does nothing. */
    public static synchronized void listen() {
        if (listening) return;
        listening = true;
        ClientWheelRolls.addListener((entityId, face, forced) -> rolled(entityId, face));
    }

    /** The creature 'entityId' rolled 'face' just now (from the packet). */
    public static void rolled(int entityId, int face) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(entityId);
        if (ROLLS.size() >= LIMIT) ROLLS.values().removeIf(roll -> roll.landed);
        Roll roll = ROLLS.computeIfAbsent(entityId, id -> new Roll());
        roll.face = Math.max(1, Math.min(6, face));
        roll.start = entity == null ? -1 : entity.tickCount;
        roll.seed = roll.seed * 31 + entityId + 17;
        roll.landed = entity == null;
    }

    /** What 'entity' last rolled (face 1, never rolled, if nothing is known). Never null. */
    public static Roll of(Entity entity) {
        if (entity == null) return NONE;
        Roll roll = ROLLS.get(entity.getId());
        return roll == null ? NONE : roll;
    }

    /**
     * True once, the first time it is asked after 'entity''s die has landed (for the burst of particles when it
     * lands).
     */
    public static boolean justLanded(Entity entity) {
        if (entity == null) return false;
        Roll roll = ROLLS.get(entity.getId());
        if (roll == null || roll.landed || roll.start < 0) return false;
        if (entity.tickCount < roll.start) {                    // the id now belongs to someone else
            roll.landed = true;
            return false;
        }
        if (entity.tickCount - roll.start < DieMotion.ROLL_TICKS) return false;
        roll.landed = true;
        return true;
    }

    /** Forgets everything (leaving a world). */
    public static void clear() {
        ROLLS.clear();
    }
}
