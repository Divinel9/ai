package dev.aicompanion.mod.util;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.relationship.RelationshipState;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import dev.aicompanion.mod.AiCompanionMod;

public final class SubsystemInvocationSupport {
    private static final Set<String> TICK_PRIORITY = Set.of(
        "tick", "process", "evaluate", "track", "record", "comment", "report", "style",
        "detect", "manage", "plan", "analyze", "compose", "respond", "select", "apply",
        "blend", "normalize", "format", "schedule", "sync", "remember", "learn", "resolve"
    );
    private static final Set<String> MESSAGE_PRIORITY = Set.of(
        "process", "respond", "generate", "detect", "normalize", "correct", "resolve", "chain",
        "learn", "filter", "comment", "style", "compose", "analyze", "report"
    );

    private SubsystemInvocationSupport() {
    }

    public static void invokeTick(Object target, CompanionEntity companion, long gameTick) {
        invoke(target, companion, "", gameTick, false);
    }

    public static void invokeMessage(Object target, CompanionEntity companion, String message, long gameTick) {
        invoke(target, companion, message, gameTick, true);
    }

    private static void invoke(Object target, CompanionEntity companion, String message, long gameTick, boolean preferMessage) {
        if (target == null) {
            return;
        }
        Method method = selectMethod(target.getClass(), preferMessage);
        if (method == null) {
            return;
        }
        Object[] args = buildArgs(method.getParameterTypes(), companion, message, gameTick);
        if (args == null) {
            return;
        }
        try {
            method.invoke(target, args);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SubsystemInvocationSupport] Swallowed exception", ignored);
        }
    }

    private static Method selectMethod(Class<?> type, boolean preferMessage) {
        return java.util.Arrays.stream(type.getMethods())
            .filter(method -> Modifier.isPublic(method.getModifiers()))
            .filter(method -> method.getDeclaringClass() != Object.class)
            .filter(method -> supports(method.getParameterTypes()))
            .sorted(Comparator
                .comparingInt((Method method) -> score(method, preferMessage)).reversed()
                .thenComparingInt(method -> method.getParameterCount()).reversed()
                .thenComparing(Method::getName))
            .findFirst()
            .orElse(null);
    }

    private static int score(Method method, boolean preferMessage) {
        String name = method.getName().toLowerCase(Locale.ROOT);
        int score = 0;
        Set<String> priorities = preferMessage ? MESSAGE_PRIORITY : TICK_PRIORITY;
        for (String prefix : priorities) {
            if (name.startsWith(prefix)) {
                score += 10;
                break;
            }
        }
        if (preferMessage && name.contains("message")) {
            score += 6;
        }
        if (!preferMessage && name.contains("tick")) {
            score += 6;
        }
        if (method.getParameterCount() > 0) {
            score += 3;
        }
        return score;
    }

    private static boolean supports(Class<?>[] parameterTypes) {
        for (Class<?> parameterType : parameterTypes) {
            if (!isSupported(parameterType)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isSupported(Class<?> parameterType) {
        return parameterType == CompanionEntity.class
            || parameterType == String.class
            || parameterType == long.class
            || parameterType == Long.class
            || parameterType == int.class
            || parameterType == Integer.class
            || parameterType == boolean.class
            || parameterType == Boolean.class
            || parameterType == double.class
            || parameterType == Double.class
            || parameterType == float.class
            || parameterType == Float.class
            || parameterType == UUID.class
            || parameterType == Vec3d.class
            || parameterType == BlockPos.class
            || parameterType == ServerWorld.class
            || parameterType == World.class
            || parameterType == ServerPlayerEntity.class
            || parameterType == EmotionState.class
            || parameterType == SocialStyle.class
            || parameterType == RelationshipState.class
            || List.class.isAssignableFrom(parameterType)
            || Map.class.isAssignableFrom(parameterType)
            || parameterType.isEnum();
    }

    private static Object[] buildArgs(Class<?>[] parameterTypes, CompanionEntity companion, String message, long gameTick) {
        Object[] args = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            Object value = resolve(parameterTypes[i], companion, message, gameTick);
            if (value == UnsupportedValue.INSTANCE) {
                return null;
            }
            args[i] = value;
        }
        return args;
    }

    private static Object resolve(Class<?> parameterType, CompanionEntity companion, String message, long gameTick) {
        if (parameterType == CompanionEntity.class) {
            return companion;
        }
        if (parameterType == String.class) {
            if (message != null && !message.isBlank()) {
                return message;
            }
            return companion == null || companion.getBehaviorSettings() == null
                ? ""
                : companion.getBehaviorSettings().getLastDialogueContextSummary();
        }
        if (parameterType == long.class || parameterType == Long.class) {
            return gameTick;
        }
        if (parameterType == int.class || parameterType == Integer.class) {
            return (int) (gameTick % Integer.MAX_VALUE);
        }
        if (parameterType == boolean.class || parameterType == Boolean.class) {
            return (gameTick & 1L) == 0L;
        }
        if (parameterType == double.class || parameterType == Double.class) {
            return companion == null ? 0.0D : companion.getHealth();
        }
        if (parameterType == float.class || parameterType == Float.class) {
            return companion == null ? 0.0F : companion.getHealth();
        }
        if (parameterType == UUID.class) {
            return companion == null ? new UUID(0L, 0L) : companion.getUuid();
        }
        if (parameterType == Vec3d.class) {
            return companion == null ? Vec3d.ZERO : companion.getPos();
        }
        if (parameterType == BlockPos.class) {
            return companion == null ? BlockPos.ORIGIN : companion.getBlockPos();
        }
        if (parameterType == ServerWorld.class) {
            return companion != null && companion.getWorld() instanceof ServerWorld serverWorld ? serverWorld : null;
        }
        if (parameterType == World.class) {
            return companion == null ? null : companion.getWorld();
        }
        if (parameterType == ServerPlayerEntity.class) {
            return companion == null ? null : companion.getOwnerPlayer();
        }
        if (parameterType == EmotionState.class) {
            return companion == null || companion.getEmotionController() == null
                ? EmotionState.CALM
                : companion.getEmotionController().getCurrent();
        }
        if (parameterType == SocialStyle.class) {
            return companion == null || companion.getBehaviorSettings() == null
                ? SocialStyle.ADAPTIVE
                : companion.getBehaviorSettings().getSocialStyle();
        }
        if (parameterType == RelationshipState.class) {
            return companion == null ? null : companion.getRelationshipState();
        }
        if (List.class.isAssignableFrom(parameterType)) {
            return List.of();
        }
        if (Map.class.isAssignableFrom(parameterType)) {
            return Map.of();
        }
        if (parameterType.isEnum()) {
            Object[] constants = parameterType.getEnumConstants();
            return constants.length == 0 ? UnsupportedValue.INSTANCE : constants[0];
        }
        return UnsupportedValue.INSTANCE;
    }

    private enum UnsupportedValue {
        INSTANCE
    }
}
