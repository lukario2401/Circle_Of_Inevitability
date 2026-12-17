package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * Danger Intuition (Fool pathway, Sequence 9; part 4 of /mnt/project-files/fool/CONTRACT.md). Passive: nothing to cast.
 *
 * The warning: a moment before something lands (a shot on course for you, a bow drawn at you, a creeper's fuse burning,
 * a foe closing from where you aren't looking; combat/Threats finds them), your spirit prickles. Only you notice: a
 * line over the hotbar says what and from where ("A shot comes from behind you"), a high chime sounds for you alone and
 * a few pale sparks show you the threat. The same threat warns again only after WARN_AGAIN_TICKS.
 *
 * The backflip: when a blow or a shot would land, you sometimes flip back out of its way (combat/Dodge.leap: to a safe
 * landing spot, never off a ledge or into a wall). The hit is cancelled whole: no damage, no knockback. Right after a
 * warning the chance is WARNED_DODGE_CHANCE, otherwise BASE_DODGE_CHANCE; then it rests DODGE_COOLDOWN_TICKS. A blast is
 * only ever dodged right after a warning (you knew the fuse was burning). Never dodged: /kill, the void, falls, fire and
 * other hits with nobody behind them, the mask's own price, or a blow inside the hurt time (the game shrugs most of it
 * off anyway). Cornered, riding or held in place you can't flip, and the hit lands as usual (the rest is not spent).
 *
 * Works while the Fool's mask works for you (the boon's worksFor: worn, at the corruption level its Sequence needs);
 * Fool registers it (.boon(FoolDangerIntuition.BOON)). Melee is caught on
 * LivingAttackEvent here; shots through the boon's deflects hook (the shot flies on past). Chances scale with
 * Wielder.strength().
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FoolDangerIntuition implements UniquenessBoon {
    public static final FoolDangerIntuition BOON = new FoolDangerIntuition();

    /** Its place in the Fool pathway: the corruption level it needs is the one an ability of this Sequence needs. */
    public static final int SEQUENCE = 9;

    // ---- the warning
    /** Ticks between two looks for danger (a shot crosses about 10 blocks in that time at full draw). */
    public static final int SENSE_EVERY_TICKS = 4;
    /** How far it feels danger (blocks). */
    public static final double SENSE_RANGE = 24;
    /** How far ahead it feels a shot coming (ticks). */
    public static final int SENSE_AHEAD_TICKS = 20;
    /** The same threat warns again only after this long; a different one after NEW_WARNING_TICKS. */
    public static final int WARN_AGAIN_TICKS = 40, NEW_WARNING_TICKS = 8;
    /** How long after a warning the next dodge counts as warned. */
    public static final int WARNED_TICKS = 40;
    /** The warning line's colour: pale spirit-grey. */
    public static final int WARNING_RGB = 0xD8D8E6;

    // ---- the backflip
    /** Chance a blow or shot is dodged: unwarned, and right after a warning. Multiplied by Wielder.strength(). */
    public static final float BASE_DODGE_CHANCE = .15f, WARNED_DODGE_CHANCE = .45f;
    /** Rest after a dodge (ticks). */
    public static final int DODGE_COOLDOWN_TICKS = 20 * 4;
    /** How far the flip carries you (blocks) and its upward speed. */
    public static final double FLIP_DISTANCE = 3.0, FLIP_LIFT = .45;
    /** A blow that falls while the hurt time is above this is not rolled (vanilla ignores most of it). */
    public static final int HURT_TIME_SKIP = 10;

    // ---- saved per player (Wielder.state)
    static final String DODGE_READY = "fool_danger_dodge_ready", WARNED_UNTIL = "fool_danger_warned_until",
            LAST_WARNING = "fool_danger_last_warning", LAST_SOURCE = "fool_danger_last_source";

    private FoolDangerIntuition() {}

    // =========================
    // The boon
    // =========================

    @Override
    public int minLevel() {
        return Fool.gate(SEQUENCE);
    }

    @Override
    public boolean worksFor(Wielder w) {
        return UniquenessBoon.super.worksFor(w) && w.corruptionLevel() >= w.uniqueness().requiredLevel(SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Danger Intuition: a moment before a shot, a drawn bow, a lit fuse or an unseen blow reaches you, "
                + "your spirit warns you (only you notice). Sometimes you backflip out of the way of a blow or a shot, "
                + "far more often right after a warning.");
    }

    @Override
    public boolean deflects(Wielder w, Projectile shot) {
        ServerPlayer player = w.player();
        if (Dodge.dodged(player, shot)) return true;                     // already flipped away from this one
        if (shot.getOwner() == player) return false;
        return dodgeShot(w, shot, player.getRandom().nextFloat());
    }

    // =========================
    // The warning
    // =========================

    @SubscribeEvent
    public static void onFoolDangerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        if (player.tickCount % SENSE_EVERY_TICKS != 0 || player.isSpectator()) return;
        Wielder w = wielderOf(player);
        if (w != null) BOON.sense(w, sl);
    }

    /** Looks for danger once and warns of the most urgent threat if it is new. Returns it (null: nothing, or already warned). */
    Threats.@Nullable Threat sense(Wielder w, ServerLevel sl) {
        ServerPlayer player = w.player();
        Threats.Threat threat = Threats.first(player, sl, SENSE_RANGE, SENSE_AHEAD_TICKS);
        if (threat == null) return null;
        long now = sl.getGameTime();
        boolean warnedBefore = w.state().contains(LAST_WARNING);         // never warned: no wait (even at game time 0)
        long last = w.state().getLongOr(LAST_WARNING, 0L);
        boolean same = w.state().getIntOr(LAST_SOURCE, -1) == threat.source().getId();
        if (warnedBefore && now - last < (same ? WARN_AGAIN_TICKS : NEW_WARNING_TICKS)) {
            w.state().putLong(WARNED_UNTIL, now + WARNED_TICKS);         // still feeling it: the guard stays up
            return null;
        }
        w.state().putLong(LAST_WARNING, now);
        w.state().putInt(LAST_SOURCE, threat.source().getId());
        w.state().putLong(WARNED_UNTIL, now + WARNED_TICKS);
        warn(w, threat);
        return threat;
    }

    /** True for a short while after a warning (the next dodge is likelier). */
    boolean warned(Wielder w) {
        return w.level().getGameTime() < w.state().getLongOr(WARNED_UNTIL, 0L);
    }

    private static void warn(Wielder w, Threats.Threat threat) {
        ServerPlayer player = w.player();
        Component where = Threats.side(player, threat.from());
        String what = switch (threat.kind()) {
            case SHOT -> "Something flies at you from ";
            case AIMED -> "Someone takes aim at you from ";
            case FUSE -> "A fuse burns ";
            case CLOSING -> "Something closes in ";
        };
        String place = where.getString();
        if (threat.kind() == Threats.Kind.SHOT || threat.kind() == Threats.Kind.AIMED)
            place = place.replace("in front of you", "ahead").replace("behind you", "behind").replace("to your ", "the ")
                    .replace("above you", "above").replace("below you", "below");
        player.sendOverlayMessage(Component.literal("Danger Intuition: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(what + place + ".").withStyle(style -> style.withColor(WARNING_RGB).withItalic(true))));
        w.hear(SoundEvents.AMETHYST_BLOCK_CHIME, .7f, 1.9f);
        Entity source = threat.source();
        Vec3 at = source.getBoundingBox().getCenter();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            ParticleShapes.spawnFor(player, ParticleTypes.END_ROD,
                    at.add(Math.cos(a) * .4, .3, Math.sin(a) * .4), new Vec3(0, .02, 0));
        }
    }

    // =========================
    // The backflip
    // =========================

    @SubscribeEvent
    public static boolean onFoolDangerAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return false;
        if (event.getSource().getDirectEntity() instanceof Projectile) return false;   // shots: deflects(...)
        Wielder w = wielderOf(player);
        return w != null && BOON.dodgeBlow(w, sl, event.getSource(), player.getRandom().nextFloat());
    }

    /** Rolls a dodge of a blow with 'roll' (0..1, lower dodges): true when they flipped clear (the hit is cancelled). */
    boolean dodgeBlow(Wielder w, ServerLevel sl, DamageSource source, float roll) {
        ServerPlayer player = w.player();
        if (!Dodge.catchable(source) || source.is(w.uniqueness().damageType())) return false;
        boolean warned = warned(w);
        if (source.is(DamageTypeTags.IS_EXPLOSION) && !warned) return false;
        if (!mayDodge(w, warned, roll)) return false;
        Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        Vec3 from = attacker != null ? attacker.position() : source.getSourcePosition();
        Vec3 away = from == null ? Spells.flatLook(player).scale(-1) : Dodge.awayFrom(player, from);
        return flip(w, sl, away);
    }

    /** Rolls a dodge of a shot with 'roll': true when they flipped across its path (it flies on past). */
    boolean dodgeShot(Wielder w, Projectile shot, float roll) {
        ServerPlayer player = w.player();
        if (!mayDodge(w, warned(w), roll)) return false;
        Vec3 away = Dodge.acrossShot(shot, player.getRandom().nextBoolean());
        if (away.lengthSqr() < 1.0E-6 && shot.getOwner() != null) away = Dodge.awayFrom(player, shot.getOwner().position());
        if (!flip(w, w.level(), away)) return false;
        Dodge.remember(player, shot);
        return true;
    }

    private boolean mayDodge(Wielder w, boolean warned, float roll) {
        if (w.player().invulnerableTime > HURT_TIME_SKIP || !w.isReady(DODGE_READY)) return false;
        return roll < (warned ? WARNED_DODGE_CHANCE : BASE_DODGE_CHANCE) * w.strength();
    }

    private boolean flip(Wielder w, ServerLevel sl, Vec3 away) {
        ServerPlayer player = w.player();
        Vec3 before = player.position();
        if (!Dodge.leap(player, sl, away, FLIP_DISTANCE, FLIP_LIFT)) return false;
        w.cooldown(DODGE_READY, DODGE_COOLDOWN_TICKS);
        w.state().putLong(WARNED_UNTIL, 0L);
        flipFx(sl, player, before);
        return true;
    }

    private static void flipFx(ServerLevel sl, ServerPlayer player, Vec3 before) {
        // a pale arc where the body went over, a puff of gray where it stood, a whisk of cloth
        sl.sendParticles(ParticleTypes.POOF, before.x, before.y + .6, before.z, 8, .25, .3, .25, .02);
        Vec3 dir = player.getDeltaMovement().multiply(1, 0, 1);
        dir = dir.lengthSqr() < 1.0E-6 ? Spells.flatLook(player).scale(-1) : dir.normalize();
        for (int i = 0; i <= 8; i++) {
            double t = i / 8.0, angle = Math.PI * t;
            Vec3 p = before.add(dir.scale(t * FLIP_DISTANCE * .6)).add(0, 1 + Math.sin(angle) * 1.1, 0);
            sl.sendParticles(ParticleTypes.WHITE_ASH, p.x, p.y, p.z, 2, .05, .05, .05, 0);
        }
        Spells.sound(sl, before, SoundEvents.PLAYER_ATTACK_SWEEP, .7f, 1.7f);
        player.sendOverlayMessage(Component.literal("Danger Intuition: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("you flip back out of the way.").withStyle(style -> style.withColor(WARNING_RGB).withItalic(true))));
    }

    // =========================
    // Who has it
    // =========================

    /** The Wielder this boon works for on 'player' now (the Fool's mask, worn, at the right level), or null. */
    static @Nullable Wielder wielderOf(ServerPlayer player) {
        for (var boon : Uniquenesses.boons(player)) if (boon.getValue() == BOON) return boon.getKey();
        return null;
    }
}
