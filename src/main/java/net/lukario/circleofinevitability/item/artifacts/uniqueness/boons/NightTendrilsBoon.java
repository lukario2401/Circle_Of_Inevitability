package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.surge.Surge;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Map;
import java.util.UUID;

/**
 * Night's Tendrils: in the dark (Tentacles.inDark) 'count' shadow tentacles (by mode) grow out of the wielder's back,
 * the Inevitability armor's own tentacles in the same place, and strike the nearest hostile mob within 'range' the way
 * the armor's do (TentacleCombat: a windup, the blow, a recovery), one strike a second for two tentacles, two for
 * four, of 'damage' as the wielder's blow. The boots carry how many are out (SHOWN) for their model; the strikes run
 * through TentacleCombat's rig, so they share one cooldown with any tentacle armor (the armor comes first).
 *
 * In the light, hidden (Concealment), surging (turned into darkness) or flying, the tentacles sink back in and strike
 * nothing; the model hides them then too.
 */
public final class NightTendrilsBoon implements UniquenessBoon {
    /** On the worn boots' CUSTOM_DATA: how many tentacles stand out of the back (absent: none). Read by the model. */
    public static final String SHOWN = "coi_unlit_tendrils";
    /** A strike's windup and whole length, in ticks, as the armor's (a little quicker, so four can strike twice a second). */
    private static final int WINDUP = 5, ANIMATION = 10;

    /** Who has the tentacles out right now, renewed every second: how they strike, and for whom. */
    private record Armed(TentacleCombat.Profile profile, Wielder wielder, long until) {}
    private static final Map<UUID, Armed> ARMED = PlayerMap.concurrent(PlayerMap.Clear.LOGOUT);     // forgotten on logout

    static {
        TentacleCombat.addRig(NightTendrilsBoon::rig);
    }

    private final int[] count;
    private final float[] damage;
    private final double[] range;

    public NightTendrilsBoon(int[] count, float[] damage, double[] range) {
        this.count = count;
        this.damage = damage;
        this.range = range;
    }

    @Override
    public Component describe() {
        return Component.literal("Night's Tendrils: in the dark " + count[0] + " shadow tentacles (Active " + count[count.length - 1]
                + ") grow from your back, like the Inevitability armor's, and strike the nearest hostile mob within "
                + (int) range[0] + " blocks (Active " + (int) range[range.length - 1] + "), " + lashes(count[0])
                + " strike a second (Active " + lashes(count[count.length - 1]) + ") of " + hearts(damage[0])
                + " hearts (Active " + hearts(damage[damage.length - 1]) + "). They sink back in while you fly or turn into darkness.");
    }

    static int lashes(int tentacles) {
        return Math.max(1, tentacles / 2);
    }

    static String hearts(float damage) {
        float h = damage / 2;
        return h == Math.round(h) ? String.valueOf(Math.round(h)) : String.valueOf(h);
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        if (!w.worn() || !out(player)) {
            putAway(w);
            return;
        }
        int tentacles = w.at(count);
        TentacleCombat.Profile profile = new TentacleCombat.Profile(w.at(range), w.at(damage),
                Math.max(ANIMATION, 20 / lashes(tentacles)), WINDUP, ANIMATION);
        // Renewed each second; a little over, so a late second never drops a strike in its windup.
        ARMED.put(player.getUUID(), new Armed(profile, w, w.level().getGameTime() + 30));
        show(w.stack(), tentacles);
    }

    @Override
    public void idle(Wielder w) {
        putAway(w);
    }

    /** Whether the tentacles can stand out now: in the dark, not hidden, not turned into darkness, not flying. */
    private static boolean out(ServerPlayer player) {
        return Tentacles.inDark(player) && !Concealment.isHidden(player) && Surge.level(player) <= 0
                && !player.getAbilities().flying && !player.isFallFlying();
    }

    private static void show(ItemStack boots, int tentacles) {
        CustomData data = boots.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.copyTag().getIntOr(SHOWN, 0) == tentacles) return;   // only sync a change
        CustomData.update(DataComponents.CUSTOM_DATA, boots, tag -> tag.putInt(SHOWN, tentacles));
    }

    private static void putAway(Wielder w) {
        ARMED.remove(w.player().getUUID());
        ItemStack boots = w.stack();
        CustomData data = boots.isEmpty() ? null : boots.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.copyTag().contains(SHOWN))
            CustomData.update(DataComponents.CUSTOM_DATA, boots, tag -> tag.remove(SHOWN));
    }

    /** TentacleCombat asks every tick: this wearer's tentacles, or null. */
    private static TentacleCombat.Rig rig(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return null;
        Armed armed = ARMED.get(player.getUUID());
        if (armed == null) return null;
        Wielder w = armed.wielder();
        if (w.player() != player || player.level() != w.level() || w.level().getGameTime() > armed.until()) {
            ARMED.remove(player.getUUID());
            return null;
        }
        // Checked each tick too, so taking flight or dissolving stops a strike at once.
        if (!w.worn() || !out(player)) return null;
        return new TentacleCombat.Rig(w.stack(), w.uniqueness().wornSlot(), armed.profile(), TentacleCombat::hostile, impact(w));
    }

    /** As the armor's strike, but marked as a tentacle's lash and told to the Tentacles listeners (Fed Tentacles). */
    private static TentacleCombat.Impact impact(Wielder w) {
        return new TentacleCombat.Impact() {
            @Override
            public boolean hurt(ServerLevel level, LivingEntity wearer, LivingEntity target, DamageSource source, float amount) {
                return Tentacles.asLash(() -> target.hurtServer(level, source, amount));
            }

            @Override
            public void landed(ServerLevel level, LivingEntity wearer, LivingEntity target) {
                TentacleCombat.TENTACLES.landed(level, wearer, target);
                Tentacles.landed(w, target);
            }
        };
    }

    /**
     * When the wielder's tentacles stand out of their back (the boots show some), the boots' model lashes one of them
     * at 'target' and this returns true; otherwise false (the caller draws its own lash).
     */
    public static boolean showLash(Wielder w, LivingEntity target) {
        if (!w.worn()) return false;
        ItemStack boots = w.stack();
        CustomData data = boots.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.copyTag().getIntOr(SHOWN, 0) <= 0 || !out(w.player())) return false;
        TentacleCombat.showStrike(w.level(), boots, target, 3, 9);
        return true;
    }
}
