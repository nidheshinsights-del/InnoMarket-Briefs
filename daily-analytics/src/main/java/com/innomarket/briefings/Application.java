package com.innomarket.briefings;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.innomarket.briefings.llm.LlmOrchestrator;
import com.innomarket.briefings.llm.LlmProviderRegistry;
import com.innomarket.briefings.llm.PromptLoader;
import com.innomarket.briefings.pipeline.PresentationPipeline;
import com.innomarket.briefings.pipeline.ResearchPipeline;
import com.innomarket.briefings.presentation.PresentationSpec;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.Executors;

public final class Application
        implements RequestHandler<Map<String, Object>, String> {

    private static final ZoneId BUSINESS_TIME_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final ResearchPipeline researchPipeline;

    private final PromptLoader promptLoader;

    private final PresentationService presentationService;

    private final PresentationPipeline presentationPipeline;

    /*
     * WebP/R2 services are intentionally retained but their
     * execution is currently disabled.
     */
    private final ImageService imageService;

    private final R2Service r2Service;

    private final ObjectMapper objectMapper;

    public Application() {

        Config config = Config.load();

        var registry =
                new LlmProviderRegistry();

        var llmOrchestrator =
                new LlmOrchestrator(registry);

        var googleService =
                new GoogleService(config);

        this.researchPipeline =
                new ResearchPipeline(
                        llmOrchestrator,
                        googleService
                );

        this.promptLoader =
                new PromptLoader();

        this.presentationService =
                new PresentationService();

        var googleSlidesService =
                new GoogleSlidesService();

        var templateRenderer =
                new TemplateRenderer();

        this.presentationPipeline =
                new PresentationPipeline(
                        googleSlidesService,
                        templateRenderer
                );

        /*
         * WebP/R2 initialization intentionally disabled.
         *
         * this.imageService =
         *         new ImageService(config);
         *
         * this.r2Service =
         *         new R2Service(config);
         */

        this.imageService = null;
        this.r2Service = null;

        this.objectMapper =
                new ObjectMapper();
    }

    public static void main(String[] args) {
        new Application().run();
    }

    @Override
    public String handleRequest(
            Map<String, Object> event,
            Context context) {

        run();

        return "daily-analytics completed";
    }

    private void run() {

        try {

            /*
             * R2/WebP no longer part of the active execution path.
             *
             * LocalDate runDate =
             *         LocalDate.now(BUSINESS_TIME_ZONE);
             */

            System.out.println(
                    "Daily analytics run started."
            );

            String niftyPrompt =
                    promptLoader.load(
                            "prompts/nifty-50.txt"
                    );

            String nasdaqPrompt =
                    promptLoader.load(
                            "prompts/nasdaq-100.txt"
                    );

            ResearchPipeline.ResearchResult niftyResult;

            ResearchPipeline.ResearchResult nasdaqResult;

            /*
             * Research both indexes concurrently.
             */
            try (var researchExecutor =
                         Executors.newVirtualThreadPerTaskExecutor()) {

                var niftyFuture =
                        researchExecutor.submit(
                                () -> researchPipeline.execute(
                                        "NIFTY-50",
                                        niftyPrompt
                                )
                        );

                var nasdaqFuture =
                        researchExecutor.submit(
                                () -> researchPipeline.execute(
                                        "NASDAQ-100",
                                        nasdaqPrompt
                                )
                        );

                niftyResult =
                        getResearchResult(
                                niftyFuture,
                                "NIFTY-50"
                        );

                nasdaqResult =
                        getResearchResult(
                                nasdaqFuture,
                                "NASDAQ-100"
                        );
            }

            System.out.println(
                    "Research completed."
            );

            System.out.println(
                    "NIFTY-50 responses: "
                            + niftyResult.responses().size()
            );

            System.out.println(
                    "NASDAQ-100 responses: "
                            + nasdaqResult.responses().size()
            );

            int successfulIndexes = 0;

            /*
             * Generate and render NIFTY-50.
             *
             * WebP conversion and R2 upload are intentionally disabled.
             */
            try {

                PresentationPipeline.PresentationResult
                        niftyPresentation =
                        generateAndRenderPresentation(
                                "NIFTY-50",
                                niftyResult.documentContent(),
                                "nifty-50-presentation.json"
                        );

                if (niftyPresentation != null) {

                    /*
                     * R2/WebP upload temporarily disabled.
                     *
                     * uploadIndexOutput(
                     *         "NIFTY-50",
                     *         runDate,
                     *         niftyResult,
                     *         niftyPresentation
                     * );
                     */

                    successfulIndexes++;

                    System.out.println(
                            "NIFTY-50 complete."
                    );
                }

            } catch (Exception e) {

                System.err.println(
                        "NIFTY-50 processing failed: "
                                + e.getMessage()
                );

                e.printStackTrace();
            }

            /*
             * Generate and render NASDAQ-100.
             *
             * WebP conversion and R2 upload are intentionally disabled.
             */
            try {

                PresentationPipeline.PresentationResult
                        nasdaqPresentation =
                        generateAndRenderPresentation(
                                "NASDAQ-100",
                                nasdaqResult.documentContent(),
                                "nasdaq-100-presentation.json"
                        );

                if (nasdaqPresentation != null) {

                    /*
                     * R2/WebP upload temporarily disabled.
                     *
                     * uploadIndexOutput(
                     *         "NASDAQ-100",
                     *         runDate,
                     *         nasdaqResult,
                     *         nasdaqPresentation
                     * );
                     */

                    successfulIndexes++;

                    System.out.println(
                            "NASDAQ-100 complete."
                    );
                }

            } catch (Exception e) {

                System.err.println(
                        "NASDAQ-100 processing failed: "
                                + e.getMessage()
                );

                e.printStackTrace();
            }

            if (successfulIndexes == 0) {

                throw new IllegalStateException(
                        "Processing failed for both indexes"
                );
            }

            System.out.println(
                    "Daily analytics completed for "
                            + successfulIndexes
                            + " index(es)."
            );

        } finally {

            /*
             * PresentationService owns the Gemini client
             * and therefore must be closed.
             */
            presentationService.close();
        }
    }

    /*
     * WebP/R2 functionality retained for possible future re-enablement.
     */
    private void uploadIndexOutput(
            String indexName,
            LocalDate runDate,
            ResearchPipeline.ResearchResult researchResult,
            PresentationPipeline.PresentationResult presentationResult) {

        System.out.println(
                "Converting presentation thumbnails to WebP: "
                        + indexName
        );

        var webpImages =
                imageService.toWebp(
                        presentationResult.slideImages()
                );

        System.out.println(
                "WebP conversion completed: "
                        + indexName
                        + " | images="
                        + webpImages.size()
        );

        GoogleService.DocumentArtifact document =
                createResearchDocumentArtifact(
                        indexName,
                        researchResult.documentContent()
                );

        System.out.println(
                "Uploading research document + WebP images to R2: "
                        + indexName
        );

        r2Service.upload(
                indexName,
                runDate,
                document,
                webpImages
        );

        System.out.println(
                "R2 upload completed: "
                        + indexName
        );
    }

    private GoogleService.DocumentArtifact
    createResearchDocumentArtifact(
            String indexName,
            String documentContent) {

        if (documentContent == null
                || documentContent.isBlank()) {

            throw new IllegalStateException(
                    "Research document content is empty for "
                            + indexName
            );
        }

        return new GoogleService.DocumentArtifact(
                "research.txt",
                documentContent.getBytes(
                        StandardCharsets.UTF_8
                ),
                "text/plain; charset=utf-8",
                ""
        );
    }

    private ResearchPipeline.ResearchResult getResearchResult(
            java.util.concurrent.Future<
                    ResearchPipeline.ResearchResult
                    > future,
            String indexName) {

        try {

            return future.get();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Research execution interrupted for "
                            + indexName,
                    e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Research execution failed for "
                            + indexName,
                    e
            );
        }
    }

    private PresentationPipeline.PresentationResult
    generateAndRenderPresentation(
            String indexName,
            String documentContent,
            String fileName) {

        System.out.println(
                "Starting presentation generation: "
                        + indexName
        );

        String presentationJson =
                presentationService.generatePresentationSpec(
                        indexName,
                        documentContent
                );

        if (presentationJson == null
                || presentationJson.isBlank()) {

            throw new IllegalStateException(
                    "Empty presentation specification for "
                            + indexName
            );
        }

        savePresentationSpec(
                fileName,
                presentationJson
        );

        PresentationSpec presentationSpec;

        try {

            presentationSpec =
                    objectMapper.readValue(
                            presentationJson,
                            PresentationSpec.class
                    );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Failed to parse Gemini presentation specification "
                            + "for "
                            + indexName,
                    e
            );
        }

        validatePresentationSpec(
                indexName,
                presentationSpec
        );

        System.out.println(
                "Presentation specification parsed: "
                        + indexName
                        + " | slides="
                        + presentationSpec.slides().size()
        );

        return presentationPipeline.execute(
                indexName,
                presentationSpec
        );
    }

    private void validatePresentationSpec(
            String indexName,
            PresentationSpec presentationSpec) {

        if (presentationSpec == null) {

            throw new IllegalStateException(
                    "Gemini returned a null presentation specification "
                            + "for "
                            + indexName
            );
        }

        if (presentationSpec.slides() == null
                || presentationSpec.slides().isEmpty()) {

            throw new IllegalStateException(
                    "Gemini presentation specification contains no slides "
                            + "for "
                            + indexName
            );
        }

        if (presentationSpec.index() == null
                || presentationSpec.index().isBlank()) {

            throw new IllegalStateException(
                    "Gemini presentation specification has no index "
                            + "for "
                            + indexName
            );
        }

        System.out.println(
                "Presentation specification validated: "
                        + indexName
        );
    }

    private void savePresentationSpec(
        String fileName,
        String presentationSpec) {

                try {

                        Path targetDirectory =
                                Path.of(
                                        "/tmp",
                                        "presentation-specs"
                                );

                        Files.createDirectories(
                                targetDirectory
                        );

                        Path output =
                                targetDirectory.resolve(
                                        fileName
                                );

                        Files.writeString(
                                output,
                                presentationSpec,
                                StandardCharsets.UTF_8
                        );

                        System.out.println(
                                "Saved presentation specification: "
                                        + output.toAbsolutePath()
                        );

                } catch (Exception e) {

                        throw new IllegalStateException(
                                "Failed to save presentation specification: "
                                        + fileName,
                                e
                        );
                }
        }
}