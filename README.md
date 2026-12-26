# TravelBuddy AI — Full-Stack Java Travel Companion

An India-focused AI travel assistant, destination guide, booking API, and AR navigator built with **React + TypeScript + Vite** on the frontend and **Java Spring Boot 3.4** on the backend — featuring **RAG retrieval**, **AI Agent tool calling**, a standards-compliant **MCP (Model Context Protocol) server**, **JWT authentication**, **Redis caching**, **PostgreSQL (`pgvector`)**, **Docker Compose**, and **AWS ECS Fargate** deployment templates.

**Live demo:** [https://travelbuddy-ai.darshanshetty085.prod.page/](https://travelbuddy-ai.darshanshetty085.prod.page/)  
Demo login: `demo@travelbuddy.local` / `demo1234`  
The free host sleeps after inactivity; the first visit can take ~30 seconds to wake up.

## Screenshots

**Home**
![TravelBuddy AI home page](docs/screenshots/home.png)

**AI Travel Studio — day-by-day itinerary chat**
![Chat with a 3-day Goa itinerary](docs/screenshots/chat-itinerary.png)

**Explore India**
![Explore India attractions, hotels and tickets](docs/screenshots/explore.jpg)

---

## Architecture Overview

```mermaid
flowchart LR
    UI["React + TypeScript SPA<br/>(Home, Explore, AI Travel Studio, AR Navigator, Community, My Bookings)"] --> API["Spring Boot 3.4 Backend (:8080)"]
    MCPClient["MCP Clients<br/>(Claude Desktop / Cursor / Agents)"] --> MCP["POST /mcp<br/>(JSON-RPC 2.0 Server)"]
    API --> Chat["ChatbotService<br/>(20+ Guides + Context)"]
    API --> RAG["TravelRagService<br/>(TF-IDF Cosine Similarity)"]
    API --> Tools["TravelAgentTools<br/>(Hotels, Tickets, Budget, SOS)"]
    MCP --> Tools
    API --> Auth["AuthJwtService<br/>(BCrypt + HMAC-SHA256 JWT)"]
    API --> Cache["Spring Cache<br/>(Simple local / Redis prod)"]
    API --> DB["SQLite (local) / PostgreSQL + pgvector (Docker & AWS)"]
    API --> Docs["OpenAPI / Swagger UI<br/>(/swagger-ui.html)"]
```

The frontend is a single-page app with one responsive header and footer. Every browser call goes through `src/lib/api.ts` (`API_BASE`), which is empty by default so all requests use relative paths like `/api/chat`. The same build therefore works on `localhost`, a tunnel, or any deployed host. Set `VITE_API_BASE` at build time only when the API runs on another origin.

---

## Key Features

- **Modern AI Travel Studio (`/chat`)**: Dark/Light theme toggle, rich Markdown rendering, day-by-day itineraries (Day 1 / Day 2 plans even when a budget is also asked), context-aware follow-up chips, voice input (Web Speech API), copy/save replies, PDF export of the itinerary, and a 3-tab **Travel Toolkit** (*Explore & Book*, *Budget & FX*, *Saved & SOS*) with PDF, share link and delete for saved guides. Chat times are shown in IST. The Online badge comes from a real `GET /api/health` check that repeats every 30 seconds.
- **Shareable Itineraries**: `POST /api/share` stores an itinerary and returns a short link (`/itinerary?id=...`) that anyone can open, print, or save as a PDF.
- **Explore India (`/explore`)**: Attractions, hotels and tickets with photos, city filter, sorting (rating, price, name) and search. Hotel booking uses a shared check-in, check-out, guests and rooms form with a live total. Booking needs a logged-in traveler.
- **My Bookings (`/bookings`)**: Hotel and ticket bookings for the logged-in traveler, with cancel support. Cancelling returns rooms or ticket slots.
- **Home (`/`)**: Responsive landing page with a mobile menu, live weather cards for five Indian cities (Open-Meteo, no API key), destinations, and footer pages (About, Privacy, Terms, Contact).
- **RAG Retrieval Engine**: `TravelRagService` indexes curated destination guides, practical travel topics (e-Visa, UPI, SIM, IRCTC trains, safety, festivals), FAQs, and attractions using TF-IDF cosine similarity.
- **AI Agent Tool Registry**: `TravelAgentTools` exposes typed JSON-Schema tools (`search_destinations`, `find_hotels`, `find_tickets`, `book_hotel`, `estimate_trip_budget`, `get_tourist_sos`).
- **MCP Server (`POST /mcp`)**: Exposes TravelBuddy tools & RAG stats over JSON-RPC 2.0 (`initialize`, `tools/list`, `tools/call`, `resources/list`, `resources/read`, `ping`).
- **JWT Authentication**: BCrypt password hashing + signed HMAC-SHA256 JWT tokens (`/api/auth/register`, `/api/auth/login`, `/api/auth/me`).
- **AR Navigator (`/navigator`, demo)**: Camera overlay with sample Mumbai attractions loaded from `/api/attractions`, detail modals and Google Maps links. Distances are fixed example values, not live GPS.
- **Traveler Community (`/community`)**: Reviews with helpful votes, seeded with sample traveler reviews.
- **API Docs**: Springdoc OpenAPI UI at `/swagger-ui.html` and JSON at `/v3/api-docs`.
- **Production Readiness**: Spring Boot Actuator (`/actuator/health`), dual SQLite/PostgreSQL (`pgvector`) initializer, Redis caching with cache eviction on bookings, global JSON exception handling, multi-stage `Dockerfile`s, `docker-compose.yml`, GitHub Actions CI/CD, and AWS ECS Fargate task definition.

---

## Quick Start (Local Development)

### Option 1: Run Everything from Spring Boot (Single Port `:8080`)
```powershell
cd backend-java
.\mvnw.cmd spring-boot:run
```
Open **`http://localhost:8080/`** (serves the bundled React app + REST API + MCP server).

To rebuild the frontend into the Spring Boot static folder:
```bash
npm install
npm run build
# copy dist/* into backend-java/src/main/resources/static/
```

### Option 2: Frontend Dev Server with Hot Reload
```powershell
# Terminal 1 — Backend (:8080)
cd backend-java
.\mvnw.cmd spring-boot:run

# Terminal 2 — Frontend (:5173, proxies /api -> :8080)
npm install
npm run dev
```

### Option 3: Docker Compose (`PostgreSQL + pgvector` + `Redis` + `Backend` + `Frontend`)
```bash
docker compose up --build
```
- Frontend: `http://localhost:3000`
- Backend API & Actuator: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html` (served by the backend; the nginx frontend container proxies `/api/`, `/actuator/` and `/mcp` only)

---

## Tests

JUnit 5 tests cover the REST API, seeding, share links, booking validation, cancel restore and Swagger docs:

```bash
cd backend-java
./mvnw test        # Windows: .\mvnw.cmd test
```

The test suite starts the Spring Boot context against a local SQLite test database (`backend-java/target/test-tourist-guide.db`).

---

## API & MCP Reference

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/health` | Service status & Java runtime info |
| `GET` | `/actuator/health` | Spring Boot Actuator healthcheck |
| `GET` | `/swagger-ui.html` | Swagger UI for all REST endpoints |
| `GET` | `/v3/api-docs` | OpenAPI 3 JSON document |
| `POST` | `/api/chat` | Context-aware travel chatbot (`{ message, activeTopic }`) |
| `GET` | `/api/rag/stats` | RAG index stats (chunks, vocabulary, sources) |
| `GET` | `/api/rag/search?q=...` | Semantic RAG search results with cosine scores |
| `GET` | `/api/agent/tools` | List AI Agent tools and JSON Schemas |
| `POST` | `/api/agent/tools/{toolName}` | Execute an AI Agent tool directly |
| `GET` | `/mcp/info` | MCP server metadata and tool list |
| `POST` | `/mcp` | MCP JSON-RPC 2.0 endpoint |
| `GET` | `/api/attractions` | List/filter attractions (`?category=`, `?q=`) with photos |
| `GET` | `/api/hotels` | List/filter hotels (`?city=`) with photos |
| `GET` | `/api/tickets` | List/filter attraction tickets (`?city=`) |
| `POST` | `/api/bookings/hotel` | Book a hotel stay with dates, guests and rooms (validates `YYYY-MM-DD`, check-out after check-in) |
| `POST` | `/api/bookings/ticket` | Reserve attraction tickets |
| `GET` | `/api/my-bookings?userId=...` | View hotel and ticket bookings |
| `POST` | `/api/bookings/cancel/{type}/{bookingId}` | Cancel a hotel or ticket booking and restore rooms/slots |
| `POST` | `/api/share` | Save an itinerary and get a share id and path |
| `GET` | `/api/share/{id}` | Load a shared itinerary (`{ id, title, content, createdAt }`) |
| `GET/POST` | `/api/reviews` | Read or create attraction reviews |
| `POST` | `/api/reviews/{reviewId}/vote` | Mark a review as helpful |
| `POST` | `/api/auth/register` | Register user (BCrypt + returns JWT) |
| `POST` | `/api/auth/login` | Login user (returns JWT) |
| `POST` | `/api/auth/admin/login` | Login admin (returns JWT with `ADMIN` role) |
| `GET` | `/api/auth/me` | Verify `Authorization: Bearer <token>` |
| `GET` | `/api/admin/overview` | Admin dashboard data: stats, recent bookings, reviews, users (requires admin JWT) |
| `POST` | `/api/payment/create-order` | Create a UPI payment order (returns order ID + UPI intent URI) |
| `GET` | `/api/payment/status/{orderId}` | Check payment order status |
| `POST` | `/api/payment/confirm/{orderId}` | Confirm a pending demo payment order |

## Frontend Routes

| Route | Page |
|---|---|
| `/` | Home landing page with live weather cards |
| `/explore` | Explore India: attractions, hotels and tickets with photos, filters, sorting, booking + UPI payment |
| `/chat` | AI Travel Studio chatbot with Travel Toolkit (Explore & Book, Budget & FX, Saved & SOS). Requires login. |
| `/navigator` | AR Navigator with live attraction overlays |
| `/community` | Traveler reviews and helpful votes |
| `/bookings` | My Bookings: cancel hotel or ticket bookings |
| `/itinerary?id=...` | Shared itinerary view with print and PDF buttons |
| `/about`, `/privacy`, `/terms`, `/contact` | Footer information pages |
| `/payment` | PaymentDashboard: PhonePe / Paytm UPI QR checkout |
| `/login` | Register / login with JWT and view or cancel your bookings |
| `/login.html` | Standalone travel-only login page (the Admin tab is hidden from the public page) |
| `/login.html?role=admin` | Direct admin login URL; shows the Admin tab |
| `/admin.html` | Standalone admin dashboard for logged-in admins: stats, bookings, reviews, users |
| `/Darshan_Shetty_Resume.pdf` | Developer resume PDF |
| missing pages | Friendly 404 page (HTML); unknown `/api/*` paths return JSON 404 |

---

### Demo Logins

**Demo traveler** (seeded on first start, with one hotel booking and one ticket booking):

- URL: `http://localhost:8080/login.html` (or click **Try Demo Login**)
- The **Start Your AI Journey** button sends logged-out visitors to this login page first.
- Email: `demo@travelbuddy.local`
- Password: `demo1234`

**Demo admin**:

- The Admin tab is not public. Open the direct URL `http://localhost:8080/login.html?role=admin`.
- Email: `admin@travelbuddy.local`
- Password: `admin123`
- After admin login, the browser opens the admin dashboard at `/admin.html`.
- Change the admin password in `application.properties` / the database before any real use.

The backend creates these accounts on first start if they are missing. The public database seed adds 23 attractions with photos, 26 hotels across 12+ cities, and 8 sample Community reviews. Seed data is inserted only when rows are missing, so a running database picks up new rows without a rebuild.

Bookings and UPI payments are simulated for this demo. No real reservation is made and no money is charged. The Community page marks the starting reviews as sample data.

Password reset by email is not available in this demo. Create a new account or use the demo traveler.

### Weather

The Home page fetches live weather for New Delhi, Mumbai, Jaipur, Kochi and Manali from the keyless Open-Meteo API in the browser. If the request fails, the page shows a short fallback message.

### Environment variables

See `env.example`. Frontend build variables start with `VITE_` and are read at build time:

- `VITE_API_BASE` — optional API origin. Leave empty for same-origin relative calls.

## Deploy a Public Demo (Render)

The app is one service: Spring Boot serves the built React app and the REST API on the same URL.
A `render.yaml` blueprint is included at the repository root. It uses the backend Docker image,
reads the platform port, keeps SQLite data in the container and asks Render to generate a JWT secret.

1. Push this repository to GitHub.
2. In Render, choose **New > Blueprint**, connect the GitHub repository and apply `render.yaml`.
3. Wait for the health check on `/actuator/health` to pass. The stable URL looks like
   `https://your-service.onrender.com`. (The current live demo linked at the top runs on the blitz.cloud free plan.)

Notes: the free plan sleeps after idle time, so the first visit can take a few seconds to wake up.
The SQLite demo database is recreated from the seed files on each start. Use the demo traveler
(`demo@travelbuddy.local` / `demo1234`) to try login, chat, booking and resume download.
Do not use a temporary tunnel link on a resume; use the deployed URL.

## AWS Deployment Guide

1. **Database & Cache**: Launch **Amazon RDS for PostgreSQL 16** (enable `pgvector`) and **ElastiCache Redis**.
2. **Container Registry**: Push backend image built from `backend-java/Dockerfile` to **Amazon ECR**.
3. **Compute**: Deploy using [deploy/aws/ecs-task-definition.json](deploy/aws/ecs-task-definition.json) on **Amazon ECS (Fargate)** behind an **Application Load Balancer (ALB)** checking `/actuator/health`.
4. **Frontend**: Build `npm run build` and upload `dist/` to **Amazon S3 + CloudFront**.
5. **Secrets & Logs**: Store DB credentials, `APP_JWT_SECRET`, and optional `AI_API_KEY` in **AWS Secrets Manager**, with logs streamed to **CloudWatch**.

---

## Developer

- GitHub: [darshanshetty085-oss](https://github.com/darshanshetty085-oss)
- LinkedIn: [Darshan Shetty](https://www.linkedin.com/in/darshan-shetty-538560416)

## Publishing to GitHub

1. Secrets (`.env`), build artifacts (`node_modules/`, `dist/`, `backend-java/target/`), and local SQLite DB files (`*.db`) are excluded via [.gitignore](.gitignore).
2. Run:
   ```bash
   git init
   git add .
   git commit -m "Initial commit: TravelBuddy AI (React + Spring Boot + RAG + MCP + Docker + AWS)"
   git branch -M main
   git remote add origin https://github.com/<your-username>/<your-repo>.git
   git push -u origin main
   ```
3. GitHub Actions ([.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)) will automatically lint/build React, run Java tests, package the JAR, and verify both Docker images on every push.
