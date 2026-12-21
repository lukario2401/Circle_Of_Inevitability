package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * Weave the Vortex (Chaos Mist system 10, part 6). Sneak + R with enemies within VORTEX_SNEAK_RANGE (24) blocks, routed here
 * by ChaosMistKeys:
 *
 *  - It costs the whole Gray bar and needs it full (VORTEX_COST, 100).
 *  - Every enemy within reach (up to VORTEX_MAX_MEMBERS, nearest first; mobs you have a contract with are left out) is
 *    tied into one web (status/DamageWeb) for VORTEX_SECONDS (20): a hit on any of them is split evenly over all of
 *    them, the shares adding up to the hit x (1 + VORTEX_BONUS), 20% more. Kills from the passed-on shares are yours.
 *  - Inside the web you are mist: a blow or a shot from anything tied into it passes through you (VORTEX_MIST_DODGE).
 *    ChaosMistVortex.Hooks.mistOn / mistOff give it the White Mist look (part 5's MistForm, set in ChaosMistWiring).
 *  - R inside the web blinks you anywhere in it: behind the tied enemy under your crosshair, else where you look,
 *    kept within the web (VORTEX_BLINK_RANGE, a short VORTEX_BLINK_COOLDOWN between blinks, no Gray).
 *  - The web ends early when you go out of it (further than radius + VORTEX_LEAVE_GRACE from where you wove it), when
 *    every enemy in it is dead, when you die, log out or change dimension, or when the Sphere leaves you.
 *  - Carried rather than held (dormant), the Sphere weaves a shorter, weaker web: length and bonus x ChaosMist.power.
 *
 * VortexWeb is what the other parts read (isWoven, members, active); this class weaves, blinks, ends and syncs the web
 * to the client (VortexWebPacket -> client/chaos_mist/ClientVortexWeb). The hunger the Vortex eats is part 10's
 * (ChaosMistHunger reads VortexWeb.active). Every number lives in ChaosMistTuning (docs/CHAOS_MIST_TUNING.md).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChaosMistVortex {

    /** The HudTimer's name. */
    public static final String TIMER = "chaos_mist_vortex";
    /** Pale mist white, for the timer. */
    public static final int COLOR = 0xD8DCE6;

    /** Hooks other parts fill in ChaosMistWiring. The defaults keep the Vortex working alone. */
    public static final class Hooks {
        /** True for an enemy the web must leave out: a mob the bearer has a contract with (part 2: Contracts.isBound). */
        public static BiPredicate<ServerPlayer, LivingEntity> leaveOut = (player, mob) -> false;
        /** The bearer turns to mist for 'ticks' (part 5's MistForm look). Called when the web is woven. */
        public static BiConsumer<ServerPlayer, Integer> mistOn = (player, ticks) -> {};
        /** The mist look ends (the web ended early or ran out). */
        public static Consumer<ServerPlayer> mistOff = player -> {};

        private Hooks() {}
    }

    /** The game time each bearer may blink again. */
    private static final Map<UUID, Long> NEXT_BLINK = new ConcurrentHashMap<>();

    private ChaosMistVortex() {}

    // =========================
    // Who would be woven
    // =========================

    /**
     * Every enemy the Vortex would tie in now: ChaosMistKeys' enemies (Hooks.isEnemy) within VORTEX_SNEAK_RANGE, mobs
     * under contract left out (Hooks.leaveOut), nearest first, at most VORTEX_MAX_MEMBERS.
     */
    public static List<LivingEntity> foes(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return List.of();
        List<LivingEntity> foes = new ArrayList<>();
        for (LivingEntity e : ChaosMistKeys.enemies(player, ChaosMistTuning.VORTEX_SNEAK_RANGE)) {
            if (e instanceof Player other && (other.isCreative() || other.isSpectator())) continue;
            if (Hooks.leaveOut.test(player, e)) continue;
            foes.add(e);
        }
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        int max = Math.max(1, ChaosMistTuning.VORTEX_MAX_MEMBERS);
        return foes.size() > max ? new ArrayList<>(foes.subList(0, max)) : foes;
    }

    /** True when sneak + R would weave the Vortex rather than open the Ledger: an enemy within reach (ChaosMistKeys). */
    public static boolean hasFoesNear(ServerPlayer player) {
        return !foes(player).isEmpty();
    }

    // =========================
    // Weaving
    // =========================

    /**
     * Sneak + R with enemies near: weaves the web. False (and a line over the hotbar saying why) when the Sphere is
     * not on them, a web already stands, nobody is in reach or the Gray bar is not full.
     */
    public static boolean weave(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        if (!ChaosMist.carries(player)) return false;
        VortexWeb.Woven standing = VortexWeb.of(player);
        if (standing != null) {
            say(player, "Your Vortex already stands: " + seconds(standing.ticksLeft()) + " s left. R blinks you through it.");
            return false;
        }
        List<LivingEntity> foes = foes(player);
        if (foes.isEmpty()) {
            say(player, "No enemy within " + (int) ChaosMistTuning.VORTEX_SNEAK_RANGE + " blocks to weave into the Vortex.");
            return false;
        }
        double gray = GrayBar.get(player);
        if (gray + 1.0E-6 < ChaosMistTuning.VORTEX_COST) {
            say(player, "Weave the Vortex needs a full Gray bar (" + (int) Math.floor(gray) + " / " + (int) ChaosMistTuning.VORTEX_COST + ").");
            return false;
        }

        float power = Math.clamp((float) ChaosMist.power(player), 0f, 1f);
        if (power <= 0f) return false;
        int ticks = Math.max(20, Math.round(ChaosMistTuning.VORTEX_SECONDS * 20 * power));
        float scale = 1f + (float) ChaosMistTuning.VORTEX_BONUS * power;

        DamageWeb.Web web = DamageWeb.weave(foes, scale, ticks, player);
        if (web == null) return false;
        GrayBar.set(player, 0);                                              // the whole bar, whatever was over 100
        long now = sl.getGameTime();
        VortexWeb.Woven woven = new VortexWeb.Woven(player.getUUID(), sl, player.position(),
                ChaosMistTuning.VORTEX_SNEAK_RANGE + ChaosMistTuning.VORTEX_EDGE, now, now + ticks, web, power);
        VortexWeb.put(player, woven);
        NEXT_BLINK.remove(player.getUUID());

        HudTimer.show(player, TIMER, "Vortex", ticks, COLOR);
        Hooks.mistOn.accept(player, ticks);
        weaveFx(sl, player, foes);
        sync(player, woven);
        say(player, "Weave the Vortex: " + foes.size() + (foes.size() == 1 ? " enemy" : " enemies") + " tied together for "
                + seconds(ticks) + " s. You are mist inside it; R blinks you through it.");
        return true;
    }

    /** Ends this bearer's web now (by code: a test, another power). False if none stood. */
    public static boolean end(ServerPlayer player) {
        return end(player.getUUID(), player, VortexWeb.End.CANCELLED);
    }

    static boolean end(UUID owner, @Nullable ServerPlayer player, VortexWeb.End why) {
        VortexWeb.Woven woven = VortexWeb.stored(owner);
        if (woven == null) return false;
        VortexWeb.remove(owner, player, why);
        NEXT_BLINK.remove(owner);
        if (player != null) {
            HudTimer.hide(player, TIMER);
            Hooks.mistOff.accept(player);
            if (player.connection != null) PacketHandler.sendToTrackingAndSelf(VortexWebPacket.cleared(player.getId()), player);
            String line = switch (why) {
                case TIME -> "The Vortex unravels.";
                case LEFT -> "You left the Vortex: it unravels behind you.";
                case ALL_DEAD -> "Nothing is left in the Vortex: it unravels.";
                case SPHERE_GONE -> "Without the Mist Sphere the Vortex unravels.";
                case OWNER_GONE, CANCELLED -> null;
            };
            if (line != null) say(player, line);
            if (player.level() instanceof ServerLevel sl) {
                Vec3 at = player.position();
                sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 14, .5, .6, .5, .03);
            }
        }
        return true;
    }

    // =========================
    // R inside the web: blink
    // =========================

    /**
     * R (no sneak) while a web stands: blinks the bearer through it. True when R was used for it (even if the blink
     * waits or finds no room, so Under the Table does not fire in the middle of a Vortex); false without a web, for
     * ChaosMistKeys to go on to Under the Table.
     */
    public static boolean pressR(ServerPlayer player) {
        if (!VortexWeb.active(player)) return false;
        blink(player);
        return true;
    }

    /** Blinks the bearer inside their web. True if they moved. */
    public static boolean blink(ServerPlayer player) {
        VortexWeb.Woven woven = VortexWeb.of(player);
        if (woven == null || !(player.level() instanceof ServerLevel sl) || sl != woven.level()) return false;
        long now = sl.getGameTime();
        Long next = NEXT_BLINK.get(player.getUUID());
        if (next != null && now < next) return false;                         // too soon: R simply waits
        Vec3 to = blinkTarget(player, woven);
        if (to == null) {
            say(player, "No room to blink there inside the Vortex.");
            return false;
        }
        Vec3 from = player.position();
        if (!Teleport.of(player).fallGuard(40).go(sl, to)) {
            say(player, "Something holds you where you are.");
            return false;
        }
        NEXT_BLINK.put(player.getUUID(), now + Math.max(0, ChaosMistTuning.VORTEX_BLINK_COOLDOWN));
        woven.blinks++;
        sl.sendParticles(ParticleTypes.CLOUD, from.x, from.y + 1, from.z, 18, .3, .6, .3, .04);
        sl.sendParticles(ParticleTypes.WHITE_ASH, to.x, to.y + 1, to.z, 30, .4, .7, .4, .05);
        Spells.sound(sl, to, SoundEvents.ILLUSIONER_MIRROR_MOVE, .7f, 1.4f);
        VortexWeb.blinked(player, from, to);
        return true;
    }

    /**
     * Where R would put the bearer now, or null: behind the tied enemy under the crosshair (a step past it, away from
     * the bearer); else where they look (Spells.blinkSpot), pulled back inside the web when it lies beyond its edge.
     */
    public static @Nullable Vec3 blinkTarget(ServerPlayer player, VortexWeb.Woven woven) {
        if (!(player.level() instanceof ServerLevel sl)) return null;
        double range = ChaosMistTuning.VORTEX_BLINK_RANGE;
        LivingEntity aimed = Spells.aimEnemy(player, sl, range);
        if (aimed != null && woven.web().has(aimed)) {
            Vec3 away = aimed.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4) away = Spells.flatLook(player);
            Vec3 behind = aimed.position().add(away.normalize().scale(aimed.getBbWidth() / 2 + 1.2));
            Vec3 spot = Teleport.standNear(player, sl, behind, 3);
            if (spot != null && woven.contains(sl, spot)) return spot;
        }
        Vec3 spot = Spells.blinkSpot(player, sl, range);
        if (spot == null) return null;
        if (!woven.contains(sl, spot)) {
            Vec3 out = spot.subtract(woven.center());
            Vec3 edge = woven.center().add(out.normalize().scale(Math.max(1, woven.radius() - 1)));
            spot = Teleport.standNear(player, sl, edge, 3);
            if (spot == null || !woven.contains(sl, spot)) return null;
        }
        return spot;
    }

    // =========================
    // Mist inside the web
    // =========================

    /** True if this hit on 'owner' comes from (or was shot by) something tied into their web. */
    public static boolean fromTheWeb(ServerPlayer owner, DamageSource source) {
        VortexWeb.Woven woven = VortexWeb.of(owner);
        if (woven == null) return false;
        Entity attacker = source.getEntity();
        if (attacker == null && source.getDirectEntity() instanceof Projectile shot) attacker = shot.getOwner();
        return attacker instanceof LivingEntity living && woven.web().has(living);
    }

    // a blow or a shot from the web passes through its weaver, who is mist inside it
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onVortexAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer owner) || !VortexWeb.inside(owner)) return false;
        if (!fromTheWeb(owner, event.getSource())) return false;
        if (owner.getRandom().nextFloat() >= ChaosMistTuning.VORTEX_MIST_DODGE) return false;
        if (owner.level() instanceof ServerLevel sl) {
            Vec3 at = owner.position();
            sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 6, .3, .5, .3, .02);
        }
        if (event.getSource().getDirectEntity() instanceof Projectile shot) shot.discard();
        return true;
    }

    // =========================
    // Keeping it going
    // =========================

    @SubscribeEvent
    public static void onVortexPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player) check(player);
    }

    /**
     * One tick of the bearer's web: ends it if it must (time, left, all dead, sphere gone), else tells the client
     * every VORTEX_SYNC_TICKS. Returns why it ended now, or null (still standing, or there was none). Public for tests.
     */
    public static VortexWeb.@Nullable End check(ServerPlayer player) {
        VortexWeb.Woven woven = VortexWeb.stored(player.getUUID());
        if (woven == null || !(player.level() instanceof ServerLevel sl)) {
            if (woven != null) end(player.getUUID(), player, VortexWeb.End.OWNER_GONE);
            return woven == null ? null : VortexWeb.End.OWNER_GONE;
        }
        VortexWeb.End why = endReason(player, sl, woven);
        if (why != null) {
            end(player.getUUID(), player, why);
            return why;
        }
        if (sl.getGameTime() % Math.max(1, ChaosMistTuning.VORTEX_SYNC_TICKS) == 0) sync(player, woven);
        return null;
    }

    /** Why this web must end now, or null while it holds. */
    static VortexWeb.@Nullable End endReason(ServerPlayer player, ServerLevel sl, VortexWeb.Woven woven) {
        if (!player.isAlive() || sl != woven.level()) return VortexWeb.End.OWNER_GONE;
        if (woven.web().over(sl) || woven.ticksLeft() <= 0)
            return woven.members(null).isEmpty() && sl.getGameTime() < woven.ends() ? VortexWeb.End.ALL_DEAD : VortexWeb.End.TIME;
        if (woven.members(null).isEmpty()) return VortexWeb.End.ALL_DEAD;
        if (!ChaosMist.carries(player)) return VortexWeb.End.SPHERE_GONE;
        double leave = woven.radius() + ChaosMistTuning.VORTEX_LEAVE_GRACE;
        if (player.position().distanceToSqr(woven.center()) > leave * leave) return VortexWeb.End.LEFT;
        return null;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onVortexOwnerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) end(player.getUUID(), player, VortexWeb.End.OWNER_GONE);
    }

    @SubscribeEvent
    public static void onVortexOwnerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) end(player.getUUID(), player, VortexWeb.End.OWNER_GONE);
        NEXT_BLINK.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onVortexOwnerDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) end(player.getUUID(), player, VortexWeb.End.OWNER_GONE);
    }

    // =========================
    // Client sync and look
    // =========================

    /** Tells the bearer and everyone who sees them who is tied into the web (part 9 draws the threads from it). */
    static void sync(ServerPlayer player, VortexWeb.Woven woven) {
        if (player.connection == null) return;
        List<LivingEntity> members = woven.members(null);
        int[] ids = new int[members.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = members.get(i).getId();
        PacketHandler.sendToTrackingAndSelf(new VortexWebPacket(player.getId(), ids, woven.ticksLeft(),
                woven.center().x, woven.center().y, woven.center().z, (float) woven.radius()), player);
    }

    /** The moment of weaving: mist bursting from the bearer and a line of ash to each enemy (part 9 adds the threads). */
    private static void weaveFx(ServerLevel sl, ServerPlayer player, List<LivingEntity> foes) {
        Vec3 from = player.position().add(0, 1, 0);
        sl.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 40, .8, .6, .8, .06);
        for (LivingEntity foe : foes) {
            Vec3 to = foe.getBoundingBox().getCenter();
            Vec3 step = to.subtract(from);
            int points = (int) Math.min(24, Math.max(4, step.length() * 1.5));
            for (int i = 1; i <= points; i++) {
                Vec3 p = from.add(step.scale(i / (double) points));
                sl.sendParticles(ParticleTypes.WHITE_ASH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
        Spells.sound(sl, from, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1f, .7f);
    }

    private static void say(ServerPlayer player, String line) {
        ChaosMistKeys.say(player, line);
    }

    private static int seconds(int ticks) {
        return (int) Math.ceil(ticks / 20.0);
    }

    /** For tests: forgets the blink wait. */
    static void resetBlink(ServerPlayer player) {
        NEXT_BLINK.remove(player.getUUID());
    }
}
