package pdl.backend;

import java.time.LocalDateTime;

/**
 * Projection returned when listing comments attached to an image.
 *
 * @param id comment identifier
 * @param userId author identifier
 * @param imageId target image identifier
 * @param authorName author username
 * @param content published comment content
 * @param createdAt publication timestamp
 */
public record ImageCommentView(
    Long id,
    Long userId,
    Long imageId,
    String authorName,
    String content,
    LocalDateTime createdAt) {}
