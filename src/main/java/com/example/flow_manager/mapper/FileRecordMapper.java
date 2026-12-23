package com.example.flow_manager.mapper;

import com.example.flow_manager.dto.FileStatusResponse;
import com.example.flow_manager.dto.FileUploadResponse;
import com.example.flow_manager.entity.FileRecord;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FileRecordMapper {

    FileUploadResponse toUploadResponse(FileRecord fileRecord);

    @Mapping(source = "status.description", target = "statusDescription")
    FileStatusResponse toStatusResponse(FileRecord fileRecord);
}