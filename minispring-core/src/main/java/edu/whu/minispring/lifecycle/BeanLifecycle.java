package edu.whu.minispring.lifecycle;

import edu.whu.minispring.annotation.Destroy;
import edu.whu.minispring.annotation.Init;
import edu.whu.minispring.exception.BeanException;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** 校验并调用 Bean 原始对象上的生命周期方法。 */
public final class BeanLifecycle {
    private BeanLifecycle() {
    }

    public static void initialize(String name, Object target) {
        invoke(name, target, Init.class);
    }

    public static void destroy(String name, Object target) {
        invoke(name, target, Destroy.class);
    }

    private static void invoke(String name, Object target, Class<? extends Annotation> annotation) {
        Method callback = findCallback(name, target.getClass(), annotation);
        if (callback == null) {
            return;
        }

        Object receiver = Modifier.isStatic(callback.getModifiers()) ? null : target;
        String description = describe(name, annotation, callback);
        try {
            if (!callback.canAccess(receiver) && !callback.trySetAccessible()) {
                throw new BeanException(description + " is not accessible");
            }
            callback.invoke(receiver);
        } catch (InvocationTargetException failure) {
            throw new BeanException(description + " failed", failure.getCause());
        } catch (IllegalAccessException failure) {
            throw new BeanException(description + " failed", failure);
        }
    }

    private static Method findCallback(String name, Class<?> type, Class<? extends Annotation> annotation) {
        // getMethods 只返回 public 方法，单独检查误标在非 public 方法上的注解。
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers()) && isCallback(method, annotation)) {
                    throw invalidSignature(name, annotation, method);
                }
            }
        }

        Method callback = null;
        for (Method method : type.getMethods()) {
            if (!isCallback(method, annotation)) {
                continue;
            }
            if (method.getParameterCount() != 0 || method.getReturnType() != void.class) {
                throw invalidSignature(name, annotation, method);
            }
            if (callback != null) {
                throw new BeanException("Bean '" + name + "' has multiple @" + annotation.getSimpleName()
                        + " methods (" + callback.getName() + ", " + method.getName() + ")");
            }
            callback = method;
        }
        return callback;
    }

    private static boolean isCallback(Method method, Class<? extends Annotation> annotation) {
        return !method.isSynthetic() && method.isAnnotationPresent(annotation);
    }

    private static BeanException invalidSignature(String name, Class<? extends Annotation> annotation, Method method) {
        return new BeanException(describe(name, annotation, method) + " must be public, no-argument and void");
    }

    private static String describe(String name, Class<? extends Annotation> annotation, Method method) {
        return "Bean '" + name + "' @" + annotation.getSimpleName() + " method " + method.getName();
    }
}
