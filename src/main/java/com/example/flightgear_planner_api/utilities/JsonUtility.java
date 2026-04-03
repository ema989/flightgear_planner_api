package com.example.flightgear_planner_api.utilities;

import java.util.Objects;

import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

@Service
public final class JsonUtility {

    private final ObjectMapper objectMapper;

    public JsonUtility(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper can't be null");
    }

    public <T> String toJson(T object) {
        return objectMapper.writeValueAsString(object);
    }

    public <T> String toPrettyJson(T object) {
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(object);
    }

    public <T> T fromJson(String json, Class<T> targetClass) {
        return objectMapper.readValue(json, targetClass);
    }

}
