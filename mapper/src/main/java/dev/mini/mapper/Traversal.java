package dev.mini.mapper;

import java.util.*;

abstract class Traversal {
    final Models models;
    final Map<Class<?>, Converter<?>> converters;
    private final Set<Object> active = Collections.newSetFromMap(new IdentityHashMap<>());

    Traversal(Models models, Map<Class<?>, Converter<?>> converters) {
        this.models = models;
        this.converters = converters;
    }

    @FunctionalInterface
    interface Operation<T> {
        T run() throws ReflectiveOperationException;
    }

    // Only track ancestors. Two sibling fields may legitimately share the same instance.
    final <T> T visit(Object value, String path, String action, Operation<T> operation) {
        if (!active.add(value)) throw new MappingException(path, "Cyclic reference");
        try {
            return operation.run();
        } catch (MappingException ex) {
            throw ex;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            throw new MappingException(path, action + " (" + ex.getMessage() + ")", ex);
        } finally {
            active.remove(value);
        }
    }
}
