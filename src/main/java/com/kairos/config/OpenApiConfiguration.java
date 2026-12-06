package com.kairos.config;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Comparator;

@Configuration
public class OpenApiConfiguration {
    public static final String HEALTH_TAG = "Health";

    @Bean
    OpenApiCustomizer healthTagLast() {
        return openApi -> {
            if (openApi.getTags() != null) {
                var tags = new ArrayList<>(openApi.getTags());
                tags.sort(Comparator.comparing(tag -> HEALTH_TAG.equals(tag.getName())));
                openApi.setTags(tags);
            }
        };
    }
}
