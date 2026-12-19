package com.example.N4;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GroupSchedule(String group, Map<String, Day> days) {
}