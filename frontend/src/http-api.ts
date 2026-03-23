import axios from "axios";

export interface Image {
  id: number;
  name: string;
  type: string;
  width: number;
  height: number;
  keywords: string[];
}
export interface ImageMetadata {
  name: string;
  type: string;
  keywords: string[];
  size: string;
}
export interface SimilarImage {
  id: number;
  score: number;
}

export interface SearchParams {
  name?: string;
  format?: string;
  width?: number;
  height?: number;
  keywords?: string;
}

/** Retrieves the full list of images exposed by the backend. */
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

/** Builds the direct image URL for a given identifier. */
export function getImagePath(imageId: number): string {
  return `/images/${imageId}`;
}

/** Uploads a new image file through the multipart backend endpoint. */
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

/** Deletes an image by its identifier. */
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

/** Retrieves the metadata payload associated with an image. */
export async function getMetaData(imageId: number): Promise<ImageMetadata> {
  try {
    const response = await axios.get(`/images/${imageId}/metadata`);
    return response.data;
  } catch (error) {
    console.error("Error retrieving metadata:", error);
    throw error;
  }
}

/** Sends the search criteria to the backend and returns the matching image ids. */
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

/** Retrieves the global keyword list used by the gallery and autocomplete. */
export async function getAllKeywords(): Promise<string[]> {
  try {
    const response = await axios.get("/images/keywords");
    return response.data;
  } catch (error) {
    console.error("Error retrieving keywords:", error);
    throw error;
  }
}

/** Adds a keyword to the given image. */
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

/** Removes a keyword from the given image. */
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
