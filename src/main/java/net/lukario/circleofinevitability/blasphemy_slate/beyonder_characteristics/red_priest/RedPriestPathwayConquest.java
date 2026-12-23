package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.RedPriestPathwayFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Offering;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Conquered;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

import static net.lukario.circleofinevitability.particles.fx.ModelFx.pose;

/**
 * The Conqueror (Sequence 1) and the Red Priest (Sequence 0), wheel 7 (Conquest), beside the spear's abilities.
 * At Sequence 1 the flames burn violet.
 *
 *   Puppets into Soldiers     "Conquer inanimate objects to turn them into soldiers": the items lying near you rise as
 *                             shadow soldiers (metal makes stronger ones); with too few, earth puppets crawl out.
 *   Spear of Destruction      Cull's "qualitative transformation": a THROWN spear (not the scythe) that wrecks what it
 *                             hits and the area round it; on a found weak point (Weakness Investigation) it is death.
 *   Heaven-piercing Sword     flames gather into a vortex in the sky and fall as a colossal sword.
 *   Self-Sacrifice            sacrifice yourself for a burst of power, paid in blood, then burned out for a while.
 *   Conquer the Sealed (0)    sealed artifacts enter a Conquered state: their downsides stop for a while
 *                             (item/artifacts/Conquered, which every artifact's downsides already ask).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RedPriestPathwayConquest {

    static final int CONQUEROR = 1, RED_PRIEST = 0;
    static final int VIOLET = 0xFFB070FF;

    // Puppets into Soldiers
    static final int PUPPETS_COST = 25000;
    static final double PUPPETS_REACH = 12;
    static final int PUPPETS_MOST = 8, PUPPETS_LEAST = 3;   // at most this many from items; earth fills up to the least
    static final int PUPPETS_TICKS = 20 * 60;

    // Spear of Destruction
    static final int DESTRUCTION_COST = 35000;
    static final double DESTRUCTION_SPEED = 2.6, DESTRUCTION_RANGE = 64, DESTRUCTION_RADIUS = 6;
    static final float DESTRUCTION_DAMAGE = 220f, DESTRUCTION_BLAST = 90f;
    static final float DESTRUCTION_BOSS_WEAK = 2.5f;        // a boss on a found weak point takes this times the damage

    // Heaven-piercing Sword
    static final int HEAVEN_COST = 45000;
    static final double HEAVEN_RANGE = 48, HEAVEN_INNER = 5, HEAVEN_OUTER = 10, HEAVEN_HEIGHT = 30;
    static final int HEAVEN_VORTEX = 30, HEAVEN_FALL = 8;
    static final float HEAVEN_DAMAGE = 260f, HEAVEN_EDGE_DAMAGE = 90f;

    // Self-Sacrifice
    static final int SELF_COST = 20000;
    static final float SELF_BLOOD = 0.5f;                   // of your current health
    static final int SELF_TICKS = 20 * 30, SELF_SPENT_TICKS = 20 * 30, SELF_WAIT = 20 * 60 * 10;
    static final float SELF_DAMAGE = 1.5f;                  // your damage while it lasts
    static final String SELF_UNTIL = "conqueror_self_sacrifice_until", SELF_READY = "conqueror_self_sacrifice_ready";

    // Conquer the Sealed
    static final int SEALED_COST = 30000;
    static final int SEALED_TICKS = 20 * 120;
    static final double SEALED_ALLY_RANGE = 16;

    private static final SlashFx VIOLET_STREAK = SlashFx.line("slash/smooth").color(0xC0B070FF).core(0xF0F0E0FF)
            .width(0.5f).taper(SlashFx.Taper.COMET);
    private static final Shot DESTRUCTION = Shot.of(RedPriestPathwayLooks.DESTRUCTION_SPEAR.scale(1.4f)).speed(DESTRUCTION_SPEED)
            .range(DESTRUCTION_RANGE).width(0.9).tip(2.1).trail(VIOLET_STREAK);
    private static final ModelFx HEAVEN_SWORD = RedPriestPathwayLooks.FLAME_SWORD.color(0xFFD8A8FF).aura(0x90A060FF, 0.3f, 3);

    private RedPriestPathwayConquest() {}

    // =========================
    // Puppets into Soldiers
    // =========================

    /** Rank of the soldier an item makes: netherite 3, metal and diamond 2, anything else 1. */
    static int rankOf(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (id.contains("netherite")) return 3;
        if (id.contains("iron") || id.contains("gold") || id.contains("diamond") || id.contains("copper")) return 2;
        return 1;
    }

    static Result puppetsIntoSoldiers(ServerPlayer player, ServerLevel sl) {
        List<ItemEntity> items = sl.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(PUPPETS_REACH),
                item -> item.isAlive() && !item.getItem().isEmpty());
        items.sort(Comparator.comparingDouble(item -> item.distanceToSqr(player)));
        int risen = 0;
        for (ItemEntity item : items) {
            if (risen >= PUPPETS_MOST) break;
            ItemStack stack = item.getItem();
            while (!stack.isEmpty() && risen < PUPPETS_MOST) {           // every object in the pile is a soldier
                int rank = rankOf(stack);
                Vec3 at = item.position();
                stack.shrink(1);
                ShadowSoldier.rise(sl, at, rank, ShadowSoldier.LOYAL, player, true, false, PUPPETS_TICKS);
                sl.sendParticles(ParticleTypes.WITCH, at.x, at.y + 0.5, at.z, 12, 0.3, 0.5, 0.3, 0.05);
                RedPriestPathwayLooks.pillar(sl, at, 2.2, 0.6, RedPriestPathwayLooks.VIOLET_FLAME);
                risen++;
            }
            if (stack.isEmpty()) item.discard();
            else item.setItem(stack);
        }
        int fromEarth = 0;
        while (risen + fromEarth < PUPPETS_LEAST) {                      // too few objects: the earth gives the rest
            Vec3 spot = ShadowSoldier.spotNear(sl, player.position(), 2, 5, player.getRandom());
            if (spot == null) break;
            ShadowSoldier.rise(sl, spot, 1, ShadowSoldier.LOYAL, player, true, false, PUPPETS_TICKS);
            fromEarth++;
        }
        if (risen + fromEarth == 0) {
            player.sendOverlayMessage(Component.literal("There is nothing here to raise as a soldier."));
            return Result.REFUSED;
        }
        RedPriestPathwayLooks.say(sl, player.position(), "puppets_rise", 1.5f, 1f);
        ParticleShapes.ring(sl, RedPriestPathwayLooks.VIOLET_FLAME, player.position().add(0, 0.2, 0), 1.0, 24, 0.35);
        player.sendOverlayMessage(Component.literal(risen + " objects conquered" + (fromEarth > 0 ? ", " + fromEarth + " from the earth" : "")
                + ": they fight for you for " + PUPPETS_TICKS / 20 + "s."));
        return Result.DONE;
    }

    // =========================
    // Spear of Destruction
    // =========================

    static Result spearOfDestruction(ServerPlayer player, ServerLevel sl) {
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = Spells.clearStart(player, sl, player.getEyePosition().add(Spells.rightOf(player).scale(0.4)).add(0, -0.1, 0));
        DESTRUCTION.onHit((target, at) -> {
                    boolean weak = RedPriestPathwayConspiracy.investigated(target, player);
                    if (weak && !Spells.isBoss(target)) {
                        Spells.strikeTrue(player, target, target.getMaxHealth() * 10f + 1000f);   // a true weak point: death
                        player.sendOverlayMessage(Component.literal("Struck the weak point."));
                    } else {
                        Spells.strike(player, target, DESTRUCTION_DAMAGE * (weak ? DESTRUCTION_BOSS_WEAK : 1f));
                    }
                    SpellFx.risingRings(sl, target.position(), 1.0, 2.5, 3, 0xD0B070FF);
                })
                .onEnd((at, hitBlock) -> destroy(player, sl, at))
                .fire(player, sl, from, dir);
        RedPriestPathwayLooks.say(sl, from, "destruction_throw", 1.5f, 1f);
        ParticleShapes.cone(sl, RedPriestPathwayLooks.VIOLET_FLAME, from, dir, 30, 20, 0.1, 0.4);
        ParticleShapes.burst(sl, RedPriestPathwayLooks.VIOLET_EMBER, from, 10, 0.1, 0.25);
        return Result.DONE;
    }

    /** Where the spear ends: a violet blast over the area. */
    private static void destroy(ServerPlayer player, ServerLevel sl, Vec3 at) {
        RedPriestPathway.fireBlast(player, sl, at, DESTRUCTION_RADIUS, DESTRUCTION_BLAST);
        SpellFx.shockRing(sl, at.add(0, -0.4, 0), DESTRUCTION_RADIUS * 1.4, 0xD0B070FF, 14, 0);
        sl.sendParticles(ParticleTypes.WITCH, at.x, at.y, at.z, 60, DESTRUCTION_RADIUS * 0.4, 1, DESTRUCTION_RADIUS * 0.4, 0.2);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        RedPriestPathwayLooks.say(sl, at, "destruction_blast", 3f, 1f);
        RedPriestPathwayLooks.blast(sl, at, DESTRUCTION_RADIUS, RedPriestPathwayLooks.VIOLET_FLAME, RedPriestPathwayLooks.VIOLET_EMBER);
        RedPriestPathwayLooks.pillar(sl, at, 8, 2.5, RedPriestPathwayLooks.VIOLET_FLAME);
    }

    // =========================
    // Heaven-piercing Sword
    // =========================

    static Result heavenPiercingSword(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = Spells.aimEnemy(player, sl, HEAVEN_RANGE);
        Vec3 ground = aimed != null ? Spells.groundUnder(player, sl, aimed) : Spells.aimGround(player, sl, HEAVEN_RANGE);
        if (ground == null) {
            player.sendOverlayMessage(Component.literal("There is no ground there for the sword."));
            return Result.REFUSED;
        }
        int lands = HEAVEN_VORTEX + HEAVEN_FALL;
        ModelFx sword = HEAVEN_SWORD.scale(4f).lifetime(lands + 30).fade(4, 14)
                .key(0, pose().up((float) HEAVEN_HEIGHT).pitch(180f).alpha(0f))
                .key(HEAVEN_VORTEX, pose().up((float) HEAVEN_HEIGHT).pitch(180f).alpha(0.9f))
                .key(lands, pose().up(10f).pitch(180f), Ease.IN);
        ParticleShapes.model(sl, sword, ground, player.getYRot(), 0f, 0f);
        SpellFx.warningCircle(sl, ground.add(0, 0.05, 0), HEAVEN_OUTER, 0xA0B070FF, lands);
        vortex(sl, ground.add(0, HEAVEN_HEIGHT + 2, 0), 0);
        RedPriestPathwayLooks.say(sl, ground, "vortex", 3f, 1f);
        Later.run(sl, HEAVEN_VORTEX - 6, () -> RedPriestPathwayLooks.say(sl, ground, "heaven_sword", 4f, 1f));
        Later.run(sl, lands, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            for (LivingEntity enemy : Spells.enemiesAround(player, sl, ground, HEAVEN_OUTER)) {
                double d = enemy.position().subtract(ground).multiply(1, 0, 1).length();
                Spells.strike(player, enemy, d <= HEAVEN_INNER ? HEAVEN_DAMAGE : HEAVEN_EDGE_DAMAGE);
                enemy.setRemainingFireTicks(Math.max(enemy.getRemainingFireTicks(), RedPriestPathway.BLAST_BURN_TICKS));
                Spells.push(enemy, ground, d <= HEAVEN_INNER ? 0.6 : 1.2, 0.5);
            }
            SpellFx.shockRing(sl, ground.add(0, 0.1, 0), HEAVEN_OUTER * 1.5, 0xE0C890FF, 18, 0);
            SpellFx.shockRing(sl, ground.add(0, 0.1, 0), HEAVEN_INNER, 0xF0FFFFFF, 10, 0);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ground.x, ground.y + 1, ground.z, 2, 1, 0.5, 1, 0);
            sl.sendParticles(ParticleTypes.WITCH, ground.x, ground.y + 1, ground.z, 80, 3, 1.5, 3, 0.3);
            RedPriestPathwayLooks.blast(sl, ground.add(0, 0.5, 0), HEAVEN_OUTER, RedPriestPathwayLooks.VIOLET_FLAME, RedPriestPathwayLooks.VIOLET_EMBER);
            for (int i = 0; i < 12; i++) {                   // flames thrown up all round the blade
                double a = i * Math.PI / 6;
                RedPriestPathwayLooks.pillar(sl, ground.add(Math.cos(a) * HEAVEN_INNER, 0, Math.sin(a) * HEAVEN_INNER), 4, 1, RedPriestPathwayLooks.VIOLET_FLAME);
            }
        });
        return Result.DONE;
    }

    /** The flames of the sky drawn into a spinning vortex that tightens until the sword falls. */
    private static void vortex(ServerLevel sl, Vec3 eye, int tick) {
        if (tick >= HEAVEN_VORTEX) return;
        double r = 9 - 7 * (tick / (double) HEAVEN_VORTEX);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + tick * 0.35;
            if (i % 3 == 0) ParticleShapes.spawn(sl, RedPriestPathwayLooks.VIOLET_FLAME, new Vec3(eye.x + Math.cos(a) * r, eye.y - 0.5, eye.z + Math.sin(a) * r),
                    new Vec3(-Math.sin(a) * 0.3, 0, Math.cos(a) * 0.3));
            sl.sendParticles(i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.WITCH, eye.x + Math.cos(a) * r, eye.y,
                    eye.z + Math.sin(a) * r, 1, 0.1, 0.1, 0.1, 0.01);
        }
        Later.run(sl, 1, () -> vortex(sl, eye, tick + 1));
    }

    // =========================
    // Self-Sacrifice
    // =========================

    public static boolean selfSacrificing(LivingEntity who) {
        return who.getPersistentData().getLongOr(SELF_UNTIL, 0L) > who.level().getGameTime();
    }

    static Result selfSacrifice(ServerPlayer player, ServerLevel sl) {
        long now = sl.getGameTime();
        int left = Offering.waitLeft(player, SELF_READY, SELF_WAIT);
        if (left > 0) {
            player.sendOverlayMessage(Component.literal("You have not recovered from your last sacrifice: " + Offering.seconds(left) + "."));
            return Result.REFUSED;
        }
        if (!Spells.payBloodFraction(player, SELF_BLOOD, 1f)) {
            player.sendOverlayMessage(Component.literal("You have too little blood left to sacrifice."));
            return Result.REFUSED;
        }
        long until = now + SELF_TICKS;
        player.getPersistentData().putLong(SELF_UNTIL, until);
        Offering.startWait(player, SELF_READY, SELF_WAIT);
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, SELF_TICKS, 3));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, SELF_TICKS, 1));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, SELF_TICKS, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, SELF_TICKS, 0));
        SpellFx.risingRings(sl, player.position(), 1.4, 3.0, 5, 0xE0B070FF);
        sl.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1, player.getZ(), 40, 0.6, 1, 0.6, 0.2);
        RedPriestPathwayLooks.say(sl, player.position(), "self_sacrifice", 1.5f, 1f);
        RedPriestPathwayLooks.pillar(sl, player.position(), 4, 1.2, RedPriestPathwayLooks.VIOLET_FLAME);
        ParticleShapes.burst(sl, RedPriestPathwayFx.BLOOD, player.position().add(0, 1.2, 0), 24, 0.1, 0.3);
        player.sendOverlayMessage(Component.literal("You give yourself to war: " + SELF_TICKS / 20 + "s."));
        aflame(player, sl, until);
        Later.run(sl, SELF_TICKS, () -> {
            if (player.getPersistentData().getLongOr(SELF_UNTIL, 0L) != until || !player.isAlive()) return;
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SELF_SPENT_TICKS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SELF_SPENT_TICKS, 1));
            player.sendOverlayMessage(Component.literal("The sacrifice is spent. You are burned out."));
            RedPriestPathwayLooks.say(sl, player.position(), "burned_out", 1f, 1f);
            ParticleShapes.burst(sl, RedPriestPathwayLooks.SMOKE, player.position().add(0, 1, 0), 12, 0.02, 0.06);
        });
        return Result.DONE;
    }

    private static void aflame(ServerPlayer player, ServerLevel sl, long until) {
        if (!Spells.casterStillHere(player, sl) || sl.getGameTime() >= until
                || player.getPersistentData().getLongOr(SELF_UNTIL, 0L) != until) {
            return;
        }
        ParticleShapes.spawn(sl, RedPriestPathwayLooks.VIOLET_FLAME, player.position().add((sl.getRandom().nextDouble() - 0.5) * 0.8,
                sl.getRandom().nextDouble() * 1.8, (sl.getRandom().nextDouble() - 0.5) * 0.8), new Vec3(0, 0.06, 0));
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.2, player.getZ(), 2, 0.3, 0.1, 0.3, 0.01);
        Later.run(sl, 3, () -> aflame(player, sl, until));
    }

    // =========================
    // Conquer the Sealed
    // =========================

    static boolean carriesSealed(Player player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof SealedArtifactItem) return true;
        }
        return false;
    }

    static Result conquerTheSealed(ServerPlayer player, ServerLevel sl) {
        List<ServerPlayer> bearers = new java.util.ArrayList<>();
        if (carriesSealed(player)) bearers.add(player);
        for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), SEALED_ALLY_RANGE)) {
            if (ally != player && ally instanceof ServerPlayer p && carriesSealed(p)) bearers.add(p);
        }
        if (bearers.isEmpty()) {
            player.sendOverlayMessage(Component.literal("Neither you nor your allies near carry a sealed artifact."));
            return Result.REFUSED;
        }
        for (ServerPlayer bearer : bearers) {
            Conquered.conquer(bearer, SEALED_TICKS);
            SpellFx.risingRings(sl, bearer.position(), 0.9, 2.2, 3, 0xD0C01A28);
            ParticleShapes.model(sl, RedPriestPathwayFx.WAR_SIGIL.scale(2.5f).color(0xFFE0A0FF).lifetime(50).fade(4, 20).spin(3f),
                    bearer.position().add(0, 0.06, 0), 0f, 0f, 0f);
            ParticleShapes.spiral(sl, RedPriestPathwayLooks.VIOLET_FLAME, bearer.position().add(0, 1, 0), 3, 24, 0.3, 1.0, 1.0, 0.1);
            bearer.sendOverlayMessage(Component.literal("Your sealed artifacts are Conquered: no downsides for " + SEALED_TICKS / 20 + "s."));
        }
        RedPriestPathwayLooks.say(sl, player.position(), "conquer_sealed", 1.5f, 1f);
        return Result.DONE;
    }

    // =========================
    // Events
    // =========================

    /** Self-Sacrifice: your blows land harder while it lasts. */
    @SubscribeEvent
    public static void onSacrificedHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof Player attacker)) return;
        if (attacker != event.getEntity() && selfSacrificing(attacker)) event.setAmount(event.getAmount() * SELF_DAMAGE);
    }
}
