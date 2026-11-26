package com.ticketdesk.comment.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateCommentRequest(@NotBlank String body, boolean internal) {
}
