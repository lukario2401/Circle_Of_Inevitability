package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CMobStatsPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.lukario.circleofinevitability.combat.Casts;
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
 * the last hits it took and what dealt each (MobStats.sourceOf), the damage taken since its last Refill in all and per source, what it targets, its locks, its cooldowns and its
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
    /** How many of the last hits it lists. */
    public static int LOG_SIZE = 5;
    /** How many sources the damage-by-source line lists (the biggest first). */
    public static int SOURCES_SHOWN = 4;
    /** A hit up to this long after its dealer cast an ability counts as that ability's (ticks). */
    public static int CAST_WINDOW = 200;

    private static final String TAG = "circle_of_inevitability_mob_stats";
    private static final String LAST = "Last", LAST_BY = "LastBy", LAST_AT = "LastAt", TAKEN = "Taken", HITS = "Hits", SINCE = "Since";
    private static final String LOG = "Log", BY_SOURCE = "BySource", AMOUNT = "Amount", WHAT = "What", AT = "At", COUNT = "Count";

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
            double since = Math.max(0.05, (now - tag.getLongOr(SINCE, now)) / 20.0);
            float taken = tag.getFloatOr(TAKEN, 0f);
            lines.add("§6Taken " + num(Math.round(taken * 10) / 10.0) + " in " + tag.getIntOr(HITS, 0) + " hits"
                    + (since >= 1 ? " §7(" + num(Math.round(taken / since * 10) / 10.0) + "/s over " + Math.round(since) + "s)" : ""));
            ListTag log = tag.getListOrEmpty(LOG);
            for (int i = log.size() - 1; i >= 0; i--) {
                CompoundTag hit = log.getCompoundOrEmpty(i);
                double ago = (now - hit.getLongOr(AT, now)) / 20.0;
                lines.add((i == log.size() - 1 ? "§e" : "§7") + "  " + num(Math.round(hit.getFloatOr(AMOUNT, 0f) * 10) / 10.0)
                        + " §f" + hit.getStringOr(WHAT, "?")
                        + (hit.getStringOr(LAST_BY, "").isEmpty() ? "" : " §7by " + hit.getStringOr(LAST_BY, ""))
                        + " §8" + num(Math.round(ago * 10) / 10.0) + "s ago");
            }
            CompoundTag bySource = tag.getCompoundOrEmpty(BY_SOURCE);
            List<String> sources = new ArrayList<>(bySource.keySet());
            sources.sort((a, b) -> Float.compare(bySource.getCompoundOrEmpty(b).getFloatOr(AMOUNT, 0f), bySource.getCompoundOrEmpty(a).getFloatOr(AMOUNT, 0f)));
            if (sources.size() > 1 || (sources.size() == 1 && tag.getIntOr(HITS, 0) > 1)) {
                List<String> parts = new ArrayList<>();
                for (String source : sources.subList(0, Math.min(SOURCES_SHOWN, sources.size()))) {
                    CompoundTag entry = bySource.getCompoundOrEmpty(source);
                    parts.add(source + " " + num(Math.round(entry.getFloatOr(AMOUNT, 0f) * 10) / 10.0) + " (" + entry.getIntOr(COUNT, 0) + ")");
                }
                if (sources.size() > SOURCES_SHOWN) parts.add("+" + (sources.size() - SOURCES_SHOWN) + " more");
                lines.add("§6By source: §f" + String.join("§7, §f", parts));
            }
        }

        List<String> state = new ArrayList<>();
        LivingEntity target = mob.getTarget();
        state.add("§7Target: §f" + (target == null ? "none" : target.getDisplayName().getString()));
        LivingEntity set = MobCommand.setTarget(mob);
        if (set != null && set != target) state.add("§7(set: §f" + set.getDisplayName().getString() + "§7)");
        if (MobFriends.isFriendMob(mob)) {
            var owner = MobFriends.owner(mob);
            state.add("§aFriend of " + (owner == null ? "someone away" : owner.getName().getString()) + " (" + MobFriends.order(mob).label + ")");
        }
        lines.add(String.join("  ", state));

        List<String> locks = new ArrayList<>();
        for (MobCommand.Lock lock : MobCommand.Lock.values()) {
            if (MobCommand.locked(mob, lock)) locks.add(lock.word.replace('_', ' '));
        }
        if (!locks.isEmpty()) lines.add("§9On: " + String.join(", ", locks));
        MobAbility repeat = MobCommand.repeating(mob);
        if (repeat != null) {
            LivingEntity at = MobCommand.repeatTarget(mob);
            lines.add("§9Repeats " + repeat.name() + " every " + secs(MobCommand.repeatEvery(mob))
                    + (at == null || repeat.range() <= 0 ? "" : " at " + at.getDisplayName().getString()));
        }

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

    /**
     * What dealt a hit, in a word: the ability its dealer cast last (within CAST_WINDOW; a plain melee hit only right
     * after the cast), "melee", or the kind of damage (fire, fall...).
     */
    public static String sourceOf(DamageSource source, long now) {
        Entity by = source.getEntity();
        boolean melee = by != null && source.getDirectEntity() == by
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO));
        if (by != null) {
            MobCastNote note = MOB_CASTS.get(by.getUUID());                  // a Beyonder mob's ability (Casts may not know it)
            if (note != null && now - note.time() <= (melee ? 10 : CAST_WINDOW)) return note.name();
            Casts.Cast cast = Casts.last(by);
            if (cast != null && now - cast.time() <= (melee ? 10 : CAST_WINDOW)) {
                String name = cast.entry() != null ? cast.entry().name() : cast.ability() != null ? cast.ability().name() : "";
                if (!name.isEmpty()) return name;
            }
        }
        if (melee) return "melee";
        if (source.getDirectEntity() != null && source.getDirectEntity() != by) return source.getDirectEntity().getType().getDescription().getString();
        return words(source.getMsgId());
    }

    private record MobCastNote(String name, long time) {}

    private static final java.util.Map<java.util.UUID, MobCastNote> MOB_CASTS = new java.util.HashMap<>();

    /** MobCasting tells every mob cast that went off, so its hits are named after it. */
    static void noteCast(LivingEntity caster, MobAbility ability) {
        if (MOB_CASTS.size() > 512) MOB_CASTS.entrySet().removeIf(e -> caster.level().getGameTime() - e.getValue().time() > CAST_WINDOW);
        MOB_CASTS.put(caster.getUUID(), new MobCastNote(ability.name(), caster.level().getGameTime()));
    }

    /** "inFire" -> "in fire". */
    private static String words(String id) {
        return id.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ').replace('.', ' ').toLowerCase(Locale.ROOT);
    }

    @SubscribeEvent
    public static void onMobStatsDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || !shown(mob)) return;
        CompoundTag tag = tag(mob);
        long now = mob.level().getGameTime();
        float amount = event.getAmount();
        Entity by = event.getSource().getEntity();
        String byName = by == null ? "" : by.getDisplayName().getString();
        String what = sourceOf(event.getSource(), now);
        tag.putFloat(LAST, amount);
        tag.putString(LAST_BY, byName);
        tag.putLong(LAST_AT, now);
        tag.putFloat(TAKEN, tag.getFloatOr(TAKEN, 0f) + amount);
        tag.putInt(HITS, tag.getIntOr(HITS, 0) + 1);

        ListTag log = tag.getListOrEmpty(LOG);
        CompoundTag hit = new CompoundTag();
        hit.putFloat(AMOUNT, amount);
        hit.putString(WHAT, what);
        hit.putString(LAST_BY, byName);
        hit.putLong(AT, now);
        log.add(hit);
        while (log.size() > Math.max(1, LOG_SIZE)) log.remove(0);
        tag.put(LOG, log);

        CompoundTag bySource = tag.getCompoundOrEmpty(BY_SOURCE);
        CompoundTag entry = bySource.getCompoundOrEmpty(what);
        entry.putFloat(AMOUNT, entry.getFloatOr(AMOUNT, 0f) + amount);
        entry.putInt(COUNT, entry.getIntOr(COUNT, 0) + 1);
        bySource.put(what, entry);
        tag.put(BY_SOURCE, bySource);
        mob.getPersistentData().put(TAG, tag);
    }
}
