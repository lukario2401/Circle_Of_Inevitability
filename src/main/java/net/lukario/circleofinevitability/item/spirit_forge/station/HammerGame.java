package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;

import java.util.Arrays;

/**
 * The metal on the anvil: a grid of thicknesses, row after row, and the outline it should become. A strike pushes metal from the struck
 * cell into the cells beside it; none is ever lost. Plain numbers.
 */
public final class HammerGame {

    private static final int[] DX = {1, -1, 0, 0}, DY = {0, 0, 1, -1};

    private HammerGame() {}

    public static int total(int[] cells) { return Arrays.stream(cells).sum(); }

    /** How far the metal is from the outline: 0 when it matches. */
    public static int error(int[] cells, int[] wanted) {
        int error = 0;
        for (int i = 0; i < wanted.length; i++) error += Math.abs(cells[i] - wanted[i]);
        return error;
    }

    /** 1: it matches; 0: no better than the bar it was. */
    public static float score(int[] cells, int[] wanted, int columns) {
        int start = error(start(wanted, columns), wanted);
        return start == 0 ? 1 : ForgeTuning.clamp(1 - error(cells, wanted) / (float) start);
    }

    /** The bar it starts as: as much metal as the outline holds, three or four thick, under the middle of the weapon. */
    public static int[] start(int[] wanted, int columns) {
        int rows = wanted.length / columns, total = total(wanted);
        int[] cells = new int[wanted.length];
        if (total == 0) return cells;
        int thick = Math.max(ForgeTuning.BAR_THICK, (total + wanted.length - 1) / wanted.length);
        int area = (total + thick - 1) / thick;
        int high = Math.min(rows, Math.max(1, Math.round((float) Math.sqrt(area / 2.5f))));
        if ((area + high - 1) / high > columns) high = Math.min(rows, (area + columns - 1) / columns);
        int wide = (area + high - 1) / high;
        float middleX = 0, middleY = 0;
        for (int i = 0; i < wanted.length; i++) { middleX += wanted[i] * (i % columns); middleY += wanted[i] * (i / columns); }
        int left = Math.min(columns - wide, Math.max(0, Math.round(middleX / total - (wide - 1) / 2f)));
        int top = Math.min(rows - high, Math.max(0, Math.round(middleY / total - (high - 1) / 2f)));
        // as even as it goes, and what does not divide is thicker from the middle outwards
        int[] order = new int[area];
        for (int i = 0; i < area; i++) order[i] = (top + i % high) * columns + left + i / high;
        for (int i = 0; i < area; i++) cells[order[i]] = total / area;
        int rest = total % area, from = (area - rest) / 2;
        for (int i = 0; i < rest; i++) cells[order[from + i]]++;
        return cells;
    }

    /**
     * One strike: the cell gives up to 'most' units, one after the other, but while it is thicker than the outline never more than what is too
     * much there; a cell hit by mistake gives all the same and keeps only one unit (none where the outline wants none). Each unit goes to the
     * cell beside it that lacks metal most, then to the thinnest. Where none lacks any, hot metal runs on toward the nearest cell that does,
     * 'runs' cells at most. So whoever strikes what is too thick always gets closer.
     * @return how many units moved
     */
    public static int strike(int[] cells, int[] wanted, int columns, int cell, int most, int runs) {
        if (cell < 0 || cell >= cells.length) return 0;
        int keeps = cells[cell] > wanted[cell] ? wanted[cell] : Math.min(wanted[cell], 1), moved = 0;
        while (moved < most && cells[cell] > keeps) {
            int at = cell;
            for (int step = 0; step < runs; step++) {
                int to = flowsTo(cells, wanted, columns, at, cell);
                if (to < 0) break;
                boolean lacked = cells[to] < wanted[to];
                cells[at]--;
                cells[to]++;
                at = to;
                if (lacked) break;
            }
            if (at == cell) break;
            moved++;
        }
        return moved;
    }

    /** Where a unit goes from 'at'; never back onto the cell that was struck. */
    private static int flowsTo(int[] cells, int[] wanted, int columns, int at, int struck) {
        int best = -1, rows = cells.length / columns;
        long bestRank = Long.MAX_VALUE;
        for (int side = 0; side < 4; side++) {
            int x = at % columns + DX[side], y = at / columns + DY[side];
            if (x < 0 || y < 0 || x >= columns || y >= rows) continue;
            int to = y * columns + x, lacks = wanted[to] - cells[to];
            if (to == struck) continue;
            long rank = lacks > 0 ? (100 - lacks) * 100L + cells[to] : 100_000L + toLack(cells, wanted, columns, to, struck) * 1000L + cells[to] * 10L + side;
            if (rank < bestRank) { bestRank = rank; best = to; }
        }
        return best;
    }

    /** Steps from a cell to the nearest one that lacks metal (other than 'not'). */
    private static int toLack(int[] cells, int[] wanted, int columns, int from, int not) {
        int nearest = 99;
        for (int i = 0; i < cells.length; i++) {
            if (i == not || cells[i] >= wanted[i]) continue;
            nearest = Math.min(nearest, Math.abs(i % columns - from % columns) + Math.abs(i / columns - from / columns));
        }
        return nearest;
    }

    /** How many strikes a good smith needs at white heat: found by always striking where it helps most. */
    public static int par(int[] wanted, int columns) {
        int[] cells = start(wanted, columns);
        int strikes = 0;
        while (error(cells, wanted) > 0 && strikes < 400) {
            int best = best(cells, wanted, columns, ForgeTuning.WHITE_MOVES, ForgeTuning.WHITE_RUNS);
            if (best < 0) break;
            strike(cells, wanted, columns, best, ForgeTuning.WHITE_MOVES, ForgeTuning.WHITE_RUNS);
            strikes++;
        }
        return strikes;
    }

    /** The cell to strike now, or -1 when none helps. */
    public static int best(int[] cells, int[] wanted, int columns, int most, int runs) {
        int best = -1;
        double least = effort(cells, wanted, columns);
        for (int cell = 0; cell < cells.length; cell++) {
            if (cells[cell] == 0) continue;
            int[] after = cells.clone();
            if (strike(after, wanted, columns, cell, most, runs) == 0) continue;
            double effort = effort(after, wanted, columns);
            if (effort < least - 1e-6) { least = effort; best = cell; }
        }
        return best;
    }

    /** How far all metal that is too much has still to go to where it is lacking: each unit in turn to the nearest free place. */
    private static double effort(int[] cells, int[] wanted, int columns) {
        int[] off = new int[cells.length];
        int many = 0;
        for (int i = 0; i < off.length; i++) { off[i] = cells[i] - wanted[i]; many += Math.max(0, off[i]); }
        double effort = 0;
        for (int distance = 1; many > 0 && distance < 64; distance++)
            for (int i = 0; i < off.length && many > 0; i++) {
                if (off[i] >= 0) continue;
                for (int j = 0; j < off.length && off[i] < 0; j++) {
                    if (off[j] <= 0 || Math.abs(i % columns - j % columns) + Math.abs(i / columns - j / columns) != distance) continue;
                    int moves = Math.min(off[j], -off[i]);
                    off[j] -= moves;
                    off[i] += moves;
                    many -= moves;
                    effort += moves * distance;
                }
            }
        return effort;
    }

    /** Strikes in all. help: of the smith's pathway (SmithHelp), 0 for none. */
    public static int allowed(int par, int sequence, float help) {
        return (int) Math.ceil(par * ForgeTuning.at(sequence, ForgeTuning.SLACK_WEAK, ForgeTuning.SLACK_STRONG) * SmithHelp.strikes(help));
    }
    /** What strikes on cold metal take off the score: the one that would have cracked it, and each after that. */
    public static float coldCosts(int coldStrikes) { return ForgeTuning.COLD_COSTS * Math.max(0, coldStrikes - ForgeTuning.COLD_STRIKES + 1); }
    /** How many units a strike moves at this glow; 0: it is too cold. */
    public static int moves(Glow glow) { return glow == Glow.DARK ? 0 : glow == Glow.RED ? ForgeTuning.RED_MOVES : ForgeTuning.WHITE_MOVES; }
    /** How many cells far a unit runs when nothing beside it lacks metal. */
    public static int runs(Glow glow) { return glow == Glow.DARK ? 0 : glow == Glow.RED ? ForgeTuning.RED_RUNS : ForgeTuning.WHITE_RUNS; }
}
