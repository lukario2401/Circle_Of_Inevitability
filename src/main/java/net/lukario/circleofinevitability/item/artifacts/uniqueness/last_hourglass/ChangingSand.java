package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Strain;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Changing Sand: Living Sand once the glass is broken (The Last Hourglass, part 2). It adds to the bearer's disease, the
 * glass's own or a Second Law player's Strain, through one Strain.Rule; LivingSand does all the rest.
 *
 *  - SYMPTOMS. It has SAND_SYMPTOMS_UNSEALED of them, and one more with each Hour. What it has already comes first (a Second
 *    Law player's own Strain is never cut), then HourglassTuning.SAND_ORDER fills it up, as long as that has any left.
 *    A boss has no more than those SAND_SYMPTOMS_UNSEALED: what the Hours add never shows in one (SAND_NOT_IN_BOSSES).
 *  - NOBODY IS IMMUNE. The moment it breaks out and at each Hour, everyone ill has the new form at once and every immunity
 *    to it is forgotten. The course of their illness goes on where it was.
 *  - WIND. Once a second every sick enemy within WIND_RANGE of the bearer passes it to whoever stands within WIND_REACH of it and
 *    in its sight: one link a second, never through a wall.
 *  - IT SPARES NOBODY. It spreads to animals, villagers and other harmless creatures too, by wind, touch and Crisis. Pets,
 *    whoever's they are, and befriended mobs are left alone (unless they hunt the bearer), like everyone on the bearer's side.
 *    That mercy holds sealed too. On purpose, by the bearer's own hit, somebody else's pet can still be given it.
 *
 *   ChangingSand.hours(player)     // how many Hours have grown a symptom in it (0 to 3), or -1: sealed, or no glass
 *   ChangingSand.isLoose(player)   // the sand is loose: it changes, rides the wind and spares nobody
 *
 * DORMANT, still unsealed, it is the same disease at half strength (LivingSand) and the wind carries it half as far. Hours.of
 * says MORNING then, but what has grown stays grown: to put the glass in the bag for a moment is not to cure anyone.
 *
 * When it ends: the count begins anew (Hours.onReset), so it is back to SAND_SYMPTOMS_UNSEALED; sealed, put away, death,
 * logout, another world (LastHourglass.onEnd), so everyone still ill has the sealed form again. Nothing is saved: whoever
 * joins with a broken glass has loose sand within a second.
 */
public final class ChangingSand {

    /** Whose sand is loose, and how many Hours have changed it. The only thing the rule below looks at, so it is cheap. */
    private static final PlayerMap<Integer> LOOSE = PlayerMap.untilLogout();

    static {
        Strain.addRule(new Strain.Rule() {
            @Override public List<String> more(LivingEntity owner, List<String> has) {
                int hours = owner instanceof ServerPlayer player ? hours(player) : -1;
                return hours < 0 ? List.of() : growth(has, hours);
            }

            @Override public boolean sparesNobody(LivingEntity owner) {
                return owner instanceof ServerPlayer player && isLoose(player);
            }

            @Override public boolean leavesOut(LivingEntity owner, LivingEntity victim, String symptom) {
                return HourglassTuning.SAND_NOT_IN_BOSSES.contains(symptom) && owner instanceof ServerPlayer && HourglassFoes.isBoss(victim);
            }

            @Override public boolean spares(LivingEntity owner, LivingEntity victim) {
                return owner instanceof ServerPlayer player && isSomeonesFriend(victim) && LivingSand.bears(player)
                        && !(victim instanceof Mob mob && mob.getTarget() == player);
            }
        });
    }

    private ChangingSand() {}

    /** From HourglassWiring, once. */
    static void connect() {
        Hours.onTurn((player, hour) -> change(player, hour.ordinal()));
        Hours.onReset(player -> { if (isLoose(player)) change(player, 0); });
        LastHourglass.onEnd((player, why) -> bind(player));
    }

    // =========================
    // Reading
    // =========================

    /** How many Hours have grown a symptom in this player's disease: 0 to 3, or -1 while the sand is behind glass. */
    public static int hours(@Nullable ServerPlayer player) {
        Integer hours = player == null ? null : LOOSE.get(player);
        return hours == null ? -1 : hours;
    }

    /** Whether this player's sand is loose: unsealed, in the hand or dormant. True from at most a second after the unsealing. */
    public static boolean isLoose(@Nullable ServerPlayer player) {
        return player != null && LOOSE.has(player);
    }

    /** What a disease that has these symptoms gets besides: up to SAND_SYMPTOMS_UNSEALED (or as many as it has), and one for each Hour. */
    static List<String> growth(List<String> has, int hours) {
        int wanted = Math.max(HourglassTuning.SAND_SYMPTOMS_UNSEALED, has.size()) + hours - has.size();
        List<String> more = new ArrayList<>();
        for (String id : HourglassTuning.SAND_ORDER) {
            if (more.size() >= wanted) break;
            if (!has.contains(id)) more.add(id);
        }
        return more;
    }

    /** Somebody's pet or befriended mob. */
    private static boolean isSomeonesFriend(LivingEntity one) {
        return one instanceof OwnableEntity owned && owned.getOwnerReference() != null || MobFriends.isFriendMob(one);
    }

    // =========================
    // Its changes
    // =========================

    /** The sand is loose and so many Hours have changed it. Growing, it also takes those who were immune. */
    private static void change(ServerPlayer player, int hours) {
        int before = hours(player);
        if (before == hours) return;
        LOOSE.put(player, hours);
        Cases.reshape(player);
        if (hours < before) return;
        Cases.forgetImmunity(player);
        for (Case c : Cases.all(player)) if (c.victim.isAlive()) HourglassFx.sandChanges(player, c.victim);
    }

    /** Behind glass again: everyone still ill has the sealed form. */
    static void bind(ServerPlayer player) {
        if (LOOSE.remove(player) != null) Cases.reshape(player);
    }

    /** Is the glass broken? Then a breath of wind. Once a second. */
    static void second(ServerPlayer player) {
        boolean open = player.isAlive() && LastHourglass.unsealed(player);
        if (!open) bind(player);
        else if (!isLoose(player)) change(player, Hours.of(player).ordinal());
        if (open) blow(player);
    }

    // =========================
    // The wind
    // =========================

    /**
     * Every sick enemy near passes it to whom it has beside it. Only enemies do: a flock that fell ill does not carry it across
     * the land. Who catches it now passes it on from the next second on. Returns how many did.
     */
    static int blow(ServerPlayer player) {
        double reach = HourglassTuning.WIND_REACH * LastHourglass.power(player);
        int ill = Cases.all(player).size(), caught = 0, looks = 0;
        if (reach <= 0 || ill == 0 || ill >= Cases.MOST) return 0;
        List<LivingEntity> sick = LivingSand.sick(player, HourglassTuning.WIND_RANGE);
        sick.removeIf(one -> !HourglassFoes.isFoe(player, one));
        if (sick.isEmpty()) return 0;
        for (LivingEntity near : Spells.livingAround(player, player.level(), player.position(), HourglassTuning.WIND_RANGE + reach)) {
            if (LivingSand.isSick(player, near)) continue;
            boolean can = false;
            for (LivingEntity from : sick) {
                if (Spells.distanceToBody(near, from.position()) > reach) continue;
                if (!can && !(can = Cases.canCatch(near, player))) break;
                if (++looks > HourglassTuning.WIND_LOOKS) return caught;
                if (!from.hasLineOfSight(near)) continue;
                if (Cases.infect(near, player, false)) {
                    HourglassFx.windCarries(from, near);
                    if (ill + ++caught >= Cases.MOST) return caught;
                }
                break;
            }
        }
        return caught;
    }

    /** Its line among the glass's powers, and its clock: once a second, in the hand or dormant. */
    static final class Boon implements UniquenessBoon {
        @Override public int minLevel() {
            return LastHourglass.UNSEALED;
        }

        @Override public Component describe() {
            return Component.literal("Changing Sand: the disease has " + HourglassTuning.SAND_SYMPTOMS_UNSEALED + " symptoms and grows one more each"
                    + " Hour (not in a boss). Nobody is immune to what it becomes, and the wind carries it from the sick to whoever is within "
                    + Math.round(HourglassTuning.WIND_REACH) + " blocks of them.");
        }

        @Override public void second(Wielder wielder) {
            ChangingSand.second(wielder.player());
        }

        /** Sealed or gone: usually told already (LastHourglass.onEnd). */
        @Override public void idle(Wielder wielder) {
            if (wielder.carried() || isLoose(wielder.player())) ChangingSand.second(wielder.player());
        }
    }
}
