package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6, the Hydra half (Sequence 3): heads from eaten characteristics (Heads keeps them, Eating grows them), and seals are food
 * (Seals finds them).
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerHydra implements TailDevourerPart {

    static final int SEAL_COST = 18000;
    static final int NINE_COST = 24000;

    // Devour the Seal, Nine Strikes
    static final double SEAL_RANGE = 32, NINE_RANGE = 32;
    static final float OWN_HEAD = 40, BREATH = 24, CASTS_AT = 0.6f, DELICACY = 1.25f;
    /** When there are more heads than enemies, each further head on the same one does this much. */
    static final float CROWDED = 0.5f;
    private static final int BETWEEN = 2, FALLS_ON = 4;

    // Where one falls, two grow
    static final int FALLS_EVERY = 300, GRACE = 20;
    static final float TWIN = 0.6f, LEAST_LEFT = 0.2f;

    /** What a head may cast: the rest (blessings, forms, steps, servants, insight) is no attack, and it breathes instead. */
    private static final Set<MobAutoKit.Kind> ATTACKS = EnumSet.of(MobAutoKit.Kind.BOLT, MobAutoKit.Kind.AREA, MobAutoKit.Kind.CONTROL, MobAutoKit.Kind.CURSE, MobAutoKit.Kind.LIGHT);

    /** When each one's last head fell. */
    private static final Map<UUID, Long> FELL = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    @Override public void setUp() {
        Devoured.standsOn(Eating.EATEN, 6);                         // and with it its wheel is known before anyone looks a power up
        BeyonderMobs.addDeathRule((sl, body, killer) -> {
            if (!(body instanceof Player) && TailDevourer.isTailDevourer(body, TailDevourer.HYDRA) && !Marionette.isSummoned(body) && !Projection.is(body)) dropHeads(body, killer, sl);
            return BeyonderMobs.Death.PASS;
        });
    }

    // =========================
    // Devour the Seal
    // =========================

    static AbilityWheel.Result devourTheSeal(ServerPlayer player, ServerLevel sl) {
        if (!devourTheSeal((LivingEntity) player, sl)) return TailDevourer.refuse(player, "There is no seal, ward or wall there to eat.");
        return AbilityWheel.Result.DONE;
    }

    /** Whatever seal, ward or field the caster looks at goes down. False: there is none. */
    static boolean devourTheSeal(LivingEntity caster, ServerLevel sl) {
        Seals.Found found = Seals.aimed(caster, sl, TailDevourer.reach(caster, SEAL_RANGE));
        if (found == null || !found.eat().getAsBoolean()) return false;
        TailDevourerFxHigher.sealEaten(caster, sl, found.at(), Math.min(Seals.LARGEST, found.radius()));
        Stomach.swallow(caster, Seals.morsel(found));
        Spells.tell(caster, Component.literal(found.name() + " goes down."));
        return true;
    }

    // =========================
    // Nine Strikes
    // =========================

    static AbilityWheel.Result nineStrikes(ServerPlayer player, ServerLevel sl) {
        if (nineStrikes((LivingEntity) player, sl) == 0) return TailDevourer.refuse(player, "There is nobody here for your heads.");
        return AbilityWheel.Result.DONE;
    }

    /** Every head strikes, each at an enemy of its own as long as there are enough. How many heads strike. */
    static int nineStrikes(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> enemies = enemiesOf(caster, sl);
        if (enemies.isEmpty()) return 0;
        List<Integer> heads = new ArrayList<>(List.of(Heads.OWN));
        for (Head head : heads(caster)) if (standsAt(head)) heads.add(head.slot);
        TailDevourerFxHigher.nineStrikes(caster, sl);
        for (int i = 0; i < heads.size(); i++) {
            int slot = heads.get(i);
            LivingEntity target = enemies.get(i % enemies.size());
            float strength = i < enemies.size() ? 1 : CROWDED;
            Later.run(sl, i * BETWEEN, () -> {
                if (Spells.casterStillHere(caster, sl) && target.isAlive()) strikeWith(caster, target, sl, slot, strength);
            });
        }
        return heads.size();
    }

    /** Within reach and in sight: the one they look at first, then the nearest. */
    private static List<LivingEntity> enemiesOf(LivingEntity caster, ServerLevel sl) {
        double range = TailDevourer.reach(caster, NINE_RANGE);
        List<LivingEntity> all = new ArrayList<>(Spells.enemiesAround(caster, sl, caster.position(), range));
        all.removeIf(one -> !caster.hasLineOfSight(one) || !Spells.canBeChosen(caster, one));
        LivingEntity aimed = Spells.aimEnemy(caster, sl, range);
        all.sort(Comparator.comparingDouble(one -> one == aimed ? -1 : one.distanceToSqr(caster)));
        return all;
    }

    // =========================
    // The heads
    // =========================

    /** One head (from Sequence 3). slot 0 to 7. id: the kept ability it casts (combat/Devoured), "" for none. fallenFor: ticks until it is back, 0: it is there. */
    record Head(int slot, String pathway, String id, int rgb, int fallenFor) {}

    /** This one's heads without its own ninth. A mob of this Pathway has 3 to 8 of random Pathways, from its UUID. */
    static List<Head> heads(LivingEntity one) {
        if (!TailDevourer.isTailDevourer(one, TailDevourer.HYDRA)) return List.of();
        List<Head> all = new ArrayList<>();
        for (Heads.Grown head : Heads.of(one)) all.add(new Head(all.size(), head.pathway(), head.id(), head.rgb(), Heads.left(one, head)));
        return all;
    }

    /** It is there, or two small ones stand in for it. */
    private static boolean standsAt(Head head) {
        return head.fallenFor == 0 || isTwin(head);
    }

    /** It fell less than 30 seconds ago: two smaller ones strike in its place. */
    static boolean isTwin(Head head) {
        return head.fallenFor > Heads.REGROWS - Heads.TWINS;
    }

    /** One head strikes 'target' at 'strength' times what it does in Nine Strikes. slot 8: its own. False when it is fallen or not there. */
    static boolean strikeWith(LivingEntity caster, LivingEntity target, ServerLevel sl, int slot, float strength) {
        if (slot == Heads.OWN) {
            if (!TailDevourer.isTailDevourer(caster, TailDevourer.HYDRA)) return false;
            TailDevourerFxHigher.headStrikes(caster, sl, slot, target, TailDevourerFx.WINE);
            Later.run(sl, FALLS_ON, () -> {
                if (Spells.casterStillHere(caster, sl) && target.isAlive()) bites(caster, target, sl, strength);
            });
            return true;
        }
        List<Head> all = heads(caster);
        if (slot < 0 || slot >= all.size() || !standsAt(all.get(slot))) return false;
        Head head = all.get(slot);
        float worth = strength * (Heads.isDelicacy(head.pathway) ? DELICACY : 1);
        if (!isTwin(head)) return strikes(caster, target, sl, head, worth);
        strikes(caster, target, sl, head, worth * TWIN);
        Later.run(sl, FALLS_ON * 2, () -> {
            if (Spells.casterStillHere(caster, sl) && target.isAlive()) strikes(caster, target, sl, head, worth * TWIN);
        });
        return true;
    }

    private static void bites(LivingEntity caster, LivingEntity target, ServerLevel sl, float strength) {
        float before = target.getHealth();
        Spells.strike(caster, target, OWN_HEAD * strength * TailDevourer.might(caster, TailDevourer.HYDRA));
        if (target.getHealth() < before) TailDevourerGlutton.bitten(caster, target, sl);
    }

    /** It casts what was kept from it, or breathes in its colour. */
    private static boolean strikes(LivingEntity caster, LivingEntity target, ServerLevel sl, Head head, float worth) {
        TailDevourerFxHigher.headStrikes(caster, sl, head.slot, target, head.rgb);
        if (caster instanceof ServerPlayer player && isAttack(player, head.id) && castAt(player, target, head.id, CASTS_AT * worth)) return true;
        Later.run(sl, FALLS_ON, () -> {
            if (Spells.casterStillHere(caster, sl) && target.isAlive()) Spells.strike(caster, target, BREATH * worth * TailDevourer.might(caster, TailDevourer.HYDRA));
        });
        return true;
    }

    /** The head looks at its own enemy, whatever its owner looks at. */
    private static boolean castAt(ServerPlayer player, LivingEntity target, String id, float strength) {
        float yaw = player.getYRot(), pitch = player.getXRot(), head = player.getYHeadRot();
        Spells.faceNow(player, target.getBoundingBox().getCenter());
        try {
            return Devoured.cast(player, id, 0, strength);
        } finally {
            player.setYRot(yaw);
            player.setXRot(pitch);
            player.yRotO = yaw;
            player.xRotO = pitch;
            player.setYHeadRot(head);
        }
    }

    /** Read from its name and its hover text, as the mobs' own versions are. */
    static boolean isAttack(ServerPlayer player, String id) {
        AbilityCatalog.Power power = id.isEmpty() ? null : Devoured.resolve(id);
        if (power == null) return false;
        String name = AbilityCatalog.shortName(power);
        var entry = power.cast().entry();
        return ATTACKS.contains(MobAutoKit.kindOf(name, name + " | " + (entry == null ? "" : entry.description(player))));
    }

    /** All heads are back at once (Swallow Your Own Tail). */
    static void regrow(LivingEntity one) {
        Heads.regrow(one);
        FELL.remove(one.getUUID());
    }

    // =========================
    // Where one falls, two grow
    // =========================

    /** Whether something of the Pathway already keeps this one from dying now (one answer for each blow): a head can still fall for it. */
    static boolean headCanFall(LivingEntity one) {
        Long fell = FELL.get(one.getUUID());
        if (fell != null && one.level().getGameTime() - fell < FALLS_EVERY) return false;
        return heads(one).stream().anyMatch(head -> head.fallenFor == 0);
    }

    /** A killing blow takes a head instead. False: none can fall, or nothing may stop this death. */
    static boolean headFalls(LivingEntity one, ServerLevel sl, DamageSource source) {
        if (!headCanFall(one) || !DeathSaves.check(one, source).rules(Decree.Rule.STAND_INS).claim()) return false;
        Head falls = heads(one).stream().filter(head -> head.fallenFor == 0).reduce((first, second) -> second).orElseThrow();     // the youngest goes first
        Heads.fall(one, falls.slot);
        FELL.put(one.getUUID(), sl.getGameTime());
        DeathSaves.undoBlow(one);
        one.setHealth(Math.max(one.getHealth(), one.getMaxHealth() * LEAST_LEFT));
        DeathSaves.grace(one, GRACE);
        TailDevourerFxHigher.headFalls(one, sl, falls.slot);
        Spells.tell(one, Component.literal("The head of the " + falls.pathway + " dies for you. Two small ones come up."));
        return true;
    }

    @Override public boolean dying(LivingDeathEvent event) {
        return event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel sl && headFalls(player, sl, event.getSource());
    }

    /** A mob's answer comes before BeyonderMobs lets its characteristic drop (both would be LOW). */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class HydraEvents {
        private HydraEvents() {}

        @SubscribeEvent
        public static boolean onTailDevourerMobDying(LivingDeathEvent event) {
            LivingEntity one = event.getEntity();
            return !(one instanceof Player) && one.level() instanceof ServerLevel sl && headFalls(one, sl, event.getSource());
        }
    }

    /** Behind the shoulders while they fight, and a word when one is back. */
    @Override public void second(ServerPlayer player, ServerLevel sl) {
        Eating.second(player);
        if (!TailDevourer.isTailDevourer(player, TailDevourer.HYDRA)) return;
        List<Head> all = heads(player);
        long now = sl.getGameTime();
        List<Heads.Grown> grown = Heads.of(player);
        for (Head head : all) {
            long back = grown.get(head.slot).back();
            if (back > now - 20 && back <= now) TailDevourerFxHigher.headGrows(player, sl, head.slot, head.rgb);
        }
        if (TailDevourerHunger.isFighting(player)) TailDevourerFxHigher.heads(player, sl, all.stream().map(head -> head.fallenFor > 0 ? 0 : head.rgb).toList());
    }

    // =========================
    // What it drops
    // =========================

    /** A player killed by somebody. (A mob's heads fall by the death rule in setUp.) */
    @Override public void died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        Entity killer = event.getSource().getEntity();
        if (killer instanceof LivingEntity && killer != player && TailDevourer.isTailDevourer(player, TailDevourer.HYDRA)) dropHeads(player, killer, sl);
    }

    /**
     * One head comes apart from it and is a characteristic again; all of them when another Tail Devourer killed it. A player loses
     * that head, the ability they had from it and its Appetite. How many.
     */
    static int dropHeads(LivingEntity body, Entity killer, ServerLevel sl) {
        List<Heads.Grown> all = Heads.of(body);
        int count = killer instanceof LivingEntity winner && winner != body && TailDevourer.isTailDevourer(winner, TailDevourer.TRAMP) ? all.size() : Math.min(1, all.size());
        for (int i = 0; i < count; i++) {
            int slot = all.size() - 1 - i;
            Heads.Grown head = all.get(slot);
            if (body instanceof ServerPlayer player) {
                Heads.drop(player, slot);
                if (!head.id().isEmpty()) Devoured.forget(player, head.id());
                TailDevourerHunger.addAppetite(player, -1);
            }
            ItemEntity item = new ItemEntity(sl, body.getX(), body.getY() + 0.5, body.getZ(), BeyonderCharacteristicItem.of(head.pathway(), head.sequence()));
            item.setDefaultPickUpDelay();
            sl.addFreshEntity(item);
        }
        return count;
    }

    @Override public void clearState(Player player) {
        FELL.remove(player.getUUID());
        Eating.clearState(player);
    }

    @Override public void stops() {
        FELL.clear();
    }
}
