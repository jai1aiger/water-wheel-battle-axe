import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import {
  PARAM_TARGET_FILE,
  applyParamToSourceText,
  parseJavaParamsFromTexts,
} from './shared-params.js';

const appShell = document.getElementById('app-shell');
const canvasHost = document.getElementById('canvas-host');
const modeButtons = document.getElementById('mode-buttons');
const btnPlay = document.getElementById('btn-play');
const btnResetCam = document.getElementById('btn-reset-cam');
const btnGrid = document.getElementById('btn-grid');
const btnToggleEditor = document.getElementById('btn-toggle-editor');
const speedSlider = document.getElementById('speed-slider');
const speedVal = document.getElementById('speed-val');
const paramControlsEl = document.getElementById('param-controls');
const chkWriteJava = document.getElementById('chk-write-java');
const writeToggleLabel = document.getElementById('write-toggle-label');
const sandboxNote = document.getElementById('sandbox-note');
const editorTitle = document.getElementById('editor-title');
const fileSelect = document.getElementById('file-select');
const btnResetFile = document.getElementById('btn-reset-file');
const btnDownloadFile = document.getElementById('btn-download-file');
const codeEditor = document.getElementById('code-editor');
const editorStatus = document.getElementById('editor-status');
const editorLines = document.getElementById('editor-lines');
const toastEl = document.getElementById('toast');
const connBadge = document.getElementById('conn-badge');
const connText = document.getElementById('conn-text');
const lastEventTime = document.getElementById('last-event-time');

const renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: 'high-performance' });
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
canvasHost.appendChild(renderer.domElement);

const scene = new THREE.Scene();
scene.background = new THREE.Color(0x081019);

const camera = new THREE.PerspectiveCamera(48, 1, 0.02, 160);
camera.position.set(1.65, 1.35, 2.25);

const controls = new OrbitControls(camera, renderer.domElement);
controls.enableDamping = true;
controls.dampingFactor = 0.08;
controls.target.set(0, 0.55, 0);

function resizeViewport() {
  const w = Math.max(100, canvasHost.clientWidth);
  const h = Math.max(100, canvasHost.clientHeight);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
  renderer.setSize(w, h);
}

scene.add(new THREE.AmbientLight(0xdceeff, 1.2));
const keyLight = new THREE.DirectionalLight(0xffffff, 2.25);
keyLight.position.set(4.0, 6.0, 4.5);
scene.add(keyLight);
const rimLight = new THREE.DirectionalLight(0x38bdf8, 1.35);
rimLight.position.set(-4.5, 3.0, -3.5);
scene.add(rimLight);
const fillLight = new THREE.DirectionalLight(0xa5f3fc, 0.6);
fillLight.position.set(0, -3, 2.5);
scene.add(fillLight);

const gridHelper = new THREE.GridHelper(16, 32, 0x25537a, 0x132236);
scene.add(gridHelper);
const axesHelper = new THREE.AxesHelper(0.75);
axesHelper.position.set(-2.6, 0.01, -2.6);
scene.add(axesHelper);

let isSandboxMode = true;
let currentMode = 'axe';
let isPlaying = true;
let simSpeed = 1.0;
let simTimeSec = 0;
let showGrid = true;
let toastTimer = null;

const modelCache = new Map();
const originalModelCache = new Map();
const sandboxSources = new Map();
const originalSources = new Map();
const texRegistry = new Map();
let liveParams = null;
let editorDirty = false;
let editorSaveTimer = null;
const paramWriteTimers = new Map();

const TEXTURE_FILE_MAP = {
  '0': 'berserkers_greataxe_blue.png',
  '1': 'water_wheel.png',
  '2': 'water_wheel_spray.png',
  '3': 'water_wheel_rim.png',
};

const stageRoot = new THREE.Group();
scene.add(stageRoot);

const MAX_PARTICLES = 180;
const particlePositions = new Float32Array(MAX_PARTICLES * 3);
const particleColors = new Float32Array(MAX_PARTICLES * 3);
const particleGeom = new THREE.BufferGeometry();
particleGeom.setAttribute('position', new THREE.BufferAttribute(particlePositions, 3));
particleGeom.setAttribute('color', new THREE.BufferAttribute(particleColors, 3));
const particleMat = new THREE.PointsMaterial({
  size: 0.095,
  vertexColors: true,
  transparent: true,
  opacity: 0.88,
  depthWrite: false,
});
const particlePoints = new THREE.Points(particleGeom, particleMat);
particlePoints.frustumCulled = false;

const PARAM_SCHEMA = [
  { group: 'Water Wheel Aura', items: [
    { key: 'wheelAura.spinSpeed', label: 'Wheel Spin Rate', type: 'range', min: 0, max: 45, step: 0.5 },
    { key: 'wheelAura.scale', label: 'Wheel Scale', type: 'range', min: 1.0, max: 8.0, step: 0.02 },
    { key: 'wheelAura.heightY', label: 'Wheel Height Y', type: 'range', min: 0.0, max: 2.0, step: 0.02 },
    { key: 'wheelAura.auraRadius', label: 'Aura Radius (blk)', type: 'range', min: 1.5, max: 8.0, step: 0.1 },
    { key: 'wheelAura.auraDamage', label: 'Aura Damage', type: 'range', min: 0.5, max: 20, step: 0.5 },
  ]},
  { group: 'Charging Two-Handed', items: [
    { key: 'chargingPose.axeY', label: 'Centered Axe Y', type: 'range', min: 0.2, max: 1.6, step: 0.02 },
    { key: 'chargingPose.axeZ', label: 'Centered Axe Z', type: 'range', min: 0.1, max: 1.0, step: 0.02 },
    { key: 'chargingPose.axeTiltX', label: 'Axe Tilt X (deg)', type: 'range', min: -45, max: 75, step: 1 },
    { key: 'chargingPose.axeScale', label: 'Charging Axe Scale', type: 'range', min: 0.5, max: 2.2, step: 0.02 },
  ]},
  { group: 'Ground-Chop Slam', items: [
    { key: 'groundChop.axeScale', label: 'Slam Axe Scale', type: 'range', min: 0.5, max: 2.5, step: 0.02 },
    { key: 'groundChop.axeYawY', label: 'Slam Axe Yaw Y', type: 'range', min: 0, max: 180, step: 1 },
    { key: 'groundChop.slamRadius', label: 'Shockwave Radius', type: 'range', min: 3, max: 18, step: 0.5 },
    { key: 'groundChop.slamDamage', label: 'Slam Damage', type: 'range', min: 2, max: 40, step: 0.5 },
    { key: 'groundChop.cooldownTicks', label: 'Cooldown (ticks)', type: 'range', min: 20, max: 200, step: 5 },
    { key: 'groundChop.earthDustColor', label: 'Earth Dust Color', type: 'color' },
    { key: 'groundChop.stoneDustColor', label: 'Stone Dust Color', type: 'color' },
  ]},
  { group: 'Thrown Water Wheel', items: [
    { key: 'thrownAxe.spinSpeed', label: 'Throw Spin Rate', type: 'range', min: 0, max: 80, step: 1 },
    { key: 'thrownAxe.scale', label: 'Thrown Scale', type: 'range', min: 0.5, max: 4.5, step: 0.05 },
    { key: 'thrownAxe.heightY', label: 'Thrown Offset Y', type: 'range', min: -0.5, max: 1.5, step: 0.02 },
    { key: 'thrownAxe.yawOffset', label: 'Yaw Offset (deg)', type: 'range', min: -180, max: 180, step: 5 },
    { key: 'thrownAxe.impactAoeRadius', label: 'Impact AoE Radius', type: 'range', min: 2, max: 16, step: 0.5 },
    { key: 'thrownAxe.directImpactDamage', label: 'Direct Damage', type: 'range', min: 20, max: 1000, step: 10 },
  ]},
  { group: 'First-Person Pose', items: [
    { key: 'firstPerson.chargeY', label: '1P Charge Y', type: 'range', min: -1.2, max: 0.2, step: 0.02 },
    { key: 'firstPerson.chargeZ', label: '1P Charge Z', type: 'range', min: -1.6, max: -0.2, step: 0.02 },
    { key: 'firstPerson.chargeTiltX', label: '1P Tilt X (deg)', type: 'range', min: -60, max: 45, step: 1 },
    { key: 'firstPerson.chargeScale', label: '1P Charge Scale', type: 'range', min: 0.2, max: 1.4, step: 0.02 },
    { key: 'firstPerson.slamScale', label: '1P Slam Scale', type: 'range', min: 0.3, max: 1.6, step: 0.02 },
  ]},
];

function getNested(obj, pathStr) {
  return pathStr.split('.').reduce((acc, k) => (acc ? acc[k] : undefined), obj);
}

function setNested(obj, pathStr, val) {
  const parts = pathStr.split('.');
  let cur = obj;
  for (let i = 0; i < parts.length - 1; i++) {
    cur = cur[parts[i]];
    if (!cur) return;
  }
  cur[parts[parts.length - 1]] = val;
}

function showToast(msg) {
  toastEl.textContent = msg;
  toastEl.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove('show'), 2200);
}

function loadImage(url) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => resolve(img);
    img.onerror = (e) => reject(e);
    img.src = url;
  });
}

async function loadTextureSlot(slotKey) {
  const fileName = TEXTURE_FILE_MAP[slotKey];
  const bust = Date.now();
  const [img, mcmeta] = await Promise.all([
    loadImage(`./api/texture/${fileName}?t=${bust}`),
    fetch(`./api/mcmeta/${fileName}.mcmeta?t=${bust}`, { cache: 'no-store' })
      .then((r) => (r.ok ? r.json() : null))
      .catch(() => null),
  ]);

  const frameW = img.width;
  const frameH = mcmeta && mcmeta.animation ? img.width : img.height;
  const frameCount = Math.max(1, Math.floor(img.height / frameH));

  let entry = texRegistry.get(slotKey);
  if (!entry) {
    const canvas = document.createElement('canvas');
    canvas.width = frameW;
    canvas.height = frameH;
    const ctx = canvas.getContext('2d');
    const tex = new THREE.CanvasTexture(canvas);
    tex.magFilter = THREE.NearestFilter;
    tex.minFilter = THREE.NearestFilter;
    tex.generateMipmaps = false;
    tex.colorSpace = THREE.SRGBColorSpace;
    entry = { file: fileName, img, mcmeta, canvas, ctx, tex, frameW, frameH, frameCount, lastSig: '' };
    texRegistry.set(slotKey, entry);
  } else {
    entry.img = img;
    entry.mcmeta = mcmeta;
    entry.frameW = frameW;
    entry.frameH = frameH;
    entry.frameCount = frameCount;
    if (entry.canvas.width !== frameW || entry.canvas.height !== frameH) {
      entry.canvas.width = frameW;
      entry.canvas.height = frameH;
    }
    entry.lastSig = '';
  }

  drawTextureFrame(entry, 0);
}

function drawTextureFrame(entry, mcTicks) {
  const { img, mcmeta, ctx, tex, frameW, frameH, frameCount } = entry;
  if (!img) return;
  if (frameCount <= 1) {
    if (entry.lastSig !== 'static') {
      ctx.clearRect(0, 0, frameW, frameH);
      ctx.drawImage(img, 0, 0, frameW, frameH, 0, 0, frameW, frameH);
      tex.needsUpdate = true;
      entry.lastSig = 'static';
    }
    return;
  }

  const anim = (mcmeta && mcmeta.animation) || {};
  const frametime = Math.max(1, anim.frametime || 1);
  const interpolate = Boolean(anim.interpolate);
  const pos = mcTicks / frametime;
  const f0 = Math.floor(pos) % frameCount;
  const frac = pos - Math.floor(pos);
  const f1 = (f0 + 1) % frameCount;
  const sig = interpolate ? `${f0}:${frac.toFixed(2)}` : `${f0}`;
  if (entry.lastSig === sig) return;
  entry.lastSig = sig;

  ctx.clearRect(0, 0, frameW, frameH);
  ctx.globalAlpha = 1.0;
  ctx.drawImage(img, 0, f0 * frameH, frameW, frameH, 0, 0, frameW, frameH);
  if (interpolate && frac > 0.02) {
    ctx.globalAlpha = frac;
    ctx.drawImage(img, 0, f1 * frameH, frameW, frameH, 0, 0, frameW, frameH);
    ctx.globalAlpha = 1.0;
  }
  tex.needsUpdate = true;
}

function getMaterialForSlot(slotKey) {
  const entry = texRegistry.get(slotKey);
  const map = entry ? entry.tex : null;
  if (slotKey === '1' || slotKey === '2') {
    return new THREE.MeshBasicMaterial({
      map,
      transparent: true,
      alphaTest: 0.02,
      depthWrite: false,
      side: THREE.FrontSide,
    });
  }
  if (slotKey === '3') {
    return new THREE.MeshBasicMaterial({
      map,
      transparent: true,
      alphaTest: 0.05,
      side: THREE.FrontSide,
    });
  }
  return new THREE.MeshStandardMaterial({
    map,
    metalness: 0.52,
    roughness: 0.34,
    alphaTest: 0.05,
  });
}

function rotateUvCorners(corners, deg) {
  const steps = ((((deg || 0) / 90) % 4) + 4) % 4;
  if (steps === 0) return corners;
  const out = [...corners];
  for (let i = 0; i < 4; i++) out[i] = corners[(i - steps + 4) % 4];
  return out;
}

function getFacePositions(faceName, x0, x1, y0, y1, z0, z1) {
  switch (faceName) {
    case 'south': return [[x0, y1, z1], [x0, y0, z1], [x1, y0, z1], [x1, y1, z1]];
    case 'north': return [[x1, y1, z0], [x1, y0, z0], [x0, y0, z0], [x0, y1, z0]];
    case 'east':  return [[x1, y1, z1], [x1, y0, z1], [x1, y0, z0], [x1, y1, z0]];
    case 'west':  return [[x0, y1, z0], [x0, y0, z0], [x0, y0, z1], [x0, y1, z1]];
    case 'up':    return [[x0, y1, z0], [x0, y1, z1], [x1, y1, z1], [x1, y1, z0]];
    case 'down':  return [[x0, y0, z1], [x0, y0, z0], [x1, y0, z0], [x1, y0, z1]];
    default: return null;
  }
}

function getFaceNormal(faceName) {
  switch (faceName) {
    case 'south': return [0, 0, 1];
    case 'north': return [0, 0, -1];
    case 'east':  return [1, 0, 0];
    case 'west':  return [-1, 0, 0];
    case 'up':    return [0, 1, 0];
    case 'down':  return [0, -1, 0];
    default: return [0, 1, 0];
  }
}

function buildMinecraftModelGroup(modelJson) {
  const buckets = {
    '0': { pos: [], norm: [], uv: [], idx: [] },
    '1': { pos: [], norm: [], uv: [], idx: [] },
    '2': { pos: [], norm: [], uv: [], idx: [] },
    '3': { pos: [], norm: [], uv: [], idx: [] },
  };
  const vTmp = new THREE.Vector3();
  const nTmp = new THREE.Vector3();
  const mat = new THREE.Matrix4();
  const rotMat = new THREE.Matrix4();
  const tPre = new THREE.Matrix4();
  const tPost = new THREE.Matrix4();
  const scaleMat = new THREE.Matrix4();
  const normMat = new THREE.Matrix3();

  for (const el of modelJson.elements || []) {
    const [fx, fy, fz] = el.from;
    const [tx, ty, tz] = el.to;
    const x0 = (fx - 8) / 16, y0 = (fy - 8) / 16, z0 = (fz - 8) / 16;
    const x1 = (tx - 8) / 16, y1 = (ty - 8) / 16, z1 = (tz - 8) / 16;

    let hasRot = false;
    if (el.rotation && Math.abs(el.rotation.angle || 0) > 1e-6) {
      hasRot = true;
      const [ox, oy, oz] = el.rotation.origin || [8, 8, 8];
      const px = (ox - 8) / 16, py = (oy - 8) / 16, pz = (oz - 8) / 16;
      const rad = THREE.MathUtils.degToRad(el.rotation.angle);
      tPre.makeTranslation(-px, -py, -pz);
      tPost.makeTranslation(px, py, pz);
      if (el.rotation.axis === 'x') rotMat.makeRotationX(rad);
      else if (el.rotation.axis === 'y') rotMat.makeRotationY(rad);
      else rotMat.makeRotationZ(rad);
      mat.copy(tPost).multiply(rotMat);
      if (el.rotation.rescale) {
        const s = 1 / Math.cos(Math.abs(rad));
        if (el.rotation.axis === 'x') scaleMat.makeScale(1, s, s);
        else if (el.rotation.axis === 'y') scaleMat.makeScale(s, 1, s);
        else scaleMat.makeScale(s, s, 1);
        mat.multiply(scaleMat);
      }
      mat.multiply(tPre);
      normMat.getNormalMatrix(mat);
    }

    for (const [faceName, faceData] of Object.entries(el.faces || {})) {
      const texSlot = (faceData.texture || '#0').replace('#', '');
      const bucket = buckets[texSlot] || buckets['0'];
      const corners = getFacePositions(faceName, x0, x1, y0, y1, z0, z1);
      if (!corners) continue;

      const nVec = getFaceNormal(faceName);
      nTmp.set(nVec[0], nVec[1], nVec[2]);
      if (hasRot) nTmp.applyMatrix3(normMat).normalize();

      const uvArr = faceData.uv || [0, 0, 16, 16];
      const uMin = uvArr[0] / 16, vTop = 1 - uvArr[1] / 16;
      const uMax = uvArr[2] / 16, vBot = 1 - uvArr[3] / 16;
      const uvs = rotateUvCorners(
        [[uMin, vTop], [uMin, vBot], [uMax, vBot], [uMax, vTop]],
        faceData.rotation
      );

      const baseIdx = bucket.pos.length / 3;
      for (let i = 0; i < 4; i++) {
        vTmp.set(corners[i][0], corners[i][1], corners[i][2]);
        if (hasRot) vTmp.applyMatrix4(mat);
        bucket.pos.push(vTmp.x, vTmp.y, vTmp.z);
        bucket.norm.push(nTmp.x, nTmp.y, nTmp.z);
        bucket.uv.push(uvs[i][0], uvs[i][1]);
      }
      bucket.idx.push(baseIdx, baseIdx + 1, baseIdx + 2, baseIdx, baseIdx + 2, baseIdx + 3);
    }
  }

  const group = new THREE.Group();
  for (const slot of ['0', '3', '1', '2']) {
    const b = buckets[slot];
    if (b.idx.length === 0) continue;
    const geom = new THREE.BufferGeometry();
    geom.setAttribute('position', new THREE.Float32BufferAttribute(b.pos, 3));
    geom.setAttribute('normal', new THREE.Float32BufferAttribute(b.norm, 3));
    geom.setAttribute('uv', new THREE.Float32BufferAttribute(b.uv, 2));
    geom.setIndex(b.idx);
    const mesh = new THREE.Mesh(geom, getMaterialForSlot(slot));
    if (slot === '1' || slot === '2') mesh.renderOrder = 2;
    group.add(mesh);
  }
  return group;
}

function createArticulatedMannequin(tint = 0x294664, opacity = 0.78) {
  const root = new THREE.Group();
  const bodyMat = new THREE.MeshStandardMaterial({
    color: tint, roughness: 0.72, metalness: 0.12, transparent: opacity < 1, opacity,
  });
  const wireMat = new THREE.LineBasicMaterial({ color: 0x38bdf8, transparent: true, opacity: 0.35 });
  const addBox = (parent, w, h, d, x, y, z) => {
    const geom = new THREE.BoxGeometry(w, h, d);
    const mesh = new THREE.Mesh(geom, bodyMat);
    mesh.position.set(x, y, z);
    mesh.add(new THREE.LineSegments(new THREE.EdgesGeometry(geom), wireMat));
    parent.add(mesh);
    return mesh;
  };

  addBox(root, 0.25, 0.75, 0.25, -0.125, 0.375, 0);
  addBox(root, 0.25, 0.75, 0.25, 0.125, 0.375, 0);
  addBox(root, 0.5, 0.75, 0.25, 0, 1.125, 0);

  const headPivot = new THREE.Group();
  headPivot.position.set(0, 1.5, 0);
  addBox(headPivot, 0.5, 0.5, 0.5, 0, 0.25, 0);
  root.add(headPivot);

  const rightArmPivot = new THREE.Group();
  rightArmPivot.position.set(-0.375, 1.375, 0);
  addBox(rightArmPivot, 0.25, 0.75, 0.25, 0, -0.25, 0);
  root.add(rightArmPivot);

  const leftArmPivot = new THREE.Group();
  leftArmPivot.position.set(0.375, 1.375, 0);
  addBox(leftArmPivot, 0.25, 0.75, 0.25, 0, -0.25, 0);
  root.add(leftArmPivot);

  return { root, headPivot, rightArmPivot, leftArmPivot };
}

function applyPoseRotations(obj, ops) {
  const q = new THREE.Quaternion();
  const tmp = new THREE.Quaternion();
  const axX = new THREE.Vector3(1, 0, 0);
  const axY = new THREE.Vector3(0, 1, 0);
  const axZ = new THREE.Vector3(0, 0, 1);
  for (const [axis, deg] of ops) {
    const rad = THREE.MathUtils.degToRad(deg);
    if (axis === 'x') tmp.setFromAxisAngle(axX, rad);
    else if (axis === 'y') tmp.setFromAxisAngle(axY, rad);
    else tmp.setFromAxisAngle(axZ, rad);
    q.multiply(tmp);
  }
  obj.quaternion.copy(q);
}

function easeOutCubic(x) {
  const t = THREE.MathUtils.clamp(x, 0, 1);
  const inv = 1 - t;
  return 1 - inv * inv * inv;
}

function easeInQuad(x) {
  const t = THREE.MathUtils.clamp(x, 0, 1);
  return t * t;
}

let activeUpdater = null;

function disposeGroup(group) {
  while (group.children.length > 0) {
    const child = group.children.pop();
    child.traverse((node) => {
      if (node.geometry) node.geometry.dispose();
      if (node.material) {
        if (Array.isArray(node.material)) node.material.forEach((m) => m.dispose());
        else node.material.dispose();
      }
    });
  }
}

function resetCameraForMode(mode) {
  if (mode === 'axe') {
    camera.position.set(1.55, 1.05, 1.85);
    controls.target.set(0, 0.52, 0);
  } else if (mode === 'thrown') {
    camera.position.set(2.45, 1.25, 2.55);
    controls.target.set(0, 0.55, 0);
  } else if (mode === 'wheel') {
    camera.position.set(0.3, 0.45, 2.55);
    controls.target.set(0, 0.25, 0);
  } else if (mode === 'charging') {
    camera.position.set(4.8, 4.1, 6.1);
    controls.target.set(0, 0.85, 0);
  } else {
    camera.position.set(3.2, 2.1, 3.6);
    controls.target.set(0, 0.9, 0.4);
  }
  controls.update();
}

function rebuildStage() {
  disposeGroup(stageRoot);
  activeUpdater = null;

  const axeJson = modelCache.get('water_wheel_axe');
  const thrownJson = modelCache.get('water_wheel_axe_thrown');
  const ringJson = modelCache.get('water_wheel_ring');
  if (!axeJson || !liveParams) return;

  if (currentMode === 'axe') {
    const axe = buildMinecraftModelGroup(axeJson);
    axe.position.set(0, 0.25, 0);
    stageRoot.add(axe);

    activeUpdater = (mcTicks) => {
      const spin = (mcTicks * 2.4) % 360;
      applyPoseRotations(axe, [['y', spin]]);
    };
  } else if (currentMode === 'thrown') {
    const thrown = buildMinecraftModelGroup(thrownJson || axeJson);
    stageRoot.add(thrown);
    stageRoot.add(particlePoints);

    activeUpdater = (mcTicks) => {
      const p = liveParams;
      const spinDeg = (mcTicks * p.thrownAxe.spinSpeed) % 360.0;
      thrown.position.set(0, p.thrownAxe.heightY, 0);
      applyPoseRotations(thrown, [
        ['y', -p.thrownAxe.yawOffset],
        ['z', -spinDeg],
      ]);
      thrown.scale.setScalar(p.thrownAxe.scale);

      for (let k = 0; k < MAX_PARTICLES; k++) {
        const idx3 = k * 3;
        if (k < 48) {
          const tTrail = ((k / 48) + (mcTicks * 0.03)) % 1.0;
          const ang = k * 1.4 + mcTicks * 0.35;
          particlePositions[idx3] = -tTrail * 2.8;
          particlePositions[idx3 + 1] = p.thrownAxe.heightY + Math.sin(ang) * 0.55;
          particlePositions[idx3 + 2] = Math.cos(ang) * 0.45;
          particleColors[idx3] = 0.24;
          particleColors[idx3 + 1] = 0.78;
          particleColors[idx3 + 2] = 0.98;
        } else {
          particlePositions[idx3 + 1] = -999;
        }
      }
      particleGeom.attributes.position.needsUpdate = true;
      particleGeom.attributes.color.needsUpdate = true;
    };
  } else if (currentMode === 'wheel') {
    const wheel = buildMinecraftModelGroup(ringJson || thrownJson || axeJson);
    wheel.position.set(0, 0.25, 0);
    stageRoot.add(wheel);

    activeUpdater = (mcTicks) => {
      const p = liveParams;
      const spinDeg = (mcTicks * p.wheelAura.spinSpeed) % 360.0;
      applyPoseRotations(wheel, [['z', spinDeg]]);
    };
  } else if (currentMode === 'charging') {
    const man = createArticulatedMannequin();
    stageRoot.add(man.root);
    const axe = buildMinecraftModelGroup(axeJson);
    stageRoot.add(axe);
    const wheel = buildMinecraftModelGroup(ringJson || axeJson);
    stageRoot.add(wheel);
    stageRoot.add(particlePoints);

    activeUpdater = (mcTicks) => {
      const p = liveParams;
      man.headPivot.rotation.set(0.25, 0, 0);
      man.rightArmPivot.rotation.set(-0.95, 0.48, 0);
      man.leftArmPivot.rotation.set(-0.95, -0.48, 0);

      axe.position.set(0, p.chargingPose.axeY, p.chargingPose.axeZ);
      applyPoseRotations(axe, [['x', p.chargingPose.axeTiltX]]);
      axe.scale.setScalar(p.chargingPose.axeScale);

      const spin = (mcTicks * p.wheelAura.spinSpeed) % 360.0;
      wheel.position.set(0, p.wheelAura.heightY, 0);
      applyPoseRotations(wheel, [['x', 90.0], ['z', spin]]);
      wheel.scale.setScalar(p.wheelAura.scale);

      const rad = p.wheelAura.auraRadius;
      for (let k = 0; k < MAX_PARTICLES; k++) {
        const idx3 = k * 3;
        if (k < 72) {
          const ang = (Math.PI * 2 * k) / 72 + mcTicks * 0.08;
          particlePositions[idx3] = Math.cos(ang) * rad;
          particlePositions[idx3 + 1] = 0.35 + 0.14 * Math.sin(mcTicks * 0.2 + k);
          particlePositions[idx3 + 2] = Math.sin(ang) * rad;
          particleColors[idx3] = 0.22;
          particleColors[idx3 + 1] = 0.80;
          particleColors[idx3 + 2] = 1.0;
        } else {
          particlePositions[idx3 + 1] = -999;
        }
      }
      particleGeom.attributes.position.needsUpdate = true;
      particleGeom.attributes.color.needsUpdate = true;
    };
  } else if (currentMode === 'slam') {
    const man = createArticulatedMannequin();
    stageRoot.add(man.root);
    const axe = buildMinecraftModelGroup(axeJson);
    stageRoot.add(axe);
    stageRoot.add(particlePoints);

    activeUpdater = (mcTicks) => {
      const p = liveParams;
      const t = mcTicks % 24.0;
      let y, z, xDeg;
      let armX, armYMag, armZ, headX;

      if (t < 6.0) {
        const u = easeOutCubic(t / 6.0);
        y = THREE.MathUtils.lerp(0.96, 1.88, u);
        z = THREE.MathUtils.lerp(0.36, 0.14, u);
        xDeg = THREE.MathUtils.lerp(15.0, -38.0, u);
        armX = THREE.MathUtils.lerp(-0.85, -2.85, u);
        armYMag = THREE.MathUtils.lerp(0.35, 0.0, u);
        armZ = THREE.MathUtils.lerp(0.05, 0.42, u);
        headX = THREE.MathUtils.lerp(0.0, -0.22, u);
      } else if (t < 9.0) {
        const c = easeInQuad((t - 6.0) / 3.0);
        y = THREE.MathUtils.lerp(1.88, 0.82, c);
        z = THREE.MathUtils.lerp(0.14, 0.36, c);
        xDeg = THREE.MathUtils.lerp(-38.0, 136.0, c);
        armX = THREE.MathUtils.lerp(-2.85, -0.62, c);
        armYMag = THREE.MathUtils.lerp(0.0, 0.55, c);
        armZ = THREE.MathUtils.lerp(0.42, -0.12, c);
        headX = THREE.MathUtils.lerp(-0.22, 0.42, c);
      } else if (t < 13.0) {
        const vib = t < 11.0 ? Math.sin((t - 9.0) * 8.0) * 0.025 * (1.0 - (t - 9.0) / 2.0) : 0.0;
        y = 0.82 + vib;
        z = 0.36;
        xDeg = 136.0;
        armX = -0.62 + vib;
        armYMag = 0.55;
        armZ = -0.12;
        headX = 0.42;
      } else if (t < 16.0) {
        const r = easeOutCubic((t - 13.0) / 3.0);
        y = THREE.MathUtils.lerp(0.82, 0.96, r);
        z = THREE.MathUtils.lerp(0.36, 0.32, r);
        xDeg = THREE.MathUtils.lerp(136.0, 45.0, r);
        armX = THREE.MathUtils.lerp(-0.62, -0.35, r);
        armYMag = THREE.MathUtils.lerp(0.55, 0.0, r);
        armZ = THREE.MathUtils.lerp(-0.12, 0.0, r);
        headX = THREE.MathUtils.lerp(0.42, 0.0, r);
      } else {
        y = 0.96; z = 0.32; xDeg = 45.0;
        armX = -0.35; armYMag = 0.0; armZ = 0.0; headX = 0.0;
      }

      man.headPivot.rotation.set(headX, 0, 0);
      man.rightArmPivot.rotation.set(armX, armYMag, -armZ);
      man.leftArmPivot.rotation.set(armX, -armYMag, armZ);

      axe.position.set(0, y, z);
      applyPoseRotations(axe, [['x', xDeg], ['y', p.groundChop.axeYawY]]);
      axe.scale.setScalar(p.groundChop.axeScale);

      const earthCol = new THREE.Color(p.groundChop.earthDustColor);
      const stoneCol = new THREE.Color(p.groundChop.stoneDustColor);
      const postImpact = t >= 9.0 ? (t - 9.0) : -1.0;
      const ringRadius = postImpact >= 0
        ? Math.min(p.groundChop.slamRadius, 1.5 + postImpact * (p.groundChop.slamRadius / 10.0))
        : 0;

      for (let k = 0; k < MAX_PARTICLES; k++) {
        const idx3 = k * 3;
        if (postImpact >= 0 && postImpact < 12.0 && k < 96) {
          const ang = (Math.PI * 2 * k) / 96;
          const jitter = 0.25 * Math.sin(k * 3.1);
          particlePositions[idx3] = Math.cos(ang) * (ringRadius + jitter);
          particlePositions[idx3 + 1] = 0.18 + Math.max(0, 0.65 - postImpact * 0.05) * Math.abs(Math.sin(k));
          particlePositions[idx3 + 2] = 1.35 + Math.sin(ang) * (ringRadius + jitter);
          const c = k % 2 === 0 ? earthCol : stoneCol;
          particleColors[idx3] = c.r;
          particleColors[idx3 + 1] = c.g;
          particleColors[idx3 + 2] = c.b;
        } else {
          particlePositions[idx3 + 1] = -999;
        }
      }
      particleGeom.attributes.position.needsUpdate = true;
      particleGeom.attributes.color.needsUpdate = true;
    };
  }
}

function buildInteractiveParamControls() {
  paramControlsEl.innerHTML = '';
  for (const grp of PARAM_SCHEMA) {
    const box = document.createElement('div');
    box.className = 'param-group';
    box.innerHTML = `<div class="section-label">${grp.group}</div>`;

    for (const item of grp.items) {
      const row = document.createElement('div');
      row.className = 'param-row';
      const top = document.createElement('div');
      top.className = 'param-top';

      const lbl = document.createElement('span');
      lbl.textContent = item.label;
      top.appendChild(lbl);

      if (item.type === 'color') {
        const colorInput = document.createElement('input');
        colorInput.type = 'color';
        colorInput.dataset.paramKey = item.key;
        colorInput.addEventListener('input', () => handleParamEdit(item.key, colorInput.value));
        top.appendChild(colorInput);
        row.appendChild(top);
      } else {
        const numInput = document.createElement('input');
        numInput.type = 'number';
        numInput.step = String(item.step);
        numInput.dataset.paramKey = item.key;

        const rangeInput = document.createElement('input');
        rangeInput.type = 'range';
        rangeInput.min = String(item.min);
        rangeInput.max = String(item.max);
        rangeInput.step = String(item.step);
        rangeInput.dataset.paramRange = item.key;

        rangeInput.addEventListener('input', () => {
          const val = Number.parseFloat(rangeInput.value);
          numInput.value = String(val);
          handleParamEdit(item.key, val);
        });
        numInput.addEventListener('input', () => {
          const val = Number.parseFloat(numInput.value);
          if (!Number.isFinite(val)) return;
          rangeInput.value = String(val);
          handleParamEdit(item.key, val);
        });

        top.appendChild(numInput);
        row.appendChild(top);
        row.appendChild(rangeInput);
      }
      box.appendChild(row);
    }
    paramControlsEl.appendChild(box);
  }
}

function syncParamControlsFromLive() {
  if (!liveParams) return;
  for (const el of paramControlsEl.querySelectorAll('[data-param-key]')) {
    const val = getNested(liveParams, el.dataset.paramKey);
    if (val !== undefined) el.value = String(val);
  }
  for (const el of paramControlsEl.querySelectorAll('[data-param-range]')) {
    const val = getNested(liveParams, el.dataset.paramRange);
    if (val !== undefined) el.value = String(val);
  }
}

function recomputeParamsFromSandbox() {
  liveParams = parseJavaParamsFromTexts({
    livingMixin: sandboxSources.get('LivingEntityRendererMixin.java') || '',
    avatarMixin: sandboxSources.get('AvatarRendererMixin.java') || '',
    handMixin: sandboxSources.get('ItemInHandRendererMixin.java') || '',
    thrownRenderer: sandboxSources.get('ThrownWaterAxeRenderer.java') || '',
    thrownEntity: sandboxSources.get('ThrownWaterAxeEntity.java') || '',
    stateManager: sandboxSources.get('WaterWheelStateManager.java') || '',
  });
  syncParamControlsFromLive();
}

function handleParamEdit(key, val) {
  if (!liveParams) return;
  setNested(liveParams, key, val);

  if (!chkWriteJava.checked) return;

  if (isSandboxMode) {
    const fileId = PARAM_TARGET_FILE[key];
    if (fileId && sandboxSources.has(fileId)) {
      const updated = applyParamToSourceText(sandboxSources.get(fileId), key, val);
      if (updated) {
        sandboxSources.set(fileId, updated);
        if (!editorDirty && fileSelect.value === fileId) {
          const scrollTop = codeEditor.scrollTop;
          codeEditor.value = updated;
          codeEditor.scrollTop = scrollTop;
        }
        lastEventTime.textContent = `Sandbox: ${fileId}`;
      }
    }
    return;
  }

  clearTimeout(paramWriteTimers.get(key));
  paramWriteTimers.set(
    key,
    setTimeout(async () => {
      paramWriteTimers.delete(key);
      try {
        const res = await fetch('./api/update-param', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ key, value: val }),
        });
        const data = await res.json();
        if (data.ok && data.changed) {
          lastEventTime.textContent = `Wrote ${data.file}`;
          if (!editorDirty && data.file === fileSelect.value) {
            await loadSourceIntoEditor(fileSelect.value);
          }
        }
      } catch (err) {
        showToast(`Write error: ${err.message}`);
      }
    }, 90)
  );
}

async function fetchSourcePayload(fileId) {
  if (isSandboxMode) {
    const res = await fetch(`./api/source/${encodeURIComponent(fileId)}.json`, { cache: 'no-store' });
    return res.json();
  }
  const res = await fetch(`./api/source?file=${encodeURIComponent(fileId)}&t=${Date.now()}`, { cache: 'no-store' });
  return res.json();
}

async function loadSourceIntoEditor(fileId) {
  let content;
  if (isSandboxMode && sandboxSources.has(fileId)) {
    content = sandboxSources.get(fileId);
  } else {
    const data = await fetchSourcePayload(fileId);
    if (!data.ok) return;
    content = data.content;
    if (isSandboxMode) {
      sandboxSources.set(fileId, content);
      if (!originalSources.has(fileId)) originalSources.set(fileId, content);
    }
  }
  const scrollTop = codeEditor.scrollTop;
  codeEditor.value = content;
  codeEditor.scrollTop = scrollTop;
  editorDirty = false;
  editorLines.textContent = `${content.split('\n').length} lines`;
  editorStatus.textContent = isSandboxMode ? 'Sandbox live (in-browser)' : 'Synced to disk & VS Code';
  editorStatus.style.color = isSandboxMode ? '#38bdf8' : '#34d399';
}

async function saveEditorChange() {
  const fileId = fileSelect.value;
  const content = codeEditor.value;

  if (isSandboxMode) {
    try {
      sandboxSources.set(fileId, content);
      if (fileId.endsWith('.json')) {
        const parsed = JSON.parse(content);
        modelCache.set(fileId.replace('.json', ''), parsed);
        rebuildStage();
      } else {
        recomputeParamsFromSandbox();
      }
      editorDirty = false;
      editorStatus.textContent = 'Sandbox updated live (3D synced)';
      editorStatus.style.color = '#38bdf8';
      lastEventTime.textContent = `${fileId} (sandbox)`;
    } catch (err) {
      editorStatus.textContent = `JSON wait: ${err.message}`;
      editorStatus.style.color = '#f59e0b';
    }
    return;
  }

  try {
    const res = await fetch(`./api/source?file=${encodeURIComponent(fileId)}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ content }),
    });
    const data = await res.json();
    if (!data.ok) {
      editorStatus.textContent = `Parse wait: ${data.error}`;
      editorStatus.style.color = '#f59e0b';
      return;
    }
    editorDirty = false;
    if (data.params) {
      liveParams = data.params;
      syncParamControlsFromLive();
    }
    editorStatus.textContent = 'Live synced to 3D + VS Code';
    editorStatus.style.color = '#34d399';
    lastEventTime.textContent = `${fileId} (live)`;
  } catch (err) {
    editorStatus.textContent = `Error: ${err.message}`;
    editorStatus.style.color = '#f87171';
  }
}

async function fetchModelsAndParams() {
  const bust = Date.now();
  const [axe, thrown, ring, params] = await Promise.all([
    fetch(`./api/model/water_wheel_axe.json?t=${bust}`, { cache: 'no-store' }).then((r) => r.json()),
    fetch(`./api/model/water_wheel_axe_thrown.json?t=${bust}`, { cache: 'no-store' }).then((r) => r.json()),
    fetch(`./api/model/water_wheel_ring.json?t=${bust}`, { cache: 'no-store' }).then((r) => r.json()),
    fetch(`./api/live-params.json?t=${bust}`, { cache: 'no-store' }).then((r) => r.json()),
  ]);
  modelCache.set('water_wheel_axe', axe);
  modelCache.set('water_wheel_axe_thrown', thrown);
  modelCache.set('water_wheel_ring', ring);
  originalModelCache.set('water_wheel_axe', JSON.stringify(axe));
  originalModelCache.set('water_wheel_axe_thrown', JSON.stringify(thrown));
  originalModelCache.set('water_wheel_ring', JSON.stringify(ring));
  liveParams = params;
  syncParamControlsFromLive();
  rebuildStage();
}

async function detectServerMode() {
  try {
    const res = await fetch('./api/mode', { cache: 'no-store' });
    if (!res.ok) return false;
    const data = await res.json();
    return data && data.mode === 'local-2way';
  } catch {
    return false;
  }
}

async function init() {
  resizeViewport();
  buildInteractiveParamControls();

  const local2Way = await detectServerMode();
  isSandboxMode = !local2Way;

  if (isSandboxMode) {
    connBadge.style.color = '#38bdf8';
    connBadge.style.borderColor = 'rgba(56, 189, 248, 0.45)';
    connBadge.style.background = 'rgba(56, 189, 248, 0.14)';
    connText.textContent = 'SANDBOX LIVE';
    editorTitle.textContent = 'Live Code Editor (Browser Sandbox)';
    writeToggleLabel.textContent = 'Sync Sliders ↔ Sandbox Code';
    sandboxNote.style.display = 'block';
  } else {
    editorTitle.textContent = 'Live Code Editor (2-Way ↔ VS Code)';
  }

  await Promise.all(['0', '1', '2', '3'].map((k) => loadTextureSlot(k)));
  await fetchModelsAndParams();

  if (isSandboxMode) {
    const allEditable = Array.from(fileSelect.options).map((o) => o.value);
    await Promise.all(
      allEditable.map(async (f) => {
        const data = await fetchSourcePayload(f);
        if (data && data.ok) {
          sandboxSources.set(f, data.content);
          originalSources.set(f, data.content);
        }
      })
    );
  }

  await loadSourceIntoEditor(fileSelect.value);
  resetCameraForMode(currentMode);

  if (!isSandboxMode) {
    const evt = new EventSource('./api/events');
    evt.addEventListener('connected', () => {
      connBadge.style.color = '#34d399';
      connText.textContent = 'LIVE';
    });
    evt.onerror = () => {
      connBadge.style.color = '#f59e0b';
      connText.textContent = 'RECONNECTING';
    };
    evt.addEventListener('change', async (msg) => {
      const data = JSON.parse(msg.data);
      const t0 = performance.now();
      try {
        if (data.kind === 'texture') {
          await Promise.all(['0', '1', '2', '3'].map((k) => loadTextureSlot(k)));
          rebuildStage();
        } else if (data.kind === 'model') {
          await fetchModelsAndParams();
        } else if (data.kind === 'java') {
          liveParams = await fetch(`./api/live-params.json?t=${Date.now()}`, { cache: 'no-store' }).then((r) => r.json());
          syncParamControlsFromLive();
        }
        const shortName = data.file.split('/').pop();
        if (data.source === 'external' && shortName === fileSelect.value && !editorDirty) {
          await loadSourceIntoEditor(fileSelect.value);
        }
        const ms = Math.max(1, Math.round(performance.now() - t0));
        lastEventTime.textContent = `${shortName} (${ms} ms)`;
        showToast(`Live updated: ${shortName}`);
      } catch (err) {
        showToast(`Waiting on edit: ${err.message}`);
      }
    });
  }
}

codeEditor.addEventListener('input', () => {
  editorDirty = true;
  editorLines.textContent = `${codeEditor.value.split('\n').length} lines`;
  editorStatus.textContent = isSandboxMode ? 'Updating 3D sandbox...' : 'Typing... auto-syncing';
  editorStatus.style.color = '#f59e0b';
  clearTimeout(editorSaveTimer);
  editorSaveTimer = setTimeout(saveEditorChange, isSandboxMode ? 100 : 180);
});

codeEditor.addEventListener('keydown', (e) => {
  if (e.key === 'Tab') {
    e.preventDefault();
    const start = codeEditor.selectionStart;
    const end = codeEditor.selectionEnd;
    codeEditor.value = codeEditor.value.slice(0, start) + '    ' + codeEditor.value.slice(end);
    codeEditor.selectionStart = codeEditor.selectionEnd = start + 4;
    codeEditor.dispatchEvent(new Event('input'));
  }
});

fileSelect.addEventListener('change', () => loadSourceIntoEditor(fileSelect.value));

btnResetFile.addEventListener('click', async () => {
  const fileId = fileSelect.value;
  if (isSandboxMode && originalSources.has(fileId)) {
    const orig = originalSources.get(fileId);
    sandboxSources.set(fileId, orig);
    codeEditor.value = orig;
    editorDirty = false;
    const modelKey = fileId.replace('.json', '');
    if (fileId.endsWith('.json') && originalModelCache.has(modelKey)) {
      modelCache.set(modelKey, JSON.parse(originalModelCache.get(modelKey)));
      rebuildStage();
    } else {
      recomputeParamsFromSandbox();
    }
    showToast(`Reset ${fileId} to original`);
  } else {
    await loadSourceIntoEditor(fileId);
    showToast(`Reloaded ${fileId}`);
  }
});

btnDownloadFile.addEventListener('click', () => {
  const fileId = fileSelect.value;
  const blob = new Blob([codeEditor.value], { type: 'text/plain;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = fileId;
  a.click();
  URL.revokeObjectURL(a.href);
  showToast(`Exported ${fileId}`);
});

btnToggleEditor.addEventListener('click', () => {
  const hidden = appShell.classList.toggle('editor-hidden');
  btnToggleEditor.textContent = hidden ? 'Show Code' : 'Hide Code';
  resizeViewport();
});

modeButtons.addEventListener('click', (e) => {
  const btn = e.target.closest('button[data-mode]');
  if (!btn) return;
  currentMode = btn.dataset.mode;
  for (const b of modeButtons.querySelectorAll('button')) b.classList.toggle('active', b === btn);
  rebuildStage();
  resetCameraForMode(currentMode);
});

btnPlay.addEventListener('click', () => {
  isPlaying = !isPlaying;
  btnPlay.textContent = isPlaying ? 'Pause' : 'Play';
});

btnResetCam.addEventListener('click', () => resetCameraForMode(currentMode));

btnGrid.addEventListener('click', () => {
  showGrid = !showGrid;
  gridHelper.visible = showGrid;
  axesHelper.visible = showGrid;
  btnGrid.textContent = `Grid: ${showGrid ? 'On' : 'Off'}`;
});

speedSlider.addEventListener('input', () => {
  simSpeed = Number.parseFloat(speedSlider.value);
  speedVal.textContent = `${simSpeed.toFixed(1)}x`;
});

window.addEventListener('resize', resizeViewport);

let lastFrameMs = performance.now();
function animate(nowMs) {
  requestAnimationFrame(animate);
  const dt = Math.min(0.1, (nowMs - lastFrameMs) / 1000);
  lastFrameMs = nowMs;

  if (isPlaying) simTimeSec += dt * simSpeed;
  const mcTicks = simTimeSec * 20.0;
  for (const entry of texRegistry.values()) drawTextureFrame(entry, mcTicks);
  if (activeUpdater) activeUpdater(mcTicks);
  controls.update();
  renderer.render(scene, camera);
}

init().then(() => requestAnimationFrame(animate));
