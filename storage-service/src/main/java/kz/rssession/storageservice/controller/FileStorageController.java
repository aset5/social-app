package kz.rssession.storageservice.controller;

import kz.rssession.commons.dto.storage.FileObjectResponseDto;
import kz.rssession.storageservice.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileStorageController {

    private final FileStorageService fileStorageService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileObjectResponseDto uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "quality", defaultValue = "original") String quality
    ) {
        return fileStorageService.uploadFile(file, quality);
    }

    @GetMapping("/{fileId}")
    public FileObjectResponseDto getFileById(@PathVariable UUID fileId) {
        return fileStorageService.getFileById(fileId);
    }

    @GetMapping
    public List<FileObjectResponseDto> getAllFiles() {
        return fileStorageService.getAllFiles();
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> downloadFile(@PathVariable UUID fileId) {
        FileObjectResponseDto fileInfo = fileStorageService.getFileById(fileId);
        byte[] fileContent = fileStorageService.downloadFile(fileId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(fileInfo.getFileType()));
        headers.setContentDispositionFormData("attachment", fileInfo.getOriginalFileName());

        return ResponseEntity.ok()
                .headers(headers)
                .body(fileContent);
    }

    @DeleteMapping("/{fileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFile(@PathVariable UUID fileId) {
        fileStorageService.deleteFile(fileId);
    }
}

