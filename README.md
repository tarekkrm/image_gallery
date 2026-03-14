1e
Deployment and Automation

1. Environment Setup (.env)
A .env file is located at the root (racine) of the project. This file is pre-configured to serve as the unified database configuration for both the application and the tests.

Ensure your .env contains the following variables:

DATABASE_NAME: your Cremi username.

DATABASE_PASSWORD: your database password.

HOST_NAME: localhost (as the connection is tunneled).

2. Connection & Automation
To interact with the Cremi database, an SSH tunnel must be established.

Automated Setup: A .sh script is provided to automate the SSH tunnel creation, backend compilation, and deployment.

Requirement: You must have a cremi alias configured in your ~/.ssh/config for the script to function correctly.

Bash
# Simply run the script to open the tunnel and start the app
./start_server.sh

The project follows a modular 3-tier architecture to ensure Separation of Concerns.
2. Persistence Layer (DAO)

The ImageDao manages metadata persistence and database synchronization.

    Schema Evolution: Upon initialization, the DAO ensures the database table includes technical specifications (width, height, and MIME type).

    Object Mapping: A RowMapper is used to hydrate the Image entity, ensuring physical dimensions are loaded into memory to avoid redundant file system checks.

3. Business Logic Layer (Service)

The ImageService handles data transformation and image processing.

    Metadata Processing: During upload, the service uses ImageIO to probe binary data and extract dimensions without storing the entire file in memory.

    Data Formatting: The service converts the internal Image entity into user-friendly formats, such as formatting dimensions into a human-readable string (width x height).

4. API Layer (Controller)

The ImageController manages the RESTful lifecycle of the image resources.

    Request Validation: Handles @PathVariable and @RequestParam mapping.

    Error Orchestration: Uses ResponseStatusException to translate business logic outcomes into standard HTTP status codes (e.g., 404 Not Found, 201 Created).

Image Initialization

When the server starts, it scans the images directory in the server's working directory.

    Indexing: Images found are indexed in the database if they are not already present.

    Filtering: Only files with supported image formats are processed. Other files and subdirectories are ignored.

Image Feature Extraction

The system uses normalized histograms as image descriptors to ensure scale invariance.
Normalization Logic

Instead of storing raw pixel counts, each bin is converted into a relative frequency (proportion):
Bnormalized​=TotalPixelsCountbin​​

    Scale Invariance: For any image size, the sum of all histogram bins equals 1.0, allowing the comparison of images with different resolutions.

    Data Type: Descriptors are stored as float arrays for precision and compatibility with distance metrics.

API Endpoints

The following RESTful endpoints are exposed by the server:

| Method | Endpoint                        | Description                                 | Success | Error           |
|--------|---------------------------------|---------------------------------------------|---------|-----------------|
| GET    | /images                         | Returns the list of all images (metadata)   | 200     |                 |
| GET    | /images/{id}                    | Returns the raw image data                  | 200     | 404             |
| POST   | /images                         | Uploads and indexes a new image             | 201     | 415, 400        |
| DELETE | /images/{id}                    | Deletes an image from disk and database     | 204     | 404             |
| GET    | /images/{id}/metadata           | Returns metadata for a specific image       | 200     | 404             |
| PUT    | /images/{id}/keywords?tag=TAG   | Adds a keyword to an image                  | 204     | 404, 400        |
| GET    | /images/search                  | Searches images by attributes               | 200     | 404             |
| DELETE | /images/{id}/keywords?tag=TAG   | Removes a keyword from an image             | 204     | 404, 400        |
| GET	| /images/{id}/metadata	           | Returns metadata for a specific image	     |   200	 | 404

*** Example for search images by attributes
```bash
`curl -X GET http://localhost:8080/images/search \                 
     -H "Content-Type: application/json" \
     -d '{"format":"image/jpeg", "keywords":["vacances"]}'`
```
Search parameters (`/images/search`)

All parameters are optional and combined with AND logic.

- `name` — partial, case-insensitive match on the filename
- `format` — MIME type of the image (`image/jpeg` or `image/png`)
- `width` — exact width in pixels
- `height` — exact height in pixels
- `keyword` — one or more keywords (repeat the parameter for multiple values)
    Purpose: This allows the comparison of images with different resolutions by focusing on the color/intensity distribution rather than absolute pixel numbers.

    Data Type: Descriptors are stored as float arrays for precision and compatibility with distance metrics (e.g., Euclidean distance).


### Image Init ###
When the server starts, it scans the images directory located in the server's working directory.
All images found in this directory are loaded and indexed in the database if they are not already present.

Only files with supported image formats are processed. Other files are ignored.
Subdirectories inside images are not processed.


# Image Similarity Search 

## Prerequisites
1. **PostgreSQL 15+**
2. **pgvector extension**: Must be installed on your PostgreSQL instance.

## Setup

The application automatically attempts to create the required extension and tables. However, the database user must have superuser or `CREATE` privileges.

The system calculates three types of descriptors upon image upload:
- **RGB Histogram**: 512 dimensions (Color distribution).
- **HSV Histogram**: 96 dimensions (Color intensity/saturation).
- **Gradient Histogram**: 256 dimensions (Textures and shapes).

### Get Similar Images
Retrieve the most similar images to a reference image.

**URL:** `/images/{id}/similar`  
**Method:** `GET`  
**Params:**
- `descriptor` (required): `rgb`, `hsv`, or `gradient`.
- `number` (optional): The maximum number of results to return (default: 10).

***Success Response (200 OK)***
The result is a JSON array of objects, each containing the image identifier and its similarity score (a lower score indicates a higher similarity/closer distance).

**Example Request:**
```bash
curl "http://localhost:8080/images/42/similar?number=3&descriptor=hsv"

