package net.lukario.circleofinevitability.item.artifacts.death;

/** What the Death servant is busy with right now; it picks again twice a second (DeathServant.chooseMode). */
public enum ServantMode {
    /** Nothing to fight: it hovers at its owner's shoulder. */
    FOLLOW,
    /** Flies in and cuts with its scythe. */
    STRIKE,
    /** Keeps its distance and shoots soul bolts (a far, flying or dangerous target, or it is badly hurt). */
    VOLLEY,
    /** Something is coming for its owner: it hangs between them and takes the blows. */
    GUARD
}
