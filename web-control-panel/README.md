# Plexo External Control Panel

Standalone internet web control panel for managing **Plexo** devices by **MAC Address** and **Device ID**:

- **Device Activation & Manual Login Gate**: Activate or deactivate a device directly. Once activated on the panel, the **Username & Password login card** appears inside the Plexo app.
- **Direct Credentials Push**: Optionally push `serverName`, `serverUrl`, `username`, `password`, `activationCode`, or `m3uUrl` directly from this web page so the app auto-connects without manual typing.
- **Admin Messages & Notifications**: Broadcast alerts to all apps or target a specific `MAC + Device ID`. Delivered both as an Android system notification and an interactive in-app alert banner + notification history.
- **Live Online / Country / Device Telemetry**: Monitors live heartbeats (45-second online window) showing `Online` / `Offline` status, country & flag, city, public IP, ISP, timezone, network type (`Wi-Fi`, `Ethernet`, `Cellular`), device model, app version, and active username.

## Quick Start

1. Run the control panel server (requires Node.js 18+ with zero external npm dependencies):
   ```bash
   node server.js
   ```
   By default it listens on `http://0.0.0.0:8787` (override via `PORT=8080 node server.js`).

2. Open `http://<YOUR_SERVER_IP_OR_DOMAIN>:8787` in any browser.

3. In the Plexo app login screen:
   - Enter your external Control Panel URL (`https://your-panel-domain.com` or `http://<LAN_IP>:8787`).
   - Copy the **MAC Address** and **Device ID** shown on the device screen.
   - Activate the device (and optionally push credentials or send notifications) from the web panel.

## API Contract

- `GET /api/devices` — Returns all registered/provisioned devices with live computed `isOnline` & telemetry.
- `GET /api/device?mac=<MAC>&id=<DEVICE_ID>` — Returns `{ device, adminMessages }` matching that device.
- `POST /api/devices` — Upserts device activation (`activated`, `allowManualUserPass`) and optional subscription credentials (`authMethod`, `serverName`, `serverUrl`, `username`, `password`, `activationCode`, `m3uUrl`, `notes`).
- `POST /api/devices/toggle-activation` — Toggles `activated` / `allowManualUserPass` for a device.
- `POST /api/heartbeat` — Receives device online/geo/network/model telemetry and returns `{ registered, device, adminMessages }`.
- `POST /api/offline` — Marks a device offline immediately.
- `DELETE /api/devices?mac=<MAC>&id=<DEVICE_ID>` — Removes a device record.
- `GET /api/messages` | `POST /api/messages` | `DELETE /api/messages?id=<MSG_ID>` — List, send (`title`, `body`, `priority`, optional `targetMac` & `targetDeviceId`), or delete admin notifications.
