package org.automation.scenario;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.File;

public class ScenarioLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public static OfferScenarioFile load(File file) {
        try {
            return MAPPER.readValue(file, OfferScenarioFile.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load scenario file", e);
        }
    }
}
