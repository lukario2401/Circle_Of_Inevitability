package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer;

/**
 * The Gallery (docs/pathways/observer/OBSERVER.md, "Paintings"): the Painter's folded canvases, carried instead of hung.
 *
 * Casting any Canvas wheel entry (Riot of Colours, Itching House, Golden Sun, Boat in a Storm, Self Portrait, Giant's
 * Fist) while aiming at one of your own hung canvases within FOLD_RANGE folds that canvas into your Gallery: free and
 * instant, and it keeps the power and time it had left. With a folded Painting of that kind in your Gallery, casting the
 * entry unfolds it where you aim: free and instant. The Gallery holds GALLERY_SIZE, is kept through relogging and is
 * burnt on death. Before Dimensional Shadow (2) another Observer's canvas can be folded away too.
 *
 * The folded Paintings are status/Scrolls kinds kept in a pouch of their own (POUCH).
 */
final class ObserverGallery {

    private ObserverGallery() {}

    /** How many folded Paintings the Gallery holds. */
    static final int GALLERY_SIZE = 3;
    /** A hung canvas this close to you (and aimed at) is folded instead of a new one painted. */
    static final double FOLD_RANGE = 4.0;
    /** The Scrolls pouch the folded Paintings are kept in. */
    static final String POUCH = "observer_gallery";
}
