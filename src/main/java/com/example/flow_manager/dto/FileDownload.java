package com.example.flow_manager.dto;

import java.io.InputStream;

public record FileDownload(
        String filename,
        InputStream content
) {
}