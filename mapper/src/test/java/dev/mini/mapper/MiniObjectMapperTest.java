package dev.mini.mapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MiniObjectMapperTest {
    private final MiniObjectMapper mapper = new MiniObjectMapper();

    enum State { OPEN, CLOSED }

    static class Base {
        @MapName("user_id") private long id;
        private transient String temporary;
        private static String constant;
    }

    static class User extends Base {
        @MapIgnore
        private String password = "default";
        private int age = 18;
        private String name = "guest";
        private boolean enabled;
        private State state;
        private Optional<LocalDate> birthday = Optional.empty();
        private Map<Integer, List<Set<Item>>> groups;
        private User() {}
    }

    static class Item {
        private BigDecimal price;
    }

    @Test void respectsInheritanceAliasesAndIgnoredFieldsInBothDirections() {
        var user = mapper.fromMap(Map.of("user_id", "42", "password", "override",
                "unknown", true, "state", "OPEN", "enabled", "true"), User.class);
        assertEquals(42, ((Base) user).id);
        assertEquals("default", user.password);
        assertTrue(user.enabled);
        assertEquals(State.OPEN, user.state);
        var map = mapper.toMap(user);
        assertEquals(42L, map.get("user_id"));
        assertEquals("OPEN", map.get("state"));
        assertEquals(Set.of("user_id", "state", "age", "enabled", "name", "birthday", "groups"), map.keySet());
    }

    @Test void missingFieldsRetainDefaultsAndExplicitNullClearsReferences() {
        var input = new HashMap<String, Object>();
        input.put("name", null);
        input.put("birthday", null);
        var user = mapper.fromMap(input, User.class);
        assertEquals(18, user.age);
        assertNull(user.name);
        assertTrue(user.birthday.isEmpty());
        assertTrue(mapper.toMap(user).containsKey("name"));
        assertNull(mapper.toMap(user).get("birthday"));
        input.put("age", null);
        assertEquals("$.age", assertThrows(MappingException.class, () -> mapper.fromMap(input, User.class)).path());
    }

    @Test void nestedTypesAndOptionalSurviveRoundTrip() {
        var input = Map.of("birthday", "2000-02-29", "groups",
                Map.of("7", List.of(List.of(Map.of("price", "10.20")))));
        User user = mapper.fromMap(input, User.class);
        var copy = mapper.fromMap(mapper.toMap(user), User.class);
        assertEquals(LocalDate.of(2000, 2, 29), copy.birthday.orElseThrow());
        assertEquals(new BigDecimal("10.20"), copy.groups.get(7).getFirst().iterator().next().price);
        assertNotSame(user.groups.get(7), copy.groups.get(7));
    }

    @Test void reportsNestedErrorWithCause() {
        var input = Map.of("groups", Map.of(7, List.of(List.of(Map.of("price", "oops")))));
        var error = assertThrows(MappingException.class, () -> mapper.fromMap(input, User.class));
        assertEquals("$.groups[7][0][0].price", error.path());
        assertInstanceOf(NumberFormatException.class, error.getCause());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2147483648", "-2147483649", "2.5", "abc"})
    void rejectsLossyIntegers(String value) {
        assertThrows(MappingException.class, () -> mapper.fromMap(Map.of("age", value), User.class));
    }

    @Test void rejectsInvalidEnumAndBoolean() {
        for (String key : List.of("state", "enabled")) {
            assertThrows(MappingException.class, () -> mapper.fromMap(Map.of(key, "maybe"), User.class));
        }
    }

    @Test void customConverterOverridesDefaultInBothDirections() {
        var custom = new MiniObjectMapper(new Converter<>(LocalDate.class,
                d -> Long.toString(d.toEpochDay()), s -> LocalDate.ofEpochDay(Long.parseLong(s))));
        var user = custom.fromMap(Map.of("birthday", "1"), User.class);
        assertEquals("1", custom.toMap(user).get("birthday"));
        assertEquals("1970-01-02", mapper.toMap(user).get("birthday"));
    }

    static class Node {
        Node left;
        Node right;
    }

    @Test void permitsSharedChildButRejectsCycle() {
        Node root = new Node();
        root.left = root.right = new Node();
        var output = mapper.toMap(root);
        assertEquals(output.get("left"), output.get("right"));
        root.left.right = root;
        assertEquals("$.left.right", assertThrows(MappingException.class, () -> mapper.toMap(root)).path());
    }

    @Test void rejectsCyclicInput() {
        var input = new HashMap<String, Object>();
        input.put("left", input);
        assertThrows(MappingException.class, () -> mapper.fromMap(input, Node.class));
    }

    static class Clash {
        int age;
        @MapName("age") int other;
    }

    @Test void rejectsDuplicateFieldNamesAndConvertedKeys() {
        assertThrows(MappingException.class, () -> mapper.toMap(new Clash()));
        var input = Map.of("groups", Map.of("01", List.of(), "1", List.of()));
        assertThrows(MappingException.class, () -> mapper.fromMap(input, User.class));
    }

    static class NoDefault {
        NoDefault(String name) {}
    }

    @Test void explainsMissingConstructor() {
        var error = assertThrows(MappingException.class, () -> mapper.fromMap(Map.of(), NoDefault.class));
        assertInstanceOf(NoSuchMethodException.class, error.getCause());
    }

    @Test void sharedMapperHasIsolatedTraversalState() {
        IntStream.range(0, 500).parallel().forEach(i -> {
            var user = mapper.fromMap(Map.of("age", i), User.class);
            assertEquals(i, mapper.toMap(user).get("age"));
        });
    }
}
