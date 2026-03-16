package com.together.allstat.client;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * Клиент к swipes-service.
 * Получает матчи для расчёта статистики.
 */
@Slf4j
@Component
public class SwipesClient {

    private final WebClient webClient;

    public SwipesClient(@Value("${services.swipes-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    /**
     * GET /api/swipes/matches — все матчи пользователя.
     */
    public List<MatchDto> getMatches(Long userId) {
        try {
            var result = webClient.get()
                    .uri("/api/swipes/matches")
                    .header("X-User-Id", String.valueOf(userId))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<MatchDto>>() {})
                    .block();
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            log.warn("SwipesClient.getMatches failed for userId={}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }

    // ── DTO отражает SwipeDto.MatchResponse из swipes-service ─────────────

    @Data
    public static class MatchDto {
        Long          id;
        Long          ideaId;
        String        ideaTitle;
        String        ideaCategory;
        Long          partnerUserId;
        String        partnerName;
        String        partnerAvatarUrl;
        LocalDateTime createdAt;
    }
}