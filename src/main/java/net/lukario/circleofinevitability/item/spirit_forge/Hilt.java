package net.lukario.circleofinevitability.item.spirit_forge;

/** The wrap of a weapon's hilt. Only a look for now. A new one: a line here and a wrap in the models (part 2). */
public enum Hilt {
    LEATHER("leather"), BONE("bone"), BLAZE("blaze");

    private final String id;
    Hilt(String id) { this.id = id; }
    public String id() { return id; }
    public static Hilt byId(String id) {
        for (Hilt hilt : values()) if (hilt.id.equals(id)) return hilt;
        return LEATHER;
    }
}
