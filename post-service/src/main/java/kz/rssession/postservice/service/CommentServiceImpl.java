package kz.rssession.postservice.service;

import jakarta.transaction.Transactional;
import kz.rssession.commons.dto.comment.CommentResponseDto;
import kz.rssession.commons.dto.comment.CreateCommentRequestDto;
import kz.rssession.commons.enums.NotificationType;
import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.postservice.entity.CommentEntity;
import kz.rssession.postservice.publisher.NotificationEventPublisher;
import kz.rssession.postservice.repository.CommentRepository;
import kz.rssession.postservice.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final NotificationEventPublisher notificationPublisher;
    private final PostStatsCacheService postStatsCacheService;

    @Override
    @Transactional
    public CommentResponseDto createComment(UUID authorId, CreateCommentRequestDto request) {

        CommentEntity comment = CommentEntity.builder()
                .id(UUID.randomUUID())
                .postId(request.getPostId())
                .authorId(authorId)
                .content(request.getContent())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        commentRepository.save(comment);

        // Update cache
        postStatsCacheService.incrementCommentsCount(request.getPostId());

        postRepository.findById(request.getPostId()).ifPresent(post -> {
            if (!post.getAuthorId().equals(authorId)) {
                NotificationEvent event = NotificationEvent.builder()
                        .recipientUserId(post.getAuthorId())
                        .senderUserId(authorId)
                        .type(NotificationType.COMMENT_ADDED)
                        .targetId(post.getId())
                        .createdAt(LocalDateTime.now())
                        .build();
                notificationPublisher.publish(event);
            }
        });

        return map(comment);
    }

    @Override
    public List<CommentResponseDto> getPostComments(UUID postId) {

        return commentRepository.findByPostId(postId).stream()
                .map(this::map)
                .toList();
    }

    private CommentResponseDto map(CommentEntity entity) {
        return CommentResponseDto.builder()
                .id(entity.getId())
                .postId(entity.getPostId())
                .authorId(entity.getAuthorId())
                .content(entity.getContent())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}