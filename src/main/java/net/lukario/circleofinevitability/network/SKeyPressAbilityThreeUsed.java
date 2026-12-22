package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.snake_of_mercury.SnakeOfMercuryPowers;

import net.lukario.circleofinevitability.combat.AbilityCharge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abomination.Abomination.abominationRendingPounce;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.apocalypse.Apocalypse.apocalypseMirrorWorld;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.attendant_of_mysteries.AttendantOfMysteries.attendantOfMysteriesDamageTransfer;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror.Conqueror.conquerorFireRavens;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.hangedManShadowBinding;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.beauty_goddess.BeautyGoddess.beautyGoddessWings;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_god.HandOfGod.handOfGodGrandmastersEdge;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knight_of_misfortune.KnightOfMisfortune.knightOfMisfortuneNightmare;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderInterrogation.handOfOrderInterrogation;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wanderer.Wanderer.wandererBuff;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStars.keyOfStarsAstrology;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.ferry_man.Ferry_Man.paleEmperorSerpent;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.frenzied_mage.FrenziedMage.frenziedMageFrost;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.worm_of_time.WormOfTime.wormOfTimeAbility3;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionBribes.princeOfAbolitionBribe;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knowledge_emperor.KnowledgeEmperor.knowledgeEmperorSpells;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.illuminator.Illuminator.illuminatorAppraise;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.star_dragon.StarDragon.starDragonNavigator;

final class SKeyPressAbilityThreeUsed {
    private SKeyPressAbilityThreeUsed() {}

    static void cast(ServerPlayer player, Level level, ServerLevel serverLevel, AbilityCharge charge) {
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(player, level, serverLevel, 3, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(player, level, serverLevel, 3, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(player, level, serverLevel, 3, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(player, level, serverLevel, 3, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(player, level, serverLevel, 3, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(player, level, serverLevel, 3, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, serverLevel, 3, false);
        SnakeOfMercuryPowers.luck(player, level, serverLevel, false);

        wandererBuff(player,level,serverLevel,false);

        keyOfStarsAstrology(player, level, serverLevel, false);
        attendantOfMysteriesDamageTransfer(player,level,serverLevel,false);
        handOfOrderInterrogation(player,level,serverLevel,false);
        frenziedMageFrost(player,level,serverLevel,false);
        paleEmperorSerpent(player,level,serverLevel,false);
        wormOfTimeAbility3(player,level,serverLevel,false);
        conquerorFireRavens(player,level,serverLevel,false);
        apocalypseMirrorWorld(player,level,serverLevel,false);
        hangedManShadowBinding(player,level,serverLevel,false);
        beautyGoddessWings(player,level,serverLevel,false);
        handOfGodGrandmastersEdge(player,level,serverLevel,false);
        knightOfMisfortuneNightmare(player,level,serverLevel,false);
        abominationRendingPounce(player,level,serverLevel,false);
        princeOfAbolitionBribe(player,level,serverLevel,false);
        knowledgeEmperorSpells(player,level,serverLevel,false);
        illuminatorAppraise(player,level,serverLevel,false);
        starDragonNavigator(player,level,serverLevel,false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerCanvas(player, level, serverLevel, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorDead(player, level, serverLevel, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelDegeneration(player, level, serverLevel, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthProsecution(player, level, serverLevel, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.fatePrying(player, level, serverLevel, false);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionContracts(player, level, serverLevel, false);
    }
}
