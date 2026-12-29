package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Cracks in the rules that protect somebody. Every misfire leaves one on whoever misfired; each stays 15 seconds, and nobody
 * carries more than 3. The next blow or damaging ability of a Black Emperor goes through one: 40% more damage, and armour
 * counts half (from Sequence 6 not at all, and no shield helps). Struck while sneaking, it goes through all of them at once.
 *
 *   Loopholes.open(target, player);        // 'player' hears the page turn
 *   Loopholes.count(target)
 */
public final class Loopholes {

    public static final int MOST = 3;
    static final int LASTS = 300;
    static final float MORE = .4f;
    private static final Map<UUID, List<Long>> OPEN = new HashMap<>();
    /** Whose armour is thin for the blow that is landing on them now. */
    private static final Set<LivingEntity> THIN = new HashSet<>();
    /** Whom somebody went through last, and when (Trial counts that twice). */
    private static final Map<UUID, Long> THROUGH = new HashMap<>();

    /** On whom going through one does not use it up, until when. */
    private static final Map<UUID, Long> KEPT_OPEN = new HashMap<>();
    /** Whose wards are no help against the blow that is landing on them now. */
    private static final Set<LivingEntity> BARE = new HashSet<>();

    private Loopholes() {}

    /** For so many ticks going through a loophole of theirs does not use it up. */
    static void keepOpen(LivingEntity who, int ticks) { KEPT_OPEN.put(who.getUUID(), who.level().getGameTime() + ticks); }

    /** They are shut again. */
    static void close(LivingEntity who) { OPEN.remove(who.getUUID()); }

    /** From Sequence 4 no ward or blessing helps against a blow through one. Call it as the blow comes. */
    static void bare(LivingEntity who) {
        if (BARE.add(who)) Spells.pierce(who, true);
    }

    static void covered(LivingEntity who) {
        if (BARE.remove(who)) Spells.pierce(who, false);
    }

    public static void open(LivingEntity who, @Nullable LivingEntity by) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive()) return;
        List<Long> cracks = OPEN.computeIfAbsent(who.getUUID(), id -> new ArrayList<>());
        cracks.removeIf(until -> until <= sl.getGameTime());
        if (cracks.size() >= MOST) cracks.removeFirst();
        cracks.add(sl.getGameTime() + LASTS);
        if (by instanceof ServerPlayer player && by != who) {
            BlackEmperorFx.onFor(player, BlackEmperorFx.run("page_turns", 14), who, .3);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(net.lukario.circleofinevitability.sounds.ModSounds.blackEmperorPathway(BlackEmperorSounds.PAGE)), net.minecraft.sounds.SoundSource.PLAYERS,
                    player.getX(), player.getY(), player.getZ(), 1f, 1.2f, 0));
        }
    }

    public static int count(@Nullable LivingEntity who) {
        List<Long> cracks = who == null || OPEN.isEmpty() ? null : OPEN.get(who.getUUID());
        if (cracks == null) return 0;
        cracks.removeIf(until -> until <= who.level().getGameTime());
        if (cracks.isEmpty()) OPEN.remove(who.getUUID());
        return cracks.size();
    }

    /** Goes through one of them, or all. How many it were. */
    static int use(LivingEntity by, LivingEntity who, boolean all) {
        int open = count(who), used = all ? open : Math.min(1, open);
        if (used == 0 || !(who.level() instanceof ServerLevel sl)) return 0;
        List<Long> cracks = OPEN.get(who.getUUID());
        if (KEPT_OPEN.getOrDefault(who.getUUID(), 0L) <= sl.getGameTime()) for (int i = 0; i < used; i++) cracks.removeFirst();
        THROUGH.put(who.getUUID(), sl.getGameTime());
        BlackEmperorFx.on(sl, BlackEmperorFx.run("loophole_opens", 12), who, -who.getBbHeight() * .5 - 1.1, by);
        Spells.sound(sl, who.position(), SoundEvents.AMETHYST_BLOCK_BREAK, 1f, .8f);
        return used;
    }

    /** Whatever is landing on this one now came through a loophole. */
    static boolean justThrough(LivingEntity who) {
        return THROUGH.getOrDefault(who.getUUID(), -1L) == who.level().getGameTime();
    }

    /** For the blow that is landing now this one's armour counts only this share. Call it in a LivingHurtEvent. */
    static void thin(LivingEntity who, double share) {
        if (share >= 1) return;
        for (var armour : List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS))
            Physique.keep(who, armour, Physique.id("black_emperor_thin"), share - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        THIN.add(who);
    }

    /** ...and all of it again. */
    static void thick(LivingEntity who) {
        if (!THIN.remove(who)) return;
        for (var armour : List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS)) Physique.remove(who, armour, Physique.id("black_emperor_thin"));
    }

    static void tick() {
        if (!BARE.isEmpty()) List.copyOf(BARE).forEach(Loopholes::covered);
        if (!THIN.isEmpty()) List.copyOf(THIN).forEach(Loopholes::thick);        // a blow that never got as far as the armour
    }

    static void clear(LivingEntity who) {
        OPEN.remove(who.getUUID());
        THROUGH.remove(who.getUUID());
        KEPT_OPEN.remove(who.getUUID());
    }

    static void sweep(long now) {
        OPEN.values().forEach(cracks -> cracks.removeIf(until -> until <= now));
        OPEN.values().removeIf(List::isEmpty);
        THROUGH.values().removeIf(at -> at < now);
        KEPT_OPEN.values().removeIf(until -> until <= now);
    }

    static void stops() {
        tick();
        OPEN.clear();
        KEPT_OPEN.clear();
        THROUGH.clear();
    }
}
