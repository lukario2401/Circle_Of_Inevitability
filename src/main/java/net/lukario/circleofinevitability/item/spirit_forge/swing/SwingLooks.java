package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;

import java.util.EnumMap;
import java.util.Map;

/** The look of each weapon's attacks, one line each. A new weapon: a class like these and a line here (docs/SPIRIT_FORGE.md, "Swing effects"). */
public final class SwingLooks {
    private SwingLooks() {}

    private static final Map<WeaponType, SwingLook> LOOKS = new EnumMap<>(Map.of(
            WeaponType.DAGGER, new DaggerLook(),     // claws in the dark: ragged scratches, shreds of shadow, skidding feet
            WeaponType.SWORD,  new SwordLook(),      // a knight's light: clean crescents, a circle of signs under the feet that each cut completes
            WeaponType.RAPIER, new RapierLook(),     // stars: needles of light, each leaves a star, the last one joins them
            WeaponType.KATANA, new KatanaLook(),     // ink and water: brush strokes, petals, ripples round the feet
            WeaponType.SCYTHE, new ScytheLook(),     // the grave: torn shrouds, souls, mist along the ground
            WeaponType.SPEAR,  new SpearLook(),      // a gale: a screw of wind round the shaft, dust from under the feet
            WeaponType.SHURIKEN, new ShurikenLook()));   // a flick off the hand and a small cross where it bites

    public static SwingLook of(WeaponType type) { return LOOKS.get(type); }
}
