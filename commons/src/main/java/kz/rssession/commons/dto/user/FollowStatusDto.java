package kz.rssession.commons.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FollowStatusDto {

    private UUID userId;
    private boolean isFollowing;
    private boolean isFollowedBy;
    private boolean isMutualFollow;
}

