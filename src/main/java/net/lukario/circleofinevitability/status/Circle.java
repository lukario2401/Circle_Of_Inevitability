package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * A Circle: something (one creature, or every creature in a place) is looped back to how it was when the Circle was
 * drawn, each time its trigger is met, until the loops run out; then its Destined Fate arrives. Any pathway can loop
 * something; what counts as a trigger is the caller's to decide (it calls loop(...) when the trigger is met).
 *
 *   Circle circle = Circle.draw(owner, "self", EnumSet.of(Circle.Reset.BODY, Circle.Reset.PLACE), 3,
 *           (circle, members) -> ... the Destined Fate ...);
 *   circle.add(target);                     // a member (its state now is what it loops back to)
 *   circle.loop(target)                     // the trigger was met: it goes back, one loop spent; the last loop gives the fate
 *   circle.loopAll()                        // every member at once (a Circle of Place)
 *   Circle.on(target)   Circle.ownedBy(owner)   circle.close()   (closing gives no fate)
 *
 * One Circle per owner (drawing another closes the old one, no fate) and one per member. Kept in memory: a restart or
 * the owner logging out closes it.
 *
 *   circle.hud("some_pathway/icon", "Loop");   // the owner (and any player in it) sees "[icon] Loop 1/3" by the hotbar
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Circle {

    /** What goes back on each loop. */
    public enum Reset {
        BODY("Body", "Health, hunger and effects"),
        SPIRITUALITY("Spirituality", "Spirituality, for a Beyonder player"),
        PLACE("Place", "Back where it stood"),
        FATE("Fate", "Luck, Hex, Fortune and Misfortune");

        public final String title, words;

        Reset(String title, String words) {
            this.title = title;
            this.words = words;
        }
    }

    /** How a member was when it joined the Circle. */
    public record Snapshot(float health, int food, float saturation, List<MobEffectInstance> effects, float spirituality,
                           Vec3 place, float yRot, ResourceKey<Level> dimension, double luck, int misfortune,
                           net.lukario.circleofinevitability.fate.FortuneBars.Snapshot bars) {
        static Snapshot of(LivingEntity entity) {
            List<MobEffectInstance> effects = new ArrayList<>();
            for (MobEffectInstance effect : entity.getActiveEffects()) effects.add(new MobEffectInstance(effect));
            int food = 0;
            float saturation = 0, spirit = 0;
            if (entity instanceof Player player) {
                food = player.getFoodData().getFoodLevel();
                saturation = player.getFoodData().getSaturationLevel();
                spirit = SoulCore.getSpirituality(player);
            }
            return new Snapshot(entity.getHealth(), food, saturation, effects, spirit, entity.position(), entity.getYRot(),
                    entity.level().dimension(), Luck.balance(entity), Misfortune.level(entity),
                    net.lukario.circleofinevitability.fate.FortuneBars.snapshot(entity));
        }
    }

    private static final Map<UUID, Circle> BY_OWNER = new HashMap<>();
    private static final Map<UUID, Circle> BY_MEMBER = new HashMap<>();

    public final UUID owner;
    public final String kind;
    public final Set<Reset> resets;
    public final int loops;
    private int left;
    private final BiConsumer<Circle, List<LivingEntity>> fate;
    private final Map<UUID, Snapshot> members = new LinkedHashMap<>();
    private final Map<UUID, LivingEntity> bodies = new LinkedHashMap<>();
    private boolean open = true;
    private String hudImage, hudLabel;                                 // null: no loop counter on screen
    private java.util.function.Consumer<LivingEntity> loopLook;        // null: the plain reverse-portal puff
    /** Free for the caller: the center and radius of a place, the triggers chosen, anything. */
    public final Map<String, Object> notes = new HashMap<>();

    private Circle(UUID owner, String kind, Set<Reset> resets, int loops, BiConsumer<Circle, List<LivingEntity>> fate) {
        this.owner = owner;
        this.kind = kind;
        this.resets = resets.isEmpty() ? EnumSet.noneOf(Reset.class) : EnumSet.copyOf(resets);
        this.loops = Math.max(1, loops);
        this.left = this.loops;
        this.fate = fate;
    }

    // =========================
    // API
    // =========================

    /** A new Circle of this owner (its old one closes, no fate). Add its members with add(...). */
    public static Circle draw(LivingEntity owner, String kind, Set<Reset> resets, int loops, BiConsumer<Circle, List<LivingEntity>> fate) {
        Circle old = BY_OWNER.get(owner.getUUID());
        if (old != null) old.close();
        Circle circle = new Circle(owner.getUUID(), kind, resets, loops, fate);
        BY_OWNER.put(owner.getUUID(), circle);
        return circle;
    }

    /** Makes it a member: it will loop back to how it is now. False if it is already in another Circle. */
    public boolean add(LivingEntity member) {
        if (!member.getUUID().equals(owner) && net.lukario.circleofinevitability.combat.OwnTime.has(member)) return false;       // no loop holds them
        Circle other = BY_MEMBER.get(member.getUUID());
        if (other != null && other != this && other.open) return false;
        members.put(member.getUUID(), Snapshot.of(member));
        bodies.put(member.getUUID(), member);
        BY_MEMBER.put(member.getUUID(), this);
        return true;
    }

    public static Circle on(LivingEntity member) {
        Circle circle = BY_MEMBER.get(member.getUUID());
        return circle != null && circle.open ? circle : null;
    }

    /** Every open Circle. */
    public static List<Circle> all() {
        List<Circle> out = new ArrayList<>();
        for (Circle circle : BY_OWNER.values()) if (circle.open) out.add(circle);
        return out;
    }

    public static Circle ownedBy(LivingEntity owner) {
        Circle circle = BY_OWNER.get(owner.getUUID());
        return circle != null && circle.open ? circle : null;
    }

    /**
     * Shows a loop counter by the hotbar (HudCounter) to the owner and to every player in it while it is open: the loops
     * spent out of all of them, red when the next loop is the last. Leave it off for Circles with very many loops.
     */
    public Circle hud(String image, String label) {
        this.hudImage = image;
        this.hudLabel = label;
        return this;
    }

    /**
     * How a member looks (and sounds) when it loops back, called right after it is reset. Without one it gives off a
     * plain puff of reverse-portal particles. A Pathway sets its own, e.g. EternalAeonFx::loopBack.
     */
    public Circle onLoop(java.util.function.Consumer<LivingEntity> look) {
        this.loopLook = look;
        return this;
    }

    /** Loops already spent. */
    public int loopsSpent() { return loops - left; }

    public boolean isOpen() { return open; }
    public int loopsLeft() { return left; }
    public boolean has(LivingEntity entity) { return members.containsKey(entity.getUUID()); }

    public List<LivingEntity> members() {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity one : bodies.values()) if (one.isAlive() || one instanceof Player) out.add(one);
        return out;
    }

    /** The trigger was met by this member: it goes back as it was, one loop is spent, and the last one gives the fate. */
    public boolean loop(LivingEntity member) {
        Snapshot then = members.get(member.getUUID());
        if (!open || then == null) return false;
        reset(member, then);
        spend();
        return true;
    }

    /** Every member goes back at once (one loop for all of them). */
    public boolean loopAll() {
        if (!open) return false;
        for (Map.Entry<UUID, LivingEntity> one : bodies.entrySet())
            if (one.getValue().isAlive()) reset(one.getValue(), members.get(one.getKey()));
        spend();
        return true;
    }

    /** Ends the Circle now: no fate. */
    public void close() {
        if (!open) return;
        open = false;
        BY_OWNER.remove(owner, this);
        for (UUID id : members.keySet()) BY_MEMBER.remove(id, this);
    }

    /** Gives the fate now, as if the last loop were spent. */
    public void fulfil() {
        if (!open) return;
        List<LivingEntity> who = members();
        close();
        if (fate != null) fate.accept(this, who);
    }

    private void spend() {
        left--;
        if (left <= 0) fulfil();
    }

    /** Whether something there forbids that this member goes back (combat/OneWay). */
    public boolean isHeld(LivingEntity member) {
        LivingEntity by = member.level() instanceof net.minecraft.server.level.ServerLevel sl && sl.getEntity(owner) instanceof LivingEntity one ? one : null;
        return net.lukario.circleofinevitability.combat.OneWay.stops(member, by);
    }

    private void reset(LivingEntity member, Snapshot then) {
        if (isHeld(member)) return;
        if (resets.contains(Reset.PLACE) && member.level().dimension() == then.dimension()) {
            member.teleportTo(then.place().x, then.place().y, then.place().z);
            member.setYRot(then.yRot());
            member.fallDistance = 0;
            member.setDeltaMovement(Vec3.ZERO);
        }
        if (resets.contains(Reset.BODY)) {
            member.setHealth(Math.max(1, Math.min(member.getMaxHealth(), then.health())));
            member.removeAllEffects();
            for (MobEffectInstance effect : then.effects()) member.addEffect(new MobEffectInstance(effect));
            member.clearFire();
            if (member instanceof ServerPlayer player) {
                player.getFoodData().setFoodLevel(then.food());
                player.getFoodData().setSaturation(then.saturation());
            }
        }
        if (resets.contains(Reset.SPIRITUALITY) && member instanceof Player player && Beyonder.maxSpirituality(player) > 0)
            SoulCore.setSpirituality(player, then.spirituality());
        if (resets.contains(Reset.FATE)) {
            // all four fate bars go back to how they were (Luck, Hex, Fortune, Misfortune)
            if (then.bars() != null) net.lukario.circleofinevitability.fate.FortuneBars.restore(member, then.bars());
            else Luck.set(member, then.luck());
            if (then.misfortune() == 0) Misfortune.clear(member);
        }
        if (loopLook != null) loopLook.accept(member);
        else if (member.level() instanceof ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, member.getX(), member.getY() + 1, member.getZ(),
                    20, 0.4, 0.6, 0.4, 0.05);
    }

    // =========================
    // The loop counter
    // =========================

    static final String HUD = "coi_circle_loops";
    private static final Map<UUID, String> SHOWN = new HashMap<>();       // what each player's counter shows now

    /** The Circle whose loops this player watches: their own, else the one they are in; only if it shows a counter. */
    static Circle watched(Player player) {
        Circle circle = ownedBy(player);
        if (circle == null || circle.hudLabel == null) circle = on(player);
        return circle != null && circle.hudLabel != null ? circle : null;
    }

    @SubscribeEvent
    public static void onCircleHudTick(net.minecraftforge.event.TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 4 != 0) return;
        if (SHOWN.isEmpty() && BY_OWNER.isEmpty() && BY_MEMBER.isEmpty()) return;
        Circle circle = watched(player);
        String now = circle == null ? "" : circle.hudLabel + circle.loopsSpent() + "/" + circle.loops;
        if (now.equals(SHOWN.getOrDefault(player.getUUID(), ""))) return;
        if (circle == null) {
            SHOWN.remove(player.getUUID());
            net.lukario.circleofinevitability.combat.HudCounter.hide(player, HUD);
            return;
        }
        SHOWN.put(player.getUUID(), now);
        net.lukario.circleofinevitability.combat.HudCounter.show(player, HUD, circle.hudImage, circle.hudLabel,
                circle.loopsSpent(), circle.loops, circle.left <= 1 ? 0xC2324B : 0xDCE2F4);
    }

    @SubscribeEvent
    public static void onCircleLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Circle circle = BY_OWNER.get(event.getEntity().getUUID());
        if (circle != null) circle.close();
        SHOWN.remove(event.getEntity().getUUID());
    }
}
