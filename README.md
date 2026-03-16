# l1e — Image Similarity Search Application

A client-server application for image management and similarity search, built with Spring Boot (backend) and Vue.js (frontend), using PostgreSQL with pgvector for descriptor-based image retrieval.

---

## Tested Environments

### Operating Systems 
| OS | Details |
|----|---------|
| Windows 10/11 | via WSL2 (Ubuntu) |
| Debian | Bookworm |
| Kali Linux | Rolling |

### Browsers 
| Browser | Version | Tester |
|---------|---------|--------|
| Brave | v1.88.132 | Rani & Tarek |
| Firefox | 140.7.0esr | Sahel |

---

## Prerequisites

- Java 21
- Maven 3.x
- Node.js + npm
- PostgreSQL (via CREMI SSH tunnel)
- pgvector extension enabled on your database

---

## Installation & Setup

### 1. Environment Variables

Create a `.env` file at the project root (already provided):

```
DATABASE_NAME=<your_cremi_username>
DATABASE_PASSWORD=<your_password>
HOST_NAME=localhost
```

### 2. pgvector Extension

Enable pgvector on your CREMI database at:
https://services.emi.u-bordeaux.fr/pgsql/

### 3. SSH Tunnel

The database is hosted on CREMI and requires an SSH tunnel:

```bash
ssh -N -f cremi -L 5432:pgsql:5432
```

Make sure you have a `cremi` alias in your `~/.ssh/config`.

### 4. Images Directory

Create an `images/` directory in the backend folder:

```bash
mkdir backend/images
```

---

## Running the Application

### Automated (recommended)

```bash
./start_server.sh
```

This script opens the SSH tunnel, compiles, and starts the server.

### Manual

```bash
# Export environment variables
export $(grep -v '^#' .env | xargs -d '\n')

# Build and run
mvn spring-boot:run -pl backend
```

The server starts on `http://localhost:8080`.

---

## Running the Tests

```bash
export $(grep -v '^#' .env | xargs -d '\n') && mvn test -pl backend
```

Tests use PostgreSQL (same tunnel required). The test suite includes:
- `ImageControllerTests` — REST endpoint tests with Mockito
- `ImageInitializationTests` — server startup and image loading
- `ImageSimilarityTests` — pgvector similarity search
- `DescriptorServiceTests` — histogram computation

---

## Code Formatting

### Backend (Java)
```bash
mvn fmt:format -pl backend
```

### Frontend (TypeScript/Vue)
```bash
cd frontend && npx prettier --write "src/**/*.{ts,vue}"
```

---

## Architecture

The project follows a 3-tier architecture:

### Persistence Layer — `ImageDao`
Manages database schema, image indexing, keyword storage, and descriptor persistence via pgvector. On startup, scans the `images/` directory and indexes any new files.

### Business Logic Layer — `ImageService` + `DescriptorService`
On image upload, computes three normalized histogram descriptors using BoofCV and stores them in the `descriptors` table. `DescriptorService` handles the actual computation.

### API Layer — `ImageController`
Exposes all REST endpoints, handles request validation, and maps business logic outcomes to HTTP status codes.

---

## API Reference

### Images

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images` | List all images with metadata | 200 | |
| GET | `/images/{id}` | Get raw image data | 200 | 404 |
| POST | `/images` | Upload a new image | 201 | 400, 415 |
| DELETE | `/images/{id}` | Delete an image | 204 | 404 |
| GET | `/images/{id}/metadata` | Get image metadata | 200 | 404 |

### Keywords

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images/keywords` | List all keywords | 200 | |
| PUT | `/images/{id}/keywords?tag=TAG` | Add a keyword | 204 | 400, 404 |
| DELETE | `/images/{id}/keywords?tag=TAG` | Remove a keyword | 204 | 400, 404 |

### Search

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images/search` | Search by attributes | 200 | 404 |
| GET | `/images/{id}/similar` | Get similar images | 200 | 400, 404 |

---

### Search by Attributes — `GET /images/search`

All parameters are optional and combined with AND logic. Returns a JSON array of matching image IDs.

| Parameter | Type | Description |
|-----------|------|-------------|
| `name` | string | Partial, case-insensitive filename match |
| `format` | string | `image/jpeg` or `image/png` |
| `width` | integer | Exact width in pixels |
| `height` | integer | Exact height in pixels |
| `keyword` | string | Keyword (repeat for multiple) |

```bash
# Example: JPEG images tagged "mer"
curl "http://localhost:8080/images/search?format=image/jpeg&keyword=mer"

# Example: multiple keywords
curl "http://localhost:8080/images/search?keyword=mer&keyword=vacances"
```

---

### Similarity Search — `GET /images/{id}/similar`

Returns the N most visually similar images to a given image, ordered by ascending distance.

| Parameter | Required | Description |
|-----------|----------|-------------|
| `descriptor` | yes | `rgb`, `hsv`, or `gradient` |
| `number` | no | Number of results (default: 10) |

```bash
curl "http://localhost:8080/images/42/similar?descriptor=hsv&number=5"
```

**Response format:**
```json
[
  { "id": 3, "score": 0.0412 },
  { "id": 7, "score": 0.1203 }
]
```

A lower score means higher similarity (Euclidean distance in vector space).

---

## Image Descriptors

Three normalized histograms are computed on upload and stored via pgvector:

| Descriptor | Dimensions | Description |
|------------|------------|-------------|
| RGB Histogram | 512 (8×8×8) | Color distribution across RGB channels |
| HSV Histogram | 96 (12×8) | Hue/Saturation distribution |
| Gradient Histogram | 256 | Texture and shape via Sobel operator |

All histograms are normalized by total pixel count (values sum to 1.0), ensuring scale invariance across different image resolutions.

---

## Database Schema

```sql
CREATE TABLE images (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(255),
  type VARCHAR(255),
  width INT,
  height INT
);

CREATE TABLE image_keywords (
  image_id BIGINT REFERENCES images(id) ON DELETE CASCADE,
  keyword VARCHAR(255),
  PRIMARY KEY (image_id, keyword)
);

CREATE TABLE descriptors (
  img_id BIGINT PRIMARY KEY REFERENCES images(id) ON DELETE CASCADE,
  rgb_hist vector(512),
  hsv_hist vector(96),
  gradient_hist vector(256)
);
```