package dev.mini.mapper;

import java.util.*;
import java.util.stream.IntStream;

final class Writer extends Traversal {
    Writer(Models models, Map<Class<?>, Converter<?>> converters) {
        super(models, converters);
    }

    Map<String, Object> root(Object source) {
        if (source instanceof Collection<?> || source instanceof Map<?, ?> || source instanceof Optional<?>
                || source instanceof Enum<?> || Scalars.supports(source.getClass())
                || converters.containsKey(source.getClass())) {
            throw new MappingException("$", "Expected a model at root");
        }
        return visit(source, "$", "Cannot inspect root", () -> fields(source, "$"));
    }

    private Object write(Object value, String path) {
        if (value == null) return null;
        return visit(value, path, "Cannot serialize " + value.getClass().getName(), () -> {
            var converter = converters.get(value.getClass());
            if (converter != null) return converter.write(value);
            if (value instanceof Enum<?> || Scalars.supports(value.getClass())) return Scalars.write(value);
            if (value instanceof Optional<?> optional) return write(optional.orElse(null), path);
            if (value instanceof Collection<?> items) {
                Object[] array = items.toArray();
                return IntStream.range(0, array.length)
                        .mapToObj(i -> write(array[i], path + "[" + i + "]")).toList();
            }
            if (value instanceof Map<?, ?> map) {
                var result = new LinkedHashMap<Object, Object>();
                map.forEach((key, item) -> {
                    Object encoded = write(key, path + "[key]");
                    if (result.containsKey(encoded)) throw new MappingException(path, "Duplicate encoded key");
                    result.put(encoded, write(item, path + "[" + encoded + "]"));
                });
                return result;
            }
            return fields(value, path);
        });
    }

    private Map<String, Object> fields(Object source, String path) throws IllegalAccessException {
        if (source.getClass().isArray()) throw new MappingException(path, "Use List instead of array");
        var result = new LinkedHashMap<String, Object>();
        for (var property : models.properties(source.getClass())) {
            result.put(property.key(), write(property.field().get(source), path + "." + property.key()));
        }
        return result;
    }
}
