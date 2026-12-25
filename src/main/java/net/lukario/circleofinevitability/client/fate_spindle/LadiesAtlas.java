package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

/**
 * Where everything stands in textures/entity/fate_spindle/ladies.png, the one picture the three women, the small river, the edict
 * words and the Judge's blade are drawn with (so all of them together are only a few draw calls). Painted by
 * tools/model_gen/fate_spindle/ladies.py, which reads these numbers out of this file: change a place here and run it again.
 * Plain Java, no game classes.
 */
final class LadiesAtlas {

    static final String TEXTURE = "textures/entity/fate_spindle/ladies.png";
    static final int SIZE = 256;

    /** A rectangle of it, as texture spots 0..1. */
    record Cell(float u0, float v0, float u1, float v1) {
        float u(float t) { return u0 + (u1 - u0) * t; }

        float v(float t) { return v0 + (v1 - v0) * t; }
    }

    /** In pixels; half a hair inside, so that a neighbour never shows at the edge. */
    private static Cell cell(int x, int y, int wide, int high) {
        float in = .02f;
        return new Cell((x + in) / SIZE, (y + in) / SIZE, (x + wide - in) / SIZE, (y + high - in) / SIZE);
    }

    // cloth, from the neck to the hem, and once round her (its middle is the front)
    static final Cell GOWN = cell(0, 0, 128, 128);
    static final Cell SLEEVE = cell(128, 0, 64, 64);
    static final Cell HAIR_NIGHT = cell(192, 0, 64, 128);
    static final Cell MOON = cell(128, 64, 64, 64);
    static final Cell HAIR_RIVER = cell(0, 128, 64, 128);
    static final Cell FACE_WEAVER = cell(64, 128, 48, 48);
    static final Cell FACE_GATHERER = cell(112, 128, 48, 48);
    static final Cell SKIN = cell(160, 128, 16, 16);
    static final Cell SILVER = cell(176, 128, 16, 16);
    static final Cell BLACK = cell(192, 128, 16, 16);
    static final Cell NIGHT = cell(208, 128, 16, 16);
    static final Cell WHITE = cell(224, 128, 16, 16);
    static final Cell WIRE = cell(240, 128, 16, 16);
    static final Cell DROP = cell(160, 144, 16, 16);
    static final Cell GLINT = cell(176, 144, 16, 16);
    static final Cell VEIL = cell(192, 144, 64, 32);
    /** Joins with itself left to right: a thread of two twisted strands, and a soft one without a twist. */
    static final Cell STRAND = cell(64, 176, 32, 8);
    static final Cell SOFT = cell(96, 176, 32, 8);
    static final Cell WATER = cell(64, 192, 64, 64);
    static final Cell BLADE = cell(128, 176, 32, 80);
    static final Cell FRAY = cell(160, 176, 64, 80);

    private LadiesAtlas() {}

    /** One spot of a cell for a face of one colour. */
    static void sew(LiveMesh mesh, Cell cell) {
        mesh.sew(cell.u0, cell.v0, cell.u1, cell.v1);
    }

    static void disc(LiveMesh mesh, float x, float y, float z, float size, Cell cell, int argb) {
        mesh.disc(x, y, z, size, cell.u0, cell.v0, cell.u1, cell.v1, argb);
    }

    /** Light round something solid: this many blocks further from the viewer, as large to the eye. */
    static void behind(LiveMesh mesh, float x, float y, float z, float behind, float size, Cell cell, int argb) {
        mesh.disc(x, y, z, behind, size, size, cell.u0, cell.v0, cell.u1, cell.v1, argb);
    }
}
