package com.example.N4;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Lesson(
        String name,
        String subjectType,
        String teacher,
        String room,
        String week,
        @JsonProperty("start_time") String startTime,
        @JsonProperty("end_time") String endTime
) {
    public String format() {
        String result = startTime + "-" + endTime + " " + subjectType + ". " + name;
        boolean hasRoom = room != null && !room.isBlank();
        boolean hasTeacher = teacher != null && !teacher.isBlank();

        if (hasRoom || hasTeacher) {
            result = result + " (";
            if (hasRoom) {
                result = result + "ауд. " + room;
            }
            if (hasRoom && hasTeacher) {
                result = result + ", ";
            }
            if (hasTeacher) {
                result = result + teacher;
            }
            result = result + ")";
        }
        return result;
    }
}