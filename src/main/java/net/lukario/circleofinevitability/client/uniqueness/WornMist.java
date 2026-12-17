package net.lukario.circleofinevitability.client.uniqueness;

import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A ready-made WornLook aura: mist curling round the wearer. A slow ring of it at their feet turning round them,
 * wisps rising up the body and drifting off, and a short trail when they move. In your own first-person view there is
 * less of it and it keeps below your eyes, so it never blinds you. Client only.
 *
 *   WornLook.of(...).aura(WornMist.gray());                         // the Fool's gray fog
 *   WornLook.of(...).aura(WornMist.tinted(0xA03A0A50).density(.6f)); // a thinner violet haze
 *
 * Built on ParticleFx (the soft dark_mist blobs, tinted), so it looks like the mod's other mists.
 */
public final class WornMist implements WornLook.Aura {

    /** Particles a tick at density 1, seen by others / in your own first-person view. */
    public static final float PER_TICK = 3.2f, PER_TICK_OWN_VIEW = 1.1f;
    /** How wide the ring at the feet is (blocks from the wearer) and how fast it turns (blocks/tick along it). */
    public static final double RING_RADIUS = .55, RING_SPEED = .035;
    /** Share of the mist that rises up the body (the rest lies at the feet). */
    public static final float BODY_SHARE = .4f;
    /** Below this speed (blocks/tick) there is no trail; the trail follows at this share of their motion. */
    public static final double TRAIL_SPEED = .12, TRAIL_FOLLOW = .35;
    /** In your own first-person view the mist stays below this share of your height. */
    public static final double OWN_VIEW_HEIGHT = .45;

    /** The Fool's gray fog: pale, faintly blue gray. */
    public static final int GRAY = 0xB0B4B6BE;

    private final ParticleFx ground, wisp;
    private float density = 1;

    private WornMist(int argb) {
        int end = argb & 0x00FFFFFF;
        this.ground = ParticleFx.of("fx/dark_mist_0", "fx/dark_mist_1", "fx/dark_mist_2").color(argb).endColor(end)
                .size(.22f).endSize(.42f).sizeRandom(.35f).lifetime(26, 16).friction(.93f).gravity(-.002f)
                .randomRotation().spin(1.5f);
        int faint = (Math.max(0, ((argb >>> 24) & 0xFF) - 0x30) << 24) | end;
        this.wisp = ParticleFx.of("fx/dark_mist_0", "fx/dark_mist_1", "fx/wisp").color(faint).endColor(end)
                .size(.13f).endSize(.3f).sizeRandom(.4f).lifetime(18, 12).friction(.9f).gravity(-.01f)
                .randomRotation().spin(-2.5f);
    }

    /** The Fool's gray fog. */
    public static WornMist gray() {
        return new WornMist(GRAY);
    }

    /** Mist of this colour (ARGB: its alpha is how thick each puff starts). */
    public static WornMist tinted(int argb) {
        return new WornMist(argb);
    }

    /** More (above 1) or less (below 1) of it. */
    public WornMist density(float density) {
        this.density = Math.max(0, density);
        return this;
    }

    @Override
    public void tick(Player wearer, boolean ownView) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        RandomSource random = minecraft.level.getRandom();
        float wanted = (ownView ? PER_TICK_OWN_VIEW : PER_TICK) * density;
        int count = (int) wanted + (random.nextFloat() < wanted - (int) wanted ? 1 : 0);
        Vec3 motion = wearer == minecraft.player ? wearer.getDeltaMovement()
                : wearer.position().subtract(wearer.xo, wearer.yo, wearer.zo);
        double speed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        double height = wearer.getBbHeight() * (ownView ? OWN_VIEW_HEIGHT : 1);
        for (int i = 0; i < count; i++) {
            if (random.nextFloat() < BODY_SHARE) bodyWisp(minecraft, wearer, random, height, motion);
            else groundCurl(minecraft, wearer, random, motion, ownView);
        }
        // moving fast: a little of it left behind them
        if (speed > TRAIL_SPEED && !ownView && random.nextFloat() < Math.min(1, speed * 3 * density)) {
            minecraft.level.addParticle(ground.lifetime(14, 8), wearer.getX() - motion.x * 2, wearer.getY() + .1 + random.nextDouble() * .5,
                    wearer.getZ() - motion.z * 2, motion.x * .1, .005, motion.z * .1);
        }
    }

    /** A puff in the ring at their feet, moving round them (and carried along a little when they move). */
    private void groundCurl(Minecraft minecraft, Player wearer, RandomSource random, Vec3 motion, boolean ownView) {
        double angle = random.nextDouble() * Math.PI * 2;
        double r = RING_RADIUS * (.6 + random.nextDouble() * .7) * (ownView ? 1.3 : 1);
        double x = wearer.getX() + Math.cos(angle) * r, z = wearer.getZ() + Math.sin(angle) * r;
        double y = wearer.getY() + .05 + random.nextDouble() * .25;
        // along the ring (turning round them) and a little outward
        double vx = -Math.sin(angle) * RING_SPEED + Math.cos(angle) * .006 + motion.x * TRAIL_FOLLOW;
        double vz = Math.cos(angle) * RING_SPEED + Math.sin(angle) * .006 + motion.z * TRAIL_FOLLOW;
        minecraft.level.addParticle(ground, x, y, z, vx, .002 + random.nextDouble() * .004, vz);
    }

    /** A wisp somewhere on the body, rising and drifting away. */
    private void bodyWisp(Minecraft minecraft, Player wearer, RandomSource random, double height, Vec3 motion) {
        double width = wearer.getBbWidth() * .6;
        double x = wearer.getX() + (random.nextDouble() - .5) * width * 2;
        double z = wearer.getZ() + (random.nextDouble() - .5) * width * 2;
        double y = wearer.getY() + random.nextDouble() * height;
        double drift = .015;
        minecraft.level.addParticle(wisp, x, y, z,
                (x - wearer.getX()) * .03 + motion.x * TRAIL_FOLLOW + (random.nextDouble() - .5) * drift,
                .008 + random.nextDouble() * .01,
                (z - wearer.getZ()) * .03 + motion.z * TRAIL_FOLLOW + (random.nextDouble() - .5) * drift);
    }
}
