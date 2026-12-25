package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Healing;
import org.jspecify.annotations.Nullable;

/**
 * Every WHEN of the Edicts, a line each: its deed (combat/Deeds, which also says exactly what counts as one), how it reads after
 * "whoever" and after "when I", and its tooltip. Icons: textures/gui/fate_spindle/when_<id>.png. See Edicts for adding one.
 */
final class EdictWhens {
    private EdictWhens() {}

    static void addAll() {
        add(Deeds.HEALS, "heals", "heal", "By food, a potion, a power, a friend. A body that mends by itself does not count.",
                (writer, who, other) -> !Healing.isNatural(who));                 // nobody can help that, and a law must be one that can be kept
        add(Deeds.ABILITY, "uses a power", "use a power", "An ability of any Pathway or Uniqueness; a creature's fireball, spell or fuse.", null);
        add(Deeds.JUMPS, "jumps", "jump", "A jump or a leap. Being thrown is not one.", null);
        add(Deeds.STRIKES, "strikes", "strike", "A blow, shot or power that lands on anybody.", null);
        add(Deeds.DRAWS, "draws a bow", "draw a bow", "A bow, a crossbow or a trident, as it is raised.", null);
        add(Deeds.STILL, "stands still", "stand still", "Three seconds on one spot, and every three seconds after.", null);
        add(Deeds.RUNS, "runs", "run", "A sprint, or a creature's run. Each one counts once.", null);
        add(Deeds.CONSUMES, "eats or drinks", "eat or drink", "Food or a potion, once it is swallowed.", null);
        add(Deeds.BLOCKS, "raises a shield", "raise a shield", "Once each time it goes up.", null);
    }

    private static void add(String deed, String they, String i, String tip, Edicts.@Nullable Counts counts) {
        Edicts.addWhen(new Edicts.When(deed, they, i, tip, FateSpindle.ID + "/when_" + deed, deed, counts));
    }
}
