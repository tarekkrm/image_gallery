# l1e - MonkeyClat Image Laboratory

MonkeyClat is a client-server image application built with a Spring Boot backend and a Vue 3 + Vite frontend. It manages image storage, session-based authentication, keyword tagging, social interactions, and descriptor-based similarity search backed by PostgreSQL and `pgvector`.

The root Maven build compiles the Vue frontend, copies the generated files into the backend, and serves the full application from the Spring Boot server.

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

- Session-based authentication with registration, login, logout, and session restoration
- Strong password validation on the backend
- JPEG and PNG upload, persistent storage on disk, and metadata indexing in PostgreSQL
- Home page preview, gallery carousel, and full image detail view
- Client-side image adjustment tools with preset filters, brightness/contrast controls, and processed download
- Keyword tagging with add/remove operations for authenticated users
- Social features:
  - likes on images, displayed as "bananas" in the UI
  - liker list per image
  - comments per image with author name and timestamp
  - authenticated profile dashboard showing join date, liked images, and published comments
- Similarity search using `rgb`, `hsv`, `gradient`, and `hog` descriptors
- Automatic startup synchronization:
  - imports supported files already present on disk but missing from the database
  - recomputes missing HOG descriptors for older indexed images

---

## Repository Layout

- `backend/`: Spring Boot API, persistence, descriptors, session handling, and tests
- `frontend/`: Vue 3 SPA, routes, gallery/editor UI, and API client
- `start_server.sh`: helper script to open the CREMI tunnel, build the project, and start the backend

---

## Prerequisites

- Java 21
- Maven 3.x
- Node.js and npm

For the full application:

- PostgreSQL
- `pgvector` enabled on the target database
- CREMI SSH access

For backend tests:

- the CREMI PostgreSQL database must be reachable
- tests use the dedicated `l1e_tests` schema

---

## Installation and Setup

### 1. Create the Environment File

Create a `.env` file at the project root:

```bash
DATABASE_NAME=<your_cremi_username>
DATABASE_PASSWORD=<your_password>
HOST_NAME=localhost
```

### 2. Enable `pgvector`

Enable the `vector` extension on the target PostgreSQL database:

https://services.emi.u-bordeaux.fr/pgsql/

### 3. Open the SSH Tunnel

The production database is hosted on CREMI and must be reached through an SSH tunnel:

```bash
ssh -N -f cremi -L 5432:pgsql:5432
```

This assumes a `cremi` alias exists in `~/.ssh/config`.

### 4. Create the Image Directory

Create the image storage directory used by the backend:

```bash
mkdir -p backend/images
```

If you override `images.directory` in Spring properties, create that directory instead.

---

## Running the Application

### Automated

```bash
./start_server.sh
```

The script opens the SSH tunnel, exports variables from `.env`, runs the root Maven build, and starts the Spring Boot backend.

### Manual Integrated Build

From the project root:

```bash
export $(grep -v '^#' .env | xargs -d '\n')
mvn clean install
mvn spring-boot:run -pl backend
```

What this does:

- the `frontend` Maven module runs `npm install` and `npm run build`
- the built Vue files are copied into `backend/src/main/resources/public`
- the backend serves the compiled frontend and API on `http://localhost:8080`

### Optional Frontend Development Mode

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

The Vite dev server proxies the backend API to `http://localhost:8080`.

---

## Running the Tests

Run the backend test suite with:

```bash
mvn test -pl backend
```

Important notes:

- tests require the `.env` variables
- tests require the CREMI SSH tunnel
- tests use PostgreSQL with `pgvector`
- test data is isolated in the `l1e_tests` schema

Current backend test coverage includes:

- `BackendApplicationTests`: Spring context startup
- `UserControllerTests`: registration, login, logout, and protected-route session behavior
- `ImageControllerTests`: upload, delete, metadata, search, keywords, likes, and related REST contracts
- `CommentControllerTests`: image comment retrieval and authenticated comment creation
- `CommentServiceTests`: comment persistence delegation
- `ImageInitializationTests`: startup image-directory initialization and synchronization
- `ImageSimilarityTests`: similarity search behavior, including HOG-based matching
- `DescriptorServiceTests`: descriptor and histogram computation

---

## Frontend Screens

### Home

- collection overview
- preview of indexed images
- direct image download and shortcut to the gallery

### Gallery

- carousel browsing
- image detail view with metadata and keywords
- non-destructive client-side editing:
  - preset filters
  - brightness and contrast sliders
  - download of the processed result
- similarity panel using `rgb`, `hsv`, or `gradient` in the current UI

### Upload

- drag-and-drop or file-picker upload
- accepts JPEG and PNG
- authenticated route

### Authentication

- `/login` with session creation and redirect support
- `/register` with client-side guidance and server-side validation

### Profile

- authenticated dashboard
- displays username, email, join date, liked image thumbnails, and published comments

---

## Architecture

The project follows a 3-tier backend architecture plus a Vue SPA frontend.

### Frontend

- Vue 3 + TypeScript + Vite
- Vue Router routes:
  - `/`
  - `/gallery`
  - `/upload`
  - `/login`
  - `/register`
  - `/profile`
- `auth.ts` restores the current session user and guards protected routes

### Persistence Layer

- `ImageDao`
  - image persistence
  - in-memory cache of loaded images
  - keyword management
  - like storage
  - descriptor persistence and similarity queries
- `UserDao`
  - user persistence and lookup
  - join date retrieval
- `CommentDao`
  - image comments
  - detailed comment projections with author names
  - profile comment history

### Services

- `ImageService`
  - image decoding
  - descriptor extraction
  - disk persistence
  - metadata projection
- `DescriptorService`
  - normalized `rgb`, `hsv`, and `gradient` histograms
  - 3780-dimensional HOG descriptor
- `UserService`
  - registration validation
  - BCrypt password hashing
  - credential verification
- `SessionService`
  - authenticated HTTP session lifecycle
- `DatabaseService`
  - startup disk-to-database synchronization
  - backfill of missing HOG descriptors
- `CommentService`
  - comment validation and persistence coordination

### API Layer

- `ImageController`: image, metadata, keyword, search, similarity, and like endpoints
- `CommentController`: image comment endpoints
- `UserController`: registration, login, logout, session, and profile endpoints

---

## API Reference

### Authentication and Profile

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| POST | `/register` | Create a new user account | 201 | 400, 409 |
| POST | `/login` | Authenticate a user and open a session | 200 | 401 |
| POST | `/logout` | Invalidate the current session | 200 | |
| GET | `/session` | Return the authenticated user bound to the current session | 200 | 401 |
| GET | `/profile` | Return the authenticated user's profile dashboard | 200 | 401 |

The `/profile` payload aggregates:

- user identity
- join date
- total likes given by the user
- liked image IDs
- all comments published by the user

### Registration Rules

The backend accepts registration only when:

- username, email, and password are present
- email has a valid format
- password has at least 12 characters
- password contains at least one lowercase letter
- password contains at least one uppercase letter
- password contains at least one digit
- password contains at least one special character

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

### Social Features

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| POST | `/images/{id}/like` | Like an image | 204 | 401, 404, 409 |
| DELETE | `/images/{id}/like` | Remove the current user's like | 204 | 401, 404 |
| GET | `/images/{id}/likes` | Get like count and whether the current user liked the image | 200 | 404 |
| GET | `/images/{id}/likes/users` | List users who liked the image | 200 | 404 |
| GET | `/images/{imageId}/comments` | List comments for an image, newest first | 200 | 404 |
| POST | `/images/{imageId}/comments` | Post a comment on an image | 201 | 400, 401, 404 |

Notes:

- unauthenticated visitors can read likes and comments
- the `liked` field returned by `GET /images/{id}/likes` is always `false` when no session is active
- liker names are returned in alphabetical order
- comments include author name and publication timestamp

### Search

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images/search` | Search images by attributes using query parameters | 200 | 404 |
| GET | `/images/search` with JSON body | Search images by attributes using a request body | 200 | 404 |

Supported filters:

- `name`: partial, case-insensitive filename match
- `format`: MIME type such as `image/jpeg` or `image/png`
- `width`: exact width
- `height`: exact height
- `keywords`: one or more required keywords, combined with AND logic

Examples:

```bash
curl "http://localhost:8080/images/search?format=image/jpeg&keywords=mer"
curl "http://localhost:8080/images/search?keywords=mer&keywords=vacances"
```

### Similarity Search

| Method | Endpoint | Description | Success | Error |
|--------|----------|-------------|---------|-------|
| GET | `/images/{id}/similar` | Get visually similar images | 200 | 400, 404 |

Parameters:

| Parameter | Required | Description |
|-----------|----------|-------------|
| `descriptor` | yes | `rgb`, `hsv`, `gradient`, or `hog` |
| `number` | no | Number of results to return, default `10` |

Notes:

- the backend API supports all four descriptors
- the current gallery UI exposes `rgb`, `hsv`, and `gradient`
- HOG is available through the REST API and is recomputed on startup for legacy indexed images that do not have it yet

Example:

```bash
curl "http://localhost:8080/images/42/similar?descriptor=hog&number=5"
```

Response format:

```json
[
  { "id": 3, "score": 0.0412 },
  { "id": 7, "score": 0.1203 }
]
```

Interpretation:

- the `score` is a distance, not a percentage
- lower is better
- `0.0` means identical stored descriptors

### Protected Operations

These routes require an authenticated session:

- `POST /images`
- `DELETE /images/{id}`
- `PUT /images/{id}/keywords`
- `DELETE /images/{id}/keywords`
- `POST /images/{id}/like`
- `DELETE /images/{id}/like`
- `POST /images/{imageId}/comments`
- `GET /profile`

---

## Image Descriptors

Four descriptors are computed during indexing:

| Descriptor | Dimensions | Description |
|------------|------------|-------------|
| RGB Histogram | 512 (`8 x 8 x 8`) | Color distribution across RGB channels |
| HSV Histogram | 96 (`12 x 8`) | Hue and saturation distribution |
| Gradient Histogram | 256 | Texture and edge orientation distribution from Sobel gradients |
| HOG Descriptor | 3780 | Histogram of Oriented Gradients on a `64 x 128` resized grayscale image with `8 x 8` cells and `2 x 2` normalized blocks |

Normalization details:

- `rgb`, `hsv`, and `gradient` histograms are normalized by total pixel count
- `hog` uses block-wise normalization and does not sum to `1.0`

---

## Database Schema

Production PostgreSQL schema:

```sql
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE users (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(255) NOT NULL UNIQUE,
  email VARCHAR(255) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  created_at TIMESTAMP DEFAULT NOW()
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

CREATE TABLE image_likes (
  user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
  image_id BIGINT REFERENCES images(id) ON DELETE CASCADE,
  PRIMARY KEY (user_id, image_id)
);

CREATE TABLE comments (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  image_id BIGINT NOT NULL REFERENCES images(id) ON DELETE CASCADE,
  content TEXT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE descriptors (
  img_id BIGINT PRIMARY KEY REFERENCES images(id) ON DELETE CASCADE,
  rgb_hist vector(512),
  hsv_hist vector(96),
  gradient_hist vector(256),
  hog_hist vector(3780)
);
```

Integration tests use the same logical schema inside the dedicated `l1e_tests` schema.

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
