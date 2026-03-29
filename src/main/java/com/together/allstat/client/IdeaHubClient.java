package com.together.allstat.client;

import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Collections;
import java.util.List;

/**
 * Получает пачку идей из idea-hub для свайп-ленты.
 *
 * Запрос: GET /api/ideas?location={city}&afterId={cursor}&size={n}&sortBy=id&sortDir=asc
 * idea-hub вернёт только идеи с id > afterId, отсортированные по id ASC.
 */
@Slf4j
@Component
public class IdeaHubClient {

    private final WebClient webClient;

    public IdeaHubClient(@Value("${services.idea-hub-url}") String baseUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    /**
     * @param ideaId    id идеи
     * @return          Список ReviewInfo DTO
     */
    public List<ReviewInfo> getAllIdeaReviews(Long ideaId) {
        String uri = UriComponentsBuilder.fromPath("/api/reviews/idea/%s/all".formatted(ideaId))
                .build().toUriString();

        try {
            var page = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(AllIdeaReviewsResponse.class)
                    .block();

            return page != null ? page.getReviews() : Collections.emptyList();
        } catch (Exception e) {
            log.error("Failed to load reviews for idea id {}", ideaId, e);
            return Collections.emptyList();
        }
    }


    @Data
    @Builder
    public static class ReviewInfo {
        private Integer rating;   // 1–5
        private String comment;
        private String authorName;
    }

    @Data @Builder
    public static class AllIdeaReviewsResponse {
        private Long ideaId;
        List<ReviewInfo> reviews;
    }
}