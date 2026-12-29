package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Hunter's survival knowledge (Sequence 9), wheel 1 (Hunt). Both grow with the pathway: their numbers are read
 * by Sequence from the arrays below (index = Sequence, 0 strongest .. 9 weakest), so a retune is one array.
 *
 *   Poisoned Edge   "poisons to smear their weapons with": the next hits poison and slow (status/WeaponCoat).
 *   Field Dressing  "potential hemostatic medicine when injured": a heal that also cleans wounds; stronger at every
 *                   Sequence, and from War Bishop (3) it dresses the allies near you too.
 */
public final class RedPriestPathwayHunt {

    // =========================
    // Poisoned Edge (Sequence 9)
    // =========================
    static final int POISON_SEQUENCE = 9;
    static final int POISON_COST = LowSequenceCosts.SEQ9_HEAVY;
    static final String POISON_COAT = "conqueror_poisoned_edge";
    static final int POISON_LASTS = 20 * 60;               // the coat dries after this long, used or not
    //                                      Seq:  0   1   2   3   4   5   6   7   8   9
    static final int[] POISON_HITS =            {16, 14, 13, 12, 11, 10,  9,  8,  7,  6};
    static final int[] POISON_LEVEL =           { 3,  3,  2,  2,  2,  1,  1,  1,  0,  0};  // 0 = Poison I
    static final int POISON_TICKS = 100;
    static final float[] POISON_EXTRA =         {14, 12, 10,  8,  6,  5,  4,  3,  2,  1};  // added to each coated hit
    static final int POISON_SLOW_TICKS = 60;
    static final int POISON_WITHER_FROM = 5;               // from Reaper (5) the poison also rots (Wither I)

    // =========================
    // Field Dressing (Sequence 9)
    // =========================
    static final int DRESSING_SEQUENCE = 9;
    static final int DRESSING_COST = LowSequenceCosts.SEQ9_HEAVY;
    //                                      Seq:  0     1     2     3     4     5     6     7     8     9
    static final float[] DRESSING_SHARE =       {.60f, .55f, .50f, .45f, .40f, .35f, .30f, .25f, .20f, .15f};  // of max health
    static final float DRESSING_LEAST = 3f;                // never less than this
    static final int DRESSING_REGEN_FROM = 7;              // Pyromaniac (7): then Regeneration for a while
    static final int DRESSING_REGEN_TICKS = 100;
    static final int DRESSING_FIRE_FROM = 4;               // Iron-blooded Knight (4): it also puts out your fire
    static final int DRESSING_ALLIES_FROM = 3;             // War Bishop (3): allies this close are dressed too
    static final double DRESSING_ALLY_RANGE = 8.0;
    static final float DRESSING_ALLY_SHARE = 0.5f;         // ...for this share of your heal

    private static final ParticleFx POISON_DRIP = ParticleFx.of("fx/glow")
            .color(0xFF78D246).endColor(0x00305A1E)
            .size(0.06f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(0.04f).friction(0.95f);
    private static final ParticleFx HERB_LEAF = ParticleFx.of("fx/flake")
            .color(0xFF5AAA50).endColor(0x00286028)
            .size(0.1f).endSize(0.04f).sizeRandom(0.4f)
            .lifetime(22, 10).gravity(0.02f).friction(0.9f).randomRotation();

    private RedPriestPathwayHunt() {}

    static int seq(LivingEntity player) {
        return Math.max(0, Math.min(9, SoulCore.getSequence((net.minecraft.world.entity.player.Player) player)));
    }

    static Result poisonedEdge(ServerPlayer player, ServerLevel sl) {
        int s = seq(player);
        int level = POISON_LEVEL[s];
        float extra = POISON_EXTRA[s];
        boolean rots = s <= POISON_WITHER_FROM;
        WeaponCoat.arm(player, POISON_COAT, POISON_HITS[s], POISON_LASTS, (attacker, target, amount, level2) -> {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, level));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, POISON_SLOW_TICKS, 0));
            if (rots) target.addEffect(new MobEffectInstance(MobEffects.WITHER, POISON_TICKS, 0));
            Vec3 wound = target.getBoundingBox().getCenter();
            ParticleShapes.burst(level2, POISON_DRIP, wound, 10, 0.04, 0.3);
            ParticleShapes.burst(level2, RedPriestPathwayLooks.POISON, wound, 8, 0.05, 0.15);
            ParticleShapes.burst(level2, RedPriestPathwayLooks.FUMES, wound, 4, 0.01, 0.03);
            RedPriestPathwayLooks.say(level2, wound, "poison_hit", 0.7f, 0.9f + level2.getRandom().nextFloat() * 0.3f);
            return amount + extra;
        });
        Vec3 hand = SpellFx.handOf(player, sl);
        ParticleShapes.burst(sl, POISON_DRIP, hand, 16, 0.03, 0.15);
        for (int i = 0; i < 6; i++) {                       // drops running down the blade, a little at a time
            Later.run(sl, i * 3, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                Vec3 h = SpellFx.handOf(player, sl);
                if (h == null) return;
                ParticleShapes.spawn(sl, RedPriestPathwayLooks.POISON, h.add(0, 0.1, 0), new Vec3(0, -0.05, 0));
                ParticleShapes.burst(sl, RedPriestPathwayLooks.FUMES, h, 1, 0.005, 0.02);
            });
        }
        RedPriestPathwayLooks.say(sl, player.position(), "poison_coat", 0.9f, 1f);
        player.sendOverlayMessage(Component.literal("Your edge is poisoned: " + POISON_HITS[s] + " hits."));
        return Result.DONE;
    }

    static Result fieldDressing(ServerPlayer player, ServerLevel sl) {
        int s = seq(player);
        boolean hurt = player.getHealth() < player.getMaxHealth() || Bleeding.isBleeding(player)
                || player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.WITHER)
                || (s <= DRESSING_FIRE_FROM && player.isOnFire());
        boolean allies = s <= DRESSING_ALLIES_FROM
                && Spells.alliesAround(player, sl, player.position(), DRESSING_ALLY_RANGE).stream()
                .anyMatch(ally -> ally != player && ally.getHealth() < ally.getMaxHealth());
        if (!hurt && !allies) {
            player.sendOverlayMessage(Component.literal("You have no wounds to dress."));
            return Result.REFUSED;
        }
        float heal = Math.max(DRESSING_LEAST, player.getMaxHealth() * DRESSING_SHARE[s]);
        dress(player, sl, heal, s);
        if (s <= DRESSING_ALLIES_FROM) {
            for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), DRESSING_ALLY_RANGE)) {
                if (ally != player) dress(ally, sl, Math.max(DRESSING_LEAST, ally.getMaxHealth() * DRESSING_SHARE[s] * DRESSING_ALLY_SHARE), s);
            }
        }
        RedPriestPathwayLooks.say(sl, player.position(), "dressing", 1f, 1f);
        return Result.DONE;
    }

    private static void dress(LivingEntity who, ServerLevel sl, float heal, int s) {
        Healing.apply(who, heal);
        who.removeEffect(MobEffects.POISON);
        who.removeEffect(MobEffects.WITHER);
        Bleeding.remove(who);
        if (s <= DRESSING_REGEN_FROM) who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, DRESSING_REGEN_TICKS, s <= 2 ? 1 : 0));
        if (s <= DRESSING_FIRE_FROM) who.clearFire();
        Vec3 middle = who.getBoundingBox().getCenter();
        ParticleShapes.burst(sl, HERB_LEAF, middle, 14, 0.05, 0.4);
        ParticleShapes.spiral(sl, RedPriestPathwayLooks.LINEN, who.position().add(0, 0.9, 0), 2, 16, 0.3, 0.8, 1.5, 0.08);
        ParticleShapes.burst(sl, RedPriestPathwayLooks.LEAF, middle, 8, 0.04, 0.12);
        SpellFx.risingRings(sl, who.position(), 0.6, 1.8, 2, 0x9070D060);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, middle.x, middle.y + 0.8, middle.z, 2, 0.3, 0.1, 0.3, 0);
    }

    /** The hover text, with what it does at the player's own Sequence. */
    static String dressingDescription(ServerPlayer player) {
        String base = "Dress your wounds with wild herbs: heal and stop poison, rot and bleeding.";
        if (player == null) return base + " It heals more at every Sequence; from Pyromaniac it adds Regeneration, from Iron-blooded Knight it puts out fire, from War Bishop it dresses allies near you too.";
        int s = seq(player);
        String now = " Now: " + Math.round(DRESSING_SHARE[s] * 100) + "% of your health";
        if (s <= DRESSING_REGEN_FROM) now += ", Regeneration";
        if (s <= DRESSING_FIRE_FROM) now += ", puts out fire";
        if (s <= DRESSING_ALLIES_FROM) now += ", allies near you too";
        return base + now + ".";
    }
}
