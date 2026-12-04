package com.innomarket.briefings;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.innomarket.briefings.presentation.PresentationSpec;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class PresentationSpecSmokeTest {

    @Test
    void parsesPresentationSpecFixture() throws Exception {

        try (InputStream input =
                     getClass()
                             .getClassLoader()
                             .getResourceAsStream(
                                     "presentation/sample-presentation.json"
                             )) {

            assertNotNull(
                    input,
                    "Presentation specification fixture not found"
            );

            ObjectMapper mapper = new ObjectMapper();

            PresentationSpec spec =
                    mapper.readValue(
                            input,
                            PresentationSpec.class
                    );

            assertNotNull(spec);

            assertEquals(
                    "NIFTY-50",
                    spec.index()
            );

            assertEquals(
                    "NIFTY-50 Daily Market Briefing",
                    spec.title()
            );

            assertNotNull(spec.slides());
            assertEquals(1, spec.slides().size());

            PresentationSpec.SlideSpec slide =
                    spec.slides().get(0);

            assertEquals(1, slide.slideNumber());
            assertEquals("overview", slide.slideType());
            assertEquals(
                    "NIFTY-50 Market Overview",
                    slide.title()
            );

            assertNotNull(slide.bullets());
            assertEquals(2, slide.bullets().size());

            assertNotNull(slide.items());
            assertEquals(1, slide.items().size());

            PresentationSpec.ItemSpec item =
                    slide.items().get(0);

            assertEquals(
                    "Example Company",
                    item.name()
            );

            assertEquals(
                    "Material company development",
                    item.headline()
            );

            assertEquals(
                    "https://example.com/source",
                    item.source()
            );

            assertNotNull(slide.sources());
            assertEquals(1, slide.sources().size());

            System.out.println(
                    "PresentationSpec parsing smoke test passed"
            );

            System.out.println(
                    "Index: " + spec.index()
            );

            System.out.println(
                    "Slides: " + spec.slides().size()
            );
        }
    }
}