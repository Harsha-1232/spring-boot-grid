# Core API Gateway & Guardrails

This is the central API gateway and guardrail system for the platform. It handles post interactions, concurrent request limits, and smart notification batching using Spring Boot, PostgreSQL, and Redis.

## Setup & Running Locally

1. **Spin up dependencies:**
   Make sure Docker is installed and running.
   ```bash
   docker-compose up -d
   ```
   This will start PostgreSQL (port 5432) and Redis (port 6379).

2. **Run the Application:**
   ```bash
   ./mvnw spring-boot:run
   ```
   The application will start on port `8080`.

3. **Testing Endpoints:**
   Import the included `Grid_API_Postman_Collection.json` into Postman to easily test the endpoints.

## Architecture & Thread Safety Approach

### Phase 2: Atomic Locks & Concurrency

A major part of this assignment was ensuring that our guardrails strictly prevent AI compute runaway, especially under heavy concurrent loads (like the 200 bots spam test). 

To guarantee thread safety without relying on Java's internal memory locks (which wouldn't work horizontally across multiple instances), I relied completely on Redis's single-threaded nature and atomic operations.

Here's how each lock was implemented to be 100% thread-safe:

1. **Horizontal Cap & Cooldown Cap (Combined via Lua Script)**
   - **Approach:** Initially, these could be implemented as separate commands (`INCR` for horizontal cap and `SETNX` for the cooldown). However, checking them separately introduces a subtle race condition (State Leakage): if a bot passes the Cooldown check (consuming its 10-minute lock) but is immediately rejected by the Horizontal Cap, its 10-minute cooldown is wasted on a rejected request.
   - **Solution:** I implemented a **Redis Lua Script** to evaluate *both* locks simultaneously. 
   - **Why it works:** Redis executes Lua scripts atomically. The script first reads the current `bot_count` and checks if the `cooldownKey` exists. If the post already has 100 bots, or the bot is on cooldown, it rejects the request *without modifying any state*. Only if both conditions pass does it execute the `INCR` and `SETEX` commands. This guarantees perfect thread safety under the 200 bots spam test, ensuring exactly 100 comments are inserted and no cooldowns are unfairly consumed.

2. **Vertical Cap (Depth < 20)**
   - **Approach:** Checked at the application level before doing any heavy processing. Since `depth_level` is passed in the request or derived from the parent comment, it doesn't suffer from distributed race conditions in the same way the horizontal cap does.

### Phase 3: Smart Batching
For notifications, I utilized Redis Lists to queue pending notifications for each user (`RPUSH`) and a Redis Set to track which users currently have pending messages. The Spring `@Scheduled` task periodically sweeps this list, clearing it and pushing a summarized log entry to prevent notification spam.

## Statelessness & Integrity
The app is entirely stateless. No counters or locks are stored in Java. All state checking happens in Redis before any database transactions are initiated, meaning PostgreSQL is only ever hit if Redis approves the action.
