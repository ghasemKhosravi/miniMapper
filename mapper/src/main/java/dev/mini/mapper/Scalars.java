package dev.mini.mapper;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.*;
import java.util.*;

final class Scalars {
    private static final Set<Class<?>> TYPES = Set.of(
            String.class, Boolean.class, Character.class, Byte.class, Short.class, Integer.class,
            Long.class, Double.class, Float.class, BigInteger.class, BigDecimal.class,
            UUID.class, LocalDate.class, LocalDateTime.class, Instant.class);

    static boolean supports(Class<?> type) {
        return type.isPrimitive() || type.isEnum() || TYPES.contains(type);
    }

    static Object write(Object value) {
        return switch (value) {
            case Enum<?> e -> e.name();
            case Number n -> n;
            case Boolean b -> b;
            default -> value.toString();
        };
    }

    static Object read(Object value, Class<?> type) {
        if (type.isInstance(value)) return value;
        if (!supports(value.getClass()) && !(value instanceof Enum<?>)) {
            throw new IllegalArgumentException("Expected a scalar value");
        }
        String text = write(value).toString();
        if (type == String.class) return text;
        if (type == UUID.class) return UUID.fromString(text);
        if (type == LocalDate.class) return LocalDate.parse(text);
        if (type == LocalDateTime.class) return LocalDateTime.parse(text);
        if (type == Instant.class) return Instant.parse(text);
        if (type.isEnum()) {
            return Arrays.stream(type.getEnumConstants())
                    .filter(e -> ((Enum<?>) e).name().equals(text))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown enum constant"));
        }
        if (type == boolean.class || type == Boolean.class) {
            if ("true".equalsIgnoreCase(text)) return true;
            if ("false".equalsIgnoreCase(text)) return false;
            throw new IllegalArgumentException("Expected true or false");
        }
        if (type == char.class || type == Character.class) {
            if (text.length() == 1) return text.charAt(0);
            throw new IllegalArgumentException("Expected one character");
        }
        if (type == float.class || type == Float.class) {
            float result = Float.parseFloat(text);
            if (Float.isFinite(result) || value instanceof Float) return result;
            throw new IllegalArgumentException("Out of float range");
        }
        if (type == double.class || type == Double.class) {
            double result = Double.parseDouble(text);
            if (Double.isFinite(result) || value instanceof Double) return result;
            throw new IllegalArgumentException("Out of double range");
        }
        var number = new BigDecimal(text);
        if (type == BigDecimal.class) return number;
        if (type == BigInteger.class) return number.toBigIntegerExact();
        if (type == int.class || type == Integer.class) return number.intValueExact();
        if (type == long.class || type == Long.class) return number.longValueExact();
        if (type == short.class || type == Short.class) return number.shortValueExact();
        if (type == byte.class || type == Byte.class) return number.byteValueExact();
        throw new IllegalArgumentException("Unsupported type " + type);
    }
}
