package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Every ability the Death servant can choose from. Filled once, at common setup. */
public final class ServantAbilities {
    private static final List<ServantAbility> ALL = new ArrayList<>();

    private ServantAbilities() {}

    /** Adds one. A second ability with an id already taken is ignored (and logged). */
    public static synchronized void register(ServantAbility ability) {
        for (ServantAbility known : ALL)
            if (known.id().equals(ability.id())) {
                CircleOfInevitability.LOGGER.warn("Death servant ability {} registered twice; keeping the first", ability.id());
                return;
            }
        ALL.add(ability);
    }

    public static List<ServantAbility> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static ServantAbility byId(String id) {
        for (ServantAbility ability : ALL) if (ability.id().equals(id)) return ability;
        return null;
    }
}
