package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;

/**
 * Jurisdiction: from 'minLevel', nothing but the wielder and their own can teleport within 'radius' blocks of them, in
 * or out (ender pearls, chorus fruit, endermen, shulkers, abilities that use the teleport event). Commands still work.
 * The refusal itself lives in JusticiarCourt.onJusticiarTeleport, which asks every working JurisdictionBoon.
 */
public final class JurisdictionBoon implements UniquenessBoon {
    private final int minLevel;
    private final String levelName;
    private final double radius;

    public JurisdictionBoon(int minLevel, String levelName, double radius) {
        this.minLevel = minLevel;
        this.levelName = levelName;
        this.radius = radius;
    }

    public double radius() { return radius; }

    @Override
    public int minLevel() { return minLevel; }

    @Override
    public Component describe() {
        return Component.literal("Jurisdiction (from " + levelName + "): no one else can teleport within " + (int) radius
                + " blocks of you, in or out.");
    }
}
