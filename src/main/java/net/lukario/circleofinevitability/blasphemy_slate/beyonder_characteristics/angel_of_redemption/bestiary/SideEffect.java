package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;

import java.util.function.BiConsumer;

/**
 * What a possessing spirit does to its host while the Summoning Dance lasts (the price of a borrowed power). Each one
 * runs once a second on the possessed player; the ones that answer a hit are read by AngelOfRedemptionDance's events.
 * To add one: a constant with its words and what it does each second.
 */
public enum SideEffect {
    DAYLIGHT_DAZZLES("Daylight dazzles you", (p, sl) -> {
        if (Spells.inDaylight(sl, p.blockPosition())) p.addEffect(quiet(MobEffects.BLINDNESS, 40, 0));
    }),
    HUNGRY("Hunger drains three times as fast", (p, sl) -> p.causeFoodExhaustion(0.2f)),
    SLUGGISH("10% slower", (p, sl) -> p.addEffect(quiet(MobEffects.SLOWNESS, 30, 0))),
    SLOWED("Slowness I", (p, sl) -> p.addEffect(quiet(MobEffects.SLOWNESS, 30, 0))),
    NOTICED("Mobs notice you from twice as far", (p, sl) -> {
        for (Monster monster : sl.getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == null))
            if (monster.distanceTo(p) > 16 && monster.hasLineOfSight(p)) monster.setTarget(p);
    }),
    WATER_BURNS("Water and rain burn you", (p, sl) -> {
        if (p.isInWaterOrRain()) Spells.strikeTrue(p, p, 1f);
    }),
    FIRE_BLOOD("Fire cannot hurt you, but water does", (p, sl) -> {
        p.addEffect(quiet(MobEffects.FIRE_RESISTANCE, 30, 0));
        if (p.isInWaterOrRain()) Spells.strikeTrue(p, p, 1f);
    }),
    SLOW_WHEN_HIT("Slowness whenever you are hit", (p, sl) -> {}),
    CACKLE("You cackle; mobs turn to look", (p, sl) -> {
        if (p.getRandom().nextInt(4) == 0) {
            Spells.sound(sl, p.position(), net.minecraft.sounds.SoundEvents.WITCH_CELEBRATE, 0.8f, 1.2f);
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16))) mob.getLookControl().setLookAt(p);
        }
    }),
    EXPOSED("Invisibility and hiding end", (p, sl) -> p.removeEffect(MobEffects.INVISIBILITY)),
    VEX_TRAIL("Two harmless vexes trail you", (p, sl) -> {
        int n = 0;
        for (var vex : sl.getEntitiesOfClass(net.minecraft.world.entity.monster.Vex.class, p.getBoundingBox().inflate(48),
                v -> p.getStringUUID().equals(v.getPersistentData().getStringOr("eternal_aeon_trailing_vex", "")))) {
            var spot = p.position().add(Spells.rightOf(p).scale(n++ == 0 ? 1.2 : -1.2)).add(0, 1.6, 0);
            vex.snapTo(spot.x, spot.y, spot.z, p.getYRot(), 0f);
        }
    }),
    NO_REGEN("No natural regeneration", (p, sl) -> {}),
    DRY_LAND("Out of water you tire", (p, sl) -> {
        if (!p.isInWater()) p.addEffect(quiet(MobEffects.WEAKNESS, 30, 0));
    }),
    DARKNESS("Darkness pulses on you", (p, sl) -> {
        if (p.tickCount % 100 < 20) p.addEffect(quiet(MobEffects.DARKNESS, 60, 0));
    }),
    MADNESS("Madness +1", (p, sl) -> {});

    private final String words;
    private final BiConsumer<ServerPlayer, ServerLevel> second;

    SideEffect(String words, BiConsumer<ServerPlayer, ServerLevel> second) {
        this.words = words;
        this.second = second;
    }

    public String words() { return words; }

    /** Once a second while it possesses this player. */
    public void second(ServerPlayer player, ServerLevel sl) {
        second.accept(player, sl);
    }

    /** When the spirit comes in. */
    public void start(ServerPlayer player, ServerLevel sl) {
        if (this == MADNESS) Madness.add(player, player, 1);
        if (this == VEX_TRAIL) {
            for (int i = 0; i < 2; i++) {
                var vex = EntityTypes.VEX.create(sl, EntitySpawnReason.MOB_SUMMONED);
                if (vex == null) continue;
                vex.snapTo(player.getX() + (i == 0 ? 1 : -1), player.getY() + 1.5, player.getZ(), 0f, 0f);
                vex.setNoAi(true);
                vex.setInvulnerable(true);
                vex.setSilent(true);
                vex.getPersistentData().putString(VEX_OF, player.getStringUUID());
                sl.addFreshEntity(vex);
            }
        }
    }

    /** When it leaves. */
    public void end(ServerPlayer player, ServerLevel sl) {
        if (this == VEX_TRAIL)
            for (var vex : sl.getEntitiesOfClass(net.minecraft.world.entity.monster.Vex.class, player.getBoundingBox().inflate(48),
                    v -> player.getStringUUID().equals(v.getPersistentData().getStringOr(VEX_OF, "")))) vex.discard();
    }

    /** The harmless vexes of VEX_TRAIL carry their host's id under this. */
    public static final String VEX_OF = "eternal_aeon_trailing_vex";

    static MobEffectInstance quiet(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int level) {
        return new MobEffectInstance(effect, ticks, level, false, false, true);
    }
}
