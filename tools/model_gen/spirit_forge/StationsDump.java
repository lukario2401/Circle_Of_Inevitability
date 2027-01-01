package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;

/**
 * Runs the game's own classes for what is drawn at the Spirit Forge's stations and writes out the faces they make, for
 * stations_preview.py (which says how to build it). Standard input, a line each: "at x y z light day" (where the camera stands in the
 * station's block, the game's packed light there, how light the world is), then the name of a shape (gauge, crucible, anvil, basin, altar) with
 * the fields of its In as name=value: numbers, true or false, lists with commas, a blade as rows with slashes. "draw" writes the three
 * meshes (solid, soft, glow): for each the number of faces, then for each corner x y z u v nx ny nz (floats), its colour and its light.
 */
public final class StationsDump {

    public static void main(String[] args) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        LiveMesh[] meshes = {new LiveMesh(), new LiveMesh(), new LiveMesh()};
        ForgePen pen = null;
        double x = 0, y = 0, z = 0;
        for (String line; (line = in.readLine()) != null; ) {
            String[] word = line.strip().split(" +");
            switch (word[0]) {
                case "" -> {}
                case "at" -> {
                    for (LiveMesh mesh : meshes) mesh.clear();
                    x = Double.parseDouble(word[1]);
                    y = Double.parseDouble(word[2]);
                    z = Double.parseDouble(word[3]);
                    for (LiveMesh mesh : meshes) mesh.move(-x, -y, -z);
                    pen = new ForgePen(meshes[0], meshes[1], meshes[2], Integer.parseInt(word[4]), Float.parseFloat(word[5]));
                }
                case "gauge" -> GaugeShape.draw(pen, read(new GaugeShape.In(), word, x, y, z));
                case "crucible" -> CrucibleShape.draw(pen, read(new CrucibleShape.In(), word, x, y, z));
                case "anvil" -> {
                    AnvilShape.In anvil = read(new AnvilShape.In(), word, x, y, z);
                    if (anvil.shown.length == 0) {
                        anvil.shown = new float[anvil.cells.length];
                        for (int i = 0; i < anvil.shown.length; i++) anvil.shown[i] = anvil.cells[i];
                    }
                    AnvilShape.draw(pen, anvil);
                }
                case "basin" -> BasinShape.draw(pen, read(new BasinShape.In(), word, x, y, z));
                case "altar" -> AltarShape.draw(pen, read(new AltarShape.In(), word, x, y, z));
                case "draw" -> write(meshes);
                default -> throw new IllegalArgumentException(line);
            }
        }
    }

    private static <T> T read(T in, String[] word, double x, double y, double z) throws ReflectiveOperationException {
        for (int i = 1; i < word.length; i++) {
            String[] pair = word[i].split("=", 2);
            set(in, pair[0], pair[1]);
        }
        try {
            set(in, "eyeX", "" + x);
            set(in, "eyeY", "" + y);
            set(in, "eyeZ", "" + z);
        } catch (NoSuchFieldException e) {
            // this one does not ask
        }
        return in;
    }

    private static void set(Object in, String name, String value) throws ReflectiveOperationException {
        Field field = in.getClass().getField(name);
        Class<?> type = field.getType();
        if (type == float.class) field.setFloat(in, Float.parseFloat(value));
        else if (type == int.class) field.setInt(in, Integer.decode(value));
        else if (type == boolean.class) field.setBoolean(in, Boolean.parseBoolean(value));
        else if (type == Blade.class) {
            String[] rows = value.split("/");
            int columns = rows[0].length();
            field.set(in, Blade.of(columns, rows.length, i -> rows[i / columns].charAt(i % columns) == '.' ? 0 : rows[i / columns].charAt(i % columns) - '0'));
        } else {
            String[] parts = value.split(",");
            Object list = field.get(in);
            boolean whole = type == int[].class;
            if (!java.lang.reflect.Modifier.isFinal(field.getModifiers())) field.set(in, list = whole ? new int[parts.length] : new float[parts.length]);
            for (int i = 0; i < parts.length; i++) {
                if (whole) ((int[]) list)[i] = Integer.parseInt(parts[i]);
                else ((float[]) list)[i] = Float.parseFloat(parts[i]);
            }
        }
    }

    private static void write(LiveMesh[] meshes) throws IOException {
        DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(System.out));
        for (LiveMesh mesh : meshes) {
            out.writeInt(mesh.faces());
            mesh.write((x, y, z, u, v, nx, ny, nz, argb, light) -> {
                try {
                    for (float f : new float[]{x, y, z, u, v, nx, ny, nz}) out.writeFloat(f);
                    out.writeInt(argb);
                    out.writeInt(light);
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
        }
        out.flush();
    }
}
