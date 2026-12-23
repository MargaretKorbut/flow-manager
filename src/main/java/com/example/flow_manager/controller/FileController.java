package com.example.flow_manager.controller;

import com.example.flow_manager.dto.FileDownload;
import com.example.flow_manager.dto.FileStatusResponse;
import com.example.flow_manager.dto.FileUploadResponse;
import com.example.flow_manager.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Tag(name = "Файлы", description = "Загрузка файлов на конвертацию, статус и скачивание результата")
public class FileController {

    private final FileService fileService;

    @Operation(summary = "Загрузить файл на конвертацию",
            description = "Возвращает id сразу, не дожидаясь конвертации")
    @ApiResponse(responseCode = "202", description = "Файл принят")
    @ApiResponse(responseCode = "400", description = "Файл не передан или пустой")
    @ApiResponse(responseCode = "413", description = "Файл слишком большой")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> upload(@RequestParam("file") MultipartFile file) {
        FileUploadResponse response = fileService.upload(file);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @Operation(summary = "Статус конвертации по id файла")
    @ApiResponse(responseCode = "200", description = "Статус получен")
    @ApiResponse(responseCode = "404", description = "Файл не найден")
    @GetMapping("/{id}/status")
    public ResponseEntity<FileStatusResponse> getStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(fileService.getStatus(id));
    }

    @Operation(summary = "Скачать сконвертированный PDF",
            description = "Доступно только после успешной конвертации")
    @ApiResponse(responseCode = "200", description = "PDF-файл")
    @ApiResponse(responseCode = "404", description = "Файл не найден")
    @ApiResponse(responseCode = "409", description = "Конвертация не завершена или закончилась ошибкой")
    @GetMapping("/{id}/download")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) {
        FileDownload download = fileService.openConverted(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new InputStreamResource(download.content()));
    }
}