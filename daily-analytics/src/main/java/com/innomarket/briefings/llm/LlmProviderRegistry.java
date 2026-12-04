package com.innomarket.briefings.llm;

import com.innomarket.briefings.llm.perplexity.PerplexityProvider;
import com.innomarket.briefings.llm.claude.ClaudeProvider;
import com.innomarket.briefings.llm.grok.GrokProvider;

import java.util.List;

public final class LlmProviderRegistry {

    private final List<LlmProvider> providers;

    public LlmProviderRegistry() {

        this.providers = List.of(
                new PerplexityProvider()
                ,new ClaudeProvider()
                // ,new GrokProvider(),

        );
    }

    public List<LlmProvider> providers() {
        return providers;
    }
}