package dev.aicompanion.mod.testutil;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;

import net.bytebuddy.agent.ByteBuddyAgent;

public final class MinecraftBootstrapHelper {
    private static boolean bootstrapped;

    private MinecraftBootstrapHelper() {
    }

    public static synchronized void ensureBootstrapped() {
        if (bootstrapped) {
            return;
        }
        widenRegistryAccess();
        invokeNoArgStatic("net.minecraft.SharedConstants", "createGameVersion");
        invokeNoArgStatic("net.minecraft.Bootstrap", "initialize");
        bootstrapped = true;
    }

    /**
     * Fabric Loader normally widens access to package-private and protected methods across
     * the Minecraft codebase. In plain JUnit we use byte-buddy-agent + ASM to install a
     * class file transformer that makes all methods and fields in net.minecraft public,
     * matching what Fabric's access-widener system provides at runtime.
     */
    private static void widenRegistryAccess() {
        try {
            Instrumentation inst = ByteBuddyAgent.install();
            inst.addTransformer(new AccessWidenerTransformer(), true);
        } catch (Exception ignored) {
            // Best effort: if the agent can't install, tests needing MC registry will fail.
        }
    }

    private static final class AccessWidenerTransformer implements ClassFileTransformer {
        @Override
        public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                                ProtectionDomain protectionDomain, byte[] classfileBuffer) {
            if (className == null || !className.startsWith("net/minecraft/")) {
                return null;
            }
            return widenAccess(classfileBuffer);
        }

        /**
         * Make all methods, fields, and the class itself public in the given bytecode.
         * This mirrors what Fabric's access-widener does at load time.
         */
        private static byte[] widenAccess(byte[] bytecode) {
            try {
                org.objectweb.asm.ClassReader reader = new org.objectweb.asm.ClassReader(bytecode);
                org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(reader, 0);
                reader.accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9, writer) {
                    @Override
                    public void visit(int version, int access, String name, String signature,
                                      String superName, String[] interfaces) {
                        super.visit(version, makePublic(access), name, signature, superName, interfaces);
                    }

                    @Override
                    public org.objectweb.asm.FieldVisitor visitField(int access, String name, String descriptor,
                                                                      String signature, Object value) {
                        return super.visitField(makePublic(access), name, descriptor, signature, value);
                    }

                    @Override
                    public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String descriptor,
                                                                       String signature, String[] exceptions) {
                        return super.visitMethod(makePublic(access), name, descriptor, signature, exceptions);
                    }

                    private int makePublic(int access) {
                        return (access & ~(org.objectweb.asm.Opcodes.ACC_PRIVATE
                            | org.objectweb.asm.Opcodes.ACC_PROTECTED))
                            | org.objectweb.asm.Opcodes.ACC_PUBLIC;
                    }
                }, 0);
                return writer.toByteArray();
            } catch (Exception e) {
                return null;
            }
        }
    }

    private static void invokeNoArgStatic(String className, String methodName) {
        try {
            Class<?> type = Class.forName(className);
            type.getMethod(methodName).invoke(null);
        } catch (ReflectiveOperationException ignored) {
            // Test helper only: if bootstrap methods move between versions, the test will surface remaining issues.
        }
    }
}
