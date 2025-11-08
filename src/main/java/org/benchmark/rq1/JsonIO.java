package org.benchmark.rq1;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JsonIO {
    public static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public static void writeJson(Path path, Object data) throws IOException {
        Files.createDirectories(path.getParent());
        MAPPER.writeValue(path.toFile(), data);
    }
}
