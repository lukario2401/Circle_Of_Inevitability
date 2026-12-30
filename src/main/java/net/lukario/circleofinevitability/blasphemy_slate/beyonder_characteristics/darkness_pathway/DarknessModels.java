package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelShelf;

/**
 * The models of the new Darkness Pathway, made by tools/model_gen/darkness_pathway (docs/pathways/darkness_pathway/MODELS.md says what each one is).
 * Whatever is added to the generator is known here without touching Java. The ready-made displays are in the ...Fx classes beside this.
 */
public final class DarknessModels {

    public static final ModelShelf SHELF = ModelShelf.read("darkness_pathway");

    private DarknessModels() {}

    /** One of them, with its frames and its look: DarknessModels.of("black_star").lifetime(40).key(...). */
    public static ModelFx of(String name) {
        return SHELF.of(name);
    }
}
