package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import org.jspecify.annotations.Nullable;

/**
 * One law: WHO + WHEN + THEN. 'when' and 'then' are ids known to Edicts (addWhen, addThen), so a law travels in a packet as it is:
 * key() is "everyone/jumps/lightning", and of(key) reads it back. Edicts.sentence(edict) says it in words.
 */
public record Edict(Who who, String when, String then) {

    /** Whom it binds. The words are what a page or a tooltip calls them. */
    public enum Who {
        /** The writer's foes (SpindleFoes.isFoe). */
        ENEMIES("my enemies", "Every monster and whoever fights you."),
        /** Foes, friends, whatever else can fight, and the writer. A third stronger. */
        EVERYONE("everyone", "Friend and foe, and you too. A third stronger, but breaking it yourself costs you dearly."),
        /** The writer's friends and all servants of theirs and of the writer. Never the writer. */
        FRIENDS("my friends", "Your friends, your servants and theirs. Not you."),
        /** The writer alone. Only what does no harm. */
        ME("me", "You alone. Only a blessing can be laid on yourself.");

        public final String words, tip;

        Who(String words, String tip) {
            this.words = words;
            this.tip = tip;
        }

        /** Its icon, under textures/gui/. */
        public String icon() { return FateSpindle.ID + "/who_" + id(); }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

        /** It holds for the writer too. */
        public boolean bindsWriter() { return this == EVERYONE || this == ME; }

        public static @Nullable Who of(String id) {
            for (Who who : values()) if (who.id().equals(id)) return who;
            return null;
        }
    }

    public String key() { return who.id() + "/" + when + "/" + then; }

    /** The law with this key, or null. Whether its halves exist is Edicts.whyNot's to say. */
    public static @Nullable Edict of(String key) {
        String[] parts = key.split("/", 3);
        Who who = parts.length == 3 ? Who.of(parts[0]) : null;
        return who == null ? null : new Edict(who, parts[1], parts[2]);
    }
}
