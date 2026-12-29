package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What a Black Emperor has without doing anything.
 * 9: Disorder suits you, Eloquence, No Comment. 8: a strong body and a thick skull. 7: an eye for wishes.
 */
final class BlackEmperorPassives {

    static final int HESITATES = 20, FORGETS_YOU = 1200, WRONG_READING = 60;
    /** Who has struck a Black Emperor, and when: "<attacker>|<you>". */
    private static final Map<String, Long> STRUCK = new HashMap<>();
    /** Who has read a Black Emperor, and when they first did. */
    private static final Map<String, Long> READ = new HashMap<>();
    /** How long a sleep or a taunt was when it began, by player and kind. */
    private static final Map<UUID, int[]> HELD = new HashMap<>();

    private BlackEmperorPassives() {}

    static void init() {
        Spells.addCostScale(player -> BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.LAWYER) ? 1 - Math.min(.4f, .02f * DisorderMeter.of(player)) : 1);
        Suppression.addExemption(player -> BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.LAWYER) && DisorderMeter.of(player) >= 10);
        Fear.addDurationScale(one -> thickSkull(one) ? .5 : 1);
        Information.addMisreading(BlackEmperorPassives::noComment);
    }

    private static boolean thickSkull(LivingEntity one) {
        return BlackEmperorPathway.isBlackEmperor(one, BlackEmperorPathway.BARBARIAN);
    }

    /** What your own Disorder takes off a blow on you. */
    static float taken(LivingEntity you) { return 1 - Math.min(.4f, .02f * DisorderMeter.of(you)); }

    /** What yours and theirs add to a blow of yours. */
    static float dealt(LivingEntity you, LivingEntity them) { return 1 + Math.min(.4f, .01f * (DisorderMeter.of(you) + DisorderMeter.of(them))); }

    /** Eloquence: whoever strikes at you for the first time hesitates for a second. True: that blow does not come. */
    static boolean hesitates(LivingEntity attacker, LivingEntity you, ServerLevel sl) {
        Long last = STRUCK.put(attacker.getUUID() + "|" + you.getUUID(), sl.getGameTime());
        if (last != null && sl.getGameTime() - last < FORGETS_YOU) return false;
        Root.applyOwned(attacker, "black_emperor_eloquence", HESITATES, EnumSet.of(RootRestriction.ATTACK));
        return true;
    }

    /** No Comment: the first time anybody reads you, by whatever power, there is nothing to read. */
    private static boolean noComment(net.minecraft.world.entity.Entity reader, net.minecraft.world.entity.Entity target) {
        if (!(target instanceof LivingEntity you) || reader == null || !BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.LAWYER)
                || reader instanceof LivingEntity one && Spells.isFriend(you, one)) return false;
        long now = you.level().getGameTime();
        Long first = READ.get(reader.getUUID() + "|" + you.getUUID());
        if (first == null || now - first > 20 * 300) READ.put(reader.getUUID() + "|" + you.getUUID(), first = now);
        return now - first < WRONG_READING;
    }

    static void second(ServerPlayer you, ServerLevel sl) {
        boolean one = BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.LAWYER), strong = BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.BARBARIAN);
        Physique.keep(you, Attributes.MAX_HEALTH, Physique.id("black_emperor_body"), 4, AttributeModifier.Operation.ADD_VALUE, strong);
        Physique.keep(you, Attributes.ATTACK_DAMAGE, Physique.id("black_emperor_blows"), .15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, strong);
        Physique.keep(you, Attributes.KNOCKBACK_RESISTANCE, Physique.id("black_emperor_footing"), .5, AttributeModifier.Operation.ADD_VALUE, strong);
        int mine = DisorderMeter.of(you), entropy = EntropyMeter.of(you);
        if (one && mine > 0) HudCounter.show(you, "black_emperor_disorder", "ability_menus/black_emperor/disorder", "Disorder", mine, DisorderMeter.MAX, mine >= 15 ? 0xD8503C : 0xD8B45A);
        else HudCounter.hide(you, "black_emperor_disorder");
        if (!one) return;
        int rotting = 0;
        for (DisorderMeter.State state : DisorderMeter.STATES.values())
            if (state.entropy >= 50 && state.who.level() == sl && state.who.isAlive() && state.who.distanceToSqr(you) <= 48 * 48 && Spells.isEnemy(you, state.who)) rotting++;
        double more = Math.min(.8, .04 * mine) + .1 * rotting;
        if (more > 0) Spells.giveSpirituality(you, (float) (Spells.spiritualityRegenOf(you) * 20 * more));
        if (BlackEmperorPathway.isBlackEmperor(you, BlackEmperorPathway.BRIBER)) wish(you, sl);
    }

    /** An eye for wishes: look at somebody with a gift in your other hand, or while sneaking, and you see what they would like. */
    private static void wish(ServerPlayer you, ServerLevel sl) {
        if (you.getOffhandItem().isEmpty() && !you.isShiftKeyDown()) return;
        LivingEntity one = Spells.aimLiving(you, sl, 24, false, other -> Spells.canBeChosen(you, other));
        Wishes.Wish wish = one == null || Information.blocked(you, one) ? null : Wishes.of(one);
        if (wish == null) return;
        if (!Bribes.has(one, you, null) && Loopholes.count(one) == 0) BlackEmperorFx.onFor(you, BlackEmperorFx.still("wish", 0, 24), one, .1);
        you.sendOverlayMessage(Component.literal(one.getName().getString() + " would like: " + wish.text()));
    }

    /** Thick skull: sleep and taunts are over at half time. */
    static void tick(ServerPlayer you) {
        if (!thickSkull(you)) return;
        int sleep = Slumber.isAsleep(you) ? Slumber.ticksLeft(you) : 0, taunt = Taunt.isTaunted(you) ? Taunt.ticksLeft(you) : 0;
        if (sleep == 0 && taunt == 0) {
            HELD.remove(you.getUUID());
            return;
        }
        int[] whole = HELD.computeIfAbsent(you.getUUID(), id -> new int[2]);
        whole[0] = sleep == 0 ? 0 : Math.max(whole[0], sleep);
        whole[1] = taunt == 0 ? 0 : Math.max(whole[1], taunt);
        if (sleep > 0 && sleep <= whole[0] / 2) Slumber.wake(you);
        if (taunt > 0 && taunt <= whole[1] / 2) Taunt.remove(you);
    }

    static void sweep(long now) {
        STRUCK.values().removeIf(at -> now - at > FORGETS_YOU);
        READ.values().removeIf(at -> now - at > 20 * 300);
    }

    static void stops() {
        STRUCK.clear();
        READ.clear();
        HELD.clear();
    }
}
