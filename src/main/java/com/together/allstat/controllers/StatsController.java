package com.together.allstat.controllers;

import com.together.allstat.dto.StatsDto.*;
import com.together.allstat.services.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST-контроллер статистики.
 *
 * GET /api/stats/pair          — статистика текущей пары
 * GET /api/stats/ideas/{ideaId} — статистика конкретной идеи
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /**
     * Вся статистика пары: матчи, свидания, серия, категории, таймлайн.
     * Открывается из тайла "Статистика" в Любимке.
     */
    @GetMapping("/pair")
    public ResponseEntity<PairStats> getPairStats(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(statsService.getPairStats(userId));
    }

    /**
     * Статистика конкретной идеи: сколько пар сходили, сколько сохранили.
     * Показывается в карточке идеи.
     */
    @GetMapping("/ideas/{ideaId}")
    public ResponseEntity<IdeaStat> getIdeaStat(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long ideaId
    ) {
        return ResponseEntity.ok(statsService.getIdeaStat(ideaId, userId));
    }


}