package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, the Mythical Form. A shape is one Shape(...) in shapeFor: its model, how tall it is, how long it lasts, how many it can hold. Frames
 * of a form model: 0-1 stands, 2-3 walks, 4 strikes, 5 holds somebody.
 */
public final class Forms {

    /** Your face is still yours: the client leaves the head of whoever has this (client/black_emperor/EarlLook). */
    public static final Identifier FACE = Physique.id("black_emperor_face");
    static final float TAKEN = .6f;
    static final int AGAIN = 3, HOLDS = 80, HOLDS_PLAYER = 30, RENEW = 100, STRIKES = 8;
    private static final String TAG = "be_form";

    /** 'worn': how much larger the model is drawn than it was made. */
    record Shape(String model, double scale, float worn, double reach, int ticks, boolean face, int hands) {}

    private static final Shape INCOMPLETE = new Shape("form_earl", 3 / 1.8, 1.06f, 1.5, 600, true, 0);
    private static final Shape LARGER = new Shape("form_mage", 5 / 1.8, 1, 3, 900, false, 2);

    private static final class Held {
        final LivingEntity who;
        final long until;

        Held(LivingEntity who, long until) {
            this.who = who;
            this.until = until;
        }
    }

    private static final class Worn {
        final ServerPlayer who;
        final Shape shape;
        final List<Held> held = new ArrayList<>();
        String shows = "";
        long renew, strikesUntil;

        Worn(ServerPlayer who, Shape shape) {
            this.who = who;
            this.shape = shape;
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    private Forms() {}

    private static Shape shapeFor(LivingEntity you) { return BlackEmperorPathway.sequenceOf(you) <= BlackEmperorPathway.MAGE ? LARGER : INCOMPLETE; }

    static boolean wears(LivingEntity who) { return !WORN.isEmpty() && WORN.containsKey(who.getUUID()); }

    // ---------- the ability ----------

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (wears(player)) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        Shape shape = shapeFor(player);
        GiantForm form = GiantForm.of(shape.scale).reach(shape.reach).stepHeight(1).lasts(shape.ticks).onEnd((giant, why) -> ends(giant));
        (shape.face ? form : form.hidesBody()).grow(player);
        WORN.put(player.getUUID(), new Worn(player, shape));
        if (shape.face) Physique.keep(player, Attributes.STEP_HEIGHT, FACE, .001, AttributeModifier.Operation.ADD_VALUE, true);
        HudTimer.show(player, "black_emperor_form", "Mythical Form", shape.ticks, BlackEmperorPathway.GOLD & 0xFFFFFF);
        Spells.sound(sl, player.position(), SoundEvents.RAVAGER_ROAR, 1.4f, .6f);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("quake_rose", 24), player.position(), player.getYRot());
        return AbilityWheel.Result.DONE;
    }

    private static void ends(LivingEntity who) {
        Worn worn = WORN.remove(who.getUUID());
        Physique.remove(who, Attributes.STEP_HEIGHT, FACE);
        if (who.level() instanceof ServerLevel sl) ParticleShapes.clearModels(sl, who, TAG);
        if (worn == null) return;
        for (Held one : worn.held) lets(one.who);
        if (who instanceof Player player) HudTimer.hide(player, "black_emperor_form");
    }

    // ---------- every blow strikes twice ----------

    /** A blow of yours is on its way, 'amount' before anything has changed it. */
    static void strikes(LivingEntity you, LivingEntity them, float amount, ServerLevel sl) {
        Worn worn = WORN.isEmpty() ? null : WORN.get(you.getUUID());
        if (worn == null) return;
        worn.strikesUntil = sl.getGameTime() + STRIKES;
        Later.run(sl, AGAIN, () -> {
            if (them.isAlive() && you.isAlive() && them.level() == you.level()) Misfires.quietly(() -> Misfires.hit(you, them, amount));
        });
        if (worn.held.size() >= worn.shape.hands || Spells.isBoss(them) || worn.held.stream().anyMatch(one -> one.who == them) || OnGuard.against(them, "held")) return;
        int ticks = them instanceof Player ? HOLDS_PLAYER : HOLDS;
        OnGuard.fooled(them, "held", ticks);
        Root.applyOwned(them, "black_emperor_held", ticks, EnumSet.allOf(RootRestriction.class));
        worn.held.add(new Held(them, sl.getGameTime() + ticks));
    }

    private static void lets(LivingEntity who) {
        Root.removeOwned(who, "black_emperor_held");
        who.resetFallDistance();
    }

    static @Nullable LivingEntity holder(LivingEntity who) {
        for (Worn worn : WORN.values()) for (Held one : worn.held) if (one.who == who) return worn.who;
        return null;
    }

    // ---------- time ----------

    static void tick() {
        if (WORN.isEmpty()) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            ServerPlayer you = worn.who;
            if (!you.isAlive() || you.isRemoved() || !GiantForm.isGiant(you)) {
                ends(you);
                continue;
            }
            ServerLevel sl = (ServerLevel) you.level();
            long now = sl.getGameTime();
            holds(worn, now, sl);
            String shows = now < worn.strikesUntil ? "strikes" : !worn.held.isEmpty() ? "holds" : you.getKnownMovement().horizontalDistanceSqr() > .002 ? "walks" : "stands";
            if (shows.equals(worn.shows) && now < worn.renew) continue;
            ParticleShapes.clearModels(sl, you, TAG);
            ParticleShapes.modelOnTurning(sl, look(worn, shows), you, Vec3.ZERO, 0, 0, 0);
            worn.shows = shows;
            worn.renew = now + RENEW;
        }
    }

    private static ModelFx look(Worn worn, String shows) {
        ModelFx fx = BlackEmperorModels.of(worn.shape.model).scale(worn.shape.worn).lifetime(RENEW + 10).fade(0, 0).unseenByWearer().tag(TAG);
        int from = switch (shows) { case "strikes" -> 4; case "holds" -> 5; case "walks" -> 2; default -> 0; };
        int every = from == 2 ? 7 : 20;
        if (from >= 4) return fx.key(0, ModelFx.pose().frame(from));
        for (int tick = 0, k = 0; tick <= RENEW + 10; tick += every, k++) fx = fx.key(tick, ModelFx.pose().frame(from + k % 2));
        return fx;
    }

    private static void holds(Worn worn, long now, ServerLevel sl) {
        worn.held.removeIf(one -> {
            boolean over = now >= one.until || !one.who.isAlive() || one.who.level() != sl || one.who.distanceToSqr(worn.who) > 144;
            if (over) lets(one.who);
            return over;
        });
        Vec3 ahead = Spells.flatLook(worn.who), right = new Vec3(-ahead.z, 0, ahead.x);
        for (int k = 0; k < worn.held.size(); k++) {
            LivingEntity one = worn.held.get(k).who;
            Vec3 hand = worn.who.position().add(ahead.scale(1.7)).add(right.scale(k == 0 ? 1.5 : -1.5)).add(0, 1.3, 0);
            if (one.isPassenger()) one.stopRiding();
            if (one.position().distanceToSqr(hand) > .04 && sl.noCollision(one, one.getBoundingBox().move(hand.subtract(one.position())))) one.teleportTo(hand.x, hand.y, hand.z);
            one.setDeltaMovement(Vec3.ZERO);
            one.resetFallDistance();
        }
    }

    static void forget(LivingEntity who) { if (wears(who)) ends(who); }

    static void stops() {
        for (Worn worn : List.copyOf(WORN.values())) ends(worn.who);
        WORN.clear();
    }
}
