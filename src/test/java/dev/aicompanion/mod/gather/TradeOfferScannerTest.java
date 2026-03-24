package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

final class TradeOfferScannerTest {
    @Test
    void testScanVillagerOffers() {
        TradeOfferScanner scanner = new TradeOfferScanner();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        VillagerEntity villager = Mockito.mock(VillagerEntity.class);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 1), Optional.empty(), new ItemStack(Items.BREAD, 3), 0, 12, 1, 0.05F);
        net.minecraft.village.VillagerData villagerData = Mockito.mock(net.minecraft.village.VillagerData.class);
        Mockito.when(world.getSpawnPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(world.getTime()).thenReturn(100L);
        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(VillagerEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(villager));
        Mockito.when(villager.isAlive()).thenReturn(true);
        Mockito.when(villager.getUuidAsString()).thenReturn("villager-1");
        Mockito.when(villager.getName()).thenReturn(Text.of("villager-1"));
        Mockito.when(villager.getVillagerData()).thenReturn(villagerData);
        Mockito.when(villagerData.getProfession()).thenReturn(net.minecraft.village.VillagerProfession.FARMER);
        Mockito.when(villager.getOffers()).thenReturn(makeOffers(offer));

        assertEquals(1, scanner.scanVillagerOffers("villager-1", world).size());
        assertEquals("trade:scan:merchant=villager-1:offers=1", scanner.emitCode("villager-1", 1));
    }
    private static net.minecraft.village.TradeOfferList makeOffers(net.minecraft.village.TradeOffer offer) { net.minecraft.village.TradeOfferList l = new net.minecraft.village.TradeOfferList(); l.add(offer); return l; }
}
