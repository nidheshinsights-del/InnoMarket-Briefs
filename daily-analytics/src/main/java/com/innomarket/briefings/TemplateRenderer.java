package com.innomarket.briefings;

import com.google.api.services.slides.v1.model.AffineTransform;
import com.google.api.services.slides.v1.model.CreateShapeRequest;
import com.google.api.services.slides.v1.model.Dimension;
import com.google.api.services.slides.v1.model.InsertTextRequest;
import com.google.api.services.slides.v1.model.PageElementProperties;
import com.google.api.services.slides.v1.model.Range;
import com.google.api.services.slides.v1.model.Request;
import com.google.api.services.slides.v1.model.RgbColor;
import com.google.api.services.slides.v1.model.ShapeBackgroundFill;
import com.google.api.services.slides.v1.model.ShapeProperties;
import com.google.api.services.slides.v1.model.Size;
import com.google.api.services.slides.v1.model.SolidFill;
import com.google.api.services.slides.v1.model.TextStyle;
import com.google.api.services.slides.v1.model.UpdateShapePropertiesRequest;
import com.google.api.services.slides.v1.model.UpdateTextStyleRequest;
import com.google.api.services.slides.v1.model.OptionalColor;
import com.google.api.services.slides.v1.model.OpaqueColor;
import com.innomarket.briefings.presentation.PresentationSpec;

import java.util.ArrayList;
import java.util.List;

public final class TemplateRenderer {

    /*
     * 16:9 Google Slides canvas.
     *
     * 13.333 x 7.5 inches
     * = 960 x 540 points.
     */
    private static final double SLIDE_WIDTH = 960.0;
    private static final double SLIDE_HEIGHT = 540.0;

    /*
     * Template-inspired colors.
     */
    private static final float BACKGROUND_R = 0.035F;
    private static final float BACKGROUND_G = 0.055F;
    private static final float BACKGROUND_B = 0.095F;

    private static final float WHITE_R = 0.96F;
    private static final float WHITE_G = 0.96F;
    private static final float WHITE_B = 0.97F;

    private static final float MUTED_R = 0.62F;
    private static final float MUTED_G = 0.66F;
    private static final float MUTED_B = 0.73F;

    private static final float BLUE_R = 0.28F;
    private static final float BLUE_G = 0.57F;
    private static final float BLUE_B = 0.96F;

    private static final float GREEN_R = 0.08F;
    private static final float GREEN_G = 0.88F;
    private static final float GREEN_B = 0.62F;

    private static final float BORDER_R = 0.90F;
    private static final float BORDER_G = 0.91F;
    private static final float BORDER_B = 0.94F;

    private static final float SEPARATOR_R = 0.18F;
    private static final float SEPARATOR_G = 0.21F;
    private static final float SEPARATOR_B = 0.28F;

    /**
     * Renders a Gemini-generated presentation slide through the
     * existing deterministic template renderer.
     */
    public void renderSlide(
            GoogleSlidesService googleSlidesService,
            String presentationId,
            String slideId,
            PresentationSpec.SlideSpec slideSpec) {

        if (slideSpec == null) {
            throw new IllegalArgumentException(
                    "Slide specification must not be null"
            );
        }

        String description = buildDescription(slideSpec);

        String marketValuation =
                extractItemHeadline(slideSpec, 0, "N/A");

        String singleDayRally =
                extractItemHeadline(slideSpec, 1, "N/A");

        String primaryCatalyst =
                extractPrimaryCatalyst(slideSpec);

        MarketNewsSlide slide =
                new MarketNewsSlide(
                        "",
                        nullToEmpty(slideSpec.title()),
                        description,
                        marketValuation,
                        singleDayRally,
                        primaryCatalyst
                );

        renderMarketNewsSlide(
                googleSlidesService,
                presentationId,
                slideId,
                slide
        );
    }

    private String buildDescription(
            PresentationSpec.SlideSpec slideSpec) {

        List<String> parts = new ArrayList<>();

        if (slideSpec.subtitle() != null
                && !slideSpec.subtitle().isBlank()) {
            parts.add(slideSpec.subtitle().trim());
        }

        if (slideSpec.bullets() != null) {
            slideSpec.bullets()
                    .stream()
                    .filter(bullet ->
                            bullet != null
                                    && !bullet.isBlank())
                    .limit(3)
                    .forEach(bullet ->
                            parts.add("• " + bullet.trim()));
        }

        return String.join("\n", parts);
    }

    private String extractItemHeadline(
            PresentationSpec.SlideSpec slideSpec,
            int index,
            String fallback) {

        if (slideSpec.items() == null
                || index >= slideSpec.items().size()) {
            return fallback;
        }

        PresentationSpec.ItemSpec item =
                slideSpec.items().get(index);

        if (item == null) {
            return fallback;
        }

        if (item.headline() != null
                && !item.headline().isBlank()) {
            return item.headline().trim();
        }

        if (item.name() != null
                && !item.name().isBlank()) {
            return item.name().trim();
        }

        return fallback;
    }

    private String extractPrimaryCatalyst(
            PresentationSpec.SlideSpec slideSpec) {

        if (slideSpec.items() != null
                && !slideSpec.items().isEmpty()) {

            PresentationSpec.ItemSpec item =
                    slideSpec.items().get(0);

            if (item != null) {

                if (item.details() != null
                        && !item.details().isBlank()) {
                    return item.details().trim();
                }

                if (item.name() != null
                        && !item.name().isBlank()) {
                    return item.name().trim();
                }
            }
        }

        if (slideSpec.sources() != null
                && !slideSpec.sources().isEmpty()) {
            return "See sources";
        }

        return "N/A";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public void renderMarketNewsSlide(
            GoogleSlidesService googleSlidesService,
            String presentationId,
            String slideId,
            MarketNewsSlide slide) {

        List<Request> requests = new ArrayList<>();

        /*
         * Background.
         */
        requests.add(
                createRectangle(
                        slideId,
                        "background_rect",
                        0,
                        0,
                        SLIDE_WIDTH,
                        SLIDE_HEIGHT,
                        BACKGROUND_R,
                        BACKGROUND_G,
                        BACKGROUND_B
                )
        );

        /*
         * Main content frame.
         *
         * The frame is represented by four thin rectangles.
         */
        requests.add(
                createRectangle(
                        slideId,
                        "frame_top",
                        165,
                        145,
                        630,
                        1,
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        requests.add(
                createRectangle(
                        slideId,
                        "frame_bottom",
                        165,
                        417,
                        630,
                        1,
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        requests.add(
                createRectangle(
                        slideId,
                        "frame_left",
                        165,
                        145,
                        1,
                        272,
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        requests.add(
                createRectangle(
                        slideId,
                        "frame_right",
                        794,
                        145,
                        1,
                        272,
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        /*
         * Date.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "date_text",
                        slide.date(),
                        810,
                        38,
                        110,
                        25,
                        10,
                        false,
                        MUTED_R,
                        MUTED_G,
                        MUTED_B
                )
        );

        /*
         * Small calendar indicator.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "calendar_icon",
                        "▣",
                        792,
                        38,
                        18,
                        18,
                        10,
                        false,
                        BLUE_R,
                        BLUE_G,
                        BLUE_B
                )
        );

        /*
         * Headline.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "headline_text",
                        slide.headline(),
                        200,
                        178,
                        565,
                        92,
                        30,
                        true,
                        WHITE_R,
                        WHITE_G,
                        WHITE_B
                )
        );

        /*
         * Description.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "description_text",
                        slide.description(),
                        200,
                        285,
                        560,
                        55,
                        14,
                        false,
                        MUTED_R,
                        MUTED_G,
                        MUTED_B
                )
        );

        /*
         * Horizontal divider.
         */
        requests.add(
                createRectangle(
                        slideId,
                        "horizontal_divider",
                        200,
                        350,
                        565,
                        1,
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        /*
         * Metric 1.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "metric_1_value",
                        slide.marketValuation(),
                        200,
                        369,
                        120,
                        28,
                        18,
                        true,
                        BLUE_R,
                        BLUE_G,
                        BLUE_B
                )
        );

        requests.add(
                createTextBox(
                        slideId,
                        "metric_1_label",
                        "MARKET VALUATION",
                        200,
                        397,
                        120,
                        22,
                        9,
                        false,
                        MUTED_R,
                        MUTED_G,
                        MUTED_B
                )
        );

        /*
         * Separator 1.
         */
        requests.add(
                createRectangle(
                        slideId,
                        "separator_1",
                        325,
                        367,
                        1,
                        43,
                        SEPARATOR_R,
                        SEPARATOR_G,
                        SEPARATOR_B
                )
        );

        /*
         * Metric 2.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "metric_2_value",
                        slide.singleDayRally(),
                        352,
                        369,
                        120,
                        28,
                        18,
                        true,
                        GREEN_R,
                        GREEN_G,
                        GREEN_B
                )
        );

        requests.add(
                createTextBox(
                        slideId,
                        "metric_2_label",
                        "SINGLE-DAY RALLY",
                        352,
                        397,
                        120,
                        22,
                        9,
                        false,
                        MUTED_R,
                        MUTED_G,
                        MUTED_B
                )
        );

        /*
         * Separator 2.
         */
        requests.add(
                createRectangle(
                        slideId,
                        "separator_2",
                        475,
                        367,
                        1,
                        43,
                        SEPARATOR_R,
                        SEPARATOR_G,
                        SEPARATOR_B
                )
        );

        /*
         * Catalyst.
         */
        requests.add(
                createTextBox(
                        slideId,
                        "catalyst_value",
                        slide.primaryCatalyst(),
                        502,
                        369,
                        250,
                        28,
                        17,
                        true,
                        WHITE_R,
                        WHITE_G,
                        WHITE_B
                )
        );

        requests.add(
                createTextBox(
                        slideId,
                        "catalyst_label",
                        "PRIMARY CATALYST",
                        502,
                        397,
                        180,
                        22,
                        9,
                        false,
                        MUTED_R,
                        MUTED_G,
                        MUTED_B
                )
        );

        /*
         * Create all objects first.
         */
        googleSlidesService.batchUpdate(
                presentationId,
                requests
        );

        /*
         * Apply rectangle fills after the objects exist.
         *
         * The previous implementation passed RGB values to
         * createRectangle() but never applied those colors to
         * Google Slides ShapeProperties.
         */
        List<Request> shapeStyleRequests = new ArrayList<>();

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "background_rect",
                        BACKGROUND_R,
                        BACKGROUND_G,
                        BACKGROUND_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "frame_top",
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "frame_bottom",
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "frame_left",
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "frame_right",
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "horizontal_divider",
                        BORDER_R,
                        BORDER_G,
                        BORDER_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "separator_1",
                        SEPARATOR_R,
                        SEPARATOR_G,
                        SEPARATOR_B
                )
        );

        shapeStyleRequests.add(
                createRectangleStyle(
                        slideId,
                        "separator_2",
                        SEPARATOR_R,
                        SEPARATOR_G,
                        SEPARATOR_B
                )
        );

        googleSlidesService.batchUpdate(
                presentationId,
                shapeStyleRequests
        );

        /*
         * Text insertion and styling are applied after the
         * text-box shapes exist.
         */
        applyTextOperations(
                googleSlidesService,
                presentationId,
                slideId,
                slide
        );
    }

        /**
     * Makes a Google Slides object ID unique across the entire
     * presentation while keeping it within Google Slides'
     * maximum 50-character object ID length.
     */
    private String objectId(
            String slideId,
            String objectId) {

        String slidePrefix = slideId;

        if (slidePrefix.startsWith("slide_")) {
            slidePrefix = slidePrefix.substring("slide_".length());
        }

        if (slidePrefix.length() > 8) {
            slidePrefix = slidePrefix.substring(0, 8);
        }

        return "s" + slidePrefix + "_" + objectId;
    }

    private Request createTextBox(
            String slideId,
            String objectId,
            String text,
            double x,
            double y,
            double width,
            double height,
            double fontSize,
            boolean bold,
            float red,
            float green,
            float blue) {

        return new Request()
                .setCreateShape(
                        new CreateShapeRequest()
                                .setObjectId(
                                        objectId(
                                                slideId,
                                                objectId
                                        )
                                )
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
                );
    }

    private Request createRectangle(
            String slideId,
            String objectId,
            double x,
            double y,
            double width,
            double height,
            float red,
            float green,
            float blue) {

        return new Request()
                .setCreateShape(
                        new CreateShapeRequest()
                                .setObjectId(
                                        objectId(
                                                slideId,
                                                objectId
                                        )
                                )
                                .setShapeType("RECTANGLE")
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
                );
    }

    private Request createRectangleStyle(
            String slideId,
            String objectId,
            float red,
            float green,
            float blue) {

        return new Request()
                .setUpdateShapeProperties(
                        new UpdateShapePropertiesRequest()
                                .setObjectId(
                                        objectId(
                                                slideId,
                                                objectId
                                        )
                                )
                                .setShapeProperties(
                                        new ShapeProperties()
                                                .setShapeBackgroundFill(
                                                        new ShapeBackgroundFill()
                                                                .setPropertyState("RENDERED")
                                                                .setSolidFill(
                                                                        new SolidFill()
                                                                                .setColor(
                                                                                        new OpaqueColor()
                                                                                                .setRgbColor(
                                                                                                        new RgbColor()
                                                                                                                .setRed(red)
                                                                                                                .setGreen(green)
                                                                                                                .setBlue(blue)
                                                                                                )
                                                                                )
                                                                )
                                                )
                                )
                                .setFields("shapeBackgroundFill")
                );
    }

    private void applyTextOperations(
            GoogleSlidesService googleSlidesService,
            String presentationId,
            String slideId,
            MarketNewsSlide slide) {

        List<TextOperation> operations =
                List.of(
                        new TextOperation(
                                "date_text",
                                slide.date(),
                                10,
                                false,
                                MUTED_R,
                                MUTED_G,
                                MUTED_B
                        ),
                        new TextOperation(
                                "calendar_icon",
                                "▣",
                                10,
                                false,
                                BLUE_R,
                                BLUE_G,
                                BLUE_B
                        ),
                        new TextOperation(
                                "headline_text",
                                slide.headline(),
                                30,
                                true,
                                WHITE_R,
                                WHITE_G,
                                WHITE_B
                        ),
                        new TextOperation(
                                "description_text",
                                slide.description(),
                                14,
                                false,
                                MUTED_R,
                                MUTED_G,
                                MUTED_B
                        ),
                        new TextOperation(
                                "metric_1_value",
                                slide.marketValuation(),
                                18,
                                true,
                                BLUE_R,
                                BLUE_G,
                                BLUE_B
                        ),
                        new TextOperation(
                                "metric_1_label",
                                "MARKET VALUATION",
                                9,
                                false,
                                MUTED_R,
                                MUTED_G,
                                MUTED_B
                        ),
                        new TextOperation(
                                "metric_2_value",
                                slide.singleDayRally(),
                                18,
                                true,
                                GREEN_R,
                                GREEN_G,
                                GREEN_B
                        ),
                        new TextOperation(
                                "metric_2_label",
                                "SINGLE-DAY RALLY",
                                9,
                                false,
                                MUTED_R,
                                MUTED_G,
                                MUTED_B
                        ),
                        new TextOperation(
                                "catalyst_value",
                                slide.primaryCatalyst(),
                                17,
                                true,
                                WHITE_R,
                                WHITE_G,
                                WHITE_B
                        ),
                        new TextOperation(
                                "catalyst_label",
                                "PRIMARY CATALYST",
                                9,
                                false,
                                MUTED_R,
                                MUTED_G,
                                MUTED_B
                        )
                );

        List<Request> requests =
                new ArrayList<>();

        for (TextOperation operation : operations) {

            if (operation.text() == null
                    || operation.text().isBlank()) {
                continue;
            }

            String namespacedObjectId =
                    objectId(
                            slideId,
                            operation.objectId()
                    );

            requests.add(
                    new Request()
                            .setInsertText(
                                    new InsertTextRequest()
                                            .setObjectId(
                                                    namespacedObjectId
                                            )
                                            .setInsertionIndex(0)
                                            .setText(
                                                    operation.text()
                                            )
                            )
            );

            TextStyle style =
                    new TextStyle()
                            .setFontFamily("Arial")
                            .setFontSize(
                                    new Dimension()
                                            .setMagnitude(
                                                    operation.fontSize()
                                            )
                                            .setUnit("PT")
                            )
                            .setBold(
                                    operation.bold()
                            )
                            .setForegroundColor(
                                    new OptionalColor()
                                            .setOpaqueColor(
                                                    new OpaqueColor()
                                                            .setRgbColor(
                                                                    new RgbColor()
                                                                            .setRed(
                                                                                    operation.red()
                                                                            )
                                                                            .setGreen(
                                                                                    operation.green()
                                                                            )
                                                                            .setBlue(
                                                                                    operation.blue()
                                                                            )
                                                            )
                                            )
                            );

            requests.add(
                    new Request()
                            .setUpdateTextStyle(
                                    new UpdateTextStyleRequest()
                                            .setObjectId(
                                                    namespacedObjectId
                                            )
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
                                            )
                            )
            );
        }

        googleSlidesService.batchUpdate(
                presentationId,
                requests
        );
    }

    public record MarketNewsSlide(
            String date,
            String headline,
            String description,
            String marketValuation,
            String singleDayRally,
            String primaryCatalyst
    ) {
    }

    private record TextOperation(
            String objectId,
            String text,
            double fontSize,
            boolean bold,
            float red,
            float green,
            float blue
    ) {
    }
}