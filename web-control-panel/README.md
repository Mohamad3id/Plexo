# Plexo External Control Panel

Standalone internet web control panel for managing **Plexo** devices by **MAC Address** and **Device ID**:

- **Device Activation & Manual Login Gate**: Activate or deactivate a device directly. Once activated on the panel, the **Username & Password login card** appears inside the Plexo app.
- **Direct Credentials Push**: Optionally push `serverName`, `serverUrl`, `username`, `password`, `activationCode`, or `m3uUrl` directly from this web page so the app auto-connects without manual typing.
- **Admin Messages & Notifications**: Broadcast alerts to all apps or target a specific `MAC + Device ID`. Delivered both as an Android system notification and an interactive in-app alert banner + notification history.
- **Live Online / Country / Device Telemetry**: Monitors live heartbeats (45-second online window) showing `Online` / `Offline` status, country & flag, city, public IP, ISP, timezone, network type (`Wi-Fi`, `Ethernet`, `Cellular`), device model, app version, and active username.

## Free Hosting from GitHub (Render.com Blueprint — Free Tier)

1. Push this project to your GitHub repository (using the **GitHub** button in AI Studio).
2. Sign in to [Render.com](https://render.com) with your GitHub account.
3. Click **New + -> Blueprint** (or **New + -> Web Service**):
   - Select your GitHub repository — `render.yaml` configures `rootDir: web-control-panel`, `plan: free`, and `node server.js` automatically (or set **Root Directory** to `web-control-panel` and **Start Command** to `node server.js`).
4. Copy the live HTTPS URL Render gives you (e.g. `https://plexo-control-panel.onrender.com`) and enter it inside the Plexo app under **Configure Panel Server URL**.

> Note: GitHub Pages only hosts static HTML and cannot run the `/api/heartbeat` or `/api/devices` backend; hosting from GitHub on **Render**, **Koyeb**, or **Railway** (free tier) runs both the web page and live API together.

## Quick Local Start

```bash
node server.js
```

Listens on `http://0.0.0.0:8787` (override via `PORT=8080 node server.js`).

## Admin Authentication

- The web dashboard and all admin API routes (`/api/devices`, `/api/devices/toggle-activation`, `/api/messages`) require an authenticated admin session (`Authorization: Bearer <token>`).
- Optional environment variable overrides for Node hosting: `PANEL_USERNAME`, `PANEL_PASSWORD` (or `PANEL_PASSWORD_HASH`), and `PANEL_SESSION_SECRET`.

## API Contract

- `GET /api/health` — Health check & live device/online/message counts.
- `POST /api/admin/login` | `GET /api/admin/session` | `POST /api/admin/logout` — Admin authentication and session management.
- `GET /api/devices` *(auth)* — Returns all registered/provisioned devices with live computed `isOnline` & telemetry.
- `GET /api/device?mac=<MAC>&id=<DEVICE_ID>` — Device poll endpoint returning `{ device, adminMessages }` matching that device.
- `POST /api/devices` *(auth)* — Upserts device activation (`activated`, `allowManualUserPass`) and optional subscription credentials.
- `POST /api/devices/toggle-activation` *(auth)* — Toggles `activated` / `allowManualUserPass` for a device.
- `POST /api/heartbeat` — Receives device online/geo/network/model telemetry and returns `{ registered, device, adminMessages }`.
- `POST /api/offline` — Marks a device offline immediately.
- `DELETE /api/devices?mac=<MAC>&id=<DEVICE_ID>` *(auth)* — Removes a device record.
- `GET /api/messages` *(auth)* | `POST /api/messages` *(auth)* | `DELETE /api/messages?id=<MSG_ID>` *(auth)* — List, send, or delete admin notifications.
