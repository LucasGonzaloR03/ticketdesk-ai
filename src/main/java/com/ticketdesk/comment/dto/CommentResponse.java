package com.ticketdesk.comment.dto;

import java.time.Instant;

import com.ticketdesk.comment.TicketComment;

public record CommentResponse(
        Long id,
        Long ticketId,
        Long authorId,
        String authorName,
        String body,
        boolean internal,
        Instant createdAt) {

    public static CommentResponse from(TicketComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getName(),
                comment.getBody(),
                comment.isInternal(),
                comment.getCreatedAt());
    }
}
