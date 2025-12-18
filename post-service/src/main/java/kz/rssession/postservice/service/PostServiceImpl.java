package kz.rssession.postservice.service;

import kz.rssession.commons.client.StorageClient;
import kz.rssession.commons.dto.post.CreatePostRequestDto;
import kz.rssession.commons.dto.post.PostResponseDto;
import kz.rssession.commons.dto.post.PostWithStatsResponseDto;
import kz.rssession.commons.enums.LikeTargetType;
import kz.rssession.commons.enums.PostStatus;
import kz.rssession.postservice.entity.PostEntity;
import kz.rssession.postservice.repository.CommentRepository;
import kz.rssession.postservice.repository.LikeRepository;
import kz.rssession.postservice.repository.PostMediaRepository;
import kz.rssession.postservice.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final PostMediaRepository postMediaRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;
    private final StorageClient storageClient;
    private final PostStatsCacheService postStatsCacheService;

    @Override
    @Transactional
    public PostResponseDto createPost(UUID authorId, CreatePostRequestDto request) {

        List<UUID> validFileIds = new ArrayList<>();
        if (request.getMediaFileIds() != null) {
            for (UUID fileId : request.getMediaFileIds()) {
                try {
                    storageClient.getFileById(fileId);
                    validFileIds.add(fileId);
                } catch (Exception e) {
                    log.warn("File with id {} not found, skipping", fileId);
                }
            }
        }

        PostEntity post = PostEntity.builder()
                .id(UUID.randomUUID())
                .authorId(authorId)
                .content(request.getContent())
                .postStatus(PostStatus.ACTIVE)
                .publishedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        postRepository.save(post);

        validFileIds.forEach(fileId -> postMediaRepository.save(post.getId(), fileId));

        return mapToPostResponse(post, validFileIds);
    }

    @Override
    public PostWithStatsResponseDto getPostById(UUID postId) {

        PostEntity post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        // Try to get from cache first
        Long cachedLikes = postStatsCacheService.getCachedLikesCount(postId);
        Long cachedComments = postStatsCacheService.getCachedCommentsCount(postId);

        long likes;
        long comments;

        if (cachedLikes != null && cachedComments != null) {
            // Use cached values
            likes = cachedLikes;
            comments = cachedComments;
            log.debug("Using cached stats for post {}", postId);
        } else {
            // Fetch from database and cache
            likes = likeRepository.countByContent(postId, LikeTargetType.POST);
            comments = commentRepository.countByPostId(postId);
            postStatsCacheService.cachePostStats(postId, likes, comments);
        }

        return mapToPostWithStats(post, likes, comments);
    }

    @Override
    public List<PostWithStatsResponseDto> getUserPosts(UUID userId) {

        return postRepository.findByAuthorId(userId).stream()
                .map(post -> {
                    // Try to get from cache first
                    Long cachedLikes = postStatsCacheService.getCachedLikesCount(post.getId());
                    Long cachedComments = postStatsCacheService.getCachedCommentsCount(post.getId());

                    long likes;
                    long comments;

                    if (cachedLikes != null && cachedComments != null) {
                        likes = cachedLikes;
                        comments = cachedComments;
                    } else {
                        likes = likeRepository.countByContent(post.getId(), LikeTargetType.POST);
                        comments = commentRepository.countByPostId(post.getId());
                        postStatsCacheService.cachePostStats(post.getId(), likes, comments);
                    }

                    return mapToPostWithStats(post, likes, comments);
                })
                .toList();
    }

    @Override
    @Transactional
    public void archivePost(UUID userId, UUID postId) {

        PostEntity post = getPostOwnedByUser(userId, postId);
        post.setPostStatus(PostStatus.ARCHIVED);
        post.setUpdatedAt(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void deletePost(UUID userId, UUID postId) {

        PostEntity post = getPostOwnedByUser(userId, postId);
        post.setPostStatus(PostStatus.DELETED);
        post.setUpdatedAt(LocalDateTime.now());
        
        // Invalidate cache
        postStatsCacheService.invalidatePostStats(postId);
    }

    private PostEntity getPostOwnedByUser(UUID userId, UUID postId) {

        PostEntity post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        if (!post.getAuthorId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }
        return post;
    }

    private PostResponseDto mapToPostResponse(PostEntity post, List<UUID> mediaIds) {
        return PostResponseDto.builder()
                .id(post.getId())
                .authorId(post.getAuthorId())
                .content(post.getContent())
                .mediaFileIds(mediaIds)
                .postStatus(post.getPostStatus())
                .publishedAt(post.getPublishedAt())
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .build();
    }

    private PostWithStatsResponseDto mapToPostWithStats(
            PostEntity post,
            long likes,
            long comments
    ) {
        return PostWithStatsResponseDto.builder()
                .id(post.getId())
                .authorId(post.getAuthorId())
                .content(post.getContent())
                .likesCount(likes)
                .commentsCount(comments)
                .publishedAt(post.getPublishedAt())
                .createdAt(post.getCreatedAt())
                .build();
    }
}