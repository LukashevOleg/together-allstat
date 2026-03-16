package com.together.allstat.services;

import com.together.allstat.client.DatingClient;
import com.together.allstat.client.SwipesClient;
import com.together.allstat.dto.StatsDto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatsService {

    private final DatingClient   datingClient;
    private final SwipesClient   swipesClient;
    // Эмодзи и метки категорий
    private static final Map<String, String> EMOJI = Map.of(
            "ROMANTIC",      "🌹",
            "FOOD",          "🍷",
            "OUTDOOR",       "🌲",
            "CULTURE",       "🎨",
            "RELAX",         "🧖",
            "ACTIVE",        "⚡",
            "ENTERTAINMENT", "🎭",
            "INDOOR",        "🏠",
            "WELLNESS",      "🧘",
            "OTHER",         "✨"
    );
    private static final Map<String, String> LABEL = Map.of(
            "ROMANTIC",      "Романтика",
            "FOOD",          "Гастро",
            "OUTDOOR",       "Природа",
            "CULTURE",       "Культура",
            "RELAX",         "Релакс",
            "ACTIVE",        "Активный отдых",
            "ENTERTAINMENT", "Развлечение",
            "INDOOR",        "Дома",
            "WELLNESS",      "Велнес",
            "OTHER",         "Другое"
    );

    // ── Основной метод ─────────────────────────────────────────────────────

    public PairStats getPairStats(Long userId) {
        // Параллельно запрашиваем все источники
        var allEvents  = datingClient.getAllChats(userId);
        var matches    = swipesClient.getMatches(userId);
// ── Базовые счётчики ───────────────────────────────────────────────
        long datesCount = allEvents.stream()
                .filter(e -> "ACCEPTED".equals(e.getStatus())
                        || "COMPLETED".equals(e.getStatus()))
                .count();

        long matchesCount = matches.size();

        // ── Серия ─────────────────────────────────────────────────────────
        StreakInfo streak = computeStreak(allEvents);

        // ── Категории ─────────────────────────────────────────────────────
        List<CategoryStat> topCategories = computeCategories(allEvents, matches);

        // ── Таймлайн ──────────────────────────────────────────────────────
        List<DateHistoryItem> timeline = allEvents.stream()
                .filter(e -> e.getScheduledDate() != null)
                .sorted(Comparator.comparing(
                        DatingClient.DateEventDto::getScheduledDate, Comparator.reverseOrder()))
                .limit(10)
                .map(e -> DateHistoryItem.builder()
                        .eventId(e.getId())
                        .ideaTitle(e.getIdeaTitle())
                        .ideaCategory(e.getIdeaCategory())
                        .date(e.getScheduledDate())
                        .status(e.getStatus())
                        .build())
                .collect(Collectors.toList());

        return PairStats.builder()
                .matchesCount(matchesCount)
                .datesCount(datesCount)
                .streak(streak)
                .topCategories(topCategories)
                .timeline(timeline)
                .build();
    }

    // ── Расчёт серии ──────────────────────────────────────────────────────

    /**
     * Считает серию подряд идущих недель с хотя бы одним свиданием.
     * Серия — это непрерывная последовательность недель (пн–вс) с событием.
     */
    private StreakInfo computeStreak(List<DatingClient.DateEventDto> events) {
        var dates = events.stream()
                .filter(e -> e.getScheduledDate() != null
                        && ("ACCEPTED".equals(e.getStatus()) || "COMPLETED".equals(e.getStatus())))
                .map(DatingClient.DateEventDto::getScheduledDate)
                .map(d -> d.with(java.time.temporal.WeekFields.ISO.dayOfWeek(), 1)) // понедельник недели
                .collect(Collectors.toCollection(TreeSet::new)); // сортировка по возрастанию

        if (dates.isEmpty()) return StreakInfo.builder().count(0).description("нет серии").build();

        // Считаем серию назад от последней недели
        List<LocalDate> sorted = new ArrayList<>(dates).reversed();
        int streak = 1;
        LocalDate prev = sorted.get(0);
        for (int i = 1; i < sorted.size(); i++) {
            LocalDate curr = sorted.get(i);
            if (prev.minusWeeks(1).equals(curr)) {
                streak++;
                prev = curr;
            } else {
                break;
            }
        }

        String description = streak >= 4 ? "каждые выходные" :
                streak >= 2 ? "подряд" : "на этой неделе";

        return StreakInfo.builder()
                .count(streak)
                .description(description)
                .build();
    }

    // ── Расчёт категорий ──────────────────────────────────────────────────

    /**
     * Топ-5 категорий по суммарной частоте (события + матчи).
     */
    private List<CategoryStat> computeCategories(
            List<DatingClient.DateEventDto> events,
            List<SwipesClient.MatchDto>     matches) {

        Map<String, Long> freq = new HashMap<>();

        // Учитываем принятые свидания (вес 2 — реальное намерение)
        events.stream()
                .filter(e -> e.getIdeaCategory() != null
                        && ("ACCEPTED".equals(e.getStatus()) || "COMPLETED".equals(e.getStatus())))
                .forEach(e -> freq.merge(e.getIdeaCategory(), 2L, Long::sum));

        // Учитываем матчи (вес 1 — обоим понравилось)
        matches.stream()
                .filter(m -> m.getIdeaCategory() != null)
                .forEach(m -> freq.merge(m.getIdeaCategory(), 1L, Long::sum));

        if (freq.isEmpty()) return Collections.emptyList();

        long maxCount = freq.values().stream().mapToLong(Long::longValue).max().orElse(1);

        return freq.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> CategoryStat.builder()
                        .key(e.getKey())
                        .emoji(EMOJI.getOrDefault(e.getKey(), "💡"))
                        .label(LABEL.getOrDefault(e.getKey(), e.getKey()))
                        .count(e.getValue())
                        .percent((int) Math.round(e.getValue() * 100.0 / maxCount))
                        .build())
                .collect(Collectors.toList());
    }

    // ── Статистика конкретной идеи ────────────────────────────────────────

    public IdeaStat getIdeaStat(Long ideaId, Long userId) {
        // Считаем сколько раз эта идея была использована как свидание
        long totalDates = datingClient.getAllChats(userId).stream()
                .filter(e -> ideaId.equals(e.getIdeaId())
                        && ("ACCEPTED".equals(e.getStatus()) || "COMPLETED".equals(e.getStatus())))
                .count();

        long matchesCount = swipesClient.getMatches(userId).stream()
                .filter(m -> ideaId.equals(m.getIdeaId()))
                .count();

        return IdeaStat.builder()
                .ideaId(ideaId)
                .totalDates(totalDates)
                .savesCount(0)   // TODO: подключить idea-hub /api/ideas/{id}/save count
                .matchesCount(matchesCount)
                .rating(0.0)     // TODO: подключить систему рейтингов
                .build();
    }
}