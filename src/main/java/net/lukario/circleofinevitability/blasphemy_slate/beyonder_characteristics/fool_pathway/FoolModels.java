package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelShelf;

/**
 * The models of the new Fool Pathway, made by tools/model_gen/fool_pathway (docs/pathways/fool_pathway/MODELS.md says what each one is).
 * Whatever is added to the generator is known here without touching Java. The ready-made displays are in the ...Fx classes beside this.
 */
public final class FoolModels {

    public static final ModelShelf SHELF = ModelShelf.read("fool_pathway");

    private FoolModels() {}

    /** One of them, with its frames and its look: FoolModels.of("worm").lifetime(40).key(...). */
    public static ModelFx of(String name) {
        return SHELF.of(name);
    }
}
