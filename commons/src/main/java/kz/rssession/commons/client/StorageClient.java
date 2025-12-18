package kz.rssession.commons.client;

import kz.rssession.commons.dto.storage.FileObjectResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.UUID;

@FeignClient(
        name = "storage-service",
        url = "${services.storage.url:http://localhost:8085}",
        path = "/api/files"
)
public interface StorageClient {

    @GetMapping("/{fileId}")
    FileObjectResponseDto getFileById(@PathVariable UUID fileId);

    @GetMapping
    List<FileObjectResponseDto> getAllFiles();
}

