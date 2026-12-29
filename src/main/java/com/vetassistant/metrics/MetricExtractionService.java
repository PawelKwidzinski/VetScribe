package com.vetassistant.metrics;

import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.Species;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Deterministic, species-conditioned transcript metric extraction. */
public final class MetricExtractionService {
    private static final int PATTERN_FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private final LexiconRepository lexicons;

    public MetricExtractionService(LexiconRepository lexicons) {
        this.lexicons = Objects.requireNonNull(lexicons, "lexicons");
    }

    public List<ClinicalMetric> extract(
            UUID sessionId, Species species, List<TranscriptSegment> segments) {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(segments, "segments");
        String transcript =
                segments.stream().map(TranscriptSegment::text).collect(Collectors.joining("\n"));
        List<MetricDefinition> definitions = new ArrayList<>(MetricDefinition.row1(species));
        definitions.addAll(MetricDefinition.row2(species));
        List<ClinicalMetric> result = new ArrayList<>();
        for (MetricDefinition definition : definitions) {
            ExtractedValue value = value(definition.canonicalName(), transcript);
            result.add(toMetric(sessionId, definition, value, species));
        }
        return List.copyOf(result);
    }

    private ExtractedValue value(String canonicalName, String transcript) {
        return switch (canonicalName) {
            case "weight" -> weightValue(transcript);
            case "rectalTemp" -> numeric(transcript, tempPatterns(), "rectalTemp");
            case "heartRate" -> numeric(transcript, heartRatePatterns(), "heartRate");
            case "respirationRate" -> numeric(transcript, respirationPatterns(), "respirationRate");
            case "systolicBP" -> bloodPressureValue(transcript);
            case "painScore" -> numeric(transcript, painPatterns(), "painScore");
            case "crt" -> numeric(transcript, crtPatterns(), "crt");
            case "dehydration" -> numeric(transcript, dehydrationPatterns(), "dehydration");
            case "bcs" -> numeric(transcript, bcsPatterns(), "bcs");
            case "mcs" -> numeric(transcript, mcsPatterns(), "mcs");
            case "murmurGrade" -> murmurGrade(transcript);
            default -> text(canonicalName, transcript);
        };
    }

    private ExtractedValue weightValue(String transcript) {
        Set<BigDecimal> values = new LinkedHashSet<>();
        Matcher matcher = weightPatterns().getFirst().matcher(transcript);
        while (matcher.find()) {
            BigDecimal value = parseNumber(matcher.group(1));
            if (matcher.group(2).equalsIgnoreCase("g")) {
                value = value.movePointLeft(3).stripTrailingZeros();
            }
            values.add(value);
        }
        return numericValues(values, "weight");
    }

    private ExtractedValue bloodPressureValue(String transcript) {
        Matcher contextual = bloodPressurePatterns().getFirst().matcher(transcript);
        if (contextual.find()) {
            return numericValues(java.util.Set.of(parseNumber(contextual.group(1))), "systolicBP");
        }
        Matcher generic =
                Pattern.compile("(\\d+(?:[,.]\\d+)?)\\s*mmHg", PATTERN_FLAGS).matcher(transcript);
        Set<BigDecimal> values = new LinkedHashSet<>();
        while (generic.find()) {
            values.add(parseNumber(generic.group(1)));
        }
        return numericValues(values, "systolicBP");
    }

    private ExtractedValue numeric(
            String transcript, List<Pattern> patterns, String canonicalName) {
        Set<BigDecimal> values = new LinkedHashSet<>();
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(transcript);
            while (matcher.find()) {
                values.add(parseNumber(matcher.group(1)));
            }
        }
        return numericValues(values, canonicalName);
    }

    private ExtractedValue numericValues(Set<BigDecimal> values, String canonicalName) {
        if (values.size() != 1) {
            return ExtractedValue.missing(
                    values.size() > 1 ? MetricStatus.MISSING : MetricStatus.MISSING);
        }
        BigDecimal value = values.iterator().next();
        MetricDefinition definition = definition(canonicalName);
        if (value.compareTo(definition.absoluteMin()) < 0
                || value.compareTo(definition.absoluteMax()) > 0) {
            return new ExtractedValue("--", null, MetricStatus.IMPOSSIBLE, false);
        }
        return new ExtractedValue(format(value), value, MetricStatus.VALID, false);
    }

    private ExtractedValue murmurGrade(String transcript) {
        Matcher roman =
                Pattern.compile("([ivx]{1,4})\\s*/\\s*(?:vi|6)\\b", PATTERN_FLAGS)
                        .matcher(transcript);
        if (roman.find()) {
            return new ExtractedValue(
                    roman.group(1).toUpperCase(Locale.ROOT) + "/VI",
                    null,
                    MetricStatus.VALID,
                    false);
        }
        Matcher numeric =
                Pattern.compile("(\\d)\\s*(?:na|/)\\s*6\\b", PATTERN_FLAGS).matcher(transcript);
        if (numeric.find()) {
            return new ExtractedValue(
                    roman(numeric.group(1)) + "/VI", null, MetricStatus.VALID, false);
        }
        return ExtractedValue.missing(MetricStatus.MISSING);
    }

    private ExtractedValue text(String canonicalName, String transcript) {
        if (canonicalName.equals("behavior")) {
            Matcher matcher =
                    Pattern.compile("\\b(BAR|QAR|LAQ)\\b", PATTERN_FLAGS).matcher(transcript);
            if (matcher.find()) {
                return new ExtractedValue(
                        matcher.group(1).toUpperCase(Locale.ROOT), null, MetricStatus.VALID, false);
            }
        }
        String key =
                switch (canonicalName) {
                    case "behavior" -> "behaviorAttitude";
                    case "mucousMembranes" -> "mucousMembranes";
                    case "lymphNodes" -> "lymphNodes";
                    case "heartAuscultation" -> "heartAuscultation";
                    case "lungAuscultation" -> "lungAuscultation";
                    case "abdomen" -> "abdomen";
                    case "headAndOralCavity" -> "headAndOral";
                    case "skinAndCoat" -> "skinAndCoat";
                    default -> null;
                };
        if (key == null) {
            return ExtractedValue.missing(MetricStatus.MISSING);
        }
        String label = lexiconLabel(key, transcript);
        return label == null
                ? ExtractedValue.missing(MetricStatus.MISSING)
                : new ExtractedValue(label, null, MetricStatus.VALID, false);
    }

    private String lexiconLabel(String key, String transcript) {
        if (!(lexicons.parameterSynonyms().get("physicalExaminationDictionary")
                        instanceof Map<?, ?> dictionary)
                || !(dictionary.get(key) instanceof Map<?, ?> entry)) {
            return null;
        }
        String lower = transcript.toLowerCase(Locale.ROOT);
        String bestLabel = null;
        String bestSpoken = null;
        int bestScore = -1;
        for (String section : List.of("normalFindings", "abnormalFindings")) {
            if (!(entry.get(section) instanceof List<?> findings)) {
                continue;
            }
            for (Object finding : findings) {
                if (!(finding instanceof Map<?, ?> values)) {
                    continue;
                }
                String spoken = String.valueOf(values.get("spoken")).toLowerCase(Locale.ROOT);
                int matchingWords = matchingWords(spoken, lower);
                if (matchingWords >= 2 || lower.contains(spoken)) {
                    int score = matchingWords * 1000 + spoken.length();
                    if (score > bestScore) {
                        bestScore = score;
                        bestLabel = String.valueOf(values.get("clinicalLabel"));
                        bestSpoken = spoken;
                    }
                }
            }
        }
        if (bestLabel == null) {
            return null;
        }
        int labelMatches = matchingWords(bestLabel, lower);
        int spokenMatches = matchingWords(bestSpoken, lower);
        return labelMatches >= spokenMatches ? bestLabel : bestSpoken;
    }

    private int matchingWords(String spoken, String transcript) {
        int matches = 0;
        for (String word : spoken.split("[^\\p{L}\\p{N}]+")) {
            if (word.length() >= 3
                    && Pattern.compile(
                                    "(?<![\\p{L}\\p{N}])"
                                            + Pattern.quote(word)
                                            + "(?![\\p{L}\\p{N}])",
                                    PATTERN_FLAGS)
                            .matcher(transcript)
                            .find()) {
                matches++;
            }
        }
        return matches;
    }

    public ClinicalMetric manualMetric(ClinicalMetric metric, String valueText) {
        Objects.requireNonNull(metric, "metric");
        if (valueText == null || valueText.isBlank()) {
            throw new IllegalArgumentException("Metric value must not be blank");
        }
        String editedText = valueText.trim();
        MetricDefinition definition = definition(metric.canonicalName());
        BigDecimal numeric = null;
        MetricStatus status = MetricStatus.VALID;
        boolean amber = false;
        String rendered = editedText;
        if (definition.absoluteMin() != null) {
            Set<BigDecimal> values = new LinkedHashSet<>();
            Matcher matcher = Pattern.compile("(\\d+(?:[,.]\\d+)?)").matcher(editedText);
            while (matcher.find()) {
                values.add(parseNumber(matcher.group(1)));
            }
            if (values.size() != 1) {
                status = MetricStatus.MISSING;
                rendered = "--";
            } else {
                numeric = values.iterator().next();
                if (numeric.compareTo(definition.absoluteMin()) < 0
                        || numeric.compareTo(definition.absoluteMax()) > 0) {
                    status = MetricStatus.IMPOSSIBLE;
                    numeric = null;
                    rendered = "--";
                } else if (outsideNormHint(numeric, metric.speciesNormHint())) {
                    status = MetricStatus.OUT_OF_SPECIES_NORM;
                    amber = true;
                }
            }
        }
        return new ClinicalMetric(
                metric.metricId(),
                metric.sessionId(),
                metric.canonicalName(),
                metric.row(),
                rendered,
                numeric,
                metric.unit(),
                status,
                amber,
                true,
                "✎",
                MetricSource.MANUAL,
                metric.isCrucial(),
                metric.custom(),
                metric.speciesNormHint());
    }

    private boolean outsideNormHint(BigDecimal value, String hint) {
        Matcher range =
                Pattern.compile("(\\d+(?:[,.]\\d+)?)\\s*–\\s*(\\d+(?:[,.]\\d+)?)").matcher(hint);
        if (!range.find()) {
            return false;
        }
        BigDecimal min = parseNumber(range.group(1));
        BigDecimal max = parseNumber(range.group(2));
        return value.compareTo(min) < 0 || value.compareTo(max) > 0;
    }

    private ClinicalMetric toMetric(
            UUID sessionId, MetricDefinition definition, ExtractedValue value, Species species) {
        BigDecimal numeric = value.numericValue();
        MetricStatus status = value.status();
        boolean amber = false;
        if (numeric != null && status == MetricStatus.VALID) {
            Map<?, ?> norms = speciesNorms(species, definition.normKey());
            if (norms != null && outsideNorms(numeric, norms)) {
                status = MetricStatus.OUT_OF_SPECIES_NORM;
                amber = true;
            }
        }
        return new ClinicalMetric(
                UUID.randomUUID(),
                sessionId,
                definition.canonicalName(),
                definition.row(),
                value.valueText(),
                numeric,
                definition.unit(),
                status,
                amber,
                false,
                null,
                MetricSource.SPOKEN,
                true,
                false,
                normHint(definition, species));
    }

    private Map<?, ?> speciesNorms(Species species, String normKey) {
        if (normKey == null) {
            return null;
        }
        Object norms = lexicons.speciesNorms(species).get(normKey);
        return norms instanceof Map<?, ?> map ? map : null;
    }

    private boolean outsideNorms(BigDecimal value, Map<?, ?> norms) {
        Object min = norms.get("min");
        Object max = norms.get("max");
        if (min == null || max == null) {
            return false;
        }
        BigDecimal minimum = new BigDecimal(min.toString());
        BigDecimal maximum = new BigDecimal(max.toString());
        return value.compareTo(minimum) < 0 || value.compareTo(maximum) > 0;
    }

    private String normHint(MetricDefinition definition, Species species) {
        Map<?, ?> norms = speciesNorms(species, definition.normKey());
        if (norms == null) {
            return "absolute review bounds";
        }
        Object min = norms.get("min");
        Object max = norms.get("max");
        if (min == null || max == null) {
            return "species review band";
        }
        String hint =
                format(new BigDecimal(min.toString()))
                        + "–"
                        + format(new BigDecimal(max.toString()))
                        + (definition.unit().isBlank() ? "" : " " + definition.unit());
        if (species == Species.Other) {
            return "wide conservative: " + hint;
        }
        return hint;
    }

    private MetricDefinition definition(String canonicalName) {
        for (MetricDefinition definition : MetricDefinition.row1(Species.Dog)) {
            if (definition.canonicalName().equals(canonicalName)) {
                return definition;
            }
        }
        for (MetricDefinition definition : MetricDefinition.row2(Species.Dog)) {
            if (definition.canonicalName().equals(canonicalName)) {
                return definition;
            }
        }
        throw new IllegalArgumentException("Unknown metric: " + canonicalName);
    }

    private List<Pattern> weightPatterns() {
        return List.of(Pattern.compile("(\\d+(?:[,.]\\d+)?)\\s*(kg|g)\\b", PATTERN_FLAGS));
    }

    private List<Pattern> tempPatterns() {
        return List.of(
                Pattern.compile("(\\d+(?:[,.]\\d+)?)\\s*°C", PATTERN_FLAGS),
                Pattern.compile("temperatura[^\\n]{0,40}?(\\d+(?:[,.]\\d+)?)", PATTERN_FLAGS));
    }

    private List<Pattern> heartRatePatterns() {
        return List.of(
                Pattern.compile(
                        "(?:tętno|puls|hr|heart rate)[^\\n]{0,35}?(\\d+(?:[,.]\\d+)?)",
                        PATTERN_FLAGS));
    }

    private List<Pattern> respirationPatterns() {
        return List.of(
                Pattern.compile(
                        "(?:oddech|oddechów|respir|rr|respiration)[^\\n]{0,40}?(\\d+(?:[,.]\\d+)?)",
                        PATTERN_FLAGS));
    }

    private List<Pattern> bloodPressurePatterns() {
        return List.of(
                Pattern.compile(
                        "(?:ciśnienie|bp|sbp|blood pressure)[^\\n]{0,45}?(\\d+(?:[,.]\\d+)?)\\s*/?\\s*\\d+\\s*mmHg",
                        PATTERN_FLAGS),
                Pattern.compile("(\\d+(?:[,.]\\d+)?)\\s*mmHg", PATTERN_FLAGS));
    }

    private List<Pattern> painPatterns() {
        return List.of(
                Pattern.compile(
                        "(?:ból|pain|pain score)[^\\n]{0,35}?(\\d+(?:[,.]\\d+)?)", PATTERN_FLAGS));
    }

    private List<Pattern> crtPatterns() {
        return List.of(
                Pattern.compile(
                        "(?:crt|czas włośniczkowy|czas napełniania kapilarnego)"
                                + "[^\\n]{0,45}?(\\d+(?:[,.]\\d+)?)\\s*s\\b",
                        PATTERN_FLAGS));
    }

    private List<Pattern> dehydrationPatterns() {
        return List.of(
                Pattern.compile(
                        "(?:odwodnienie|dehydration|nawodnienie)[^\\n]{0,45}?(\\d+(?:[,.]\\d+)?)\\s*%",
                        PATTERN_FLAGS));
    }

    private List<Pattern> bcsPatterns() {
        return List.of(
                Pattern.compile(
                        "(?:bcs|body condition score)[^\\n]{0,25}?(\\d+(?:[,.]\\d+)?)",
                        PATTERN_FLAGS));
    }

    private List<Pattern> mcsPatterns() {
        return List.of(
                Pattern.compile(
                        "(?:mcs|muscle condition score)[^\\n]{0,25}?(\\d+(?:[,.]\\d+)?)",
                        PATTERN_FLAGS));
    }

    private BigDecimal parseNumber(String value) {
        return new BigDecimal(value.replace(',', '.'));
    }

    private String format(BigDecimal value) {
        return value.toPlainString().replace('.', ',');
    }

    private String roman(String value) {
        return switch (value) {
            case "1" -> "I";
            case "2" -> "II";
            case "3" -> "III";
            case "4" -> "IV";
            case "5" -> "V";
            default -> throw new IllegalArgumentException("Invalid murmur grade");
        };
    }

    private record ExtractedValue(
            String valueText, BigDecimal numericValue, MetricStatus status, boolean amberWarning) {
        private static ExtractedValue missing(MetricStatus status) {
            return new ExtractedValue("--", null, status, false);
        }
    }
}
