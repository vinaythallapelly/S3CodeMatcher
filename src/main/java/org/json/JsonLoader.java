package org.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.data.ConsignmentRecord;

import java.io.InputStream;
import java.util.List;

public class JsonLoader {

    public static List<ConsignmentRecord> load(String resourcePath) throws Exception {

        ObjectMapper mapper = new ObjectMapper();

        InputStream is =
                Thread.currentThread()
                        .getContextClassLoader()
                        .getResourceAsStream(resourcePath);

        if (is == null) {
            throw new RuntimeException("File not found in resources: " + resourcePath);
        }

        return mapper.readValue(is,
                new TypeReference<List<ConsignmentRecord>>() {});
    }
}