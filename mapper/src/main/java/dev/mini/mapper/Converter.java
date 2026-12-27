package dev.mini.mapper;

import java.util.Objects;
import java.util.function.Function;

/**
 * An exact-type, bidirectional text representation for a scalar value.
 */
public record Converter<T>(Class<T> type, Function<T, String> encode, Function<String, T> decode) {
    public Converter {
        Objects.requireNonNull(type);
        Objects.requireNonNull(encode);
        Objects.requireNonNull(decode);
    }

    String write(Object value) {
        return Objects.requireNonNull(encode.apply(type.cast(value)));
    }

    T read(String text) {
        return Objects.requireNonNull(type.cast(decode.apply(text)));
    }
}
