"""The particles of the forged weapons that are awake (client/spirit_forge/TemperAuras), without the game.

    python3 tools/model_gen/spirit_forge/auras_preview.py out.png                the six tempers, each on another weapon, as others see them and in one's own view
    python3 tools/model_gen/spirit_forge/auras_preview.py out.png --wakes        waking and falling asleep, and a masterwork without a temper
    python3 tools/model_gen/spirit_forge/auras_preview.py --check                is the blade where BladePlace says? Measures the models, prints the table and which number is off

The real TemperAuras, BladePlace, ParticleFx and SlashFx are compiled and run; around them stand the few bits of the game they touch (STAND_INS here, and some of
tools/fx_stage/stand_ins.txt). So places, rates and colours are the game's; how a particle moves and fades is done here as the game does it. The weapons are
drawn from their mesh files. Needs javac, Python 3 with numpy and Pillow. Works in /tmp/temper_auras.
"""
import argparse
import json
import math
import os
import re
import shutil
import subprocess
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import forge_kit as fk                                                     # noqa: E402

ROOT = os.path.join(HERE, '..', '..', '..')
JAVA = os.path.join(ROOT, 'src/main/java/')
MOD = 'net/lukario/circleofinevitability/'
WORK = '/tmp/temper_auras'
SPRITES = os.path.join(fk.ASSETS, 'textures/particle/')
PIXEL = .9375 / 16                                                         # blocks, of a player
WEAPONS = ('dagger', 'sword', 'rapier', 'katana', 'scythe', 'spear')

STAND_INS = '''
== net.minecraft.world.level.Level
public class Level {
    public final net.minecraft.util.RandomSource random = new net.minecraft.util.RandomSource(7);
    public net.minecraft.util.RandomSource getRandom() { return random; }
    public void addParticle(net.minecraft.core.particles.ParticleOptions p, double x, double y, double z, double a, double b, double c) { dump.Dump.particle(p, x, y, z, a, b, c); }
}
== net.minecraft.client.multiplayer.ClientLevel
public class ClientLevel extends net.minecraft.world.level.Level {
    public java.util.List<net.minecraft.world.entity.player.Player> all = new java.util.ArrayList<>();
    public java.util.List<net.minecraft.world.entity.player.Player> players() { return all; }
}
== net.minecraft.world.entity.Entity
import net.minecraft.world.phys.Vec3;
public class Entity {
    public double x, y, z, xo, yo, zo; public int id, tickCount; public boolean crouching; public float yaw, pitch; public net.minecraft.world.level.Level level;
    public int getId() { return id; } public double getX() { return x; } public double getY() { return y; } public double getZ() { return z; }
    public Vec3 position() { return new Vec3(x, y, z); } public net.minecraft.world.level.Level level() { return level; }
    public double distanceToSqr(Entity o) { return position().distanceToSqr(o.position()); }
    public Vec3 getViewVector(float t) { return Vec3.directionFromRotation(pitch, yaw); } public float getViewYRot(float t) { return yaw; }
    public Vec3 getEyePosition(float t) { return position().add(0, 1.62, 0); }
    public boolean isInvisible() { return false; } public boolean isCrouching() { return crouching; } public boolean isPassenger() { return false; } public boolean isSwimming() { return false; }
}
== net.minecraft.world.entity.player.Player
public class Player extends net.minecraft.world.entity.Entity {
    public boolean swinging, right = true; public float yBodyRot; public net.minecraft.world.item.ItemStack held;
    public net.minecraft.world.item.ItemStack getMainHandItem() { return held; }
    public net.minecraft.world.entity.HumanoidArm getMainArm() { return right ? net.minecraft.world.entity.HumanoidArm.RIGHT : net.minecraft.world.entity.HumanoidArm.LEFT; }
    public boolean isSpectator() { return false; } public boolean isUsingItem() { return false; } public boolean isSleeping() { return false; } public boolean isFallFlying() { return false; }
    public float getAttackStrengthScale(float t) { return 1; } public float getScale() { return 1; }
}
== net.minecraft.client.player.LocalPlayer
public class LocalPlayer extends net.minecraft.world.entity.player.Player {}
== net.minecraft.world.entity.HumanoidArm
public enum HumanoidArm { LEFT, RIGHT }
== net.minecraft.world.item.ItemStack
public class ItemStack { public net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon weapon; }
== net.minecraft.client.Minecraft
public class Minecraft {
    public static final Minecraft IT = new Minecraft(); public static Minecraft getInstance() { return IT; }
    public net.minecraft.client.multiplayer.ClientLevel level = new net.minecraft.client.multiplayer.ClientLevel(); public net.minecraft.client.player.LocalPlayer player;
    public static class Camera { public boolean first; public boolean isFirstPerson() { return first; } }
    public static class Option { public Integer get() { return 70; } }
    public static class Options { public Camera camera = new Camera(); public Camera getCameraType() { return camera; } public Option fov() { return new Option(); } }
    public Options options = new Options(); public boolean isPaused() { return false; } public net.minecraft.world.entity.Entity getCameraEntity() { return player; }
}
== net.minecraft.client.renderer.entity.state.AvatarRenderState
public class AvatarRenderState { public int id; public float walkAnimationPos, walkAnimationSpeed; }
== net.minecraftforge.api.distmarker.Dist
public enum Dist { CLIENT }
== net.minecraftforge.eventbus.api.listener.Priority
public class Priority { public static final byte LOWEST = -128; }
== net.minecraftforge.eventbus.api.listener.SubscribeEvent
public @interface SubscribeEvent { byte priority() default 0; }
== net.minecraftforge.fml.common.Mod
public @interface Mod { @interface EventBusSubscriber { String modid(); Bus bus(); net.minecraftforge.api.distmarker.Dist[] value(); enum Bus { FORGE, MOD } } }
== net.minecraftforge.event.TickEvent
public class TickEvent { public static class ClientTickEvent { public static class Post {} } }
== net.minecraftforge.client.event.ClientPlayerNetworkEvent
public class ClientPlayerNetworkEvent { public static class LoggingOut {} }
== net.minecraftforge.client.event.RenderLivingEvent
public class RenderLivingEvent { public static class Pre<A, B, C> { public Object state; public Object getState() { return state; } } }
== net.lukario.circleofinevitability.CircleOfInevitability
public class CircleOfInevitability { public static final String MOD_ID = "circle_of_inevitability"; }
== net.lukario.circleofinevitability.client.animation.SwingPlayer
import net.minecraft.world.entity.player.Player;
public class SwingPlayer { public static boolean handEmpty(Player p) { return false; } public static Object poseFor(Player p, float t) { return null; } }
== net.lukario.circleofinevitability.client.uniqueness.WornLook
public class WornLook { public static boolean hidesHeld(int id) { return false; } }
== net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons
public class SpiritWeapons { public static ForgedWeapon of(net.minecraft.world.item.ItemStack stack) { return stack.weapon; } }
== net.lukario.circleofinevitability.item.spirit_forge.Quality
public enum Quality { CRUDE, SOUND, FINE, MASTERWORK }
== net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon
public record ForgedWeapon(WeaponType type, int sequence, Quality quality, java.util.Optional<Temper> temper, boolean awake) {
    public record Temper(String pathway, int sequence) {}
    public ForgedWeapon withAwake(boolean now) { return new ForgedWeapon(type, sequence, quality, temper, now); }
}
== net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeLook
public class SpiritForgeLook { @LOOK@ }
== net.lukario.circleofinevitability.particles.fx.ParticleShapes
import net.minecraft.world.phys.Vec3;
public class ParticleShapes {
    public static void spawn(net.minecraft.world.level.Level level, net.minecraft.core.particles.ParticleOptions p, Vec3 at, Vec3 way) { level.addParticle(p, at.x, at.y, at.z, way.x, way.y, way.z); }
    public static void slashBetween(net.minecraft.world.level.Level level, SlashFx line, Vec3 from, Vec3 to) { dump.Dump.slash(line, from, to); }
}
'''

DUMP = '''package net.lukario.circleofinevitability.client.spirit_forge;
import net.lukario.circleofinevitability.item.spirit_forge.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;
/** "place": where BladePlace puts every blade. Else a shot each: type sequence temper(_ for a space, - none) quality arm(right|left) view(own|others) ticks turnsAt(tick it wakes, -tick it falls asleep, 0) */
public class Main {
    public static void main(String[] args) {
        if (args[0].equals("place")) {
            for (WeaponType type : WeaponType.values()) for (int i = -4; i <= 8; i++) for (int side = -1; side <= 1; side++) {
                double share = i < 0 ? i / 4. : i / 8.;
                for (int arm = 0; arm < 2; arm++) {
                    for (float yaw : new float[]{180, 37}) for (int low = 0; low < 2; low++)
                        say("others", type, share, side, arm, yaw, low, side == 0 ? BladePlace.bladePoint(type, share, arm == 1, yaw, low == 1) : BladePlace.inHand(type, share, side, arm == 1, yaw, low == 1, 0));
                    say("own", type, share, side, arm, 0, 0, BladePlace.inView(type, share, side, arm == 1));
                }
            }
            return;
        }
        Minecraft game = Minecraft.getInstance();
        for (String shot : args) {
            String[] w = shot.split(":");
            net.minecraft.client.player.LocalPlayer one = new net.minecraft.client.player.LocalPlayer();
            one.level = game.level; one.id++; one.right = w[4].equals("right"); one.yBodyRot = one.yaw = 180; one.held = new net.minecraft.world.item.ItemStack();
            game.player = one; game.level.all.clear(); game.level.all.add(one); game.options.camera.first = w[5].equals("own");
            int ticks = Integer.parseInt(w[6]), turns = Integer.parseInt(w[7]);
            boolean awake = turns <= 0;
            ForgedWeapon weapon = new ForgedWeapon(WeaponType.byId(w[0]), Integer.parseInt(w[1]), Quality.valueOf(w[3]), w[2].equals("-") ? Optional.empty() : Optional.of(new ForgedWeapon.Temper(w[2].replace('_', ' '), 5)), awake);
            one.held.weapon = weapon;
            TemperAuras.onTemperAurasLoggingOut(null);
            System.out.println("SHOT " + shot);
            var drawn = new net.minecraftforge.client.event.RenderLivingEvent.Pre<Object, Object, Object>();
            var state = new net.minecraft.client.renderer.entity.state.AvatarRenderState();
            state.id = one.id; drawn.state = state;
            for (dump.Dump.tick = 1; dump.Dump.tick <= ticks; dump.Dump.tick++) {
                if (turns != 0 && dump.Dump.tick == Math.abs(turns)) one.held.weapon = weapon.withAwake(!awake);
                TemperAuras.onTemperAurasRender(drawn);
                TemperAuras.onTemperAurasTick(null);
            }
        }
    }
    static void say(String view, WeaponType type, double share, int side, int arm, float yaw, int low, Vec3 at) {
        System.out.println(view + " " + type.id() + " " + share + " " + side + " " + arm + " " + yaw + " " + low + " " + at.x + " " + at.y + " " + at.z);
    }
}
'''

RECORD = '''package dump;
import net.lukario.circleofinevitability.particles.fx.*;
import net.minecraft.world.phys.Vec3;
public class Dump {
    public static int tick;
    public static void particle(Object p, double x, double y, double z, double a, double b, double c) {
        ParticleFx f = (ParticleFx) p;
        StringBuilder t = new StringBuilder();
        for (Object o : f.textures()) t.append(t.length() > 0 ? "," : "").append(o);
        System.out.println("P " + tick + " " + t + " " + f.startColor() + " " + f.finalColor() + " " + f.startSize() + " " + f.finalSize() + " " + f.sizeRandomness() + " " + f.lifetimeTicks() + " " + f.lifetimeRandomTicks()
                + " " + f.gravityStrength() + " " + f.frictionFactor() + " " + f.glows() + " " + f.spinDegrees() + " " + f.hasRandomRotation() + " " + x + " " + y + " " + z + " " + a + " " + b + " " + c);
    }
    public static void slash(SlashFx s, Vec3 a, Vec3 b) { System.out.println("S " + tick + " " + s.glowColor() + " " + s.coreColor() + " " + s.widthBlocks() + " " + s.lifetimeTicks() + " " + a.x + " " + a.y + " " + a.z + " " + b.x + " " + b.y + " " + b.z); }
}
'''


def build():
    shutil.rmtree(WORK, ignore_errors=True)
    read = lambda name: open(JAVA + name + '.java', encoding='utf-8').read()

    def put(name, text):
        path = f'{WORK}/src/{name}.java'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        open(path, 'w', encoding='utf-8').write(text)
    with open(os.path.join(ROOT, 'tools/fx_stage/stand_ins.txt')) as f:
        shared = f.read()
    wanted = ('org.jspecify.annotations.Nullable', 'net.minecraft.world.phys.Vec3', 'net.minecraft.util.Mth', 'net.minecraft.util.RandomSource', 'net.minecraft.resources.Identifier',
              'net.minecraft.core.particles.ParticleType', 'net.minecraft.core.particles.ParticleOptions', 'net.minecraftforge.registries.RegistryObject', 'net.lukario.circleofinevitability.particles.ModParticles')
    parts = [p for p in shared.split('\n== ')[1:] if p.split('\n', 1)[0].strip() in wanted] + STAND_INS.split('\n== ')[1:]
    look = read(MOD + 'item/spirit_forge/SpiritForgeLook')
    look = '\n'.join(re.findall(r'^.*(?:int\[\] (?:VEINS|HEARTS) =|public static int (?:vein|heart)\().*$', look, re.M))
    for part in parts:
        name, text = part.split('\n', 1)
        name = name.strip()
        if name.endswith('.Mth'):
            text = text.replace('public class Mth {', 'public class Mth {\n    public static final float PI = (float) Math.PI, DEG_TO_RAD = PI / 180;', 1)
        put(name.replace('.', '/'), f'package {name.rsplit(".", 1)[0]};\n{text.replace("@LOOK@", look)}')
    for name in ('SlashFx', 'ParticleFx'):
        text = read(MOD + 'particles/fx/' + name)
        text = text[:text.index('// ---------- saving / networking')] + '}\n'
        put(MOD + 'particles/fx/' + name, re.sub(r'import (com\.mojang|net\.minecraft\.network)[^\n]*\n', '', text))
    for name in ('item/spirit_forge/WeaponType', 'item/spirit_forge/TemperColours', 'client/spirit_forge/BladePlace', 'client/spirit_forge/TemperAuras'):
        put(MOD + name, read(MOD + name))
    put(MOD + 'client/spirit_forge/Main', DUMP)
    put('dump/Dump', RECORD)
    files = [os.path.join(d, f) for d, _, all_ in os.walk(WORK + '/src') for f in all_]
    done = subprocess.run(['javac', '-nowarn', '-d', WORK + '/classes', *files], capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stderr)


def run(*args):
    done = subprocess.run(['java', '-cp', WORK + '/classes', (MOD + 'client/spirit_forge/Main').replace('/', '.'), *args], capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stdout[-2000:] + done.stderr)
    return done.stdout.splitlines()


# ---- the weapons, from their files

def mesh(weapon, layer):
    with open(os.path.join(fk.ASSETS, f'gear/spirit_forge/spirit_{weapon}_{layer}.mesh.json')) as f:
        return json.load(f)


def model(weapon):
    with open(os.path.join(fk.ASSETS, f'models/item/spirit_forge/spirit_{weapon}_body.json')) as f:
        return json.load(f)


def fit(weapon):
    """(scale, offset) from the weapon's own units to its model file, by comparing the corners of mesh and model."""
    there = []
    for e in model(weapon)['elements']:
        p = np.array([[e[a][0], e[b][1], e[c][2]] for a in ('from', 'to') for b in ('from', 'to') for c in ('from', 'to')], float)
        r = e.get('rotation')
        if r:
            p = (p - r['origin']) @ fk.turned(r['x'], r['y'], r['z']).T + r['origin']
        there.append(p)
    there = np.concatenate(there)
    here = np.array([q[:12] for p in mesh(weapon, 'body')['parts'] for q in p['lit'] + p['glow']], float).reshape(-1, 3)
    k = np.ptp(there[:, 1]) / np.ptp(here[:, 1])
    return k, there.min(0) - here.min(0) * k


def on_arm(R, t):
    """Weapon._third: from the hand to the player's pixels (front -z)."""
    L = fk._xyz(-90, 0, 0) @ fk._xyz(0, 180, 0)
    R, t = L @ R, L @ (t + np.array([1, 2, -10]))
    A = fk._xyz(-18, 0, 0)
    flip = np.diag([-1.0, -1.0, 1.0])
    return flip @ A @ R, flip @ (A @ t + np.array([-5, 2, 0])) + np.array([0, 24, 0])


def held(weapon):
    return on_arm(*fk.place(model(weapon)['display']['thirdperson_righthand'], *fit(weapon)))


def in_view(weapon):
    R, t = fk.place(model(weapon)['display']['firstperson_righthand'], *fit(weapon))
    return R, t + np.array([.56, -.52, -.72]) * 16


def quads(weapon, sequence, awake=True, hilt='leather'):
    out = []
    tints = [np.array(fk.rgb(c)[:3]) / 255 for c in fk.colours(sequence)]
    for layer in ('body', hilt, 'awake' if awake else 'asleep'):
        m = mesh(weapon, layer)
        px = np.array(Image.open(os.path.join(fk.ASSETS, m['texture'].split(':', 1)[1])).convert('RGBA')).astype(float)
        faces, done = [], set()
        for part in m['parts']:
            for kind in ('lit', 'glow'):
                for q, tint in zip(part[kind], part.get(kind + '_tint') or [-1] * len(part[kind])):
                    c, spot = np.array(q[:12], float).reshape(4, 3), tuple(int(v) for v in q[12:16])
                    n = np.cross(c[1] - c[0], c[3] - c[0])
                    faces.append([c, spot, n / max(1e-9, np.linalg.norm(n)), kind == 'glow'])
                    if tint >= 0 and spot not in done:
                        done.add(spot)
                        x, y, w, h = spot
                        px[y:y + h, x:x + w, :3] *= tints[tint]
        out.append((faces, Image.fromarray(np.clip(px, 0, 255).astype(np.uint8))))
    sign = facing(out[0][0])
    return [([(c, s, n * sign, g) for c, s, n, g in faces], im) for faces, im in out]


def facing(faces):
    """Which way round the corners go: the face that lies furthest to one side looks there."""
    c, _, n, _ = max(faces, key=lambda f: f[0][:, 2].mean())
    return 1 if n[2] >= 0 else -1


# ---- is the blade where BladePlace says?

def check():
    """Measures the model files."""
    text = open(JAVA + MOD + 'client/spirit_forge/BladePlace.java').read()
    rows = {m[0].lower(): [float(v) for v in m[1].split(',')] for m in re.findall(r'^\s+row\(WeaponType\.(\w+),([^;]*)\);', text, re.M)}
    wrong = 0
    for w in WEAPONS:
        d, (k, off) = model(w)['display'], fit(w)
        R3, _ = fk.place(d['thirdperson_righthand'], k, off)
        R1, t1 = fk.place(d['firstperson_righthand'], k, off)
        size = lambda R: abs(np.linalg.det(R)) ** (1 / 3)
        real = [size(R3), *t1, size(R1)]
        for name, a, b in zip(('others see', 'x', 'y', 'z', 'size'), rows[w], real):
            if abs(a - b) > (.004 if name in ('others see', 'size') else .03):
                wrong += 1
                print(f'{w}: "{name}" is {a:g} in ROWS and {b:.3f} in the model')
        points = np.array(rows[w][6:]).reshape(-1, 2)
        body = np.array([q[:12] for p in mesh(w, 'body')['parts'] for q in p['lit'] + p['glow']], float).reshape(-1, 3)[:, :2]
        for p in points[1:]:
            far = np.hypot(*(body - p).T).min()
            if far > rows[w][5] + .5:
                wrong += 1
                print(f'{w}: the blade goes through {p[0]:g}, {p[1]:g}, where the model has nothing within {far:.1f}')
    # the maths: the same places by the way forge_kit draws a held weapon
    worst, table = 0, {}
    for line in run('place'):
        view, w, share, side, arm, yaw, low, *at = line.split()
        share, side, arm, yaw, low, at = float(share), int(side), int(arm), float(yaw), int(low), np.array(at, float)
        points, wide = np.array(rows[w][6:]).reshape(-1, 2), rows[w][5]
        if share < 0:
            i, p = 1, points[0] * (1 + share)
        else:
            step = np.hypot(*np.diff(points, axis=0).T)
            to = np.concatenate([[0], np.cumsum(step)]) / step.sum()
            p = np.array([np.interp(share, to, points[:, j]) for j in (0, 1)])
            i = max(1, int(np.searchsorted(to, share)))
        way = points[i] - points[i - 1]
        p = p + side * wide * np.array([way[1], -way[0]]) / np.hypot(*way)
        p = np.array([*p, 0])
        if view == 'own':
            R, t = in_view(w)
            want = (R @ p + t) / 16 * (1, 1, -1)
            want[0] *= 1 if arm else -1
        else:
            R, t = held(w)
            if low:                                                        # HumanoidModel: the shoulder 3.2 lower, the arm .4 further back, the player 1/8 block lower
                R0, t0 = fk.place(model(w)['display']['thirdperson_righthand'], *fit(w))
                L = fk._xyz(-90, 0, 0) @ fk._xyz(0, 180, 0)
                A, flip = fk._xyz(-18 + math.degrees(.4), 0, 0), np.diag([-1.0, -1.0, 1.0])
                R, t = flip @ A @ L @ R0, flip @ (A @ L @ (t0 + np.array([1, 2, -10])) + np.array([-5, 5.2, 0])) + np.array([0, 24, 0])
            q = (R @ p + t) * PIXEL - (0, .125 * low, 0)
            q[0] *= 1 if arm else -1
            a = math.radians(yaw)
            want = np.array([-math.cos(a) * q[0] + math.sin(a) * q[2], q[1], -math.sin(a) * q[0] - math.cos(a) * q[2]])
        off = np.abs(want - at).max()
        worst = max(worst, off)
        if off > .004:
            wrong += 1
            if wrong < 12:
                print('off by', round(off, 4), line, want.round(3))
        if side == 0 and share in (0, 1) and low == 0 and (view == 'own' or yaw == 180):
            table.setdefault(w, {})[view, arm, share] = at
    print(f'the maths agrees with forge_kit to {worst:.4f} blocks')
    print('\nOthers see, body facing ahead: blocks to the holder\'s right, up from the feet, ahead. Own view: right, up, ahead of the eye\n')
    print(f'{"":8}{"right arm, root":>22}{"right arm, tip":>22}{"left arm, root":>22}{"left arm, tip":>22}{"own view, root":>22}{"own view, tip":>22}')
    for w, t in table.items():
        show = lambda k: ' '.join(f'{v + 0:6.2f}' for v in t[k] * ((1, 1, -1) if k[0] == 'others' else (1, 1, 1)))
        print(f'{w:8}' + ''.join(f'{show(k):>22}' for k in (('others', 1, 0), ('others', 1, 1), ('others', 0, 0), ('others', 0, 1), ('own', 1, 0), ('own', 1, 1))))
    return wrong


# ---- particles as the game moves and draws them

def shots(wants):
    """wants: 'type:sequence:temper:quality:arm:view:ticks:turns' -> the particles each gave, in the order they came."""
    out, most = [], []
    for line in run(*wants):
        w = line.split()
        if w[0] == 'SHOT':
            out.append([])
        elif w[0] == 'P':
            out[-1].append(dict(tick=int(w[1]), textures=w[2].split(','), c0=int(w[3]), c1=int(w[4]), s0=float(w[5]), s1=float(w[6]), sr=float(w[7]), life=int(w[8]), lr=int(w[9]), gravity=float(w[10]),
                                friction=float(w[11]), glow=w[12] == 'true', spin=float(w[13]), turned=w[14] == 'true', at=np.array(w[15:18], float), way=np.array(w[18:21], float)))
        elif w[0] == 'S':
            out[-1].append(dict(tick=int(w[1]), slash=True, c0=int(w[2]), core=int(w[3]), width=float(w[4]), life=int(w[5]), a=np.array(w[6:9], float), b=np.array(w[9:12], float)))
    for want, all_ in zip(wants, out):
        count = np.bincount([p['tick'] for p in all_], minlength=2)
        most.append(f'{want}: {len(all_) / int(want.split(":")[6]) * 20:.1f} a second, at most {count.max()} in a tick')
    print('\n'.join(most))
    return out


def alive(shot, tick, seed=3):
    """What there is at the end of that tick: (place, half size in blocks, colour, turn, picture, glow) or a slash."""
    dice, out = np.random.default_rng(seed), []
    for p in shot:
        age = tick - p['tick']
        if p.get('slash'):
            if 0 <= age < p['life']:
                out.append(dict(p, k=1 - age / p['life']))
            continue
        life, big, turn = p['life'] + dice.integers(0, p['lr'] + 1), 1 + (dice.random() * 2 - 1) * p['sr'], dice.random() * 2 * math.pi if p['turned'] else 0
        if age < 0 or age > life:
            continue
        at, way = p['at'].copy(), p['way'].copy()
        for _ in range(age):
            way[1] -= .04 * p['gravity']
            at += way
            way *= p['friction']
        t = age / life
        part = lambda c: np.array([c >> 16 & 255, c >> 8 & 255, c & 255, c >> 24 & 255], float)
        out.append(dict(at=at, size=(p['s0'] + (p['s1'] - p['s0']) * t) * big, colour=part(p['c0']) * (1 - t) + part(p['c1']) * t, turn=turn + math.radians(p['spin']) * age,
                        picture=p['textures'][min(len(p['textures']) - 1, int(t * len(p['textures'])))], glow=p['glow']))
    return out


_pictures = {}


def picture(name):
    if name not in _pictures:
        im = Image.open(SPRITES + name.split(':', 1)[1] + '.png').convert('RGBA')
        _pictures[name] = im.crop((0, 0, im.width, min(im.height, im.width)))
    return _pictures[name]


def paint(im, things, project, light=.85):
    """Draws them on the picture. project(place) -> (x, y, pixels a block) or None."""
    for p in things:
        if p.get('slash'):
            a, b = project(p['a']), project(p['b'])
            glow = Image.new('RGB', im.size)
            d = ImageDraw.Draw(glow)
            c = lambda v, k: tuple(int((v >> s & 255) * (v >> 24 & 255) / 255 * k) for s in (16, 8, 0))
            w = p['width'] * a[2]
            d.line([a[:2], b[:2]], fill=c(p['c0'], .55 * p['k']), width=max(1, round(w)))
            d.line([a[:2], b[:2]], fill=c(p['core'], p['k']), width=max(1, round(w * .35)))
            im.paste(ImageChops.add(im, glow))
            continue
        spot = project(p['at'])
        if spot is None:
            continue
        x, y, k = spot
        half = p['size'] * k
        px = np.array(picture(p['picture'])).astype(float)
        px *= p['colour'] / 255 * (1, 1, 1, 1) if p['glow'] else p['colour'] / 255 * (light, light, light, 1)
        s = max(1, round(half * 2))
        one = Image.fromarray(np.clip(px, 0, 255).astype(np.uint8)).resize((s, s), Image.NEAREST if s >= px.shape[0] else Image.BOX)
        if p['turn']:
            one = one.rotate(math.degrees(p['turn']), Image.NEAREST, expand=True)
        im.paste(one, (round(x - one.width / 2), round(y - one.height / 2)), one)
    return im


def others(weapon, sequence, things, size=(520, 440), yaw=64, pitch=8, zoom=1.0, awake=True):
    """Held by a player, seen from their side and a little before them."""
    R, t = held(weapon)
    items = [(fk.moved(q, R, t), im) for q, im in quads(weapon, sequence, awake)]
    pts = np.concatenate([q[0] for faces, _ in items for q in faces])
    mid = np.array([5, (pts[:, 1].min() + pts[:, 1].max()) / 2, pts[:, 2].min() * .55])
    a, b = math.radians(yaw), math.radians(pitch)
    f = -np.array([math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)])
    r = np.cross(f, (0, 1, 0))
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    high = max(19, (-pts[:, 2].min() + 7) * math.sin(a) * size[1] / size[0] * 1.15, np.ptp(pts[:, 1]) + 5) / zoom

    def project(at):
        d = at / PIXEL - mid
        return size[0] / 2 + d @ r * size[1] / high, size[1] / 2 - d @ u * size[1] / high, size[1] / high / PIXEL
    y = np.linspace(0, 1, size[1])[:, None, None]
    back = Image.fromarray(np.broadcast_to(np.array([116, 128, 142]) * (1 - y) + np.array([84, 92, 88]) * y, (size[1], size[0], 3)).astype(np.uint8))
    depth = lambda p: (p.get('at', p.get('a')) / PIXEL - (6, 0, 0)) @ f
    plane = np.array([0, *mid[1:]]) @ f
    behind = [p for p in things if depth(p) > plane + .5 and not p.get('slash')]
    im = fk.render(items + [(fk.PLAYER(), fk._skin())], mid - f * 100, mid, size, ortho=high, back=paint(back, behind, project))
    return paint(im.convert('RGB'), [p for p in things if p not in behind] if not behind else [p for p in things if all(p is not q for q in behind)], project)


def own(weapon, sequence, things, size=(960, 480), awake=True):
    """One's own view, right of the crosshair, as on a screen twice as wide as high."""
    R, t = in_view(weapon)
    k = size[1] / 2 / math.tan(math.radians(35))

    def project(at):
        d = at - (0, 1.62, 0)
        return None if -d[2] < .05 else (size[0] / 2 + d[0] / -d[2] * k, size[1] / 2 - d[1] / -d[2] * k, k / -d[2])
    back = paint(Image.new('RGB', size, (112, 132, 118)), things, project)
    im = fk.render([(fk.moved(q, R, t), i) for q, i in quads(weapon, sequence, awake)], (0, 0, 0), (0, 0, -1), size, fov=70, back=back).convert('RGB')
    d = ImageDraw.Draw(im)
    for box in ((-5, 0, 5, 0), (0, -5, 0, 5)):
        d.line([size[0] / 2 + box[0], size[1] / 2 + box[1], size[0] / 2 + box[2], size[1] / 2 + box[3]], fill=(235, 235, 235))
    return im.crop((size[0] * 9 // 20, size[1] // 10, size[0], size[1])).resize((520, 425), Image.LANCZOS)


def label(im, text):
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 8 + d.textlength(text), 15), fill=(28, 30, 36))
    d.text((4, 2), text, fill=(235, 235, 235))
    return im


TEMPERS = (('Red_Priest', 'sword', 9), ('Sun', 'spear', 5), ('Darkness', 'scythe', 3), ('Tyrant', 'katana', 7), ('Twilight_Giant', 'sword', 6), ('Moon', 'rapier', 4))   # veins of other colours than the temper's


def best(shot, ticks):
    """A tick with about as much to see as there is on average; with lightning if there ever is any."""
    counts = {t: len(alive(shot, t)) for t in ticks}
    flash = [t for t in ticks if any(p.get('slash') for p in alive(shot, t))]
    usual = np.quantile(list(counts.values()), .6)
    return min(flash or ticks, key=lambda t: abs(counts[t] - usual))


def tempers(path):
    wants = [f'{w}:{s}:{t}:SOUND:right:{v}:400:0' for t, w, s in TEMPERS for v in ('others', 'own')]
    seen, tiles = shots(wants), []
    for i, (t, w, s) in enumerate(TEMPERS):
        a, b = seen[2 * i], seen[2 * i + 1]
        when = best(a, range(60, 400, 3))
        tile = Image.new('RGB', (520, 440 + 6 + 425), (28, 30, 36))
        tile.paste(label(others(w, s, alive(a, when)), f'{t.replace("_", " ")}, {w}, Sequence {s}'), (0, 0))
        tile.paste(label(own(w, s, alive(b, best(b, range(60, 400, 3)))), 'own view'), (0, 446))
        tiles.append(tile)
    fk.sheet(tiles, 3).save(path)


def wakes(path):
    seen = shots(['sword:5:-:SOUND:right:others:60:5', 'sword:5:-:SOUND:right:others:60:-40', 'sword:5:-:MASTERWORK:right:others:400:0', 'sword:5:-:SOUND:right:own:60:5'])
    tiles = [label(others('sword', 5, alive(seen[0], 5 + t), (400, 340)), f'wakes, tick {t}') for t in (1, 4, 7, 9)]
    tiles += [label(others('sword', 5, alive(seen[1], 40 + t), (400, 340), awake=False), f'falls asleep, tick {t}') for t in (2, 7, 14)]
    star = [p['tick'] for p in seen[2] if 'star' in p.get('textures', [''])[0]]
    tiles += [label(others('sword', 5, alive(seen[2], star[3] + 2), (400, 340)), 'masterwork, no temper')]
    fk.sheet(tiles, 4).save(path)


if __name__ == '__main__':
    a = argparse.ArgumentParser()
    a.add_argument('out', nargs='?')
    a.add_argument('--wakes', action='store_true')
    a.add_argument('--check', action='store_true')
    o = a.parse_args()
    build()
    if o.check:
        sys.exit(1 if check() else 0)
    (wakes if o.wakes else tempers)(o.out or 'tempers.png')
