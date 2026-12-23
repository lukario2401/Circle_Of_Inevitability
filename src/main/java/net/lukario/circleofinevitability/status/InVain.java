package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * InVain: the next things someone does begin, happen, and lead to nothing. They still swing, shoot, cast and pay for it.
 * For an outcome cut away, a jinx, a story whose hero always fails. For players and mobs:
 *
 *   InVain.next(target, 3, 1200, one -> MyFx.nothing(one));   // the next 3 things within a minute; runs for each of them
 *   InVain.left(target)                                       // how many are still to come
 *   InVain.end(target);
 *
 * One thing is
 *   a blow      it does not land. A sweep is one blow
 *   a shot      from the moment it is let go: it flies, and is gone where it hits. A volley is one shot
 *   an ability  one that was paid for (closing a field or opening a menu is none). For WINDOW ticks nothing it does harms
 *               anyone, heals or strengthens its caster, and what it opened or called up (Zone, Dome, summons, a Form)
 *               is gone at once
 * What was under way before goes on: a shot in the air, a wound that bleeds, a field that stands. A move, a teleport or a
 * hold that an ability brought is not taken back.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InVain {

    /** So long after an ability nothing comes of it (ticks). */
    public static int WINDOW = 40;
    /** How far from its caster what it opened is looked for (blocks). */
    private static final double REACH = 64;
    private static final String SHOT_TAG = "circle_of_inevitability_in_vain";

    private static final class Vain {
        final LivingEntity who;
        final long until;
        final @Nullable Consumer<LivingEntity> onEach;
        int left;
        long counted = -1, window = -1;
        boolean casting;                                        // a mob is in the middle of a cast
        // what it had before the cast that is looked at
        float spirituality;
        Set<Zone> zones = new HashSet<>();
        Set<String> domes = new HashSet<>();
        boolean giant;
        String form = "";

        Vain(LivingEntity who, int left, long until, @Nullable Consumer<LivingEntity> onEach) {
            this.who = who;
            this.left = left;
            this.until = until;
            this.onEach = onEach;
        }
    }

    private static final Map<UUID, Vain> VAINS = new HashMap<>();

    static {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            Vain vain = of(caster);
            if (vain == null || !(caster instanceof Player player)) return;             // mobs: the watcher below
            if (SoulCore.getSpirituality(player) < vain.spirituality - 0.5f) cast(vain, sl);
        });
        MobCasting.addWatcher(new MobCasting.CastWatcher() {
            @Override public void before(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
                Vain vain = of(mob);
                if (vain != null) vain.casting = true;
            }

            @Override public void after(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, boolean wentOff) {
                Vain vain = of(mob);
                if (vain == null) return;
                vain.casting = false;
                if (wentOff) cast(vain, sl);
            }
        });
    }

    private InVain() {}

    // =========================
    // API
    // =========================

    /** The next 'count' things it does within 'ticks' lead to nothing. 'onEach' (may be null) runs as each of them comes to nothing. Starts over if it was so already. */
    public static void next(LivingEntity target, int count, int ticks, @Nullable Consumer<LivingEntity> onEach) {
        if (target.level().isClientSide() || count <= 0 || ticks <= 0 || !target.isAlive()) return;
        Vain vain = new Vain(target, count, target.level().getGameTime() + ticks, onEach);
        remember(vain);
        VAINS.put(target.getUUID(), vain);
    }

    /** How many of the things it does will still lead to nothing. */
    public static int left(LivingEntity entity) {
        Vain vain = VAINS.get(entity.getUUID());
        return vain == null || vain.until <= entity.level().getGameTime() ? 0 : vain.left;
    }

    public static void end(LivingEntity entity) {
        VAINS.remove(entity.getUUID());
    }

    // =========================
    // Counting
    // =========================

    private static @Nullable Vain of(@Nullable Entity entity) {
        return VAINS.isEmpty() || entity == null ? null : VAINS.get(entity.getUUID());
    }

    /** One more thing it does, or part of the one it is doing in this tick. False: it has none left. */
    private static boolean counts(Vain vain) {
        long now = vain.who.level().getGameTime();
        if (vain.counted == now) return true;
        if (vain.left <= 0 || vain.until <= now) return false;
        vain.left--;
        vain.counted = now;
        if (vain.onEach != null) vain.onEach.accept(vain.who);
        return true;
    }

    private static boolean inWindow(Vain vain) {
        return vain.window >= vain.who.level().getGameTime();
    }

    /** It is casting at this very moment. What that comes to is only known when it is done. */
    private static boolean isCasting(Vain vain) {
        return vain.casting || vain.who instanceof Player player && !CastContext.id(player).isEmpty();
    }

    private static boolean voids(Vain vain) {
        return inWindow(vain) || vain.left > 0 && isCasting(vain);
    }

    // =========================
    // Abilities
    // =========================

    private static void cast(Vain vain, ServerLevel sl) {
        if (!inWindow(vain) && !counts(vain)) return;
        vain.window = sl.getGameTime() + WINDOW;
        undo(vain, sl);
        for (int after : new int[]{1, 5, 20}) Later.run(sl, after, () -> {
            if (VAINS.get(vain.who.getUUID()) == vain && vain.who.level() == sl) undo(vain, sl);
        });
    }

    /** What it had before this cast stays; everything newer is gone. */
    private static void undo(Vain vain, ServerLevel sl) {
        LivingEntity who = vain.who;
        for (Zone zone : Zone.near(sl, who.position(), REACH, owner -> owner == who)) if (!vain.zones.contains(zone)) zone.close();
        for (Dome.Raised dome : Dome.raisedAt(sl, who.getBoundingBox().getCenter()))
            if (dome.owner() == who && !vain.domes.contains(dome.name())) Dome.close(who, dome.name());
        if (!vain.giant && GiantForm.isGiant(who)) GiantForm.end(who);
        if (who instanceof Player player && vain.form.isEmpty() && !formOf(player).isEmpty()) Form.end(player);
        for (Mob called : sl.getEntitiesOfClass(Mob.class, AABB.ofSize(who.position(), REACH * 2, REACH * 2, REACH * 2), one -> one.tickCount <= 20 && serves(one, who))) {
            if (Construct.isConstruct(called)) Construct.end(called);
            else Dispel.unmake(called);
        }
    }

    private static boolean serves(Mob one, LivingEntity master) {
        return Marionette.isSummoned(one) && Marionette.isMarionetteOf(one, master) || master.getUUID().equals(Construct.ownerOf(one)) || master.getUUID().equals(Companion.ownerOf(one));
    }

    private static String formOf(Player player) {
        String form = Form.current(player);
        return form == null ? "" : form;
    }

    private static void remember(Vain vain) {
        LivingEntity who = vain.who;
        if (!(who.level() instanceof ServerLevel sl)) return;
        vain.zones = new HashSet<>(Zone.near(sl, who.position(), REACH, owner -> owner == who));
        vain.domes = new HashSet<>();
        for (Dome.Raised dome : Dome.raisedAt(sl, who.getBoundingBox().getCenter())) if (dome.owner() == who) vain.domes.add(dome.name());
        vain.giant = GiantForm.isGiant(who);
        if (who instanceof Player player) {
            vain.form = formOf(player);
            vain.spirituality = SoulCore.getSpirituality(player);
        }
    }

    // =========================
    // Events
    // =========================

    /** HIGHEST: nothing that would answer the blow is used up by one that comes to nothing. True: it does not land. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onInVainAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        Entity direct = event.getSource().getDirectEntity();
        if (direct instanceof Projectile shot && shot.getPersistentData().contains(SHOT_TAG)) return true;
        Vain vain = of(event.getSource().getEntity());
        if (vain == null || vain.who == victim) return false;
        if (voids(vain)) return true;
        if (direct instanceof Projectile) return false;                                 // it was in the air before
        boolean blow = Spells.isMelee(event.getSource(), victim) && !Spells.isSpellHit(victim);
        // the powers of a Beyonder are counted as they are cast; any other mob's harm is what it does (a boom, a bite, a blast)
        return (blow || !(vain.who instanceof Player) && !Beyonders.isBeyonder(vain.who)) && counts(vain);
    }

    @SubscribeEvent
    public static void onInVainShot(EntityJoinLevelEvent event) {
        if (VAINS.isEmpty() || event.getLevel().isClientSide() || event.loadedFromDisk()
                || !(event.getEntity() instanceof Projectile shot) || shot instanceof FishingHook) return;
        Vain vain = of(shot.getOwner());
        if (vain != null && (voids(vain) || counts(vain))) shot.getPersistentData().putBoolean(SHOT_TAG, true);
    }

    @SubscribeEvent
    public static void onInVainShotHits(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide() || !shot.getPersistentData().contains(SHOT_TAG)) return;
        if (shot instanceof ThrownTrident) return;                                      // somebody's: it falls, and its hit does not count
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        shot.discard();
    }

    @SubscribeEvent
    public static boolean onInVainHeal(LivingHealEvent event) {
        Vain vain = of(event.getEntity());
        return vain != null && inWindow(vain);
    }

    @SubscribeEvent
    public static void onInVainEffect(MobEffectEvent.Applicable event) {
        Vain vain = of(event.getEntity());
        if (vain != null && inWindow(vain) && event.getEffectInstance().getEffect().value().isBeneficial()) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onInVainTick(TickEvent.ServerTickEvent.Post event) {
        for (Vain vain : List.copyOf(VAINS.values())) {
            boolean window = inWindow(vain);
            boolean over = vain.left <= 0 || vain.until <= vain.who.level().getGameTime();
            if (vain.who.isRemoved() || over && !window) VAINS.remove(vain.who.getUUID(), vain);
            else if (!window) remember(vain);
        }
    }

    @SubscribeEvent
    public static void onInVainDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) end(event.getEntity());
    }

    @SubscribeEvent
    public static void onInVainLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    public static void onInVainServerStopped(ServerStoppedEvent event) {
        VAINS.clear();
    }
}
