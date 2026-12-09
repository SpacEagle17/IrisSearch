package com.spaceagle17.irissearch;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ReflectionUtils {

    public static boolean checkClassExists(String className) {
        try {
            String resourceName = className.replace('.', '/') + ".class";
            return ReflectionUtils.class.getClassLoader().getResource(resourceName) != null;
        } catch (Exception e) {
            return false;
        }
    }

    public static Object getFieldValue(Object target, String fieldName) {
        Object instance = (target instanceof String || target instanceof Class<?>) ? null : target;
        Field field = getField(target, fieldName);
        if (field == null) return null;
        try {
            return field.get(instance);
        } catch (Exception e) {
            return null;
        }
    }

    /*
     * Retrieves a Field object for the specified field name from the target object or class.
     */
    public static Field getField(Object target, String fieldName) {
        Class<?> clazz;
        try {
            if (target instanceof String) {
                clazz = Class.forName((String) target);
            } else if (target instanceof Class<?>) {
                clazz = (Class<?>) target;
            } else if (target != null) {
                clazz = target.getClass();
            } else {
                return null;
            }

            while (clazz != null) {
                try {
                    Field field = clazz.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException e) {
                    clazz = clazz.getSuperclass();
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    /**
     * Returns the first field found under any of the given names, checking the class and then its superclasses.
     * Useful when the same field has different names depending on mapping state (named vs. intermediary vs. SRG).
     *
     * @param declaringClass the class to start searching from
     * @param fieldNames     candidate field names, in priority order
     * @return the first resolvable field, already made accessible
     * @throws NoSuchFieldException if none of the candidates resolve
     */
    public static Field tryFields(Class<?> declaringClass, String... fieldNames) throws NoSuchFieldException {
        for (Class<?> clazz = declaringClass; clazz != null; clazz = clazz.getSuperclass()) {
            for (String fieldName : fieldNames) {
                try {
                    Field field = clazz.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException ignored) {
                }
            }
        }
        throw new NoSuchFieldException(declaringClass.getName() + ": none of " + String.join(", ", fieldNames));
    }

    /**
     * Sets the value of a field in an object by its name.
     * @param target The object containing the field.
     * @param fieldName The name of the field.
     * @param value The value to set.
     * @return True if the field was found and set, false otherwise.
     */
    public static boolean setFieldValue(Object target, String fieldName, Object value) {
        Class<?> clazz;
        Object instance = target;
        try {
            if (target instanceof String) {
                clazz = Class.forName((String) target);
                instance = null;
            } else if (target instanceof Class<?>) {
                clazz = (Class<?>) target;
                instance = null;
            } else {
                clazz = target.getClass();
            }

            while (clazz != null) {
                try {
                    Field field = clazz.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    field.set(instance, value);
                    return true;
                } catch (NoSuchFieldException e) {
                    clazz = clazz.getSuperclass();
                }
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    /**
     * Finds and retrieves the value of a field inside an object by its class type name.
     */
    public static Object getFieldByType(Object target, String typeClassName) {
        if (target == null) return null;
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            for (Field field : clazz.getDeclaredFields()) {
                if (field.getType().getName().equals(typeClassName)) {
                    try {
                        field.setAccessible(true);
                        return field.get(target);
                    } catch (Exception ignored) {}
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    public static Method findMethod(Class<?> clazz, String methodName, Class<?>... paramTypes) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                Method method = c.getDeclaredMethod(methodName, paramTypes);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    /**
     * Safely executes static or instance methods across runtime class variants.
     */
    public static Object invokeMethod(Object target, String methodName, Class<?>[] paramTypes, Object... args) {
        try {
            Class<?> clazz;
            Object instance = target;

            if (target instanceof String) {
                clazz = Class.forName((String) target);
                instance = null;
            } else if (target instanceof Class<?>) {
                clazz = (Class<?>) target;
                instance = null;
            } else {
                clazz = target.getClass();
            }

            Method method = null;
            int iterations = 0; // Failsafe breakout counter
            while (clazz != null && method == null && iterations < 50) {
                iterations++;
                try {
                    if (paramTypes != null) {
                        method = clazz.getDeclaredMethod(methodName, paramTypes);
                    } else {
                        for (Method m : clazz.getDeclaredMethods()) {
                            if (m.getName().equals(methodName) && m.getParameterCount() == (args == null ? 0 : args.length)) {
                                method = m;
                                break;
                            }
                        }
                    }
                } catch (NoSuchMethodException e) {
                    clazz = clazz.getSuperclass();
                }
            }

            if (method != null) {
                method.setAccessible(true);
                return method.invoke(instance, args);
            }
        } catch (Exception ignored) {}
        return null;
    }
}
