package dev.aicompanion.mod.runtime;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.build.MaterialPalette;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ReflectiveSubsystemSupport {
    private static final List<String> CANDIDATE_METHODS = List.of(
        "tick",
        "update",
        "refresh",
        "maintain",
        "optimize",
        "validate",
        "verify",
        "analyze",
        "score",
        "track",
        "report",
        "generate",
        "build",
        "plan"
    );
    private static final Object UNSUPPORTED = new Object();

    private ReflectiveSubsystemSupport() {
    }

    public static List<SubsystemEntry> entries(String packageName, String... simpleNames) {
        List<SubsystemEntry> entries = new ArrayList<>();
        if (simpleNames == null) {
            return List.of();
        }
        String prefix = packageName == null || packageName.isBlank() ? "" : packageName + ".";
        for (String simpleName : simpleNames) {
            if (simpleName == null || simpleName.isBlank()) {
                continue;
            }
            entries.add(resolve(prefix + simpleName));
        }
        return List.copyOf(entries);
    }

    @SafeVarargs
    public static List<List<SubsystemEntry>> staggeredBuckets(int cycleCount, List<SubsystemEntry>... groups) {
        int safeCycles = Math.max(1, cycleCount);
        List<SubsystemEntry> flattened = new ArrayList<>();
        if (groups != null) {
            for (List<SubsystemEntry> group : groups) {
                if (group != null) {
                    flattened.addAll(group);
                }
            }
        }
        List<List<SubsystemEntry>> buckets = new ArrayList<>(safeCycles);
        for (int index = 0; index < safeCycles; index++) {
            buckets.add(new ArrayList<>());
        }
        for (int index = 0; index < flattened.size(); index++) {
            buckets.get(index % safeCycles).add(flattened.get(index));
        }
        List<List<SubsystemEntry>> immutable = new ArrayList<>(safeCycles);
        for (List<SubsystemEntry> bucket : buckets) {
            immutable.add(List.copyOf(bucket));
        }
        return List.copyOf(immutable);
    }

    public static void tickBucket(List<List<SubsystemEntry>> buckets, long currentTick, Object... contexts) {
        if (buckets == null || buckets.isEmpty()) {
            return;
        }
        int bucketIndex = (int) (Math.floorDiv(Math.max(0L, currentTick), 20L) % buckets.size());
        for (SubsystemEntry entry : buckets.get(bucketIndex)) {
            try {
                invoke(entry, currentTick, contexts);
            } catch (Exception ex) {
                AiCompanionMod.LOGGER.debug("tickBucket failed for {}: {}", entry.className(), ex.getMessage(), ex);
            }
        }
    }

    public static void invoke(SubsystemEntry entry, long currentTick, Object... contexts) {
        if (entry == null || entry.type() == null) {
            return;
        }
        Method method = selectMethod(entry.type());
        if (method == null) {
            return;
        }
        Object[] args = resolveArguments(method.getParameterTypes(), currentTick, contexts);
        if (args == null) {
            return;
        }
        try {
            method.setAccessible(true);
            Object receiver = Modifier.isStatic(method.getModifiers()) ? null : entry.instance();
            if (receiver == null && !Modifier.isStatic(method.getModifiers())) {
                return;
            }
            method.invoke(receiver, args);
        } catch (Exception ex) {
            AiCompanionMod.LOGGER.debug("Reflective invoke failed for {}.{}: {}", entry.className(), method.getName(), ex.getMessage(), ex);
        }
    }

    private static SubsystemEntry resolve(String className) {
        try {
            Class<?> type = Class.forName(className);
            Object instance = null;
            try {
                instance = type.getDeclaredConstructor().newInstance();
            } catch (Exception ex) {
                AiCompanionMod.LOGGER.debug("Failed to instantiate {}: {}", className, ex.getMessage());
            }
            return new SubsystemEntry(className, type, instance);
        } catch (Exception ex) {
            AiCompanionMod.LOGGER.debug("Failed to resolve class {}: {}", className, ex.getMessage());
            return new SubsystemEntry(className, null, null);
        }
    }

    private static Method selectMethod(Class<?> type) {
        if (type == null) {
            return null;
        }
        List<Method> methods = new ArrayList<>();
        for (Method method : type.getMethods()) {
            if (CANDIDATE_METHODS.contains(method.getName())) {
                methods.add(method);
            }
        }
        for (Method method : type.getDeclaredMethods()) {
            if (CANDIDATE_METHODS.contains(method.getName()) && !methods.contains(method)) {
                methods.add(method);
            }
        }
        methods.sort(
            Comparator.<Method, Integer>comparing(method -> CANDIDATE_METHODS.indexOf(method.getName()))
                .thenComparing(Comparator.comparingInt(Method::getParameterCount).reversed())
        );
        for (Method method : methods) {
            if (supports(method.getParameterTypes())) {
                return method;
            }
        }
        return null;
    }

    private static boolean supports(Class<?>[] parameterTypes) {
        if (parameterTypes == null) {
            return true;
        }
        for (Class<?> parameterType : parameterTypes) {
            if (defaultValue(parameterType, 0L, new Object[0]) == UNSUPPORTED) {
                return false;
            }
        }
        return true;
    }

    private static Object[] resolveArguments(Class<?>[] parameterTypes, long currentTick, Object... contexts) {
        Object[] args = new Object[parameterTypes.length];
        for (int index = 0; index < parameterTypes.length; index++) {
            Object value = defaultValue(parameterTypes[index], currentTick, contexts);
            if (value == UNSUPPORTED) {
                return null;
            }
            args[index] = value;
        }
        return args;
    }

    private static Object defaultValue(Class<?> parameterType, long currentTick, Object... contexts) {
        if (parameterType == null) {
            return UNSUPPORTED;
        }
        if (contexts != null) {
            for (Object context : contexts) {
                if (context != null && parameterType.isAssignableFrom(context.getClass())) {
                    return context;
                }
            }
        }
        if (parameterType == long.class || parameterType == Long.class) {
            return currentTick;
        }
        if (parameterType == int.class || parameterType == Integer.class) {
            return (int) Math.max(0L, currentTick);
        }
        if (parameterType == boolean.class || parameterType == Boolean.class) {
            return false;
        }
        if (parameterType == double.class || parameterType == Double.class) {
            return 0.0D;
        }
        if (parameterType == float.class || parameterType == Float.class) {
            return 0.0F;
        }
        if (parameterType == String.class) {
            return "";
        }
        if (parameterType == BlockPos.class) {
            return BlockPos.ORIGIN;
        }
        if (parameterType == Direction.class) {
            return Direction.SOUTH;
        }
        if (parameterType == NbtCompound.class) {
            return new NbtCompound();
        }
        if (parameterType == ItemStack.class) {
            return ItemStack.EMPTY;
        }
        if (Collection.class.isAssignableFrom(parameterType)) {
            return List.of();
        }
        if (parameterType == List.class) {
            return List.of();
        }
        if (parameterType == Set.class) {
            return Set.of();
        }
        if (parameterType == Map.class) {
            return Map.of();
        }
        if (parameterType == Optional.class) {
            return Optional.empty();
        }
        if (parameterType.isArray()) {
            return java.lang.reflect.Array.newInstance(parameterType.componentType(), 0);
        }
        if (parameterType == MaterialPalette.class) {
            return MaterialPalette.ofStyle("");
        }
        if (parameterType.isEnum()) {
            Object[] constants = parameterType.getEnumConstants();
            return constants != null && constants.length > 0 ? constants[0] : UNSUPPORTED;
        }
        return UNSUPPORTED;
    }

    public record SubsystemEntry(String className, Class<?> type, Object instance) {}
}
