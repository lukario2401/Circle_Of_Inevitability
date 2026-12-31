package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.ParasiteControl;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Through Its Eyes: you see, hear and steer one of your puppets (status/Parasite, ParasiteControl) while your own body stands there with closed eyes. Whoever
 * destroys that body throws you back into it. With a worm in the puppet keys 1 to 5 come out of its hands (PuppetPowers).
 */
final class ThroughItsEyes {

    static final String HOME = "fool_home";
    static final double NEAR = 64;
    static final float PAIN = .25f, THROWN_BACK = .5f;
    private static final int LOOK = 200;
    private static final ParasiteControl.Settings STEERS = new ParasiteControl.Settings(60, 1.2, 1.7, 3.5, 10, 4, 24, 25, 32);

    private static final Parasite.Hooks HOOKS = new Parasite.Hooks() {
        @Override public boolean allowsKey(int key) { return key <= 5; }
        @Override public ParasiteControl.Settings control(LivingEntity host) { return STEERS; }
        @Override public void tick(ServerPlayer you, LivingEntity host, ServerLevel sl, int inside) {
            if (!Puppets.isOf(host, you) && !CallItUp.steers(you, host)) Parasite.leave(you, Parasite.End.LEFT);
            else if (inside % 20 == 1) {
                FoolHud.sign(you, FoolHud.Sign.PUPPET, 25);
                if (FoolPathway.sequenceOf(you) <= 2) for (Mob one : Puppets.near(you, 512)) EntitySight.show(you, one, 25);   // all of them, as lights
            }
        }
        @Override public void left(ServerPlayer you, LivingEntity host, ServerLevel sl, Parasite.End why) {
            if (host != null) ThreadsFx.intoItsEyesEnds(Eyes.all(sl), you, host, FoolPathway.tag("eyes_of", you));
        }
    };

    private ThroughItsEyes() {}

    static void init() {
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (wanted == null || !(in(player) instanceof Mob puppet)) return wanted;
            return hands(player, sl, puppet, wanted) ? null : wanted;
        });
    }

    /** The puppet you are in, or null. */
    static @Nullable Mob in(Player you) { return Parasite.hostOf(you) instanceof Mob mob && Puppets.isOf(mob, you) ? mob : null; }

    /** What you cast comes out of the puppet, and at Sequence 0 out of all of them. False: it is nothing a puppet can do, so it is you who does it. */
    private static boolean hands(ServerPlayer you, ServerLevel sl, Mob puppet, AbilityWheel.Entry wanted) {
        PuppetPowers.Power power = PuppetPowers.of(wanted.key());
        if (power == null) return false;
        List<Mob> all = FoolPathway.sequenceOf(you) == 0 ? Puppets.near(you, 512) : List.of(puppet);
        for (Mob one : all) {
            LivingEntity target = one == puppet ? looks(you, puppet, sl, power.range()) : one.getTarget();
            if (target == null) target = Spells.nearest(FoolPathway.foes(you, sl, one.position(), power.range()), one.position());
            if (target != null) power.does().does(one, target, sl);
        }
        return true;
    }

    private static @Nullable LivingEntity looks(ServerPlayer you, Mob puppet, ServerLevel sl, double range) {
        Vec3 from = puppet.getEyePosition(), way = you.getLookAngle();
        LivingEntity best = null;
        double close = .9;
        for (LivingEntity one : FoolPathway.foes(you, sl, from, range)) {
            double dot = one.getBoundingBox().getCenter().subtract(from).normalize().dot(way);
            if (dot > close && puppet.hasLineOfSight(one)) {
                close = dot;
                best = one;
            }
        }
        return best;
    }

    /** Anybody slips into a body that is not theirs (one that was called up) and steers it. Their own stands where it is, with closed eyes, and they are back in it afterwards. */
    static boolean slips(ServerPlayer who, ServerLevel there, Mob mob) {
        if (Parasite.isInside(who) || !(who.level() instanceof ServerLevel from)) return false;
        Vec3 here = who.position();
        CompoundTag home = new CompoundTag();
        home.putString("world", from.dimension().toString());
        home.store("at", Vec3.CODEC, here);
        home.putFloat("yaw", who.getYRot());
        home.putInt("until", who.tickCount + 100);
        Kept.of(who).put(HOME, home);
        LivingEntity body = body(who, from, here);
        if (!Teleport.of(who).ignoringTeleportRoots().goTo(there, mob.position())) {
            if (body != null) FalseBody.end(body);
            Kept.of(who).remove(HOME);
            return false;
        }
        Later.run(there, 1, () -> { if (who.isAlive() && mob.isAlive()) enters(who, there, from, here, mob); });
        return true;
    }

    static double reach(LivingEntity you) { return FoolPathway.sequenceOf(you) <= 3 ? Double.MAX_VALUE : NEAR; }

    static void choose(ServerPlayer player) {
        List<String> ids = new ArrayList<>(Puppets.list(player).keySet());
        AbilityList list = AbilityList.create("fool_eyes_of").title("Through whose eyes?").hint(ids.isEmpty() ? "You have no puppet yet" : "");
        String chosen = Kept.chosen(player, "through_its_eyes", "");
        for (String id : ids) list.row(FoolPathway.icon("through_its_eyes"), row(player, id)[0], row(player, id)[1]).marked(id.equals(chosen));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0 || picks.getFirst() >= ids.size()) return;
            Kept.choose(you, "through_its_eyes", ids.get(picks.getFirst()));
            FoolPathway.fire(you, "through_its_eyes");
        }).open(player);
    }

    /** A puppet in a list: its name, and how far away it is. */
    static String[] row(ServerPlayer you, String id) {
        CompoundTag one = Puppets.list(you).getCompoundOrEmpty(id);
        boolean here = one.getStringOr("world", "").equals(you.level().dimension().toString());
        return new String[]{one.getStringOr("name", "Puppet"), here ? Math.round(Puppets.seen(one).distanceTo(you.position())) + " blocks" : "In another world"};
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (in(player) != null) {
            Parasite.leave(player, Parasite.End.LEFT);
            return AbilityWheel.Result.FREE;
        }
        Mob puppet = Puppets.aimed(player, sl, NEAR);
        String id = puppet != null ? puppet.getStringUUID() : Kept.chosen(player, "through_its_eyes", "");
        if (!Puppets.list(player).contains(id)) {
            List<Mob> all = Puppets.of(player);
            if (all.isEmpty()) return FoolPathway.refuse(player, "You have no puppet to look through");
            id = all.getFirst().getStringUUID();
        }
        CompoundTag one = Puppets.list(player).getCompoundOrEmpty(id);
        ServerLevel there = Teleport.levelNamed(sl.getServer(), one.getStringOr("world", ""));
        if (there == null || there != sl && FoolPathway.sequenceOf(player) > 1 || there == sl && Puppets.seen(one).distanceTo(player.position()) > reach(player)) return FoolPathway.refuse(player, "It is too far away for your threads");
        UUID who = UUID.fromString(id);
        // your body stays here
        CompoundTag home = new CompoundTag();
        home.putString("world", sl.dimension().toString());
        home.store("at", Vec3.CODEC, player.position());
        home.putFloat("yaw", player.getYRot());
        home.putInt("until", player.tickCount + 100);
        Vec3 here = player.position();
        if (there == sl && Puppets.find(sl, who) instanceof Mob near) {
            Kept.of(player).put(HOME, home);
            return enters(player, sl, sl, here, near) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
        }
        // nobody has seen it for a while: go there, and look for it as soon as the place is loaded
        there.getChunkAt(net.minecraft.core.BlockPos.containing(Puppets.seen(one)));
        Vec3 at = Puppets.seen(one);
        Later.repeat(sl, 5, 60, tick -> {
            if (!(there.getEntity(who) instanceof Mob far) || !player.isAlive() || player.level() != sl) return tick < 55 && player.isAlive();
            Kept.of(player).put(HOME, home);
            LivingEntity body = body(player, sl, here);
            if (Teleport.of(player).ignoringTeleportRoots().goTo(there, at)) Later.run(there, 1, () -> { if (player.isAlive() && far.isAlive()) enters(player, there, sl, here, far); });
            else if (body != null) FalseBody.end(body);
            return false;
        });
        return AbilityWheel.Result.DONE;
    }

    private static @Nullable LivingEntity body(ServerPlayer you, ServerLevel sl, Vec3 at) {
        return FalseBody.leave(you).lasts(72000).health(Math.max(20, you.getMaxHealth())).stands().onDestroyed(by -> {
            you.setHealth(Math.max(1, you.getHealth() * (1 - THROWN_BACK)));
            Spells.tell(you, Component.literal("Somebody has struck your body, and you are back in it."));
            Parasite.leave(you, Parasite.End.LEFT);
        }).at(sl, at);
    }

    private static boolean enters(ServerPlayer you, ServerLevel sl, ServerLevel homeWorld, Vec3 home, Mob puppet) {
        LivingEntity body = FalseBody.of(you).isEmpty() ? body(you, homeWorld, home) : null;
        if (!Parasite.enter(you, puppet, 0, HOOKS)) {
            if (body != null) FalseBody.end(body);
            Kept.of(you).remove(HOME);
            return false;
        }
        Kept.of(you).getCompoundOrEmpty(HOME).putInt("until", 0);
        ThreadsFx.intoItsEyes(Eyes.all(sl), body != null ? body : you, puppet, LOOK, FoolPathway.tag("eyes_of", you));
        if (FoolPathway.sequenceOf(you) <= 4) Spells.tell(you, Component.literal(knows(puppet, sl)));
        return true;
    }

    /** What it remembers. */
    static String knows(Mob puppet, ServerLevel sl) {
        LivingEntity kin = Spells.nearest(sl.getEntitiesOfClass(Mob.class, puppet.getBoundingBox().inflate(64), one -> one != puppet && one.getType() == puppet.getType() && !Puppets.is(one)), puppet.position());
        return puppet.getPersistentData().getStringOr("fool_came", "It remembers nothing.") + (kin == null ? "" : " Others like it are at " + kin.blockPosition().toShortString() + ".");
    }

    /** Your home waits: as soon as you are in no puppet any more, you stand where your body stood. */
    static void tick(ServerPlayer you) {
        if (!Kept.of(you).contains(HOME) || Parasite.isInside(you)) return;
        CompoundTag home = Kept.of(you).getCompoundOrEmpty(HOME);
        int until = home.getIntOr("until", 0);
        if (until > you.tickCount && until - you.tickCount <= 100) return;                             // still on the way
        Kept.of(you).remove(HOME);
        FalseBody.endAll(you);
        ServerLevel world = Teleport.levelNamed(you.level().getServer(), home.getStringOr("world", ""));
        Vec3 at = home.read("at", Vec3.CODEC).orElse(null);
        if (world == null || at == null) return;
        Teleport back = Teleport.of(you).ignoringTeleportRoots().fallGuard(60);
        if (world == you.level()) back.go(world, at);
        else back.goTo(world, at);
        you.forceSetRotation(home.getFloatOr("yaw", 0), false, 0, false);
    }

    /** What hurts the puppet you are in hurts you, a quarter, until Sequence 1. */
    static void hurt(LivingEntity victim, float amount) {
        if (!(Parasite.parasiteIn(victim) instanceof ServerPlayer you) || in(you) != victim || FoolPathway.sequenceOf(you) <= 1) return;
        you.setHealth(Math.max(1, you.getHealth() - amount * PAIN));
        if (you.getHealth() <= 1) Parasite.leave(you, Parasite.End.OUT_OF_POWER);
    }
}
