package com.vetassistant.notegeneration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Parses only the four clinical sections; raw model output is never stored. */
public final class SoapSectionParser {
    public SoapSections parse(String raw) {
        try {
            JsonNode root = JsonMapper.builder().build().readTree(raw);
            return new SoapSections(
                    text(root, "S", "sectionS"),
                    text(root, "O", "sectionO"),
                    text(root, "A", "sectionA"),
                    text(root, "P", "sectionP"));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid SOAP synthesis output", exception);
        }
    }

    private String text(JsonNode root, String shortName, String longName) {
        String value = root.path(shortName).asText("");
        if (value.isBlank()) {
            value = root.path(longName).asText("");
        }
        return value;
    }

    public record SoapSections(
            String sectionS, String sectionO, String sectionA, String sectionP) {}
}
