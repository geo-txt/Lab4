package com.example.N4;

import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class EtuApiClient {

    private RestClient restClient = RestClient.create("https://digital.etu.ru/api/mobile");

    public GroupSchedule getSchedule(String groupNumber) throws ScheduleUnavailableException {
        Map<String, GroupSchedule> response;
        try {
            response = restClient.get()
                    .uri("/schedule?groupNumber={group}", groupNumber)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, GroupSchedule>>() {});
        } catch (RestClientException e) {
            throw new ScheduleUnavailableException("Не удалось получить расписание", e);
        }

        if (response == null || response.get(groupNumber) == null) {
            throw new ScheduleUnavailableException("Группа не найдена: " + groupNumber);
        }
        return response.get(groupNumber);
    }
}