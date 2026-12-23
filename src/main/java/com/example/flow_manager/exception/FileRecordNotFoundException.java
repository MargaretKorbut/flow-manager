package com.example.flow_manager.exception;

import java.util.UUID;

public class FileRecordNotFoundException extends RuntimeException {

    public FileRecordNotFoundException(UUID id) {
        super("Файл с id " + id + " не найден");
    }
}