# Campus Market

Campus Market is a campus second-hand marketplace with:

- Spring Boot backend (REST + WebSocket/STOMP + Kafka events)
- Vue 3 frontend (Vite + Element Plus)
- Redis, PostgreSQL, MinIO, Kafka support

## Public Repo Notes

This repository is cleaned for public sharing:

- Sensitive credentials are replaced with placeholders.
- Build artifacts, local dependencies, logs, and backup data are removed.
- Runtime secrets are injected through environment variables.

## Quick Start (Docker Compose)

1. Copy env template:
   ```bash
   cp .env.example .env
   ```
2. Edit `.env` and replace all `please-change-me` values.
3. Start services:
   ```bash
   docker compose up -d --build
   ```
4. Open:
   - Frontend: `http://localhost:5173`
   - Backend API: `http://localhost:8080/api`

## Key Environment Variables

- `CM_DB_USER`
- `CM_DB_PASSWORD`
- `CM_JWT_SECRET`
- `CM_MINIO_ACCESS_KEY`
- `CM_MINIO_SECRET_KEY`
- `APP_SEED_ADMIN_PASSWORD`

## Security Reminder

Before any public deployment:

- Use strong random secrets (JWT and storage/database passwords).
- Do not commit `.env` or private dumps/logs.
- Rotate credentials if old private values were ever committed historically.
