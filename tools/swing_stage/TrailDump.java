package stage;

import net.lukario.circleofinevitability.item.spirit_forge.ChainTrails;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.StringJoiner;

/**
 * Says which trails a step of a chain sends: for swing_stage.py, which compiles this with the real ChainTrails, SlashFx and ParticleShapes and
 * lets the stand-in level (tools/fx_stage/stand_ins.txt) hand over what it was sent.
 * In: "type;step;sequence;awake;ticks to the impact;left handed;trail or impact;temper or -". Out: one line of JSON, the slashes and the particles.
 * The player stands at 0, 0, 0 and looks to +z (yaw 0).
 */
public final class TrailDump {
    private TrailDump() {}

    static StringJoiner slashes, particles;
    /** How many ticks after the step began what is being sent is sent (the stand-in of Later). */
    public static int later;

    static String nums(double... values) {
        StringJoiner row = new StringJoiner(",", "[", "]");
        for (double v : values) row.add(String.format(Locale.ROOT, "%.4f", v));
        return row.toString();
    }

    /** Called by the stand-in level. */
    static void sent(Object what, Vec3 at, Vec3 speed) {
        if (what instanceof ParticleFx p) {
            StringJoiner names = new StringJoiner("\",\"", "[\"", "\"]");
            p.textures().forEach(t -> names.add(t.getPath()));
            particles.add("{\"at\":" + nums(at.x, at.y, at.z) + ",\"speed\":" + nums(speed.x, speed.y, speed.z) + ",\"textures\":" + names + ",\"color\":" + Integer.toUnsignedString(p.startColor())
                    + ",\"end\":" + Integer.toUnsignedString(p.finalColor()) + ",\"size\":" + p.startSize() + ",\"endSize\":" + p.finalSize() + ",\"sizeRandom\":" + p.sizeRandomness()
                    + ",\"life\":" + p.lifetimeTicks() + ",\"lifeRandom\":" + p.lifetimeRandomTicks() + ",\"gravity\":" + p.gravityStrength() + ",\"friction\":" + p.frictionFactor()
                    + ",\"glow\":" + p.glows() + ",\"spin\":" + p.spinDegrees() + ",\"turned\":" + p.hasRandomRotation() + ",\"delay\":" + later + "}");
            return;
        }
        if (!(what instanceof SlashFx s)) return;
        Vec3[] a = s.axes();
        slashes.add("{\"at\":" + nums(at.x, at.y, at.z) + ",\"f\":" + nums(a[0].x, a[0].y, a[0].z) + ",\"r\":" + nums(a[1].x, a[1].y, a[1].z)
                + ",\"u\":" + nums(a[2].x, a[2].y, a[2].z) + ",\"texture\":\"" + s.texture().getPath() + "\",\"color\":" + Integer.toUnsignedString(s.glowColor())
                + ",\"tail\":" + Integer.toUnsignedString(s.tailGlowColor()) + ",\"head\":" + Integer.toUnsignedString(s.headGlowColor())
                + ",\"core\":" + Integer.toUnsignedString(s.coreColor()) + ",\"add\":" + s.isAdditive() + ",\"flat\":" + s.isFlat()
                + ",\"line\":" + (s.shape() == SlashFx.Shape.LINE) + ",\"radius\":" + s.radiusBlocks() + ",\"end\":" + s.endRadiusBlocks()
                + ",\"arc\":" + s.arcDegrees() + ",\"width\":" + s.widthBlocks() + ",\"taper\":\"" + s.taperStyle() + "\",\"life\":" + s.lifetimeTicks()
                + ",\"sweep\":" + s.sweepTicks() + ",\"delay\":" + (later + s.delayTicks()) + ",\"spin\":" + s.spinDegrees() + ",\"center\":" + s.growsFromCenter()
                + ",\"layers\":" + s.layerCount() + ",\"spread\":" + s.spreadBlocks() + "}");
    }

    public static void main(String[] args) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line = in.readLine()) != null; ) {
            String[] part = line.split(";");
            boolean left = part[5].equals("true");
            ServerLevel level = new ServerLevel();
            ServerPlayer player = new ServerPlayer() {
                @Override public HumanoidArm getMainArm() { return left ? HumanoidArm.LEFT : HumanoidArm.RIGHT; }
            };
            player.lvl = level;
            level.players.add(player);
            WeaponType type = WeaponType.byId(part[0]);
            ForgedWeapon weapon = new ForgedWeapon(type, Integer.parseInt(part[2]), part[7].equals("-") ? java.util.Optional.empty() : java.util.Optional.of(new ForgedWeapon.Temper(part[7], 5)), Boolean.parseBoolean(part[3]));
            slashes = new StringJoiner(",", "[", "]");
            particles = new StringJoiner(",", "[", "]");
            later = 0;
            if (part[6].equals("impact")) {
                LivingEntity target = new LivingEntity();
                target.lvl = level;
                target.pos = new Vec3(0, 0, type.reach() * .72);
                later = Integer.parseInt(part[4]);
                ChainTrails.impact(level, player, target, type, Integer.parseInt(part[1]), weapon, weapon.awake());
            } else {
                ChainTrails.play(level, player, type, Integer.parseInt(part[1]), weapon, weapon.awake(), Integer.parseInt(part[4]));
            }
            System.out.println("{\"slashes\":" + slashes + ",\"particles\":" + particles + "}");
        }
    }
}
