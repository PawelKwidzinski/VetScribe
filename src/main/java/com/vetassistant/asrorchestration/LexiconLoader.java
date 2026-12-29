package com.vetassistant.asrorchestration;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/** Loads classpath YAML lexicons into deeply read-only Java maps and lists. */
public class LexiconLoader {
    private final Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));

    public Map<String, Object> loadMap(String resourceName) throws IOException {
        Object loaded = load(resourceName);
        if (!(loaded instanceof Map<?, ?> map)) {
            throw new IOException("Expected a YAML map in " + resourceName);
        }
        return readOnlyMap(map);
    }

    public List<String> loadStringList(String resourceName, String key) throws IOException {
        Object value = loadMap(resourceName).get(key);
        if (!(value instanceof List<?> list)) {
            throw new IOException("Expected a list at " + key + " in " + resourceName);
        }
        return list.stream().map(String.class::cast).toList();
    }

    private Object load(String resourceName) throws IOException {
        ClassPathResource resource = new ClassPathResource(resourceName);
        try (InputStream input = resource.getInputStream()) {
            return yaml.load(input);
        }
    }

    static Map<String, Object> readOnlyMap(Map<?, ?> source) {
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            copy.put(String.valueOf(entry.getKey()), readOnly(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static Object readOnly(Object value) {
        if (value instanceof Map<?, ?> map) {
            return readOnlyMap(map);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(LexiconLoader::readOnly).toList();
        }
        return value;
    }
}
