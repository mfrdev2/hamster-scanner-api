# Nitgen Hamster Fingerprint Scanner REST API Service

Spring Boot REST service for **Nitgen Hamster** biometric optical fingerprint scanner devices (Hamster I, Hamster II, Hamster III, Hamster DX, eNBioScan-C1) powered by Nitgen **NBioBSP SDK**.

---
DRIVER & SDK REQUIREMENTS:
- **Windows 10/11 64-bit** with **Nitgen Hamster / eNBioScan-C1 drivers** installed.
- **SDK LINK:** Lastest Hamster X Driver https://drive.google.com/drive/folders/1Dk_MSTnBWbS8uzPzRaOxc7aVZF0rVknc?usp=drive_link
- **SDK LINK:** eNBioBSP SDK https://drive.google.com/drive/folders/14sGwuWIyeVapvaYP8Laj4uhx4-V_SNmO?usp=drive_link


## 🚀 Features

- **Single Core REST API Endpoint**: `POST /api/capture-fingerprint` (with alias `/api/v1/fingerprint/capture`).
- **Direct Image Streaming**: `GET /api/capture-fingerprint/image` returns raw `image/png` or `image/jpeg` binary stream for direct HTML `<img>` embedding.
- **Biometric Templates**: Returns standardized ANSI/ISO `textFir` fingerprint template strings for secure database storage and matching.
- **Biometric 1:1 Verification**: `POST /api/fingerprint/verify` for comparing two templates or comparing a template against a live finger.
- **Hardware Thread-Safety**: ReentrantLock concurrency control prevents conflicting concurrent HTTP requests from corrupting the device buffer.
- **Auto Resource Extraction**: Native `NBioBSP.dll`, `NBioBSPJNI.dll`, and companion DLLs are bundled in the project and loaded automatically.
- **Device Diagnostics**: `GET /api/fingerprint/device-info` and `/api/fingerprint/ping` endpoints to check scanner health, resolution, brightness, contrast, and gain.
- **CORS Enabled**: Ready for browser frontends, React, Angular, Vue, and Electron kiosk applications.
- **Swagger / OpenAPI Documentation**: Interactive UI at `http://localhost:8079/swagger-ui.html`.

---

## 📡 API Specification

### Endpoints Overview

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/capture-fingerprint` | Captures fingerprint and returns Base64 image & TextFIR template |
| `GET`  | `/api/capture-fingerprint` | GET variant with optional query parameters |
| `GET`  | `/api/capture-fingerprint/image` | Returns raw `image/png` or `image/jpeg` binary stream |
| `POST` | `/api/fingerprint/verify` | 1:1 biometric matching between two templates or against live finger |
| `GET`  | `/api/fingerprint/device-info` | Returns scanner model, driver/SDK version, and sensor settings |
| `GET`  | `/api/fingerprint/ping` | Checks hardware connection status |

---

### 1. Capture Fingerprint (POST `/api/capture-fingerprint`)

#### Request Body (JSON)
```json
{
  "timeoutSeconds": 10,
  "timeoutMs": 10000,
  "imageFormat": "png",
  "quality": 100,
  "windowStyle": 1,
  "purpose": 1,
  "saveToDisk": false,
  "filename": "custom_finger.png"
}
```
*All fields are optional.*

#### Response (JSON)
```json
{
  "success": true,
  "code": 0,
  "message": "Fingerprint captured successfully",
  "data": {
    "fingerprintDataUrl": "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA...",
    "imageBase64": "iVBORw0KGgoAAAANSUhEUgAA...",
    "textFir": "4E495447454E000001000000...",
    "imageWidth": 260,
    "imageHeight": 300,
    "imageSizeBytes": 18450,
    "imageFormat": "png",
    "savedFilePath": null,
    "durationMs": 1250,
    "captureTime": "2026-08-03T12:00:00"
  },
  "timestamp": "2026-08-03T12:00:00.123"
}
```

---

### 2. Verify Fingerprint (POST `/api/fingerprint/verify`)

#### Compare Two Saved Templates:
```json
{
  "template1": "4E495447454E000001000000...",
  "template2": "4E495447454E000001000000..."
}
```

#### Response:
```json
{
  "success": true,
  "code": 0,
  "message": "Fingerprint templates matched successfully",
  "data": {
    "matched": true,
    "details": "Fingerprint templates matched successfully",
    "durationMs": 35
  },
  "timestamp": "2026-08-03T12:00:00.123"
}
```

---

### 3. Device Diagnostics (GET `/api/fingerprint/device-info`)

#### Response:
```json
{
  "success": true,
  "code": 0,
  "message": "Device info retrieved",
  "data": {
    "connected": true,
    "deviceCount": 1,
    "openedDeviceId": 0,
    "deviceName": "Nitgen Hamster / eNBioScan Optical Scanner",
    "description": "Nitgen Biometric Fingerprint Device",
    "sdkVersion": "4.860",
    "imageWidth": 260,
    "imageHeight": 300,
    "brightness": 50,
    "contrast": 50,
    "gain": 50,
    "detectedDevices": [
      "Nitgen Hamster (ID: 0, NameID: 1)"
    ]
  },
  "timestamp": "2026-08-03T12:00:00.123"
}
```

---

## 🛠️ Configuration (`application.yml`)

```yaml
server:
  port: 8079

hamster:
  scanner:
    timeout-ms: 10000       # Default capture timeout in ms (10 seconds)
    image-quality: 100      # Quality threshold (1-100)
    window-style: 1         # 1: INVISIBLE (silent background), 0: POPUP (Nitgen UI)
    image-format: "png"     # png, jpg, or bmp
    save-to-disk: false     # Whether to save captured image to disk
    output-dir: "C:/temp/fingerprints"
    dll-path: ""            # Optional custom path to Nitgen DLL directory
    device-id: 255          # 255: AUTO detect
```

---

## 💾 Driver & Native Library Setup

1. **Drivers Location**: Driver setup executables are located in:
   - `D:\Finger Print Device Driver (Hamstar)\Driver_Disk\FDU\HamsterII_III`
   - `D:\Finger Print Device Driver (Hamstar)\Driver_Disk\FDU\eNBioScan_C1`
2. **Bundled DLLs**: All 6 required Nitgen SDK DLLs are placed in `dll/` and packaged in `src/main/resources/dll/`:
   - `NBioBSP.dll`
   - `NBioBSPJNI.dll`
   - `NBioBSPCOM.dll`
   - `NBioBSPISO4JNI.dll`
   - `NBioNFIQ.dll`
   - `NBioNFIQJNI.dll`
3. **SDK JAR**: `lib/NBioBSPJNI.jar` is included in the project dependencies.

---

## 💻 How to Build and Run

### 1. Build:
```bash
mvn clean package
```

### 2. Run:
```bash
java -jar target/hamster-scanner-api-1.0.0.jar
```

Or using Maven wrapper directly:
```bash
mvnw spring-boot:run
```

### 3. Run in Mock / Development Mode (No Hardware or 64-bit JDK):
```bash
# Via Maven with dev profile
mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Or via JVM property
mvnw spring-boot:run -Dspring-boot.run.arguments="--hamster.scanner.mock-enabled=true"

# Or running the packaged JAR
java -jar target/hamster-scanner-api-1.0.0.jar --spring.profiles.active=dev
```

---

## 🧪 Testing with cURL / Browser

### 1. Swagger UI:
Open in browser: `http://localhost:8079/swagger-ui.html`

### 2. cURL Capture (POST):
```bash
curl -X POST http://localhost:8079/api/capture-fingerprint \
     -H "Content-Type: application/json" \
     -d '{"timeoutSeconds": 10, "imageFormat": "png"}'
```

### 3. Fetch Direct Image (HTML `<img>`):
```html
<img src="http://localhost:8079/api/capture-fingerprint/image?timeoutSeconds=10" alt="Fingerprint" />
```
