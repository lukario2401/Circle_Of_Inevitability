package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Lingering;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Emperor does not die (Sequence 0): the body falls to shadow, a dark crown hangs in the air for 5 seconds, everybody in that world hears
 * his voice, and after 10 seconds he rises from a sarcophagus of his choice (Mausoleums). With no mausoleum left he rises once beside somebody
 * who still carries a gift of his. If another Black Emperor reigns in the same world, he does not come back.
 */
final class Resurrection {

    static final int GONE = 200, CROWN = 100;
    /** On a player: they have risen by a gift, and will not again before a new mausoleum of theirs stands. */
    private static final String BY_GIFT = "black_emperor_rose_by_gift", CROWNS = "black_emperor_dark_crown";

    /** How somebody comes back. */
    private static final class Way {
        @Nullable UUID tomb;
        @Nullable LivingEntity friend;
        boolean struck;
    }

    private static final Map<UUID, Way> WAYS = new HashMap<>();

    static final Lingering RISES = Lingering.of("black_emperor_rises").lasts(GONE).returnsWith(1).shows("The Emperor does not die", BlackEmperorPathway.GOLD & 0xFFFFFF)
            .at(Resurrection::where).onBegin((who, ticks) -> falls(who)).onReturn((who, beside) -> rises(who)).register();

    private Resurrection() {}

    /** Whose mausoleums do not answer, and in which tick. */
    private static final java.util.Map<java.util.UUID, Long> FAILS = new java.util.HashMap<>();

    static void init() {}

    static void fails(ServerPlayer you) { FAILS.put(you.getUUID(), you.level().getGameTime()); }

    /** He would die. True: he does not. */
    static boolean saves(LivingEntity who, DamageSource source, ServerLevel sl) {
        if (!(who instanceof ServerPlayer you) || !Lent.rules(you, BlackEmperorPathway.EMPEROR) || you.level().getGameTime() == FAILS.getOrDefault(you.getUUID(), -1L) || Lingering.isLingering(you)) return false;
        if (anotherReigns(you, sl)) return false;
        Way way = new Way();
        List<Mausoleums.Tomb> ready = ready(you);
        if (!ready.isEmpty()) way.tomb = ready.getFirst().id;
        else if (!kept(you).getBooleanOr(BY_GIFT, false)) way.friend = Bribes.carriers(you).stream().min(Comparator.comparingDouble(one -> one.level() == sl ? one.distanceToSqr(you) : 1e12)).orElse(null);
        if (way.tomb == null && way.friend == null) return false;
        WAYS.put(you.getUUID(), way);
        if (RISES.begin(you, source)) return true;
        WAYS.remove(you.getUUID());
        return false;
    }

    static boolean anotherReigns(ServerPlayer you, ServerLevel sl) {
        return sl.players().stream().anyMatch(one -> one != you && one.isAlive() && !one.isSpectator() && !Lingering.isLingering(one) && BlackEmperorPathway.isBlackEmperor(one, BlackEmperorPathway.EMPEROR));
    }

    /** Those he can rise from, the nearest first. */
    static List<Mausoleums.Tomb> ready(ServerPlayer you) {
        MinecraftServer server = you.level().getServer();
        String here = you.level().dimension().toString();
        return Mausoleums.of(server, you.getUUID()).stream().filter(one -> one.isReady(server))
                .sorted(Comparator.comparingDouble(one -> one.world.equals(here) ? one.center().distanceTo(you.position()) : 1e9)).toList();
    }

    private static net.minecraft.nbt.CompoundTag kept(ServerPlayer you) {
        var data = you.getPersistentData();
        if (!data.contains(ServerPlayer.PERSISTED_NBT_TAG)) data.put(ServerPlayer.PERSISTED_NBT_TAG, new net.minecraft.nbt.CompoundTag());
        return data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    // ---------- he falls ----------

    private static void falls(LivingEntity who) {
        if (!(who instanceof ServerPlayer you) || !(you.level() instanceof ServerLevel sl)) return;
        Vec3 at = you.position();
        BlackEmperorFx.at(sl, BlackEmperorFx.run("falls_to_shadow", 20), at, you.getYRot());
        BlackEmperorFx.at(sl, BlackEmperorFx.run("voice", 60), at.add(0, 14, 0), 0);
        BlackEmperorSounds.play(sl, at, BlackEmperorSounds.KNEEL, 2f, .6f);
        everybodyHears(sl, you);
        crown(you, sl, at);
        chooses(you);
    }

    static void everybodyHears(ServerLevel sl, LivingEntity who) {
        for (ServerPlayer one : sl.players()) {
            one.playSound(ModSounds.blackEmperorPathway(BlackEmperorSounds.VOICE), 1f, 1f);
            one.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.blackEmperorPathway(BlackEmperorSounds.VOICE)),
                    SoundSource.PLAYERS, one.getX(), one.getY(), one.getZ(), 1f, 1f, sl.getRandom().nextLong()));
            one.sendSystemMessage(Component.literal("\"Please, do not get up on my account. I shall be back in a moment.\"").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }
    }

    /** Whoever strikes it makes him come back with half his health. */
    private static void crown(ServerPlayer you, ServerLevel sl, Vec3 at) {
        Mob crown = Construct.of(EntityTypes.ALLAY).health(1).damage(0).scale(2).lasts(CROWN).steady().limit(CROWNS, 1)
                .onEnd((made, why) -> { if (why == Construct.End.DIED) struck(you, sl, at); }).build(you, sl, at.add(0, .8, 0), you.getYRot());
        if (crown != null) {
            crown.setNoAi(true);
            crown.setNoGravity(true);
        }
        BlackEmperorFx.at(sl, BlackEmperorModels.of("dark_crown").glow().lifetime(CROWN).fade(4, 6).key(0, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(0))
                .key(33, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(1)).key(66, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(2)), at.add(0, .4, 0), you.getYRot());
    }

    private static void struck(ServerPlayer you, ServerLevel sl, Vec3 at) {
        Way way = WAYS.get(you.getUUID());
        if (way == null || way.struck) return;
        way.struck = true;
        Spells.sound(sl, at, net.minecraft.sounds.SoundEvents.ANVIL_LAND, 1.2f, .5f);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, at.x, at.y + 1.4, at.z, 30, .5, .5, .5, .3);
        you.sendOverlayMessage(Component.literal("Somebody has struck the crown: half of your health.").withStyle(ChatFormatting.RED));
    }

    private static void chooses(ServerPlayer you) {
        List<Mausoleums.Tomb> ready = ready(you);
        if (ready.size() < 2) return;
        MinecraftServer server = you.level().getServer();
        AbilityList list = AbilityList.create("black_emperor_rises").title("Where do you rise?").hint("Without a choice: the nearest one").castsWhileSilenced(one -> true);
        for (Mausoleums.Tomb one : ready) list.row(BlackEmperorPathway.icon("law_" + one.law), one.where(server), "");
        list.onPick((player, picks) -> chosen(player, ready.get(picks.getFirst()))).open(you);
    }

    static void chosen(ServerPlayer you, Mausoleums.Tomb tomb) {
        Way way = WAYS.get(you.getUUID());
        if (way != null) way.tomb = tomb.id;
    }

    // ---------- he rises ----------

    private static @Nullable Mausoleums.Tomb tomb(ServerPlayer you) {
        Way way = WAYS.get(you.getUUID());
        MinecraftServer server = you.level().getServer();
        Mausoleums.Tomb tomb = way == null || way.tomb == null ? null : Mausoleums.find(server, way.tomb);
        if (tomb != null && tomb.isReady(server)) return tomb;
        List<Mausoleums.Tomb> ready = way != null && way.friend != null ? List.of() : ready(you);      // that one was broken in the meantime: another
        return ready.isEmpty() ? null : ready.getFirst();
    }

    private static @Nullable Vec3 where(LivingEntity who) {
        if (!(who instanceof ServerPlayer you)) return null;
        Mausoleums.Tomb tomb = tomb(you);
        if (tomb != null) return tomb.world.equals(you.level().dimension().toString()) ? tomb.door() : null;
        Way way = WAYS.get(you.getUUID());
        return way != null && way.friend != null && way.friend.level() == you.level() ? way.friend.position() : null;
    }

    private static void rises(LivingEntity who) {
        if (!(who instanceof ServerPlayer you)) return;
        MinecraftServer server = you.level().getServer();
        Mausoleums.Tomb tomb = tomb(you);
        Way way = WAYS.remove(you.getUUID());
        boolean struck = way != null && way.struck;
        float health = struck ? .5f : 1;
        if (tomb != null) {
            ServerLevel to = tomb.level(server);
            if (to != null) {
                net.lukario.circleofinevitability.combat.SafeSpots.load(to, tomb.center(), 1);
                Teleport.of(you).ignoringTeleportRoots().fallGuard(60).goTo(to, tomb.door());
                BlackEmperorFx.at(to, BlackEmperorFx.run("sarcophagus", 40), tomb.center().add(0, 1, 0), 0);
                Mausoleums.spend(server, tomb);
            }
        } else if (way != null && way.friend != null && way.friend.isAlive() && way.friend.level() instanceof ServerLevel to) {
            Vec3 at = Teleport.standNear(you, to, way.friend.position().add(1.2, 0, 0), 4);
            Teleport.of(you).ignoringTeleportRoots().fallGuard(60).goTo(to, at == null ? way.friend.position() : at);
            health = .25f;
            kept(you).putBoolean(BY_GIFT, true);
        } else {                                                                            // whatever was to give him back is gone too
            you.kill((ServerLevel) you.level());
            return;
        }
        DisorderMeter.clear(you);
        Cleansing.cleanseStatuses(you);
        Spells.cleanse(you);
        SoulCore.setCorruption(you, 0);
        you.clearFire();
        you.getFoodData().setFoodLevel(20);
        you.setHealth(Math.max(1, you.getMaxHealth() * health));
        ServerLevel sl = (ServerLevel) you.level();
        BlackEmperorFx.around(sl, BlackEmperorFx.run("emperor_rises", 40), you, 0);
        BlackEmperorSounds.play(sl, you.position(), BlackEmperorSounds.STONE, 2f, .5f);
        for (ServerPlayer one : sl.players()) one.sendSystemMessage(Component.literal("\"Where were we?\"").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        Later.run(sl, 20, () -> Oddities.begin(you, sl));
    }

    /** A new mausoleum of theirs stands: a gift may bring them back once more. */
    static void stands(ServerPlayer owner) { kept(owner).remove(BY_GIFT); }

    static void stops() {
        WAYS.clear();
        FAILS.clear();
    }
}
