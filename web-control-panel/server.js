const http = require('http');
const fs = require('fs');
const path = require('path');
const url = require('url');

const PORT = Number(process.env.PORT || 8787);
const HOST = process.env.HOST || '0.0.0.0';
const DATA_FILE = path.join(__dirname, 'devices.json');
const MESSAGES_FILE = path.join(__dirname, 'messages.json');
const HTML_FILE = path.join(__dirname, 'index.html');
const ONLINE_WINDOW_MS = 45 * 1000;

const geoCache = new Map();

function normalizeMac(raw) {
  const hex = String(raw || '').toUpperCase().replace(/[^0-9A-F]/g, '');
  if (hex.length !== 12) return String(raw || '').trim().toUpperCase();
  return hex.match(/.{1,2}/g).join(':');
}

function normalizeId(raw) {
  return String(raw || '').trim().toUpperCase().replace(/\s+/g, '');
}

function readJsonArray(filePath) {
  try {
    if (!fs.existsSync(filePath)) return [];
    const raw = fs.readFileSync(filePath, 'utf8');
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function writeJsonArray(filePath, list) {
  fs.writeFileSync(filePath, JSON.stringify(list, null, 2), 'utf8');
}

function readDevices() {
  return readJsonArray(DATA_FILE);
}

function writeDevices(list) {
  writeJsonArray(DATA_FILE, list);
}

function readMessages() {
  return readJsonArray(MESSAGES_FILE);
}

function writeMessages(list) {
  writeJsonArray(MESSAGES_FILE, list);
}

function getClientIp(req) {
  const forwarded = String(req.headers['x-forwarded-for'] || '').split(',')[0].trim();
  const realIp = String(req.headers['x-real-ip'] || '').trim();
  const remote = String(req.socket?.remoteAddress || '').replace(/^::ffff:/, '');
  return forwarded || realIp || remote || '';
}

function isPrivateIp(ip) {
  if (!ip) return true;
  if (ip === '127.0.0.1' || ip === '::1' || ip.startsWith('10.') || ip.startsWith('192.168.')) return true;
  if (/^172\.(1[6-9]|2\d|3[0-1])\./.test(ip)) return true;
  if (ip.startsWith('fc') || ip.startsWith('fd') || ip.startsWith('fe80')) return true;
  return false;
}

async function lookupGeoByIp(ip) {
  if (!ip || isPrivateIp(ip)) return null;
  const cached = geoCache.get(ip);
  if (cached && (Date.now() - cached.ts) < 60 * 60 * 1000) {
    return cached.data;
  }
  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 3000);
    const resp = await fetch(`https://ipwho.is/${encodeURIComponent(ip)}`, { signal: controller.signal });
    clearTimeout(timer);
    if (!resp.ok) return null;
    const data = await resp.json();
    if (data && data.success !== false) {
      const geo = {
        country: String(data.country || '').trim(),
        countryCode: String(data.country_code || '').trim().toUpperCase(),
        city: String(data.city || '').trim(),
        isp: String(data.connection?.isp || data.connection?.org || '').trim(),
        timezone: String(data.timezone?.id || '').trim(),
      };
      geoCache.set(ip, { ts: Date.now(), data: geo });
      return geo;
    }
  } catch {
    // Ignore geo lookup failure on offline hosts
  }
  return null;
}

function enrichDeviceOnlineState(device) {
  const lastSeenMs = Number(device.lastSeenMs || 0);
  const explicitOffline = Boolean(device.markedOffline);
  const isOnline = !explicitOffline && lastSeenMs > 0 && (Date.now() - lastSeenMs) <= ONLINE_WINDOW_MS;
  return {
    ...device,
    activated: device.activated !== undefined ? Boolean(device.activated) : true,
    allowManualUserPass: device.allowManualUserPass !== undefined ? Boolean(device.allowManualUserPass) : true,
    isOnline,
  };
}

function filterMessagesForDevice(messages, mac, deviceKey) {
  return messages
    .filter((m) => {
      const targetMac = normalizeMac(m.targetMac || '');
      const targetKey = normalizeId(m.targetDeviceId || '');
      if (!targetMac && !targetKey) return true; // broadcast to all
      if (targetMac && targetKey) return targetMac === mac && targetKey === deviceKey;
      if (targetMac) return targetMac === mac;
      return targetKey === deviceKey;
    })
    .slice(0, 30);
}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Accept',
    'Cache-Control': 'no-store',
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', (chunk) => {
      data += chunk;
      if (data.length > 1024 * 1024) {
        reject(new Error('Payload too large'));
        req.destroy();
      }
    });
    req.on('end', () => resolve(data));
    req.on('error', reject);
  });
}

const server = http.createServer(async (req, res) => {
  const parsedUrl = url.parse(req.url || '/', true);
  const pathname = parsedUrl.pathname || '/';
  const query = parsedUrl.query || {};

  if (req.method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, DELETE, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type, Accept',
    });
    res.end();
    return;
  }

  if (req.method === 'GET' && pathname === '/api/health') {
    const devices = readDevices().map(enrichDeviceOnlineState);
    return sendJson(res, 200, {
      ok: true,
      count: devices.length,
      onlineCount: devices.filter((d) => d.isOnline).length,
      messagesCount: readMessages().length,
    });
  }

  if (req.method === 'GET' && pathname === '/api/devices') {
    const enriched = readDevices().map(enrichDeviceOnlineState);
    return sendJson(res, 200, enriched);
  }

  if (req.method === 'GET' && pathname === '/api/device') {
    const mac = normalizeMac(query.mac || '');
    const reqId = normalizeId(query.id || query.key || query.deviceId || '');
    if (!mac || !reqId) {
      return sendJson(res, 400, { error: 'mac and id/key are required' });
    }
    const devices = readDevices();
    const match = devices.find((d) => {
      const dMac = normalizeMac(d.macAddress || d.mac);
      const dKey = normalizeId(d.activationKey || d.key || d.deviceId || d.id);
      return dMac === mac && dKey === reqId;
    });
    const adminMessages = filterMessagesForDevice(readMessages(), mac, reqId);
    if (!match) {
      return sendJson(res, 404, { error: 'not_found', adminMessages });
    }
    return sendJson(res, 200, {
      ...enrichDeviceOnlineState(match),
      device: enrichDeviceOnlineState(match),
      adminMessages,
    });
  }

  if (req.method === 'POST' && pathname === '/api/devices') {
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const mac = normalizeMac(body.macAddress || body.mac);
      const deviceKey = normalizeId(body.activationKey || body.deviceId || body.id || body.key);
      if (!/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(mac) || deviceKey.length < 4) {
        return sendJson(res, 400, { error: 'Valid MAC address and Device ID (4+ chars) are required' });
      }
      const existingList = readDevices();
      const prev = existingList.find((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return dMac === mac && dKey === deviceKey;
      }) || {};

      const entry = {
        ...prev,
        id: `${mac}_${deviceKey}`,
        macAddress: mac,
        deviceId: deviceKey,
        activationKey: deviceKey,
        activated: body.activated !== undefined ? Boolean(body.activated) : true,
        allowManualUserPass: body.allowManualUserPass !== undefined ? Boolean(body.allowManualUserPass) : true,
        authMethod: String(body.authMethod || prev.authMethod || 'USERNAME_PASSWORD').trim() || 'USERNAME_PASSWORD',
        serverName: String(body.serverName ?? prev.serverName ?? '').trim(),
        serverUrl: String(body.serverUrl ?? prev.serverUrl ?? '').trim(),
        username: String(body.username ?? prev.username ?? '').trim(),
        password: String(body.password ?? prev.password ?? '').trim(),
        activationCode: String(body.activationCode ?? prev.activationCode ?? '').trim(),
        m3uUrl: String(body.m3uUrl ?? prev.m3uUrl ?? '').trim(),
        notes: String(body.notes ?? prev.notes ?? '').trim(),
        updatedAtMs: Date.now(),
      };
      const devices = existingList.filter((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return !(dMac === mac && dKey === deviceKey);
      });
      devices.unshift(entry);
      writeDevices(devices);
      return sendJson(res, 200, { status: 'saved', device: enrichDeviceOnlineState(entry) });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'POST' && pathname === '/api/devices/toggle-activation') {
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const mac = normalizeMac(body.macAddress || body.mac);
      const deviceKey = normalizeId(body.activationKey || body.deviceId || body.id || body.key);
      const devices = readDevices();
      const idx = devices.findIndex((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return dMac === mac && dKey === deviceKey;
      });
      if (idx === -1) {
        return sendJson(res, 404, { error: 'Device not found' });
      }
      const nextActivated = body.activated !== undefined ? Boolean(body.activated) : !Boolean(devices[idx].activated);
      const nextManual = body.allowManualUserPass !== undefined
        ? Boolean(body.allowManualUserPass)
        : (devices[idx].allowManualUserPass !== undefined ? Boolean(devices[idx].allowManualUserPass) : true);
      devices[idx] = {
        ...devices[idx],
        activated: nextActivated,
        allowManualUserPass: nextManual,
        updatedAtMs: Date.now(),
      };
      writeDevices(devices);
      return sendJson(res, 200, { status: 'updated', device: enrichDeviceOnlineState(devices[idx]) });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'POST' && pathname === '/api/heartbeat') {
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const mac = normalizeMac(body.macAddress || body.mac);
      const deviceKey = normalizeId(body.activationKey || body.deviceId || body.id || body.key);
      if (!/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(mac) || deviceKey.length < 4) {
        return sendJson(res, 400, { error: 'Valid MAC address and Device ID are required' });
      }

      const clientIp = getClientIp(req);
      const bodyPublicIp = String(body.publicIp || '').trim();
      const effectiveIp = bodyPublicIp || clientIp;
      const cfCountry = String(req.headers['cf-ipcountry'] || req.headers['x-vercel-ip-country'] || '').trim().toUpperCase();
      let country = String(body.country || '').trim();
      let countryCode = String(body.countryCode || cfCountry || '').trim().toUpperCase();
      let city = String(body.city || '').trim();
      let isp = String(body.isp || '').trim();
      let timezone = String(body.timezone || '').trim();

      if (!country || !city) {
        const ipGeo = await lookupGeoByIp(effectiveIp);
        if (ipGeo) {
          if (!country) country = ipGeo.country;
          if (!countryCode) countryCode = ipGeo.countryCode;
          if (!city) city = ipGeo.city;
          if (!isp) isp = ipGeo.isp;
          if (!timezone) timezone = ipGeo.timezone;
        }
      }

      const devices = readDevices();
      const existingIdx = devices.findIndex((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return dMac === mac && dKey === deviceKey;
      });

      const prev = existingIdx >= 0 ? devices[existingIdx] : {
        id: `${mac}_${deviceKey}`,
        macAddress: mac,
        deviceId: deviceKey,
        activationKey: deviceKey,
        activated: false,
        allowManualUserPass: true,
        authMethod: 'USERNAME_PASSWORD',
        serverName: '',
        serverUrl: '',
        username: '',
        password: '',
        activationCode: '',
        m3uUrl: '',
        notes: '',
        updatedAtMs: Date.now(),
      };

      const updated = {
        ...prev,
        lastSeenMs: Date.now(),
        markedOffline: false,
        deviceName: String(body.deviceName || prev.deviceName || '').trim(),
        deviceType: String(body.deviceType || prev.deviceType || '').trim(),
        appVersion: String(body.appVersion || prev.appVersion || '').trim(),
        networkType: String(body.networkType || prev.networkType || '').trim(),
        isAppSignedIn: Boolean(body.isAppSignedIn),
        activeServerName: String(body.activeServerName || '').trim(),
        activeUsername: String(body.activeUsername || '').trim(),
        ipAddress: effectiveIp || prev.ipAddress || '',
        country: country || prev.country || '',
        countryCode: countryCode || prev.countryCode || '',
        city: city || prev.city || '',
        isp: isp || prev.isp || '',
        timezone: timezone || prev.timezone || '',
        localeCountry: String(body.localeCountry || prev.localeCountry || '').trim(),
      };

      if (existingIdx >= 0) {
        devices[existingIdx] = updated;
      } else {
        devices.unshift(updated);
      }
      writeDevices(devices);

      const adminMessages = filterMessagesForDevice(readMessages(), mac, deviceKey);
      return sendJson(res, 200, {
        ok: true,
        registered: existingIdx >= 0,
        device: enrichDeviceOnlineState(updated),
        adminMessages,
      });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'POST' && pathname === '/api/offline') {
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const mac = normalizeMac(body.macAddress || body.mac);
      const deviceKey = normalizeId(body.activationKey || body.deviceId || body.id || body.key);
      const devices = readDevices();
      const idx = devices.findIndex((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return dMac === mac && dKey === deviceKey;
      });
      if (idx >= 0) {
        devices[idx] = { ...devices[idx], markedOffline: true, lastSeenMs: Date.now() };
        writeDevices(devices);
      }
      return sendJson(res, 200, { ok: true });
    } catch {
      return sendJson(res, 400, { error: 'Invalid JSON' });
    }
  }

  if (req.method === 'DELETE' && pathname === '/api/devices') {
    const mac = normalizeMac(query.mac || '');
    const reqId = normalizeId(query.id || query.key || '');
    const updated = readDevices().filter((d) => {
      const dMac = normalizeMac(d.macAddress || d.mac);
      const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
      if (reqId) return !(dMac === mac && dKey === reqId);
      return dMac !== mac;
    });
    writeDevices(updated);
    return sendJson(res, 200, { status: 'deleted', remaining: updated.length });
  }

  if (req.method === 'GET' && pathname === '/api/messages') {
    return sendJson(res, 200, readMessages());
  }

  if (req.method === 'POST' && pathname === '/api/messages') {
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const title = String(body.title || '').trim();
      const messageBody = String(body.body || body.message || '').trim();
      if (!title || !messageBody) {
        return sendJson(res, 400, { error: 'Title and message body are required' });
      }
      const targetMac = body.targetMac ? normalizeMac(body.targetMac) : '';
      const targetDeviceId = body.targetDeviceId ? normalizeId(body.targetDeviceId) : '';
      const entry = {
        id: `msg_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
        title,
        body: messageBody,
        priority: String(body.priority || 'INFO').trim().toUpperCase(),
        targetMac,
        targetDeviceId,
        createdAtMs: Date.now(),
      };
      const messages = readMessages();
      messages.unshift(entry);
      writeMessages(messages.slice(0, 100));
      return sendJson(res, 200, { status: 'sent', message: entry });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'DELETE' && pathname === '/api/messages') {
    const id = String(query.id || '').trim();
    const updated = id ? readMessages().filter((m) => m.id !== id) : [];
    writeMessages(updated);
    return sendJson(res, 200, { status: 'deleted', remaining: updated.length });
  }

  if (req.method === 'GET' && (pathname === '/' || pathname === '/index.html' || pathname === '/panel')) {
    try {
      const html = fs.readFileSync(HTML_FILE, 'utf8');
      res.writeHead(200, {
        'Content-Type': 'text/html; charset=utf-8',
        'Content-Length': Buffer.byteLength(html),
      });
      res.end(html);
      return;
    } catch {
      res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Unable to load index.html');
      return;
    }
  }

  sendJson(res, 404, { error: 'Endpoint not found' });
});

server.listen(PORT, HOST, () => {
  console.log(`Plexo External Control Panel running on http://${HOST}:${PORT}`);
});
