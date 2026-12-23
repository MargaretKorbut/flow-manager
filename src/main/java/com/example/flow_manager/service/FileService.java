package com.example.flow_manager.service;

import com.example.flow_manager.config.MinioProperties;
import com.example.flow_manager.dto.FileDownload;
import com.example.flow_manager.dto.FileStatusResponse;
import com.example.flow_manager.dto.FileUploadResponse;
import com.example.flow_manager.entity.ConversionStatus;
import com.example.flow_manager.entity.FileRecord;
import com.example.flow_manager.exception.ConvertedFileNotAvailableException;
import com.example.flow_manager.exception.FileRecordNotFoundException;
import com.example.flow_manager.exception.InvalidFileException;
import com.example.flow_manager.exception.StorageException;
import com.example.flow_manager.mapper.FileRecordMapper;
import com.example.flow_manager.messaging.event.ConvertedEvent;
import com.example.flow_manager.messaging.event.ToConvertEvent;
import com.example.flow_manager.repository.FileRecordRepository;
import com.example.flow_manager.storage.MinioFileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private static final int MAX_FILENAME_LENGTH = 255;
    private static final int MAX_ERROR_LENGTH = 1000;
    private static final String DEFAULT_FILENAME = "file";
    private static final String DEFAULT_PDF_NAME = "converted";
    private static final String SUCCESS_STATUS = "SUCCESS";
    private static final String UNKNOWN_ERROR = "Сервис конвертации сообщил об ошибке без описания";
    private static final String NO_PATH_ERROR = "Сервис конвертации не вернул путь к результату";

    private final FileRecordRepository fileRecordRepository;
    private final FileRecordMapper fileRecordMapper;
    private final MinioFileStorage storage;
    private final MinioProperties minioProperties;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public FileUploadResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Файл не передан или пустой");
        }

        String filename = extractFilename(file);
        String bucket = minioProperties.sourceBucket();
        String objectKey = UUID.randomUUID() + "/" + filename;

        try (InputStream stream = file.getInputStream()) {
            storage.upload(bucket, objectKey, stream, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new StorageException("Не удалось прочитать загружаемый файл", e);
        }

        try {
            FileRecord record = new FileRecord();
            record.setOriginalFilename(filename);
            record.setContentType(file.getContentType());
            record.setSizeBytes(file.getSize());
            record.setSourcePath(objectKey);
            record.setStatus(ConversionStatus.PROCESSING);

            FileRecord saved = fileRecordRepository.saveAndFlush(record);
            eventPublisher.publishEvent(new ToConvertEvent(saved.getId(), bucket, objectKey));
            return fileRecordMapper.toUploadResponse(saved);
        } catch (RuntimeException e) {
            storage.deleteQuietly(bucket, objectKey);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public FileStatusResponse getStatus(UUID id) {
        return fileRecordMapper.toStatusResponse(getActiveRecord(id));
    }

    @Transactional(readOnly = true)
    public FileDownload openConverted(UUID id) {
        FileRecord record = getActiveRecord(id);

        if (record.getStatus() == ConversionStatus.PROCESSING) {
            throw new ConvertedFileNotAvailableException("Конвертация файла ещё не завершена");
        }
        if (record.getStatus() == ConversionStatus.ERROR) {
            throw new ConvertedFileNotAvailableException(
                    "Конвертация файла завершилась ошибкой: " + record.getErrorMessage());
        }
        if (!StringUtils.hasText(record.getConvertedBucket()) || !StringUtils.hasText(record.getConvertedPath())) {
            throw new ConvertedFileNotAvailableException("Путь к сконвертированному файлу не найден");
        }

        InputStream content = storage.download(record.getConvertedBucket(), record.getConvertedPath());
        return new FileDownload(toPdfFilename(record.getOriginalFilename()), content);
    }

    @Transactional
    public void applyConversionResult(ConvertedEvent event) {
        UUID fileId = event.sourceEventId();
        Optional<FileRecord> found = fileRecordRepository.findByIdAndDeletedAtIsNull(fileId);
        if (found.isEmpty()) {
            log.warn("Получено событие converted для неизвестного файла {}, пропускаем", fileId);
            return;
        }

        FileRecord record = found.get();
        if (record.getStatus() != ConversionStatus.PROCESSING) {
            log.info("Повторное событие converted для файла {}: статус уже {}, пропускаем",
                    record.getId(), record.getStatus());
            return;
        }

        boolean success = SUCCESS_STATUS.equalsIgnoreCase(event.status());
        if (success && StringUtils.hasText(event.bucket()) && StringUtils.hasText(event.resultKey())) {
            record.setStatus(ConversionStatus.SUCCESS);
            record.setConvertedBucket(event.bucket());
            record.setConvertedPath(event.resultKey());
            record.setErrorMessage(null);
            log.info("Файл {} успешно сконвертирован: {}/{}", record.getId(), event.bucket(), event.resultKey());
        } else {
            String reason = success ? NO_PATH_ERROR : errorOrDefault(event.errorMessage());
            record.setStatus(ConversionStatus.ERROR);
            record.setErrorMessage(truncate(reason));
            log.warn("Конвертация файла {} завершилась ошибкой: {}", record.getId(), reason);
        }
    }

    private FileRecord getActiveRecord(UUID id) {
        return fileRecordRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FileRecordNotFoundException(id));
    }

    private String toPdfFilename(String originalFilename) {
        String base = StringUtils.stripFilenameExtension(originalFilename);
        return (StringUtils.hasText(base) ? base : DEFAULT_PDF_NAME) + ".pdf";
    }

    private String errorOrDefault(String message) {
        return StringUtils.hasText(message) ? message : UNKNOWN_ERROR;
    }

    private String truncate(String message) {
        return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
    }

    private String extractFilename(MultipartFile file) {
        String cleaned = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        String filename = StringUtils.getFilename(cleaned);
        if (!StringUtils.hasText(filename)) {
            return DEFAULT_FILENAME;
        }
        if (filename.length() > MAX_FILENAME_LENGTH) {
            throw new InvalidFileException("Имя файла длиннее " + MAX_FILENAME_LENGTH + " символов");
        }
        return filename;
    }
}