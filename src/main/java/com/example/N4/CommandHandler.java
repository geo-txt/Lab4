package com.example.N4;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;
import java.time.temporal.ChronoUnit;
import java.time.format.TextStyle;
import java.util.Locale;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Component
public class CommandHandler {
    private final EtuApiClient apiClient;

    private static final LocalDate WEEK_ONE_MONDAY = LocalDate.of(2026, 8, 31);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("H:mm");

    public CommandHandler(EtuApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public String handle(String text) {
        String[] parts = text.trim().split("\\s+");
        String command = parts[0].toLowerCase();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        return switch (command) {
            case "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"
                    -> dayCommand(DayOfWeek.valueOf(command.toUpperCase()), parts);
            case "tomorrow" -> tomorrowCommand(parts);
            case "all" -> allCommand(parts);
            case "near_lesson" -> nearLessonCommand(parts);
            default -> "Неизвестная команда. Примеры: monday 1 5353; all 2 5404; tomorrow 4785; near_lesson 5353";
        };
    }

    private String weekOf(LocalDate date) {
        long weeks = ChronoUnit.WEEKS.between(WEEK_ONE_MONDAY, date);
        return weeks % 2 == 0 ? "1" : "2";
    }

    private String formatDay(GroupSchedule schedule, DayOfWeek day, String week) {
        List<Lesson> lessons = schedule.lessonsOn(day, week);
        if (lessons.isEmpty()) {
            return "Занятий нет";
        }
        return lessons.stream().map(Lesson::format).collect(Collectors.joining("\n"));
    }

    private boolean isValidWeek(String week) {
        return week.equals("1") || week.equals("2");
    }

    private String tomorrowCommand(String[] parts) {
        if (parts.length != 2) {
            return "Формат: tomorrow 1111";
        }
        LocalDate date = LocalDate.now(ZoneId.of("Europe/Moscow")).plusDays(1);
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        GroupSchedule schedule = apiClient.getSchedule(parts[1]);
        return formatDay(schedule, date.getDayOfWeek(), weekOf(date));
    }

    private String allCommand(String[] parts) {
        if (parts.length != 3) {
            return "Формат: all 1 5353 (неделя, группа)";
        }
        String week = parts[1];
        if (!isValidWeek(week)) {
            return "Неделя должна быть 1 или 2";
        }
        GroupSchedule schedule = apiClient.getSchedule(parts[2]);
        StringBuilder result = new StringBuilder();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (!schedule.lessonsOn(day, week).isEmpty()) {
                result.append(day.getDisplayName(TextStyle.FULL, Locale.of("ru")))
                        .append("\n")
                        .append(formatDay(schedule, day, week))
                        .append("\n\n");
            }
        }
        if (result.isEmpty()) {
            return "Занятий нет";
        }
        return result.toString().strip();
    }

    private String dayCommand(DayOfWeek day, String[] parts) {
        if (parts.length != 3) {
            return "Формат: monday 1 1111 (день, неделя, группа)";
        }
        String week = parts[1];
        if (!isValidWeek(week)) {
            return "Неделя должна быть 1 или 2";
        }
        return formatDay(apiClient.getSchedule(parts[2]), day, week);
    }

    private String nearLessonCommand(String[] parts) {
        if (parts.length != 2) {
            return "Формат: near_lesson 5353";
        }
        GroupSchedule schedule = apiClient.getSchedule(parts[1]);
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Europe/Moscow"));

        for (int i = 0; i < 14; i++) {
            LocalDate date = now.toLocalDate().plusDays(i);
            for (Lesson lesson : schedule.lessonsOn(date.getDayOfWeek(), weekOf(date))) {
                boolean notOver = i > 0
                        || LocalTime.parse(lesson.endTime(), TIME).isAfter(now.toLocalTime());
                if (notOver) {
                    return date.getDayOfMonth() + "." + date.getMonthValue() + "\n" + lesson.format();
                }
            }
        }
        return "Ближайших занятий не найдено";
    }
}