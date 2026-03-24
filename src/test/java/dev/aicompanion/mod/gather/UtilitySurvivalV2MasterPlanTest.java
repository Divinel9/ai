package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilitySurvivalV2MasterPlanTest {
    @Test
    void preparationAndReserveHelpersStayStable() {
        UtilityFoodStockTarget stockTarget = new UtilityFoodStockTarget();
        UtilitySurvivalPotionStock potionStock = new UtilitySurvivalPotionStock();
        UtilityShelterUrgencyScorer shelterUrgencyScorer = new UtilityShelterUrgencyScorer();
        UtilitySurvivalHostileProtocol hostileProtocol = new UtilitySurvivalHostileProtocol();
        UtilitySurvivalNetherKit netherKit = new UtilitySurvivalNetherKit();
        UtilitySurvivalEndPrep endPrep = new UtilitySurvivalEndPrep();
        UtilitySurvivalRaidDefense raidDefense = new UtilitySurvivalRaidDefense();
        UtilitySurvivalEvacuationRoute evacuationRoute = new UtilitySurvivalEvacuationRoute();
        UtilitySurvivalSupplyChain supplyChain = new UtilitySurvivalSupplyChain();
        UtilitySurvivalPerimeterTorch perimeterTorch = new UtilitySurvivalPerimeterTorch();

        assertEquals("survival:food_reserve:current=20:need=12:status=low", stockTarget.monitorFoodReserve(Map.of("bread", 12, "carrot", 8)));
        assertEquals("survival:potion_stock:healing=1:regen=0:plan=brew", potionStock.checkPotionStock(Map.of("healing", 1)));
        assertEquals("survival:shelter_urgency:score=100", shelterUrgencyScorer.emitCode(shelterUrgencyScorer.scoreShelterUrgency(13000L, true, 4.0F)));
        assertEquals("survival:hostile_protocol:mob=creeper:count=2:mode=distance", hostileProtocol.activateProtocol("creeper", 2, 18.0F));
        assertEquals("survival:nether_kit:missing=3:fire_resist=1:blocks=0:food=8", netherKit.prepareNetherKit(Map.of("fire_resistance_potion", 1, "bread", 8)));
        assertEquals("survival:end_prep:pearls=6:eyes=4:pumpkin=0:status=prep_more", endPrep.prepareEndExpedition(Map.of("ender_pearl", 6, "eye_of_ender", 4)));
        assertEquals("survival:raid_defense:wave=6:loadout=potion_bow:center=10,64,10", raidDefense.planRaidDefense(new BlockPos(10, 64, 10), 6));
        assertEquals("survival:evacuation:distance=20:target=10,64,10", evacuationRoute.planEvacuationRoute(BlockPos.ORIGIN, new BlockPos(10, 64, 10), null));
        assertEquals("survival:supply_chain:farm=0,64,0:storage=5,64,0:base=10,64,0:interval=6000", supplyChain.automateSupplyChain(BlockPos.ORIGIN, new BlockPos(5, 64, 0), new BlockPos(10, 64, 0)));
        assertEquals("survival:perimeter_torch:center=0,0,0:torches=8:interval=6", perimeterTorch.planPerimeterTorches(BlockPos.ORIGIN, 6, 6));
    }

    @Test
    void nightRecoveryAndExpeditionHelpersStayStable() {
        UtilityNightSurvival nightSurvival = new UtilityNightSurvival();
        UtilitySurvivalStormShelter stormShelter = new UtilitySurvivalStormShelter();
        UtilityDeathPrevention deathPrevention = new UtilityDeathPrevention();
        UtilityRespawnPrep respawnPrep = new UtilityRespawnPrep();
        UtilityExplorationChecklist explorationChecklist = new UtilityExplorationChecklist();
        UtilitySurvivalWaterBucket waterBucket = new UtilitySurvivalWaterBucket();
        UtilitySurvivalFireResistance fireResistance = new UtilitySurvivalFireResistance();
        UtilitySurvivalEnderPearl enderPearl = new UtilitySurvivalEnderPearl();
        UtilitySurvivalGoldenApple goldenApple = new UtilitySurvivalGoldenApple();
        UtilitySurvivalTotemPriority totemPriority = new UtilitySurvivalTotemPriority();

        assertEquals("survival:night_routine:mode=sleep:home=2,64,2", nightSurvival.executeNightRoutine(13000L, new BlockPos(2, 64, 2)));
        assertEquals("survival:storm_shelter:pos=3,70,3:radius=32", stormShelter.emitCode(stormShelter.findStormShelter(new BlockPos(3, 70, 3), null)));
        assertEquals("survival:death_recovery:pos=4,62,4:recover_by=8000", deathPrevention.planDeathRecovery(new BlockPos(4, 62, 4), 2000L));
        assertEquals("survival:bed_spawn:valid=true:radius=3:pos=1,64,1", respawnPrep.manageBedSpawn(new BlockPos(1, 64, 1), null));
        assertEquals("survival:expedition:destination=nether_fortress:days=3:food=24", explorationChecklist.generateExpeditionSupplyList("nether_fortress", 3));
        assertEquals("survival:water_bucket:count=0:status=craft", waterBucket.ensureWaterBucket(Map.of("bucket", 1)));
        assertEquals("survival:fire_resistance:dimension=the_nether:count=0:priority=true", fireResistance.prioritizeFireResistance("the_nether", Map.of()));
        assertTrue(enderPearl.shouldUseEnderPearl(3.0F, false, false));
        assertEquals("survival:golden_apple:count=1:status=low", goldenApple.checkGoldenAppleReserve(Map.of("golden_apple", 1)));
        assertTrue(totemPriority.shouldEquipTotem(8.0F, true, false));
    }

    @Test
    void hazardResponseHelpersStayStable() {
        UtilitySurvivalArmorAlert armorAlert = new UtilitySurvivalArmorAlert();
        UtilitySurvivalHungerResponse hungerResponse = new UtilitySurvivalHungerResponse();
        UtilitySurvivalDrowningPrevention drowningPrevention = new UtilitySurvivalDrowningPrevention();
        UtilitySurvivalFallDamagePrevention fallDamagePrevention = new UtilitySurvivalFallDamagePrevention();
        UtilitySurvivalPoisonResponse poisonResponse = new UtilitySurvivalPoisonResponse();
        UtilitySurvivalFreezingResponse freezingResponse = new UtilitySurvivalFreezingResponse();
        UtilitySurvivalSuffocationEscape suffocationEscape = new UtilitySurvivalSuffocationEscape();
        UtilitySurvivalVoidPrevention voidPrevention = new UtilitySurvivalVoidPrevention();
        UtilitySurvivalLavaResponse lavaResponse = new UtilitySurvivalLavaResponse();
        UtilitySurvivalSwarmResponse swarmResponse = new UtilitySurvivalSwarmResponse();
        UtilitySurvivalCreeperDistance creeperDistance = new UtilitySurvivalCreeperDistance();
        UtilitySurvivalSkeletonDodge skeletonDodge = new UtilitySurvivalSkeletonDodge();

        assertEquals("survival:armor:critical=boots:percent=9", armorAlert.checkArmorStatus(Map.of("helmet", 40, "boots", 9)));
        assertEquals("survival:hunger:level=4:action=eat_now:food=golden_apple", hungerResponse.respondToHunger(4, Map.of("golden_apple", 1, "bread", 4)));
        assertEquals("survival:drowning:air=40:action=surface:pos=0,50,0", drowningPrevention.preventDrowning(40, new BlockPos(0, 50, 0), null));
        assertEquals("survival:fall_damage:distance=12:action=mlg_water", fallDamagePrevention.preventFallDamage(12.0D, true, false));
        assertEquals("survival:poison:type=poison:duration=200:action=milk", poisonResponse.respondToPoison("poison", 200, Map.of("milk_bucket", 1)));
        assertEquals("survival:freezing:ticks=160:action=heat_source", freezingResponse.respondToFreezing(160, false));
        assertEquals("survival:suffocation:from=2,64,2:escape=2,65,2", suffocationEscape.planSuffocationEscape(new BlockPos(2, 64, 2), null));
        assertEquals("survival:void:y=4:action=pearl", voidPrevention.preventVoidDeath(4.0D, true));
        assertEquals("survival:lava:pos=1,30,1:action=water:dpt=4", lavaResponse.respondToLava(new BlockPos(1, 30, 1), false, true));
        assertEquals("survival:swarm:count=6:action=flee", swarmResponse.respondToSwarm(6, 12.0F, true));
        assertEquals("survival:creeper:distance=6.0:safe=true", creeperDistance.maintainDistance(new BlockPos(6, 64, 0), BlockPos.ORIGIN));
        assertEquals("survival:skeleton:distance=10.0:action=block", skeletonDodge.planDodge(new BlockPos(10, 64, 0), BlockPos.ORIGIN, true));
        assertFalse(new UtilitySurvivalEnderPearl().shouldUseEnderPearl(10.0F, false, false));
    }
}
