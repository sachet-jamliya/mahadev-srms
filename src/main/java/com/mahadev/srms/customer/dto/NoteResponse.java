package com.mahadev.srms.customer.dto;

import java.time.Instant;

public record NoteResponse(Long id, String content, String createdBy, Instant createdAt) {
}
