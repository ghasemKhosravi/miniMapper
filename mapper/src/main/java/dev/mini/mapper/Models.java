package dev.mini.mapper;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

final class Models {
    record Property(String key, Field field) {
    }

    private final Map<Class<?>, List<Property>> cache = new ConcurrentHashMap<>();

    List<Property> properties(Class<?> type) {
        return cache.computeIfAbsent(type, Models::inspect);
    }

    private static List<Property> inspect(Class<?> type) {
        var names = new HashSet<String>();
        var result = new ArrayList<Property>();
        for (Class<?> c = type; c != Object.class && c != null; c = c.getSuperclass()) {
            Stream.of(c.getDeclaredFields())
                    .filter(Models::included)
                    .sorted(Comparator.comparing(Field::getName))
                    .map(Models::property)
                    .forEach(p -> {
                        if (!names.add(p.key())) {
                            throw new IllegalArgumentException("Duplicate field key: " + p.key());
                        }
                        result.add(p);
                    });
        }
        return List.copyOf(result);
    }

    private static boolean included(Field field) {
        int flags = field.getModifiers();
        return !Modifier.isStatic(flags) && !Modifier.isTransient(flags)
                && !field.isSynthetic() && !field.isAnnotationPresent(MapIgnore.class);
    }

    private static Property property(Field field) {
        String key = Optional.ofNullable(field.getAnnotation(MapName.class))
                .map(MapName::value).orElse(field.getName());
        if (key.isBlank() || !field.trySetAccessible()) {
            throw new IllegalArgumentException("Invalid name or inaccessible field: " + field);
        }
        return new Property(key, field);
    }

    static Object instantiate(Class<?> type) throws ReflectiveOperationException {
        var constructor = type.getDeclaredConstructor();
        if (!constructor.trySetAccessible()) {
            throw new IllegalAccessException("Cannot access constructor of " + type);
        }
        return constructor.newInstance();
    }
}
