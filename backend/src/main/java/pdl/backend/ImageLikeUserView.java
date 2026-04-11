package pdl.backend;

/**
 * Lightweight user projection returned when listing the users who liked an image.
 *
 * @param userId identifier of the user who liked the image
 * @param username display name of that user
 */
public record ImageLikeUserView(Long userId, String username) {}
