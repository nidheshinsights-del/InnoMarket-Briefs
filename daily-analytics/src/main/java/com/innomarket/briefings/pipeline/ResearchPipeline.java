package com.innomarket.briefings.pipeline;

import com.innomarket.briefings.GoogleService;
import com.innomarket.briefings.llm.LlmOrchestrator;
import com.innomarket.briefings.llm.LlmRequest;
import com.innomarket.briefings.llm.LlmResponse;

import java.util.List;

public final class ResearchPipeline {

    private final LlmOrchestrator llmOrchestrator;
    private final GoogleService googleService;

    public ResearchPipeline(
            LlmOrchestrator llmOrchestrator,
            GoogleService googleService) {

        this.llmOrchestrator = llmOrchestrator;
        this.googleService = googleService;
    }

    public ResearchResult execute(
            String indexName,
            String prompt) {

        System.out.println(
                "Starting research: " + indexName
        );

        var request =
                new LlmRequest(prompt);

        List<LlmResponse> responses =
                llmOrchestrator.execute(request);

        System.out.println(
                "LLM research completed: "
                        + indexName
                        + " | responses="
                        + responses.size()
        );

        /*
         * Create the actual Google Doc.
         */
        var document =
                googleService.createDocument(
                        indexName,
                        responses
                );

        System.out.println(
                "Google Doc created for: "
                        + indexName
                        + " | documentId="
                        + document.documentId()
        );

        /*
         * Read the document back from Google Docs.
         *
         * This makes the saved Google Doc the source that is
         * subsequently passed to Gemini.
         */
        String documentContent =
                googleService.readDocument(
                        document.documentId()
                );

        if (documentContent == null ||
                documentContent.isBlank()) {

            throw new IllegalStateException(
                    "Google Doc was created but contains no "
                            + "readable text: "
                            + document.documentId()
            );
        }

        System.out.println(
                "Google Doc read successfully: "
                        + indexName
                        + " | characters="
                        + documentContent.length()
        );

        return new ResearchResult(
                indexName,
                responses,
                document,
                documentContent
        );
    }

    public record ResearchResult(
            String indexName,
            List<LlmResponse> responses,
            GoogleService.DocumentArtifact document,
            String documentContent
    ) {
    }
}