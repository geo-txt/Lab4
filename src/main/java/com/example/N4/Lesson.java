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
}