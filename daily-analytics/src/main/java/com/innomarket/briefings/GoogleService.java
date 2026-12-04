package com.innomarket.briefings;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.docs.v1.Docs;
import com.google.api.services.docs.v1.DocsScopes;
import com.google.api.services.slides.v1.SlidesScopes;
import com.google.api.services.docs.v1.model.BatchUpdateDocumentRequest;
import com.google.api.services.docs.v1.model.Document;
import com.google.api.services.docs.v1.model.Body;
import com.google.api.services.docs.v1.model.EndOfSegmentLocation;
import com.google.api.services.docs.v1.model.InsertPageBreakRequest;
import com.google.api.services.docs.v1.model.InsertTextRequest;
import com.google.api.services.docs.v1.model.Paragraph;
import com.google.api.services.docs.v1.model.ParagraphElement;
import com.google.api.services.docs.v1.model.Request;
import com.google.api.services.docs.v1.model.StructuralElement;
import com.google.api.services.docs.v1.model.TextRun;
import com.innomarket.briefings.llm.LlmResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.List;

public final class GoogleService {

    private static final GsonFactory JSON_FACTORY =
            GsonFactory.getDefaultInstance();

    private final Docs docs;

    public GoogleService(Config config) {
        try {
            NetHttpTransport httpTransport =
                    GoogleNetHttpTransport.newTrustedTransport();

            this.docs = new Docs.Builder(
                    httpTransport,
                    JSON_FACTORY,
                    GoogleAuthService.createCredential(httpTransport)
            )
                    .setApplicationName("Daily Analytics")
                    .build();

        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException(
                    "Failed to initialize Google Docs service",
                    e
            );
        }
    }

    public DocumentArtifact createDocument(
            String indexName,
            List<LlmResponse> responses) {

        String title =
                "Daily Market Briefing - " + indexName;

        try {
            /*
             * Google Docs API expects a Document object when
             * creating a document.
             */
            Document document =
                    docs.documents()
                            .create(
                                    new Document()
                                            .setTitle(title)
                            )
                            .execute();

            String documentId =
                    document.getDocumentId();

            List<Request> requests =
                    new ArrayList<>();

            /*
             * Build the exact textual representation that is also
             * retained in DocumentArtifact for R2.
             */
            StringBuilder documentContent =
                    new StringBuilder();

            for (int i = 0; i < responses.size(); i++) {

                LlmResponse response =
                        responses.get(i);

                String text =
                        response.originalText();

                if (text == null) {
                    text = "";
                }

                documentContent.append(text);

                /*
                 * Preserve the intended layout:
                 *
                 * response 1
                 * page break
                 * blank page
                 * page break
                 * response 2
                 *
                 * The Google Docs API represents page breaks using
                 * InsertPageBreakRequest.
                 */
                if (i < responses.size() - 1) {

                    requests.add(
                            new Request()
                                    .setInsertPageBreak(
                                            new InsertPageBreakRequest()
                                                    .setEndOfSegmentLocation(
                                                            new EndOfSegmentLocation()
                                                    )
                                    )
                    );

                    requests.add(
                            new Request()
                                    .setInsertText(
                                            new InsertTextRequest()
                                                    .setEndOfSegmentLocation(
                                                            new EndOfSegmentLocation()
                                                    )
                                                    .setText("\n")
                                    )
                    );

                    requests.add(
                            new Request()
                                    .setInsertPageBreak(
                                            new InsertPageBreakRequest()
                                                    .setEndOfSegmentLocation(
                                                            new EndOfSegmentLocation()
                                                    )
                                    )
                    );

                    /*
                     * Keep the locally retained document content
                     * consistent with the logical document.
                     */
                    documentContent.append("\n\n");
                }
            }

            /*
             * Insert all LLM responses into the newly created
             * Google document.
             */
            for (int i = 0; i < responses.size(); i++) {

                LlmResponse response =
                        responses.get(i);

                String text =
                        response.originalText();

                if (text == null) {
                    text = "";
                }

                requests.add(
                        new Request()
                                .setInsertText(
                                        new InsertTextRequest()
                                                .setEndOfSegmentLocation(
                                                        new EndOfSegmentLocation()
                                                )
                                                .setText(text)
                                )
                );

                if (i < responses.size() - 1) {

                    requests.add(
                            new Request()
                                    .setInsertPageBreak(
                                            new InsertPageBreakRequest()
                                                    .setEndOfSegmentLocation(
                                                            new EndOfSegmentLocation()
                                                    )
                                    )
                    );

                    requests.add(
                            new Request()
                                    .setInsertText(
                                            new InsertTextRequest()
                                                    .setEndOfSegmentLocation(
                                                            new EndOfSegmentLocation()
                                                    )
                                                    .setText("\n")
                                    )
                    );

                    requests.add(
                            new Request()
                                    .setInsertPageBreak(
                                            new InsertPageBreakRequest()
                                                    .setEndOfSegmentLocation(
                                                            new EndOfSegmentLocation()
                                                    )
                                    )
                    );
                }
            }

            if (!requests.isEmpty()) {

                BatchUpdateDocumentRequest batchRequest =
                        new BatchUpdateDocumentRequest()
                                .setRequests(requests);

                docs.documents()
                        .batchUpdate(
                                documentId,
                                batchRequest
                        )
                        .execute();
            }

            byte[] content =
                    documentContent
                            .toString()
                            .getBytes(StandardCharsets.UTF_8);

            return new DocumentArtifact(
                    title,
                    content,
                    "text/plain",
                    documentId
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to create Google Doc for "
                            + indexName,
                    e
            );
        }
    }

    /**
     * Reads the actual saved Google Doc from Google Docs.
     *
     * This is intentionally performed using the Google document ID
     * instead of reusing the original LLM response strings.
     */
    public String readDocument(String documentId) {

        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Google document ID is required"
            );
        }

        try {
            Document document =
                    docs.documents()
                            .get(documentId)
                            .execute();

            Body body =
                    document.getBody();

            if (body == null ||
                    body.getContent() == null) {

                return "";
            }

            StringBuilder content =
                    new StringBuilder();

            for (StructuralElement structuralElement
                    : body.getContent()) {

                Paragraph paragraph =
                        structuralElement.getParagraph();

                if (paragraph == null ||
                        paragraph.getElements() == null) {

                    continue;
                }

                for (ParagraphElement paragraphElement
                        : paragraph.getElements()) {

                    TextRun textRun =
                            paragraphElement.getTextRun();

                    if (textRun == null) {
                        continue;
                    }

                    String text =
                            textRun.getContent();

                    if (text != null) {
                        content.append(text);
                    }
                }
            }

            return content.toString();

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to read Google Doc: "
                            + documentId,
                    e
            );
        }
    }

    public record DocumentArtifact(
            String fileName,
            byte[] content,
            String contentType,
            String documentId
    ) {
    }
}