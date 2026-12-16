const http = require('http');
const fs = require('fs');
const path = require('path');
const url = require('url');

const PORT = Number(process.env.PORT || 8787);
const HOST = process.env.HOST || '0.0.0.0';
const DATA_FILE = path.join(__dirname, 'devices.json');
const HTML_FILE = path.join(__dirname, 'index.html');

function normalizeMac(raw) {
  const hex = String(raw || '').toUpperCase().replace(/[^0-9A-F]/g, '');
  if (hex.length !== 12) return String(raw || '').trim().toUpperCase();
  return hex.match(/.{1,2}/g).join(':');
}

function normalizeId(raw) {
  return String(raw || '').trim().toUpperCase().replace(/\s+/g, '');
}

function readDevices() {
  try {
    if (!fs.existsSync(DATA_FILE)) return [];
    const raw = fs.readFileSync(DATA_FILE, 'utf8');
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function writeDevices(list) {
  fs.writeFileSync(DATA_FILE, JSON.stringify(list, null, 2), 'utf8');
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
    return sendJson(res, 200, { ok: true, count: readDevices().length });
  }

  if (req.method === 'GET' && pathname === '/api/devices') {
    return sendJson(res, 200, readDevices());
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
    if (!match) {
      return sendJson(res, 404, { error: 'not_found' });
    }
    return sendJson(res, 200, match);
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
      const entry = {
        id: `${mac}_${deviceKey}`,
        macAddress: mac,
        deviceId: deviceKey,
        activationKey: deviceKey,
        authMethod: String(body.authMethod || 'USERNAME_PASSWORD').trim() || 'USERNAME_PASSWORD',
        serverName: String(body.serverName || '').trim(),
        serverUrl: String(body.serverUrl || '').trim(),
        username: String(body.username || '').trim(),
        password: String(body.password || '').trim(),
        activationCode: String(body.activationCode || '').trim(),
        m3uUrl: String(body.m3uUrl || '').trim(),
        notes: String(body.notes || '').trim(),
        updatedAtMs: Date.now(),
      };
      const devices = readDevices().filter((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return !(dMac === mac && dKey === deviceKey);
      });
      devices.unshift(entry);
      writeDevices(devices);
      return sendJson(res, 200, { status: 'saved', device: entry });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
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
