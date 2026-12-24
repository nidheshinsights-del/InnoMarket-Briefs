package com.innomarket.briefings.llm;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class LlmOrchestrator {

    private final LlmProviderRegistry registry;

    public LlmOrchestrator(
            LlmProviderRegistry registry) {

        this.registry = registry;
    }

    public List<LlmResponse> execute(
            LlmRequest request) {

        try (var executor =
                     Executors.newVirtualThreadPerTaskExecutor()) {

            List<Future<LlmResponse>> futures =
                    registry.providers()
                            .stream()
                            .map(provider ->
                                    executor.submit(
                                            () -> provider.generate(
                                                    request
                                            )
                                    )
                            )
                            .toList();

            return futures.stream()
                    .map(this::getResult)
                    .toList();
        }
    }

    private LlmResponse getResult(
            Future<LlmResponse> future) {

        try {
            return future.get();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "LLM orchestration interrupted",
                    e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "LLM provider execution failed",
                    e
            );
        }
    }
}