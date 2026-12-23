package com.example.flow_manager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "file_records")
public class FileRecord extends BaseEntity {

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", length = 255)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "source_path", nullable = false, length = 512)
    private String sourcePath;

    @Column(name = "converted_bucket", length = 255)
    private String convertedBucket;

    @Column(name = "converted_path", length = 512)
    private String convertedPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ConversionStatus status;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;
}