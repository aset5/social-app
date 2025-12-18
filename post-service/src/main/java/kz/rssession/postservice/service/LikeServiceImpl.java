package kz.rssession.postservice.service;

import kz.rssession.commons.dto.like.LikeRequestDto;
import kz.rssession.commons.enums.LikeTargetType;
import kz.rssession.commons.enums.NotificationType;
import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.postservice.entity.LikeEntity;
import kz.rssession.postservice.publisher.NotificationEventPublisher;
import kz.rssession.postservice.repository.CommentRepository;
import kz.rssession.postservice.repository.LikeRepository;
import kz.rssession.postservice.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LikeServiceImpl implements LikeService {

    private final LikeRepository likeRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final NotificationEventPublisher notificationPublisher;
    private final PostStatsCacheService postStatsCacheService;

    @Override
    @Transactional
    public void like(UUID userId, LikeRequestDto request) {

        if (likeRepository.exists(
                userId,
                request.getContentId(),
                request.getContentType()
        )) {
            return;
        }

        LikeEntity like = LikeEntity.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .contentId(request.getContentId())
                .contentType(request.getContentType())
                .createdAt(LocalDateTime.now())
                .build();

        likeRepository.save(like);

        // Update cache
        if (request.getContentType() == LikeTargetType.POST) {
            postStatsCacheService.incrementLikesCount(request.getContentId(), userId);
        }

        if (request.getContentType() == LikeTargetType.POST) {
            postRepository.findById(request.getContentId()).ifPresent(post -> {
                if (!post.getAuthorId().equals(userId)) {
                    NotificationEvent event = NotificationEvent.builder()
                            .recipientUserId(post.getAuthorId())
                            .senderUserId(userId)
                            .type(NotificationType.POST_LIKED)
                            .targetId(post.getId())
                            .createdAt(LocalDateTime.now())
                            .build();
                    notificationPublisher.publish(event);
                }
            });
        }

        if (request.getContentType() == LikeTargetType.COMMENT) {
            commentRepository.findById(request.getContentId()).ifPresent(comment -> {
                if (!comment.getAuthorId().equals(userId)) {
                    NotificationEvent event = NotificationEvent.builder()
                            .recipientUserId(comment.getAuthorId())
                            .senderUserId(userId)
                            .type(NotificationType.COMMENT_LIKED)
                            .targetId(comment.getId())
                            .createdAt(LocalDateTime.now())
                            .build();
                    notificationPublisher.publish(event);
                }
            });
        }
    }

    @Override
    @Transactional
    public void unlike(UUID userId, LikeRequestDto request) {

        likeRepository.delete(
                userId,
                request.getContentId(),
                request.getContentType()
        );

        // Update cache
        if (request.getContentType() == LikeTargetType.POST) {
            postStatsCacheService.decrementLikesCount(request.getContentId(), userId);
        }
    }
}