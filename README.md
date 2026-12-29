# EcoVision AI — Intelligent E-Waste Classification Using Computer Vision

An individual **Java Spring Boot** mini project that uses **OpenCV for Java (DNN)** and a pretrained **MobileNetV2 (ONNX)** neural network to classify uploaded e-waste images into five recycling categories, display genuine confidence scores and OpenCV edge/contour diagnostics, recommend safe recycling steps, and persist classification history in **MySQL 8**.

> **Important:** 100% pure Java backend — **no Python, no Flask**.

---

## Project Structure

```text
ecovision-ai/
├── backend/                          # Java 21 + Spring Boot 3.4 + OpenCV 4.9 + MySQL
│   ├── src/main/java/com/ecovision/
│   │   ├── config/                   # CORS configuration (Vercel + localhost)
│   │   ├── controller/               # REST API endpoints (/api/*)
│   │   ├── dto/                      # Response DTOs & Recycling Guide schema
│   │   ├── entity/                   # EWasteCategory enum & ClassificationRecord JPA entity
│   │   ├── exception/                # GlobalExceptionHandler (clean JSON errors)
│   │   ├── repository/               # Spring Data JPA repository (MySQL)
│   │   └── service/
│   │       ├── OpenCvVisionService.java     # OpenCV preprocessing, CV features & MobileNetV2 ONNX DNN
│   │       ├── ClassificationService.java   # Orchestration & MySQL persistence
│   │       └── RecyclingGuideService.java   # Domain recycling & safety recommendations
│   ├── src/main/resources/
│   │   ├── application.properties    # MySQL, multipart, CORS & model config (env-var ready)
│   │   └── models/
│   │       ├── mobilenetv2-12.onnx   # Pretrained MobileNetV2 CNN (14 MB, ImageNet-1000)
│   │       └── imagenet_classes.txt  # 1,000 ImageNet class labels
│   ├── src/test/java/com/ecovision/  # Automated JUnit + MockMvc + Real Model integration tests
│   ├── Dockerfile                    # Multi-stage Docker image for Render / Railway / Fly.io
│   ├── .env.example                  # Production environment variable template
│   └── pom.xml                       # Apache Maven configuration
├── frontend/                         # Ready for direct Vercel deployment
│   ├── index.html                    # Homepage with hero, KPI dashboard, categories & chart
│   ├── classify.html                 # Upload/preview, sample picker, CV overlay & results
│   ├── history.html                  # Searchable MySQL history, filters, CSV export & detail modal
│   ├── about.html                    # Architecture, tech stack & AI transparency docs
│   ├── css/styles.css                # Modern green & white design system
│   ├── js/
│   │   ├── config.js                 # Single configurable API_BASE_URL for Vercel/local
│   │   ├── api.js                    # Fetch REST client wrapper
│   │   ├── ui.js                     # Shared badges, toasts, recycling guide renderer
│   │   ├── home.js                   # Homepage stats, categories & doughnut chart
│   │   ├── classify.js               # Drag/drop upload, OpenCV overlay & diagnostics UI
│   │   └── history.js                # History pagination, filtering, delete & CSV export
│   ├── images/                       # Studio sample e-waste images & hero visual
│   └── vercel.json                   # Clean URLs & security/cache headers for Vercel
├── database/
│   └── schema.sql                    # MySQL 8 database & table schema
├── docker-compose.yml                # One-command local startup (MySQL + Backend + Frontend)
├── render.yaml                       # One-click Render Blueprint for Java backend
└── README.md
```

---

## Supported E-Waste Categories

1. **Mobile Phones** — Smartphones, handsets, and portable media devices
2. **Batteries** — AA/AAA/9V alkaline, NiMH, and lithium-ion cells
3. **Computers and Laptops** — Laptops, notebooks, desktops, monitors, keyboards
4. **Circuit Boards** — Printed circuit boards (PCBs) and motherboards
5. **Electronic Accessories** — Headphones, cables, mice, chargers, remotes, speakers

---

## How the Genuine Computer Vision Engine Works

EcoVision AI does **not** use random predictions or fake confidence scores.

1. **OpenCV Image Decoding & Preprocessing** (`Imgcodecs`, `Imgproc`):
   - Validates and decodes uploaded JPG/PNG/WebP/BMP images into a `Mat`.
   - Center-crops and resizes to `224 × 224` with PyTorch-exact ImageNet mean/std normalization.
2. **Pretrained MobileNetV2 Neural Network Inference** (`org.opencv.dnn.Dnn.readNetFromONNX`):
   - Loads `mobilenetv2-12.onnx` directly inside Java (CPU inference in ~60–150 ms per image).
   - Executes a real forward pass and computes numerically stable Softmax across all 1,000 ImageNet classes.
3. **OpenCV Visual Feature Extraction**:
   - Computes HSV solder-mask green %, copper/gold metallic casing %, dark screen surface %, neutral silver chassis %, Canny edge density, Sobel vertical vs. horizontal gradient energy, IC-like rectangular contours, and Laplacian sharpness.
   - Generates an annotated **OpenCV Canny Edge & Contour Overlay** returned alongside the prediction so faculty can inspect OpenCV processing live.
4. **Honest Hybrid Mapping**:
   - Standard ImageNet-1000 recognizes hardware such as `notebook`, `laptop`, `desktop computer`, `iPod`, `cellular telephone`, `mouse`, `microphone`, and `remote control`, but does **not** include dedicated classes for *printed circuit boards (PCBs)* or *AA/9V batteries*.
   - EcoVision AI transparently combines real MobileNetV2 softmax probabilities with deterministic OpenCV visual features (and displays both the exact raw Top-5 ImageNet predictions and the decision basis in the UI).
5. **Explicit Demo Mode Fallback**:
   - If `mobilenetv2-12.onnx` is removed or fails to load, the backend automatically reports `demoMode: true`, switches to OpenCV heuristic fallback, and displays an amber **Demo Mode** warning banner across the website.

---

## REST API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Status, OpenCV version, ONNX model loaded status, `demoMode`, DB status |
| `POST` | `/api/classify` | Upload image (`multipart/form-data`, field `file`), classify & save to MySQL |
| `GET` | `/api/history` | Paginated history (`category`, `search`, `page`, `size`) |
| `GET` | `/api/history/{id}` | Full record details including OpenCV overlay & recycling guide |
| `DELETE` | `/api/history/{id}` | Delete a single classification record |
| `DELETE` | `/api/history` | Clear all history (handy for resetting before a demo) |
| `GET` | `/api/stats` | Total count, avg confidence, latency, CO₂e estimate, category breakdown |
| `GET` | `/api/categories` | All 5 categories with structured recycling & safety guidelines |

---

## Option A: Run Locally (Quickest — Docker Compose)

Requires Docker Desktop:

```bash
cd ecovision-ai
docker compose up --build
```

- **Frontend:** http://localhost:3000
- **Backend API:** http://localhost:8080/api/health
- **MySQL 8:** `localhost:3306` (`ecovision_ai` / `root` / `ecovision123`)

---

## Option B: Run Locally (Manual Setup — Java + Maven + MySQL)

### Prerequisites
- JDK 21+
- Apache Maven 3.9+
- MySQL 8.0+

### 1. Create MySQL Database
```sql
SOURCE database/schema.sql;
```
*(Spring Boot also auto-creates tables via `spring.jpa.hibernate.ddl-auto=update`.)*

### 2. Start Java Spring Boot Backend
```bash
cd backend
export DB_URL="jdbc:mysql://localhost:3306/ecovision_ai?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```
Verify: open http://localhost:8080/api/health — confirm `"modelLoaded": true` and `"databaseStatus": "CONNECTED"`.

### 3. Run Automated Tests
```bash
cd backend
mvn test
```

### 4. Serve Frontend Locally
In a second terminal (use Node `npx serve`, VS Code Live Server, or any static HTTP server):
```bash
cd frontend
npx -y serve -l 3000 .
```
Open http://localhost:3000 in your browser.

---

## Step-by-Step Public Deployment Guide (For Live Faculty Demo)

To share a **public HTTPS website link** with your faculty, deploy the three tiers separately:

### Step 1: Push Project to GitHub
```bash
cd ecovision-ai
git init
git add .
git commit -m "Initial commit: EcoVision AI"
git branch -M main
git remote add origin https://github.com/<your-username>/ecovision-ai.git
git push -u origin main
```

### Step 2: Host Managed MySQL 8 Database (Free Tier)
Choose any free cloud MySQL provider:
- **Aiven for MySQL** (recommended — free MySQL 8 tier)
- **TiDB Cloud Serverless** (MySQL-compatible, generous free tier)
- **Railway MySQL**

Copy the connection details:
- Host, Port (`3306` or provider port), Database name (`ecovision_ai` or `defaultdb`), Username, Password.
- Build the JDBC URL:
  ```text
  jdbc:mysql://<HOST>:<PORT>/<DATABASE>?sslMode=REQUIRED&serverTimezone=UTC
  ```

### Step 3: Host Java Spring Boot Backend (Render via Docker)
1. Sign in to [render.com](https://render.com) with GitHub.
2. Click **New → Blueprint** and select your `ecovision-ai` repository (uses `render.yaml` automatically), **OR** click **New → Web Service**:
   - **Root Directory:** `backend`
   - **Runtime:** `Docker`
   - **Health Check Path:** `/api/health`
3. Add Environment Variables:
   - `DB_URL` → your JDBC URL from Step 2
   - `DB_USERNAME` → your DB username
   - `DB_PASSWORD` → your DB password
   - `CORS_ALLOWED_ORIGINS` → `https://*.vercel.app,http://localhost:3000` (update with your exact Vercel domain after Step 4)
4. Deploy and copy your public backend URL (e.g., `https://ecovision-ai-backend.onrender.com`).
5. Verify in browser: `https://ecovision-ai-backend.onrender.com/api/health` should show `"status": "UP"`, `"opencvReady": true`, `"modelLoaded": true`, `"databaseStatus": "CONNECTED"`.

*(Note: Free Render instances sleep after 15 minutes of inactivity. Open `/api/health` 1 minute before your faculty demo to wake it up!)*

### Step 4: Deploy Frontend to Vercel
1. Sign in to [vercel.com](https://vercel.com) with GitHub.
2. Open `frontend/js/config.js` and update `PRODUCTION_API_URL` to your Render backend URL:
   ```javascript
   const PRODUCTION_API_URL = "https://ecovision-ai-backend.onrender.com";
   ```
   Commit and push to GitHub.
3. In Vercel, click **Add New → Project**, select your `ecovision-ai` repository:
   - **Framework Preset:** `Other`
   - **Root Directory:** `frontend`
   - Leave Build Command and Output Directory blank.
4. Click **Deploy**. You immediately get a shareable public HTTPS link like:
   ```text
   https://ecovision-ai.vercel.app
   ```
5. (Recommended) Go back to Render → Environment Variables and tighten `CORS_ALLOWED_ORIGINS` to your exact Vercel URL (`https://ecovision-ai.vercel.app`).

---

## License

Built for educational and academic demonstration purposes.
