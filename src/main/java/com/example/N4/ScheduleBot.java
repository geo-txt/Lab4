package com.example.N4;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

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
public class ScheduleBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private final String token;
    private final TelegramClient telegramClient;
    private final EtuApiClient apiClient;

    private static final LocalDate WEEK_ONE_MONDAY = LocalDate.of(2026, 8, 31);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("H:mm");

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

    private String tomorrowCommand(String[] parts) {
        if (parts.length != 2) {
            return "Формат: tomorrow 1111";
        }
        LocalDate date = LocalDate.now(ZoneId.of("Europe/Moscow")).plusDays(1);
        GroupSchedule schedule = apiClient.getSchedule(parts[1]);
        return formatDay(schedule, date.getDayOfWeek(), weekOf(date));
    }

    private String allCommand(String[] parts) {
        if (parts.length != 2) {
            return "Формат: all 1111";
        }
        GroupSchedule schedule = apiClient.getSchedule(parts[1]);
        StringBuilder result = new StringBuilder();
        for (String week : List.of("1", "2")) {
            result.append("Неделя ").append(week).append("\n");
            for (DayOfWeek day : DayOfWeek.values()) {
                if (!schedule.lessonsOn(day, week).isEmpty()) {
                    result.append("\n")
                            .append(day.getDisplayName(TextStyle.FULL, Locale.of("ru")))
                            .append("\n")
                            .append(formatDay(schedule, day, week))
                            .append("\n");
                }
            }
            result.append("\n");
        }
        return result.toString().strip();
    }

    private String dayCommand(String[] parts) {
        if (parts.length != 3) {
            return "Формат: monday 1 1111 (день, неделя, группа)";
        }
        DayOfWeek day = DayOfWeek.valueOf(parts[0].toUpperCase());
        String week = parts[1];
        if (!week.equals("1") && !week.equals("2")) {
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

    private String handle(String text) {
        String[] parts = text.trim().split("\\s+");
        String command = parts[0].toLowerCase();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        return switch (command) {
            case "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"
                    -> dayCommand(parts);
            case "tomorrow" -> tomorrowCommand(parts);
            case "all" -> allCommand(parts);
            case "near_lesson" -> nearLessonCommand(parts);
            default -> "Неизвестная команда. Примеры: monday 1 5353; all 5404; tomorrow 4785; near_lesson 5353";
        };
    }

    private void sendPart(long chatId, String text) {
        SendMessage message = SendMessage.builder().chatId(chatId).text(text).build();
        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void send(long chatId, String text) {
        while (text.length() > 4096) {
            int cut = text.lastIndexOf('\n', 4096);
            if (cut <= 0) cut = 4096;
            sendPart(chatId, text.substring(0, cut));
            text = text.substring(cut).stripLeading();
        }
        sendPart(chatId, text);
    }

    public ScheduleBot(@Value("${telegram.bot.token}") String token, EtuApiClient apiClient) {
        this.token = token;
        this.telegramClient = new OkHttpTelegramClient(token);
        this.apiClient = apiClient;
    }

    @Override
    public String getBotToken() {
        return token;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        long chatId = update.getMessage().getChatId();
        String reply;
        try {
            reply = handle(update.getMessage().getText());
        } catch (ScheduleUnavailableException e) {
            reply = "Не удалось получить расписание: " + e.getMessage();
        }
        send(chatId, reply);
    }
}