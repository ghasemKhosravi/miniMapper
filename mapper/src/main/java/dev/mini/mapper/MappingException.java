package dev.mini.mapper;

/** A conversion failure with a path relative to the root object. */
public final class MappingException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String path;

    MappingException(String path, String message) {
        this(path, message, null);
    }

    MappingException(String path, String message, Throwable cause) {
        super(path + ": " + message, cause);
        this.path = path;
    }

    public String path() {
        return path;
    }
}
