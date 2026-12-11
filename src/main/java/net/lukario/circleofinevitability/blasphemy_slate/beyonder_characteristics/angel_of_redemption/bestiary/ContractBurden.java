package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a Contract leaves on you for as long as it holds (and a day after it is annulled). One list for every creature,
 * like ArtifactDrawback, so a new creature reuses any of them.
 *
 * 'weight' is how hard it bites: 1 normally, 2 for a Contractee's 4th and 5th Contracts, less while sealed artifact
 * suppression (Suppression, "angel_of_redemption_contracts") or Mental Compression holds it back. Every burden scales its
 * chance or amount by it. Most work once a second (second); the ones that answer a hit, a bed, a cast, a shot or a
 * heal are read from AngelOfRedemptionContracts' events through the methods below.
 *
 * To add one: a constant with its words, then its effect in second(...) or in the hook it needs.
 */
public enum ContractBurden {
    NOCTURNAL("Nocturnal: Weakness I in daylight"),
    SKITTISH("Skittish: 30% more knockback on you"),
    STICKY("Sticky: always 5% slower"),
    INSOMNIA("Insomnia: beds will not let you sleep"),
    SHORT_FUSE("Short Fuse: every third heavy hit you take sets off a small blast that hurts you too"),
    WATER_SHY("Water-shy: rain and water hurt 1 every 2 seconds"),
    EMBER_HUNGER("Ember Hunger: hunger drains 50% faster"),
    SORROW("Sorrow: a hit has a 20% chance to slow you for 3 seconds"),
    SHOW_OFF("Urge to Show Off: every cast makes you glow for 5 seconds"),
    RESTLESS_WIND("Restless Wind: your arrows and thrown things drift"),
    SPIRITUALITY_DRAIN("Spirituality Drain: 10% less max spirituality"),
    BONE_DRY("Bone-dry: natural regeneration 25% slower"),
    LANDBOUND("Landbound: 10 minutes dry gives Weakness I until you swim"),
    DEEP_LISTENS("The Deep Listens: sprinting or casting in low light gives Darkness for 3 seconds"),
    LOVELESS("Loveless: animals never breed for you");

    private final String words;

    ContractBurden(String words) {
        this.words = words;
    }

    public String words() { return words; }

    /** The burden's short name ("Nocturnal"). */
    public String title() {
        int colon = words.indexOf(':');
        return colon < 0 ? words : words.substring(0, colon);
    }

    // =========================
    // Once a second
    // =========================

    private static final String DRY_SINCE = "eternal_aeon_landbound_dry";
    private static final int LANDBOUND_TICKS = 12000;

    public void second(ServerPlayer p, ServerLevel sl, double weight) {
        if (weight <= 0) return;
        switch (this) {
            case NOCTURNAL -> { if (Spells.inDaylight(sl, p.blockPosition())) keep(p, MobEffects.WEAKNESS, 0, weight); }
            case STICKY -> { if (p.getRandom().nextDouble() < weight * 0.5) keep(p, MobEffects.SLOWNESS, 0, 1); }
            case WATER_SHY -> {
                if (p.isInWaterOrRain() && p.tickCount % 40 < 20) Spells.strikeTrue(p, p, (float) Math.max(0.5, weight));
            }
            case EMBER_HUNGER -> p.causeFoodExhaustion((float) (0.05 * weight));
            case SPIRITUALITY_DRAIN -> {
                float cap = (float) (Beyonder.maxSpirituality(p) * (1 - 0.10 * weight));
                if (SoulCore.getSpirituality(p) > cap) SoulCore.setSpiritualityQuietly(p, cap);
            }
            case LANDBOUND -> {
                var data = p.getPersistentData();
                if (p.isInWater()) { data.remove(DRY_SINCE); p.removeEffect(MobEffects.WEAKNESS); return; }
                long since = data.getLongOr(DRY_SINCE, 0L);
                if (since == 0L) data.putLong(DRY_SINCE, sl.getGameTime());
                else if (sl.getGameTime() - since > LANDBOUND_TICKS / weight) keep(p, MobEffects.WEAKNESS, 0, 1);
            }
            case DEEP_LISTENS -> {
                if (p.isSprinting() && sl.getMaxLocalRawBrightness(p.blockPosition()) < 7 && p.getRandom().nextDouble() < weight)
                    p.addEffect(SideEffect.quiet(MobEffects.DARKNESS, 60, 0));
            }
            default -> {}
        }
    }

    private static void keep(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int level, double weight) {
        p.addEffect(SideEffect.quiet(effect, weight >= 2 ? 60 : 30, weight >= 2 ? level + 1 : level));
    }

    // =========================
    // Hooks
    // =========================

    /** Knockback on you is multiplied by this. */
    public float knockback(double weight) {
        return this == SKITTISH ? (float) (1 + 0.3 * weight) : 1f;
    }

    /** You took a hit of 'amount' (after armor): what the burden does about it. */
    public void hit(ServerPlayer p, ServerLevel sl, float amount, double weight) {
        if (weight <= 0) return;
        if (this == SORROW && p.getRandom().nextDouble() < 0.2 * weight) {
            p.addEffect(SideEffect.quiet(MobEffects.SLOWNESS, 60, 0));
            weighs(p, sl);
        }
        if (this == SHORT_FUSE && amount >= 4f) {
            var data = p.getPersistentData();
            int heavy = data.getIntOr("eternal_aeon_short_fuse", 0) + 1;
            if (heavy >= 3) {
                heavy = 0;
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
                Spells.sound(sl, p.position(), net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.3f);
                weighs(p, sl);
                for (LivingEntity near : Spells.enemiesAround(p, sl, p.position(), 3)) Spells.strike(p, near, 3f);
                Spells.strikeTrue(p, p, (float) (2 * weight));
            }
            data.putInt("eternal_aeon_short_fuse", heavy);
        }
    }

    /** A burden weighing on you, seen and heard (a crack, a few scraps of the torn script, a dull chain). */
    static void weighs(ServerPlayer p, ServerLevel sl) {
        AngelOfRedemptionFx.cracks(sl, p.position().add(0, p.getBbHeight() * 0.6, 0), AngelOfRedemptionFx.GRAY_AMBER, 3, 0.3);
        AngelOfRedemptionFx.sound(sl, p.position(), "burden", 0.6f, 1f);
    }

    /** You cast an ability. */
    public void cast(ServerPlayer p, ServerLevel sl, double weight) {
        if (weight <= 0) return;
        if (this == SHOW_OFF) p.addEffect(SideEffect.quiet(MobEffects.GLOWING, (int) (100 * weight), 0));
        if (this == DEEP_LISTENS && sl.getMaxLocalRawBrightness(p.blockPosition()) < 7)
            p.addEffect(SideEffect.quiet(MobEffects.DARKNESS, 60, 0));
    }

    /** Refuses a bed. */
    public boolean refusesSleep() { return this == INSOMNIA; }

    /** Refuses breeding animals. */
    public boolean refusesLove() { return this == LOVELESS; }

    /** How much your shots drift (0 = none), in blocks per tick of sideways speed. */
    public double drift(double weight) { return this == RESTLESS_WIND ? 0.08 * weight : 0; }

    /** A natural heal of yours is multiplied by this. */
    public float naturalHeal(double weight) { return this == BONE_DRY ? (float) Math.max(0, 1 - 0.25 * weight) : 1f; }
}
