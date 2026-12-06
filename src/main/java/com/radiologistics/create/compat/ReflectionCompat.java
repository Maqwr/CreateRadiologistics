package com.radiologistics.create.compat;

import java.lang.reflect.Method;

public final class ReflectionCompat {
    private ReflectionCompat() {}

    public static Method findMethodWithOptionalLeadingParam(Class<?> owner, String name, Class<?>... tail) {
        if (owner == null) return null;
        Method fallback = null;
        for (Method m : owner.getMethods()) {
            if (!m.getName().equals(name)) continue;
            Class<?>[] params = m.getParameterTypes();
            int extra = params.length - tail.length;
            if (extra < 0 || extra > 1) continue;
            boolean match = true;
            for (int i = 0; i < tail.length; i++) {
                if (!params[i + extra].isAssignableFrom(tail[i])) {
                    match = false;
                    break;
                }
            }
            if (!match) continue;
            if (extra == 0) return m;
            if (fallback == null && !params[0].isPrimitive()) fallback = m;
        }
        return fallback;
    }

    public static Object invokeWithOptionalLeadingParam(Method method, Object target, Object... tailArgs) throws ReflectiveOperationException {
        int count = method.getParameterCount();
        Object[] args = new Object[count];
        System.arraycopy(tailArgs, 0, args, count - tailArgs.length, tailArgs.length);
        return method.invoke(target, args);
    }

    public static Object invokePartialTickGetter(Object target, String name, float partialTick) throws ReflectiveOperationException {
        Method withTick = null;
        try {
            withTick = target.getClass().getMethod(name, float.class);
        } catch (NoSuchMethodException ignored) {}
        if (withTick != null) return withTick.invoke(target, partialTick);
        return target.getClass().getMethod(name).invoke(target);
    }
}
