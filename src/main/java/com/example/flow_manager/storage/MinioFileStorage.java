package com.example.flow_manager.storage;

import com.example.flow_manager.config.MinioProperties;
import com.example.flow_manager.exception.StorageException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioFileStorage {

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final MinioClient minioClient;
    private final MinioProperties properties;

    @PostConstruct
    void createBucketIfMissing() {
        createBucketIfMissing(properties.sourceBucket());
    }

    public void upload(String bucket, String objectName, InputStream stream, long size, String contentType) {
        String type = (contentType == null || contentType.isBlank()) ? DEFAULT_CONTENT_TYPE : contentType;
        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(stream, size, -1)
                    .contentType(type)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Не удалось сохранить файл в хранилище: " + bucket + "/" + objectName, e);
        }
    }

    public InputStream download(String bucket, String objectName) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Не удалось прочитать файл из хранилища: " + bucket + "/" + objectName, e);
        }
    }

    public void deleteQuietly(String bucket, String objectName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
        } catch (Exception e) {
            log.warn("Не удалось удалить файл {}/{} из хранилища", bucket, objectName, e);
        }
    }

    private void createBucketIfMissing(String bucket) {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("Создан бакет MinIO: {}", bucket);
            }
        } catch (Exception e) {
            throw new StorageException("Не удалось проверить или создать бакет: " + bucket, e);
        }
    }
}