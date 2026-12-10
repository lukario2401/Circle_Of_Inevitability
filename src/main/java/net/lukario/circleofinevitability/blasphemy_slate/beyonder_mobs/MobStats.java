package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CMobStatsPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The live stats of a mob, on a HUD panel (client/MobStatsLabels) for the one you look at (docs/BEYONDER_MOBS.md, "Friends and the command menu"): health, spirituality,
 * the last hit it took and the damage taken since its last Refill, what it targets, its locks, its cooldowns and its
 * effects. Everyone tracking it gets it. On: the menu's "Show stats", /beyondermob stats, or a dummy summon.
 *
 *   MobStats.show(mob, true);   MobStats.shown(mob);   MobStats.resetDamage(mob);
 *
 * Another line on it: one more lines.add(...) in text(mob).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class MobStats {

    /** How often the readout is sent (ticks). */
    public static int EVERY = 10;

    private static final String TAG = "circle_of_inevitability_mob_stats";
    private static final String LAST = "Last", LAST_BY = "LastBy", LAST_AT = "LastAt", TAKEN = "Taken", HITS = "Hits", SINCE = "Since";

    private MobStats() {}

    public static boolean shown(Entity mob) {
        return mob != null && mob.getPersistentData().contains(TAG);
    }

    public static void show(Mob mob, boolean on) {
        if (on == shown(mob)) return;
        if (on) {
            CompoundTag tag = new CompoundTag();
            tag.putLong(SINCE, mob.level().getGameTime());
            mob.getPersistentData().put(TAG, tag);
            mob.setPersistenceRequired();
        } else {
            mob.getPersistentData().remove(TAG);
            PacketHandler.sendToTrackingAndSelf(new CMobStatsPacket(mob.getId(), "", 0), mob);
        }
    }

    /** Forgets the damage it took (Refill does this). */
    public static void resetDamage(Mob mob) {
        if (!shown(mob)) return;
        CompoundTag tag = new CompoundTag();
        tag.putLong(SINCE, mob.level().getGameTime());
        mob.getPersistentData().put(TAG, tag);
    }

    private static CompoundTag tag(Entity mob) {
        return mob.getPersistentData().getCompoundOrEmpty(TAG);
    }

    private static String num(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e7 ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    /** "3.5s". */
    static String secs(int ticks) {
        return String.format(Locale.ROOT, "%.1fs", ticks / 20.0);
    }

    /** The readout, one line per row, with color codes. */
    public static String text(Mob mob) {
        List<String> lines = new ArrayList<>();
        CompoundTag tag = tag(mob);
        long now = mob.level().getGameTime();

        lines.add("§f" + mob.getDisplayName().getString());

        String health = "§c❤ " + num(Math.round(mob.getHealth() * 10) / 10.0) + " / " + num(mob.getMaxHealth());
        if (mob.getAbsorptionAmount() > 0) health += " §e+" + num(mob.getAbsorptionAmount());
        if (mob.getArmorValue() > 0) health += " §7armor " + mob.getArmorValue();
        if (BeyonderMobs.isBeyonder(mob)) {
            health += "  §b✦ " + Math.round(MobSpirituality.get(mob)) + " / " + Math.round(MobSpirituality.max(mob))
                    + " §3(" + (MobSpirituality.regenPerTick(mob) >= MobSpirituality.max(mob) ? "refills at once"
                    : "+" + num(Math.round(MobSpirituality.regenPerTick(mob) * 20 * 10) / 10.0) + "/s") + ")";
        }
        lines.add(health);

        if (tag.contains(LAST)) {
            double seconds = (now - tag.getLongOr(LAST_AT, now)) / 20.0;
            double since = Math.max(0.05, (now - tag.getLongOr(SINCE, now)) / 20.0);
            float taken = tag.getFloatOr(TAKEN, 0f);
            lines.add("§eLast hit " + num(Math.round(tag.getFloatOr(LAST, 0f) * 10) / 10.0)
                    + (tag.getStringOr(LAST_BY, "").isEmpty() ? "" : " §7by " + tag.getStringOr(LAST_BY, ""))
                    + " §7" + num(Math.round(seconds * 10) / 10.0) + "s ago");
            lines.add("§6Taken " + num(Math.round(taken * 10) / 10.0) + " in " + tag.getIntOr(HITS, 0) + " hits"
                    + (since >= 1 ? " §7(" + num(Math.round(taken / since * 10) / 10.0) + "/s over " + Math.round(since) + "s)" : ""));
        }

        List<String> state = new ArrayList<>();
        LivingEntity target = mob.getTarget();
        state.add("§7Target: §f" + (target == null ? "none" : target.getDisplayName().getString()));
        if (MobFriends.isFriendMob(mob)) {
            var owner = MobFriends.owner(mob);
            state.add("§aFriend of " + (owner == null ? "someone away" : owner.getName().getString()) + " (" + MobFriends.order(mob).label + ")");
        }
        lines.add(String.join("  ", state));

        List<String> locks = new ArrayList<>();
        for (MobCommand.Lock lock : MobCommand.Lock.values()) {
            if (MobCommand.locked(mob, lock)) locks.add(lock.name().toLowerCase(Locale.ROOT));
        }
        if (MobCommand.freeCasts(mob)) locks.add("free casts");
        if (!locks.isEmpty()) lines.add("§9Locked: " + String.join(", ", locks));

        if (BeyonderMobs.isBeyonder(mob)) {
            List<String> cooling = new ArrayList<>();
            for (MobAbility ability : MobAbilities.knownBy(mob)) {
                int left = MobCasting.cooldownLeft(mob, ability);
                if (left > 0) cooling.add(ability.name() + " " + secs(left));
            }
            int pause = MobCasting.pauseLeft(mob);
            String row = cooling.isEmpty() ? "§aEvery ability ready" : "§6Cooldowns: " + String.join(", ", cooling);
            if (pause > 0) row += " §7(next cast in " + secs(pause) + ")";
            lines.add(row);
        }

        List<String> effects = new ArrayList<>();
        for (MobEffectInstance effect : mob.getActiveEffects()) {
            String name = effect.getEffect().value().getDisplayName().getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            if (!effect.isInfiniteDuration()) name += " " + secs(effect.getDuration());
            effects.add(name);
        }
        if (!effects.isEmpty()) lines.add("§dEffects: " + String.join(", ", effects));
        return String.join("\n", lines);
    }

    @SubscribeEvent
    public static void onMobStatsTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel) || !shown(mob)) return;
        if ((mob.tickCount + mob.getId()) % Math.max(1, EVERY) != 0) return;
        PacketHandler.sendToTrackingAndSelf(new CMobStatsPacket(mob.getId(), text(mob), EVERY * 3), mob);
    }

    @SubscribeEvent
    public static void onMobStatsDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || !shown(mob)) return;
        CompoundTag tag = tag(mob);
        float amount = event.getAmount();
        tag.putFloat(LAST, amount);
        Entity by = event.getSource().getEntity();
        tag.putString(LAST_BY, by == null ? event.getSource().getMsgId() : by.getDisplayName().getString());
        tag.putLong(LAST_AT, mob.level().getGameTime());
        tag.putFloat(TAKEN, tag.getFloatOr(TAKEN, 0f) + amount);
        tag.putInt(HITS, tag.getIntOr(HITS, 0) + 1);
        mob.getPersistentData().put(TAG, tag);
    }
}
