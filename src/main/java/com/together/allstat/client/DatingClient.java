package com.together.allstat.client;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

/**
 * Клиент к dating-service.
 * Получает историю свиданий для расчёта статистики.
 */
@Slf4j
@Component
public class DatingClient {

    private final WebClient webClient;

    public DatingClient(@Value("${services.dating-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    /**
     * GET /api/dates/history — все прошедшие свидания пользователя.
     */
    public List<DateEventDto> getHistory(Long userId) {
        try {
            var result = webClient.get()
                    .uri("/api/dates/history")
                    .header("X-User-Id", String.valueOf(userId))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<DateEventDto>>() {})
                    .block();
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            log.warn("DatingClient.getHistory failed for userId={}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * GET /api/dates/chats — все активные события (PENDING + ACCEPTED + CANCELLED + DECLINED).
     */
    public List<DateEventDto> getAllChats(Long userId) {
        try {
            var result = webClient.get()
                    .uri("/api/dates/chats")
                    .header("X-User-Id", String.valueOf(userId))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<DateEventDto>>() {})
                    .block();
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            log.warn("DatingClient.getAllChats failed for userId={}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }

    // ── DTO отражает DateEventDto.Response из dating-service ──────────────

    @Data
    public static class DateEventDto {
        Long      id;
        Long      inviterId;
        Long      receiverId;
        Long      ideaId;
        String    ideaTitle;
        String    ideaCategory;
        LocalDate scheduledDate;
        LocalTime scheduledTime;
        Boolean   isSurprise;
        String    hint;
        String    source;
        String    status;  // PENDING | ACCEPTED | DECLINED | CANCELLED | COMPLETED
    }
}