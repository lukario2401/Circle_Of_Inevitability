package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slipped Through, a PANTS-form passive of the unsealed Door (part 5, /mnt/project-files/door-unsealed/CONTRACT.md):
 * a quarter of the melee blows aimed at the bearer pass through a small door that opens where they would land, and
 * miss. No damage, no knockback, nothing the blow would have done.
 *
 * Melee means a blow from the one swinging it: a player's or a mob's attack, a sting, a mace smash. Arrows, spells,
 * explosions, fire, falls and thorns are never melee (Returned to Sender, part 6, has projectiles). A spell that deals
 * its damage as a player attack (Spells.isSpellHit) is a spell, not a swing.
 *
 * Rests while the form swaps (DoorPantsStats.swapping), and in the Spirit World, where nothing lands anyway. A blow
 * that falls in the bearer's hurt time (and so would mostly be shrugged off by the game) isn't rolled, so a crowd of
 * mobs doesn't fill the air with doors that change nothing.
 *
 * The look: a small door of starlight flickers open between the bearer and the attacker and snaps shut, a few motes
 * spill through, and the Key Of Stars' slip sound plays; the attacker hears their swing hit nothing.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorSlipped {

    /** The share of melee blows that slip through. */
    public static final float CHANCE = 0.25f;
    /** Above this much hurt time left, a blow is the game's to shrug off: no roll. */
    static final int HURT_TIME_SKIP = 10;

    private static final int DOOR_COLOR = 0xFFFFE6B0;          // DoorTeleportFx.DOOR_GOLD
    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.07f).endSize(0.015f).sizeRandom(0.4f)
            .lifetime(16, 8).gravity(-0.01f).friction(0.9f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFF0C8).endColor(0x00FFD98A)
            .size(0.1f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(12, 6).gravity(0f).friction(0.9f).glow().spin(10f).randomRotation();

    /** Tests: force the next rolls for a player (true = slips). */
    static final Map<UUID, Boolean> TEST_ROLL = new ConcurrentHashMap<>();

    private DoorSlipped() {}

    // =========================
    // The rules
    // =========================

    /** True for a melee blow on this victim: a swing by the one dealing it, not a shot, a spell, a blast or the world. */
    public static boolean isMelee(DamageSource source, LivingEntity victim) {
        if (source == null) return false;
        Entity direct = source.getDirectEntity(), cause = source.getEntity();
        if (!(direct instanceof LivingEntity attacker) || cause != attacker || attacker == victim) return false;
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.THORNS)) return false;
        if (!(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.is(DamageTypes.STING) || source.is(DamageTypes.MACE_SMASH))) return false;
        return victim == null || !Spells.isSpellHit(victim);
    }

    /** True if this blow could slip through on this bearer (everything but the roll). */
    public static boolean canSlip(ServerPlayer victim, DamageSource source) {
        return victim != null && victim.isAlive() && !victim.isSpectator()
                && DoorPantsStats.wearing(victim) && !DoorPantsStats.swapping(victim)
                && !DoorHidden.isHidden(victim)
                && victim.invulnerableTime <= HURT_TIME_SKIP
                && isMelee(source, victim);
    }

    /** One roll: true a quarter of the time. */
    static boolean roll(ServerPlayer victim) {
        Boolean forced = TEST_ROLL.get(victim.getUUID());
        if (forced != null) return forced;
        return victim.getRandom().nextFloat() < CHANCE;
    }

    // =========================
    // The event
    // =========================

    /** The blow passes through a small door: cancelled before it lands (no damage, no knockback, no on-hit effects). */
    @SubscribeEvent
    public static boolean onDoorSlippedAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || victim.level().isClientSide()) return false;
        return trySlip(victim, event.getSource());
    }

    /** Rolls this blow on this bearer; true (and the door flickers) when it slips through. */
    static boolean trySlip(ServerPlayer victim, DamageSource source) {
        if (!canSlip(victim, source) || !roll(victim)) return false;
        slipFx(victim, (LivingEntity) source.getDirectEntity());
        return true;
    }

    @SubscribeEvent
    public static void onDoorSlippedLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TEST_ROLL.remove(event.getEntity().getUUID());
    }

    // =========================
    // The look
    // =========================

    /** A small door flickers open between them and snaps shut; the blow goes through it into nothing. */
    static void slipFx(ServerPlayer victim, LivingEntity attacker) {
        if (!(victim.level() instanceof ServerLevel sl)) return;
        Vec3 toward = attacker.position().subtract(victim.position()).multiply(1, 0, 1);
        if (toward.lengthSqr() < 1.0e-4) toward = victim.getLookAngle().multiply(1, 0, 1);
        if (toward.lengthSqr() < 1.0e-4) toward = new Vec3(0, 0, 1);
        toward = toward.normalize();
        // the door stands half a block out toward the attacker, its face toward them
        Vec3 foot = victim.position().add(toward.scale(0.55)).add(0, victim.getBbHeight() * 0.15, 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-toward.x, toward.z));
        float size = 0.75f + sl.getRandom().nextFloat() * 0.1f;

        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(DOOR_COLOR).scale(size).lifetime(11).fade(1, 5)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(2, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(9, ModelFx.pose().scale(0.85f).alpha(0.6f), Ease.IN);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).lifetime(11).fade(1, 5)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(2, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(4, ModelFx.pose().yaw(-95f), Ease.OUT)          // flung open as the blow comes
                .key(7, ModelFx.pose().yaw(-95f))
                .key(9, ModelFx.pose().yaw(0f), Ease.IN);            // and slammed on it
        ParticleShapes.model(sl, frame, foot, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, foot, yaw, 0f, 0f);

        Vec3 middle = foot.add(0, 0.7 * size, 0);
        ParticleShapes.burst(sl, MOTE, middle, 7, 0.02, 0.07);
        ParticleShapes.burst(sl, TWINKLE, middle, 3, 0.03, 0.08);

        Spells.sound(sl, victim.position(), ModSounds.STARS_SLIP_FREE.get(), 0.7f, 1.25f + sl.getRandom().nextFloat() * 0.2f);
        Spells.sound(sl, attacker.position(), SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.6f, 1.0f);
    }
}
