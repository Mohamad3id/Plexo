# Plexo External Control Panel

Standalone web control panel for managing and activating **Plexo** subscribers strictly by **MAC Address** and **Device ID**.

## Quick Start

1. Run the control panel server (requires Node.js 18+ with zero external npm dependencies):
   ```bash
   node server.js
   ```
   By default it listens on `http://0.0.0.0:8787` (override via `PORT=8080 node server.js`).

2. Open `http://<YOUR_SERVER_IP_OR_DOMAIN>:8787` in any browser.

3. On the Plexo app's login screen:
   - Enter your external Control Panel URL (`https://your-panel-domain.com` or `http://<LAN_IP>:8787`).
   - Copy the **MAC Address** and **Device ID** shown on the device screen.
   - Add the subscriber subscription in the web panel above with that exact **MAC Address** and **Device ID**.
   - Plexo polls the external panel automatically (or activates immediately when clicking **Activate Directly** or opening a `plexo://activate?...` link).

## API Contract

- `GET /api/device?mac=<MAC>&id=<DEVICE_ID>` (also accepts `&key=<DEVICE_ID>`)
  Returns the matching subscriber JSON object or `404`.
- `GET /api/devices`
  Returns all provisioned subscribers as a JSON array.
- `POST /api/devices`
  Upserts a subscriber binding (`macAddress`, `activationKey` / `deviceId`, `authMethod`, `serverName`, `serverUrl`, `username`, `password`, `activationCode`, `m3uUrl`, `notes`).
- `DELETE /api/devices?mac=<MAC>&id=<DEVICE_ID>`
  Removes a subscriber binding.
