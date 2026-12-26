package com.radiologistics.create.devtest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DevArgs {
    private DevArgs() {
    }

    public static Map<String, String> parse(String raw) {
        Map<String, String> out = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) return out;
        for (String part : raw.split("[,;]")) {
            int eq = part.indexOf('=');
            if (eq <= 0) continue;
            out.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
        }
        return out;
    }

    public static Map<String, String> fromSystem() {
        return parse(System.getProperty("radiologistics.devtest.args", ""));
    }

    public static int apply(Object target, Map<String, String> args) {
        int applied = 0;
        for (Field field : target.getClass().getFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            String value = args.get(field.getName());
            if (value == null) continue;
            try {
                if (field.getType() == double.class) field.setDouble(target, Double.parseDouble(value));
                else if (field.getType() == int.class) field.setInt(target, (int) Math.round(Double.parseDouble(value)));
                else if (field.getType() == boolean.class) field.setBoolean(target, Boolean.parseBoolean(value));
                else if (field.getType() == String.class) field.set(target, value);
                else continue;
                applied++;
            } catch (ReflectiveOperationException | NumberFormatException e) {
                FlightRecorder.LOG.warn("[args] cannot apply {}={}: {}", field.getName(), value, e.toString());
            }
        }
        return applied;
    }
}
