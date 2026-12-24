package com.innomarket.briefings;

import java.util.List;
import java.util.concurrent.Executors;

public final class AiService {
    private final Config config;
    public AiService(Config config) { this.config=config; }

    public List<String> collect(String prompt) {
        var providers = List.of("provider-a","provider-b","provider-c");
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = providers.stream()
                .map(p -> executor.submit(() -> call(p,prompt))).toList();
            return futures.stream().map(f -> {
                try { return f.get(); }
                catch (Exception e) { return "Provider failed: "+e.getMessage(); }
            }).toList();
        }
    }

    private String call(String provider,String prompt) {
        if (config.mock())
            return "["+provider+"] Mock market briefing response for local pipeline testing.";
        throw new UnsupportedOperationException(
            "Live provider endpoint integration is configured in the next integration step.");
    }
}
