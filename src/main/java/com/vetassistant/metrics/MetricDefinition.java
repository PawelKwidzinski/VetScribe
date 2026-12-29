package com.vetassistant.metrics;

import com.vetassistant.session.rooms.Species;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Deterministic chip catalog; norms and absolute review bounds are evaluated separately. */
record MetricDefinition(
        String canonicalName,
        Integer row,
        String unit,
        String normKey,
        BigDecimal absoluteMin,
        BigDecimal absoluteMax) {
    static List<MetricDefinition> row1(Species species) {
        List<MetricDefinition> result =
                new ArrayList<>(
                        List.of(
                                new MetricDefinition(
                                        "weight", 1, "kg", null, decimal("0.1"), decimal("200")),
                                new MetricDefinition(
                                        "rectalTemp",
                                        1,
                                        "°C",
                                        "rectalTempC",
                                        decimal("30"),
                                        decimal("45")),
                                new MetricDefinition(
                                        "heartRate",
                                        1,
                                        "bpm",
                                        "heartRateBpm",
                                        decimal("0"),
                                        decimal("300")),
                                new MetricDefinition(
                                        "respirationRate",
                                        1,
                                        "/min",
                                        "respirationRatePerMin",
                                        decimal("0"),
                                        decimal("100")),
                                new MetricDefinition(
                                        "painScore",
                                        1,
                                        "0-10",
                                        "painScore",
                                        decimal("0"),
                                        decimal("10")),
                                new MetricDefinition("behavior", 1, "", null, null, null)));
        if (species == Species.Cat) {
            result.add(systolicBp(1));
        }
        return List.copyOf(result);
    }

    static List<MetricDefinition> row2(Species species) {
        List<MetricDefinition> result =
                new ArrayList<>(
                        List.of(
                                new MetricDefinition(
                                        "crt", 2, "s", null, decimal("0"), decimal("10")),
                                new MetricDefinition("mucousMembranes", 2, "", null, null, null),
                                new MetricDefinition(
                                        "dehydration", 2, "%", null, decimal("0"), decimal("100")),
                                new MetricDefinition(
                                        "bcs", 2, "1-9", "bcs", decimal("1"), decimal("9")),
                                new MetricDefinition(
                                        "mcs", 2, "1-9", "mcs", decimal("1"), decimal("9"))));
        if (species != Species.Cat) {
            result.add(systolicBp(2));
        }
        result.addAll(
                List.of(
                        new MetricDefinition("lymphNodes", 2, "", null, null, null),
                        new MetricDefinition("heartAuscultation", 2, "", null, null, null),
                        new MetricDefinition("murmurGrade", 2, "Levine I-VI", null, null, null),
                        new MetricDefinition("lungAuscultation", 2, "", null, null, null),
                        new MetricDefinition("abdomen", 2, "", null, null, null),
                        new MetricDefinition("headAndOralCavity", 2, "", null, null, null),
                        new MetricDefinition("skinAndCoat", 2, "", null, null, null)));
        return List.copyOf(result);
    }

    private static MetricDefinition systolicBp(int row) {
        return new MetricDefinition(
                "systolicBP", row, "mmHg", "systolicBpMmHg", decimal("40"), decimal("300"));
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
