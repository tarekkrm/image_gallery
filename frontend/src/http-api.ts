import axios from 'axios';

export interface Image {
    id: number;
    name: string;
    type : string;
    width : number;
    height : number;
    keywords: string[];
}

/**
 * Récupère la liste de toutes les images du serveur
 */
export async function getAllImages(): Promise<Image[]> {
    try {
        const response = await axios.get('/images');
        if (response.status === 200) {
            return response.data;
        }
        return [];
    } catch (error) {
        console.error('Erreur lors de la récupération des images:', error);
        throw error;
    }
}

/**
 * Récupère une image spécifique par son ID
 */
export function getImagePath(imageId: number): string {
    return `/images/${imageId}`;
}

/**
 * Uploader une nouvelle image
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
        throw new Error('Erreur lors de l\'upload');
    } catch (error) {
        console.error('Erreur lors de l\'upload:', error);
        throw error;
    }
}

/**
 * Supprimer une image par son ID
 */
export async function deleteImage(imageId: number): Promise<void> {
    try {
        const response = await axios.delete(`/images/${imageId}`);
        if (response.status === 204) {
            console.log('Image supprimée avec succès');
        }
    } catch (error) {
        console.error('Erreur lors de la suppression:', error);
        throw error;
    }
}

/**
 * Récupère la liste de tous les mots-clés du serveur
 */
export async function getAllKeywords(): Promise<string[]> {
    try {
        const response = await axios.get('/keywords');
        return response.data;
    } catch (error) {
        console.error('Erreur lors de la récupération des mots-clés:', error);
        throw error;
    }
}

/**
 * Ajoute un mot-clé à une image
 */
export async function addKeyword(imageId: number, tag: string): Promise<void> {
    try {
        await axios.put(`/images/${imageId}/keywords`, null, {
            params: { tag }
        });
    } catch (error) {
        console.error('Erreur lors de l\'ajout du mot-clé:', error);
        throw error;
    }
}