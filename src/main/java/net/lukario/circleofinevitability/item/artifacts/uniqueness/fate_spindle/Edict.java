package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

/**
 * One law: WHO + WHEN + THEN. 'when' and 'then' are ids known to Edicts (addWhen, addThen).
 * STUB by part 1: part 5 owns this file and may add to it.
 */
public record Edict(Who who, String when, String then) {
    public enum Who { ENEMIES, EVERYONE, FRIENDS, ME }
}
