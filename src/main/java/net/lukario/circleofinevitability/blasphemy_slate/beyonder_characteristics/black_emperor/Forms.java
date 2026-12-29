package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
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
 * Key 6, the Mythical Form. A shape is one Shape(...) in shapeFor: its models, how tall it is, how long it lasts, what it can do. Frames of a
 * whole-body model (form_earl, form_mage): 0-1 stands, 2-3 walks, 4 strikes, 5 holds somebody. From Sequence 2 each of the nine arms is a
 * model of its own and has a task: a Stance says how many strike, guard and hold (one more stance: one more line there).
 */
public final class Forms {

    /** Your face is still yours: the client leaves the head of whoever has this (client/black_emperor/EarlLook). */
    public static final Identifier FACE = Physique.id("black_emperor_face");
    static final float TAKEN = .6f, FIST = 10, CATCHES = 15;
    static final int AGAIN = 3, HOLDS = 80, HOLDS_PLAYER = 30, GRIPS = 200, GRIPS_PLAYER = 60, RENEW = 100, STRIKES = 8, FIST_EVERY = 40, LIMP = 200, ARMS = 9;
    static final double SHADOW_REACH = 64;
    private static final String TAG = "be_form", STANCE = "black_emperor_stance", SHADOW = "black_emperor_is_shadow";

    /** 'worn': how much larger the model is drawn than it was made. 'parts': what is worn beside the arms; empty: 'model' is all of it. 'fists': how far they reach. */
    record Shape(String model, double scale, float worn, double reach, int ticks, boolean face, int hands, List<String> parts, double fists, boolean shadow) {
        Shape(String model, double scale, float worn, double reach, int ticks, boolean face, int hands) { this(model, scale, worn, reach, ticks, face, hands, List.of(), 0, false); }
        boolean hasArms() { return !parts.isEmpty(); }
    }

    private static final Shape INCOMPLETE = new Shape("form_earl", 3 / 1.8, 1.06f, 1.5, 600, true, 0);
    private static final Shape LARGER = new Shape("form_mage", 5 / 1.8, 1, 3, 900, false, 2);
    private static final Shape DUKE = new Shape("form_duke", 9 / 1.8, 1, 4, 1200, false, 0, List.of("duke_tail", "duke_crown"), 7, false);
    private static final Shape PRINCE = new Shape("form_duke", 12 / 1.8, 1.333f, 5, 0, false, 0, List.of("duke_tail", "duke_crown", "robe_prince"), 9, false);
    private static final Shape EMPEROR = new Shape("form_duke", 20 / 1.8, 2.222f, 7, 0, false, 0, List.of("emperor_crown", "robe_emperor"), 12, false);
    private static final Shape SHADOW_OF_ORDER = new Shape("shadow_of_order", 2.5, 1, 1, 0, false, 0, List.of(), 0, true);

    /** What a Beyonder mob takes: no larger than nine blocks, whatever its Sequence, so that it still fits its arena. */
    private static final Shape MOB_EMPEROR = new Shape("form_duke", 9 / 1.8, 1, 4, 1200, false, 0, List.of("emperor_crown", "robe_emperor"), 7, false);

    static void growsAsMob(net.minecraft.world.entity.Mob mob, ServerLevel sl) {
        int sequence = BlackEmperorPathway.sequenceOf(mob);
        takesShape(mob, sl, sequence >= 3 ? LARGER : sequence > 0 ? DUKE : MOB_EMPEROR, Stance.TYRANT);
    }

    /** What the nine arms do. */
    enum Stance {
        TYRANT("The Tyrant", 6, 2, 1), THRONE("The Throne", 2, 6, 1), JAILER("The Jailer", 2, 2, 5);

        final String says;
        final int fists, guards, grips;

        Stance(String says, int fists, int guards, int grips) {
            this.says = says;
            this.fists = fists;
            this.guards = guards;
            this.grips = grips;
        }

        String text() { return fists + " fists that strike whoever is in reach, " + guards + " hands that each catch a hard blow, " + grips + (grips == 1 ? " that holds somebody." : " that hold somebody."); }
    }

    enum Task { FIST, GUARD, GRIP }

    /** Which arm has which task: the upper ones strike, the lowest hold, those between guard. As in the sets of black_emperor_models.txt. */
    static Task task(Stance stance, int arm) {
        return switch (stance) {
            case TYRANT -> arm == 8 ? Task.GRIP : arm == 5 || arm == 7 ? Task.GUARD : Task.FIST;
            case THRONE -> arm == 8 ? Task.GRIP : arm <= 2 ? Task.FIST : Task.GUARD;
            case JAILER -> arm <= 2 ? Task.FIST : arm <= 4 ? Task.GUARD : Task.GRIP;
        };
    }

    private static final class Held {
        final LivingEntity who;
        final long until;
        final int arm;

        Held(LivingEntity who, long until, int arm) {
            this.who = who;
            this.until = until;
            this.arm = arm;
        }
    }

    private static final class Worn {
        final LivingEntity who;
        final Shape shape;
        final List<Held> held = new ArrayList<>();
        final long[] limp = new long[ARMS + 1], struck = new long[ARMS + 1];
        final int[] frames = new int[ARMS + 1];
        final Map<UUID, Integer> aimed = new HashMap<>();
        final long since;
        Stance stance;
        String shows = "";
        long renew, strikesUntil;

        Worn(LivingEntity who, Shape shape, Stance stance) {
            this.who = who;
            this.shape = shape;
            this.stance = stance;
            this.since = who.level().getGameTime();
            java.util.Arrays.fill(frames, -1);
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    private Forms() {}

    private static Shape shapeFor(LivingEntity you) {
        return switch (Lent.sequenceOf(you)) {
            case 0 -> you.getPersistentData().getBooleanOr(SHADOW, false) ? SHADOW_OF_ORDER : EMPEROR;
            case 1 -> PRINCE;
            case 2 -> DUKE;
            case 3 -> LARGER;
            default -> INCOMPLETE;
        };
    }

    static boolean wears(LivingEntity who) { return !WORN.isEmpty() && WORN.containsKey(who.getUUID()); }
    static boolean isShadow(LivingEntity who) { return wears(who) && WORN.get(who.getUUID()).shape.shadow; }
    static @Nullable Stance stanceOf(LivingEntity who) { return wears(who) ? WORN.get(who.getUUID()).stance : null; }

    /** What a wound of theirs is reduced to. */
    static float taken(LivingEntity who) { return wears(who) ? TAKEN : 1; }

    private static Stance chosen(LivingEntity you) {
        int k = you.getPersistentData().getIntOr(STANCE, 0);
        return Stance.values()[Math.floorMod(k, Stance.values().length)];
    }

    static void choose(LivingEntity you, Stance stance, boolean shadow) {
        you.getPersistentData().putInt(STANCE, stance.ordinal());
        you.getPersistentData().putBoolean(SHADOW, shadow);
    }

    // ---------- the ability ----------

    static String describes(ServerPlayer you) {
        return switch (Lent.sequenceOf(you)) {
            case 0 -> "The Emperor, 20 blocks tall, whose fists reach 12 blocks and give Disorder and Entropy, or the Shadow of Order: it is wherever it looks, only abilities hurt it, and every second one misses. Until you end it.";
            case 1 -> "The whole baboon, 12 blocks tall, nine arms with a task each, until you end it. Definitions cost half meanwhile. Use it again to change the stance, sneak and use it to end it.";
            case 2 -> "The whole baboon, 9 blocks tall, for a minute. 40% less damage, and each of the nine arms has its own task. Use it again to change the stance, sneak and use it to end it.";
            case 3 -> "Six arms, 5 blocks tall, for 45 seconds. 40% less damage, every blow strikes twice, and your lower hands hold two of those you strike. Use it again to end it.";
            default -> "Black fur, four arms, 3 blocks tall, for 30 seconds. Your face is still yours. 40% less damage, and every blow strikes twice. Use it again to end it.";
        };
    }

    /** Picked in the list: which stance, at Sequence 0 also which shape. */
    static void open(ServerPlayer you) {
        if (!Lent.rules(you, BlackEmperorPathway.DUKE)) return;
        boolean emperor = Lent.rules(you, BlackEmperorPathway.EMPEROR), shadow = you.getPersistentData().getBooleanOr(SHADOW, false);
        Stance last = chosen(you);
        AbilityList list = AbilityList.create("black_emperor_stances").title("Mythical Form").hint("From now on the key takes this one");
        for (Stance one : Stance.values()) list.row(BlackEmperorPathway.icon("stance_" + one.name().toLowerCase(java.util.Locale.ROOT)), one.says, "").description(one.text()).marked(!shadow && one == last);
        if (emperor) list.row(BlackEmperorPathway.icon("form_shadow"), "The Shadow of Order", "").description("A crowned shadow on a throne. Use the key again and you are where you look, up to 64 blocks away. Only abilities can hurt it, and whoever aims at it misses every second time.").marked(shadow);
        if (wears(you)) list.row(BlackEmperorPathway.icon("mythical_form"), "End it", "").description("You are yourself again.");
        list.onPick((player, picks) -> {
            int k = picks.getFirst();
            if (k < Stance.values().length) {
                choose(player, Stance.values()[k], false);
                Worn worn = WORN.get(player.getUUID());
                if (worn != null && worn.shape.hasArms()) takes(worn, Stance.values()[k]);
                else if (worn != null) GiantForm.end(player);
            } else if (emperor && k == Stance.values().length) {
                choose(player, last, true);
                if (wears(player) && !isShadow(player)) GiantForm.end(player);
            } else GiantForm.end(player);
        }).open(you);
    }

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        Worn now = WORN.get(player.getUUID());
        if (now != null) {
            if (now.shape.shadow && !player.isShiftKeyDown()) return isElsewhere(player, sl);
            if (now.shape.hasArms() && !player.isShiftKeyDown()) {
                Stance next = Stance.values()[(now.stance.ordinal() + 1) % Stance.values().length];
                choose(player, next, false);
                takes(now, next);
                return AbilityWheel.Result.FREE;
            }
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        takesShape(player, sl, shapeFor(player), chosen(player));
        return AbilityWheel.Result.DONE;
    }

    /** For a creature too (BlackEmperorMobs). */
    static void takesShape(LivingEntity who, ServerLevel sl, Shape shape, Stance stance) {
        GiantForm form = GiantForm.of(shape.scale).reach(shape.reach).stepHeight(shape.scale > 4 ? 2 : 1).lasts(shape.ticks).onEnd((giant, why) -> ends(giant));
        (shape.face ? form : form.hidesBody()).grow(who);
        WORN.put(who.getUUID(), new Worn(who, shape, stance));
        if (shape.face) Physique.keep(who, Attributes.STEP_HEIGHT, FACE, .001, AttributeModifier.Operation.ADD_VALUE, true);
        if (who instanceof ServerPlayer player) {
            if (shape.ticks > 0) HudTimer.show(player, "black_emperor_form", "Mythical Form", shape.ticks, BlackEmperorPathway.GOLD & 0xFFFFFF);
            if (shape.hasArms()) player.sendOverlayMessage(Component.literal(stance.says));
        }
        Spells.sound(sl, who.position(), SoundEvents.RAVAGER_ROAR, 1.4f, shape.hasArms() ? .4f : .6f);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("quake_rose", 24).scale((float) Math.max(1, shape.scale / 3)), who.position(), who.getYRot());
    }

    static void grows(LivingEntity who, ServerLevel sl) { takesShape(who, sl, shapeFor(who), chosen(who)); }

    private static void takes(Worn worn, Stance stance) {
        if (worn.stance == stance) return;
        worn.stance = stance;
        for (Held one : List.copyOf(worn.held)) if (task(stance, one.arm) != Task.GRIP) {
            worn.held.remove(one);
            lets(one.who);
        }
        if (worn.who instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(stance.says + ": " + stance.fists + " fists, " + stance.guards + " guards, " + stance.grips + (stance.grips == 1 ? " grip" : " grips")));
    }

    /** The Shadow is wherever it looks. */
    private static AbilityWheel.Result isElsewhere(ServerPlayer you, ServerLevel sl) {
        Vec3 at = Spells.aimGround(you, sl, SHADOW_REACH);
        Vec3 fits = at == null ? null : Teleport.standNear(you, sl, at, 4);
        if (fits == null || !Teleport.of(you).fallGuard(40).go(sl, fits)) return BlackEmperorPathway.refuse(you, "There is no room for a throne there.");
        BlackEmperorSounds.play(sl, fits, BlackEmperorSounds.STONE, 1f, .6f);
        WORN.get(you.getUUID()).renew = 0;
        return AbilityWheel.Result.FREE;
    }

    private static void ends(LivingEntity who) {
        Worn worn = WORN.remove(who.getUUID());
        Physique.remove(who, Attributes.STEP_HEIGHT, FACE);
        if (who.level() instanceof ServerLevel sl) {
            ParticleShapes.clearModels(sl, who, TAG);
            for (int arm = 1; arm <= ARMS; arm++) ParticleShapes.clearModels(sl, who, TAG + arm);
        }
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
        if (worn.shape.hasArms()) {
            grips(worn, them, sl);
            return;
        }
        if (worn.shape.shadow) return;
        Later.run(sl, AGAIN, () -> {
            if (them.isAlive() && you.isAlive() && them.level() == you.level()) Misfires.quietly(() -> Misfires.hit(you, them, amount));
        });
        if (worn.held.size() < worn.shape.hands) holds(worn, them, sl, them instanceof Player ? HOLDS_PLAYER : HOLDS, 0);
    }

    private static void holds(Worn worn, LivingEntity them, ServerLevel sl, int ticks, int arm) {
        if (Spells.isBoss(them) || worn.held.stream().anyMatch(one -> one.who == them) || OnGuard.against(them, "held")) return;
        OnGuard.fooled(them, "held", ticks);
        Root.applyOwned(them, "black_emperor_held", ticks, EnumSet.allOf(RootRestriction.class));
        worn.held.add(new Held(them, sl.getGameTime() + ticks, arm));
    }

    private static void grips(Worn worn, LivingEntity them, ServerLevel sl) {
        for (int arm = ARMS; arm >= 1; arm--) {
            int one = arm;
            if (task(worn.stance, arm) != Task.GRIP || worn.held.stream().anyMatch(held -> held.arm == one)) continue;
            holds(worn, them, sl, them instanceof Player ? GRIPS_PLAYER : GRIPS, arm);
            return;
        }
    }

    private static void lets(LivingEntity who) {
        Root.removeOwned(who, "black_emperor_held");
        who.resetFallDistance();
    }

    static @Nullable LivingEntity holder(LivingEntity who) {
        for (Worn worn : WORN.values()) for (Held one : worn.held) if (one.who == who) return worn.who;
        return null;
    }

    // ---------- fists and guarding hands ----------

    /** Every fist strikes once in two seconds, one after another, at somebody in reach. */
    private static void fists(Worn worn, long now, ServerLevel sl) {
        LivingEntity you = worn.who;
        List<LivingEntity> near = null;
        for (int arm = 1; arm <= ARMS; arm++) {
            if (task(worn.stance, arm) != Task.FIST || (now - worn.since + arm * 7L) % FIST_EVERY != 0) continue;
            if (near == null) {
                near = new ArrayList<>(Spells.enemiesAround(you, sl, you.position(), worn.shape.fists));
                near.removeIf(one -> !BlackEmperorPassives.isInFight(you, one));                      // nobody who only stands there
            }
            if (near.isEmpty()) return;
            LivingEntity one = near.get((int) ((now / FIST_EVERY + arm) % near.size()));
            worn.struck[arm] = now;
            Later.run(sl, 5, () -> {
                if (!one.isAlive() || !you.isAlive() || !wears(you)) return;
                Misfires.quietly(() -> Spells.strike(you, one, FIST));
                Spells.sound(sl, one.position(), SoundEvents.PLAYER_ATTACK_STRONG, 1f, .5f);
                if (Lent.rules(you, BlackEmperorPathway.EMPEROR) && one.isAlive()) {
                    DisorderMeter.add(you, one, 1);
                    if (one.isAlive()) EntropyMeter.add(you, one, 2);
                }
            });
        }
    }

    /** A hard blow, and a hand is free: it is caught. */
    static boolean catches(LivingEntity you, DamageSource source, float amount, ServerLevel sl) {
        Worn worn = WORN.isEmpty() || amount <= CATCHES || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == null ? null : WORN.get(you.getUUID());
        if (worn == null || !worn.shape.hasArms()) return false;
        long now = sl.getGameTime();
        for (int arm = 1; arm <= ARMS; arm++) if (task(worn.stance, arm) == Task.GUARD && worn.limp[arm] <= now) {
            worn.limp[arm] = now + LIMP;
            Spells.sound(sl, you.position(), SoundEvents.SHIELD_BLOCK.value(), 1.2f, .5f);
            return true;
        }
        return false;
    }

    /** The Shadow of Order: only abilities hurt it, and whoever aims at it misses every second time. */
    static boolean misses(LivingEntity you, DamageSource source, boolean ability) {
        Worn worn = WORN.isEmpty() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? null : WORN.get(you.getUUID());
        if (worn == null || !worn.shape.shadow) return false;
        if (!ability) return true;
        return source.getEntity() instanceof LivingEntity one && one != you && worn.aimed.merge(one.getUUID(), 1, Integer::sum) % 2 == 1;
    }

    // ---------- time ----------

    static void tick() {
        if (WORN.isEmpty()) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            LivingEntity you = worn.who;
            if (!you.isAlive() || you.isRemoved() || !GiantForm.isGiant(you)) {
                ends(you);
                continue;
            }
            ServerLevel sl = (ServerLevel) you.level();
            long now = sl.getGameTime();
            keeps(worn, now, sl);
            if (worn.shape.hasArms()) {
                fists(worn, now, sl);
                arms(worn, now, sl);
            }
            boolean walks = you.getKnownMovement().horizontalDistanceSqr() > .002;
            String shows = worn.shape.shadow ? "sits" : worn.shape.hasArms() ? walks ? "walks" : "stands"
                    : now < worn.strikesUntil ? "strikes" : !worn.held.isEmpty() ? "holds" : walks ? "walks" : "stands";
            if (shows.equals(worn.shows) && now < worn.renew) continue;
            ParticleShapes.clearModels(sl, you, TAG);
            if (worn.shape.shadow) shadow(you, sl);
            else {
                ParticleShapes.modelOnTurning(sl, look(worn, worn.shape.model, shows), you, Vec3.ZERO, 0, 0, 0);
                for (String part : worn.shape.parts) ParticleShapes.modelOnTurning(sl, loops(worn, part), you, Vec3.ZERO, 0, 0, 0);
            }
            worn.shows = shows;
            worn.renew = now + RENEW;
        }
    }

    private static ModelFx plain(Worn worn, String model) {
        return BlackEmperorModels.of(model).scale(worn.shape.worn).lifetime(RENEW + 10).fade(0, 0).unseenByWearer();
    }

    private static ModelFx look(Worn worn, String model, String shows) {
        ModelFx fx = plain(worn, model).tag(TAG);
        int from = switch (shows) { case "strikes" -> 4; case "holds" -> 5; case "walks" -> 2; default -> 0; };
        int every = from == 2 ? worn.shape.hasArms() ? 10 : 7 : 20;
        if (from >= 4) return fx.key(0, ModelFx.pose().frame(from));
        for (int tick = 0, k = 0; tick <= RENEW + 10; tick += every, k++) fx = fx.key(tick, ModelFx.pose().frame(from + k % 2));
        return fx;
    }

    /** A robe, a tail: two frames that take turns, or one that stays. */
    private static ModelFx loops(Worn worn, String part) {
        ModelFx fx = plain(worn, part).tag(TAG);
        int frames = BlackEmperorModels.entry(part).frames();
        for (int tick = 0, k = 0; frames > 1 && tick <= RENEW + 10; tick += 16, k++) fx = fx.key(tick, ModelFx.pose().frame(k % frames));
        return fx;
    }

    /** Each arm is drawn again when what it does changes, and before its model runs out. */
    private static void arms(Worn worn, long now, ServerLevel sl) {
        for (int arm = 1; arm <= ARMS; arm++) {
            int k = arm;
            long since = now - worn.struck[arm];
            int frame = switch (task(worn.stance, arm)) {
                case FIST -> worn.struck[arm] > 0 && since < 4 ? BlackEmperorModels.ARM_RAISED : worn.struck[arm] > 0 && since < 12 ? BlackEmperorModels.ARM_STRIKES : BlackEmperorModels.ARM_HANGS;
                case GUARD -> worn.limp[arm] > now ? BlackEmperorModels.ARM_LIMP : BlackEmperorModels.ARM_GUARDS;
                case GRIP -> worn.held.stream().anyMatch(one -> one.arm == k) ? BlackEmperorModels.ARM_GRIPS : BlackEmperorModels.ARM_HANGS;
            };
            if (frame == worn.frames[arm] && (now + arm) % RENEW != 0) continue;
            worn.frames[arm] = frame;
            ParticleShapes.clearModels(sl, worn.who, TAG + arm);
            ParticleShapes.modelOnTurning(sl, plain(worn, "duke_arm_" + arm).tag(TAG + arm).key(0, ModelFx.pose().frame(frame)), worn.who, Vec3.ZERO, 0, 0, 0);
        }
    }

    /** No two people describe it the same way. Whoever is it sees it from outside only: it would fill their view. */
    private static void shadow(LivingEntity you, ServerLevel sl) {
        for (ServerPlayer one : sl.players()) if (one.distanceToSqr(you) < 128 * 128) {
            ParticleShapes.modelOnFor(one, BlackEmperorModels.of("throne").lifetime(RENEW + 10).fade(0, 0).tag(TAG).turning().unseenByWearer(), you, Vec3.ZERO, 0, 0, 0);
            ParticleShapes.modelOnFor(one, BlackEmperorModels.of("shadow_of_order").lifetime(RENEW + 10).fade(0, 0).tag(TAG).key(0, ModelFx.pose().frame(Math.floorMod(one.getUUID().hashCode(), 3))).turning().unseenByWearer(), you, Vec3.ZERO, 0, 0, 0);
        }
    }

    private static void keeps(Worn worn, long now, ServerLevel sl) {
        LivingEntity you = worn.who;
        worn.held.removeIf(one -> {
            boolean over = now >= one.until || !one.who.isAlive() || one.who.level() != sl || one.who.distanceToSqr(you) > 400;
            if (over) lets(one.who);
            return over;
        });
        Vec3 ahead = Spells.flatLook(you), right = new Vec3(-ahead.z, 0, ahead.x);
        double large = worn.shape.hasArms() ? worn.shape.worn * 1.6 : 1;
        for (int k = 0; k < worn.held.size(); k++) {
            LivingEntity one = worn.held.get(k).who;
            double side = worn.shape.hasArms() ? (k + 1) / 2 * (k % 2 == 0 ? 1.4 : -1.4) + .5 : k == 0 ? 1.5 : -1.5;
            Vec3 hand = you.position().add(ahead.scale(1.7 * large)).add(right.scale(side * large)).add(0, 1.3 * large, 0);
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
