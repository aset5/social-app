package kz.rssession.postservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostStatsCacheService {

    private static final String POST_STATS_KEY_PREFIX = "post:stats:";
    private static final String POST_LIKES_KEY_PREFIX = "post:likes:";
    private static final long CACHE_TTL_HOURS = 24;

    private final RedisTemplate<String, Object> redisTemplate;

    public Long getCachedLikesCount(UUID postId) {
        String key = POST_STATS_KEY_PREFIX + postId;
        Object value = redisTemplate.opsForHash().get(key, "likesCount");
        if (value != null) {
            return value instanceof Number ? ((Number) value).longValue() : Long.parseLong(value.toString());
        }
        return null;
    }

    public Long getCachedCommentsCount(UUID postId) {
        String key = POST_STATS_KEY_PREFIX + postId;
        Object value = redisTemplate.opsForHash().get(key, "commentsCount");
        if (value != null) {
            return value instanceof Number ? ((Number) value).longValue() : Long.parseLong(value.toString());
        }
        return null;
    }

    public void cachePostStats(UUID postId, long likesCount, long commentsCount) {
        String key = POST_STATS_KEY_PREFIX + postId;
        redisTemplate.opsForHash().put(key, "likesCount", likesCount);
        redisTemplate.opsForHash().put(key, "commentsCount", commentsCount);
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Cached stats for post {}: likes={}, comments={}", postId, likesCount, commentsCount);
    }

    public void incrementLikesCount(UUID postId, UUID userId) {
        String statsKey = POST_STATS_KEY_PREFIX + postId;
        String likesKey = POST_LIKES_KEY_PREFIX + postId;
        
        redisTemplate.opsForSet().add(likesKey, userId.toString());
        redisTemplate.expire(likesKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        
        redisTemplate.opsForHash().increment(statsKey, "likesCount", 1);
        redisTemplate.expire(statsKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        
        log.debug("Incremented likes count for post {} by user {}", postId, userId);
    }

    public void decrementLikesCount(UUID postId, UUID userId) {
        String statsKey = POST_STATS_KEY_PREFIX + postId;
        String likesKey = POST_LIKES_KEY_PREFIX + postId;
        
        redisTemplate.opsForSet().remove(likesKey, userId.toString());
        
        Long count = redisTemplate.opsForHash().increment(statsKey, "likesCount", -1);
        if (count != null && count <= 0) {
            redisTemplate.opsForHash().put(statsKey, "likesCount", 0);
        }
        redisTemplate.expire(statsKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        
        log.debug("Decremented likes count for post {} by user {}", postId, userId);
    }

    public void incrementCommentsCount(UUID postId) {
        String statsKey = POST_STATS_KEY_PREFIX + postId;
        redisTemplate.opsForHash().increment(statsKey, "commentsCount", 1);
        redisTemplate.expire(statsKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Incremented comments count for post {}", postId);
    }

    public void decrementCommentsCount(UUID postId) {
        String statsKey = POST_STATS_KEY_PREFIX + postId;
        Long count = redisTemplate.opsForHash().increment(statsKey, "commentsCount", -1);
        if (count != null && count <= 0) {
            redisTemplate.opsForHash().put(statsKey, "commentsCount", 0);
        }
        redisTemplate.expire(statsKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Decremented comments count for post {}", postId);
    }

    public Boolean isPostLikedByUser(UUID postId, UUID userId) {
        String likesKey = POST_LIKES_KEY_PREFIX + postId;
        return redisTemplate.opsForSet().isMember(likesKey, userId.toString());
    }

    public void invalidatePostStats(UUID postId) {
        String statsKey = POST_STATS_KEY_PREFIX + postId;
        String likesKey = POST_LIKES_KEY_PREFIX + postId;
        redisTemplate.delete(statsKey);
        redisTemplate.delete(likesKey);
        log.debug("Invalidated cache for post {}", postId);
    }
}

