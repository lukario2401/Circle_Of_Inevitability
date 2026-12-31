package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Give a Face: somebody else gets one from your list for two minutes: a friend, a puppet, an enemy (its friends strike at it), a group, a thing. */
final class GiveAFace {

    static final int TICKS = 2400, BECOMES = 1200;
    static final double REACH = 16, GROUP = 8;

    private GiveAFace() {}

    static void choose(ServerPlayer player) {
        TakeAFace.pick(player, "Which face do they get?", true, (you, look) -> {
            Kept.of(you).put("fool_gives", look.save());
            FoolPathway.fire(you, "give_a_face");
        });
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        double reach = FoolPathway.grownReach(player, 4, REACH);
        Guise.Look look = Guise.Look.load(Kept.of(player).getCompoundOrEmpty("fool_gives"));
        if (look == null) return FoolPathway.refuse(player, "Choose a face first");
        if (look.person() != null && !net.lukario.circleofinevitability.Config.foolFacesFoolPlayers) return FoolPathway.refuse(player, "On this server nobody can look like another player");
        LivingEntity one = Spells.aimLiving(player, sl, reach, false, who -> who != player && (Spells.isFriend(player, who) || sequence <= 3 && Spells.isEnemy(player, who)));
        if (one == null) {
            if (sequence <= 1 && player.pick(reach, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS) return aThing(player, sl, hit.getBlockPos(), look, sequence);
            return FoolPathway.refuse(player, sequence <= 3 ? "Look at somebody" : "Look at a friend or a puppet");
        }
        List<LivingEntity> all = new ArrayList<>(List.of(one));
        boolean enemy = Spells.isEnemy(player, one);
        if (sequence <= 2) for (LivingEntity other : enemy ? FoolPathway.foes(player, sl, one.position(), GROUP) : Spells.alliesAround(player, sl, one.position(), GROUP)) if (other != player && !all.contains(other)) all.add(other);
        for (LivingEntity who : all) gives(player, sl, who, look, sequence);
        return AbilityWheel.Result.DONE;
    }

    static void gives(LivingEntity you, ServerLevel sl, LivingEntity who, Guise.Look look, int sequence) {
        int ticks = FoolPathway.grownTime(you, 4, TICKS);
        FacesFx.gives(Eyes.all(sl), you, who);
        Later.run(sl, FacesFx.FACE_ON, () -> {
            if (!who.isAlive() || who.level() != sl || !Guise.wear(who, look, sequence == 0 ? 0 : ticks)) return;
            if (Spells.isEnemy(you, who)) {
                FiveEyes.fallsFor(you, who, "given_face");
                WipeTheFace.unknown(you, sl, who, FoolPathway.great(who) ? 100 : 200);
            }
            if (sequence == 0 && who instanceof Mob mob) becomes(mob, look, sl);
        });
    }

    /** Sequence 0: a creature that wears it for a minute is what it looks like. */
    private static void becomes(Mob mob, Guise.Look look, ServerLevel sl) {
        if (look.type() == null || look.type() == mob.getType() || Spells.isBoss(mob)) return;
        Later.run(sl, BECOMES, () -> {
            if (!mob.isAlive() || mob.level() != sl || Guise.of(mob) != look) return;
            turns(mob, look, sl);
        });
    }

    @SuppressWarnings("unchecked")
    static void turns(Mob mob, Guise.Look look, ServerLevel sl) {
        boolean was = Puppets.is(mob);
        var data = mob.getPersistentData().copy();
        LivingEntity master = Puppets.master(mob);
        Guise.takeOff(mob);
        Mob now = mob.convertTo((EntityType<? extends Mob>) look.type(), ConversionParams.single(mob, true, true), made -> {});
        if (now == null) return;
        now.setPersistenceRequired();
        if (was && master != null) Puppets.replaces(master, mob, now, data);
    }

    /** A chest looks like a stone, and a stone like a guard. */
    private static AbilityWheel.Result aThing(ServerPlayer you, ServerLevel sl, BlockPos pos, Guise.Look look, int sequence) {
        int ticks = sequence == 0 ? 24000 : FoolPathway.grownTime(you, 4, TICKS);
        Vec3 at = look.kind() == Guise.Kind.THING ? Vec3.atBottomCenterOf(pos) : Vec3.atBottomCenterOf(pos.above());
        FacesFx.givesToAThing(Eyes.all(sl), at, 1);
        Later.run(sl, FacesFx.FACE_ON, () -> {
            for (Entity old : sl.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at, at).inflate(.6), one -> Guise.isFace(one) && Guise.bodyOf(one) == null)) old.discard();
            Guise.figure(sl, at, you.getYRot() + 180, look, ticks);
        });
        return AbilityWheel.Result.DONE;
    }
}
