package com.example.N4;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GroupSchedule(String group, Map<String, Day> days) {
    public List<Lesson> lessonsOn(DayOfWeek day, String week) {
        List<Lesson> result = new ArrayList<>();
        String key = String.valueOf(day.getValue() - 1);
        Day found = days.get(key);
        if (found == null) {
            return result;
        }
        for (Lesson lesson : found.lessons()) {
            if (lesson.week().equals(week)) {
                result.add(lesson);
            }
        }
        return result;
    }
}