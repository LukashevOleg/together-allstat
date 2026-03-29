package com.together.allstat.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO для страницы статистики пары.
 * Соответствует экрану datespot-stats.html.
 */
public class StatsDto {

    // ── Основной ответ ─────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PairStats {
        /**
         * Количество матчей (обоим понравилась идея)
         */
        long matchesCount;

        /**
         * Количество свиданий (COMPLETED + все принятые)
         */
        long datesCount;

        /**
         * Серия подряд: кол-во и описание, напр. "3 каждые выходные"
         */
        StreakInfo streak;

        /**
         * Топ-5 категорий по частоте
         */
        List<CategoryStat> topCategories;

        /**
         * Последние свидания — для таймлайна
         */
        List<DateHistoryItem> timeline;
    }

    // ── Серия ─────────────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StreakInfo {
        /**
         * Длина серии (кол-во недель/событий подряд)
         */
        int count;

        /**
         * Человекочитаемое описание, напр. "каждые выходные"
         */
        String description;
    }

    // ── Категория ─────────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryStat {
        String key;        // ROMANTIC, FOOD, ...
        String emoji;      // 🌹
        String label;      // Романтика
        long count;      // сколько раз
        int percent;    // 0–100, относительно топ-категории
    }

    // ── Элемент таймлайна ─────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DateHistoryItem {
        Long eventId;
        String ideaTitle;
        String ideaCategory;
        LocalDate date;
        String status;   // COMPLETED, ACCEPTED, CANCELLED, DECLINED
    }

    // ── Статистика по идее (для каталога) ────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IdeaStat {
        Long ideaId;
        long totalDates;   // сколько пар сходили на это свидание
        int percentPositiveReview;   // процент сколько положительных оценок (4 и 5)
    }
}