package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

final class SubsystemInvocationSupport {
    private static final Map<Class<?>, Method> METHOD_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> BLOCKED_METHODS = Set.of("equals", "hashCode", "toString", "wait", "notify", "notifyAll");

    void safeInvoke(Object target, CompanionEntity companion, long currentTick) {
        if (target == null) {
            return;
        }
        try {
            Method method = METHOD_CACHE.computeIfAbsent(target.getClass(), this::selectMethod);
            if (method == null) {
                return;
            }
            method.setAccessible(true);
            method.invoke(target, buildArgs(method.getParameterTypes(), companion, currentTick));
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SubsystemInvocationSupport] Swallowed exception", ignored);
        }
    }

    private Method selectMethod(Class<?> type) {
        return java.util.Arrays.stream(type.getDeclaredMethods())
            .filter(method -> !method.isSynthetic() && !method.isBridge())
            .filter(method -> !Modifier.isStatic(method.getModifiers()))
            .filter(method -> !BLOCKED_METHODS.contains(method.getName()))
            .filter(method -> method.getParameterCount() <= 6)
            .min(Comparator
                .comparingInt(this::priority)
                .thenComparingInt(Method::getParameterCount)
                .thenComparing(Method::getName))
            .orElse(null);
    }

    private int priority(Method method) {
        String name = method.getName();
        if ("tick".equals(name)) {
            return 0;
        }
        if (java.util.Arrays.stream(method.getParameterTypes()).anyMatch(type -> type == CompanionEntity.class)) {
            return 1;
        }
        if (name.startsWith("emit")) {
            return 2;
        }
        if (name.startsWith("plan")) {
            return 3;
        }
        if (name.startsWith("evaluate") || name.startsWith("optimize") || name.startsWith("select") || name.startsWith("predict")) {
            return 4;
        }
        if (name.startsWith("detect") || name.startsWith("track") || name.startsWith("schedule") || name.startsWith("organize")) {
            return 5;
        }
        return 6;
    }

    private Object[] buildArgs(Class<?>[] parameterTypes, CompanionEntity companion, long currentTick) {
        Object[] args = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            args[i] = defaultValue(parameterTypes[i], companion, currentTick);
        }
        return args;
    }

    private Object defaultValue(Class<?> type, CompanionEntity companion, long currentTick) {
        if (type == CompanionEntity.class) {
            return companion;
        }
        if (type == long.class || type == Long.class) {
            return currentTick;
        }
        if (type == int.class || type == Integer.class) {
            return Math.max(0, (int) Math.floorMod(currentTick, 64L));
        }
        if (type == boolean.class || type == Boolean.class) {
            return Boolean.FALSE;
        }
        if (type == double.class || type == Double.class) {
            return 0.0D;
        }
        if (type == float.class || type == Float.class) {
            return 0.0F;
        }
        if (type == String.class) {
            return "integrator";
        }
        if (type == BlockPos.class) {
            return companion == null ? BlockPos.ORIGIN : companion.getBlockPos();
        }
        if (type == ItemStack.class) {
            return ItemStack.EMPTY;
        }
        if (type == ServerWorld.class) {
            return companion != null && companion.getWorld() instanceof ServerWorld world ? world : null;
        }
        if (type == ServerPlayerEntity.class) {
            return companion == null ? null : companion.getOwnerPlayer();
        }
        if (type == java.util.List.class || List.class.isAssignableFrom(type)) {
            return List.of();
        }
        if (type == java.util.Map.class || Map.class.isAssignableFrom(type)) {
            return Map.of();
        }
        if (type == java.util.Set.class || Set.class.isAssignableFrom(type)) {
            return Set.of();
        }
        if (type == java.util.UUID.class) {
            return companion == null ? new java.util.UUID(0L, 0L) : companion.getUuid();
        }
        if (type.isArray()) {
            return Array.newInstance(type.getComponentType(), 0);
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            return constants == null || constants.length == 0 ? null : constants[0];
        }
        if (companion != null && type.isInstance(companion)) {
            return companion;
        }
        if (companion != null && type.isInstance(companion.getWorld())) {
            return companion.getWorld();
        }
        return null;
    }
}
