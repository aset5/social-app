package kz.rssession.commons.dto.storage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileObjectResponseDto {

    private UUID id;
    private String originalFileName;
    private String fileType;
    private String quality;
    private Long size;
    private String storagePath;
    private LocalDateTime createdAt;
}

