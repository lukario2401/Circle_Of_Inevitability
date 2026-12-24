package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Statue: a creature stands exactly as it stood, like a figure of stone. Lost in thought, petrified, stopped in the middle of a step.
 * It does nothing at all, does not even turn its head, and nothing pushes it. For players and mobs, from any class:
 *
 *   Statue.hold(target, "my_class_stone", 240, 0.25f);   // 12 seconds, and stone takes a quarter less damage (0: like flesh)
 *   Statue.isHeld(target)    Statue.isHeld(target, "my_class_stone")    Statue.ticksLeft(target, "my_class_stone")
 *   Statue.shorten(target, "my_class_stone", 10);        // half a second less: a blow shakes it
 *   Statue.release(target, "my_class_stone");            // this reason ends, the others go on
 *   Statue.addListener((one, name) -> ...);              // once, in a static block: a reason ended (time, release, cleansed): take its look off
 *
 * Every name is its own reason, so two abilities never cut each other short; the hardest stone counts. Holding it again under
 * the same name only makes it last longer. The length is yours: Spells.holdLength(target, ticks) is the usual rule for bosses and players.
 *
 * It is a root on everything (root/Root) that lasts exactly as long as the statue, so what cannot be rooted cannot be held (false),
 * and nobody chooses for it: a creeper's fuse stops, a bow is lowered. A mob keeps its pose; a player can still look around. It falls when
 * the ground goes. Freeze is the neighbour made of ice (a mob without a mind, hanging in the air). A cleanse (Cleansing) ends it.
 * No look of its own. Not saved; a death, a logout or another world ends it.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Statue {
    private static final String ROOT = "statue";
    /** The root is renewed this often, and holds this long. */
    private static final int RENEW = 4, LEASE = 7;

    private static final class Reason {
        long until;
        float cut;
    }

    private static final class Figure {
        final LivingEntity who;
        final Map<String, Reason> reasons = new HashMap<>();
        final float yaw, pitch, head, body;

        Figure(LivingEntity who) {
            this.who = who;
            yaw = who.getYRot();
            pitch = who.getXRot();
            head = who.getYHeadRot();
            body = who.yBodyRot;
        }
    }

    private static final Map<UUID, Figure> FIGURES = new HashMap<>();
    private static final List<BiConsumer<LivingEntity, String>> LISTENERS = new ArrayList<>();

    static {
        Spells.addMoveImmunity(Statue::isHeld);
        NoPush.addRule(Statue::isHeld);
        Cleansing.addListener(Statue::releaseAll);
    }

    private Statue() {}

    // =========================
    // API
    // =========================

    /** For so many ticks it stands still for the reason 'name'; blows do 'cut' less (0 to 1). False: it cannot be held. */
    public static boolean hold(LivingEntity target, String name, int ticks, float cut) {
        if (target.level().isClientSide() || ticks <= 0 || !target.isAlive() || !canBeHeld(target)) return false;
        Figure figure = FIGURES.get(target.getUUID());
        if (figure == null || figure.who != target) FIGURES.put(target.getUUID(), figure = new Figure(target));
        Reason reason = figure.reasons.computeIfAbsent(name, id -> new Reason());
        reason.until = Math.max(reason.until, target.level().getGameTime() + ticks);
        reason.cut = Math.max(reason.cut, Math.clamp(cut, 0f, 1f));
        target.stopUsingItem();
        root(target);
        return true;
    }

    public static boolean isHeld(Entity entity) { return !FIGURES.isEmpty() && FIGURES.containsKey(entity.getUUID()); }
    public static boolean isHeld(Entity entity, String name) { return reason(entity, name) != null; }

    public static int ticksLeft(Entity entity, String name) {
        Reason reason = reason(entity, name);
        return reason == null ? 0 : (int) Math.max(0, reason.until - entity.level().getGameTime());
    }

    /** So many ticks less of this reason. */
    public static void shorten(LivingEntity target, String name, int ticks) {
        Reason reason = reason(target, name);
        if (reason == null) return;
        reason.until -= ticks;
        if (ticksLeft(target, name) <= 0) release(target, name);
    }

    public static void release(LivingEntity target, String name) {
        Figure figure = FIGURES.get(target.getUUID());
        if (figure == null || figure.reasons.remove(name) == null) return;
        if (figure.reasons.isEmpty()) {
            FIGURES.remove(target.getUUID());
            Root.removeOwned(target, ROOT);
        }
        for (BiConsumer<LivingEntity, String> listener : LISTENERS) {
            try {
                listener.accept(target, name);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A statue listener failed", e);
            }
        }
    }

    public static void releaseAll(LivingEntity target) {
        Figure figure = FIGURES.get(target.getUUID());
        if (figure != null) for (String name : List.copyOf(figure.reasons.keySet())) release(target, name);
    }

    /** Told whenever a reason ends. The creature may be dead by then. */
    public static void addListener(BiConsumer<LivingEntity, String> listener) { LISTENERS.add(listener); }

    // =========================
    // Internals
    // =========================

    private static boolean canBeHeld(LivingEntity target) {
        return !Root.isImmune(target, RootRestriction.MOVE) || !Root.isImmune(target, RootRestriction.ABILITIES);
    }

    private static Reason reason(Entity entity, String name) {
        Figure figure = FIGURES.get(entity.getUUID());
        return figure == null ? null : figure.reasons.get(name);
    }

    private static void root(LivingEntity target) {
        Root.applyOwned(target, ROOT, LEASE, RootRestriction.EVERYTHING);
    }

    private static void stand(Figure figure, long now) {
        LivingEntity who = figure.who;
        if (who.isRemoved() || !who.isAlive() || !canBeHeld(who)) {
            releaseAll(who);
            return;
        }
        for (String name : List.copyOf(figure.reasons.keySet())) if (figure.reasons.get(name).until <= now) release(who, name);
        if (figure.reasons.isEmpty()) return;
        if (now % RENEW == 0) root(who);
        if (!(who instanceof Mob mob)) return;
        mob.setYRot(figure.yaw);
        mob.setXRot(figure.pitch);
        mob.setYHeadRot(figure.head);
        mob.yBodyRot = figure.body;
        if (mob instanceof Creeper creeper) creeper.setSwellDir(-1);
    }

    // =========================
    // Events
    // =========================

    // after everything has ticked, so what its mind wanted to do is undone before anybody sees it
    @SubscribeEvent
    public static void onStatueServerTick(TickEvent.ServerTickEvent.Post event) {
        for (Figure figure : List.copyOf(FIGURES.values())) stand(figure, figure.who.level().getGameTime());
    }

    @SubscribeEvent
    public static void onStatueHurt(LivingHurtEvent event) {
        Figure figure = FIGURES.isEmpty() ? null : FIGURES.get(event.getEntity().getUUID());
        if (figure == null || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float cut = 0;
        for (Reason reason : figure.reasons.values()) cut = Math.max(cut, reason.cut);
        if (cut > 0) event.setAmount(event.getAmount() * (1 - cut));
    }

    @SubscribeEvent
    public static boolean onStatueKnockBack(LivingKnockBackEvent event) {
        return !event.getEntity().level().isClientSide() && isHeld(event.getEntity());
    }

    @SubscribeEvent
    public static void onStatueDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) releaseAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onStatueLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        releaseAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onStatueDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        releaseAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onStatueServerStops(ServerStoppingEvent event) {
        FIGURES.clear();
    }
}
