package com.assignment.coreapi.controller;

import com.assignment.coreapi.dto.CommentCreateRequest;
import com.assignment.coreapi.dto.LikeRequest;
import com.assignment.coreapi.dto.PostCreateRequest;
import com.assignment.coreapi.entity.Comment;
import com.assignment.coreapi.entity.Post;
import com.assignment.coreapi.service.PostService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Autowired
    private PostService postService;

    @PostMapping
    public ResponseEntity<Post> createPost(@Valid @RequestBody PostCreateRequest request) {
        Post post = postService.createPost(request);
        return new ResponseEntity<>(post, HttpStatus.CREATED);
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<Comment> addComment(
            @PathVariable Long postId, 
            @Valid @RequestBody CommentCreateRequest request) {
        Comment comment = postService.addComment(postId, request);
        return new ResponseEntity<>(comment, HttpStatus.CREATED);
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<Void> likePost(
            @PathVariable Long postId, 
            @Valid @RequestBody LikeRequest request) {
        postService.likePost(postId, request);
        return ResponseEntity.ok().build();
    }
}
