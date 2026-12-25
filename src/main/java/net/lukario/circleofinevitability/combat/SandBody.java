package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.CSandBodyPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * SandBody: someone is seen as made of sand, by everyone. Their own shape and movements stay, grey sand runs down over them
 * and grains fall off. For a double shaped out of sand, a husk of ash, someone who turns to dust. Any creature, any class:
 *
 *   SandBody.wear(mob, SandBody.Kind.HUSK);       // from now on, until it is taken off, crumbles or is gone
 *   SandBody.wear(face, SandBody.Kind.SELF);      // thinner, so that a player's face can still be told (Likeness.faceOf(mob))
 *   SandBody.kindOf(entity)   SandBody.isSand(entity)
 *   SandBody.takeOff(entity);                     // drawn as it is again
 *   SandBody.crumble(entity, 26);                 // it falls in from the head down and lies there as a heap
 *
 * crumble works on anyone, dressed in sand or not (a victim that turns to dust): the body is not drawn any more and a figure of
 * sand its size falls in where it stands. It does not remove the creature: call it just before you do, or as it dies.
 *
 * Only a look: nothing here hurts, stops or changes anyone. Every client is reminded once a second, and told at once when it
 * begins to see the body, so it is never lost and never left behind. Kept with a creature that is saved; a player loses it with
 * a logout. What it wears and holds is drawn as usual: give a double no armour if it is to be all sand.
 * Client side: client/ClientSandBody. Textures: tools/model_gen/last_hourglass/fx.py (body_skins).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SandBody {

    /** SELF: a person whose face still shows through. HUSK: ash that hides nearly everything, on any shape. */
    public enum Kind { SELF, HUSK }

    /** Ticks between reminders to the players' games, and how long each of them lasts. */
    public static final int REMIND_EVERY = 20, REMIND_TICKS = 30;
    /** How long a body takes to fall in if the caller has no wish, and how long its heap lies there. */
    public static final int CRUMBLE_TICKS = 26, HEAP_TICKS = 30;
    /** Lower than this for its width, and it falls in as a beast on four legs. */
    private static final float UPRIGHT = 1.8f;
    /** The figures' own measures in blocks: how high they stand, and how wide a body they were made for. */
    private static final float PERSON_HIGH = 1.92f, PERSON_WIDE = 0.64f, BEAST_HIGH = 1.32f, BEAST_WIDE = 0.9f;

    private static final String KIND = "circle_of_inevitability_sand_body";                       // Kind ordinal + 1

    private static final ModelFx PERSON = ModelFx.of("last_hourglass/sand_figure").frames(6).smooth(), BEAST = ModelFx.of("last_hourglass/sand_beast").frames(6).smooth();
    /** One grain off a body. */
    public static final ParticleFx GRAIN = ParticleFx.of("fx/second_law/flake", "fx/ash")
            .color(0xFFC9C5BA).endColor(0x908C8A84).size(0.05f).endSize(0.03f).sizeRandom(0.5f)
            .lifetime(22, 14).gravity(0.35f).friction(0.95f).collide().spin(10f).randomRotation();

    private SandBody() {}

    // =========================
    // API
    // =========================

    /** From now on it is seen as sand. Again with another kind: that one from now on. Server only. */
    public static void wear(@Nullable LivingEntity entity, Kind kind) {
        if (entity == null || kind == null || !entity.isAlive() || !(entity.level() instanceof ServerLevel)) return;
        entity.getPersistentData().putInt(KIND, kind.ordinal() + 1);
        remind(entity, kind);
    }

    /** What it is made of, or null: flesh. */
    public static @Nullable Kind kindOf(@Nullable Entity entity) {
        if (entity == null) return null;
        int kind = entity.getPersistentData().getIntOr(KIND, 0);
        return kind < 1 || kind > Kind.values().length ? null : Kind.values()[kind - 1];
    }

    public static boolean isSand(@Nullable Entity entity) {
        return kindOf(entity) != null;
    }

    /** It is seen as it is again. Does nothing if it was not sand. */
    public static void takeOff(@Nullable LivingEntity entity) {
        if (!isSand(entity)) return;
        entity.getPersistentData().remove(KIND);
        if (entity.level() instanceof ServerLevel) tell(entity, new CSandBodyPacket(entity.getId(), 0, 0));
    }

    /** It falls in from the head down in 'ticks'. See the class comment. */
    public static void crumble(@Nullable LivingEntity entity, int ticks) {
        crumble(entity, ticks, 0xFFFFFFFF);
    }

    /** The same, with the sand in another colour (a tint over its own: 0xFFFFFFFF leaves it as it is). */
    public static void crumble(@Nullable LivingEntity entity, int ticks, int argb) {
        if (entity == null || !(entity.level() instanceof ServerLevel sl)) return;
        int falls = Math.max(6, ticks);
        float high = entity.getBbHeight(), wide = entity.getBbWidth();
        boolean person = high >= wide * UPRIGHT;
        float up = high / (person ? PERSON_HIGH : BEAST_HIGH), across = wide / (person ? PERSON_WIDE : BEAST_WIDE);
        ModelFx figure = (person ? PERSON : BEAST).scale(across, up, across).color(argb).lifetime(falls + HEAP_TICKS).fade(0, HEAP_TICKS / 2)
                .key(2, ModelFx.pose().frame(0)).key(falls, ModelFx.pose().frame(5), ModelFx.Ease.IN_OUT);
        Vec3 feet = entity.position();
        ParticleShapes.model(sl, figure, feet, entity.yBodyRot, 0f, 0f);
        takeOff(entity);
        try {
            PacketHandler.sendToAllClients(new CConcealPacket(entity.getId(), REMIND_TICKS, true));   // the figure stands in its place
        } catch (RuntimeException ignored) {
            // a look never breaks anything
        }
        // grains run off it where it is going just then
        double r = Mth.clamp(wide * 0.5, 0.2, 2);
        Later.times(sl, 0, 3, Math.min(10, falls / 3), i -> {
            double at = high * (1 - i * 3.0 / falls);
            for (int n = 0; n < 3; n++) ParticleShapes.spawn(sl, GRAIN, feet.add(SpellFx.jitter(r).multiply(1, 0.15, 1)).add(0, at, 0), SpellFx.jitter(0.03));
        });
    }

    // =========================
    // Telling the clients
    // =========================

    private static void remind(LivingEntity entity, Kind kind) {
        tell(entity, new CSandBodyPacket(entity.getId(), kind.ordinal(), REMIND_TICKS));
    }

    private static void tell(LivingEntity entity, CSandBodyPacket packet) {
        try {
            PacketHandler.sendToTrackingAndSelf(packet, entity);
        } catch (RuntimeException ignored) {
            // a look never breaks anything: whoever can't be reached hears it within a second
        }
    }

    @SubscribeEvent
    public static void onSandBodyLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.tickCount % REMIND_EVERY != 0 || !(entity.level() instanceof ServerLevel)) return;
        Kind kind = kindOf(entity);
        if (kind != null) remind(entity, kind);
    }

    /** Someone new comes to see it: their game is told at once. */
    @SubscribeEvent
    public static void onSandBodyStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer viewer) || !(event.getTarget() instanceof LivingEntity body)) return;
        Kind kind = kindOf(body);
        if (kind != null) PacketHandler.sendToPlayer(new CSandBodyPacket(body.getId(), kind.ordinal(), REMIND_TICKS), viewer);
    }

    @SubscribeEvent
    public static void onSandBodyLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        event.getEntity().getPersistentData().remove(KIND);
    }
}
