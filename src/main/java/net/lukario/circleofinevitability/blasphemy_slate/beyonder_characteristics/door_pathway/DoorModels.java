package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelShelf;

/**
 * The models of the Door Pathway, made by tools/model_gen/door_pathway (docs/pathways/door_pathway/MODELS.md says what each one is).
 * Whatever is added to the generator is known here without touching Java. The ready-made displays are in the ...Fx classes beside this.
 */
public final class DoorModels {

    public static final ModelShelf SHELF = ModelShelf.read("door_pathway");

    private DoorModels() {}

    /** One of them, with its frames and its look: DoorModels.of("star_key").lifetime(40).key(...). */
    public static ModelFx of(String name) {
        return SHELF.of(name);
    }
}
