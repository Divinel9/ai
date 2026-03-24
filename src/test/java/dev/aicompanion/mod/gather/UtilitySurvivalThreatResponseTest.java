package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class UtilitySurvivalThreatResponseTest {
    private UtilityTaskController controller;

    @BeforeEach
    void setUp() {
        this.controller = new UtilityTaskController(new InventoryController());
    }

    @Test
    void hostileMobResponseHelpersStayStable() {
        assertEquals("survival:creeper:distance=5.0:safe=true", new UtilitySurvivalCreeperDistance().maintainDistance(new BlockPos(5, 64, 0), BlockPos.ORIGIN));
        assertEquals("survival:skeleton:distance=10.0:action=block", new UtilitySurvivalSkeletonDodge().planDodge(new BlockPos(10, 64, 0), BlockPos.ORIGIN, true));
        assertEquals("survival:zombie_siege:count=12:action=fortify:center=0,64,0", new UtilitySurvivalZombieSiege().handleZombieSiege(12, new BlockPos(0, 64, 0), true));
        assertEquals("survival:spider_ambush:pos=2,64,2:height=3:action=scan_above", new UtilitySurvivalSpiderAmbush().detectSpiderAmbush(new BlockPos(2, 64, 2), null));
        assertEquals("survival:enderman:action=look_down:pumpkin=false", new UtilitySurvivalEndermanPrevention().preventEndermanAggro(true, false));
        assertEquals("survival:blaze:distance=8.0:action=strafe", new UtilitySurvivalBlazeDodge().planBlazeDodge(new BlockPos(8, 64, 0), BlockPos.ORIGIN, false));
        assertEquals("survival:ghast:deflect_at=4.0:ghast=12,80,0", new UtilitySurvivalGhastDeflect().planGhastDeflect(new BlockPos(12, 80, 0), new BlockPos(4, 64, 0), BlockPos.ORIGIN));
        assertEquals("survival:wither:apples=5:milk=1:status=ready", new UtilitySurvivalWitherPrep().prepareWitherFight(Map.of("golden_apple", 5, "milk_bucket", 1), List.of("smite", "power")));
        assertEquals("survival:elder_guardian:fatigue=true:action=drink_milk:duration=6000", new UtilitySurvivalElderGuardianResponse().respondToElderGuardian(true, Map.of("milk_bucket", 1)));
        assertEquals("survival:guardian:distance=8.0:action=break_sight", new UtilitySurvivalGuardianDodge().planGuardianDodge(new BlockPos(8, 62, 0), BlockPos.ORIGIN, true));
        assertEquals("survival:shulker:distance=7.0:levitation=200:action=zigzag", new UtilitySurvivalShulkerDodge().planShulkerDodge(new BlockPos(7, 64, 0), BlockPos.ORIGIN));
        assertEquals("survival:evoker:distance=6.0:action=side_step", new UtilitySurvivalEvokerResponse().respondToEvoker(new BlockPos(6, 64, 0), BlockPos.ORIGIN, false));
        assertEquals("survival:vindicator:pos=4,64,4:action=block_counter", new UtilitySurvivalVindicatorResponse().respondToVindicator(new BlockPos(4, 64, 4), 18.0F, true));
        assertEquals("survival:pillager:count=1:distance=9.0:action=raise_shield", new UtilitySurvivalPillagerResponse().respondToPillager(new BlockPos(9, 64, 0), BlockPos.ORIGIN, true));
        assertEquals("survival:ravager:pos=3,64,3:action=sidestep:range=12.0", new UtilitySurvivalRavagerResponse().respondToRavager(new BlockPos(3, 64, 3), 20.0F));
    }

    @Test
    void advancedThreatResponseHelpersStayStable() {
        assertEquals("survival:phantom:count=2:awake=80000:action=sleep_or_cover", new UtilitySurvivalPhantomResponse().respondToPhantom(2, 1000L, 81000L));
        assertEquals("survival:hoglin:pos=2,70,2:action=repel", new UtilitySurvivalHoglinResponse().respondToHoglin(new BlockPos(2, 70, 2), true));
        assertEquals("survival:piglin:gold=false:opened_chest=false:action=equip_gold", new UtilitySurvivalPiglinManagement().managePiglin(false, false));
        assertEquals("survival:magma_cube:size=5:action=kite:pos=1,40,1", new UtilitySurvivalMagmaCubeResponse().respondToMagmaCube(5, new BlockPos(1, 40, 1)));
        assertEquals("survival:slime:size=2:action=cleanup:pos=1,20,1", new UtilitySurvivalSlimeResponse().respondToSlime(2, new BlockPos(1, 20, 1)));
        assertEquals("survival:silverfish:count=6:action=sweep_attack:center=0,16,0", new UtilitySurvivalSilverfishSwarm().respondToSilverfishSwarm(6, new BlockPos(0, 16, 0)));
        assertEquals("survival:cave_spider_poison:poisoned=true:duration=300:action=honey", new UtilitySurvivalCaveSpiderPoison().respondToCaveSpiderPoison(true, Map.of("honey_bottle", 1)));
        assertEquals("survival:witch:count=1:distance=6.0:action=widen_gap", new UtilitySurvivalWitchDodge().planWitchDodge(new BlockPos(6, 64, 0), BlockPos.ORIGIN));
        assertEquals("survival:drowned_trident:pos=3,61,3:action=surface:range=15.0", new UtilitySurvivalDrownedTrident().respondToDrownedTrident(new BlockPos(3, 61, 3), true));
        assertEquals("survival:stray_slowness:slowed=true:duration=600:action=retreat", new UtilitySurvivalStraySlowness().respondToStraySlowness(true, 6.0F));
        assertEquals("survival:husk_hunger:active=true:duration=140:action=eat_fast", new UtilitySurvivalHuskHunger().respondToHuskHunger(true, 6));
        assertEquals("survival:warden:distance=10.0:action=crouch_freeze", new UtilitySurvivalWardenStealth().activateStealthMode(new BlockPos(10, -50, 0), BlockPos.ORIGIN));
    }

    @Test
    void runtimeThreatSelectorUsesSpecificMobHelpers() {
        assertEquals("survival:creeper:distance=6.0:safe=true", this.controller.survivalThreatStatusForTest("creeper", new BlockPos(6, 64, 0), BlockPos.ORIGIN, 20.0F, 13000L));
        assertEquals("survival:skeleton:distance=8.0:action=strafe", this.controller.survivalThreatStatusForTest("skeleton", new BlockPos(8, 64, 0), BlockPos.ORIGIN, 20.0F, 13000L));
        assertEquals("survival:phantom:count=1:awake=72000:action=sleep_or_cover", this.controller.survivalThreatStatusForTest("phantom", new BlockPos(0, 80, 0), BlockPos.ORIGIN, 20.0F, 72000L));
        assertEquals("survival:warden:distance=12.0:action=crouch_freeze", this.controller.survivalThreatStatusForTest("warden", new BlockPos(12, -55, 0), BlockPos.ORIGIN, 20.0F, 13000L));
    }

    @Test
    void primaryThreatSelectionPrioritizesHighRiskMobsOverNearestFallbacks() {
        assertEquals(
            "creeper",
            UtilitySurvivalThreatSelector.selectPrimaryThreatTypeForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("zombie", new BlockPos(2, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("creeper", new BlockPos(7, 64, 0))
                ),
                BlockPos.ORIGIN
            )
        );
        assertEquals(
            "evoker",
            UtilitySurvivalThreatSelector.selectPrimaryThreatTypeForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("zombie", new BlockPos(2, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("evoker", new BlockPos(10, 64, 0))
                ),
                BlockPos.ORIGIN
            )
        );
        assertEquals(
            "warden",
            UtilitySurvivalThreatSelector.selectPrimaryThreatTypeForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("skeleton", new BlockPos(4, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("warden", new BlockPos(14, -55, 0))
                ),
                BlockPos.ORIGIN
            )
        );
    }

    @Test
    void primaryThreatSelectionAccountsForGroupPressure() {
        assertEquals(
            "pillager",
            UtilitySurvivalThreatSelector.selectPrimaryThreatTypeForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("zombie", new BlockPos(2, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("pillager", new BlockPos(9, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("pillager", new BlockPos(10, 64, 1))
                ),
                BlockPos.ORIGIN
            )
        );
        assertEquals(
            "phantom",
            UtilitySurvivalThreatSelector.selectPrimaryThreatTypeForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("spider", new BlockPos(2, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("phantom", new BlockPos(0, 80, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("phantom", new BlockPos(3, 81, 0))
                ),
                BlockPos.ORIGIN
            )
        );
        assertEquals(
            "witch",
            UtilitySurvivalThreatSelector.selectPrimaryThreatTypeForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("zombie", new BlockPos(2, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("witch", new BlockPos(8, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("witch", new BlockPos(10, 64, 1))
                ),
                BlockPos.ORIGIN
            )
        );
    }

    @Test
    void primaryThreatStatusCarriesThreatContextIntoResponseStrength() {
        assertEquals(
            "survival:pillager:count=2:distance=9.0:action=break_line",
            UtilitySurvivalThreatSelector.selectPrimaryThreatStatusForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("pillager", new BlockPos(9, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("pillager", new BlockPos(10, 64, 1)),
                    new UtilitySurvivalThreatSelector.ThreatHint("zombie", new BlockPos(2, 64, 0))
                ),
                BlockPos.ORIGIN,
                20.0F,
                13000L,
                new InventoryController()
            )
        );
        assertEquals(
            "survival:phantom:count=3:awake=72000:action=sleep_or_cover",
            UtilitySurvivalThreatSelector.selectPrimaryThreatStatusForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("phantom", new BlockPos(0, 80, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("phantom", new BlockPos(3, 81, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("phantom", new BlockPos(-2, 79, 0))
                ),
                BlockPos.ORIGIN,
                20.0F,
                72000L,
                new InventoryController()
            )
        );
        assertEquals(
            "survival:zombie_siege:count=12:action=fortify:center=4,64,0",
            UtilitySurvivalThreatSelector.survivalThreatStatusForType(
                "zombie",
                new BlockPos(4, 64, 0),
                BlockPos.ORIGIN,
                20.0F,
                13000L,
                new InventoryController(),
                12
            )
        );
        assertEquals(
            "survival:witch:count=2:distance=8.0:action=hard_disengage",
            UtilitySurvivalThreatSelector.selectPrimaryThreatStatusForTest(
                List.of(
                    new UtilitySurvivalThreatSelector.ThreatHint("witch", new BlockPos(8, 64, 0)),
                    new UtilitySurvivalThreatSelector.ThreatHint("witch", new BlockPos(10, 64, 1))
                ),
                BlockPos.ORIGIN,
                20.0F,
                13000L,
                new InventoryController()
            )
        );
    }

    @Test
    void raiderAndCasterFamilyPressureEscalateResponsePosture() {
        assertEquals(
            "survival:pillager:count=3:distance=9.0:action=hard_cover",
            UtilitySurvivalThreatSelector.survivalThreatStatusForType(
                "pillager",
                new BlockPos(9, 64, 0),
                BlockPos.ORIGIN,
                20.0F,
                13000L,
                new InventoryController(),
                3,
                4
            )
        );
        InventoryController shieldInventory = new InventoryController();
        shieldInventory.add(new ItemStack(Items.SHIELD));
        assertEquals(
            "survival:pillager:count=3:distance=9.0:action=take_cover",
            UtilitySurvivalThreatSelector.survivalThreatStatusForType(
                "pillager",
                new BlockPos(9, 64, 0),
                BlockPos.ORIGIN,
                20.0F,
                13000L,
                shieldInventory,
                3,
                4
            )
        );
        assertEquals(
            "survival:witch:count=3:distance=8.0:action=full_reset",
            UtilitySurvivalThreatSelector.survivalThreatStatusForType(
                "witch",
                new BlockPos(8, 64, 0),
                BlockPos.ORIGIN,
                20.0F,
                13000L,
                new InventoryController(),
                3,
                4
            )
        );
    }
}
