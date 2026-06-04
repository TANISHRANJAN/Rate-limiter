# Distributed Rate Limiter as a Service

A production-grade distributed rate limiter built with Spring Boot, Redis, Docker, and React.

## Architecture
Client Apps → Nginx (load balancer) → [app1, app2, app3] → Redis (shared state)
→ PostgreSQL (rules) -> React Dashboard → Nginx → Backend

## Features

- **3 Rate Limiting Algorithms**: Fixed Window, Sliding Window, Token Bucket
- **Distributed**: Multiple Spring Boot instances share Redis state via atomic Lua scripts
- **Dynamic Rules**: Register clients and configure rules per endpoint via REST API
- **Redis Caching**: Rule lookups cached in Redis to avoid DB hits on every request
- **React Dashboard**: Live testing panel shows which instance handles each request

## Tech Stack

Backend: Java 21, Spring Boot 3.3, Spring Data JPA, Spring Data Redis  
Database: PostgreSQL  
Cache: Redis (with Lua scripts for atomic operations)  
Frontend: React 18, Vite, React Router  
Infrastructure: Docker, Docker Compose, Nginx  

## Run Locally

**Prerequisites**: Docker Desktop

```bash
git clone (github repo url)
cd rate-limiter
docker-compose up --build
```

- API: http://localhost:8080
- Dashboard: http://localhost:3000

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/clients | Register a new client |
| GET | /api/clients | List all clients |
| POST | /api/rules | Create a rate limit rule |
| GET | /api/rules/client/{id} | Get rules for a client |
| PUT | /api/rules/{id} | Update a rule |
| POST | /api/ratelimit/check | Check if request is allowed |

## Key Design Decisions

**Why Lua scripts in Redis?**  
INCR + EXPIRE must be atomic. Two concurrent requests from different instances 
could both read count=0 and both set TTL. Lua executes atomically in Redis.

**Why Strategy Pattern for algorithms?**  
Adding a 4th algorithm requires only a new class — no changes to existing code.

**Why cache rules in Redis?**  
The /ratelimit/check endpoint is called on every request. Hitting PostgreSQL 
each time would be a bottleneck. Rules change rarely, so a 5-minute TTL is safe.

**Distributed proof:**  
All 3 instances share one Redis counter. Even if round-robin sends requests to 
different instances, the total count is correctly enforced.