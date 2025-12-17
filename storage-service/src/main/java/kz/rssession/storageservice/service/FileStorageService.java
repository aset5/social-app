package kz.rssession.storageservice.service;

import kz.rssession.commons.dto.storage.FileObjectResponseDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface FileStorageService {

    FileObjectResponseDto uploadFile(MultipartFile file, String quality);

    FileObjectResponseDto getFileById(UUID fileId);

    List<FileObjectResponseDto> getAllFiles();

    void deleteFile(UUID fileId);

    byte[] downloadFile(UUID fileId);
}

