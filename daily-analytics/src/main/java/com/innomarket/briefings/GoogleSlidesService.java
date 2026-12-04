package com.innomarket.briefings;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.docs.v1.DocsScopes;
import com.google.api.services.slides.v1.Slides;
import com.google.api.services.slides.v1.SlidesScopes;
import com.google.api.services.slides.v1.model.AffineTransform;
import com.google.api.services.slides.v1.model.BatchUpdatePresentationRequest;
import com.google.api.services.slides.v1.model.CreateShapeRequest;
import com.google.api.services.slides.v1.model.Dimension;
import com.google.api.services.slides.v1.model.InsertTextRequest;
import com.google.api.services.slides.v1.model.OptionalColor;
import com.google.api.services.slides.v1.model.OpaqueColor;
import com.google.api.services.slides.v1.model.Page;
import com.google.api.services.slides.v1.model.PageElementProperties;
import com.google.api.services.slides.v1.model.Presentation;
import com.google.api.services.slides.v1.model.Range;
import com.google.api.services.slides.v1.model.RgbColor;
import com.google.api.services.slides.v1.model.Request;
import com.google.api.services.slides.v1.model.Size;
import com.google.api.services.slides.v1.model.TextStyle;
import com.google.api.services.slides.v1.model.UpdateTextStyleRequest;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.UUID;

public final class GoogleSlidesService {

    private static final GsonFactory JSON_FACTORY =
            GsonFactory.getDefaultInstance();

    private static final String APPLICATION_NAME =
            "Nidhesh Perumal Market Briefings";

    private final Slides slides;

    public GoogleSlidesService() {
        try {
            HttpTransport httpTransport =
                    GoogleNetHttpTransport.newTrustedTransport();

            Credential credential =
                    GoogleAuthService.createCredential(httpTransport);

            this.slides =
                    new Slides.Builder(
                            httpTransport,
                            JSON_FACTORY,
                            credential
                    )
                            .setApplicationName(APPLICATION_NAME)
                            .build();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to initialize Google Slides service",
                    e
            );
        }
    }

    public String createPresentation(
            String title) {

        try {
            Presentation presentation =
                    new Presentation()
                            .setTitle(title);

            Presentation created =
                    slides.presentations()
                            .create(presentation)
                            .execute();

            if (created == null
                    || created.getPresentationId() == null
                    || created.getPresentationId().isBlank()) {

                throw new IllegalStateException(
                        "Google Slides returned an empty presentation ID"
                );
            }

            String presentationId =
                    created.getPresentationId();

            System.out.println(
                    "Google Slides presentation created: "
                            + presentationId
            );

            return presentationId;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to create Google Slides presentation: "
                            + title,
                    e
            );
        }
    }

    public String createBlankSlide(
            String presentationId) {

        String slideId =
                "slide_"
                        + UUID.randomUUID()
                        .toString()
                        .replace("-", "");

        try {
            CreateShapeRequest unused = null;

            com.google.api.services.slides.v1.model.CreateSlideRequest
                    createSlideRequest =
                    new com.google.api.services.slides.v1.model.CreateSlideRequest()
                            .setObjectId(slideId);

            Request request =
                    new Request()
                            .setCreateSlide(
                                    createSlideRequest
                            );

            slides.presentations()
                    .batchUpdate(
                            presentationId,
                            new BatchUpdatePresentationRequest()
                                    .setRequests(
                                            List.of(request)
                                    )
                    )
                    .execute();

            System.out.println(
                    "Google Slides slide created: "
                            + slideId
            );

            return slideId;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to create Google Slides slide",
                    e
            );
        }
    }

    public void addTitle(
            String presentationId,
            String slideId,
            String title) {

        String objectId =
                "title_"
                        + UUID.randomUUID()
                        .toString()
                        .replace("-", "");

        addTextBox(
                presentationId,
                slideId,
                objectId,
                title,
                40,
                30,
                640,
                60,
                28,
                true
        );
    }

    public void addSubtitle(
            String presentationId,
            String slideId,
            String subtitle) {

        String objectId =
                "subtitle_"
                        + UUID.randomUUID()
                        .toString()
                        .replace("-", "");

        addTextBox(
                presentationId,
                slideId,
                objectId,
                subtitle,
                40,
                90,
                640,
                45,
                16,
                false
        );
    }

    public void addBullets(
            String presentationId,
            String slideId,
            List<String> bullets) {

        if (bullets == null || bullets.isEmpty()) {
            return;
        }

        String objectId =
                "bullets_"
                        + UUID.randomUUID()
                        .toString()
                        .replace("-", "");

        String text =
                String.join(
                        "\n",
                        bullets
                );

        List<Request> requests =
                List.of(
                        new Request()
                                .setCreateShape(
                                        new CreateShapeRequest()
                                                .setObjectId(objectId)
                                                .setShapeType("TEXT_BOX")
                                                .setElementProperties(
                                                        new PageElementProperties()
                                                                .setPageObjectId(slideId)
                                                                .setSize(
                                                                        new Size()
                                                                                .setWidth(
                                                                                        new Dimension()
                                                                                                .setMagnitude(640.0)
                                                                                                .setUnit("PT")
                                                                                )
                                                                                .setHeight(
                                                                                        new Dimension()
                                                                                                .setMagnitude(360.0)
                                                                                                .setUnit("PT")
                                                                                )
                                                                )
                                                                .setTransform(
                                                                        new AffineTransform()
                                                                                .setScaleX(1.0)
                                                                                .setScaleY(1.0)
                                                                                .setTranslateX(40.0)
                                                                                .setTranslateY(145.0)
                                                                                .setUnit("PT")
                                                                )
                                                )
                                ),
                        new Request()
                                .setInsertText(
                                        new InsertTextRequest()
                                                .setObjectId(objectId)
                                                .setInsertionIndex(0)
                                                .setText(text)
                                )
                );

        try {
            slides.presentations()
                    .batchUpdate(
                            presentationId,
                            new BatchUpdatePresentationRequest()
                                    .setRequests(requests)
                    )
                    .execute();

            updateTextStyle(
                    presentationId,
                    objectId,
                    18,
                    false
            );

            createBullets(
                    presentationId,
                    objectId
            );

            System.out.println(
                    "Google Slides bullets added: "
                            + objectId
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to add bullet list to slide",
                    e
            );
        }
    }

    private void addTextBox(
            String presentationId,
            String slideId,
            String objectId,
            String text,
            double x,
            double y,
            double width,
            double height,
            double fontSize,
            boolean bold) {

        List<Request> requests =
                List.of(
                        new Request()
                                .setCreateShape(
                                        new CreateShapeRequest()
                                                .setObjectId(objectId)
                                                .setShapeType("TEXT_BOX")
                                                .setElementProperties(
                                                        new PageElementProperties()
                                                                .setPageObjectId(slideId)
                                                                .setSize(
                                                                        new Size()
                                                                                .setWidth(
                                                                                        new Dimension()
                                                                                                .setMagnitude(width)
                                                                                                .setUnit("PT")
                                                                                )
                                                                                .setHeight(
                                                                                        new Dimension()
                                                                                                .setMagnitude(height)
                                                                                                .setUnit("PT")
                                                                                )
                                                                )
                                                                .setTransform(
                                                                        new AffineTransform()
                                                                                .setScaleX(1.0)
                                                                                .setScaleY(1.0)
                                                                                .setTranslateX(x)
                                                                                .setTranslateY(y)
                                                                                .setUnit("PT")
                                                                )
                                                )
                                ),
                        new Request()
                                .setInsertText(
                                        new InsertTextRequest()
                                                .setObjectId(objectId)
                                                .setInsertionIndex(0)
                                                .setText(text)
                                )
                );

        try {
            slides.presentations()
                    .batchUpdate(
                            presentationId,
                            new BatchUpdatePresentationRequest()
                                    .setRequests(requests)
                    )
                    .execute();

            updateTextStyle(
                    presentationId,
                    objectId,
                    fontSize,
                    bold
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to add text box: "
                            + objectId,
                    e
            );
        }
    }

    private void updateTextStyle(
            String presentationId,
            String objectId,
            double fontSize,
            boolean bold) {

        TextStyle style =
                new TextStyle()
                        .setFontFamily("Arial")
                        .setFontSize(
                                new Dimension()
                                        .setMagnitude(fontSize)
                                        .setUnit("PT")
                        )
                        .setBold(bold)
                        .setForegroundColor(
                                new OptionalColor()
                                        .setOpaqueColor(
                                                new OpaqueColor()
                                                        .setRgbColor(
                                                                new RgbColor()
                                                                        .setRed(0.0F)
                                                                        .setGreen(0.0F)
                                                                        .setBlue(0.0F)
                                                        )
                                        )
                        );

        UpdateTextStyleRequest update =
                new UpdateTextStyleRequest()
                        .setObjectId(objectId)
                        .setTextRange(
                                new Range()
                                        .setType("ALL")
                        )
                        .setStyle(style)
                        .setFields(
                                "fontFamily,"
                                        + "fontSize,"
                                        + "bold,"
                                        + "foregroundColor"
                        );

        try {
            slides.presentations()
                    .batchUpdate(
                            presentationId,
                            new BatchUpdatePresentationRequest()
                                    .setRequests(
                                            List.of(
                                                    new Request()
                                                            .setUpdateTextStyle(
                                                                    update
                                                            )
                                            )
                                    )
                    )
                    .execute();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to style text: "
                            + objectId,
                    e
            );
        }
    }

    private void createBullets(
            String presentationId,
            String objectId) {

        com.google.api.services.slides.v1.model.CreateParagraphBulletsRequest
                bulletsRequest =
                new com.google.api.services.slides.v1.model.CreateParagraphBulletsRequest()
                        .setObjectId(objectId)
                        .setTextRange(
                                new Range()
                                        .setType("ALL")
                        )
                        .setBulletPreset(
                                "BULLET_DISC_CIRCLE_SQUARE"
                        );

        try {
            slides.presentations()
                    .batchUpdate(
                            presentationId,
                            new BatchUpdatePresentationRequest()
                                    .setRequests(
                                            List.of(
                                                    new Request()
                                                            .setCreateParagraphBullets(
                                                                    bulletsRequest
                                                            )
                                            )
                                    )
                    )
                    .execute();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to create bullets: "
                            + objectId,
                    e
            );
        }
    }

    /**
     * Executes arbitrary Google Slides batch-update requests.
     *
     * This is used by TemplateRenderer to construct a complete
     * template-faithful slide from a single request batch.
     */
    public void batchUpdate(
            String presentationId,
            List<Request> requests) {

        if (presentationId == null
                || presentationId.isBlank()) {
            throw new IllegalArgumentException(
                    "presentationId must not be blank"
            );
        }

        if (requests == null
                || requests.isEmpty()) {
            return;
        }

        try {
            slides.presentations()
                    .batchUpdate(
                            presentationId,
                            new BatchUpdatePresentationRequest()
                                    .setRequests(requests)
                    )
                    .execute();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to batch update Google Slides presentation: "
                            + presentationId,
                    e
            );
        }
    }

    public Page getSlide(
            String presentationId,
            String slideId) {

        try {
            Presentation presentation =
                    slides.presentations()
                            .get(presentationId)
                            .execute();

            if (presentation.getSlides() == null) {
                throw new IllegalStateException(
                        "Presentation contains no slides"
                );
            }

            return presentation
                    .getSlides()
                    .stream()
                    .filter(slide ->
                            slideId.equals(
                                    slide.getObjectId()
                            )
                    )
                    .findFirst()
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Slide not found: "
                                            + slideId
                            )
                    );

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to retrieve Google Slides slide: "
                            + slideId,
                    e
            );
        }
    }


    public byte[] getSlideThumbnailPng(
            String presentationId,
            String slideId) {

        try {
            var thumbnail =
                    slides.presentations()
                            .pages()
                            .getThumbnail(
                                    presentationId,
                                    slideId
                            )
                            .setThumbnailPropertiesMimeType("PNG")
                            .setThumbnailPropertiesThumbnailSize("LARGE")
                            .execute();

            if (thumbnail == null
                    || thumbnail.getContentUrl() == null
                    || thumbnail.getContentUrl().isBlank()) {

                throw new IllegalStateException(
                        "Google Slides returned an empty thumbnail URL"
                );
            }

            var request =
                    slides.getRequestFactory()
                            .buildGetRequest(
                                    new GenericUrl(
                                            thumbnail.getContentUrl()
                                    )
                            );

            var response = request.execute();

            try (var input = response.getContent()) {

                byte[] png = input.readAllBytes();

                if (png.length == 0) {
                    throw new IllegalStateException(
                            "Google Slides returned an empty thumbnail"
                    );
                }

                System.out.println(
                        "Google Slides thumbnail downloaded: "
                                + slideId
                                + " | bytes="
                                + png.length
                );

                return png;
            }

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to retrieve Google Slides thumbnail: "
                            + slideId,
                    e
            );
        }
    }

    public String getPresentationUrl(
            String presentationId) {

        return "https://docs.google.com/presentation/d/"
                + presentationId
                + "/edit";
    }
}