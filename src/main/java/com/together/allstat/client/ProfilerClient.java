package com.together.allstat.client;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Клиент к profiler-service.
 * Получает информацию о паре (connectedAt) для расчёта "дней вместе".
 */
@Slf4j
@Component
public class ProfilerClient {

    private final WebClient webClient;

    public ProfilerClient(@Value("${services.profiler-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    /**
     * GET /api/partner — данные о партнёре текущего пользователя.
     * Возвращает пустой Optional если партнёра нет (204) или ошибка.
     */
    public Optional<PartnerDto> getPartner(Long userId) {
        try {
            var result = webClient.get()
                    .uri("/api/partner")
                    .header("X-User-Id", String.valueOf(userId))
                    .exchangeToMono(r -> {
                        if (r.statusCode().value() == 204) {
                            return reactor.core.publisher.Mono.empty();
                        }
                        return r.bodyToMono(PartnerDto.class);
                    })
                    .block();
            return Optional.ofNullable(result);
        } catch (Exception e) {
            log.warn("ProfilerClient.getPartner failed for userId={}: {}", userId, e.getMessage());
            return Optional.empty();
        }
    }

    // ── DTO отражает PartnerDto.PartnerResponse из profiler-service ───────

    @Data
    public static class PartnerDto {
        Long          partnerUserId;
        String        partnerName;
        String        partnerAvatarUrl;
        LocalDateTime connectedAt;  // когда создана пара — для "дней вместе"
    }
}