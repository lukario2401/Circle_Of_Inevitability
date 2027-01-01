package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.client.gear.GearMesh;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.Heat;
import net.lukario.circleofinevitability.item.spirit_forge.Hilt;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeLook;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.lukario.circleofinevitability.particles.fx.LiveLooks;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * How the forged weapons look where there is no item to draw them: a thrown spear, the blade in the basin, the weapon on the altar. In a hand, in a slot
 * and on the ground they are plain item models (items/spirit_*.json). Client only.
 *
 * A weapon's own space: 16 units a block, (0, 0, 0) in the middle of the fist, +y to the tip, its flat sides +-z, its cutting edge -x.
 *
 *   public void draw(LiveLooks.Frame frame) {                                   // in a look given to LiveLooks.add
 *       SpiritForgeLooks.drawWeapon(frame, at, yaw, pitch, roll, 1, stack, light);        // its tip ahead
 *   }
 */
public final class SpiritForgeLooks {
    private SpiritForgeLooks() {}

    /** The layers every weapon has next to its body and the three hilts (Hilt's ids). */
    public static final String BODY = "body", ASLEEP = "asleep", AWAKE = "awake";

    /** A vein that is awake: how strongly its light lies over it, how much of that comes and goes, and how fast (radians a tick). */
    private static final float SHINE = .45f, BREATH = .2f, BREATH_SPEED = .11f;

    /** 0xRRGGBB, by the Sequence of the ingot. */
    public static int veinColour(int sequence) { return SpiritForgeLook.vein(sequence); }
    public static String model(WeaponType type) { return type.itemId(); }

    /** The file of one layer of a weapon, or of a station by its block id with no layer. */
    public static String meshFile(WeaponType type, String layer) { return "gear/spirit_forge/" + model(type) + "_" + layer + ".mesh.json"; }
    public static String meshFile(String station) { return "gear/spirit_forge/" + station + ".mesh.json"; }

    /** One layer, or null when its file is missing. */
    public static GearMesh mesh(WeaponType type, String layer) { return GearMesh.of(meshFile(type, layer)); }

    /** A whole weapon with its fist at 'at', its tip toward yaw and pitch, turned about its own length by roll, 'size' times as large (a held one: .85). */
    public static void drawWeapon(LiveLooks.Frame frame, Vec3 at, float yaw, float pitch, float roll, float size, ItemStack stack, int light) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null) return;
        Vec3 camera = frame.camera;
        drawWeapon(frame, ForgeMesh.place(at.x - camera.x, at.y - camera.y, at.z - camera.z, size).rotateY(rad(-yaw)).rotateX(rad(pitch + 90)).rotateY(rad(roll)),
                weapon.type(), weapon.sequence(), weapon.hilt(), weapon.awake(), light);
    }

    /** A whole weapon. place: from its own units to blocks from the camera (ForgeMesh.place). hilt null: none fitted yet. light: the game's packed light. */
    public static void drawWeapon(LiveLooks.Frame frame, Matrix4f place, WeaponType type, int sequence, Hilt hilt, boolean awake, int light) {
        int[] tints = tints(sequence);
        layer(frame, place, type, BODY, tints, light);
        if (hilt != null) layer(frame, place, type, hilt.id(), tints, light);
        layer(frame, place, type, awake ? AWAKE : ASLEEP, tints, light);
        GearMesh vein = awake ? mesh(type, AWAKE) : null;
        if (vein == null) return;
        float shine = SHINE - BREATH * (.5f + .5f * Mth.sin(time(frame) * BREATH_SPEED));
        ForgeMesh.draw(frame.glow(vein.texture()), vein, vein.pose(), place, light, tints, ForgeMesh.shade(0xFFFFFF, shine, 1));
    }

    /** The bare blade this hot (Heat), without hilt or vein. */
    public static void drawBlade(LiveLooks.Frame frame, Matrix4f place, WeaponType type, float heat, int light) {
        GearMesh body = mesh(type, BODY);
        if (body == null) return;
        int colour = ForgeMesh.solid(Heat.colour(heat));
        ForgeMesh.draw(frame.solid(body.texture()), body, body.pose(), place, LightCoordsUtil.lightCoordsWithEmission(light, Heat.light(heat)), null, colour);
        // the gray of the metal darkens the colour: light on top brings it back, the more the hotter it is
        ForgeMesh.draw(frame.glow(body.texture()), body, body.pose(), place, light, null, ForgeMesh.shade(Heat.colour(heat), Heat.light(heat) / 15f * .5f, 1));
    }

    private static void layer(LiveLooks.Frame frame, Matrix4f place, WeaponType type, String layer, int[] tints, int light) {
        GearMesh mesh = mesh(type, layer);
        if (mesh != null) ForgeMesh.draw(frame.solid(mesh.texture()), mesh, mesh.pose(), place, light, tints, 0xFFFFFFFF);
    }

    /** Vein, heart and metal of a Sequence, as ForgeMesh.draw takes them. */
    static int[] tints(int sequence) { return SpiritForgeLook.colours(sequence).stream().mapToInt(Integer::intValue).toArray(); }

    /** Ticks, going on smoothly between two of them. */
    static float time(LiveLooks.Frame frame) {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.getGameTime() % 72000 + frame.partialTick;
    }

    static float rad(float degrees) { return (float) Math.toRadians(degrees); }
}
