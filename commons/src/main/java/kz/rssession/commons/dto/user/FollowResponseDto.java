package kz.rssession.commons.dto.user;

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
public class FollowResponseDto {

    private UUID id;
    private UUID followerId;
    private UUID followingId;
    private LocalDateTime createdAt;
}

