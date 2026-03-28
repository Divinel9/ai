package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.build.CompanionInventoryHolder;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sorts and consolidates the companion's inventory.
 * Categories: tools > weapons > food > blocks > other.
 * Merges partial stacks of the same item.
 */
public final class SortInventorySkill implements Skill {
    private boolean done;

    @Override
    public String name() { return "sort_inventory"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("sort_inventory")
            .controls(ControlLane.HAND)
            .timeoutTicks(60)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: no extra args needed for sort, delegate to legacy tick
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (this.done) {
            return SkillResult.success("inventory already sorted");
        }

        CompanionInventoryHolder.DefaultCompanionInventory inv = companion.getCompanionInventory();
        if (inv == null) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_inventory", true);
        }

        int size = inv.size();
        if (size == 0) {
            return SkillResult.failed(FailureCode.NO_ITEM, "empty_inventory", true);
        }

        // Extract all items
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty()) {
                items.add(stack.copy());
            }
        }

        if (items.isEmpty()) {
            this.done = true;
            return SkillResult.success("inventory is empty, nothing to sort");
        }

        // Consolidate stacks
        List<ItemStack> consolidated = consolidate(items);

        // Sort by category, then name, then count descending
        consolidated.sort(Comparator
            .comparingInt((ItemStack s) -> categoryOrder(s))
            .thenComparing(s -> Registries.ITEM.getId(s.getItem()).getPath())
            .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));

        // Write back to inventory
        for (int i = 0; i < size; i++) {
            if (i < consolidated.size()) {
                inv.setStack(i, consolidated.get(i));
            } else {
                inv.setStack(i, ItemStack.EMPTY);
            }
        }

        this.done = true;
        int mergedCount = items.size() - consolidated.size();
        return SkillResult.success("sorted " + consolidated.size() + " stacks"
            + (mergedCount > 0 ? " (merged " + mergedCount + " partial stacks)" : ""));
    }

    private List<ItemStack> consolidate(List<ItemStack> input) {
        Map<String, List<ItemStack>> grouped = new LinkedHashMap<>();
        for (ItemStack stack : input) {
            String id = Registries.ITEM.getId(stack.getItem()).getPath();
            grouped.computeIfAbsent(id, k -> new ArrayList<>()).add(stack);
        }

        List<ItemStack> result = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            List<ItemStack> stacks = entry.getValue();
            if (stacks.isEmpty()) continue;

            Item item = stacks.get(0).getItem();
            int maxCount = item.getMaxCount();

            if (maxCount <= 1) {
                // Non-stackable items: keep as-is
                result.addAll(stacks);
                continue;
            }

            int total = 0;
            for (ItemStack s : stacks) total += s.getCount();

            while (total > 0) {
                int chunk = Math.min(maxCount, total);
                result.add(new ItemStack(item, chunk));
                total -= chunk;
            }
        }
        return result;
    }

    @Override
    public void cancel() {
        this.done = false;
    }

    private static int categoryOrder(ItemStack stack) {
        String id = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        if (id.contains("pickaxe") || id.contains("axe") || id.contains("shovel") || id.contains("hoe"))
            return 0; // tools
        if (id.contains("sword") || id.contains("bow") || id.contains("crossbow") || id.contains("trident"))
            return 1; // weapons
        if (id.contains("helmet") || id.contains("chestplate") || id.contains("leggings") || id.contains("boots"))
            return 2; // armor
        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD))
            return 3; // food
        if (id.endsWith("_planks") || id.endsWith("_log") || id.contains("cobblestone")
            || id.contains("stone") || id.contains("dirt") || id.contains("sand"))
            return 4; // blocks
        return 5; // other
    }
}
