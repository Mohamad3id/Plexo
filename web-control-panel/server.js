const http = require('http');
const fs = require('fs');
const path = require('path');
const url = require('url');
const crypto = require('crypto');

const parsedPort = Number(process.env.PORT);
const PORT = Number.isInteger(parsedPort) && parsedPort > 0 ? parsedPort : 8787;
const HOST = process.env.HOST || '0.0.0.0';
const DATA_FILE = path.join(__dirname, 'devices.json');
const MESSAGES_FILE = path.join(__dirname, 'messages.json');
const HTML_FILE = path.join(__dirname, 'index.html');
const ONLINE_WINDOW_MS = 45 * 1000;
const SESSION_TTL_MS = 24 * 60 * 60 * 1000;

const ADMIN_USERNAME = String(process.env.PANEL_USERNAME || 'BayramTv').trim();
const DEFAULT_PASSWORD_HASH =
  'b7acd28f6ad3a2c4e0f8cdf0d64ca485:5cede43f686f13d11e918d188c2ffc25f00394fa457dc25fe37dfbaafa6f8f3f46e2e1dcfe38a756d5aa6769bf262df50b94cf875db49b4e767142addaa2de81';

const PASSWORD_RECORD = (() => {
  const envPlain = typeof process.env.PANEL_PASSWORD === 'string' ? process.env.PANEL_PASSWORD : '';
  if (envPlain.length > 0) {
    const salt = crypto.randomBytes(16).toString('hex');
    const digest = crypto.scryptSync(envPlain, salt, 64).toString('hex');
    return { salt, digest };
  }
  const envHash = String(process.env.PANEL_PASSWORD_HASH || DEFAULT_PASSWORD_HASH).trim();
  const [salt, digest] = envHash.split(':');
  return { salt: salt || '', digest: digest || '' };
})();

const SESSION_SECRET = process.env.PANEL_SESSION_SECRET
  ? crypto.createHash('sha256').update(String(process.env.PANEL_SESSION_SECRET)).digest()
  : crypto.randomBytes(32);

const revokedJtis = new Map();
const loginAttempts = new Map();
const geoCache = new Map();

function sha256Buffer(value) {
  return crypto.createHash('sha256').update(String(value || ''), 'utf8').digest();
}

function timingSafeTextEqual(a, b) {
  return crypto.timingSafeEqual(sha256Buffer(a), sha256Buffer(b));
}

function verifyPassword(candidate) {
  if (typeof candidate !== 'string' || !candidate.length || !PASSWORD_RECORD.salt || !PASSWORD_RECORD.digest) {
    return false;
  }
  try {
    const derived = crypto.scryptSync(candidate, PASSWORD_RECORD.salt, 64);
    const expected = Buffer.from(PASSWORD_RECORD.digest, 'hex');
    if (derived.length !== expected.length) return false;
    return crypto.timingSafeEqual(derived, expected);
  } catch {
    return false;
  }
}

function signSessionToken(username) {
  const payload = {
    u: username,
    jti: crypto.randomBytes(16).toString('hex'),
    exp: Date.now() + SESSION_TTL_MS,
  };
  const payloadB64 = Buffer.from(JSON.stringify(payload), 'utf8').toString('base64url');
  const sigB64 = crypto.createHmac('sha256', SESSION_SECRET).update(payloadB64).digest('base64url');
  return { token: `${payloadB64}.${sigB64}`, payload };
}

function verifySessionToken(token) {
  if (!token || typeof token !== 'string') return null;
  const parts = token.trim().split('.');
  if (parts.length !== 2) return null;
  const [payloadB64, sigB64] = parts;
  if (!payloadB64 || !sigB64) return null;
  try {
    const expectedSig = crypto.createHmac('sha256', SESSION_SECRET).update(payloadB64).digest();
    const providedSig = Buffer.from(sigB64, 'base64url');
    if (expectedSig.length !== providedSig.length || !crypto.timingSafeEqual(expectedSig, providedSig)) {
      return null;
    }
    const payload = JSON.parse(Buffer.from(payloadB64, 'base64url').toString('utf8'));
    if (!payload || typeof payload.u !== 'string' || typeof payload.exp !== 'number' || typeof payload.jti !== 'string') {
      return null;
    }
    if (payload.exp <= Date.now()) return null;
    if (revokedJtis.has(payload.jti)) return null;
    return payload;
  } catch {
    return null;
  }
}

function extractSessionToken(req) {
  const auth = String(req.headers.authorization || '').trim();
  if (auth.toLowerCase().startsWith('bearer ')) {
    const bearer = auth.slice(7).trim();
    if (bearer) return bearer;
  }
  return '';
}

function getAuthenticatedAdmin(req) {
  const token = extractSessionToken(req);
  return verifySessionToken(token);
}

function checkLoginRateLimit(ip) {
  const now = Date.now();
  const key = ip || 'unknown';
  const entry = loginAttempts.get(key);
  if (!entry || now - entry.windowStartMs > 10 * 60 * 1000) {
    return { allowed: true, retryAfterSec: 0 };
  }
  if (entry.failures >= 10) {
    const retryAfterSec = Math.max(1, Math.ceil((entry.windowStartMs + 10 * 60 * 1000 - now) / 1000));
    return { allowed: false, retryAfterSec };
  }
  return { allowed: true, retryAfterSec: 0 };
}

function recordLoginFailure(ip) {
  const now = Date.now();
  const key = ip || 'unknown';
  const entry = loginAttempts.get(key);
  if (!entry || now - entry.windowStartMs > 10 * 60 * 1000) {
    loginAttempts.set(key, { failures: 1, windowStartMs: now });
  } else {
    entry.failures += 1;
  }
}

function clearLoginFailures(ip) {
  loginAttempts.delete(ip || 'unknown');
}

function cleanupExpiredRevocations() {
  const now = Date.now();
  for (const [jti, exp] of revokedJtis.entries()) {
    if (exp <= now) revokedJtis.delete(jti);
  }
}

function normalizeMac(raw) {
  const hex = String(raw || '').toUpperCase().replace(/[^0-9A-F]/g, '');
  if (hex.length !== 12) return String(raw || '').trim().toUpperCase();
  return hex.match(/.{1,2}/g).join(':');
}

function normalizeId(raw) {
  return String(raw || '').trim().toUpperCase().replace(/\s+/g, '');
}

const ALLOWED_AUTH_METHODS = new Set([
  'USERNAME_PASSWORD',
  'XTREAM_SERVER',
  'M3U_PLAYLIST',
  'ACTIVATION_CODE_12',
]);

function normalizeAuthMethod(raw) {
  const upper = String(raw || 'USERNAME_PASSWORD').trim().toUpperCase();
  return ALLOWED_AUTH_METHODS.has(upper) ? upper : 'USERNAME_PASSWORD';
}

function sanitizeHttpUrl(raw) {
  const trimmed = String(raw || '').trim().slice(0, 500);
  if (!trimmed) return '';
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol === 'http:' || parsed.protocol === 'https:') {
      return trimmed;
    }
    return '';
  } catch {
    return '';
  }
}

function isValidOptionalHttpUrl(raw) {
  const trimmed = String(raw || '').trim();
  if (!trimmed) return true;
  return Boolean(sanitizeHttpUrl(trimmed));
}

function normalizeUrlForCompare(raw) {
  const clean = sanitizeHttpUrl(raw);
  if (!clean) return '';
  try {
    const parsed = new URL(clean);
    const host = parsed.hostname.toLowerCase();
    const port = parsed.port ? `:${parsed.port}` : '';
    const pathname = parsed.pathname.replace(/\/+$/, '').toLowerCase();
    return `${parsed.protocol}//${host}${port}${pathname}`;
  } catch {
    return '';
  }
}

function serverHasCredentials(srv) {
  if (!srv || typeof srv !== 'object') return false;
  const method = normalizeAuthMethod(srv.authMethod);
  if (method === 'M3U_PLAYLIST') return Boolean(String(srv.m3uUrl || '').trim());
  if (method === 'ACTIVATION_CODE_12') return Boolean(String(srv.activationCode || '').trim());
  return Boolean(
    String(srv.name || '').trim() ||
    String(srv.serverUrl || '').trim() ||
    String(srv.username || '').trim() ||
    String(srv.password || '').trim()
  );
}

function buildServerEntryFromInput(input, fallbackId = '') {
  const now = Date.now();
  const id = String(input.id || fallbackId || `srv_${now}_${crypto.randomBytes(3).toString('hex')}`).trim().slice(0, 80);
  return {
    id,
    name: String(input.name ?? input.serverName ?? '').trim().slice(0, 120),
    authMethod: normalizeAuthMethod(input.authMethod || input.method),
    serverUrl: sanitizeHttpUrl(input.serverUrl ?? input.url ?? ''),
    username: String(input.username ?? input.user ?? '').trim().slice(0, 120),
    password: String(input.password ?? input.pass ?? '').trim().slice(0, 160),
    activationCode: String(input.activationCode ?? input.code ?? '').trim().slice(0, 64),
    m3uUrl: sanitizeHttpUrl(input.m3uUrl ?? input.m3u ?? ''),
    isDefault: Boolean(input.isDefault),
    createdAtMs: Number(input.createdAtMs || now),
    updatedAtMs: now,
  };
}

function normalizeDeviceServers(device) {
  const list = Array.isArray(device.servers)
    ? device.servers
        .filter((s) => s && typeof s === 'object')
        .map((s, idx) => buildServerEntryFromInput({ ...s, createdAtMs: s.createdAtMs || device.updatedAtMs || Date.now() }, s.id || `srv_legacy_${idx}`))
        .filter(serverHasCredentials)
    : [];

  // Migrate legacy single-server flat fields into servers[] automatically
  if (list.length === 0) {
    const legacyCandidate = buildServerEntryFromInput({
      id: 'srv_primary',
      name: device.serverName || '',
      authMethod: device.authMethod || 'USERNAME_PASSWORD',
      serverUrl: device.serverUrl || '',
      username: device.username || '',
      password: device.password || '',
      activationCode: device.activationCode || '',
      m3uUrl: device.m3uUrl || '',
      isDefault: true,
      createdAtMs: device.updatedAtMs || Date.now(),
    });
    if (serverHasCredentials(legacyCandidate)) {
      list.push(legacyCandidate);
    }
  }

  // Ensure exactly one default server when servers exist
  if (list.length > 0 && !list.some((s) => s.isDefault)) {
    list[0].isDefault = true;
  } else if (list.filter((s) => s.isDefault).length > 1) {
    let kept = false;
    list.forEach((s) => {
      if (s.isDefault && !kept) {
        kept = true;
      } else {
        s.isDefault = false;
      }
    });
  }
  return list;
}

function syncLegacyFieldsFromDefaultServer(device, servers) {
  const def = servers.find((s) => s.isDefault) || servers[0] || null;
  if (!def) {
    return {
      ...device,
      servers: [],
      authMethod: device.authMethod || 'USERNAME_PASSWORD',
      serverName: '',
      serverUrl: '',
      username: '',
      password: '',
      activationCode: '',
      m3uUrl: '',
    };
  }
  return {
    ...device,
    servers,
    authMethod: def.authMethod,
    serverName: def.name,
    serverUrl: def.serverUrl,
    username: def.username,
    password: def.password,
    activationCode: def.activationCode,
    m3uUrl: def.m3uUrl,
  };
}

function doesServerMatchActive(server, device) {
  if (!device || !device.isAppSignedIn) return false;
  const activeUrlNorm = normalizeUrlForCompare(device.activeServerUrl || '');
  const activeNameNorm = String(device.activeServerName || '').trim().toLowerCase();
  const activeUserNorm = String(device.activeUsername || '').trim().toLowerCase();
  const activeAuth = normalizeAuthMethod(device.activeServerAuthMethod || '');

  const srvUrlNorm = normalizeUrlForCompare(server.serverUrl || '');
  const srvM3uNorm = normalizeUrlForCompare(server.m3uUrl || '');
  const srvNameNorm = String(server.name || '').trim().toLowerCase();
  const srvUserNorm = String(server.username || '').trim().toLowerCase();

  // Strongest match: URL + username (when both present)
  if (activeUrlNorm && srvUrlNorm && activeUrlNorm === srvUrlNorm) {
    if (!activeUserNorm || !srvUserNorm || activeUserNorm === srvUserNorm) return true;
  }
  // M3U URL match
  if (activeUrlNorm && srvM3uNorm && activeUrlNorm === srvM3uNorm) {
    return true;
  }
  // Name + username match (fallback when older app build didn't report activeServerUrl)
  if (activeNameNorm && srvNameNorm && activeNameNorm === srvNameNorm) {
    if (!activeUserNorm || !srvUserNorm || activeUserNorm === srvUserNorm) return true;
  }
  // Exact unique username match only if app signed in via username and server has no URL conflict
  if (activeUserNorm && srvUserNorm && activeUserNorm === srvUserNorm && activeAuth !== 'M3U_PLAYLIST') {
    if (!activeUrlNorm || !srvUrlNorm) return true;
  }
  return false;
}

const memoryFallbackStore = new Map();

function readJsonArray(filePath) {
  try {
    if (!fs.existsSync(filePath)) return memoryFallbackStore.get(filePath) || [];
    const raw = fs.readFileSync(filePath, 'utf8');
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return memoryFallbackStore.get(filePath) || [];
  }
}

function writeJsonArray(filePath, list) {
  memoryFallbackStore.set(filePath, list);
  try {
    fs.writeFileSync(filePath, JSON.stringify(list, null, 2), 'utf8');
  } catch (err) {
    console.error(`Failed to persist ${path.basename(filePath)}:`, err && err.message ? err.message : err);
  }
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
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 3000);
  try {
    const resp = await fetch(`https://ipwho.is/${encodeURIComponent(ip)}`, { signal: controller.signal });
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
  } finally {
    clearTimeout(timer);
  }
  return null;
}

function enrichDeviceOnlineState(device) {
  const lastSeenMs = Number(device.lastSeenMs || 0);
  const explicitOffline = Boolean(device.markedOffline);
  const isOnline = !explicitOffline && lastSeenMs > 0 && (Date.now() - lastSeenMs) <= ONLINE_WINDOW_MS;
  const rawServers = normalizeDeviceServers(device);
  let matchedServerId = null;
  const servers = rawServers.map((s) => {
    const matches = matchedServerId === null && doesServerMatchActive(s, device);
    if (matches) matchedServerId = s.id;
    return {
      ...s,
      isConnected: Boolean(isOnline && matches),
      isLastConnected: Boolean(matches),
    };
  });
  const hasReportedActive = Boolean(
    device.isAppSignedIn && (device.activeServerName || device.activeServerUrl || device.activeUsername)
  );
  const subscriberName = String(device.subscriberName || '').trim();
  const base = syncLegacyFieldsFromDefaultServer(device, servers);
  return {
    ...base,
    subscriberName,
    activated: device.activated !== undefined ? Boolean(device.activated) : true,
    allowManualUserPass: device.allowManualUserPass !== undefined ? Boolean(device.allowManualUserPass) : true,
    isOnline,
    connectedServerId: matchedServerId,
    connectedOutsideList: Boolean(hasReportedActive && matchedServerId === null),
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

function sendJson(res, status, payload, extraHeaders = {}, allowPublicCors = false) {
  const body = JSON.stringify(payload);
  const headers = {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'X-Content-Type-Options': 'nosniff',
    'X-Frame-Options': 'DENY',
    'Referrer-Policy': 'same-origin',
    'Cache-Control': 'no-store',
    ...extraHeaders,
  };
  if (allowPublicCors) {
    headers['Access-Control-Allow-Origin'] = '*';
    headers['Access-Control-Allow-Methods'] = 'GET, POST, OPTIONS';
    headers['Access-Control-Allow-Headers'] = 'Content-Type, Accept';
  }
  res.writeHead(status, headers);
  res.end(body);
}

function sendPublicJson(res, status, payload, extraHeaders = {}) {
  return sendJson(res, status, payload, extraHeaders, true);
}

function requireAdminAuth(req, res) {
  const session = getAuthenticatedAdmin(req);
  if (!session) {
    sendJson(res, 401, { error: 'Unauthorized' });
    return null;
  }
  return session;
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
  try {
  const parsedUrl = url.parse(req.url || '/', true);
  const pathname = parsedUrl.pathname || '/';
  const query = parsedUrl.query || {};

  if (req.method === 'OPTIONS') {
    const publicDevicePaths = ['/api/health', '/api/device', '/api/heartbeat', '/api/offline'];
    if (publicDevicePaths.includes(pathname)) {
      res.writeHead(204, {
        'Access-Control-Allow-Origin': '*',
        'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
        'Access-Control-Allow-Headers': 'Content-Type, Accept',
      });
    } else {
      res.writeHead(204, {
        'X-Content-Type-Options': 'nosniff',
        'X-Frame-Options': 'DENY',
      });
    }
    res.end();
    return;
  }

  if ((req.method === 'GET' || req.method === 'HEAD') && pathname === '/api/health') {
    if (req.method === 'HEAD') {
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'X-Content-Type-Options': 'nosniff',
        'Cache-Control': 'no-store',
      });
      res.end();
      return;
    }
    const devices = readDevices().map(enrichDeviceOnlineState);
    return sendPublicJson(res, 200, {
      ok: true,
      authRequired: true,
      count: devices.length,
      onlineCount: devices.filter((d) => d.isOnline).length,
      messagesCount: readMessages().length,
    });
  }

  if (req.method === 'GET' && pathname === '/api/admin/session') {
    const session = getAuthenticatedAdmin(req);
    if (!session) {
      return sendJson(res, 401, { authenticated: false });
    }
    return sendJson(res, 200, {
      authenticated: true,
      username: session.u,
      expiresAtMs: session.exp,
    });
  }

  if (req.method === 'POST' && pathname === '/api/admin/login') {
    const ip = getClientIp(req);
    const rate = checkLoginRateLimit(ip);
    if (!rate.allowed) {
      return sendJson(
        res,
        429,
        { error: 'Too many failed login attempts. Please wait and try again.', retryAfterSec: rate.retryAfterSec },
        { 'Retry-After': String(rate.retryAfterSec) },
      );
    }
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const username = String(body.username || '').trim();
      const password = typeof body.password === 'string' ? body.password : '';
      const validUser = username.length > 0 && timingSafeTextEqual(username, ADMIN_USERNAME);
      const validPass = verifyPassword(password);
      if (!validUser || !validPass) {
        recordLoginFailure(ip);
        return sendJson(res, 401, { error: 'Invalid username or password' });
      }
      clearLoginFailures(ip);
      const { token, payload } = signSessionToken(ADMIN_USERNAME);
      return sendJson(
        res,
        200,
        {
          ok: true,
          username: ADMIN_USERNAME,
          token,
          expiresAtMs: payload.exp,
        },
      );
    } catch {
      return sendJson(res, 400, { error: 'Invalid JSON' });
    }
  }

  if (req.method === 'POST' && pathname === '/api/admin/logout') {
    cleanupExpiredRevocations();
    const session = getAuthenticatedAdmin(req);
    if (session?.jti) {
      revokedJtis.set(session.jti, session.exp);
    }
    return sendJson(res, 200, { ok: true });
  }

  if (req.method === 'GET' && pathname === '/api/devices') {
    if (!requireAdminAuth(req, res)) return;
    const enriched = readDevices().map(enrichDeviceOnlineState);
    return sendJson(res, 200, enriched);
  }

  if (req.method === 'GET' && pathname === '/api/device') {
    const mac = normalizeMac(query.mac || '');
    const reqId = normalizeId(query.id || query.key || query.deviceId || '');
    if (!mac || !reqId) {
      return sendPublicJson(res, 400, { error: 'mac and id/key are required' });
    }
    const devices = readDevices();
    const match = devices.find((d) => {
      const dMac = normalizeMac(d.macAddress || d.mac);
      const dKey = normalizeId(d.activationKey || d.key || d.deviceId || d.id);
      return dMac === mac && dKey === reqId;
    });
    const adminMessages = filterMessagesForDevice(readMessages(), mac, reqId);
    if (!match) {
      return sendPublicJson(res, 404, { error: 'not_found', adminMessages });
    }
    return sendPublicJson(res, 200, {
      ...enrichDeviceOnlineState(match),
      device: enrichDeviceOnlineState(match),
      adminMessages,
    });
  }

  if (req.method === 'POST' && pathname === '/api/devices') {
    if (!requireAdminAuth(req, res)) return;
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

      if (!isValidOptionalHttpUrl(body.serverUrl) || !isValidOptionalHttpUrl(body.m3uUrl)) {
        return sendJson(res, 400, { error: 'Server URL and M3U URL must start with http:// or https://' });
      }

      const prevServers = normalizeDeviceServers(prev);
      let nextServers = Array.isArray(body.servers)
        ? body.servers
            .filter((s) => s && typeof s === 'object')
            .map((s) => buildServerEntryFromInput(s))
            .filter(serverHasCredentials)
        : [...prevServers];

      const incomingServer = buildServerEntryFromInput({
        id: body.serverId || '',
        name: body.serverName ?? '',
        authMethod: body.authMethod || 'USERNAME_PASSWORD',
        serverUrl: body.serverUrl ?? '',
        username: body.username ?? '',
        password: body.password ?? '',
        activationCode: body.activationCode ?? '',
        m3uUrl: body.m3uUrl ?? '',
        isDefault: true,
      });

      if (serverHasCredentials(incomingServer)) {
        const existingIdx = nextServers.findIndex((s) => {
          if (body.serverId && s.id === body.serverId) return true;
          const sameUrl = normalizeUrlForCompare(s.serverUrl) && normalizeUrlForCompare(s.serverUrl) === normalizeUrlForCompare(incomingServer.serverUrl);
          const sameUser = s.username && incomingServer.username && s.username.toLowerCase() === incomingServer.username.toLowerCase();
          const sameName = s.name && incomingServer.name && s.name.toLowerCase() === incomingServer.name.toLowerCase();
          if (sameUrl && sameUser) return true;
          if (!body.appendServer && sameName && !sameUrl && !s.serverUrl) return true;
          return false;
        });

        if (existingIdx >= 0 && !body.appendServer) {
          nextServers = nextServers.map((s, idx) =>
            idx === existingIdx
              ? { ...incomingServer, id: s.id, createdAtMs: s.createdAtMs, isDefault: true }
              : { ...s, isDefault: false }
          );
        } else {
          // Always preserve existing servers when adding a new server!
          nextServers = nextServers.map((s) => ({ ...s, isDefault: false }));
          nextServers.push({
            ...incomingServer,
            id: body.serverId || `srv_${Date.now()}_${crypto.randomBytes(3).toString('hex')}`,
            isDefault: true,
          });
        }
      }

      const baseEntry = {
        ...prev,
        id: `${mac}_${deviceKey}`,
        macAddress: mac,
        deviceId: deviceKey,
        activationKey: deviceKey,
        subscriberName: String(body.subscriberName !== undefined ? body.subscriberName : (prev.subscriberName || '')).trim().slice(0, 120),
        activated: body.activated !== undefined ? Boolean(body.activated) : (prev.activated !== undefined ? Boolean(prev.activated) : true),
        allowManualUserPass: body.allowManualUserPass !== undefined ? Boolean(body.allowManualUserPass) : (prev.allowManualUserPass !== undefined ? Boolean(prev.allowManualUserPass) : true),
        notes: String(body.notes ?? prev.notes ?? '').trim().slice(0, 300),
        updatedAtMs: Date.now(),
      };
      const entry = syncLegacyFieldsFromDefaultServer(baseEntry, normalizeDeviceServers({ ...baseEntry, servers: nextServers }));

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

  if (req.method === 'POST' && pathname === '/api/devices/label') {
    if (!requireAdminAuth(req, res)) return;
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
      devices[idx] = {
        ...devices[idx],
        subscriberName: String(body.subscriberName ?? '').trim().slice(0, 120),
        notes: body.notes !== undefined ? String(body.notes || '').trim().slice(0, 300) : (devices[idx].notes || ''),
        updatedAtMs: Date.now(),
      };
      writeDevices(devices);
      return sendJson(res, 200, { status: 'updated', device: enrichDeviceOnlineState(devices[idx]) });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'POST' && pathname === '/api/devices/servers') {
    if (!requireAdminAuth(req, res)) return;
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const mac = normalizeMac(body.macAddress || body.mac);
      const deviceKey = normalizeId(body.activationKey || body.deviceId || body.id || body.key);
      if (!/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(mac) || deviceKey.length < 4) {
        return sendJson(res, 400, { error: 'Valid MAC address and Device ID are required' });
      }
      const srvInput = body.server && typeof body.server === 'object' ? body.server : body;
      if (!isValidOptionalHttpUrl(srvInput.serverUrl ?? srvInput.url) || !isValidOptionalHttpUrl(srvInput.m3uUrl ?? srvInput.m3u)) {
        return sendJson(res, 400, { error: 'Server URL and M3U URL must start with http:// or https://' });
      }
      const makeDefault = body.makeDefault !== undefined ? Boolean(body.makeDefault) : Boolean(srvInput.isDefault);
      const candidate = buildServerEntryFromInput({
        ...srvInput,
        id: srvInput.serverId || srvInput.id || '',
        isDefault: makeDefault,
      });
      if (!serverHasCredentials(candidate)) {
        return sendJson(res, 400, { error: 'Server name, URL, username, code, or M3U URL is required' });
      }

      const devices = readDevices();
      const idx = devices.findIndex((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return dMac === mac && dKey === deviceKey;
      });
      if (idx === -1) {
        return sendJson(res, 404, { error: 'Device not found' });
      }

      const currentServers = normalizeDeviceServers(devices[idx]);
      const targetId = String(srvInput.serverId || body.serverId || (body.server && body.server.id) || '').trim();
      const editIdx = targetId ? currentServers.findIndex((s) => s.id === targetId) : -1;

      let nextServers;
      if (editIdx >= 0) {
        const updatedSrv = {
          ...candidate,
          id: currentServers[editIdx].id,
          createdAtMs: currentServers[editIdx].createdAtMs,
          isDefault: makeDefault ? true : currentServers[editIdx].isDefault,
          updatedAtMs: Date.now(),
        };
        nextServers = currentServers.map((s, i) => {
          if (i === editIdx) return updatedSrv;
          return makeDefault ? { ...s, isDefault: false } : s;
        });
      } else {
        const shouldBeDefault = makeDefault || currentServers.length === 0;
        const createdSrv = {
          ...candidate,
          id: `srv_${Date.now()}_${crypto.randomBytes(3).toString('hex')}`,
          isDefault: shouldBeDefault,
          createdAtMs: Date.now(),
          updatedAtMs: Date.now(),
        };
        nextServers = shouldBeDefault
          ? [...currentServers.map((s) => ({ ...s, isDefault: false })), createdSrv]
          : [...currentServers, createdSrv];
      }

      const synced = syncLegacyFieldsFromDefaultServer(
        {
          ...devices[idx],
          updatedAtMs: Date.now(),
        },
        normalizeDeviceServers({ ...devices[idx], servers: nextServers })
      );
      devices[idx] = synced;
      writeDevices(devices);
      return sendJson(res, 200, { status: 'saved', device: enrichDeviceOnlineState(synced) });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'POST' && pathname === '/api/devices/servers/default') {
    if (!requireAdminAuth(req, res)) return;
    try {
      const raw = await readBody(req);
      const body = JSON.parse(raw || '{}');
      const mac = normalizeMac(body.macAddress || body.mac);
      const deviceKey = normalizeId(body.activationKey || body.deviceId || body.id || body.key);
      const serverId = String(body.serverId || '').trim();
      if (!serverId) return sendJson(res, 400, { error: 'serverId is required' });

      const devices = readDevices();
      const idx = devices.findIndex((d) => {
        const dMac = normalizeMac(d.macAddress || d.mac);
        const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
        return dMac === mac && dKey === deviceKey;
      });
      if (idx === -1) return sendJson(res, 404, { error: 'Device not found' });

      const currentServers = normalizeDeviceServers(devices[idx]);
      if (!currentServers.some((s) => s.id === serverId)) {
        return sendJson(res, 404, { error: 'Server not found on this device' });
      }
      const nextServers = currentServers.map((s) => ({ ...s, isDefault: s.id === serverId }));
      const synced = syncLegacyFieldsFromDefaultServer({ ...devices[idx], updatedAtMs: Date.now() }, nextServers);
      devices[idx] = synced;
      writeDevices(devices);
      return sendJson(res, 200, { status: 'updated', device: enrichDeviceOnlineState(synced) });
    } catch (err) {
      return sendJson(res, 400, { error: err.message || 'Invalid JSON' });
    }
  }

  if (req.method === 'DELETE' && pathname === '/api/devices/servers') {
    if (!requireAdminAuth(req, res)) return;
    const mac = normalizeMac(query.mac || '');
    const reqId = normalizeId(query.id || query.key || '');
    const serverId = String(query.serverId || '').trim();
    if (!mac || !reqId || !serverId) {
      return sendJson(res, 400, { error: 'mac, id, and serverId are required' });
    }
    const devices = readDevices();
    const idx = devices.findIndex((d) => {
      const dMac = normalizeMac(d.macAddress || d.mac);
      const dKey = normalizeId(d.activationKey || d.deviceId || d.key);
      return dMac === mac && dKey === reqId;
    });
    if (idx === -1) return sendJson(res, 404, { error: 'Device not found' });

    const remaining = normalizeDeviceServers(devices[idx]).filter((s) => s.id !== serverId);
    const synced = syncLegacyFieldsFromDefaultServer(
      { ...devices[idx], updatedAtMs: Date.now() },
      normalizeDeviceServers({ ...devices[idx], servers: remaining })
    );
    devices[idx] = synced;
    writeDevices(devices);
    return sendJson(res, 200, { status: 'deleted', device: enrichDeviceOnlineState(synced) });
  }

  if (req.method === 'POST' && pathname === '/api/devices/toggle-activation') {
    if (!requireAdminAuth(req, res)) return;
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
        return sendPublicJson(res, 400, { error: 'Valid MAC address and Device ID are required' });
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
        subscriberName: '',
        activated: false,
        allowManualUserPass: true,
        authMethod: 'USERNAME_PASSWORD',
        serverName: '',
        serverUrl: '',
        username: '',
        password: '',
        activationCode: '',
        m3uUrl: '',
        servers: [],
        notes: '',
        updatedAtMs: Date.now(),
      };

      const updated = {
        ...prev,
        subscriberName: String(prev.subscriberName || '').trim(),
        servers: normalizeDeviceServers(prev),
        lastSeenMs: Date.now(),
        markedOffline: false,
        deviceName: String(body.deviceName || prev.deviceName || '').trim().slice(0, 120),
        deviceType: String(body.deviceType || prev.deviceType || '').trim().slice(0, 60),
        appVersion: String(body.appVersion || prev.appVersion || '').trim().slice(0, 40),
        networkType: String(body.networkType || prev.networkType || '').trim().slice(0, 40),
        isAppSignedIn: Boolean(body.isAppSignedIn),
        activeServerName: String(body.activeServerName || '').trim().slice(0, 120),
        activeServerUrl: sanitizeHttpUrl(body.activeServerUrl || ''),
        activeServerAuthMethod: body.activeServerAuthMethod ? normalizeAuthMethod(body.activeServerAuthMethod) : String(prev.activeServerAuthMethod || ''),
        activeUsername: String(body.activeUsername || '').trim().slice(0, 120),
        ipAddress: effectiveIp || prev.ipAddress || '',
        country: country || prev.country || '',
        countryCode: countryCode || prev.countryCode || '',
        city: city || prev.city || '',
        isp: isp || prev.isp || '',
        timezone: timezone || prev.timezone || '',
        localeCountry: String(body.localeCountry || prev.localeCountry || '').trim().slice(0, 80),
      };

      if (existingIdx >= 0) {
        devices[existingIdx] = updated;
      } else {
        devices.unshift(updated);
      }
      writeDevices(devices);

      const adminMessages = filterMessagesForDevice(readMessages(), mac, deviceKey);
      return sendPublicJson(res, 200, {
        ok: true,
        registered: existingIdx >= 0,
        device: enrichDeviceOnlineState(updated),
        adminMessages,
      });
    } catch (err) {
      return sendPublicJson(res, 400, { error: err.message || 'Invalid JSON' });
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
      return sendPublicJson(res, 200, { ok: true });
    } catch {
      return sendPublicJson(res, 400, { error: 'Invalid JSON' });
    }
  }

  if (req.method === 'DELETE' && pathname === '/api/devices') {
    if (!requireAdminAuth(req, res)) return;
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
    if (!requireAdminAuth(req, res)) return;
    return sendJson(res, 200, readMessages());
  }

  if (req.method === 'POST' && pathname === '/api/messages') {
    if (!requireAdminAuth(req, res)) return;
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
    if (!requireAdminAuth(req, res)) return;
    const id = String(query.id || '').trim();
    const updated = id ? readMessages().filter((m) => m.id !== id) : [];
    writeMessages(updated);
    return sendJson(res, 200, { status: 'deleted', remaining: updated.length });
  }

  if ((req.method === 'GET' || req.method === 'HEAD') && (pathname === '/' || pathname === '/index.html' || pathname === '/panel')) {
    try {
      const html = fs.readFileSync(HTML_FILE, 'utf8');
      res.writeHead(200, {
        'Content-Type': 'text/html; charset=utf-8',
        'Content-Length': Buffer.byteLength(html),
        'X-Content-Type-Options': 'nosniff',
        'X-Frame-Options': 'DENY',
        'Referrer-Policy': 'same-origin',
        'Cache-Control': 'no-store',
      });
      res.end(req.method === 'HEAD' ? undefined : html);
      return;
    } catch {
      res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Unable to load index.html');
      return;
    }
  }

  sendJson(res, 404, { error: 'Endpoint not found' });
  } catch (err) {
    console.error('Unhandled request error:', err && err.message ? err.message : err);
    if (!res.headersSent) {
      sendJson(res, 500, { error: 'Internal server error' });
    } else {
      res.end();
    }
  }
});

process.on('unhandledRejection', (err) => {
  console.error('Unhandled rejection:', err && err.message ? err.message : err);
});
process.on('uncaughtException', (err) => {
  console.error('Uncaught exception:', err && err.message ? err.message : err);
});

server.listen(PORT, HOST, () => {
  console.log(`Plexo External Control Panel running on http://${HOST}:${PORT}`);
});
