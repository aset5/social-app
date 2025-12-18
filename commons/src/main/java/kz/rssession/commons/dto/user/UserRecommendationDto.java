package kz.rssession.commons.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO for user recommendations (People You May Know)
 * Similar to Instagram's "Suggestions for You"
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRecommendationDto {

    private UUID userId;
    private String username;
    private String name;
    private UUID avatarFileId;
    
    // Recommendation metrics
    private int mutualConnectionsCount; // Number of mutual followers/following
    private int commonFollowersCount;  // Number of common followers
    private int commonFollowingCount;  // Number of common following
    private int recommendationScore;   // Calculated score for ranking
    
    // Relationship status
    private boolean isFollowing;
    private boolean isFollowedBy;
}

