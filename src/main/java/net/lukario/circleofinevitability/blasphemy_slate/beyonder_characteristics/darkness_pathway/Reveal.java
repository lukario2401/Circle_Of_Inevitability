package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.HiddenBlocks;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHappened;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Reveal: Erase the other way round. Everything hidden comes out; aimed down at the ground, what happened here stands up as a scene (combat/WhatHappened);
 * aimed at a Beyonder that is nearly dead, its characteristic comes out of it, clean.
 */
final class Reveal {

    static final double WIDE = 48, WIDER = 128, ASKS = 24, HERE = 16;
    static final int SEEN = 200, FOR_LONG = 6000, MINUTES = 12000, A_DAY = 24000, SCENE = 200, LINES = 40;
    static final float WEAK = .2f;

    private Reveal() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, ASKS);
        if (target instanceof Mob mob && BeyonderMobs.isBeyonder(mob) && mob.getHealth() < mob.getMaxHealth() * WEAK) {
            pulls(player, sl, mob);
            return AbilityWheel.Result.DONE;
        }
        if (target == null && player.getXRot() > 45 && player.pick(8, 1, false).getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            scene(player, sl, player.pick(8, 1, false).getLocation());
            return AbilityWheel.Result.DONE;
        }
        reveals(player, sl);
        return AbilityWheel.Result.DONE;
    }

    // ---------- whatever hides ----------

    static void reveals(LivingEntity you, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(you);
        double radius = sequence == 0 ? WIDER : WIDE;
        Vec3 from = you.position();
        ConcealmentFx.reveal(Eyes.all(sl), you, radius);
        int ticks = sequence == 0 ? FOR_LONG : SEEN;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(radius), one -> one != you && one.isAlive() && one.distanceTo(you) <= radius && isHidden(one) && !Spells.isFriend(you, one)))
            Later.run(sl, ConcealmentFx.revealed(radius, one.position().distanceTo(from)), () -> {
                if (!one.isAlive() || one.level() != sl) return;
                comesOut(one, ticks);
                ConcealmentFx.isRevealed(Eyes.all(sl), one, Math.min(ticks, 600), DarknessPathway.tag("revealed", one));
                if (one instanceof ServerPlayer player) DarknessHud.sign(player, DarknessHud.Sign.SEEN_THROUGH, 60);
            });
        int blocks = HiddenBlocks.showNear(sl, from, radius, owner -> owner != you && !Spells.isFriend(you, owner));
        List<Seclusion> places = Seclusion.hidden(sl).stream().filter(one -> one.center().distanceTo(from) <= radius + one.radius()).toList();
        if (!(you instanceof ServerPlayer player)) return;
        if (blocks > 0) player.sendSystemMessage(Component.literal(blocks + " blocks here were hidden from you."));
        for (Seclusion one : places) player.sendSystemMessage(Component.literal("There is a hidden place at " + net.minecraft.core.BlockPos.containing(one.center()).toShortString() + "."));
    }

    static boolean isHidden(LivingEntity one) { return Concealment.isHidden(one) || Phase.isPhased(one) || Exile.isExiled(one) || HiddenBody.isHidden(one) || Unnoticed.isUnnoticed(one) || one.isInvisible() && !WildSpirits.isWild(one) && !net.lukario.circleofinevitability.status.Construct.isBuilt(one); }

    static void comesOut(LivingEntity one, int ticks) {
        Exile.bringBack(one);
        Phase.leave(one);
        DarkMist.lifts(one);
        Concealment.reveal(one);
        HiddenBody.show(one);
        Unnoticed.end(one);
        if (one instanceof ServerPlayer player) FalseName.clear(player);
        Exposed.apply(one, ticks);
    }

    // ---------- what happened here ----------

    private static void scene(ServerPlayer player, ServerLevel sl, Vec3 at) {
        int sequence = DarknessPathway.sequenceOf(player);
        List<WhatHappened.Deed> deeds = WhatHappened.near(sl, at, HERE, sequence <= 1 ? A_DAY : MINUTES);
        List<ServerPlayer> seers = sequence > 1 ? List.of(player) : sl.players().stream().filter(one -> one.distanceTo(player) <= HERE).toList();
        ConcealmentFx.scene(Eyes.only(sl, seers), at, player.getYRot() + 180, SCENE, DarknessPathway.tag("scene", player));
        if (deeds.size() > LINES) deeds = deeds.subList(deeds.size() - LINES, deeds.size());
        AbilityList list = AbilityList.create("darkness_scene").title("What happened here").hint(deeds.isEmpty() ? "Nothing that anybody did" : "The latest is first");
        for (int i = deeds.size() - 1; i >= 0; i--) {
            WhatHappened.Deed deed = deeds.get(i);
            boolean hidden = deed.who() != null && deed.who() != player && Information.blocked(player, deed.who());
            list.row(DarknessPathway.icon("reveal"), (hidden ? "Somebody" : deed.name()) + " " + deed.does(), deed.ago(sl));
        }
        for (ServerPlayer one : seers) list.open(one);
    }

    // ---------- a characteristic ----------

    /** It comes out clean and flies to you; what is left is an ordinary creature. */
    private static void pulls(ServerPlayer player, ServerLevel sl, Mob mob) {
        String pathway = BeyonderMobs.pathway(mob);
        int sequence = BeyonderMobs.sequence(mob);
        ConcealmentFx.characteristic(Eyes.all(sl), mob, player);
        BeyonderMobs.clear(mob);
        Later.run(sl, ConcealmentFx.CHARACTERISTIC_OUT, () -> {
            Vec3 at = player.isAlive() && player.level() == sl ? player.position().add(0, .5, 0) : mob.position().add(0, .5, 0);
            ItemEntity item = new ItemEntity(sl, at.x, at.y, at.z, BeyonderCharacteristicItem.of(pathway, sequence));
            item.setPickUpDelay(0);
            sl.addFreshEntity(item);
        });
    }
}
