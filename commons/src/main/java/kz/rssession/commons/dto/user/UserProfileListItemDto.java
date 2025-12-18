package kz.rssession.commons.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO for user profile list items (followers, following, mutual follows)
 * Contains minimal profile information for list views
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileListItemDto {

    private UUID userId;
    private String username;
    private String name;
    private UUID avatarFileId;
    
    // Relationship status
    private boolean isFollowing;
    private boolean isFollowedBy;
    private boolean isMutualFollow;
}

