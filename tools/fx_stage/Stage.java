package stage;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** What a client would be showing: everything the stand-ins of stubs.py were handed is kept here, grows old, and can be written down (snapshot). */
public class Stage {
    static class Model { ModelFx fx; Vec3 at; long born; }
    static class Slash { SlashFx fx; Vec3 at; long born; boolean own; }
    static class Bit { ParticleFx fx; Vec3 at, speed; long born; int life; float size, turn; boolean own; }

    public static final List<LivingEntity> foes = new ArrayList<>();
    public static final Map<Integer, Entity> bodies = new HashMap<>();
    public static final List<Model> models = new ArrayList<>();
    public static final List<Slash> slashes = new ArrayList<>();
    public static final List<Bit> bits = new ArrayList<>();
    /** "tick:what", in the order they came. */
    public static final List<String> sounds = new ArrayList<>(), calls = new ArrayList<>(), screens = new ArrayList<>();
    /** Per tick: how many particles stand large before the bearer's eyes. */
    public static final Map<String, Integer> inEyes = new TreeMap<>();
    public static int errors, allModels, allSlashes, allBits, mostModels, mostParticles, mostKeys;
    public static ServerPlayer you;
    static int tickModels, tickParticles;
    static long tick;
    static final Random random = new Random(3);

    static void clear() {
        models.clear(); slashes.clear(); bits.clear(); sounds.clear(); calls.clear(); screens.clear(); inEyes.clear();
        allModels = allSlashes = allBits = mostModels = mostParticles = mostKeys = 0;
    }

    static boolean gone(int id) {
        Entity one = bodies.get(id);
        return one == null || !one.isAlive();
    }

    /** A new tick: what is over goes, and the particles fly on. */
    static void step(long now) {
        tick = now;
        tickModels = tickParticles = 0;
        models.removeIf(x -> now - x.born >= x.fx.delayTicks() + x.fx.lifetimeTicks() || x.fx.followsEntity() && gone(x.fx.followId()));
        slashes.removeIf(x -> now - x.born >= x.fx.delayTicks() + x.fx.lifetimeTicks());
        bits.removeIf(b -> now - b.born >= b.life);
        for (Bit b : bits) {
            b.speed = b.speed.add(0, -0.04 * b.fx.gravityStrength(), 0);
            b.at = b.at.add(b.speed);
            b.speed = b.speed.scale(b.fx.frictionFactor());
            b.turn += b.fx.spinDegrees();
        }
    }

    // ---------- what the stand-ins call

    public static void particle(ServerLevel sl, ServerPlayer viewer, ParticleOptions what, Vec3 at, Vec3 speed) {
        if (what instanceof ModelFx m) {
            if (m.isClear()) {
                models.removeIf(x -> m.followsEntity() ? x.fx.followId() == m.followId() && (m.tagName().isEmpty() || m.tagName().equals(x.fx.tagName())) : !x.fx.followsEntity() && m.tagName().equals(x.fx.tagName()));
                return;
            }
            if (m.isMove()) {                                                                     // (the client glides there during the next tick)
                for (Model x : models)
                    if (!x.fx.followsEntity() && m.tagName().equals(x.fx.tagName())) { x.at = at; x.fx = x.fx.rotation(m.yaw(), m.pitch(), m.roll()); }
                return;
            }
            if (m.keys().size() > 64) throw new IllegalStateException(m.model() + " has " + m.keys().size() + " keys (64 is the most)");
            mostKeys = Math.max(mostKeys, m.keys().size());
            Model x = new Model();
            x.fx = m; x.at = at; x.born = sl.getGameTime();
            models.add(x);
            allModels++; tickModels++;
        } else if (what instanceof SlashFx s) {
            Slash x = new Slash();
            x.fx = s; x.at = at; x.born = sl.getGameTime(); x.own = viewer != null;
            slashes.add(x);
            allSlashes++; tickParticles++;
        } else if (what instanceof ParticleFx f) {
            Bit b = new Bit();
            b.fx = f; b.at = at; b.speed = speed; b.born = sl.getGameTime(); b.own = viewer != null;
            b.life = f.lifetimeTicks() + random.nextInt(f.lifetimeRandomTicks() + 1);
            b.size = 1 + (random.nextFloat() * 2 - 1) * f.sizeRandomness();
            b.turn = f.hasRandomRotation() ? random.nextFloat() * 360 : 0;
            bits.add(b);
            allBits++; tickParticles++;
        }
        mostModels = Math.max(mostModels, tickModels);
        mostParticles = Math.max(mostParticles, tickParticles);
    }

    public static void sound(ServerLevel sl, String name) {
        sounds.add(sl.getGameTime() + ":" + name);
    }

    public static void packet(ServerPlayer to, Object packet) {
        long now = to.level().getGameTime();
        if (packet instanceof ClientboundSoundPacket s) sounds.add(now + ":" + s.sound().name() + "(own)");
        else if (packet instanceof ClientboundSoundEntityPacket s) sounds.add(now + ":" + s.sound().name() + "(goes with them)");
        else if (packet instanceof ClientboundStopSoundPacket s) sounds.add(now + ":stop " + s.name().getPath());
    }

    public static void screen(Player player, String name, String picture, int ticks) {
        screens.add(player.level().getGameTime() + ":" + name + "=" + picture + ":" + ticks);
    }

    /** A look that stays on the client's side is only named. */
    public static void call(String what) {
        calls.add(tick + ":" + what);
    }

    /** Particles that stand large before the bearer's own eyes: they have to see where they are going. */
    static void beforeTheirEyes(long from) {
        Vec3 eye = you.getEyePosition(), look = you.getLookAngle();
        int many = 0;
        for (Bit b : bits) {
            Vec3 way = b.at.subtract(eye);
            double far = way.length();
            if (far > 0.05 && way.dot(look) / far > 0.5 && b.fx.startSize() * b.size / far > 0.2) many++;
        }
        if (many > 0) inEyes.put(String.format("%4d", tick - from), many);
    }

    // ---------- written down for draw.py

    private static String at(Vec3 v) {
        return String.format(Locale.ROOT, "[%.4f,%.4f,%.4f]", v.x, v.y, v.z);
    }

    private static String write(String form, Object... what) {
        return String.format(Locale.ROOT, form.replace('\'', '"'), what);
    }

    static String snapshot(long now) {
        List<String> m = new ArrayList<>(), s = new ArrayList<>(), b = new ArrayList<>(), e = new ArrayList<>(), pictures = new ArrayList<>();
        for (Model x : models) {
            float age = now - x.born - x.fx.delayTicks();
            if (age < 0) continue;
            ModelFx fx = x.fx;
            ModelFx.Pose p = fx.poseAt(age);
            Entity on = fx.followsEntity() ? bodies.get(fx.followId()) : null;
            Vec3 place = on == null ? x.at : fx.turnsWithHead() ? on.position().add(0, on.getBbHeight() + fx.followOffset().y, 0) : on.position().add(fx.followOffset());
            float turn = on == null || !fx.turnsWithEntity() ? 0 : fx.turnsWithHead() ? on.getYRot() : ((LivingEntity) on).yBodyRot;
            m.add(write("{'name':'%s','at':%s,'yaw':%.2f,'pitch':%.2f,'roll':%.2f,'scale':[%.4f,%.4f,%.4f],'pivot':[%.3f,%.3f,%.3f],'color':%d,'lit':%b,'glow':%b,'frames':%d,'smooth':%b,",
                    fx.model(), at(place), fx.yaw(), fx.pitch(), fx.roll(), fx.scaleX(), fx.scaleY(), fx.scaleZ(), fx.pivotX(), fx.pivotY(), fx.pivotZ(), fx.tintColor(), fx.isUnshaded(), fx.glows(), fx.frameCount(), fx.isSmooth())
                    + write("'turn':%.2f,'turns':%b,'head':%b,'nod':%.2f,'wearer':%d,'on':%d,'spin':%.2f,'alpha':%.3f,", turn, fx.turnsWithEntity(), fx.turnsWithHead(), fx.turnsWithHead() && on != null ? on.getXRot() : 0f,
                    fx.isFirstPersonOnly() ? 2 : fx.isUnseenByWearer() ? 1 : 0, fx.followId(), fx.spinDegrees() * age, fx.fadeAt(age))
                    + write("'aura':%d,'aura_size':%.3f,'aura_layers':%d,", fx.auraColor(), fx.auraBlocks(), fx.auraLayerCount())
                    + write("'pose':{'forward':%.4f,'up':%.4f,'right':%.4f,'yaw':%.2f,'pitch':%.2f,'roll':%.2f,'spin':%.2f,'scale':%.4f,'alpha':%.3f},'frame':%.3f}",
                    p.forward(), p.up(), p.right(), p.yaw(), p.pitch(), p.roll(), p.spin(), p.scale(), p.alpha(), p.frame()));
        }
        for (Slash x : slashes) {
            float age = now - x.born - x.fx.delayTicks();
            if (age < 0) continue;
            SlashFx fx = x.fx;
            Vec3[] axes = fx.axes();
            s.add(write("{'at':%s,'f':%s,'r':%s,'u':%s,'line':%b,'radius':%.4f,'end':%.4f,'arc':%.2f,'width':%.4f,'taper':'%s','life':%d,'sweep':%d,'t':%.1f,'color':%d,'core':%d,'add':%b,'flat':%b,'spin':%.2f,'own':%b,'tex':'%s','tail':%d,'head':%d,'center':%b,'layers':%d,'spread':%.3f}",
                    at(x.at), at(axes[0]), at(axes[1]), at(axes[2]), fx.shape() == SlashFx.Shape.LINE, fx.radiusBlocks(), fx.endRadiusBlocks(), fx.arcDegrees(), fx.widthBlocks(), fx.taperStyle(), fx.lifetimeTicks(), fx.sweepTicks(),
                    age, fx.glowColor(), fx.coreColor(), fx.isAdditive(), fx.isFlat(), fx.spinDegrees(), x.own, fx.texture(), fx.tailGlowColor(), fx.headGlowColor(), fx.growsFromCenter(), fx.layerCount(), fx.spreadBlocks()));
        }
        for (Bit x : bits) {
            float part = (now - x.born) / (float) x.life;
            b.add(write("{'at':%s,'t':%.3f,'size':%.4f,'c0':%d,'c1':%d,'rot':%.1f,'tex':'%s','own':%b}", at(x.at), part, (x.fx.startSize() + (x.fx.finalSize() - x.fx.startSize()) * part) * x.size,
                    x.fx.startColor(), x.fx.finalColor(), x.turn, x.fx.textures().get(0), x.own));
        }
        for (Entity one : bodies.values())
            if (one.isAlive()) e.add(write("{'at':%s,'yaw':%.1f,'h':%.2f,'w':%.2f,'player':%b}", at(one.position()), one.getYRot(), one.getBbHeight(), one.getBbWidth(), one instanceof Player));
        for (String one : screens) pictures.add('"' + one + '"');
        return "{\"models\":" + m + ",\"slashes\":" + s + ",\"bits\":" + b + ",\"bodies\":" + e + ",\"screens\":" + pictures + ",\"now\":" + now + ",\"me\":" + you.getId() + "}";
    }
}
