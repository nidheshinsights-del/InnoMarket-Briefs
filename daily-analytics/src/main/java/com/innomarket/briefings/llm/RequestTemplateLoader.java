package com.innomarket.briefings.llm;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class RequestTemplateLoader {

    public String load(String resourcePath) {

        try (InputStream input =
                     getClass()
                             .getClassLoader()
                             .getResourceAsStream(resourcePath)) {

            if (input == null) {
                throw new IllegalStateException(
                        "LLM request template not found: "
                                + resourcePath
                );
            }

            return new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to load LLM request template: "
                            + resourcePath,
                    e
            );
        }
    }
}