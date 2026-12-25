package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.ClientConcealment;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleAroundPacket;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleMomentPacket;
import net.lukario.circleofinevitability.particles.fx.LiveLooks;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Everything of The Fate Spindle that stays round its bearers, as this game shows it: the three women (LadiesPlaces, LadiesFigure), the small river
 * (RiverCourse), the laws in the air (EdictWordsLine, EdictWordsLash) and the state of the Judge's blade (BladeLook puts it on the arm).
 *
 * The server says how it stands and what happens to it (SpindleAroundPacket, SpindleMomentPacket: SpindleAround sends them). From there on everything
 * moves by itself: a tick feeds each bearer's place to the shapes, a frame draws them between two ticks into the meshes of LiveLooks.
 *
 * In nobody's way: near a camera everything thins out (LadiesPlaces.shown); out of the bearer's own eyes the women are only seen at the edge of the view
 * and the river lies fainter; a bearer who is hidden or invisible shows nothing. Far away it is drawn with fewer points and then not at all, and nothing is
 * worked out for what lies behind the camera. Nothing of it outlives its level, its player or the connection.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SpindleBearers implements LiveLooks.Look {

    static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, LadiesAtlas.TEXTURE);

    /** Blocks from the camera at which each is drawn no more; it fades over the last of them. Nearer than FULL everything is drawn in full. */
    private static final double WOMEN = 64, RIVER = 72, WORDS = 64, FADES = 10, FULL = 12;
    /** Ticks a bearer may be out of sight before what this game knew of them is forgotten (the server tells it again when they come back). */
    private static final int FORGOTTEN = 60;
    /** A law whose time is over by this game's count hangs on for so many ticks if the server, which may be slower, has not said that it is. */
    private static final int LATE = 60;
    /** How bright night is under the open sky, of day (0..1), and how much light falls on her who leads and on the two who wait at the least (0..15). */
    private static final float NIGHT = .30f;
    private static final int LEADS_LIT = 8, WAITS_LIT = 4;
    /** The blade grows for so many ticks, goes for so many, and its edge is red for so many after a blow. */
    private static final float GROWS = 12, GOES = 9, RED = 9;
    /** The women out of the bearer's own eyes: none so near to where they look (degrees), all of what there is so far beside it, and that is only so much. */
    private static final float OWN_NONE = 32, OWN_ALL = 62, OWN_MOST = .5f;
    /** The river looks for ground so many blocks down. */
    private static final int DEEP = 6;

    private static final SpindleBearers LOOK = new SpindleBearers();
    private static final Map<Integer, Bearer> BEARERS = new HashMap<>();
    private static @Nullable ClientLevel level;

    /** One lash of a law. */
    private static final class Lash {
        final int entity, seed;
        final EdictWordsLine line;
        int age;

        Lash(int entity, EdictWordsLine line, int seed) {
            this.entity = entity;
            this.line = line;
            this.seed = seed;
        }
    }

    private static final int MOST_LASHES = 6, MOST_UNDONE = 4;

    static final class Bearer {
        final int id;
        @Nullable LadiesPlaces women;
        @Nullable RiverCourse river;
        float flow = Float.NaN;
        final EdictWordsLine[] laws = new EdictWordsLine[3];
        final int[] numbers = new int[3];
        /** Laws that come undone; what lashes out of them. */
        final List<EdictWordsLine> undone = new ArrayList<>(2);
        final List<Lash> lashes = new ArrayList<>(2);
        boolean blade, unseen, day = true;
        float grown, grownO, cut, cutO;
        /** How light the world is there, how much of it all is shown (hidden: 0). */
        float world = 1, worldO = 1, seen = 1, seenO = 1;
        private int lost;
        private boolean fresh = true;
        private LiveLooks.@Nullable Worn worn;

        Bearer(int id) {
            this.id = id;
        }

        /** The meshes the blade is drawn into. */
        LiveLooks.Worn worn() { return worn == null ? worn = new LiveLooks.Worn(TEXTURE) : worn; }

        boolean isEmpty() {
            for (EdictWordsLine law : laws) if (law != null) return false;
            return women == null && river == null && undone.isEmpty() && lashes.isEmpty() && !blade && grown <= 0;
        }

        boolean hasWords() {
            for (EdictWordsLine law : laws) if (law != null) return true;
            return !undone.isEmpty();
        }
    }

    private SpindleBearers() {}

    // =========================
    // What the server says
    // =========================

    /** From SpindleAroundPacket: how it stands. What it does not name is gone. */
    public static void stands(SpindleAroundPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        belongsTo(minecraft.level);
        Bearer bearer = BEARERS.get(packet.bearer());
        if (bearer == null) {
            if (!packet.stands() && !packet.river() && !packet.blade() && packet.laws().isEmpty()) return;
            BEARERS.put(packet.bearer(), bearer = new Bearer(packet.bearer()));
            bearer.seen = bearer.seenO = packet.unseen() || isHidden(minecraft.level.getEntity(packet.bearer())) ? 0 : 1;
        }
        bearer.lost = 0;
        bearer.day = packet.day();
        bearer.unseen = packet.unseen();
        bearer.blade = packet.blade();
        if (packet.stands()) {
            if (bearer.women == null) bearer.women = new LadiesPlaces();
            LadiesPlaces women = bearer.women;
            women.stands = true;
            women.lead = packet.lead();
            women.rounds = packet.round();
            women.done = packet.done();
            women.of = packet.of();
        } else if (bearer.women != null) bearer.women.stands = false;
        if (packet.river()) {
            if (bearer.river == null || !bearer.river.flows || bearer.river.radius != packet.radius()) bearer.river = new RiverCourse(packet.radius());
            bearer.flow = packet.flow();
        } else if (bearer.river != null) bearer.river.flows = false;
        int named = 0;
        for (SpindleAroundPacket.Law law : packet.laws()) {
            if (law.slot() < 0 || law.slot() >= bearer.laws.length) continue;
            named |= 1 << law.slot();
            hangs(minecraft, bearer, law);
        }
        for (int slot = 0; slot < bearer.laws.length; slot++) if ((named & 1 << slot) == 0) comesUndone(bearer, slot);
    }

    private static void hangs(Minecraft minecraft, Bearer bearer, SpindleAroundPacket.Law law) {
        int slot = law.slot();
        if (bearer.laws[slot] != null && bearer.numbers[slot] == law.number()) {
            bearer.laws[slot].left = law.left();
            return;
        }
        comesUndone(bearer, slot);
        Entity speaker = minecraft.level.getEntity(bearer.id), viewer = minecraft.getCameraEntity();
        // whoever is in range as it is spoken hears it
        boolean heard = law.age() < 20 && speaker != null && viewer != null && speaker.distanceToSqr(viewer) <= law.radius() * law.radius();
        EdictWordsLine line = new EdictWordsLine(law.words(), law.everyone(), slot, heard);
        line.age = law.age();
        line.left = law.left();
        if (law.age() >= 20) line.hangsAlready();
        if (heard) for (Bearer other : BEARERS.values()) for (EdictWordsLine before : other.laws) if (before != null) before.makesRoom();
        bearer.laws[slot] = line;
        bearer.numbers[slot] = law.number();
    }

    private static void comesUndone(Bearer bearer, int slot) {
        EdictWordsLine line = bearer.laws[slot];
        if (line == null) return;
        bearer.laws[slot] = null;
        line.ends();
        if (bearer.undone.size() >= MOST_UNDONE) bearer.undone.removeFirst();
        bearer.undone.add(line);
    }

    /** From SpindleMomentPacket: something happened to it. */
    public static void happens(SpindleMomentPacket packet) {
        ClientLevel now = Minecraft.getInstance().level;
        Bearer bearer = BEARERS.get(packet.bearer());
        if (bearer == null || now == null || now != level) return;
        switch (packet.kind()) {
            case WORKS -> {
                if (bearer.women != null) bearer.women.works(packet.number());
            }
            case TURNS -> {
                if (bearer.women != null) bearer.women.turns();
            }
            case TAKES, HEALS -> {
                if (bearer.river != null) bearer.river.does(packet.entity(), packet.kind() == SpindleMomentPacket.Kind.HEALS);
            }
            case STRUCK -> struck(bearer, packet.number(), packet.entity());
            case SWINGS -> bearer.cut = bearer.cutO = 1;
        }
    }

    private static void struck(Bearer bearer, int slot, int breaker) {
        EdictWordsLine out = null;
        for (int i = 0; i < bearer.laws.length; i++) {
            EdictWordsLine line = bearer.laws[i];
            if (line == null || slot >= 0 && slot != i) continue;
            line.jerks();
            if (out == null) out = line;
        }
        if (out == null) return;
        if (bearer.lashes.size() >= MOST_LASHES) bearer.lashes.removeFirst();
        bearer.lashes.add(new Lash(breaker, out, bearer.lashes.size() * 37 + breaker % 100));
    }

    /** The blade's bearer, or null: nobody with this id has one. */
    static @Nullable Bearer withBlade(int entity) {
        Bearer bearer = BEARERS.isEmpty() ? null : BEARERS.get(entity);
        return bearer != null && (bearer.grown > 0 || bearer.grownO > 0) ? bearer : null;
    }

    // =========================
    // Every tick
    // =========================

    @Override
    public boolean isShown() {
        return !BEARERS.isEmpty();
    }

    /** Another level: what stood in the last one is gone with it. */
    private static void belongsTo(ClientLevel now) {
        if (level == now) return;
        level = now;
        BEARERS.clear();
    }

    private static float viewYaw, viewPitch, softYaw, softYawO, softPitch, softPitchO, room = 1, roomO = 1;
    /** No words were there a tick ago: the first ones stand where the viewer looks and don't swing in from where they last looked. */
    private static boolean lookedAway = true;

    @Override
    public void tick(ClientLevel now) {
        belongsTo(now);
        if (BEARERS.isEmpty()) {
            lookedAway = true;
            return;
        }
        boolean words = false;
        for (Iterator<Bearer> all = BEARERS.values().iterator(); all.hasNext(); ) {
            Bearer bearer = all.next();
            Entity entity = now.getEntity(bearer.id);
            if (!(entity instanceof Player player)) {
                if (++bearer.lost > FORGOTTEN) all.remove();
                continue;
            }
            bearer.lost = 0;
            tick(now, bearer, player);
            words |= bearer.hasWords();
            if (bearer.isEmpty()) all.remove();
        }
        if (!words) lookedAway = true;
        else if (!lookedAway) looksAhead(now);
    }

    private static void tick(ClientLevel now, Bearer bearer, Player player) {
        bearer.seenO = bearer.seen;
        bearer.seen = Mth.clamp(bearer.seen + (bearer.unseen || isHidden(player) ? -.12f : .12f), 0, 1);
        BlockPos at = BlockPos.containing(player.getX(), player.getY() + 1.2, player.getZ());
        int sky = now.getBrightness(LightLayer.SKY, at);
        float light = Math.max(now.getBrightness(LightLayer.BLOCK, at), sky * (bearer.day ? 1 : NIGHT)) / 15f;
        bearer.worldO = bearer.world;
        bearer.world = bearer.fresh ? light : bearer.world + (light - bearer.world) * .12f;
        if (bearer.fresh) bearer.worldO = light;
        bearer.fresh = false;
        LadiesPlaces women = bearer.women;
        if (women != null) {
            women.tick(player.getX(), player.getY(), player.getZ(), player.yBodyRot);
            if (women.isGone()) bearer.women = null;
        }
        RiverCourse river = bearer.river;
        if (river != null) {
            river.where(id -> place(now, id));
            river.tick(player.getX(), player.getY(), player.getZ(), Float.isNaN(bearer.flow) ? player.getYRot() : bearer.flow, (x, z, near) -> ground(now, x, z, near));
            if (river.isDry()) bearer.river = null;
        }
        int below = 0;
        boolean bright = bearer.day && sky >= 8;
        for (int slot = 0; slot < bearer.laws.length; slot++) {
            EdictWordsLine line = bearer.laws[slot];
            if (line == null) continue;
            line.hangsOver(below);
            below += line.rows;
            line.tick(bright);
            if (--line.left < -LATE) comesUndone(bearer, slot);              // (the server says when; undone here first, the next packet would hang it up again)
        }
        bearer.undone.removeIf(line -> !line.tick(bright));
        bearer.lashes.removeIf(lash -> ++lash.age > EdictWordsLash.GONE);
        bearer.grownO = bearer.grown;
        bearer.grown = Mth.clamp(bearer.grown + (bearer.blade ? 1 / GROWS : -1 / GOES), 0, 1);
        bearer.cutO = bearer.cut;
        bearer.cut = Math.max(0, bearer.cut - 1 / RED);
    }

    private static boolean isHidden(@Nullable Entity entity) {
        return entity != null && (entity.isSpectator() || entity.isInvisible() || ClientConcealment.isHidden(entity));
    }

    private static double @Nullable [] place(ClientLevel now, int id) {
        Entity one = now.getEntity(id);
        return one == null ? null : new double[]{one.getX(), one.getY(), one.getZ(), one.getBbHeight(), one.getBbWidth()};
    }

    private static final BlockPos.MutableBlockPos SPOT = new BlockPos.MutableBlockPos();

    /** The top of the first block (or water) under this place that carries something, NaN if there is none near. */
    private static double ground(ClientLevel now, double x, double z, double near) {
        int from = Mth.floor(near);
        for (int y = from; y > from - DEEP; y--) {
            SPOT.set(Mth.floor(x), y, Mth.floor(z));
            BlockState state = now.getBlockState(SPOT);
            if (state.isAir()) continue;
            if (!state.getFluidState().isEmpty()) return y + (now.getBlockState(SPOT.above()).getFluidState().isEmpty() ? .9 : 1);
            VoxelShape shape = state.getCollisionShape(now, SPOT);
            if (shape.isEmpty()) continue;
            double top = y + shape.max(Direction.Axis.Y);
            if (top <= near + .01) return top;                              // (else it is a wall, and the river goes on inside it, unseen)
        }
        return Double.NaN;
    }

    /** The view the words follow, a little late; and how far before it a wall stands: they come nearer then. */
    private static void looksAhead(ClientLevel now) {
        softYawO = softYaw;
        softPitchO = softPitch;
        roomO = room;
        if (Math.abs(softYaw - viewYaw) > 720) softYaw = softYawO = viewYaw;
        softYaw += Mth.wrapDegrees(viewYaw - softYaw) * .42f;
        softPitch += (viewPitch - softPitch) * .42f;
        Entity eyes = Minecraft.getInstance().getCameraEntity();
        float free = 1;
        if (eyes != null) {
            Vec3 from = eyes.getEyePosition(), way = Vec3.directionFromRotation(softPitch - 14, softYaw);
            BlockHitResult wall = now.clip(new ClipContext(from, from.add(way.scale(EdictWordsLine.NEAR + .6)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eyes));
            if (wall.getType() != HitResult.Type.MISS) free = (float) Mth.clamp((wall.getLocation().distanceTo(from) - .35) / EdictWordsLine.NEAR, .30, 1);
        }
        room += (free - room) * (free < room ? .6f : .15f);
    }

    // =========================
    // Every frame
    // =========================

    @Override
    public void draw(LiveLooks.Frame frame) {
        viewYaw = frame.yaw;
        viewPitch = frame.pitch;
        if (lookedAway) {
            softYaw = softYawO = viewYaw;
            softPitch = softPitchO = viewPitch;
            lookedAway = false;
        }
        ClientLevel now = level;
        if (now == null) return;
        double yaw = Math.toRadians(frame.yaw), pitch = Math.toRadians(frame.pitch);
        double ax = -Math.sin(yaw) * Math.cos(pitch), ay = -Math.sin(pitch), az = Math.cos(yaw) * Math.cos(pitch);
        for (Bearer bearer : BEARERS.values()) {
            Entity entity = now.getEntity(bearer.id);
            float partial = frame.partialTick, seen = Mth.lerp(partial, bearer.seenO, bearer.seen);
            if (entity == null || bearer.lost > 0 || seen <= .01f) continue;
            Vec3 at = entity.getPosition(partial);
            double dx = at.x - frame.camera.x, dy = at.y + 1.2 - frame.camera.y, dz = at.z - frame.camera.z, away = Math.sqrt(dx * dx + dy * dy + dz * dz), before = dx * ax + dy * ay + dz * az;
            boolean own = frame.isOwnView(entity), theirs = frame.detached && entity.getId() == frame.viewer;
            float world = Mth.lerp(partial, bearer.worldO, bearer.world);
            if (bearer.women != null && away < WOMEN && before > -4.5) women(frame, now, bearer, at, away, seen, world, own, theirs, ax, ay, az, partial);
            if (bearer.river != null && away < RIVER + bearer.river.radius && before > -bearer.river.radius - 5) river(frame, bearer, away, seen, world, own, partial);
            if (bearer.hasWords() || !bearer.lashes.isEmpty()) words(frame, now, bearer, entity, at, away, seen, world, own, partial);
        }
    }

    /** How finely it is drawn, 0..1: less far away, and less of each when many bearers stand together. */
    private static float detail(double away, double most) { return LiveMesh.smooth((float) most * .8f, (float) FULL, (float) away) * Math.min(1, 2.5f / BEARERS.size()); }

    private static float fades(double away, double most) { return LiveMesh.smooth((float) most, (float) (most - FADES), (float) away); }

    private static void women(LiveLooks.Frame frame, ClientLevel now, Bearer bearer, Vec3 at, double away, float seen, float world, boolean own, boolean theirs,
                              double ax, double ay, double az, float partial) {
        LadiesPlaces women = bearer.women;
        LiveMesh solid = null, soft = null, glow = null;
        int packed = LightCoordsUtil.getLightCoords(now, BlockPos.containing(at.x, at.y + 1.2, at.z));
        double cx = frame.camera.x, cy = frame.camera.y, cz = frame.camera.z;
        for (int lady = 0; lady < 3; lady++) {
            double[] her = women.where(lady, partial);
            float shown = seen * fades(away, WOMEN) * LadiesPlaces.shown(her, cx, cy, cz, theirs, at.x, at.y, at.z);
            if (own) {
                double hx = her[0] - cx, hy = her[1] + 1.7 - cy, hz = her[2] - cz, far = Math.max(.01, Math.sqrt(hx * hx + hy * hy + hz * hz));
                float beside = (float) Math.toDegrees(Math.acos(Math.clamp((hx * ax + hy * ay + hz * az) / far, -1, 1)));
                shown *= OWN_MOST * LiveMesh.smooth(OWN_NONE, OWN_ALL, beside);
            }
            if (shown < .02f) continue;
            if (solid == null) {
                solid = frame.solid(TEXTURE);
                soft = frame.soft(TEXTURE);
                glow = frame.glow(TEXTURE);
            }
            LadiesFigure.Stance stance = women.stance(lady, partial, shown, detail(away, WOMEN), world);
            solid.light(atLeast(packed, Math.round(Mth.lerp(stance.lit, WAITS_LIT, LEADS_LIT))));
            LadiesPlaces.stand(solid, her, cx, cy, cz);
            LadiesPlaces.stand(soft, her, cx, cy, cz);
            LadiesPlaces.stand(glow, her, cx, cy, cz);
            LadiesFigure.draw(solid, soft, glow, lady, stance);
            solid.pop();
            soft.pop();
            glow.pop();
        }
    }

    /** Packed light with no less light from blocks than this (0..15). */
    static int atLeast(int packed, int block) {
        return Math.max(packed >> 4 & 15, block) << 4 | packed & 0xF00000;
    }

    private static void river(LiveLooks.Frame frame, Bearer bearer, double away, float seen, float world, boolean own, float partial) {
        float fade = seen * fades(away, RIVER);
        if (fade < .02f) return;
        Vec3 camera = frame.camera;
        bearer.river.draw(frame.soft(TEXTURE), frame.glow(TEXTURE), partial, camera.x, camera.y, camera.z, world, fade, own, own ? bearer.id : -1, detail(away, RIVER));
    }

    private static void words(LiveLooks.Frame frame, ClientLevel now, Bearer bearer, Entity entity, Vec3 at, double away, float seen, float world, boolean own, float partial) {
        float yaw = Mth.rotLerp(partial, softYawO, softYaw), pitch = Mth.lerp(partial, softPitchO, softPitch), space = Mth.lerp(partial, roomO, room), fade = seen * fades(away, WORDS);
        for (EdictWordsLine line : bearer.laws) if (line != null) words(frame, line, at, away, entity.getBbHeight(), fade, world, own, yaw, pitch, space, partial);
        for (EdictWordsLine line : bearer.undone) words(frame, line, at, away, entity.getBbHeight(), fade, world, own, yaw, pitch, space, partial);
        for (Lash lash : bearer.lashes) {
            Entity one = now.getEntity(lash.entity);
            if (one == null || fade < .02f) continue;
            Vec3 camera = frame.camera, to = one.getPosition(partial);
            EdictWordsLine.Place from = place(frame, lash.line, at, entity.getBbHeight(), own, yaw, pitch, space, partial);
            EdictWordsLash.draw(frame.soft(TEXTURE), frame.glow(TEXTURE), lash.age + partial, (float) (from.x - camera.x), (float) (from.y + lash.line.high() * from.size - camera.y), (float) (from.z - camera.z),
                    (float) (to.x - camera.x), (float) (to.y - camera.y), (float) (to.z - camera.z), one.getBbHeight(), one.getBbWidth(), lash.seed, frame.isOwnView(one), world);
        }
    }

    private static EdictWordsLine.Place place(LiveLooks.Frame frame, EdictWordsLine line, Vec3 at, float tall, boolean own, float yaw, float pitch, float space, float partial) {
        Vec3 camera = frame.camera;
        return line.place(camera.x, camera.y, camera.z, yaw, pitch, at.x, at.y, at.z, tall, own, Mth.lerp(partial, line.underO, line.under), space, partial);
    }

    private static void words(LiveLooks.Frame frame, EdictWordsLine line, Vec3 at, double away, float tall, float fade, float world, boolean own, float yaw, float pitch, float space, float partial) {
        // while it is read before the eyes it matters not how far away it was spoken
        float shown = line.isRead(partial) ? 1 : fade;
        if (shown < .02f) return;
        Vec3 camera = frame.camera;
        EdictWordsLine.Place place = place(frame, line, at, tall, own, yaw, pitch, space, partial);
        place.alpha *= shown;
        line.draw(frame.soft(TEXTURE), frame.glow(TEXTURE), place, camera.x, camera.y, camera.z, partial, line.isRead(partial) ? 1 : detail(away, WORDS), world);
    }

    // =========================
    // Coming and going
    // =========================

    @SubscribeEvent
    public static void onSpindleBearersLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        BEARERS.clear();
        level = null;
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void onSpindleBearersSetup(FMLClientSetupEvent event) {
            LiveLooks.add(LOOK);
        }
    }
}
