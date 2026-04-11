import axios from "axios";

/**
 * Safe user payload returned by the authentication endpoints.
 */
export interface AuthenticatedUser {
  id: number;
  username: string;
  email: string;
}

/**
 * Image projection returned by the gallery endpoints.
 */
export interface Image {
  id: number;
  name: string;
  type: string;
  width: number;
  height: number;
  keywords: string[];
}

/**
 * Metadata payload returned by the dedicated image metadata endpoint.
 */
export interface ImageMetadata {
  name: string;
  type: string;
  keywords: string[];
  size: string;
}

/**
 * Similarity search result returned by the backend.
 */
export interface SimilarImage {
  id: number;
  score: number;
}

/**
 * Search filters supported by the image search endpoint.
 */
export interface SearchParams {
  name?: string;
  format?: string;
  width?: number;
  height?: number;
  keywords?: string;
}

/**
 * Authenticates the user and lets the backend open an HTTP session.
 *
 * @param username username supplied by the user
 * @param password plaintext password supplied by the user
 * @returns authenticated user payload returned by the backend
 */
export async function loginUser(
  username: string,
  password: string,
): Promise<AuthenticatedUser> {
  const response = await axios.post("/login", { username, password });
  return response.data;
}

/**
 * Ends the current authenticated session.
 *
 * @returns promise resolved when the logout request completes
 */
export async function logoutUser(): Promise<void> {
  await axios.post("/logout");
}

/**
 * Returns the user linked to the current session.
 *
 * @returns authenticated user associated with the active session
 */
export async function getCurrentSessionUser(): Promise<AuthenticatedUser> {
  const response = await axios.get("/session");
  return response.data;
}

/**
 * Retrieves the full list of images exposed by the backend.
 *
 * @returns every image currently exposed by the API
 */
export async function getAllImages(): Promise<Image[]> {
  try {
    const response = await axios.get("/images");
    if (response.status === 200) {
      return response.data;
    }
    return [];
  } catch (error) {
    console.error("Error retrieving images:", error);
    throw error;
  }
}

/**
 * Builds the direct image URL for a given identifier.
 *
 * @param imageId identifier of the requested image
 * @returns public image URL served by the backend
 */
export function getImagePath(imageId: number): string {
  return `/images/${imageId}`;
}

/**
 * Uploads a new image file through the multipart backend endpoint.
 *
 * @param file image file selected by the user
 * @returns backend response payload, when present
 */
export async function uploadImage(file: File): Promise<number> {
  try {
    const formData = new FormData();
    formData.append("file", file);

    const response = await axios.post("/images", formData, {
      headers: {
        "Content-Type": "multipart/form-data",
      },
    });

    if (response.status === 201) {
      return response.data;
    }
    throw new Error("Error during upload");
  } catch (error) {
    console.error("Error during upload:", error);
    throw error;
  }
}

/**
 * Deletes an image by its identifier.
 *
 * @param imageId identifier of the image to remove
 * @returns promise resolved when the deletion request completes
 */
export async function deleteImage(imageId: number): Promise<void> {
  try {
    const response = await axios.delete(`/images/${imageId}`);
    if (response.status === 204) {
      console.log("Image deleted successfully");
    }
  } catch (error) {
    console.error("Error during deletion:", error);
    throw error;
  }
}

/**
 * Retrieves the metadata payload associated with an image.
 *
 * @param imageId identifier of the image to inspect
 * @returns metadata returned by the backend
 */
export async function getMetaData(imageId: number): Promise<ImageMetadata> {
  try {
    const response = await axios.get(`/images/${imageId}/metadata`);
    return response.data;
  } catch (error) {
    console.error("Error retrieving metadata:", error);
    throw error;
  }
}

/**
 * Sends the search criteria to the backend and returns the matching image ids.
 *
 * @param params search filters to send to the backend
 * @returns identifiers of the images matching the request
 */
export async function searchImageIds(params: SearchParams): Promise<number[]> {
  try {
    const response = await axios.get("/images/search", { params });

    if (response.status === 200) {
      return response.data;
    }
    return [];
  } catch (error: any) {
    // The backend uses 404 to represent a valid search with no results.
    if (error.response && error.response.status === 404) {
      return [];
    }
    console.error("Search error:", error);
    throw error;
  }
}

/**
 * Fetches the images considered the most similar to a given reference image.
 *
 * @param id target image identifier
 * @param descriptor descriptor family to use (rgb, hsv or gradient)
 * @param number maximum number of similar images to request
 * @returns similarity search results sorted by ascending distance
 */
export async function getSimilarImages(
  id: number,
  descriptor: string,
  number: number,
): Promise<SimilarImage[]> {
  try {
    const response = await axios.get(`/images/${id}/similar`, {
      params: {
        number,
        descriptor,
      },
    });

    return response.data;
  } catch (error) {
    console.error(`Error fetching similar images for ID ${id}:`, error);
    throw error;
  }
}

/**
 * Retrieves the global keyword list used by the gallery and autocomplete.
 *
 * @returns every distinct keyword known by the backend
 */
export async function getAllKeywords(): Promise<string[]> {
  try {
    const response = await axios.get("/images/keywords");
    return response.data;
  } catch (error) {
    console.error("Error retrieving keywords:", error);
    throw error;
  }
}

/**
 * Adds a keyword to the given image.
 *
 * @param imageId identifier of the target image
 * @param tag keyword to associate with the image
 * @returns promise resolved when the update request completes
 */
export async function addKeyword(imageId: number, tag: string): Promise<void> {
  try {
    await axios.put(`/images/${imageId}/keywords`, null, {
      params: { tag },
    });
  } catch (error) {
    console.error("Error adding keyword:", error);
    throw error;
  }
}

/**
 * Removes a keyword from the given image.
 *
 * @param imageId identifier of the target image
 * @param tag keyword to remove
 * @returns promise resolved when the deletion request completes
 */
export async function deleteKeyword(
  imageId: number,
  tag: string,
): Promise<void> {
  try {
    await axios.delete(`/images/${imageId}/keywords`, {
      params: { tag },
    });
  } catch (error) {
    console.error("Error deleting keyword:", error);
    throw error;
  }
}

// ---------------------------------------------------------------------------
// Likes / Bananas
// ---------------------------------------------------------------------------

/**
 * Like status payload returned by the {@code GET /images/{id}/likes} endpoint.
 */
export interface LikeStatus {
  /** Total number of likes the image has received. */
  count: number;
  /** Whether the currently authenticated user has liked this image. */
  liked: boolean;
}

/**
 * Comment payload returned by the image social endpoints.
 */
export interface ImageComment {
  id: number;
  userId: number;
  imageId: number;
  authorName: string;
  content: string;
  createdAt: string;
}

/**
 * Minimal user payload returned by the image like details endpoint.
 */
export interface ImageLikeUser {
  userId: number;
  username: string;
}

/**
 * Records a like from the authenticated user on the given image.
 *
 * @param imageId identifier of the image to like
 * @returns promise resolved when the request completes
 * @throws on 401 (not authenticated) or 409 (already liked)
 */
export async function likeImage(imageId: number): Promise<void> {
  await axios.post(`/images/${imageId}/like`);
}

/**
 * Removes the like placed by the authenticated user on the given image.
 *
 * @param imageId identifier of the image to unlike
 * @returns promise resolved when the request completes
 * @throws on 401 (not authenticated) or 404 (not liked)
 */
export async function unlikeImage(imageId: number): Promise<void> {
  await axios.delete(`/images/${imageId}/like`);
}

/**
 * Returns the like count for an image and whether the current user has liked it.
 *
 * @param imageId identifier of the image to query
 * @returns like status containing the total count and the current user's like state
 */
export async function getLikeStatus(imageId: number): Promise<LikeStatus> {
  const response = await axios.get(`/images/${imageId}/likes`);
  return response.data;
}

/**
 * Returns the users who liked an image.
 *
 * @param imageId identifier of the image to query
 * @returns liker list returned by the backend
 */
export async function getImageLikeUsers(
  imageId: number,
): Promise<ImageLikeUser[]> {
  const response = await axios.get(`/images/${imageId}/likes/users`);
  return response.data;
}

/**
 * Returns the ordered list of comments published on an image.
 *
 * @param imageId identifier of the target image
 * @returns comments sorted by publication date, newest first
 */
export async function getImageComments(
  imageId: number,
): Promise<ImageComment[]> {
  const response = await axios.get(`/images/${imageId}/comments`);
  return response.data;
}

/**
 * Posts a new comment on an image.
 *
 * @param imageId identifier of the target image
 * @param content comment body to persist
 */
export async function addImageComment(
  imageId: number,
  content: string,
): Promise<void> {
  await axios.post(`/images/${imageId}/comments`, { content });
}

// ---------------------------------------------------------------------------
// Profile
// ---------------------------------------------------------------------------

/**
 * A single comment as returned by the backend.
 */
export interface UserComment {
  id: number;
  userId: number;
  imageId: number;
  content: string;
  createdAt: string;
}

/**
 * Profile dashboard payload returned by the {@code GET /profile} endpoint.
 */
export interface UserProfile {
  id: number;
  username: string;
  email: string;
  /** Registration date formatted as {@code YYYY-MM-DD}, or {@code null} when unavailable. */
  joinDate: string | null;
  /** Total number of bananas (likes) given by this user. */
  bananaCount: number;
  /** Identifiers of every image liked by this user, most recent first. */
  likedImageIds: number[];
  /** All comments published by this user, most recent first. */
  comments: UserComment[];
}

/**
 * Returns the profile dashboard of the currently authenticated user.
 *
 * @returns profile payload including join date, banana count, liked image ids, and comments
 * @throws when no active session exists (401)
 */
export async function getMyProfile(): Promise<UserProfile> {
  const response = await axios.get("/profile");
  return response.data;
}
