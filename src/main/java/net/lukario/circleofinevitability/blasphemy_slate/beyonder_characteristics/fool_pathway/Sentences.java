package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Speak the Future: sentences that come true, and what comes true with them. One more is a value in FateFx.Sentence and a line in speak(...). */
final class Sentences {

    static final int REST = 12000, HOLE = 1200, BORDER = 1200, ACCIDENTS = 10, ACCIDENT_EVERY = 20, FRIEND = 6000, BACK = 6000, HELPERS = 24000, DAY = 24000, SUNSET = 13000;
    static final double REACH = 64, WIDE = 64;

    static final Map<FateFx.Sentence, String> SAYS = new EnumMap<>(FateFx.Sentence.class);
    private static final Map<UUID, FateFx.Sentence> SAID = new HashMap<>();
    private record Border(LivingEntity you, ServerLevel sl, Vec3 at, long until, Map<UUID, Vec3> inside) {}
    private static final List<Border> BORDERS = new ArrayList<>();
    private record Day(LivingEntity you, ServerLevel sl, Vec3 at, long until) {}
    private static final List<Day> DAYS = new ArrayList<>();
    private record Return(ServerLevel sl, Vec3 at, long until) {}
    private static final Map<UUID, Return> RETURNS = new HashMap<>();
    /** Who cannot hurt whom any more: the friend, and whose. */
    private static final Map<UUID, UUID> FRIENDS = new HashMap<>();
    private static final Until FRIENDLY = new Until();

    static {
        SAYS.put(FateFx.Sentence.YOU_WILL_FALL, "The ground opens under the enemy you look at, or its wings fail: 40 blocks deep, wherever it is. The hole is there for everybody.");
        SAYS.put(FateFx.Sentence.NOBODY_LEAVES, "For a minute nobody gets farther than 64 blocks away from here, not by teleport and not by portal. Neither do you.");
        SAYS.put(FateFx.Sentence.NOBODY_DIES, "Until sunset nobody in your reach dies. At half a heart everything stops. Your enemies don't die either.");
        SAYS.put(FateFx.Sentence.HELP_COMES, "Somebody arrives: a pack of wolves, a travelling army of golems, or a hero from the history you know. They stay until they have been thanked with food.");
        SAYS.put(FateFx.Sentence.ENDS_BADLY, "One accident after the other takes half of the strongest enemy's health. Something you carry breaks too.");
        SAYS.put(FateFx.Sentence.MY_FRIEND, "The enemy you look at fights for you for five minutes. Afterwards it remembers everything.");
        SAYS.put(FateFx.Sentence.WILL_BE_BACK, "If you die in the next five minutes, you get up here. So does whoever killed you.");
        Teleport.addStop(who -> {
            for (Border border : BORDERS) if (border.inside.containsKey(who.getUUID()) && border.until > border.sl.getGameTime()) return true;
            return false;
        });
        Spells.addAllyCheck((one, other) -> !FRIENDS.isEmpty() && (friends(one, other) || friends(other, one)));
    }

    private Sentences() {}

    static void init() {}

    private static boolean friends(LivingEntity one, LivingEntity other) { return other.getUUID().equals(FRIENDS.get(one.getUUID())) && FRIENDLY.is(one); }

    static void choose(ServerPlayer player) {
        AbilityList list = AbilityList.create("fool_sentences").title("Say it").hint("Each works once in ten minutes");
        for (FateFx.Sentence one : FateFx.Sentence.values()) {
            int left = rests(player, one);
            list.row(FoolPathway.icon("say_" + one.id), one.words, left > 0 ? "in " + (left / 1200 + 1) + " min" : "").description(SAYS.get(one)).locked(left > 0);
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty() && picks.getFirst() >= 0) says(you, FateFx.Sentence.values()[picks.getFirst()], true); }).open(player);
    }

    static int rests(ServerPlayer player, FateFx.Sentence one) { return (int) Math.max(0, Kept.of(player).getLongOr("fool_said_" + one.id, 0) - player.level().getGameTime()); }

    private static void says(ServerPlayer you, FateFx.Sentence sentence, boolean aloud) {
        SAID.put(you.getUUID(), sentence);
        if (aloud) you.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("<").append(you.getDisplayName()).append("> " + sentence.words), false);
        FoolPathway.fire(you, "speak_the_future");
        SAID.remove(you.getUUID());
    }

    /** Typed in the chat: the same as picking it. */
    static void typed(ServerPlayer you, String text) {
        if (!FoolPathway.isFool(you, 0)) return;
        String plain = plain(text);
        for (FateFx.Sentence one : FateFx.Sentence.values()) if (plain(one.words).equals(plain)) Later.run(you.level(), 1, () -> says(you, one, false));
    }

    private static String plain(String text) { return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z ]", "").trim(); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        FateFx.Sentence sentence = SAID.remove(player.getUUID());
        if (sentence == null) {
            choose(player);
            return AbilityWheel.Result.REFUSED;
        }
        if (rests(player, sentence) > 0) return FoolPathway.refuse(player, "You have said that already");
        if (!speak(player, sl, sentence)) return FoolPathway.refuse(player, "Look at whom you mean");
        FateFx.spoken(Eyes.all(sl), player);
        Kept.of(player).putLong("fool_said_" + sentence.id, sl.getGameTime() + REST);
        return AbilityWheel.Result.DONE;
    }

    static boolean speak(ServerPlayer you, ServerLevel sl, FateFx.Sentence sentence) {
        return switch (sentence) {
            case YOU_WILL_FALL -> youWillFall(you, sl);
            case NOBODY_LEAVES -> nobodyLeaves(you, sl);
            case NOBODY_DIES -> nobodyDies(you, sl);
            case HELP_COMES -> helpComes(you, sl);
            case ENDS_BADLY -> endsBadly(you, sl);
            case MY_FRIEND -> myFriend(you, sl);
            case WILL_BE_BACK -> {
                RETURNS.put(you.getUUID(), new Return(sl, you.position(), sl.getGameTime() + BACK));
                FateFx.willBeBack(Eyes.all(sl), you.position(), you.getYRot(), BACK, FoolPathway.tag("back", you));
                yield true;
            }
        };
    }

    private static boolean youWillFall(LivingEntity you, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(you, sl, REACH);
        if (target == null) return false;
        Vec3 ground = Spells.groundUnder(you, sl, target);
        FateFx.falls(Eyes.all(sl), ground, 2, HOLE, FoolPathway.tag("falls", target));
        Later.run(sl, FateFx.GROUND_GONE, () -> {
            List<BlockPos> hole = new ArrayList<>();
            BlockPos middle = BlockPos.containing(ground);
            for (int down = 1; down <= 40; down++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) hole.add(middle.offset(x, -down, z));
            EatenBlocks.these(you, sl, hole, ground, HOLE);
            if (target instanceof Player player) Flight.end(player);
            Later.repeat(sl, 1, 60, tick -> {                                                              // its wings fail
                if (!target.isAlive()) return false;
                if (target instanceof ServerPlayer player && player.isFallFlying()) player.stopFallFlying();
                Vec3 v = target.getDeltaMovement();
                if (!target.onGround() && v.y > -1.5) {
                    target.setDeltaMovement(v.x * .5, v.y - .2, v.z * .5);
                    target.hurtMarked = true;
                }
                return true;
            });
        });
        return true;
    }

    private static boolean nobodyLeaves(LivingEntity you, ServerLevel sl) {
        Map<UUID, Vec3> inside = new HashMap<>();
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(WIDE), one -> one.distanceTo(you) <= WIDE && !one.isSpectator())) inside.put(one.getUUID(), one.position());
        BORDERS.add(new Border(you, sl, you.position(), sl.getGameTime() + BORDER, inside));
        FateFx.nobodyLeaves(Eyes.all(sl), you.position(), WIDE, BORDER, FoolPathway.tag("border", you));
        return true;
    }

    private static boolean nobodyDies(LivingEntity you, ServerLevel sl) {
        long day = Math.floorMod(sl.getOverworldClockTime(), (long) DAY), left = day < SUNSET ? SUNSET - day : DAY - day + SUNSET;
        DAYS.add(new Day(you, sl, you.position(), sl.getGameTime() + left));
        return true;
    }

    /** At half a heart everything stops. */
    static boolean cannotDie(LivingEntity who) {
        for (Day day : DAYS) if (day.sl == who.level() && day.until > day.sl.getGameTime() && who.position().distanceTo(day.at) <= WIDE) {
            who.setHealth(1);
            FateFx.nobodyDies(Eyes.all(day.sl), who, 40, FoolPathway.tag("undying", who));
            return true;
        }
        return false;
    }

    private static boolean helpComes(ServerPlayer you, ServerLevel sl) {
        FateFx.Help help = FateFx.Help.values()[you.getRandom().nextInt(3)];
        int many = switch (help) { case WOLVES -> 6; case GOLEMS -> 3; case HERO -> 1; };
        for (int i = 0; i < many; i++) {
            Vec3 at = Spells.groundNear(you, sl, Spells.spotAround(you.position(), you.getYRot() + 360f * i / many, many == 1 ? 3 : 4), 6);
            if (at == null) at = you.position();
            Vec3 spot = at;
            FateFx.helpComes(Eyes.all(sl), help, spot, you.getYRot());
            Later.run(sl, FateFx.HELP_THERE, () -> arrives(you, sl, help, spot));
        }
        return true;
    }

    private static void arrives(LivingEntity you, ServerLevel sl, FateFx.Help help, Vec3 at) {
        Marionette.noStrings("fool_help");
        Mob mob = Marionette.spawnSummon(switch (help) { case WOLVES -> EntityTypes.WOLF; case GOLEMS -> EntityTypes.IRON_GOLEM; case HERO -> EntityTypes.VINDICATOR; }, you, sl, at, you.getYRot(), HELPERS);
        if (mob == null) return;
        Marionette.controlInGroup(mob, you, HELPERS, "fool_help", 12);
        mob.addTag("fool_help");
        float health = help == FateFx.Help.HERO ? 600 : help == FateFx.Help.WOLVES ? 120 : 250;
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth(health);
        if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(help == FateFx.Help.HERO ? 45 : help == FateFx.Help.WOLVES ? 16 : 28);
        if (help == FateFx.Help.HERO) {
            mob.setCustomName(Component.literal("A Hero of the Fourth Epoch"));
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
            for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0);
        }
    }

    /** Thanked with food: they nod, and they are gone. */
    static boolean thanks(ServerPlayer you, Entity who, InteractionHand hand) {
        ItemStack food = you.getItemInHand(hand);
        if (!(who instanceof Mob mob) || !mob.entityTags().contains("fool_help") || !food.has(DataComponents.FOOD)) return false;
        if (!you.hasInfiniteMaterials()) food.shrink(1);
        FateFx.lightGives(Eyes.all(you.level()), FateFx.Light.YELLOW, mob.position().add(0, 2, 0), mob);
        mob.discard();
        return true;
    }

    private static boolean endsBadly(ServerPlayer you, ServerLevel sl) {
        LivingEntity target = FoolPathway.foes(you, sl, you.position(), REACH).stream().max(Comparator.comparingDouble(Coin::strength)).orElse(null);
        if (target == null) return false;
        FateFx.endsBadly(Eyes.all(sl), target, ACCIDENTS * ACCIDENT_EVERY, FoolPathway.tag("badly", target));
        float each = target.getMaxHealth() * .5f / ACCIDENTS;
        Later.times(sl, ACCIDENT_EVERY, ACCIDENT_EVERY, ACCIDENTS, n -> {
            if (!target.isAlive()) return;
            FateFx.accident(Eyes.all(sl), target);
            FoolPathway.strikeFlat(you, target, each, FoolPathway.How.TRUE);
        });
        breaks(you);
        return true;
    }

    /** Something you carry breaks: an ordinary thing that can, never a sealed artifact. */
    static void breaks(ServerPlayer you) {
        List<Integer> can = new ArrayList<>();
        for (int i = 0; i < you.getInventory().getContainerSize(); i++) {
            ItemStack stack = you.getInventory().getItem(i);
            if (stack.isDamageableItem() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft")) can.add(i);
        }
        if (can.isEmpty()) return;
        int which = can.get(you.getRandom().nextInt(can.size()));
        you.sendSystemMessage(Component.literal("§7Your " + you.getInventory().getItem(which).getHoverName().getString() + " breaks as well."));
        you.getInventory().setItem(which, ItemStack.EMPTY);
    }

    private static boolean myFriend(ServerPlayer you, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(you, sl, REACH);
        if (target == null) return false;
        Marionette.noStrings("fool_friend");
        if (target instanceof Mob mob) Marionette.controlInGroup(mob, you, FRIEND, "fool_friend", 3);
        FRIENDS.put(target.getUUID(), you.getUUID());                                                     // a player, or whoever obeys nobody, at least cannot fight you
        FRIENDLY.set(target, FRIEND);
        FateFx.myFriend(Eyes.all(sl), target, FRIEND, FoolPathway.tag("friend", target));
        Later.run(sl, FRIEND, () -> {                                                                     // and it remembers everything
            FRIENDS.remove(target.getUUID());
            if (target instanceof Mob mob && mob.isAlive() && you.isAlive() && mob.level() == you.level()) {
                Provoked.by(mob, you);
                mob.setTarget(you);
            }
        });
        return true;
    }

    /** The blow of a friend does not land, and neither does yours on them. */
    static boolean friendly(LivingEntity attacker, LivingEntity victim) { return !FRIENDS.isEmpty() && (friends(attacker, victim) || friends(victim, attacker)); }

    /** You get up where you said it, and whoever killed you will get up too, once. */
    static boolean isBack(LivingEntity who, @Nullable Entity killer) {
        Return back = RETURNS.get(who.getUUID());
        if (back == null || back.until < back.sl.getGameTime()) return false;
        RETURNS.remove(who.getUUID());
        if (killer instanceof LivingEntity one && one != who) RETURNS.putIfAbsent(one.getUUID(), new Return((ServerLevel) one.level(), one.position(), back.until));
        who.setHealth(who.getMaxHealth());
        who.clearFire();
        DeathSaves.grace(who, 40);
        Teleport.of(who).ignoringTeleportRoots().goTo(back.sl, back.at);
        FateFx.isBack(Eyes.all(back.sl), who, FoolPathway.tag("back", who));
        return true;
    }

    /** No portal leads out either. */
    static boolean cannotLeave(Entity who) {
        for (Border border : BORDERS) if (border.sl == who.level() && border.inside.containsKey(who.getUUID()) && border.until > border.sl.getGameTime()) return true;
        return false;
    }

    static void tick(MinecraftServer server) {
        BORDERS.removeIf(border -> border.until <= border.sl.getGameTime());
        DAYS.removeIf(day -> day.until <= day.sl.getGameTime());
        for (Border border : BORDERS) for (var one : border.inside.entrySet()) {
            Entity who = border.sl.getEntity(one.getKey());
            if (!(who instanceof LivingEntity body) || !body.isAlive()) continue;
            if (body.position().distanceTo(border.at) <= WIDE) {
                one.setValue(body.position());
                continue;
            }
            FateFx.nobodyLeavesStops(Eyes.all(border.sl), body, border.at);
            Vec3 back = one.getValue().add(border.at.subtract(one.getValue()).normalize().scale(.5));
            if (body instanceof ServerPlayer player) player.connection.teleport(back.x, back.y, back.z, player.getYRot(), player.getXRot());
            else body.setPos(back);
            body.setDeltaMovement(Vec3.ZERO);
        }
    }

    static void forget(UUID who) {
        SAID.remove(who);
        FRIENDS.remove(who);
        FRIENDLY.end(who);
    }

    static void stops() {
        SAID.clear();
        BORDERS.clear();
        DAYS.clear();
        RETURNS.clear();
        FRIENDS.clear();
        FRIENDLY.clear();
    }
}
