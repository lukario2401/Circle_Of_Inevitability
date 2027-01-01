package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.camera.CameraFrame;
import net.lukario.circleofinevitability.camera.CameraInput;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public class PacketHandler {

    private static final SimpleChannel INSTANCE = ChannelBuilder.named(
                    Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "main"))
            .networkProtocolVersion(22)
            .simpleChannel();

    public static void register() {
        INSTANCE.messageBuilder(SKeyPressSpawnEntityPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SKeyPressSpawnEntityPacket::encode)
                .decoder(SKeyPressSpawnEntityPacket::new)
                .consumerMainThread(SKeyPressSpawnEntityPacket::handle)
                .add();

        INSTANCE.messageBuilder(SMobFriendsPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SMobFriendsPacket::encode)
                .decoder(SMobFriendsPacket::new)
                .consumerMainThread(SMobFriendsPacket::handle)
                .add();

        INSTANCE.messageBuilder(SMonocleGazePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SMonocleGazePacket::encode)
                .decoder(SMonocleGazePacket::new)
                .consumerMainThread(SMonocleGazePacket::handle)
                .add();

        INSTANCE.messageBuilder(SDemandClickPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SDemandClickPacket::encode)
                .decoder(SDemandClickPacket::new)
                .consumerMainThread(SDemandClickPacket::handle)
                .add();

        INSTANCE.messageBuilder(SUniquenessKeyPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SUniquenessKeyPacket::encode)
                .decoder(SUniquenessKeyPacket::new)
                .consumerMainThread(SUniquenessKeyPacket::handle)
                .add();

        INSTANCE.messageBuilder(SAbilityKeyPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SAbilityKeyPacket::encode)
                .decoder(SAbilityKeyPacket::new)
                .consumerMainThread(SAbilityKeyPacket::handle)
                .add();

        INSTANCE.messageBuilder(CSunLabelPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSunLabelPacket::encode).decoder(CSunLabelPacket::new)
                .consumerMainThread(CSunLabelPacket::handle).add();
        INSTANCE.messageBuilder(CMobStatsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CMobStatsPacket::encode).decoder(CMobStatsPacket::new)
                .consumerMainThread(CMobStatsPacket::handle).add();
        // Server -> Client
        INSTANCE.messageBuilder(CShowHudOverlayPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CShowHudOverlayPacket::encode)
                .decoder(CShowHudOverlayPacket::new)
                .consumerMainThread(CShowHudOverlayPacket::handle)
                .add();

        // Server -> Client: a small timer next to the hotbar (see combat/HudTimer)
        INSTANCE.messageBuilder(CHudTimerPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CHudTimerPacket::encode)
                .decoder(CHudTimerPacket::new)
                .consumerMainThread(CHudTimerPacket::handle)
                .add();

        // Fog over one player's view (combat/FogVeil, client/ClientFogVeil)
        INSTANCE.messageBuilder(CFogVeilPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CFogVeilPacket::encode)
                .decoder(CFogVeilPacket::new)
                .consumerMainThread(CFogVeilPacket::handle)
                .add();

        // One player hears nothing (status/Deafened, client/ClientDeafened)
        INSTANCE.messageBuilder(CDeafenedPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CDeafenedPacket::encode)
                .decoder(CDeafenedPacket::new)
                .consumerMainThread(CDeafenedPacket::handle)
                .add();

        // The Second Law Pathway's Left Hand fills one player's screen (SecondLawFxHighest, client/second_law/LeftHandOverlay)
        INSTANCE.messageBuilder(CLeftHandPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CLeftHandPacket::encode)
                .decoder(CLeftHandPacket::new)
                .consumerMainThread(CLeftHandPacket::handle)
                .add();

        // The Chaos Mist Pathway's Vortex: who can be tied in, and the lines that were drawn (ChaosMistPathwayVortex, client/chaos_mist/ChaosMistPathwayVortexScreen)
        INSTANCE.messageBuilder(ChaosMistPathwayVortexPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ChaosMistPathwayVortexPacket::encode)
                .decoder(ChaosMistPathwayVortexPacket::new)
                .consumerMainThread(ChaosMistPathwayVortexPacket::handle)
                .add();
        INSTANCE.messageBuilder(ChaosMistPathwayVortexActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChaosMistPathwayVortexActionPacket::encode)
                .decoder(ChaosMistPathwayVortexActionPacket::new)
                .consumerMainThread(ChaosMistPathwayVortexActionPacket::handle)
                .add();

        // The Eternal Edict Pathway's Loom: whose fates can be woven, and the sentence that was (EternalEdictLoom, client/blade_of_fate/LoomScreen)
        INSTANCE.messageBuilder(LoomPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LoomPacket::encode)
                .decoder(LoomPacket::new)
                .consumerMainThread(LoomPacket::handle)
                .add();
        INSTANCE.messageBuilder(LoomActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(LoomActionPacket::encode)
                .decoder(LoomActionPacket::new)
                .consumerMainThread(LoomActionPacket::handle)
                .add();

        // The Second Law Pathway's My Strain: what the disease can be made of, and what it was made of (SecondLawStrainMenu, client/second_law/StrainScreen)
        INSTANCE.messageBuilder(StrainPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StrainPacket::encode)
                .decoder(StrainPacket::new)
                .consumerMainThread(StrainPacket::handle)
                .add();
        INSTANCE.messageBuilder(StrainActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StrainActionPacket::encode)
                .decoder(StrainActionPacket::new)
                .consumerMainThread(StrainActionPacket::handle)
                .add();
        // A player's own body held in a pose (combat/BodyPose)
        INSTANCE.messageBuilder(BodyPosePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BodyPosePacket::encode)
                .decoder(BodyPosePacket::new)
                .consumerMainThread(BodyPosePacket::handle)
                .add();

        // A question at the side of the screen and its answer (see combat/SidePrompt)
        INSTANCE.messageBuilder(CSidePromptPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSidePromptPacket::encode)
                .decoder(CSidePromptPacket::new)
                .consumerMainThread(CSidePromptPacket::handle)
                .add();
        INSTANCE.messageBuilder(SSidePromptPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SSidePromptPacket::encode)
                .decoder(SSidePromptPacket::new)
                .consumerMainThread(SSidePromptPacket::handle)
                .add();

        INSTANCE.messageBuilder(CSyncPathwayPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSyncPathwayPacket::encode)
                .decoder(CSyncPathwayPacket::new)
                .consumerMainThread(CSyncPathwayPacket::handle)
                .add();

        // Server -> Client: another player's pathway, for their swing animations (see client/animation/SwingRules)
        INSTANCE.messageBuilder(CPlayerPathwayPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CPlayerPathwayPacket::encode)
                .decoder(CPlayerPathwayPacket::new)
                .consumerMainThread(CPlayerPathwayPacket::handle)
                .add();

        INSTANCE.messageBuilder(CScreenImagePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CScreenImagePacket::encode)
                .decoder(CScreenImagePacket::new)
                .consumerMainThread(CScreenImagePacket::handle)
                .add();

        INSTANCE.messageBuilder(COpenAbilityMenuPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(COpenAbilityMenuPacket::encode)
                .decoder(COpenAbilityMenuPacket::new)
                .consumerMainThread(COpenAbilityMenuPacket::handle)
                .add();

        // Client -> Server
        INSTANCE.messageBuilder(SAbilityMenuChoicePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SAbilityMenuChoicePacket::encode)
                .decoder(SAbilityMenuChoicePacket::new)
                .consumerMainThread(SAbilityMenuChoicePacket::handle)
                .add();

        INSTANCE.messageBuilder(COpenTextPromptPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(COpenTextPromptPacket::encode)
                .decoder(COpenTextPromptPacket::new)
                .consumerMainThread(COpenTextPromptPacket::handle)
                .add();

        INSTANCE.messageBuilder(STextPromptAnswerPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(STextPromptAnswerPacket::encode)
                .decoder(STextPromptAnswerPacket::new)
                .consumerMainThread(STextPromptAnswerPacket::handle)
                .add();

        // Steering a host from inside it (see status/ParasiteControl)
        INSTANCE.messageBuilder(CParasiteControlPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CParasiteControlPacket::encode)
                .decoder(CParasiteControlPacket::new)
                .consumerMainThread(CParasiteControlPacket::handle)
                .add();

        INSTANCE.messageBuilder(SParasiteControlPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SParasiteControlPacket::encode)
                .decoder(SParasiteControlPacket::new)
                .consumerMainThread(SParasiteControlPacket::handle)
                .add();

        // Server -> Client: who is hidden (see status/Concealment)
        INSTANCE.messageBuilder(CConcealPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CConcealPacket::encode)
                .decoder(CConcealPacket::new)
                .consumerMainThread(CConcealPacket::handle)
                .add();

        // Server -> Client: a small counter next to the hotbar (see combat/HudCounter). Kept last so the ids of the
        // packets above stay as they were.
        // Server -> Client: the player's Luck, Hex, Fortune and Misfortune bars (fate/FortuneBars)
        INSTANCE.messageBuilder(CFortuneBarsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CFortuneBarsPacket::encode).decoder(CFortuneBarsPacket::new)
                .consumerMainThread(CFortuneBarsPacket::handle).add();
        INSTANCE.messageBuilder(CHudCounterPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CHudCounterPacket::encode)
                .decoder(CHudCounterPacket::new)
                .consumerMainThread(CHudCounterPacket::handle)
                .add();
        // A scrollable pick list (menu/AbilityList), for more choices than a ring can show
        INSTANCE.messageBuilder(COpenAbilityListPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(COpenAbilityListPacket::encode).decoder(COpenAbilityListPacket::new)
                .consumerMainThread(COpenAbilityListPacket::handle).add();
        INSTANCE.messageBuilder(SAbilityListChoicePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SAbilityListChoicePacket::encode).decoder(SAbilityListChoicePacket::new)
                .consumerMainThread(SAbilityListChoicePacket::handle).add();
        INSTANCE.messageBuilder(COpenCodexPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(COpenCodexPacket::encode).decoder(COpenCodexPacket::new)
                .consumerMainThread(COpenCodexPacket::handle).add();
        INSTANCE.messageBuilder(SCodexChoicePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SCodexChoicePacket::encode).decoder(SCodexChoicePacket::new)
                .consumerMainThread(SCodexChoicePacket::handle).add();
        INSTANCE.messageBuilder(CSyncSoulStatsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSyncSoulStatsPacket::encode)
                .decoder(CSyncSoulStatsPacket::new)
                .consumerMainThread(CSyncSoulStatsPacket::handle)
                .add();
        INSTANCE.messageBuilder(COpenGuidePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(COpenGuidePacket::encode).decoder(COpenGuidePacket::new)
                .consumerMainThread(COpenGuidePacket::handle).add();
        INSTANCE.messageBuilder(CameraFrame.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CameraFrame::encode).decoder(CameraFrame::decode)
                .consumerMainThread(CameraFrame::handle).add();
        INSTANCE.messageBuilder(CameraInput.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CameraInput::encode).decoder(CameraInput::new)
                .consumerMainThread(CameraInput::handle).add();
        INSTANCE.messageBuilder(SStarCameraPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SStarCameraPacket::encode).decoder(SStarCameraPacket::new)
                .consumerMainThread(SStarCameraPacket::handle).add();
        INSTANCE.messageBuilder(SLegacyAbilityPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SLegacyAbilityPacket::encode).decoder(SLegacyAbilityPacket::new)
                .consumerMainThread(SLegacyAbilityPacket::handle).add();
        // Server -> Client: how far into a surge someone is (see combat/surge/Surge)
        INSTANCE.messageBuilder(CSurgePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSurgePacket::encode).decoder(CSurgePacket::new)
                .consumerMainThread(CSurgePacket::handle).add();
        // Server -> Client: the player walks through walls now, or no longer (see status/WallWalk)
        INSTANCE.messageBuilder(CWallWalkPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CWallWalkPacket::encode).decoder(CWallWalkPacket::new)
                .consumerMainThread(CWallWalkPacket::handle).add();
        // Server -> Client: the HUD is hidden for a while (the Unlit Road's Hidden From Yourself, client/ClientHudBlackout)
        INSTANCE.messageBuilder(CHudBlackoutPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CHudBlackoutPacket::encode).decoder(CHudBlackoutPacket::new)
                .consumerMainThread(CHudBlackoutPacket::handle).add();
        // Server -> Client: the walking keys turn for a while (the Black Emperor's Disorder, client/ClientTurnedKeys)
        INSTANCE.messageBuilder(CTurnedKeysPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CTurnedKeysPacket::encode).decoder(CTurnedKeysPacket::new)
                .consumerMainThread(CTurnedKeysPacket::handle).add();
        // Server -> Client: the Door's stillness timer and the way out of the void (item/artifacts/door/DoorStillness)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.door.DoorStillnessPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.door.DoorStillnessPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.door.DoorStillnessPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.door.DoorStillnessPacket::handle).add();
        // Server -> Client: a player walks in the Door's Spirit World, or no longer (item/artifacts/door/DoorHidden)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.door.DoorHiddenPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.door.DoorHiddenPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.door.DoorHiddenPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.door.DoorHiddenPacket::handle).add();
        // Server -> Client: another name over a player's head for a while (combat/FalseName, client/ClientFalseName)
        INSTANCE.messageBuilder(CFalseNamePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CFalseNamePacket::encode).decoder(CFalseNamePacket::new)
                .consumerMainThread(CFalseNamePacket::handle).add();
        // Server -> Client: a creature is drawn see-through for a while (combat/Projection, client/ClientProjection)
        INSTANCE.messageBuilder(CProjectionPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CProjectionPacket::encode).decoder(CProjectionPacket::new)
                .consumerMainThread(CProjectionPacket::handle).add();
        // Server -> Client: the player's own Hanged Man souls and slots (HangedManSouls.sync, client/hanged_man/HangedManClientSouls)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket::handle).add();
        // Server -> Client: open the Hanged Man soul screen (sneak + R; HangedManControls, client/hanged_man/HangedManScreen)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManOpenScreenPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManOpenScreenPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManOpenScreenPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManOpenScreenPacket::handle).add();
        // Client -> Server: a button on the Hanged Man soul screen (HangedManControls.act)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManActionPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManActionPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManActionPacket::handle).add();
        // Server -> Client: a Wheel of Fortune die rolled (roller and watchers; HUD popup, roll animation)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelRollPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelRollPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelRollPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelRollPacket::handle).add();
        // Server -> Client: open or refresh the die's R wheel (WheelOfFortuneWheel, client/wheel_of_fortune/WheelOfFortuneScreen)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneOpenPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneOpenPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneOpenPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneOpenPacket::handle).add();
        // Server -> Client: the bars of creatures near a die holder (WheelOfFortuneSight, client/wheel_of_fortune/ClientFortuneSight)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneSightPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneSightPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneSightPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneSightPacket::handle).add();
        // Client -> Server: a choice on the die's R wheel: Give away, Cash in, Cast (WheelOfFortuneWheel.act)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneActionPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneActionPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneActionPacket::handle).add();
        // Server -> Client: the player's own Mist Sphere Gray bar (GrayBar.sync, client/chaos_mist/ClientGrayBar)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistGrayPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistGrayPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistGrayPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistGrayPacket::handle).add();
        // ---- Mist Sphere parts: their packets go below this line, one block each
        // Server -> Client: a bearer's Vortex, who is tied into it (Chaos Mist part 6, client/chaos_mist/ClientVortexWeb)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.VortexWebPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.VortexWebPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.VortexWebPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.VortexWebPacket::handle).add();
        // Server -> Client: open or refresh the Gray Ledger (Chaos Mist part 7, GrayLedger.open, client/chaos_mist/GrayLedgerScreen)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerPacket::handle).add();
        // Client -> Server: a button on the Gray Ledger: refresh, end a contract fairly, pay a debt with Gray, closed (GrayLedger.act)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerActionPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerActionPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerActionPacket::handle).add();
        // Server -> Client: a bearer is white mist (Chaos Mist part 5, MistForm: passing through bodies, part 9's look)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.MistFormPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.MistFormPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.MistFormPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.MistFormPacket::handle).add();
        // Server -> Client: a Chaos Mist look the client draws itself: the uncertain shiver, the blink flash (ChaosMistFx)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFxPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFxPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFxPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFxPacket::handle).add();
        // Server -> Client: a Chaos Mist holder's brokered conflicts (part 8, client/chaos_mist/ClientBrokeredConflicts)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.BrokeredConflictsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.BrokeredConflictsPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.BrokeredConflictsPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.BrokeredConflictsPacket::handle).add();
        // (end of Mist Sphere packets)
        // Server -> Client: words written over a mouth, letter by letter (combat/SpokenWords)
        INSTANCE.messageBuilder(CSpokenWordsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSpokenWordsPacket::encode)
                .decoder(CSpokenWordsPacket::new)
                .consumerMainThread(CSpokenWordsPacket::handle).add();
        // Server -> Client: the Everlasting Pathway's ladder of gates: open, changed or shut (client/everlasting/LadderScreen)
        INSTANCE.messageBuilder(LadderPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LadderPacket::encode).decoder(LadderPacket::new)
                .consumerMainThread(LadderPacket::handle).add();
        // Client -> Server: a gate on that ladder was clicked, or it was left (EverlastingLadder)
        INSTANCE.messageBuilder(LadderActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(LadderActionPacket::encode).decoder(LadderActionPacket::new)
                .consumerMainThread(LadderActionPacket::handle).add();
        // Server -> Client: a body made of sand (combat/SandBody, client/ClientSandBody)
        INSTANCE.messageBuilder(CSandBodyPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CSandBodyPacket::encode).decoder(CSandBodyPacket::new)
                .consumerMainThread(CSandBodyPacket::handle).add();
        // Server -> Client: the page an Edict of The Fate Spindle is written on: open, changed or shut (client/fate_spindle/EdictScreen)
        INSTANCE.messageBuilder(EdictDeskPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(EdictDeskPacket::encode).decoder(EdictDeskPacket::new)
                .consumerMainThread(EdictDeskPacket::handle).add();
        // Client -> Server: a law was written or struck out there, or the page was closed (EdictDesk)
        INSTANCE.messageBuilder(EdictActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(EdictActionPacket::encode).decoder(EdictActionPacket::new)
                .consumerMainThread(EdictActionPacket::handle).add();
        // Server -> Client: what stays round a bearer of The Fate Spindle, and what happens to it (part 9: SpindleAround, client/fate_spindle/SpindleBearers)
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleAroundPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleAroundPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleAroundPacket::read)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleAroundPacket::handle).add();
        INSTANCE.messageBuilder(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleMomentPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleMomentPacket::encode)
                .decoder(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleMomentPacket::new)
                .consumerMainThread(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleMomentPacket::handle).add();
        // Server -> Client: a row of small pictures over the hotbar (combat/HudRow)
        INSTANCE.messageBuilder(CHudRowPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CHudRowPacket::encode).decoder(CHudRowPacket::new)
                .consumerMainThread(CHudRowPacket::handle).add();
        // Server -> Client: what a player in view wears in the accessory slots (item/accessory/Accessories)
        INSTANCE.messageBuilder(CAccessoriesPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CAccessoriesPacket::encode).decoder(CAccessoriesPacket::new)
                .consumerMainThread(CAccessoriesPacket::handle).add();
        // Client -> Server: use a worn accessory (open the backpack)
        INSTANCE.messageBuilder(SUseAccessoryPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SUseAccessoryPacket::encode).decoder(SUseAccessoryPacket::new)
                .consumerMainThread(SUseAccessoryPacket::handle).add();
        // Client -> Server: open the cylinder of a revolver in the inventory
        INSTANCE.messageBuilder(SOpenCylinderPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SOpenCylinderPacket::encode).decoder(SOpenCylinderPacket::new)
                .consumerMainThread(SOpenCylinderPacket::handle).add();
        // Client -> Server: the preferred reload order of the open revolver
        INSTANCE.messageBuilder(SReloadOrderPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SReloadOrderPacket::encode).decoder(SReloadOrderPacket::new)
                .consumerMainThread(SReloadOrderPacket::handle).add();
        // Client -> Server: hide or show the worn accessories
        INSTANCE.messageBuilder(SHideAccessoriesPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SHideAccessoriesPacket::encode).decoder(SHideAccessoriesPacket::new)
                .consumerMainThread(SHideAccessoriesPacket::handle).add();
        // Client -> Server: the belt key
        INSTANCE.messageBuilder(SBeltPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SBeltPacket::encode).decoder(SBeltPacket::new)
                .consumerMainThread(SBeltPacket::handle).add();
        // Server -> Client: a revolver was fired (item/revolver/RevolverItem)
        INSTANCE.messageBuilder(CRevolverShotPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CRevolverShotPacket::encode).decoder(CRevolverShotPacket::new)
                .consumerMainThread(CRevolverShotPacket::handle).add();
        // ---- Spirit Forge, part 3
        // Server -> Client: a player began this step of a forged weapon's chain (item/spirit_forge/AttackChains, client/animation/SwingPlayer)
        INSTANCE.messageBuilder(CForgedSwingPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CForgedSwingPacket::encode).decoder(CForgedSwingPacket::new)
                .consumerMainThread(CForgedSwingPacket::handle).add();
        // Client -> Server: the signature move key with a forged weapon in hand (item/spirit_forge/SignatureMoves)
        INSTANCE.messageBuilder(SForgedMovePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SForgedMovePacket::encode).decoder(SForgedMovePacket::new)
                .consumerMainThread(SForgedMovePacket::handle).add();
        // Server -> Client: a signature move began, its lance is back, or it was broken off (client/animation/SwingPlayer)
        INSTANCE.messageBuilder(CForgedMovePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CForgedMovePacket::encode).decoder(CForgedMovePacket::new)
                .consumerMainThread(CForgedMovePacket::handle).add();
        // ---- Spirit Forge, part 4. Client -> Server: a click on a rune above the awakening altar
        INSTANCE.messageBuilder(SRunePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SRunePacket::encode).decoder(SRunePacket::new)
                .consumerMainThread(SRunePacket::handle).add();
        // Client -> Server: one strike at the billet on the spirit anvil
        INSTANCE.messageBuilder(SAnvilStrikePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SAnvilStrikePacket::encode).decoder(SAnvilStrikePacket::new)
                .consumerMainThread(SAnvilStrikePacket::handle).add();
    }

    public static void sendToServer(Object msg) {
        INSTANCE.send(msg, PacketDistributor.SERVER.noArg());
    }

    public static void sendToPlayer(Object msg, ServerPlayer player) {
        INSTANCE.send(msg, PacketDistributor.PLAYER.with(player));
    }

    /** To this entity (if a player) and every player who can see it. */
    public static void sendToTrackingAndSelf(Object msg, net.minecraft.world.entity.Entity entity) {
        INSTANCE.send(msg, PacketDistributor.TRACKING_ENTITY_AND_SELF.with(entity));
    }

    public static void sendToAllClients(Object msg) {
        INSTANCE.send(msg, PacketDistributor.ALL.noArg());
    }
}
