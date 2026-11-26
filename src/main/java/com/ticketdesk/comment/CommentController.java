package com.ticketdesk.comment;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.comment.dto.CommentResponse;
import com.ticketdesk.comment.dto.CreateCommentRequest;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.user.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
public class CommentController {

    private final CurrentUser currentUser;
    private final CommentService comments;

    public CommentController(CurrentUser currentUser, CommentService comments) {
        this.currentUser = currentUser;
        this.comments = comments;
    }

    @PostMapping
    public CommentResponse add(@PathVariable Long ticketId, @Valid @RequestBody CreateCommentRequest request) {
        return comments.add(ticketId, currentUser.get(), request);
    }

    @GetMapping
    public List<CommentResponse> list(@PathVariable Long ticketId) {
        return comments.list(ticketId, currentUser.get());
    }
}
