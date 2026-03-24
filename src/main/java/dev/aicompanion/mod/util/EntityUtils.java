package dev.aicompanion.mod.util;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
public final class EntityUtils {
    private EntityUtils() {}
    public static boolean isHostile(Entity entity) { return entity instanceof HostileEntity; }
    public static boolean isPassive(Entity entity) { return entity instanceof AnimalEntity; }
    public static boolean isVillager(Entity entity) { return entity instanceof VillagerEntity; }
    public static String entityId(Entity entity) {
        return entity == null ? "" : Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
    }
}
