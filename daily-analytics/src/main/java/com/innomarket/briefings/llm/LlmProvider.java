package com.innomarket.briefings.llm;

public interface LlmProvider {

    String name();

    LlmResponse generate(LlmRequest request);
}