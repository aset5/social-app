package kz.rssession.commons.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Profile DTO with follow information (similar to Instagram profile)
 * Contains user profile data along with follow statistics and relationship status
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileDto {

    private UUID userId;
    private String username;
    private String name;
    private String bio;
    private UUID avatarFileId;
    
    // Follow statistics
    private long followersCount;
    private long followingCount;
    
    // Relationship status (from current user's perspective)
    private boolean isFollowing;
    private boolean isFollowedBy;
    private boolean isMutualFollow;
    private boolean isOwnProfile;
}

