package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.AiCompanionMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
    private static final Identifier COMPANION_ID = Identifier.of(AiCompanionMod.MOD_ID, "companion");
    private static final RegistryKey<EntityType<?>> COMPANION_KEY = RegistryKey.of(RegistryKeys.ENTITY_TYPE, COMPANION_ID);

    public static final EntityType<CompanionEntity> COMPANION = Registry.register(
        Registries.ENTITY_TYPE,
        COMPANION_ID,
        FabricEntityTypeBuilder.createMob()
            .entityFactory(CompanionEntity::new)
            .spawnGroup(SpawnGroup.CREATURE)
            .dimensions(EntityDimensions.fixed(0.6F, 1.8F))
            .trackRangeBlocks(64)
            .build(COMPANION_KEY)
    );

    private ModEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(COMPANION, CompanionEntity.createAttributes());
    }
}
