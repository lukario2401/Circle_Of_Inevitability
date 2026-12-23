package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.COpenGuidePacket;
import net.lukario.circleofinevitability.network.StrainActionPacket;
import net.lukario.circleofinevitability.network.StrainPacket;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Key 1 of the Second Law Pathway, My Strain and the guide with its samples. Run: ./gradlew runGameTestServer -PonlyTests=second_law_patient_* */
public final class SecondLawPatientGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("second_law_patient_ulcer", () -> SecondLawPatientGameTests::ulcer);
        FUNCTIONS.register("second_law_patient_coat", () -> SecondLawPatientGameTests::coat);
        FUNCTIONS.register("second_law_patient_tainted", () -> SecondLawPatientGameTests::tainted);
        FUNCTIONS.register("second_law_patient_sickbed", () -> SecondLawPatientGameTests::sickbed);
        FUNCTIONS.register("second_law_patient_strain", () -> SecondLawPatientGameTests::strain);
        FUNCTIONS.register("second_law_patient_mutate", () -> SecondLawPatientGameTests::mutate);
        FUNCTIONS.register("second_law_patient_guide", () -> SecondLawPatientGameTests::guide);
    }

    private SecondLawPatientGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        forget(p);
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            forget(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    /** No Strain, no samples, no Colonies and nobody ill. */
    private static void forget(ServerPlayer p) {
        for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
        CompoundTag root = Strain.root(p);
        root.remove("coi_second_law_strain");
        root.remove("coi_second_law_colonies");
        Strain.store(p, root);
    }

    private static ServerPlayer patient(GameTestHelper h, int sequence) {
        return player(h, SecondLaw.PATHWAY, sequence, 1.5, 0.5);
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        TestKit.health(husk, 100, 100);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return SecondLaw.PATIENT_WHEEL.cast(p, SecondLaw.PATIENT_WHEEL.entry(key), true);
    }

    /** The one within reach is ill, the one further off only once it comes near. It costs a heart, and never the last one. */
    private static void ulcer(GameTestHelper h) {
        ServerPlayer p = patient(h, 9);
        Husk near = husk(h, 1.5, 2.5), far = husk(h, 0.5, 2.5);
        far.setPos(p.position().add(0, 0, 5.5));
        far.setNoGravity(true);
        p.setHealth(1.5f);
        h.assertTrue(cast(p, "open_an_ulcer") == AbilityWheel.Result.REFUSED && Cases.of(near, p) == null, "It never kills its caster");
        p.setHealth(20);
        h.assertTrue(cast(p, "open_an_ulcer") == AbilityWheel.Result.DONE, "Cast");
        h.assertTrue(TestKit.near(p.getHealth(), 18), "It costs a heart: " + p.getHealth());
        h.assertTrue(Cases.of(near, p) != null && Cases.of(far, p) == null, "Within 4 blocks, and no further");
        h.assertTrue(Colonies.of(p) >= 2, "The heart and the case each feed a Colony: " + Colonies.of(p));
        Vec3 beside = p.position().add(1, 0, 0.5);
        far.setPos(beside);
        h.runAfterDelay(12, () -> {
            h.assertTrue(Cases.of(far, p) != null, "It came near while the sore was open");
            h.succeed();
        });
    }

    /** Five hits that infect and hurt more. */
    private static void coat(GameTestHelper h) {
        ServerPlayer p = patient(h, 9);
        Husk husk = husk(h, 1.5, 2);
        p.setXRot(-90);                                         // at the sky: nothing there to taint
        h.assertTrue(cast(p, "taint") == AbilityWheel.Result.DONE && SecondLawPatient.coatedHits(p) == 5, "Coated: " + SecondLawPatient.coatedHits(p));
        p.attack(husk);
        h.assertTrue(SecondLawPatient.coatedHits(p) == 4, "One used: " + SecondLawPatient.coatedHits(p));
        h.assertTrue(husk.getHealth() <= 98 && Cases.of(husk, p) != null, "It hurts more and infects: " + husk.getHealth());
        h.succeed();
    }

    /** Whoever opens the chest or eats the food falls ill; the food is plain again when its time is over. */
    private static void tainted(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = patient(h, 9), thief = player(h, "none", 9, 0.5, 0.5), eater = player(h, "none", 9, 2.5, 0.5);
        BlockPos chest = new BlockPos(1, 1, 2);
        TestKit.setBlock(h, chest, Blocks.CHEST.defaultBlockState());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(h.absolutePos(chest)));
        String what = SecondLawPatient.taintAimed(p, sl);
        h.assertTrue("chest".equals(what), "The chest looked at: " + what);
        h.assertTrue(Cases.of(thief, p) == null, "Not ill yet");
        thief.openMenu((ChestBlockEntity) sl.getBlockEntity(h.absolutePos(chest)));
        h.assertTrue(Cases.of(thief, p) != null, "Whoever opens it falls ill");
        thief.closeContainer();

        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.95, 1.6));
        ItemEntity apple = new ItemEntity(sl, at.x, at.y, at.z, new ItemStack(Items.APPLE, 3), 0, 0, 0);
        sl.addFreshEntity(apple);
        h.addCleanup(ok -> apple.discard());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, apple.getBoundingBox().getCenter());
        what = SecondLawPatient.taintAimed(p, sl);
        ItemStack food = apple.getItem();
        h.assertTrue("food".equals(what) && food.getCount() == 3 && SecondLawPatient.isTainted(food), "The food in front of the chest: " + what);
        ForgeEventFactory.onItemUseFinish(eater, food.copy(), 0, ItemStack.EMPTY);
        h.assertTrue(Cases.of(eater, p) != null, "Whoever eats it falls ill");
        ItemStack old = SecondLawPatient.tainted(new ItemStack(Items.APPLE), p.getUUID(), sl.getGameTime());
        h.assertTrue(!SecondLawPatient.isTainted(old) && !SecondLawPatient.isTainted(new ItemStack(Items.APPLE)), "Its time is over");
        h.succeed();
    }

    /** A heart and a Colony a second; what it has not hit turns away; a hard blow gets it up. */
    private static void sickbed(GameTestHelper h) {
        ServerPlayer p = patient(h, 9);
        Husk hunter = husk(h, 0.5, 2.5), struck = husk(h, 2.5, 2.5);
        struck.setLastHurtByMob(p);
        p.setHealth(4);
        int before = Colonies.of(p);
        h.assertTrue(SecondLawPatient.lieDown(p, h.getLevel()) && SecondLawPatient.inBed(p) && p.getForcedPose() == Pose.SWIMMING, "It lies");
        h.runAfterDelay(110, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 14), "Five hearts: " + p.getHealth());
            h.assertTrue(Colonies.of(p) == before + 5, "Five Colonies: " + Colonies.of(p));
            h.assertTrue(!SecondLawPatient.inBed(p) && p.getForcedPose() == null, "Five seconds at most");
            SecondLawPatient.lieDown(p, h.getLevel());
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), p.damageSources().generic(), 1);
            h.assertTrue(SecondLawPatient.inBed(p), "A scratch does not matter");
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), p.damageSources().generic(), 5);
            h.assertTrue(!SecondLawPatient.inBed(p), "A hard blow does");
            h.succeed();
        });
    }

    private static StrainActionPacket wanted(String name, List<String> symptoms, List<String> carriers, boolean sudden) {
        return new StrainActionPacket(true, name, symptoms, carriers, sudden, true);
    }

    /** The server takes only what this Beyonder can have, and nothing in a fight. */
    private static void strain(GameTestHelper h) {
        ServerPlayer p = patient(h, 9);
        int generation = Strain.of(p).generation();
        List<StrainActionPacket> illegal = List.of(
                wanted("a", List.of("fever", "sores"), List.of(), false),            // one slot
                wanted("b", List.of("fatigue"), List.of(), false),                   // Sequence 8
                wanted("c", List.of("deafness"), List.of(), false),                  // not found
                wanted("d", List.of("no_such_thing"), List.of(), false),
                wanted("e", List.of("air"), List.of(), false),                       // no symptom
                wanted("f", List.of("sores"), List.of("air"), false),                // no slot for it
                wanted("g", List.of("sores"), List.of(), true));                     // Sequence 3
        for (StrainActionPacket one : illegal) {
            h.assertTrue(SecondLawStrainMenu.change(p, one) != null, "Refused: " + one);
            h.assertTrue(Strain.of(p).symptoms().equals(List.of("fever")) && Strain.of(p).generation() == generation, "Nothing changed: " + one.name());
        }
        String problem = SecondLawStrainMenu.change(p, wanted("  Grey\u00a7 Cough of the Far Northern Marshes", List.of("sores"), List.of(), false));
        Strain now = Strain.of(p);
        h.assertTrue(problem == null && now.symptoms().equals(List.of("sores")) && now.generation() == generation + 1, "Taken: " + problem);
        h.assertTrue(now.name.length() <= Strain.NAME_LENGTH && now.name.startsWith("Grey Cough"), "Its name: " + now.name);

        SoulCore.setSequence(p, 5);
        SecondLawStrainMenu.change(p, wanted("x", List.of("sores", "fever", "cough"), List.of("air", "water"), false));
        generation = Strain.of(p).generation();
        h.assertTrue(SecondLawStrainMenu.change(p, wanted("x", List.of("cough", "sores", "fever"), List.of("air", "water"), false)) == null
                && Strain.of(p).generation() == generation, "The same in another order is not a new Strain");
        h.assertTrue(SecondLawStrainMenu.change(p, wanted("x", List.of("sores", "sores"), List.of(), false)) != null, "Not twice the same");
        Strain strain = Strain.of(p);
        strain.addSample("deafness");
        strain.addSample("ill_luck");
        strain.addSample("relapse");
        strain.save(p);
        h.assertTrue(SecondLawStrainMenu.change(p, wanted("x", List.of("deafness", "ill_luck", "relapse"), List.of(), false)) != null, "Two rare symptoms at Sequence 5");
        h.assertTrue(SecondLawStrainMenu.change(p, wanted("x", List.of("deafness", "sores"), List.of(), false)) == null, "A found one");

        p.setLastHurtByMob(husk(h, 1.5, 2.5));
        h.assertTrue(SecondLawStrainMenu.IN_FIGHT.equals(SecondLawStrainMenu.change(p, wanted("x", List.of("fever"), List.of(), false))), "Not in a fight");
        h.assertTrue(!SecondLawStrainMenu.shown(p, false).readOnly().isEmpty() && SecondLawStrainMenu.shown(p, true).readOnly().isEmpty(), "It can only be looked at then");
        h.succeed();
    }

    /** One symptom for another, in a fight too, and only after the window was opened. */
    private static void mutate(GameTestHelper h) {
        ServerPlayer p = patient(h, 6);
        SecondLawStrainMenu.change(p, wanted("x", List.of("fever", "sores"), List.of("air"), false));
        p.setLastHurtByMob(husk(h, 1.5, 2.5));
        int[] told = {0};
        SecondLawStrainMenu.saved(p, wanted("y", List.of("fever", "cough"), List.of(), false));
        h.assertTrue(Strain.of(p).has("sores"), "No window is open");
        SecondLawStrainMenu.openMutate(p, strain -> told[0]++);
        SecondLawStrainMenu.saved(p, wanted("y", List.of("cough", "fatigue"), List.of(), false));
        h.assertTrue(told[0] == 0 && Strain.of(p).has("sores"), "Not two at once");
        SecondLawStrainMenu.openMutate(p, strain -> told[0]++);
        SecondLawStrainMenu.saved(p, wanted("y", List.of("fever", "cough"), List.of(), false));
        Strain now = Strain.of(p);
        h.assertTrue(told[0] == 1 && now.symptoms().equals(List.of("fever", "cough")), "Swapped");
        h.assertTrue(now.name.equals("x") && now.carriers().equals(List.of("air")), "And nothing else");
        h.succeed();
    }

    /** Every entry and every sample has a card with a picture, and the notes count what was found, also over the wire. */
    private static void guide(GameTestHelper h) {
        ServerPlayer p = patient(h, 9);
        Set<String> names = new HashSet<>();
        List<String> wrong = new ArrayList<>();
        for (var card : AbilityGuide.PATHWAYS.get(SecondLaw.PATHWAY).get().cards()) {
            if (!names.add(card.section() + "/" + card.name())) wrong.add("twice: " + card.name());
            if (card.name().isBlank() || card.summary().isBlank() || card.details() == null) wrong.add("blank: " + card.name());
            if (SecondLawGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") == null) wrong.add("no icon: " + card.icon());
        }
        for (AbilityWheel wheel : SecondLaw.WHEELS) for (var entry : wheel.entries()) {
            if (names.stream().noneMatch(name -> name.endsWith("/" + entry.name()))) wrong.add("no card: " + entry.name());
            if (SecondLawGuide.details(entry.key()).isBlank()) wrong.add("no details: " + entry.key());
        }
        for (Samples.Sample sample : Samples.all()) if (!names.contains(SecondLawGuide.SAMPLES + "/" + sample.trait().name)) wrong.add("no card: " + sample.id());
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);

        int all = Samples.all().size();
        var none = AbilityGuide.notes(SecondLaw.PATHWAY, p);
        h.assertTrue(none.headlines().get(SecondLawGuide.SAMPLES).startsWith("0 of " + all + " found") && none.cards().size() == all
                && none.cards().values().stream().allMatch(AbilityGuide.Note::missing), "Nothing found yet");
        Strain strain = Strain.of(p);
        strain.addSample("deafness");
        strain.save(p);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        COpenGuidePacket.of(p, SecondLaw.PATHWAY).encode(buffer);
        var one = new COpenGuidePacket(buffer).notes();
        h.assertTrue(one.headlines().get(SecondLawGuide.SAMPLES).startsWith("1 of " + all + " found"), "One found: " + one.headlines());
        h.assertTrue(!one.cards().get(Trait.byId("deafness").name).missing() && one.cards().values().stream().filter(AbilityGuide.Note::missing).count() == all - 1, "And only that one");
        h.assertTrue(AbilityGuide.notes("Demoness", p).cards().isEmpty(), "Other guides stay as they were");

        StrainPacket shown = SecondLawStrainMenu.shown(p, false);
        buffer.clear();
        shown.encode(buffer);
        h.assertTrue(new StrainPacket(buffer).equals(shown) && buffer.readableBytes() == 0, "My Strain arrives as it was sent");
        h.succeed();
    }
}
