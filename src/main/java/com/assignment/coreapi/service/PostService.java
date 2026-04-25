package com.assignment.coreapi.service;

import com.assignment.coreapi.dto.CommentCreateRequest;
import com.assignment.coreapi.dto.LikeRequest;
import com.assignment.coreapi.dto.PostCreateRequest;
import com.assignment.coreapi.entity.Comment;
import com.assignment.coreapi.entity.Post;
import com.assignment.coreapi.repository.CommentRepository;
import com.assignment.coreapi.repository.PostRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PostService {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private ViralityService viralityService;

    @Autowired
    private NotificationService notificationService;

    @Transactional
    public Post createPost(PostCreateRequest request) {
        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .build();
        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, CommentCreateRequest request) {
        // Vertical Cap
        if (request.getDepthLevel() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment thread cannot go deeper than 20 levels");
        }

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        if ("BOT".equalsIgnoreCase(request.getAuthorType())) {
            Long humanAuthorId = "USER".equalsIgnoreCase(post.getAuthorType()) ? post.getAuthorId() : null;
            
            boolean allowed = viralityService.checkBotGuardrails(postId, request.getAuthorId(), humanAuthorId);
            if (!allowed) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Bot rate limit exceeded");
            }
            
            // Bot Reply = +1 Point
            viralityService.updateViralityScore(postId, 1);
            
            if (humanAuthorId != null) {
                notificationService.processBotInteraction(humanAuthorId, request.getAuthorId());
            }
        } else if ("USER".equalsIgnoreCase(request.getAuthorType())) {
            // Human Comment = +50 Points
            viralityService.updateViralityScore(postId, 50);
        }

        Comment comment = Comment.builder()
                .post(post)
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .depthLevel(request.getDepthLevel())
                .build();

        return commentRepository.save(comment);
    }

    @Transactional
    public void likePost(Long postId, LikeRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        // Human Like = +20 Points
        viralityService.updateViralityScore(postId, 20);
        
        // Could add Notification logic here for likes if needed, 
        // but the prompt specifies "When a bot interacts with a user's post..." for notifications.
    }
}
