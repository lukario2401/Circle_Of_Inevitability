package net.lukario.circleofinevitability.item.spirit_forge;

import org.jspecify.annotations.Nullable;

/**
 * The spirit weapons, one line each. The sword is the baseline: 'damage' is a share of it, asleep and awake.
 * A new weapon: a line here, then its outline (ForgeStations), chain (AttackChains), move (SignatureMoves), model
 * (client/spirit_forge/SpiritForgeLooks) and blueprint (Blueprints). Its item id is "spirit_" + id.
 */
public enum WeaponType {
    //      id         damage  hits/s  nearest reach  reach   walking speed while held
    DAGGER("dagger",   .60f,   2.8f,   0f,            2f,     .10f),
    SWORD("sword",     1.00f,  1.6f,   0f,            3f,     0f),
    RAPIER("rapier",   .75f,   2.2f,   0f,            3.5f,   0f),
    KATANA("katana",   1.10f,  1.4f,   0f,            3f,     0f),
    SCYTHE("scythe",   1.25f,  .9f,    0f,            3.5f,   -.05f),
    SPEAR("spear",     .85f,   1.1f,   2f,            4.5f,   0f),
    SHURIKEN("shuriken", .55f, 2.4f, 0, 3f, 0);

    private final String id;
    private final float damage, hitsPerSecond, minReach, reach, walking;

    WeaponType(String id, float damage, float hitsPerSecond, float minReach, float reach, float walking) {
        this.id = id; this.damage = damage; this.hitsPerSecond = hitsPerSecond;
        this.minReach = minReach; this.reach = reach; this.walking = walking;
    }

    public String id() { return id; }
    public String itemId() { return "spirit_" + id; }
    public float damage() { return damage; }
    public float hitsPerSecond() { return hitsPerSecond; }
    public float minReach() { return minReach; }
    public float reach() { return reach; }
    /** How much faster (or slower) its holder walks: .10 is 10% faster. */
    public float walking() { return walking; }
    /** Faster weapons pay less for a hit, so a full bar lasts about as long with any of them. */
    public float costShare() { return SWORD.hitsPerSecond / hitsPerSecond; }

    public static @Nullable WeaponType byId(String id) {
        for (WeaponType type : values()) if (type.id.equals(id)) return type;
        return null;
    }
}
