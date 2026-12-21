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
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ScheduleBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private String token;
    private TelegramClient telegramClient;
    private final EtuApiClient apiClient;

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

    private String handle(String text) {
        String[] parts = text.trim().split("\\s+");
        String command = parts[0].toLowerCase();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        return switch (command) {
            case "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"
                    -> dayCommand(parts);
            default -> "Неизвестная команда. Пример: monday 1 5353";
        };
    }

    private String dayCommand(String[] parts) {
        if (parts.length != 3) {
            return "Формат: monday 1 5353 (день, неделя, группа)";
        }
        DayOfWeek day = DayOfWeek.valueOf(parts[0].toUpperCase());
        String week = parts[1];
        if (!week.equals("1") && !week.equals("2")) {
            return "Неделя должна быть 1 или 2";
        }
        GroupSchedule schedule;
        try {
            schedule = apiClient.getSchedule(parts[2]);
        } catch (ScheduleUnavailableException e) {
            return "Не удалось получить расписание: " + e.getMessage();
        }
        List<Lesson> lessons = schedule.lessonsOn(day, week);
        if (lessons.isEmpty()) {
            return "Занятий нет";
        }
        return lessons.stream()
                .map(Lesson::format)
                .collect(Collectors.joining("\n"));
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        long chatId = update.getMessage().getChatId();
        send(chatId, handle(update.getMessage().getText()));
    }

    private void send(long chatId, String text) {
        SendMessage message = SendMessage.builder().chatId(chatId).text(text).build();
        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}