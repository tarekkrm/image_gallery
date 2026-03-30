# Frontend

Vue 3 + TypeScript + Vite frontend for the `l1e` image management application.

## Scripts

Install dependencies:

```bash
npm install
```

Start the Vite development server:

```bash
npm run dev
```

Build the production bundle:

```bash
npm run build
```

Preview the production bundle locally:

```bash
npm run preview
```

## Development Notes

- The frontend expects the Spring Boot backend to be available on `http://localhost:8080`
- Vite proxies the main API routes used by the application during development
- Authentication is session-based and uses the backend endpoints `/login`, `/logout`, and `/session`

For full project setup, backend configuration, and production run instructions, see the root [README](../README.md).
