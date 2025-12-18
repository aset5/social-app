package kz.rssession.commons.dto.user;

import kz.rssession.commons.enums.AccountStatus;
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
public class UserProfileDto {

    private UUID id;
    private UUID userId;
    private String username;
    private String name;
    private String bio;
    private AccountStatus accountStatus;
    private UUID avatarFileId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

