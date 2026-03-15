import axios from 'axios';

export interface Image {
    id: number;
    name: string;
    type : string;
    width : number;
    height : number;
    keywords: string[];
}
export interface ImageMetadata{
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

/**
 * Retrieves the list of all images from the server
 */
export async function getAllImages(): Promise<Image[]> {
    try {
        const response = await axios.get('/images');
        if (response.status === 200) {
            return response.data;
        }
        return [];
    } catch (error) {
        console.error('Error retrieving images:', error);
        throw error;
    }
}

/**
 * Retrieves a specific image by its ID
 */
export function getImagePath(imageId: number): string {
    return `/images/${imageId}`;
}

/**
 * Upload a new image
 */
export async function uploadImage(file: File): Promise<number> {
    try {
        const formData = new FormData();
        formData.append('file', file);

        const response = await axios.post('/images', formData, {
            headers: {
                'Content-Type': 'multipart/form-data'
            }
        });

        if (response.status === 201) {
            return response.data;
        }
        throw new Error('Error during upload');
    } catch (error) {
        console.error('Error during upload:', error);
        throw error;
    }
}

/**
 * Delete an image by its ID
 */
export async function deleteImage(imageId: number): Promise<void> {
    try {
        const response = await axios.delete(`/images/${imageId}`);
        if (response.status === 204) {
            console.log('Image deleted successfully');
        }
    } catch (error) {
        console.error('Error during deletion:', error);
        throw error;
    }
}

export async function getMetaData(imageId: number): Promise<any> {
    try {
        
        const response = await axios.get(`/images/${imageId}/metadata`);
        return response.data;
    } catch (error) {
        console.error("Error retrieving metadata:", error);
        throw error;
    } 

   
}

 /**
 * Searches for images by attributes
 * Uses the SearchParams interface defined above
 */
export async function searchImageIds(params: SearchParams): Promise<number[]> {
    try {
        // We send the criteria to the backend via query params
        const response = await axios.get('/images/search', { params });
        
        if (response.status === 200) {
            return response.data; // Returns an array of IDs [1, 5, 12...]
        }
        return [];
    } catch (error: any) {
        // If the backend returns 404 (no results), we return an empty list
        if (error.response && error.response.status === 404) {
            return [];
        }
        console.error('Search error:', error);
        throw error;
    }
}

/**
 * Fetches a list of similar images based on a specific descriptor and limit.
 * @param id The target image ID to compare others against
 * @param descriptor The algorithm to use (rgb, hsv, or gradient)
 * @param limit The maximum number of results to return
 */
export async function getSimilarImages(id: number, descriptor: string, number: number): Promise<any> {
    try {
        const response = await axios.get(`/images/${id}/similar`, {
            params: {
                number: number,
                descriptor: descriptor
                
            }
        });
        
        // This returns the List<Map<String, Object>> from your Java backend
        return response.data; 
    } catch (error) {
        console.error(`Error fetching similar images for ID ${id}:`, error);
    }
}
/**
 * Retrieves the list of all keywords from the server
 */
export async function getAllKeywords(): Promise<string[]> {
    try {
        const response = await axios.get('/keywords');
        return response.data;
    } catch (error) {
        console.error('Error retrieving keywords:', error);
        throw error;
    }
}

/**
 * Adds a keyword to an image
 */
export async function addKeyword(imageId: number, tag: string): Promise<void> {
    try {
        await axios.put(`/images/${imageId}/keywords`, null, {
            params: { tag }
        });
    } catch (error) {
        console.error('Error adding keyword:', error);
        throw error;
    }
}

/**
 * Removes a keyword from an image
 */
export async function deleteKeyword(imageId: number, tag: string): Promise<void> {
    try {
        await axios.delete(`/images/${imageId}/keywords`, {
            params: { tag }
        });
    } catch (error) {
        console.error('Error deleting keyword:', error);
        throw error;
    }
}