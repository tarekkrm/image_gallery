1e
Deployment and Automation

A .sh file is provided to automate the database connection, backend compilation, and deployment. You must configure the cremi alias for the script to function correctly.
System Architecture

The project follows a modular 3-tier architecture to ensure Separation of Concerns.
1. Persistence Layer (DAO)

The ImageDao manages metadata persistence and database synchronization.

    Schema Evolution: Upon initialization, the DAO ensures the database table includes technical specifications (width, height, and MIME type).

    Object Mapping: A RowMapper is used to hydrate the Image entity, ensuring physical dimensions are loaded into memory to avoid redundant file system checks.

2. Business Logic Layer (Service)

The ImageService handles data transformation and image processing.

    Metadata Processing: During upload, the service uses ImageIO to probe binary data and extract dimensions without storing the entire file in memory.

    Data Formatting: The service converts the internal Image entity into user-friendly formats, such as formatting dimensions into a human-readable string (width x height).

3. API Layer (Controller)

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