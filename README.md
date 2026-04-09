# l1e - Image Management and Similarity Search Application

A client-server application for image management, session-based authentication, and descriptor-based similarity search. The backend is built with Spring Boot, the frontend with Vue 3 + Vite, and production similarity search uses PostgreSQL with pgvector.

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
| Brave | v1.88.132 | Rani and Tarek |
| Firefox | 140.7.0esr | Sahel |

---

## Main Features

- User registration, login, logout, and active HTTP session management
- Protected image actions: upload, delete, add keyword, delete keyword
- Image upload, listing, metadata retrieval, and download
- Keyword tagging and filtered search
- Visual similarity search using `rgb`, `hsv`, `gradient`, or `hog` descriptors

---

## Prerequisites

- Java 21
- Maven 3.x
- Node.js and npm

For running the full application:

- PostgreSQL
- `pgvector` extension enabled on the target database
- CREMI SSH tunnel access

For backend tests only:

- The CREMI PostgreSQL database must be reachable
- Tests use PostgreSQL with `pgvector`, in a dedicated `l1e_tests` schema

---

## Installation and Setup

### 1. Environment Variables

Create a `.env` file at the project root:

```bash
DATABASE_NAME=<your_cremi_username>
DATABASE_PASSWORD=<your_password>
HOST_NAME=localhost
```

### 2. Enable pgvector

Enable the `vector` extension on your CREMI PostgreSQL database:

https://services.emi.u-bordeaux.fr/pgsql/

### 3. Open the SSH Tunnel

The production database is hosted on CREMI and requires an SSH tunnel:

```bash
ssh -N -f cremi -L 5432:pgsql:5432
```

Make sure you have a `cremi` alias in your `~/.ssh/config`.

### 4. Create the Images Directory

Create the image storage directory used by the backend:

```bash
mkdir -p backend/images
```

---

## Running the Application

### Automated

```bash
./start_server.sh
```

This script opens the SSH tunnel, builds the Maven modules, and starts the Spring Boot backend.

### Manual

Build the frontend and backend first:

```bash
export $(grep -v '^#' .env | xargs -d '\n')
mvn clean install
```

Then start the backend:

```bash
mvn spring-boot:run -pl backend
```

The application starts on `http://localhost:8080`.

### Optional Frontend Development Mode

If you want live frontend reload with Vite:

Terminal 1:

```bash
export $(grep -v '^#' .env | xargs -d '\n')
mvn spring-boot:run -pl backend
```

Terminal 2:

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server proxies API calls to the Spring Boot backend.

---

## Running the Tests

Run the backend test suite with:

```bash
mvn test -pl backend
```

Important notes:

- Tests require `.env` variables
- Tests require the CREMI SSH tunnel
- Tests use the same PostgreSQL + `pgvector` stack as production
- Test data is isolated in the dedicated `l1e_tests` schema

Current backend test coverage includes:

- `BackendApplicationTests` - application context startup
- `UserControllerTests` - registration, login, logout, and protected-route session behavior
- `ImageControllerTests` - REST endpoint behavior with mocked persistence
- `ImageInitializationTests` - image directory initialization and startup loading
- `ImageSimilarityTests` - similarity search behavior on the test database
- `DescriptorServiceTests` - descriptor and histogram computation

---

## Code Formatting

### Backend

```bash
mvn fmt:format -pl backend
```

### Frontend

```bash
cd frontend
npx prettier --write "src/**/*.{ts,vue}"
```

---

## Architecture

The project follows a 3-tier architecture.

### Persistence Layer - `ImageDao` and `UserDao`

- `ImageDao` manages image persistence, keyword storage, descriptor storage, similarity queries, and the in-memory image cache
- `UserDao` manages user persistence and lookups
- In production, image descriptors are stored in PostgreSQL with `pgvector`
- Tests use PostgreSQL too, but inside a dedicated schema to avoid touching application data

### Startup Synchronization - `DatabaseService`

- Scans the `backend/images` directory at startup
- Imports supported image files that exist on disk but are not yet indexed in the database

### Business Logic Layer - `ImageService`, `DescriptorService`, `UserService`, `SessionService`

- `ImageService` handles image decoding, descriptor extraction, persistence coordination, and metadata projection
- `DescriptorService` computes normalized `rgb`, `hsv`, and `gradient` histograms plus a HOG descriptor
- `UserService` validates registration input, hashes passwords with BCrypt, and authenticates users
- `SessionService` opens, resolves, and invalidates authenticated HTTP sessions

### API Layer - `ImageController` and `UserController`

- `ImageController` exposes image, keyword, search, and similarity endpoints
- `UserController` exposes registration and session endpoints

---

## API Reference

### Authentication

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| POST | `/register` | Create a new user account | 201 | 400, 409 |
| POST | `/login` | Authenticate a user and open a session | 200 | 401 |
| POST | `/logout` | Invalidate the current session | 200 | |
| GET | `/session` | Return the authenticated user bound to the current session | 200 | 401 |

### Images

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images` | List all images with their identifiers, names, and keywords | 200 | |
| GET | `/images/{id}` | Get raw image data | 200 | 404 |
| POST | `/images` | Upload a JPEG or PNG image | 201 | 400, 401, 415 |
| DELETE | `/images/{id}` | Delete an image | 204 | 401, 404 |
| GET | `/images/{id}/metadata` | Get image metadata | 200 | 404 |

### Keywords

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images/keywords` | List all distinct keywords | 200 | |
| PUT | `/images/{id}/keywords?tag=TAG` | Add a keyword to an image | 204 | 400, 401, 404 |
| DELETE | `/images/{id}/keywords?tag=TAG` | Remove a keyword from an image | 204 | 400, 401, 404 |

### Search

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images/search` | Search images by attributes | 200 | 404 |
| GET | `/images/{id}/similar` | Get visually similar images with `rgb`, `hsv`, `gradient`, or `hog` descriptors | 200 | 400, 404 |

### Protected Operations

These routes require an authenticated session:

- `POST /images`
- `DELETE /images/{id}`
- `PUT /images/{id}/keywords`
- `DELETE /images/{id}/keywords`

After logout, these routes return `401 Unauthorized` until a new login is performed.

---

## Search by Attributes - `GET /images/search`

All parameters are optional and combined with AND logic. The endpoint returns a JSON array of matching image IDs.

| Parameter | Type | Description |
|-----------|------|-------------|
| `name` | string | Partial, case-insensitive filename match |
| `format` | string | `image/jpeg` or `image/png` |
| `width` | integer | Exact width in pixels |
| `height` | integer | Exact height in pixels |
| `keywords` | string | One or more required keywords, passed either as a comma-separated value or repeated query parameter |

Examples:

```bash
# JPEG images tagged "mer"
curl "http://localhost:8080/images/search?format=image/jpeg&keywords=mer"

# Images matching two keywords
curl "http://localhost:8080/images/search?keywords=mer&keywords=vacances"
```

---

## Similarity Search - `GET /images/{id}/similar`

Returns the `N` most visually similar images to a given image, ordered by ascending distance.

| Parameter | Required | Description |
|-----------|----------|-------------|
| `descriptor` | yes | `rgb`, `hsv`, `gradient`, or `hog` |
| `number` | no | Number of results to return (default: `10`) |

The same endpoint is used for the new HOG-based similarity method. Set `descriptor=hog` to compare images by local gradient structure instead of global color distribution.

Manual usage:

1. Start the backend with the latest version of the code.
2. Make sure you already have at least two indexed images in the database.
3. List available images to find a source ID:

```bash
curl "http://localhost:8080/images"
```

4. Call the similarity endpoint with the image ID and the descriptor you want:

```bash
curl "http://localhost:8080/images/42/similar?descriptor=rgb&number=5"
curl "http://localhost:8080/images/42/similar?descriptor=hsv&number=5"
curl "http://localhost:8080/images/42/similar?descriptor=hog&number=5"
```

Response format:

```json
[
  { "id": 3, "score": 0.0412 },
  { "id": 7, "score": 0.1203 }
]
```

How to interpret the score:

- The `score` is a distance, not a percentage.
- A lower score means higher similarity.
- A score of `0.0` means the stored descriptors are identical.
- A higher score means the image is less similar.

Notes for the HOG method:

- `hog` is usually more useful when you want to compare shapes, edges, and object structure.
- It is less sensitive to color changes than `rgb` or `hsv`.
- Existing images indexed before the HOG update get their missing HOG descriptor recomputed when the backend starts.

---

## Session Workflow

Typical authentication flow:

1. `POST /register` to create an account
2. `POST /login` with valid credentials to open a session
3. Use protected routes while the session is active
4. `POST /logout` to invalidate the session
5. Protected routes become inaccessible until the user logs in again

---

## Image Descriptors

Four descriptors are computed on upload:

| Descriptor | Dimensions | Description |
|------------|------------|-------------|
| RGB Histogram | 512 (`8 x 8 x 8`) | Color distribution across RGB channels |
| HSV Histogram | 96 (`12 x 8`) | Hue and saturation distribution |
| Gradient Histogram | 256 | Texture and shape information derived from Sobel gradients |
| HOG Descriptor | 3780 | Histogram of Oriented Gradients on a `64 x 128` resized grayscale image, using `8 x 8` cells and `2 x 2` normalized blocks |

`rgb`, `hsv`, and `gradient` histograms are normalized by total pixel count so their values sum to `1.0`.
The `hog` descriptor uses block-wise L2 normalization, so its values do not sum to `1.0`.

---

## Database Schema

Production PostgreSQL schema:

```sql
CREATE TABLE users (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(255) NOT NULL UNIQUE,
  email VARCHAR(255) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL
);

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

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE descriptors (
  img_id BIGINT PRIMARY KEY REFERENCES images(id) ON DELETE CASCADE,
  rgb_hist vector(512),
  hsv_hist vector(96),
  gradient_hist vector(256),
  hog_hist vector(3780)
);
```

Integration tests use the same logical schema on PostgreSQL, but inside the dedicated `l1e_tests` schema.
