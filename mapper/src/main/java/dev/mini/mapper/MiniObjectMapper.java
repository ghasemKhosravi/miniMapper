package dev.mini.mapper;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reusable mapper for mutable Java objects with a no-argument constructor. */
public final class MiniObjectMapper {
    private final Models models = new Models();
    private final Map<Class<?>, Converter<?>> converters;

    /** Supply thread-safe converters, at most one per exact class. */
    public MiniObjectMapper(Converter<?>... converters) {
        this.converters = Arrays.stream(converters)
                .collect(Collectors.toUnmodifiableMap(Converter::type, Function.identity()));
    }

    /** Serialize a non-null domain object into a fresh field map. */
    public <T> Map<String, Object> toMap(T source) {
        Objects.requireNonNull(source, "source");
        return new Writer(models, converters).root(source);
    }

    /** Restore a trusted model class. Unknown keys are ignored. */
    public <T> T fromMap(Map<String, ?> source, Class<T> target) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        return target.cast(new Reader(models, converters).read(source, target, "$"));
    }
}
