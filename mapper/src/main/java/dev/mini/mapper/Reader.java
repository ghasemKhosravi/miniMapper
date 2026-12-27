package dev.mini.mapper;

import java.lang.reflect.*;
import java.util.*;

final class Reader extends Traversal {
    Reader(Models models, Map<Class<?>, Converter<?>> converters) {
        super(models, converters);
    }

    Object read(Object value, Type target, String path) {
        Class<?> raw = switch (target) {
            case Class<?> c -> c;
            case ParameterizedType p -> (Class<?>) p.getRawType();
            default -> throw new MappingException(path, "Unresolved type " + target);
        };
        if (raw == Optional.class) {
            return Optional.ofNullable(read(value, argument(target, 0), path));
        }
        if (value == null) {
            if (raw.isPrimitive()) throw new MappingException(path, "Cannot assign null to " + raw);
            return null;
        }
        return visit(value, path, "Cannot convert to " + target.getTypeName(), () -> {
            if (raw == Object.class) return value;
            var converter = converters.get(raw);
            if (converter != null) return converter.read((String) value);
            if (Scalars.supports(raw)) return Scalars.read(value, raw);
            if (Collection.class.isAssignableFrom(raw)) {
                if (!(value instanceof Collection<?> input)) throw new MappingException(path, "Expected collection");
                var items = collection(raw);
                int i = 0;
                for (Object item : input) {
                    items.add(read(item, argument(target, 0), path + "[" + i++ + "]"));
                }
                return items;
            }
            if (!(value instanceof Map<?, ?> input)) throw new MappingException(path, "Expected map");
            if (Map.class.isAssignableFrom(raw)) {
                var output = map(raw);
                for (var entry : input.entrySet()) {
                    String child = path + "[" + entry.getKey() + "]";
                    Object key = read(entry.getKey(), argument(target, 0), child + ".key");
                    if (output.containsKey(key)) throw new MappingException(child, "Duplicate decoded key");
                    output.put(key, read(entry.getValue(), argument(target, 1), child));
                }
                return output;
            }
            return populate(input, raw, path);
        });
    }

    private Object populate(Map<?, ?> input, Class<?> type, String path) throws ReflectiveOperationException {
        var properties = models.properties(type);
        Object result = Models.instantiate(type);
        for (var property : properties) {
            if (!input.containsKey(property.key())) continue;
            Field field = property.field();
            String child = path + "." + property.key();
            if (Modifier.isFinal(field.getModifiers())) {
                throw new MappingException(child, "Cannot assign final field");
            }
            Object converted = read(input.get(property.key()), field.getGenericType(), child);
            field.set(result, converted);
        }
        return result;
    }

    private static Type argument(Type target, int index) {
        return target instanceof ParameterizedType p ? p.getActualTypeArguments()[index] : Object.class;
    }

    @SuppressWarnings("unchecked")
    private static Collection<Object> collection(Class<?> raw) throws ReflectiveOperationException {
        if (raw == List.class || raw == Collection.class) return new ArrayList<>();
        if (raw == Set.class) return new LinkedHashSet<>();
        return (Collection<Object>) Models.instantiate(raw);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> map(Class<?> raw) throws ReflectiveOperationException {
        if (raw == Map.class) return new LinkedHashMap<>();
        return (Map<Object, Object>) Models.instantiate(raw);
    }
}
