package dev.mini.demo;

import dev.mini.mapper.*;
import dev.mini.mapper.MapIgnore;
import dev.mini.mapper.MapName;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Demo {
    enum Status {PENDING, APPROVED}

    static class Deal {
        private BigDecimal amount;
        private Status status;
    }

    static class Portfolio {
        @MapName("customer_id")
        private long customerId;
        @MapIgnore
        private String internalNote = "local only";
        private LocalDate date;
        private Optional<String> comment = Optional.empty();
        private Set<String> tags;
        private Map<String, List<Deal>> deals;
    }

    public static void main(String[] args) {
        var format = DateTimeFormatter.BASIC_ISO_DATE;

        var mapper = new MiniObjectMapper(new Converter<>(LocalDate.class,
                format::format, text -> LocalDate.parse(text, format)));

        var input = Map.of(
                "customer_id", "119",
                "date", "20261225",
                "tags", List.of("branch", "branch", "trade"),
                "deals", Map.of("EUR", List.of(Map.of("amount", "1250.50", "status", "PENDING"))));

        Portfolio portfolio = mapper.fromMap(input, Portfolio.class);

        Deal deal = portfolio.deals.get("EUR").getFirst();
        System.out.println("Before: " + deal.status);
        deal.status = Status.APPROVED;
        var output = mapper.toMap(portfolio);
        System.out.println("Map: " + output);

        var restored = mapper.fromMap(output, Portfolio.class);
        if (output.containsKey("internalNote") || restored.customerId != 119
                || restored.deals.get("EUR").getFirst().status != Status.APPROVED
                || !output.equals(mapper.toMap(restored))) {
            throw new IllegalStateException("Round trip failed");
        }
        System.out.println("Round trip OK");
    }
}
