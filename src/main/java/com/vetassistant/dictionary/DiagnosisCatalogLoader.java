package com.vetassistant.dictionary;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** Loads the SRW/VeNom CSV asset without using ICD-10 or persistent storage. */
public class DiagnosisCatalogLoader {
    private static final int EXPECTED_FIELDS = 8;
    private static final List<String> EXPECTED_HEADER =
            List.of(
                    "Kod_SRW",
                    "Kategoria_Narządowa",
                    "Oficjalne_Rozpoznanie_Polskie",
                    "Miano_Łacińskie",
                    "Odpowiednik_VeNom_Code",
                    "Gatunek",
                    "Status_Diagnostyczny",
                    "Szacowana_Prewalencja");

    public DiagnosisCatalog load(Path path) throws IOException {
        ConcurrentHashMap<String, DiagnosisCatalogEntry> entries = new ConcurrentHashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !parseLine(header, 1).equals(EXPECTED_HEADER)) {
                throw new IllegalArgumentException("Unexpected SRW catalog header");
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                List<String> fields = parseLine(line, lineNumber);
                if (fields.size() != EXPECTED_FIELDS) {
                    throw new IllegalArgumentException(
                            "Expected 8 fields at line " + lineNumber + ", got " + fields.size());
                }
                DiagnosisCatalogEntry entry =
                        new DiagnosisCatalogEntry(
                                fields.get(0),
                                fields.get(1),
                                fields.get(2),
                                fields.get(3),
                                fields.get(4),
                                fields.get(5),
                                fields.get(6),
                                fields.get(7));
                if (entries.putIfAbsent(entry.srwCode(), entry) != null) {
                    throw new IllegalArgumentException(
                            "Duplicate SRW code at line " + lineNumber + ": " + entry.srwCode());
                }
            }
        }
        return new DiagnosisCatalog(entries);
    }

    private static List<String> parseLine(String line, int lineNumber) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(current);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unclosed quoted field at line " + lineNumber);
        }
        fields.add(field.toString());
        return fields;
    }
}
