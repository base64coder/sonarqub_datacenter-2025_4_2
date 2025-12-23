package com.dtc.web;

import net.bytebuddy.agent.builder.AgentBuilder;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.implementation.MethodDelegation;
import net.bytebuddy.implementation.bind.annotation.Origin;
import net.bytebuddy.implementation.bind.annotation.RuntimeType;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.utility.JavaModule;

import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.lang.reflect.Method;

public class ForceReturnTrueInterceptor {

    /**
     * Standard Java Agent premain method (loaded via -javaagent parameter when jar
     * starts)
     *
     * This is the entry method automatically called by JVM at startup, suitable
     * for:
     * - Automatically loading interceptor when jar starts
     * - No need to modify application code
     * - Production environment deployment
     * - Need to intercept before class loading
     *
     * Usage:
     * java -javaagent:bytebuddy-interceptor-1.0.0.jar com.your.MainClass
     *
     * Or use fat jar with dependencies:
     * java -javaagent:bytebuddy-interceptor-1.0.0-shaded.jar com.your.MainClass
     *
     * @param agentArgs agent arguments (optional, passed from -javaagent:jar=args)
     * @param inst      Instrumentation instance provided by JVM
     */
    /**
     * premain method: loaded via -javaagent parameter when JVM starts
     */
    public static void premain(String agentArgs, Instrumentation inst) {
        System.out.println("========================================");
        System.out.println("ByteBuddy Agent Started (premain)");
        System.out.println("Target Class Patterns:");
        System.out.println("  - com.sonarsource.J.q.C");
        System.out.println("  - com.sonarsource.J.$.C.W");
        System.out.println("  - com.sonarsource.J.*.C (other variants)");
        System.out.println("Method Signature: boolean method(f, byte[])");
        System.out.println("Target Methods: m8527, m8528 (dynamically generated method names)");
        System.out.println("========================================\n");

        installAgent(inst, "premain");

        // Try to retransform already loaded classes (multiple possible class names)
        String[] possibleClassNames = {
                "com.sonarsource.J.q.C",
                "com.sonarsource.J.$.C.W"
        };

        for (String className : possibleClassNames) {
            try {
                Class<?> targetClass = Class.forName(className);
                System.out.println(
                        "[Agent] Target class already loaded: " + className + ", attempting to retransform...");
                inst.retransformClasses(targetClass);
                System.out.println("[Agent] ✓ Class retransformation completed: " + className);
            } catch (ClassNotFoundException e) {
                // Class not loaded, continue to next
            } catch (UnmodifiableClassException e) {
                System.err
                        .println("[Agent] Warning: Unable to retransform class " + className + " - " + e.getMessage());
            } catch (Exception e) {
                System.err.println("[Agent] Error during retransformation: " + className + " - " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * agentmain method: supports runtime attach (for already running JVM)
     */
    public static void agentmain(String agentArgs, Instrumentation inst) {
        System.out.println("========================================");
        System.out.println("ByteBuddy Agent Started (agentmain - runtime attach)");
        System.out.println("Target Class Patterns:");
        System.out.println("  - com.sonarsource.J.q.C");
        System.out.println("  - com.sonarsource.J.$.C.W");
        System.out.println("  - com.sonarsource.J.*.C (other variants)");
        System.out.println("Method Signature: boolean method(f, byte[])");
        System.out.println("Target Methods: m8527, m8528 (dynamically generated method names)");
        System.out.println("========================================\n");

        installAgent(inst, "agentmain");

        // Try to retransform already loaded classes (multiple possible class names)
        String[] possibleClassNames = {
                "com.sonarsource.J.q.C",
                "com.sonarsource.J.$.C.W"
        };

        for (String className : possibleClassNames) {
            try {
                Class<?> targetClass = Class.forName(className);
                System.out.println(
                        "[Agent] Target class already loaded: " + className + ", attempting to retransform...");
                inst.retransformClasses(targetClass);
                System.out.println("[Agent] ✓ Class retransformation completed: " + className);
            } catch (ClassNotFoundException e) {
                // Class not loaded, continue to next
            } catch (UnmodifiableClassException e) {
                System.err
                        .println("[Agent] Warning: Unable to retransform class " + className + " - " + e.getMessage());
            } catch (Exception e) {
                System.err.println("[Agent] Error during retransformation: " + className + " - " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Core logic for installing Agent
     */
    private static void installAgent(Instrumentation inst, String mode) {
        try {
            // Use AgentBuilder to automatically intercept when classes are loaded
            // Match multiple possible class name patterns:
            // 1. com.sonarsource.J.q.C (original target)
            // 2. com.sonarsource.J.$.C.W (actual class name seen from error stack)
            // 3. Other possible variants
            new AgentBuilder.Default()
                    .type(ElementMatchers.named("com.sonarsource.J.q.C")
                            .or(ElementMatchers.named("com.sonarsource.J.$.C.W"))
                            .or(ElementMatchers.nameMatches("com\\.sonarsource\\.J\\.[^.]+\\.[CW](\\.[W])?")))
                    .transform((builder, type, classLoader, module, protectionDomain) -> {
                        String className = type.getName();
                        System.out.println("[Agent] [" + mode + "] Intercepting class: " + className);
                        System.out.println("[Agent] ClassLoader: "
                                + (classLoader != null ? classLoader.getClass().getName() : "Bootstrap"));

                        // Prefer argument count matching because method names are obfuscated
                        // Match all methods that return boolean and accept 2 arguments
                        System.out.println(
                                "[Agent] Using argument count matching: return type boolean, argument count 2");

                        // Also try to match specific f class type (if available)
                        Class<?> fClass = null;
                        String[] possibleFClassNames = {
                                "com.sonarsource.J.q.f",
                                "com.sonarsource.J.$.f",
                                "com.sonarsource.J.$.C.f"
                        };

                        for (String fClassName : possibleFClassNames) {
                            try {
                                fClass = classLoader.loadClass(fClassName);
                                System.out.println("[Agent] Successfully loaded parameter type: " + fClass.getName() +
                                        ", will match both specific type and argument count");
                                break;
                            } catch (ClassNotFoundException e) {
                                // Continue to next
                            }
                        }

                        // Special handling for com.sonarsource.J.$.C.W - match ALL boolean methods
                        // For other classes, match boolean methods with 2 arguments
                        if (className.equals("com.sonarsource.J.$.C.W")) {
                            System.out.println(
                                    "[Agent] Special handling for com.sonarsource.J.$.C.W - matching ALL boolean methods (any arguments)");
                            return builder
                                    .method(ElementMatchers.returns(boolean.class))
                                    .intercept(MethodDelegation.to(AlwaysTrueInterceptor.class));
                        } else {
                            // Use argument count matching (more lenient, suitable for obfuscated method
                            // names)
                            // Match all methods that return boolean and accept 2 arguments
                            System.out.println("[Agent] Setting up method interception for class: " + className);
                            return builder
                                    .method(ElementMatchers.returns(boolean.class)
                                            .and(ElementMatchers.takesArguments(2))
                                            .and(ElementMatchers.isPublic()
                                                    .or(ElementMatchers.isPackagePrivate())
                                                    .or(ElementMatchers.isProtected())))
                                    .intercept(MethodDelegation.to(AlwaysTrueInterceptor.class));
                        }
                    })
                    .with(new AgentBuilder.Listener.Adapter() {
                        @Override
                        public void onTransformation(TypeDescription typeDescription,
                                ClassLoader classLoader,
                                JavaModule module,
                                boolean loaded,
                                DynamicType dynamicType) {
                            System.out.println("[Agent] ✓ Class transformed: " + typeDescription.getName() +
                                    " (loaded: " + loaded + ")");

                            // Print intercepted method information
                            if (dynamicType != null) {
                                System.out.println("[Agent]   Transformed class bytecode size: " +
                                        (dynamicType.getBytes() != null ? dynamicType.getBytes().length : 0)
                                        + " bytes");

                                String className = typeDescription.getName();

                                // Print all methods that match our criteria
                                if (className.equals("com.sonarsource.J.$.C.W")) {
                                    // For com.sonarsource.J.$.C.W, print ALL methods for debugging
                                    System.out.println("[Agent]   All methods in class com.sonarsource.J.$.C.W:");
                                    typeDescription.getDeclaredMethods().forEach(method -> {
                                        System.out.println("[Agent]     Method: " + method.getName() + " - " +
                                                method.getDescriptor() + " (return: " +
                                                method.getReturnType().getTypeName() + ", args: " +
                                                method.getParameters().size() + ")");
                                    });

                                    // Then print boolean methods
                                    System.out
                                            .println("[Agent]   Methods matching criteria (boolean return, any args):");
                                    typeDescription.getDeclaredMethods()
                                            .filter(ElementMatchers.returns(boolean.class))
                                            .forEach(method -> {
                                                System.out.println("[Agent]     ✓ Intercepted method: " +
                                                        method.getName() + " - " + method.getDescriptor());
                                            });
                                } else {
                                    // For other classes, match boolean methods with 2 args
                                    System.out.println("[Agent]   Methods matching criteria (boolean return, 2 args):");
                                    typeDescription.getDeclaredMethods()
                                            .filter(ElementMatchers.returns(boolean.class)
                                                    .and(ElementMatchers.takesArguments(2)))
                                            .forEach(method -> {
                                                System.out.println("[Agent]     ✓ Intercepted method: " +
                                                        method.getName() + " - " + method.getDescriptor());
                                            });
                                }
                            }
                        }

                        @Override
                        public void onIgnored(TypeDescription typeDescription,
                                ClassLoader classLoader,
                                JavaModule module,
                                boolean loaded) {
                            System.out.println("[Agent] Class ignored (no match): " + typeDescription.getName());
                        }

                        @Override
                        public void onError(String typeName,
                                ClassLoader classLoader,
                                JavaModule module,
                                boolean loaded,
                                Throwable throwable) {
                            System.err.println(
                                    "[Agent] ✗ Transformation error: " + typeName + " - " + throwable.getMessage());
                            throwable.printStackTrace();
                        }
                    })
                    .installOn(inst);

            System.out.println("✓ Agent installation completed, all methods matching the signature will return true");
            System.out.println("  Interceptor will automatically take effect when matching classes are loaded");
            System.out.println("  Matching conditions:");
            System.out.println("    - Class name: com.sonarsource.J.*.C or com.sonarsource.J.*.C.W");
            System.out.println("    - Method: return type boolean, parameters (f, byte[]) or (?, byte[])\n");
        } catch (Exception e) {
            System.err.println("✗ Agent installation failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Interceptor: Always returns true
     */
    public static class AlwaysTrueInterceptor {
        @RuntimeType
        public static boolean intercept(@Origin Method method) {
            String className = method.getDeclaringClass().getName();
            String methodName = method.getName();
            System.out.println("========================================");
            System.out.println("[INTERCEPTED] Method call intercepted!");
            System.out.println("  Class: " + className);
            System.out.println("  Method: " + methodName);
            System.out.println("  Signature: " + method.toString());
            System.out.println("  Forcing return value: true");
            System.out.println("========================================");
            return true;
        }
    }
}
