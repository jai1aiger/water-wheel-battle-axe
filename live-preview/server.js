import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  PARAM_TARGET_FILE,
  applyParamToSourceText,
  parseJavaParamsFromTexts,
} from './public/shared-params.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const MOD_ROOT = path.resolve(__dirname, '..');
const ASSETS_DIR = path.join(MOD_ROOT, 'src', 'main', 'resources', 'assets', 'water_wheel_axe');
const JAVA_DIR = path.join(MOD_ROOT, 'src', 'main', 'java', 'com', 'pedin', 'waterwheelaxe');
const PUBLIC_DIR = path.join(__dirname, 'public');
const THREE_DIR = path.join(__dirname, 'node_modules', 'three');

const PORT = Number(process.env.PORT || 4174);

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
};

export const EDITABLE_FILES = {
  'LivingEntityRendererMixin.java': {
    path: path.join(JAVA_DIR, 'mixin', 'LivingEntityRendererMixin.java'),
    kind: 'java',
  },
  'ThrownWaterAxeRenderer.java': {
    path: path.join(JAVA_DIR, 'client', 'ThrownWaterAxeRenderer.java'),
    kind: 'java',
  },
  'AvatarRendererMixin.java': {
    path: path.join(JAVA_DIR, 'mixin', 'AvatarRendererMixin.java'),
    kind: 'java',
  },
  'HumanoidModelMixin.java': {
    path: path.join(JAVA_DIR, 'mixin', 'HumanoidModelMixin.java'),
    kind: 'java',
  },
  'ItemInHandRendererMixin.java': {
    path: path.join(JAVA_DIR, 'mixin', 'ItemInHandRendererMixin.java'),
    kind: 'java',
  },
  'WaterWheelStateManager.java': {
    path: path.join(JAVA_DIR, 'ability', 'WaterWheelStateManager.java'),
    kind: 'java',
  },
  'ThrownWaterAxeEntity.java': {
    path: path.join(JAVA_DIR, 'entity', 'ThrownWaterAxeEntity.java'),
    kind: 'java',
  },
  'water_wheel_axe.json': {
    path: path.join(ASSETS_DIR, 'models', 'item', 'water_wheel_axe.json'),
    kind: 'model',
  },
  'water_wheel_axe_thrown.json': {
    path: path.join(ASSETS_DIR, 'models', 'item', 'water_wheel_axe_thrown.json'),
    kind: 'model',
  },
  'water_wheel_ring.json': {
    path: path.join(ASSETS_DIR, 'models', 'item', 'water_wheel_ring.json'),
    kind: 'model',
  },
};

const sseClients = new Set();
const recentSelfWrites = new Map();

function markSelfWrite(filePath) {
  recentSelfWrites.set(path.normalize(filePath).toLowerCase(), Date.now() + 350);
}

function isSelfWrite(filePath) {
  const key = path.normalize(filePath).toLowerCase();
  return Date.now() <= (recentSelfWrites.get(key) || 0);
}

export function parseLiveJavaParams() {
  const warnings = [];
  const readSafe = (relPath) => {
    try {
      return fs.readFileSync(path.join(JAVA_DIR, relPath), 'utf8');
    } catch (err) {
      warnings.push(`Could not read ${relPath}: ${err.message}`);
      return '';
    }
  };

  return parseJavaParamsFromTexts({
    livingMixin: readSafe(path.join('mixin', 'LivingEntityRendererMixin.java')),
    avatarMixin: readSafe(path.join('mixin', 'AvatarRendererMixin.java')),
    handMixin: readSafe(path.join('mixin', 'ItemInHandRendererMixin.java')),
    thrownRenderer: readSafe(path.join('client', 'ThrownWaterAxeRenderer.java')),
    thrownEntity: readSafe(path.join('entity', 'ThrownWaterAxeEntity.java')),
    stateManager: readSafe(path.join('ability', 'WaterWheelStateManager.java')),
    warnings,
  });
}

export function applyLiveParamUpdate(key, value) {
  const fileId = PARAM_TARGET_FILE[key];
  if (!fileId || !EDITABLE_FILES[fileId]) {
    throw new Error(`Unknown param key: ${key}`);
  }
  const filePath = EDITABLE_FILES[fileId].path;
  const original = fs.readFileSync(filePath, 'utf8');
  const updated = applyParamToSourceText(original, key, value);
  if (!updated || updated === original) {
    return { changed: false, file: fileId };
  }
  markSelfWrite(filePath);
  fs.writeFileSync(filePath, updated, 'utf8');
  return { changed: true, file: fileId };
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let size = 0;
    req.on('data', (c) => {
      size += c.length;
      if (size > 8 * 1024 * 1024) {
        reject(new Error('Body too large'));
        req.destroy();
        return;
      }
      chunks.push(c);
    });
    req.on('end', () => {
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf8')));
      } catch (e) {
        reject(e);
      }
    });
    req.on('error', reject);
  });
}

function sendJson(res, status, data) {
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
  });
  res.end(JSON.stringify(data));
}

function serveFile(res, filePath) {
  if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
    res.writeHead(404);
    res.end('Not found');
    return;
  }
  const ext = path.extname(filePath).toLowerCase();
  res.writeHead(200, {
    'Content-Type': MIME_TYPES[ext] || 'application/octet-stream',
    'Cache-Control': 'no-store',
  });
  fs.createReadStream(filePath).pipe(res);
}

const pendingTimers = new Map();
function broadcastChange(kind, filename, source = 'external') {
  const payload = JSON.stringify({
    kind,
    file: filename.replace(/\\/g, '/'),
    source,
    time: Date.now(),
  });
  for (const client of sseClients) {
    client.write(`event: change\ndata: ${payload}\n\n`);
  }
}

export function startServer() {
  const server = http.createServer(async (req, res) => {
    const url = new URL(req.url || '/', `http://127.0.0.1:${PORT}`);
    const pathname = decodeURIComponent(url.pathname);

    if (pathname === '/api/mode') {
      sendJson(res, 200, { mode: 'local-2way' });
      return;
    }

    if (pathname === '/api/events') {
      res.writeHead(200, {
        'Content-Type': 'text/event-stream; charset=utf-8',
        'Cache-Control': 'no-cache, no-transform',
        Connection: 'keep-alive',
      });
      res.write(`event: connected\ndata: ${JSON.stringify({ ok: true, time: Date.now() })}\n\n`);
      sseClients.add(res);
      req.on('close', () => sseClients.delete(res));
      return;
    }

    if ((pathname === '/api/live-params' || pathname === '/api/live-params.json') && req.method === 'GET') {
      sendJson(res, 200, parseLiveJavaParams());
      return;
    }

    if (pathname === '/api/update-param' && req.method === 'POST') {
      try {
        const body = await readJsonBody(req);
        const result = applyLiveParamUpdate(body.key, body.value);
        sendJson(res, 200, { ok: true, ...result, params: parseLiveJavaParams() });
      } catch (err) {
        sendJson(res, 400, { ok: false, error: err.message });
      }
      return;
    }

    if (pathname === '/api/source') {
      const fileId = url.searchParams.get('file') || '';
      const entry = EDITABLE_FILES[fileId];
      if (!entry) {
        sendJson(res, 404, { ok: false, error: 'Unknown editable file' });
        return;
      }
      if (req.method === 'GET') {
        const content = fs.readFileSync(entry.path, 'utf8');
        sendJson(res, 200, { ok: true, file: fileId, kind: entry.kind, content });
        return;
      }
      if (req.method === 'PUT') {
        try {
          const body = await readJsonBody(req);
          if (typeof body.content !== 'string') {
            sendJson(res, 400, { ok: false, error: 'Missing content string' });
            return;
          }
          if (entry.kind === 'model') {
            JSON.parse(body.content);
          }
          markSelfWrite(entry.path);
          fs.writeFileSync(entry.path, body.content, 'utf8');
          broadcastChange(entry.kind, fileId, 'ui');
          sendJson(res, 200, { ok: true, file: fileId, params: parseLiveJavaParams() });
        } catch (err) {
          sendJson(res, 400, { ok: false, error: err.message });
        }
        return;
      }
    }

    if (pathname.startsWith('/api/model/')) {
      const rawName = path.basename(pathname.slice('/api/model/'.length), '.json');
      const allowed = new Set(['water_wheel_axe', 'water_wheel_axe_thrown', 'water_wheel_ring']);
      if (!allowed.has(rawName)) {
        sendJson(res, 404, { error: 'Unknown model' });
        return;
      }
      serveFile(res, path.join(ASSETS_DIR, 'models', 'item', `${rawName}.json`));
      return;
    }

    if (pathname.startsWith('/api/texture/')) {
      const fileName = path.basename(pathname.slice('/api/texture/'.length));
      serveFile(res, path.join(ASSETS_DIR, 'textures', 'item', fileName));
      return;
    }

    if (pathname.startsWith('/api/mcmeta/')) {
      const rawName = path.basename(pathname.slice('/api/mcmeta/'.length));
      const metaFile = rawName.endsWith('.mcmeta') ? rawName : `${rawName}.mcmeta`;
      const metaPath = path.join(ASSETS_DIR, 'textures', 'item', metaFile);
      if (fs.existsSync(metaPath)) serveFile(res, metaPath);
      else sendJson(res, 200, null);
      return;
    }

    if (pathname.startsWith('/vendor/three/')) {
      const rel = pathname.slice('/vendor/three/'.length);
      const resolved = path.resolve(THREE_DIR, rel);
      if (!resolved.startsWith(THREE_DIR)) {
        res.writeHead(403);
        res.end('Forbidden');
        return;
      }
      serveFile(res, resolved);
      return;
    }

    if (pathname === '/' || pathname === '/index.html') {
      serveFile(res, path.join(PUBLIC_DIR, 'index.html'));
      return;
    }

    const staticPath = path.resolve(PUBLIC_DIR, pathname.replace(/^\/+/, ''));
    if (!staticPath.startsWith(PUBLIC_DIR)) {
      res.writeHead(403);
      res.end('Forbidden');
      return;
    }
    serveFile(res, staticPath);
  });

  function setupWatcher(dirPath, kindResolver) {
    if (!fs.existsSync(dirPath)) return;
    fs.watch(dirPath, { recursive: true }, (_eventType, filename) => {
      if (!filename) return;
      const fullPath = path.join(dirPath, filename);
      const key = `${dirPath}:${filename}`;
      clearTimeout(pendingTimers.get(key));
      pendingTimers.set(
        key,
        setTimeout(() => {
          pendingTimers.delete(key);
          const source = isSelfWrite(fullPath) ? 'ui' : 'external';
          broadcastChange(kindResolver(filename), filename, source);
        }, 45)
      );
    });
  }

  setupWatcher(ASSETS_DIR, (f) => {
    if (f.endsWith('.png') || f.endsWith('.mcmeta')) return 'texture';
    if (f.endsWith('.json')) return 'model';
    return 'asset';
  });
  setupWatcher(JAVA_DIR, () => 'java');

  server.listen(PORT, '127.0.0.1', () => {
    console.log(`[WaterWheelAxeLivePreview] Running at http://127.0.0.1:${PORT}`);
    console.log(`[WaterWheelAxeLivePreview] Watching assets: ${ASSETS_DIR}`);
    console.log(`[WaterWheelAxeLivePreview] Watching java:   ${JAVA_DIR}`);
  });
  return server;
}

if (process.argv[1] && path.resolve(process.argv[1]) === __filename) {
  startServer();
}
