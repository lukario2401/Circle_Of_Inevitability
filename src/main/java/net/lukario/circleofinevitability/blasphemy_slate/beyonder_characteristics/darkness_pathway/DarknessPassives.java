package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What a Darkness Beyonder has without doing anything: Sleepless, Eyes of the night, Feeling for danger, Trained by night, and what the Night gives. */
final class DarknessPassives {

    static final int NAP = 60, SMELLS = 30, DEEP = 7;
    private static final Map<UUID, Integer> SHOWN = new HashMap<>();
    private static final Map<UUID, Long> NAPPED = new HashMap<>();
    private static final net.minecraft.resources.Identifier HEARTS = Physique.id("darkness_trained_by_night");

    private static final net.minecraft.resources.Identifier KNIGHT = Physique.id("darkness_body_of_a_knight");

    private DarknessPassives() {}

    static void init() {
        // whom the scythe reaps, and from Sequence 1 on whoever is under, comes back by no totem and no second life
        DeathSaves.addForfeit(one -> Endings.REAPED.contains(one.getUUID()));
        DeathSaves.addForfeit(one -> Sleepers.of(one) instanceof Sleepers.Sleep sleep && sleep.under && DarknessPathway.sequenceOf(sleep.by) <= 1);
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player), night = Night.of(player);
        if (player.tickCount % 20 == 0) second(player, sl, sequence, night);
        if (player.tickCount % 10 == 0) danger(player, sl, sequence);
        if (sequence <= 8 && !player.getAbilities().flying && !DreamWalk.walks(player)) DemonicWolf.climbs(player);
        naps(player, sl, sequence);
    }

    private static void second(ServerPlayer player, ServerLevel sl, int sequence, int night) {
        int held = 0;
        for (Authority one : Authority.values()) if (DarknessPermissions.point(player, one) == DarknessHud.Point.HELD) held |= 1 << one.ordinal();
        Integer now = (night * 16 + sequence) * 32 + held, before = SHOWN.put(player.getUUID(), now);
        if (!now.equals(before) || player.tickCount % 400 == 0) DarknessHud.emblem(player, night, authority -> DarknessPermissions.point(player, authority));
        // 10% faster for each level of the Night
        float full = Beyonder.maxSpirituality(player), have = SoulCore.getSpirituality(player);
        if (have < full && night > 0) SoulCore.setSpiritualityQuietly(player, Math.min(full, have + (float) Beyonder.spiritualityRegenPerTick(player) * 20 * Night.REFILL * night));
        if (sequence <= 4 && player.tickCount % 40 == 0 && night > 0 && player.getHealth() < player.getMaxHealth()) player.heal(night / 10f);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, true, false, false));
        if (sequence <= 4) {
            player.removeEffect(MobEffects.BLINDNESS);
            player.removeEffect(MobEffects.DARKNESS);
        }
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        if (sequence <= 3) for (LivingEntity one : Spells.alliesAround(player, sl, player.position(), 16)) if (one instanceof ServerPlayer friend) friend.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        hearts(player, sequence);
        Physique.keep(player, Attributes.MOVEMENT_SPEED, KNIGHT, .5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, sequence <= 1);
        Physique.keep(player, Attributes.KNOCKBACK_RESISTANCE, KNIGHT, 1, AttributeModifier.Operation.ADD_VALUE, sequence <= 1);
        if (sequence <= 7 && player.tickCount % 100 == 0) Dreaming.meets(player, sl);
        if (sequence == 0) OnlyADream.remembers(player, sl);
    }

    static void hearts(ServerPlayer player, int sequence) { Physique.keep(player, Attributes.MAX_HEALTH, HEARTS, sequence > 8 ? 0 : hearts(sequence), AttributeModifier.Operation.ADD_VALUE, sequence <= 8); }

    /** Trained by night, then Half a god (four at 4 and two more with every Sequence), and six from the body of a Knight. In health, two to a heart. */
    static int hearts(int sequence) { return (sequence > 8 ? 0 : 4 + 2 * Math.min(3, 8 - sequence)) + (sequence > 4 ? 0 : 8 + 4 * (4 - sequence)) + (sequence > 1 ? 0 : 12); }

    /** 3 seconds of sleep count as a whole night, and from Sequence 6 on they fill half of the bar, once a night. */
    private static void naps(ServerPlayer player, ServerLevel sl, int sequence) {
        if (!player.isSleeping() || player.getSleepTimer() != NAP) return;
        NightSlept.slept(player);
        long day = sl.getServer().overworld().getGameTime() / 24000;
        if (sequence > 6 || NAPPED.getOrDefault(player.getUUID(), -1L) == day) return;
        NAPPED.put(player.getUUID(), day);
        Spells.giveSpirituality(player, Beyonder.maxSpirituality(player) / 2f);
    }

    private static double feels(int sequence) { return sequence == 0 ? 128 : sequence <= 8 ? 24 : 16; }

    /** The edge of the screen turns crimson on the side of whoever hunts you in the dark; from Sequence 4 on also where a blow will come from. */
    private static void danger(ServerPlayer player, ServerLevel sl, int sequence) {
        if (sequence <= 4) {
            HitForecast.Blow blow = HitForecast.worst(player, sl, 32, SMELLS);
            if (blow != null) {
                DarknessHud.danger(player, blow.from(), Math.max(14, blow.ticks()));
                return;
            }
        }
        double range = feels(sequence);
        Mob nearest = null;
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range), one -> one.getTarget() == player && one.isAlive()))
            if ((sequence == 0 || LightsOut.light(mob) < 8) && (nearest == null || mob.distanceToSqr(player) < nearest.distanceToSqr(player))) nearest = mob;
        if (nearest == null && sequence <= 6) for (Mob mob : WildSpirits.around(sl, player.position(), range))
            if (net.lukario.circleofinevitability.combat.Provoked.within(mob, player, 300) && (nearest == null || mob.distanceToSqr(player) < nearest.distanceToSqr(player))) nearest = mob;      // spirits have no target, they have a grudge
        if (nearest != null) DarknessHud.danger(player, nearest.position(), 14);
    }

    /** Blows and shots are 15% stronger, and 5% more at 7, 6 and 5. */
    static float strikes(LivingEntity attacker, float amount) {
        int sequence = DarknessPathway.sequenceOf(attacker);
        return sequence > 8 || !DarknessPathway.isDarkness(attacker, 8) ? amount : amount * (1.15f + .05f * Math.min(3, 8 - sequence));
    }

    /** In the deep night one blow breaks a door with its lock and its frame. */
    static void breaks(ServerPlayer player, BlockPos pos) {
        var block = player.level().getBlockState(pos).getBlock();
        if ((block instanceof DoorBlock || block instanceof TrapDoorBlock) && DarknessPathway.isDarkness(player, 8) && Night.of(player) >= DEEP) player.gameMode.destroyBlock(pos);
    }

    static void left(ServerPlayer player) {
        if (SHOWN.remove(player.getUUID()) == null) return;
        DarknessHud.hideEmblem(player);
        Physique.keep(player, Attributes.MAX_HEALTH, HEARTS, 0, AttributeModifier.Operation.ADD_VALUE, false);
        Physique.remove(player, Attributes.MOVEMENT_SPEED, KNIGHT);
        Physique.remove(player, Attributes.KNOCKBACK_RESISTANCE, KNIGHT);
        OutOfTheDark.left(player);
    }

    static void forget(UUID who) { SHOWN.remove(who); }

    static void stops() {
        SHOWN.clear();
        NAPPED.clear();
    }
}
