package net.lukario.circleofinevitability;

import com.mojang.logging.LogUtils;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune.WheelOfFortunePathwayGameTests;
import net.lukario.circleofinevitability.effects.ModEffects;
import net.lukario.circleofinevitability.item.ModCreativeTabs;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.mount.MountGameTests;
import net.lukario.circleofinevitability.mount.Mounts;
import net.lukario.circleofinevitability.particles.ModParticles;
import net.lukario.circleofinevitability.ritual.RitualDeity;
import net.lukario.circleofinevitability.ritual.RitualGameTests;
import net.lukario.circleofinevitability.ritual.RitualTableBlock;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.AdvancementRitual;
import net.lukario.circleofinevitability.advancing.SequencePotion;
import net.minecraftforge.registries.DataPackRegistryEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(CircleOfInevitability.MOD_ID)
public class CircleOfInevitability
{
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "circle_of_inevitability";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();


    public CircleOfInevitability(FMLJavaModLoadingContext context)
    {
        BusGroup modEventBus = context.getModBusGroup();

        // Register the commonSetup method for modloading
        FMLCommonSetupEvent.getBus(modEventBus).addListener(this::commonSetup);
        // Register ourselves for server and other game events we are interested in
        ServerStartingEvent.BUS.addListener(this::onServerStarting);

        net.lukario.circleofinevitability.boss.star_dragon.StarDragonBossRegistry.ENTITIES.register(modEventBus);
        Mounts.ENTITIES.register(modEventBus);
        net.lukario.circleofinevitability.structure.ModStructures.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldiers.ENTITIES.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourt.ENTITIES.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.death.DeathServants.ENTITIES.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.door.DoorWatcher.ENTITIES.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.BlackEmperorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.UnlitRoadGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.UnbrokenCircleGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.RedPriestGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.JusticiarGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.death.DeathServantGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.death.DeathLanternGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.MeterHelpersGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit.SpiritBoostGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.MadnessHelpersGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolDownsideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManGlowGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelHudGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneLookGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolUnsealedGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.door.DoorSeenGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.door.DoorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.door.DoorHiddenGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.door.DoorUnsealedGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolGameTests.FUNCTIONS.register(modEventBus);
        MountGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.TyrantGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.TyrantHigherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.SunGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.VisionaryGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEyeGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathwayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathwayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayHigherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayChaosGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictSoundGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictDeathGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictEdictGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBendingGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoomGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictMobGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawStrainGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawPatientGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawOfficeGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawTimeGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawEndGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawMobGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawDiseaseGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawBodiesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawDoomGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingHelperGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingCommentaryGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingOratoryGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingSongGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingSecretsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingPhilosophyGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFormsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingLetterGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingVoiceGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingCreedGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingSoundGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerHungerGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerTeethGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerChefGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerDepriverGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerHydraGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFormsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerSoundGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerRulesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerZeroGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerGuideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorEarlGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorKeysGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorReplicationGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorSpaceGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorSecretsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorSealsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPermissionGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorHighGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.PatriarchGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.PatriarchHigherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.PatriarchHighestGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorModelGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorModelGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessModelGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolModelGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessKeysGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolShapesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPuppetsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolMysteriesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolHistoryGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolTogetherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessSpiritsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessConcealmentGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessMisfortuneGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessHorrorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessTogetherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFamilyGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorGardenGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorSpellsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorLifeGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorBansheeGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorParamitaGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorMotherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFormsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorValleyGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorZeroGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorMobsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorGuideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorSoundGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingGuideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingReviewGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathwayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.AbyssGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.MotherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.MotherHigherGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.demoness.DemonessGameTests.FUNCTIONS.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModEffects.register(modEventBus);
        ModDataComponents.register(modEventBus);
        RitualGameTests.FUNCTIONS.register(modEventBus);
        RitualTableBlock.BLOCKS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit.SpiritBoost.BLOCKS.register(modEventBus);
        // ---- Spirit Forge, part 4: the stations' blocks, block entities, and the outlines on the anvil (sent to the clients)
        net.lukario.circleofinevitability.item.spirit_forge.station.ForgeStations.register(modEventBus);
        DataPackRegistryEvent.NewRegistry.BUS.addListener(event ->
                event.dataPackRegistry(net.lukario.circleofinevitability.item.spirit_forge.station.Outline.REGISTRY, net.lukario.circleofinevitability.item.spirit_forge.station.Outline.CODEC, net.lukario.circleofinevitability.item.spirit_forge.station.Outline.CODEC));
        DataPackRegistryEvent.NewRegistry.BUS.addListener(event -> {
            event.dataPackRegistry(RitualDeity.REGISTRY, RitualDeity.CODEC);
            event.dataPackRegistry(SequencePotion.REGISTRY, SequencePotion.CODEC);
            event.dataPackRegistry(AdvancementRitual.REGISTRY, AdvancementRitual.CODEC);
            event.dataPackRegistry(Acting.REGISTRY, Acting.CODEC);
            event.dataPackRegistry(net.lukario.circleofinevitability.structure.Rumor.REGISTRY, net.lukario.circleofinevitability.structure.Rumor.CODEC);
        });
        net.lukario.circleofinevitability.advancing.AdvancingGameTests.FUNCTIONS.register(modEventBus);
        ModItems.register(modEventBus);
        net.lukario.circleofinevitability.item.backpack.BackpackMenu.MENUS.register(modEventBus);
        net.lukario.circleofinevitability.item.revolver.CylinderMenu.MENUS.register(modEventBus);
        net.lukario.circleofinevitability.item.accessory.GearGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.armor.InevitabilityArmorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.armor.UnshadowedArmorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.armor.GrayFogArmorGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.armor.DeathArmorGameTests.FUNCTIONS.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        net.lukario.circleofinevitability.camera.CameraGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.FriendGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.CompanionGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.KeyTapsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.FleeingAndKillMemoryGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.TimersAndPlayerMapGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCostsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.HelperFxGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.DefenseHelpersGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolDefenseGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.BindingGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolMarionettesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.network.AbilityComboGameTest.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.SealedArtifactGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.SuppressionGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.HelperKitGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolFightGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.CastHelpersGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessKeyGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.KeyHoldGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.CreepingHungerGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.MonocleGameTests.FUNCTIONS.register(modEventBus);
        WheelOfFortunePathwayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTowerGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.boss.star_dragon.StarDragonBossGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecayGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeonGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolPart9GameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolHistoryGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolPassivesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.DeathSavesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.fool.FoolFigurineGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManServantGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManPowerGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassSavesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.FortuneDisastersGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneDownsideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.FortuneIntegrationGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneWheelGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.fate.FortuneBarsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneLuckGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.FortuneEncountersGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistContractGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.BrokeredConflictsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.HungerDrainGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistDownsideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistVortexGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistGuiltGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistDormantGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistAcrossGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistMistGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistChaosGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistLedgerGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistLookGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistProtectionGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistWordsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistDealGapGameTests.FUNCTIONS.register(modEventBus);
        // ---- The Last Hourglass: one line for each part's tests
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglassGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassFxGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassHusksGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HoursGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassTimeGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LivingSandGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglassRagnarokGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.FiledHitsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglassEntropyGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.ChangingSandGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglassDownsideGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglassAcrossGameTests.FUNCTIONS.register(modEventBus);
        // ---- The Fate Spindle: one line for each part's tests
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleSightGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleSavesGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleMusicGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindlePriceGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleSightGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleHunterGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleAroundGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleJudgementGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.TurningGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleWeavingGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleEdictsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.combat.DeedsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleEdictDeskGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleFxGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindleAcrossGameTests.FUNCTIONS.register(modEventBus);

        // ---- The Spirit Forge: its stations, and one line for each part's tests
        net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeWeaponGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeLookGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeMoveGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeChainGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeStationGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritForgeMaterialGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritMaterialsGameTests.FUNCTIONS.register(modEventBus);
        net.lukario.circleofinevitability.item.spirit_forge.ForgingKnowledgeGameTests.FUNCTIONS.register(modEventBus);

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event){
        event.enqueueWork(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary::initialize);
        event.enqueueWork(net.lukario.circleofinevitability.item.artifacts.death.DeathServants::registerAbilities);
        event.enqueueWork(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss::initialize);
        event.enqueueWork(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother::initialize);
        event.enqueueWork(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.TyrantEvents::initialize);
        event.enqueueWork(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecayEvents::initialize);
        event.enqueueWork(net.lukario.circleofinevitability.item.artifacts.door.DoorHidden::initialize);
        event.enqueueWork(net.lukario.circleofinevitability.item.spirit_forge.SpiritShardDrops::init);

    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event){

    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents{
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {

        }
    }
}
