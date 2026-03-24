package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

final class PotatoFarmingSpecialist {
    int countPoisonousPotatoes(List<ItemStack> drops) {
        if (drops == null || drops.isEmpty()) {
            return 0;
        }
        return drops.stream()
            .filter(stack -> !stack.isEmpty())
            .filter(stack -> Registries.ITEM.getId(stack.getItem()).getPath().equals("poisonous_potato"))
            .mapToInt(ItemStack::getCount)
            .sum();
    }

    String emitCode(int poisonousCount) {
        return "farm:potato:poisonous=" + Math.max(0, poisonousCount);
    }
}
