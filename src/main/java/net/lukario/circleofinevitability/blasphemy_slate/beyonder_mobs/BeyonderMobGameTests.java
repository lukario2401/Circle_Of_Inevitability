package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterGrazing;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Beyonder mobs (docs/BEYONDER_MOBS.md). Run: ./gradlew runGameTestServer -PbeyonderMobTests */
public final class BeyonderMobGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("beyonder_mob_every_pathway", () -> BeyonderMobGameTests::everyPathway);
        FUNCTIONS.register("beyonder_mob_kits_cast", () -> BeyonderMobGameTests::kitsCast);
        FUNCTIONS.register("beyonder_mob_friend", () -> BeyonderMobGameTests::friend);
        FUNCTIONS.register("beyonder_mob_dummy", () -> BeyonderMobGameTests::dummy);
        FUNCTIONS.register("beyonder_mob_dummy_tools", () -> BeyonderMobGameTests::dummyTools);
        FUNCTIONS.register("beyonder_mob_friend_tools", () -> BeyonderMobGameTests::friendTools);
        FUNCTIONS.register("beyonder_mob_friend_support", () -> BeyonderMobGameTests::friendSupport);
        FUNCTIONS.register("beyonder_mob_old_pathway_names", () -> BeyonderMobGameTests::oldPathwayNames);
    }

    private BeyonderMobGameTests() {}

    /** About half of the Beyonder mobs near a player with a Pathway share it (registered by advancing/AdvancingGameTests). */
    public static void attraction(GameTestHelper h) {
        var p = TestKit.player(h, "attraction");
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setPathway(p, "Everlasting");
        Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 1.5));
        int same = 0;
        for (int n = 0; n < 1000; n++) if ("Everlasting".equals(BeyonderMobs.pathwayFor(mob, BeyonderMobRules.HOSTILE))) same++;
        h.assertTrue(same > 400 && same < 630, "About half: " + same + " of 1000");
        h.succeed();
    }

    /** What was saved while the Pathways had their Sequence 1 names follows to the Sequence 0 names (PathwayNames). */
    private static void oldPathwayNames(GameTestHelper h) {
        for (String pathway : SequenceCommands.PATHWAYS) {
            h.assertTrue(PathwayNames.current(pathway).equals(pathway), pathway + " is a current name");
        }
        h.assertTrue(PathwayNames.slug("Miracle Invoker").equals("attendant_of_mysteries") && PathwayNames.slug("Fool").equals("fool_pathway") && PathwayNames.slug("Ferry Man").equals("ferry_man"), "Slugs");
        h.assertTrue(PathwayNames.migrateId("key/Key Of Stars/1/false").equals("key/Planeswalker/1/false")
                && PathwayNames.migrateId("Observer|5\nTruth|3").equals("Sublunary Eye|5\nChaos Mist|3")
                && PathwayNames.migrateId("wheel/truth_ambition/x").equals("wheel/truth_ambition/x"), "Ids");
        var commands = h.getLevel().getServer().getCommands().getDispatcher().getRoot();
        h.assertTrue(commands.getChild("whitefx") != null && commands.getChild("sunfx") != null
                && commands.getChild("sunfx").getRedirect() == commands.getChild("whitefx"), "The preview commands go by both names");
        h.assertTrue(MobAbilities.byId("Hand Of Order/1") == MobAbilities.byId("Justiciar/1") && MobAbilities.byId("Justiciar/1") != null, "Old mob ability ids");

        CompoundTag saved = new CompoundTag();
        CompoundTag inner = new CompoundTag();
        inner.putString("pathway", "Attendant Of Mysteries");
        inner.putInt("key/Thunder God/2/true", 40);
        saved.put("inner", inner);
        h.assertTrue(PathwayNames.migrate(saved) && !PathwayNames.migrate(saved), "Changed once, then never again");
        CompoundTag now = saved.getCompoundOrEmpty("inner");
        h.assertTrue(now.getStringOr("pathway", "").equals("Miracle Invoker") && now.getIntOr("key/Tyrant/2/true", 0) == 40, "Texts and keys: " + saved);

        // the few hours when Second Law was the name of today's Left Hand Of Decay
        CompoundTag early = new CompoundTag();
        early.putString("pathway", "Second Law");
        early.putInt("key/Second Law/2/true", 40);
        h.assertTrue(PathwayNames.handOver("Second Law", early) && early.getStringOr("pathway", "").equals("Left Hand Of Decay")
                && early.getIntOr("key/Left Hand Of Decay/2/true", 0) == 40, "The old Second Law: " + early);
        CompoundTag older = new CompoundTag();
        older.putString("pathway", "God Of Decay");
        h.assertTrue(PathwayNames.migrate(older) && older.getStringOr("pathway", "").equals("Left Hand Of Decay"), "God Of Decay: " + older);

        // Black Emperor was the name of today's Duke Of Entropy until 2026-12-29
        CompoundTag emperor = new CompoundTag();
        emperor.putString("pathway", "Black Emperor");
        emperor.putString("source", "dish/Black Emperor");
        emperor.putString("trait", "beyonder_dish_black_emperor");
        emperor.putString("power", "black_emperor/annulment");                       // the crown's own: it keeps its name
        emperor.putInt("key/Black Emperor/2/true", 40);
        h.assertTrue(PathwayNames.handOver("Black Emperor", emperor) && emperor.getStringOr("pathway", "").equals("Duke Of Entropy")
                && emperor.getStringOr("source", "").equals("dish/Duke Of Entropy")
                && emperor.getStringOr("trait", "").equals("beyonder_dish_duke_of_entropy")
                && emperor.getStringOr("power", "").equals("black_emperor/annulment")
                && emperor.getIntOr("key/Duke Of Entropy/2/true", 0) == 40, "The old Black Emperor: " + emperor);
        h.assertTrue(PathwayNames.current("Prince Of Abolition").equals("Duke Of Entropy")
                && PathwayNames.slug("Duke Of Entropy").equals("prince_of_abolition")
                && PathwayNames.slug("Black Emperor").equals("black_emperor"), "Its older name, and the pictures stay with it");
        h.assertTrue(PathwayNames.fromItem("key/Black Emperor/1/false", 0).equals("key/Duke Of Entropy/1/false"), "An item from before");
        // the name is the old Pathway's until a new one takes it
        boolean taken = SequenceCommands.PATHWAYS.contains("Black Emperor");
        String means = taken ? "Black Emperor" : "Duke Of Entropy";
        h.assertTrue(PathwayNames.current("Black Emperor").equals(means)
                && PathwayNames.fromItem("Black Emperor", PathwayNames.ITEM_NAMES).equals(means), "What Black Emperor means now: " + means);
        var old = net.lukario.circleofinevitability.item.BeyonderCharacteristic.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,
                net.minecraft.util.Util.make(new CompoundTag(), tag -> { tag.putString("pathway", "Black Emperor"); tag.putInt("sequence", 4); })).getOrThrow();
        h.assertTrue(old.pathway().equals("Duke Of Entropy") && old.sequence() == 4, "An old characteristic: " + old);
        var again = net.lukario.circleofinevitability.item.BeyonderCharacteristic.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, old).getOrThrow();
        h.assertTrue(old.equals(net.lukario.circleofinevitability.item.BeyonderCharacteristic.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, again).getOrThrow()),
                "Saved and read again: " + again);
        Husk vassal = EntityTypes.HUSK.create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        h.assertTrue(BeyonderMobs.make(vassal, "Duke Of Entropy", 7), "A Husk of the Duke");
        CompoundTag its = vassal.getPersistentData();
        its.remove("coi_black_emperor_handed_over");                                 // as an old world saved it
        for (String key : java.util.List.copyOf(its.keySet())) {
            if (its.get(key) instanceof CompoundTag tag && tag.contains("pathway")) tag.putString("pathway", "Black Emperor");
        }
        vassal.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))));
        h.getLevel().addFreshEntity(vassal);
        h.assertTrue("Duke Of Entropy".equals(BeyonderMobs.pathway(vassal)) && its.getBooleanOr("coi_black_emperor_handed_over", false)
                && vassal.getCustomName() != null && vassal.getCustomName().toString().contains("Duke Of Entropy"), "It joined as a Duke Of Entropy: " + vassal.getCustomName());
        vassal.discard();

        // Door was the name of today's Planeswalker until 2026-12-29
        CompoundTag door = new CompoundTag();
        door.putString("pathway", "Door");
        door.putString("trait", "beyonder_dish_door");
        door.putInt("key/Door/5/true", 40);
        h.assertTrue(PathwayNames.handOver("Door", door) && door.getStringOr("pathway", "").equals("Planeswalker")
                && door.getStringOr("trait", "").equals("beyonder_dish_planeswalker") && door.getIntOr("key/Planeswalker/5/true", 0) == 40, "The old Door: " + door);
        h.assertTrue(PathwayNames.slug("Planeswalker").equals("key_of_stars") && PathwayNames.slug("Door").equals("door_pathway")
                && PathwayNames.current("Key Of Stars").equals("Planeswalker"), "The pictures stay with the old one");
        h.assertTrue(PathwayNames.fromItem("Door", 0).equals("Planeswalker") && PathwayNames.fromItem("Door", 1).equals("Planeswalker")
                && PathwayNames.fromItem("Door", PathwayNames.ITEM_NAMES).equals("Door"), "Items from before and after");
        // and Fool of today's Miracle Invoker until 2026-12-31
        CompoundTag fool = new CompoundTag();
        fool.putString("pathway", "Fool");
        fool.putInt("key/Fool/2/false", 7);
        h.assertTrue(PathwayNames.handOver("Fool", fool) && fool.getStringOr("pathway", "").equals("Miracle Invoker") && fool.getIntOr("key/Miracle Invoker/2/false", 0) == 7, "The old Fool: " + fool);
        h.assertTrue(PathwayNames.fromItem("Fool", 3).equals("Miracle Invoker") && PathwayNames.fromItem("Fool", PathwayNames.ITEM_NAMES).equals("Fool"), "Items of the old Fool");
        // and Darkness of today's Servant Of Concealment until 2026-12-30
        CompoundTag dark = new CompoundTag();
        dark.putString("pathway", "Darkness");
        dark.putInt("key/Darkness/2/false", 7);
        h.assertTrue(PathwayNames.handOver("Darkness", dark) && dark.getStringOr("pathway", "").equals("Servant Of Concealment") && dark.getIntOr("key/Servant Of Concealment/2/false", 0) == 7, "The old Darkness: " + dark);
        h.assertTrue(PathwayNames.slug("Servant Of Concealment").equals("knight_of_misfortune") && PathwayNames.slug("Darkness").equals("darkness_pathway")
                && PathwayNames.current("Knight Of Misfortune").equals("Servant Of Concealment") && PathwayNames.fromItem("Darkness", 2).equals("Servant Of Concealment")
                && PathwayNames.fromItem("Darkness", PathwayNames.ITEM_NAMES).equals("Darkness"), "Pictures and items of the old Darkness");

        // a mob of an old world: made, given back its old name, then it enters the world
        Husk mob = EntityTypes.HUSK.create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        h.assertTrue(BeyonderMobs.make(mob, "Justiciar", 7), "A Husk");
        CompoundTag data = mob.getPersistentData();
        for (String key : java.util.List.copyOf(data.keySet())) {
            if (data.get(key) instanceof CompoundTag tag && tag.contains("pathway")) tag.putString("pathway", "Hand Of Order");
        }
        h.assertTrue("Hand Of Order".equals(BeyonderMobs.pathway(mob)), "It has its old name");
        mob.setCustomName(net.minecraft.network.chat.Component.literal("Husk (Hand Of Order, Sequence 7)"));
        mob.snapTo(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
        h.getLevel().addFreshEntity(mob);
        h.assertTrue("Justiciar".equals(BeyonderMobs.pathway(mob)) && BeyonderMobs.sequence(mob) == 7
                && mob.getCustomName().toString().contains("Justiciar"), "The mob follows: " + mob.getCustomName());
        mob.discard();

        var stack = net.lukario.circleofinevitability.item.BeyonderCharacteristic.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,
                net.minecraft.util.Util.make(new CompoundTag(), tag -> { tag.putString("pathway", "Pale Emperor"); tag.putInt("sequence", 3); }));
        h.assertTrue(stack.getOrThrow().pathway().equals("Death"), "A characteristic follows");
        h.succeed();
    }

    /** Every Pathway can be rolled for hostile mobs and bosses, and a mob of one with stealable powers has a soul worth grazing. */
    private static void everyPathway(GameTestHelper h) {
        java.util.List<String> empty = new java.util.ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            h.assertTrue(BeyonderMobRules.HOSTILE.pathways().contains(pathway), "Hostile mobs can be " + pathway);
            h.assertTrue(BeyonderMobRules.BOSS.pathways().contains(pathway), "Bosses can be " + pathway);
            Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 1.5));
            h.assertTrue(BeyonderMobs.make(mob, pathway, 5), "A Husk can be a " + pathway + " Beyonder");
            h.assertTrue(pathway.equals(BeyonderMobs.pathway(mob)) && BeyonderMobs.sequence(mob) == 5, pathway + " is saved on it");
            boolean takeable = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities.of(pathway)
                    .stream().anyMatch(a -> a.stealable() && a.sequence() >= 5);   // (all-own-Pathway ones, like Visionary, have none)
            if (takeable && ProfanePresbyterGrazing.soulOf(mob).abilities().isEmpty()) empty.add(pathway);
            mob.discard();
        }
        h.assertTrue(empty.isEmpty(), "These Pathways' mobs have nothing to graze: " + empty);
        h.succeed();
    }

    /**
     * Every Pathway has mob abilities, and each of them goes off (a Sequence 0 Husk at another Husk) without an error.
     * Its cast may refuse (when() aside, some need room or a hurt friend), but never throw. One Pathway after another: all
     * their Husks at once in one spot push, hide from and curse each other for a quarter of an hour.
     */
    private static void kitsCast(GameTestHelper h) {
        java.util.List<String> none = new java.util.ArrayList<>();
        java.util.List<String> broken = new java.util.ArrayList<>();
        kitsCast(h, new java.util.ArrayDeque<>(SequenceCommands.PATHWAYS), none, broken);
    }

    /** The next Pathway's kit, and when its delayed parts are over the one after it. */
    private static void kitsCast(GameTestHelper h, java.util.Deque<String> left, java.util.List<String> none, java.util.List<String> broken) {
        java.util.List<net.minecraft.world.entity.Entity> spawned = new java.util.ArrayList<>();
        String pathway = left.poll();
        java.util.List<MobAbility> kit = MobAbilities.of(pathway);
        if (kit.isEmpty()) none.add(pathway);
        else {
            for (MobAbility ability : kit) {
                Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 0.5));
                Husk target = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 2.5));
                BeyonderMobs.make(mob, pathway, 0);
                mob.setTarget(target);
                try {
                    ability.cast().run(mob, target, h.getLevel());
                } catch (RuntimeException e) {
                    broken.add(ability.id() + ": " + e);
                }
                spawned.add(mob);
                spawned.add(target);
            }
        }
        // the delayed parts (storms, zones, prophecies) run out while they all still stand
        h.runAfterDelay(140, () -> {
            for (net.minecraft.world.entity.Entity one : spawned) one.discard();
            if (!left.isEmpty()) {
                kitsCast(h, left, none, broken);
                return;
            }
            h.assertTrue(broken.isEmpty(), "Mob abilities that threw: " + broken);
            h.assertTrue(none.isEmpty(), "Pathways whose mobs cast nothing: " + none);
            h.succeed();
        });
    }

    private static net.minecraft.server.level.ServerPlayer player(GameTestHelper h) {
        return TestKit.player(h).namePrefix("cmd").at(1.5, 1, 1.5).clientAuthoritative().leaveOnCleanup().spawn();
    }

    /** A friend never targets its friend, sides with them, is on their Friends list, and lets go when sent away. */
    private static void friend(GameTestHelper h) {
        var p = player(h);
        Husk mob = h.spawn(EntityTypes.HUSK, new Vec3(0.5, 1, 0.5));
        Husk other = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 0.5));
        h.addCleanup(ok -> { mob.discard(); other.discard(); });
        BeyonderMobs.make(mob, "Justiciar", 5);
        h.assertTrue(MobFriends.befriend(mob, p), "It befriends the player");
        h.assertTrue(MobFriends.isFriendOf(mob, p) && net.lukario.circleofinevitability.combat.Friends.contains(p, mob), "Saved both ways");
        mob.setTarget(p);
        h.assertTrue(mob.getTarget() == null, "It cannot target its friend");
        h.assertTrue(!MobSpells.isEnemy(mob, p) && MobSpells.isFriend(mob, p), "Its spells spare its friend");
        h.assertTrue(net.lukario.circleofinevitability.combat.Spells.isFriend(p, mob), "Its friend's spells spare it");
        h.assertTrue(MobSpells.isEnemy(mob, other), "Monsters are its enemies");
        MobFriends.setOrder(mob, MobFriends.Order.STAY);
        h.assertTrue(MobFriends.order(mob) == MobFriends.Order.STAY, "It takes orders");
        MobCommand.openMenu(p, mob);
        var list = net.lukario.circleofinevitability.menu.AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().size() == MobAbilities.knownBy(mob).size(), "The menu lists its abilities");
        MobFriends.unfriend(mob);
        h.assertTrue(!MobFriends.isFriendMob(mob) && !net.lukario.circleofinevitability.combat.Friends.contains(p, mob), "Sent away");
        h.succeed();
    }

    /** A dummy (every lock on) does not walk, target or turn, and still casts what it is told to. */
    private static void dummy(GameTestHelper h) {
        var p = player(h);
        Husk mob = h.spawn(EntityTypes.HUSK, new Vec3(0.5, 1, 2.5));
        h.addCleanup(ok -> mob.discard());
        BeyonderMobs.make(mob, "Justiciar", 0);
        for (MobCommand.Lock lock : MobCommand.Lock.values()) MobCommand.lock(mob, lock, true, null);
        MobCommand.setFreeCasts(mob, true);
        Vec3 start = mob.position();
        float yaw = mob.getYHeadRot();
        mob.setTarget(p);
        h.assertTrue(mob.getTarget() == null, "Attacks locked: no target");
        h.runAfterDelay(60, () -> {
            h.assertTrue(mob.getTarget() == null, "Still no target");
            h.assertTrue(mob.position().subtract(start).horizontalDistance() < 0.3, "It did not walk: " + mob.position().subtract(start));
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(mob.getYHeadRot() - yaw)) < 1f, "It did not turn: " + yaw + " -> " + mob.getYHeadRot());
            boolean cast = false;
            for (MobAbility ability : MobAbilities.knownBy(mob)) {
                if (MobCommand.order(p, mob, ability).getString().contains(" casts ")) { cast = true; break; }
            }
            h.assertTrue(cast, "It casts on order");
            Husk shown = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 0.5));
            h.addCleanup(ok -> shown.discard());
            BeyonderMobs.make(shown, "Justiciar", 7);
            MobCommand.lock(shown, MobCommand.Lock.MOVEMENT, true, null);
            MobStats.show(shown, true);
            shown.invulnerableTime = 0;
            boolean hurt = shown.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 3f);
            String stats = MobStats.text(shown);
            h.assertTrue(stats.contains("❤") && stats.contains("Taken ") && stats.contains("generic") && stats.contains("On: movement"), "Stats readout (hurt " + hurt + "): " + stats.replace("\n", " / "));
            MobCommand.unlockAll(mob);
            h.assertTrue(!MobCommand.movementLocked(mob) && !MobCommand.attacksLocked(mob), "Unlocked");
            h.succeed();
        });
    }

    /** Unkillable, auto-refill, the damage log and repeat cast. */
    private static void dummyTools(GameTestHelper h) {
        var p = player(h);
        var sl = h.getLevel();
        Husk mob = h.spawn(EntityTypes.HUSK, new Vec3(0.5, 1, 2.5));
        h.addCleanup(ok -> mob.discard());
        BeyonderMobs.make(mob, "Tyrant", 7);                       // (plain bolts: nothing that reaches the tests next to it)
        for (MobCommand.Lock lock : MobCommand.Lock.values()) if (lock.dummy) MobCommand.lock(mob, lock, true, null);
        MobStats.show(mob, true);
        float max = mob.getMaxHealth();
        mob.hurtServer(sl, sl.damageSources().playerAttack(p), max * 5);
        h.assertTrue(mob.isAlive() && mob.getHealth() >= 1f && mob.getHealth() < max, "Unkillable: alive at " + mob.getHealth());
        mob.invulnerableTime = 0;
        mob.hurtServer(sl, sl.damageSources().magic(), 2f);
        String stats = MobStats.text(mob);
        h.assertTrue(stats.contains("By source:") && stats.contains("melee") && stats.contains("magic"), "Damage log: " + stats.replace("\n", " / "));
        h.assertTrue(stats.contains("unkillable") && stats.contains("auto refill"), "Its settings show: " + stats.replace("\n", " / "));

        MobAbility repeated = MobAbilities.byId("Tyrant/3");
        h.assertTrue(repeated != null && MobAbilities.knownBy(mob).contains(repeated), "It knows Water Lash");
        Husk aim = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 6.5));
        BeyonderMobs.clear(aim);
        h.addCleanup(ok -> aim.discard());
        MobCommand.lock(mob, MobCommand.Lock.FREE_CASTS, true, null);
        MobCommand.repeat(mob, repeated, aim, 20);
        h.assertTrue(MobCommand.repeating(mob) == repeated && MobCommand.repeatTarget(mob) == aim, "It repeats " + repeated.name());
        h.runAfterDelay(AUTO_WAIT, () -> {
            h.assertTrue(mob.getHealth() >= max, "Auto-refill healed it: " + mob.getHealth() + "/" + max + " time " + sl.getGameTime() + " tag " + mob.getPersistentData().getCompoundOrEmpty("circle_of_inevitability_mob_command"));
            h.assertTrue(aim.getHealth() < aim.getMaxHealth(), "The repeat cast hit its target");
            MobCommand.unlockAll(mob);
            h.assertTrue(MobCommand.repeating(mob) == null && !MobCommand.locked(mob, MobCommand.Lock.UNKILLABLE), "All off");
            h.succeed();
        });
    }

    /** The friends list, Attack, Guard, ability toggles and the Pathway menu. */
    private static void friendTools(GameTestHelper h) {
        var p = player(h);
        Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 0.5));
        Husk enemy = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(4.5, 1, 0.5));
        BeyonderMobs.clear(enemy);                                      // (a rolled Pathway may keep mobs off it)
        h.addCleanup(ok -> { mob.discard(); enemy.discard(); });
        BeyonderMobs.make(mob, "Tyrant", 9);
        h.assertTrue(MobFriends.befriend(mob, p), "It befriends the player");
        MobFriends.setOrder(mob, MobFriends.Order.GUARD);               // (it leaves the tests next to it alone)

        MobCommand.openFriends(p);
        var list = net.lukario.circleofinevitability.menu.AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().size() == 1 && list.rows().getFirst().name().equals(mob.getDisplayName().getString()), "The friends list");

        MobFriends.setOrder(mob, MobFriends.Order.GUARD);
        h.assertTrue(MobFriends.order(mob) == MobFriends.Order.GUARD, "Guard order");
        h.assertTrue(MobFriends.attack(mob, enemy) && MobFriends.focus(mob) == enemy, "Told to attack (focus " + MobFriends.focus(mob) + ")");
        h.assertTrue(mob.getTarget() == enemy, "Aimed at once: " + mob.getTarget());
        h.assertTrue(!MobFriends.attack(mob, p), "Never told to attack its friend");

        MobAbility first = MobAbilities.knownBy(mob).getFirst();
        MobCommand.setCastsOnItsOwn(mob, first, false);
        h.assertTrue(!MobCommand.castsOnItsOwn(mob, first), "Ability off on its own");
        MobCommand.setCastsOnItsOwn(mob, first, true);
        h.assertTrue(MobCommand.castsOnItsOwn(mob, first), "Ability on again");

        MobCommand.openPathway(p, mob);
        list = net.lukario.circleofinevitability.menu.AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().size() == SequenceCommands.PATHWAYS.size(), "The Pathway list");

        int limit = MobFriends.MAX_FRIENDS;
        MobFriends.MAX_FRIENDS = 1;
        Husk second = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 2.5));
        h.addCleanup(ok -> second.discard());
        h.assertTrue(!MobFriends.befriend(second, p), "The friend limit holds");
        MobFriends.MAX_FRIENDS = limit;
        Husk plain = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 4.5));
        BeyonderMobs.clear(plain);
        Husk other = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(4.5, 1, 4.5));
        BeyonderMobs.clear(other);
        h.addCleanup(ok -> { plain.discard(); other.discard(); });
        h.assertTrue(MobCommand.setTarget(plain, other) && MobCommand.setTarget(plain) == other, "A set target");
        h.assertTrue(MobCommand.targetFor(p, plain) == other, "Ordered casts go at its set target");
        plain.setTarget(p);
        h.assertTrue(plain.getTarget() == other, "It keeps its set target: " + plain.getTarget());
        h.assertTrue(!MobCommand.setTarget(mob, p), "A friend cannot target its friend");
        MobCommand.openTarget(p, plain);
        list = net.lukario.circleofinevitability.menu.AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().size() >= 3, "The target list");
        h.runAfterDelay(20, () -> {
            h.assertTrue(plain.getTarget() == other, "Still on its set target");
            MobCommand.setTarget(plain, null);
            h.assertTrue(MobCommand.setTarget(plain) == null, "Target cleared");
            h.assertTrue(mob.getTarget() == enemy, "It goes after what it was told to attack: " + mob.getTarget() + " focus " + MobFriends.focus(mob) + " friend " + MobFriends.isFriendMob(mob) + " enemy alive " + enemy.isAlive());
            MobFriends.unfriend(mob);
            h.succeed();
        });
    }

    /** A Wheel Of Fortune friend's helping abilities go on its player: Bestow Luck and Words of Fortune. */
    private static void friendSupport(GameTestHelper h) {
        var p = player(h);
        p.setXRot(-90f);                                                // looking up: at nothing
        Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 2.5));
        h.addCleanup(ok -> mob.discard());
        BeyonderMobs.make(mob, "Wheel Of Fortune", 2);
        h.assertTrue(MobFriends.befriend(mob, p), "It befriends the player");
        MobCommand.setFreeCasts(mob, true);
        net.lukario.circleofinevitability.status.Luck.set(p, 0);
        MobAbility bestow = MobAbilities.byId("Wheel Of Fortune/3/bestow_luck");
        h.assertTrue(bestow != null && bestow.isSupport() && MobAbilities.knownBy(mob).contains(bestow), "It knows Bestow Luck");
        h.assertTrue(MobCommand.targetFor(p, mob, bestow) == p, "A helping ability goes on its player");
        h.assertTrue(MobCasting.supportTarget(mob, bestow) == p, "On its own too");
        String said = MobCommand.order(p, mob, bestow).getString();
        double luck = net.lukario.circleofinevitability.status.Luck.balance(p);
        h.assertTrue(luck > 0, "Its player's luck went up: " + luck + " (" + said + ")");
        MobAbility words = MobAbilities.byId("Wheel Of Fortune/6/words_bless");
        said = MobCommand.order(p, mob, words).getString();
        h.assertTrue(net.lukario.circleofinevitability.status.Luck.balance(p) > luck, "Words of Fortune: " + said);
        h.assertTrue(p.getPersistentData().getLongOr("snake_power_blessing", 0L) > h.getLevel().getGameTime(), "Blessed");
        long wheels = MobAbilities.of("Wheel Of Fortune").stream().filter(a -> !a.entry().isEmpty()).count();
        h.assertTrue(wheels >= 15, "Its wheel abilities: " + wheels);
        MobFriends.unfriend(mob);
        h.succeed();
    }

    private static final int AUTO_WAIT = 100;
}
