package net.lukario.circleofinevitability.item.spirit_forge.swing;

/**
 * How one weapon's attacks look: the slash itself, what goes on around the one who swings, and where the blow lands. One small class for
 * each weapon, and a line for it in SwingLooks. Nothing here moves or hurts anybody. Everything is drawn with the Pen, which knows who swings,
 * the colours, when the blow lands and how much may be drawn.
 *
 * 'step' is the step of the chain, from 0. Each should differ, and the chain should build up to the last (pen.build, pen.last).
 */
public interface SwingLook {

    /** The click: 'pen.in' ticks are left until the blow lands. For what gathers before it. */
    default void gathers(Pen pen, int step) {}

    /** The stroke. Called at most 2 ticks before the blow, pen.in ticks: pen.cut and pen.thrust are timed so that the blade is in front then. */
    void strokes(Pen pen, int step);

    /** Around the body and feet, at the same moment as the stroke. Keep it below the waist, behind or beside: the one who swings looks over it. */
    void around(Pen pen, int step);

    /** Where the blow lands. */
    void lands(Pen pen, int step, Hit hit);
}
