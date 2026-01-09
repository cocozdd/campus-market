# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Campus Market is a full-stack campus marketplace application built with Spring Boot (backend) and Vue 3 (frontend). It enables students to buy/sell items with features like real-time chat, flash sales, admin moderation, and event-driven architecture using Kafka.

**Tech Stack:**
- Backend: Spring Boot 2.7.15, Java 11, MyBatis-Plus, PostgreSQL
- Frontend: Vue 3.3.8, Vite 4.4.11, Element Plus, Pinia, TypeScript
- Middleware: Redis 6.2.14, Kafka 3.7, MinIO (S3-compatible storage)
- Security: JWT authentication, Spring Security
- Messaging: STOMP/WebSocket, Kafka event streaming
- DevOps: GitHub Actions CI/CD, AI-powered code review (GPT-4)

## Architecture

### Event-Driven Design
The system uses Kafka for asynchronous event processing across three main topics:
- `order-events`: Order lifecycle events (created, paid, shipped, received, cancelled)
- `goods-events`: Goods lifecycle events (created, updated, status_changed, deleted, viewed)
- `chat-events`: Chat message events (sent, read)

Event flow pattern:
1. Service layer publishes events via `*EventPublisher` classes
2. `*EventListener` components consume events from Kafka topics
3. `*EventProcessor` classes handle business logic for events (cache updates, metrics)

Located in `backend/src/main/java/com/campusmarket/messaging/`

### Caching Strategy
Redis is used extensively for performance optimization:
- **GoodsCacheService**: Caches goods details, search results, user's goods lists
- **ChatCacheService**: Caches unread message counts, recent conversations
- **HotGoodsService**: Maintains sorted sets of trending goods using view counts
- **FlashSaleService**: Implements distributed locking for inventory management during flash sales

Cache invalidation is event-driven - when goods/orders/messages change, corresponding Kafka events trigger cache updates.

### Authentication Flow
1. User logs in via `/api/auth/login` with username/password
2. Backend validates credentials and returns JWT token in response
3. Frontend stores token and includes it in `Authorization: Bearer <token>` header
4. `JwtAuthenticationFilter` intercepts requests, validates token, sets SecurityContext
5. WebSocket connections accept token as query parameter: `ws://localhost:8080/ws?token=<jwt>`

JWT configuration in `application.yml` under `jwt.*` section.

### Storage Architecture
MinIO handles all file uploads with two buckets:
- `campus-market-goods`: Product cover images
- `campus-market-chat`: Chat attachments

Upload flow:
1. Client uploads file to `/api/upload`
2. `FileUploadController` validates file (max 5MB, specific types)
3. File stored in MinIO bucket
4. Returns pre-signed URL valid for 7 days
5. Frontend uses URL directly for display

### WebSocket Chat System
Real-time messaging uses STOMP over WebSocket:
- Connect to `/ws` endpoint with JWT token
- Subscribe to `/user/queue/messages` for private messages
- Send messages to `/app/chat/private` destination
- Messages persist in `chat_message` table
- `ChatMessageService` handles persistence and unread tracking

### AI-Powered Code Review
Automated code review system using GPT-4 for pull request analysis:
- Triggers automatically on PR open, sync, or reopen to main/master
- Analyzes code changes for security vulnerabilities, performance issues, and bugs
- Posts review comments directly on PR with severity levels (Critical/Suggestion/Good)
- Implementation: `.github/workflows/ai-code-review.yml` + `scripts/ai-code-review.py`

**Review Categories**:
- 🔴 **Critical**: Security vulnerabilities (SQL injection, XSS), null pointer risks, resource leaks
- 🟡 **Suggestion**: Performance optimizations (N+1 queries), code style improvements
- ✅ **Good Practice**: Well-implemented patterns worth highlighting

**Configuration**:
- Requires `OPENAI_API_KEY` secret in GitHub repository settings
- Uses `gpt-4o-mini` model for cost efficiency (~$0.02 per review)
- Limits diff size to 50KB to avoid token overflow
- Review results posted as PR comments via GitHub API

**How to Use**:
1. Create a pull request to main/master branch
2. AI review triggers automatically within 1-2 minutes
3. Check PR comments for detailed analysis and suggestions
4. Address critical issues before merging

## Common Commands

### Backend Development
```bash
cd backend

# Run backend (dev mode)
mvn spring-boot:run

# Build JAR
mvn clean package

# Run tests (requires Docker for Testcontainers)
mvn test

# Run single test class
mvn test -Dtest=OrderServiceImplTest

# Skip tests during build
mvn clean package -DskipTests
```

### Frontend Development
```bash
cd frontend

# Install dependencies
npm install

# Start dev server (http://localhost:5173)
npm run dev

# Production build
npm run build

# Preview production build
npm run preview
```

### Docker Environment
```bash
# Start all services (PostgreSQL, Redis, Kafka, MinIO, backend, frontend)
docker-compose up -d

# Start only infrastructure (without backend/frontend)
docker-compose up -d postgres redis kafka minio

# View logs
docker-compose logs -f backend

# Stop all services
docker-compose down

# Stop and remove volumes
docker-compose down -v
```

### Database Setup
PostgreSQL runs on `localhost:15432` (host) or `postgres:5432` (container).

Initial schema is in `scripts/db-init/` and auto-runs on first container start.

Default admin account (seeded by backend on startup):
- Username: `admin`
- Password: `admin123`

### Middleware Management
```bash
# Kafka - List topics
docker exec -it campus-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# Kafka - Consume messages
docker exec -it campus-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic order-events --from-beginning

# Redis - Connect to CLI
docker exec -it campus-redis redis-cli

# Redis - Monitor commands in real-time
docker exec -it campus-redis redis-cli MONITOR

# MinIO - Web console at http://localhost:9090
# Default credentials: minioadmin / minioadmin
```

## Key Implementation Patterns

### Service Layer Transaction Boundaries
Services use `@Transactional` for database operations. Event publishing happens AFTER transaction commit to ensure consistency. Example pattern:
```java
@Transactional
public Order createOrder(OrderCreateRequest request) {
    // 1. DB operations within transaction
    Order order = orderMapper.insert(...);

    // 2. Publish event AFTER method completes (transaction committed)
    orderEventPublisher.publishOrderCreated(order);
    return order;
}
```

### Flash Sale Concurrency Control
Flash sales use Redis distributed locks to prevent overselling:
1. `WATCH` command monitors inventory key
2. Check available stock
3. Use `MULTI/EXEC` transaction to decrement atomically
4. If transaction fails (concurrent modification), retry with exponential backoff

Implementation in `FlashSaleServiceImpl.attemptPurchase()`

### Goods Status Workflow
Goods go through approval workflow:
- `PENDING_REVIEW`: Initial state after creation (only visible to seller and admin)
- `APPROVED`: Admin approved, visible to all users
- `REJECTED`: Admin rejected, visible only to seller

Admin endpoints at `/api/goods/pending` and `/api/goods/{id}/review`

### Order Status Progression
Orders follow strict state transitions:
1. `PENDING_PAYMENT`: Initial state
2. `PAID`: Buyer pays
3. `SHIPPED`: Seller confirms shipment
4. `RECEIVED`: Buyer confirms receipt (final state)
5. `CANCELLED`: Either party cancels (terminal state)

State validation enforced in `OrderServiceImpl.updateOrderStatus()`

## Configuration Notes

### Environment Variables
Backend accepts environment variable overrides (useful for Docker):
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `SPRING_REDIS_HOST`, `SPRING_REDIS_PORT`
- `SPRING_KAFKA_BOOTSTRAP_SERVERS`
- `MINIO_ENDPOINT`, `MINIO_PUBLIC_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`
- `JWT_SECRET`, `JWT_EXPIRATION_MS`

### Port Mapping
- Backend API: `8080`
- Frontend dev: `5173` (proxies `/api` to `8080`)
- PostgreSQL: `15432` (host), `5432` (container)
- Redis: `6379`
- Kafka: `29092` (host), `9092` (container)
- MinIO API: `9000`
- MinIO Console: `9090`
- Prometheus metrics: `8080/actuator/prometheus`

### Frontend API Proxy
Vite dev server proxies `/api` requests to backend (configured in `vite.config.ts`). In production, use reverse proxy (nginx) to route `/api` to backend.

## Testing

Backend tests use Testcontainers for Kafka integration tests. Requires Docker daemon running.

Test organization:
- `*Test.java`: Unit tests (mocked dependencies)
- `*IT.java`: Integration tests (real Kafka, uses Testcontainers)
- `KafkaIntegrationTestBase`: Base class for Kafka integration tests

Run integration tests: `mvn verify` or `mvn test -Dtest=*IT`
