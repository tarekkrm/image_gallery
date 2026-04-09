package pdl.backend;

import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) representing a comment. Using a 'record' ensures the object is
 * immutable and concise.
 */
public record Comment(
    Long id, Long userId, Long imageId, String content, LocalDateTime createdAt) {}
