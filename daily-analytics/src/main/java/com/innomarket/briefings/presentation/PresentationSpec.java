package com.innomarket.briefings.presentation;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record PresentationSpec(

        String index,

        String title,

        String subtitle,

        List<SlideSpec> slides
) {

    public record SlideSpec(

            @JsonProperty("slide_number")
            int slideNumber,

            @JsonProperty("slide_type")
            String slideType,

            String title,

            String subtitle,

            List<String> bullets,

            List<ItemSpec> items,

            List<String> sources
    ) {
    }

    public record ItemSpec(

            String name,

            String headline,

            String details,

            String source
    ) {
    }
}