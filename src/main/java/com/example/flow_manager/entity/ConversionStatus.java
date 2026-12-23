package com.example.flow_manager.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConversionStatus {

    PROCESSING("В обработке"),
    SUCCESS("Успешно"),
    ERROR("Ошибка");

    private final String description;
}