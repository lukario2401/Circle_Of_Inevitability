package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * The Hanged Man's servants (part 3): how a soul looks and fights once it is let out. HangedManSouls keeps the list,
 * the states and the rules (a servant's death loses its soul; logout, a new dimension or losing the glove sends every
 * servant back in); this class is what HangedManSouls.Hooks.summon, dismiss and guard call (HangedManWiring).
 *
 * A servant is a spectral copy of the Beyonder it was: the same kind of mob, made a Beyonder of the same Pathway and
 * Sequence again (BeyonderMobs.make), so it fights with its own body and casts its own Pathway's abilities
 * (MobCasting); see-through and silent (Projection), but its
 * characteristic drops when it is killed (HangedManCapture.deathRule); on its owner's side and unable to hurt them
 * (a Marionette summon underneath).
 *
 *   Attack: the Marionette's own targeting (what the owner hits, what hits the owner, its own fight, the nearest monster)
 *   Guard:  Marionette.guard(mob, GUARD_RADIUS): stays by the owner, fights only what threatens them
 *
 *   HangedManSouls.setGuard(player, soulId, true);   // saves the mode; Hooks.guard switches the servant at once
 *
 * A servant that is gone without dying (its owner died, its strings were cut, it was left behind in an unloaded spot)
 * is counted back in within CHECK_EVERY ticks; one that turns up again later fades.
 *
 * Its tests: HangedManGameTests (hanged_man_servant_*).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class HangedManServants {

    /** How close a guarding servant keeps to its owner. */
    public static double GUARD_RADIUS = 4.0;
    /** How long a servant may stay out: as good as forever (it leaves when it is recalled or its owner leaves). */
    public static final int FOREVER = Integer.MAX_VALUE / 2;
    /** Ticks between checks that every servant out is still there. */
    public static final int CHECK_EVERY = 10;

    private static final String TAG = "circle_of_inevitability_hanged_servant";
    private static final String OWNER = "Owner";
    private static final String SOUL = "Soul";

    private HangedManServants() {}

    // =========================
    // Hooks (HangedManSouls)
    // =========================

    /** Hooks.summon: brings this soul out beside its owner. Null if it could not come out. */
    public static @Nullable Entity summon(ServerPlayer player, HangedManSoul soul) {
        EntityType<?> type = soul.entityType();
        if (type == null || !(player.level() instanceof ServerLevel sl)) return null;
        Vec3 feet = spotFor(player, sl, HangedManSouls.out(player).size());
        Mob mob = Projection.summon(sl, player, type, feet, player.getYRot() + 180f, FOREVER);
        if (mob == null) return null;
        if (soul.baby()) mob.setBaby(true);
        if (!soul.pathway().isEmpty()) BeyonderMobs.make(mob, soul.pathway(), soul.sequence());   // false: it comes out as the mob it was
        if (soul.name() != null && !soul.name().isEmpty() && !mob.hasCustomName()) {
            mob.setCustomName(net.minecraft.network.chat.Component.literal(soul.name()));
        }

        CompoundTag tag = new CompoundTag();
        tag.store(OWNER, UUIDUtil.CODEC, player.getUUID());
        tag.store(SOUL, UUIDUtil.CODEC, soul.id());
        mob.getPersistentData().put(TAG, tag);
        if (soul.guard()) Marionette.guard(mob, GUARD_RADIUS);

        ParticleShapes.line(sl, ParticleTypes.SOUL, HangedMan.glovePos(player), mob.position().add(0, mob.getBbHeight() * .5, 0), 4);
        sl.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(.5), mob.getZ(), 14, mob.getBbWidth() * .4, mob.getBbHeight() * .3, mob.getBbWidth() * .4, .02);
        sl.playSound(null, mob.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, .8f);
        return mob;
    }

    /** Hooks.dismiss: the servant goes back into the glove (a wisp flies home, it fades). */
    public static void dismiss(ServerPlayer player, Entity servant) {
        servant.getPersistentData().remove(TAG);
        if (servant.level() instanceof ServerLevel sl) {
            ParticleShapes.line(sl, ParticleTypes.SOUL, servant.position().add(0, servant.getBbHeight() * .5, 0), HangedMan.glovePos(player), 4);
            sl.playSound(null, servant.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, .8f, 1.3f);
        }
        if (servant instanceof Mob mob) Projection.fade(mob);
        if (!servant.isRemoved()) servant.discard();
    }

    // =========================
    // API
    // =========================

    /** Hooks.guard: the soul's mode changed while it is out; its servant switches at once. */
    public static void applyGuard(ServerPlayer player, HangedManSoul soul) {
        if (HangedManSouls.servant(player, soul) instanceof Mob mob) Marionette.guard(mob, soul.guard() ? GUARD_RADIUS : 0);
    }

    /** True for a Hanged Man servant (anyone's), by its own mark. */
    public static boolean isServant(Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    /** The soul a servant came from, by its own mark (null: none). */
    public static @Nullable UUID soulOf(Entity entity) {
        return isServant(entity) ? entity.getPersistentData().getCompoundOrEmpty(TAG).read(SOUL, UUIDUtil.CODEC).orElse(null) : null;
    }

    // =========================
    // Internals
    // =========================

    /** A fan of spots around the owner, two blocks out: the first in front, then left and right of it. */
    private static Vec3 spotFor(ServerPlayer player, ServerLevel sl, int index) {
        int side = (index % 2 == 0 ? 1 : -1) * ((index + 1) / 2);
        double rad = Math.toRadians(player.getYRot() + side * 35f);
        double out = 2.0 + (index / 10) * 1.2;
        Vec3 spot = player.position().add(-Math.sin(rad) * out, .5, Math.cos(rad) * out);
        return Spells.groundAt(player, sl, spot);
    }

    // =========================
    // Events
    // =========================

    /** Soul wisps when it dies (HangedManSouls loses the soul and tells its owner). */
    @SubscribeEvent
    public static void onHangedServantDeath(LivingDeathEvent event) {
        LivingEntity body = event.getEntity();
        if (!(body.level() instanceof ServerLevel sl) || !isServant(body)) return;
        sl.sendParticles(ParticleTypes.SOUL, body.getX(), body.getY(.5), body.getZ(), 24, body.getBbWidth() * .5, body.getBbHeight() * .4, body.getBbWidth() * .5, .06);
        sl.playSound(null, body.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2f, .5f);
    }

    /** A servant its owner no longer counts as out fades (left behind, then loaded again). Soul wisps on the rest. */
    @SubscribeEvent
    public static void onHangedServantTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl) || !isServant(mob)) return;
        if (mob.tickCount % CHECK_EVERY != 0) return;
        if (!HangedManSouls.isServant(mob)) {
            mob.getPersistentData().remove(TAG);
            Projection.fade(mob);
            if (!mob.isRemoved()) mob.discard();
            return;
        }
        if (mob.tickCount % 40 == 0)
            sl.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(.7), mob.getZ(), 1, mob.getBbWidth() * .3, mob.getBbHeight() * .2, mob.getBbWidth() * .3, .01);
    }

    /** Twice a second: a soul whose servant is gone without dying is back in the glove. */
    @SubscribeEvent
    public static void onHangedServantOwnerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % CHECK_EVERY == 0 && player.isAlive()) sweep(player);
    }

    /** Every soul out whose servant is gone without dying (or whose strings were cut) is counted back in. Returns how many. */
    public static int sweep(ServerPlayer player) {
        int back = 0;
        for (HangedManSoul soul : HangedManSouls.out(player)) {
            Entity servant = HangedManSouls.servant(player, soul);
            if (servant != null && servant.isAlive() && Marionette.isSummoned(servant)) continue;
            if (servant != null && !servant.isRemoved()) dismiss(player, servant);   // its strings were cut: it fades
            if (HangedManSouls.back(player, soul.id())) back++;
        }
        return back;
    }
}
