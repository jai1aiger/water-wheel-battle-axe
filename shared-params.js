export const PARAM_TARGET_FILE = {
  'wheelAura.spinSpeed': 'AvatarRendererMixin.java',
  'wheelAura.heightY': 'LivingEntityRendererMixin.java',
  'wheelAura.scale': 'LivingEntityRendererMixin.java',
  'wheelAura.auraRadius': 'WaterWheelStateManager.java',
  'wheelAura.auraDamage': 'WaterWheelStateManager.java',
  'chargingPose.axeY': 'LivingEntityRendererMixin.java',
  'chargingPose.axeZ': 'LivingEntityRendererMixin.java',
  'chargingPose.axeTiltX': 'LivingEntityRendererMixin.java',
  'chargingPose.axeScale': 'LivingEntityRendererMixin.java',
  'groundChop.axeYawY': 'LivingEntityRendererMixin.java',
  'groundChop.axeScale': 'LivingEntityRendererMixin.java',
  'groundChop.slamRadius': 'WaterWheelStateManager.java',
  'groundChop.slamDamage': 'WaterWheelStateManager.java',
  'groundChop.cooldownTicks': 'WaterWheelStateManager.java',
  'groundChop.earthDustColor': 'WaterWheelStateManager.java',
  'groundChop.stoneDustColor': 'WaterWheelStateManager.java',
  'thrownAxe.spinSpeed': 'ThrownWaterAxeRenderer.java',
  'thrownAxe.heightY': 'ThrownWaterAxeRenderer.java',
  'thrownAxe.yawOffset': 'ThrownWaterAxeRenderer.java',
  'thrownAxe.scale': 'ThrownWaterAxeRenderer.java',
  'thrownAxe.impactAoeRadius': 'ThrownWaterAxeEntity.java',
  'thrownAxe.directImpactDamage': 'ThrownWaterAxeEntity.java',
  'firstPerson.chargeY': 'ItemInHandRendererMixin.java',
  'firstPerson.chargeZ': 'ItemInHandRendererMixin.java',
  'firstPerson.chargeTiltX': 'ItemInHandRendererMixin.java',
  'firstPerson.chargeScale': 'ItemInHandRendererMixin.java',
  'firstPerson.slamYawY': 'ItemInHandRendererMixin.java',
  'firstPerson.slamScale': 'ItemInHandRendererMixin.java',
};

const CHARGING_WHEEL_SECTION = /if\s*\(access\.water_wheel_axe\$isChargingWheel\(\)\)\s*\{[\s\S]*?\n\s{8}\}/;
const CHARGING_POSE_SECTION = /else\s*if\s*\(access\.water_wheel_axe\$isChargingPose\(\)\)\s*\{[\s\S]*?\n\s{8}\}/;

function findMethodRange(source, methodName) {
  const cleanName = methodName.replace(/\($/, '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const declRegex = new RegExp(`\\bvoid\\s+${cleanName}\\s*\\(`);
  const m = declRegex.exec(source);
  if (!m) return null;
  const braceStart = source.indexOf('{', m.index);
  if (braceStart < 0) return null;
  let depth = 0;
  for (let i = braceStart; i < source.length; i++) {
    const ch = source[i];
    if (ch === '{') depth++;
    else if (ch === '}') {
      depth--;
      if (depth === 0) return [braceStart, i + 1];
    }
  }
  return [braceStart, source.length];
}

function extractMethodBody(source, methodName) {
  const range = findMethodRange(source, methodName);
  return range ? source.slice(range[0], range[1]) : '';
}

function replaceInMethod(source, methodName, regex, replacer) {
  const range = findMethodRange(source, methodName);
  if (!range) return null;
  const body = source.slice(range[0], range[1]);
  if (!regex.test(body)) return null;
  const updated = body.replace(regex, replacer);
  return source.slice(0, range[0]) + updated + source.slice(range[1]);
}

function replaceInPatternSection(source, sectionRegex, innerRegex, replacer) {
  const secMatch = source.match(sectionRegex);
  if (!secMatch || secMatch.index === undefined) return null;
  const secText = secMatch[0];
  if (!innerRegex.test(secText)) return null;
  const updatedSec = secText.replace(innerRegex, replacer);
  return source.slice(0, secMatch.index) + updatedSec + source.slice(secMatch.index + secText.length);
}

function formatJavaFloat(num) {
  const n = Number(num);
  if (!Number.isFinite(n)) throw new Error('Invalid float value');
  const s = Number(n.toFixed(3)).toString();
  return s.includes('.') ? `${s}F` : `${s}.0F`;
}

function formatJavaDouble(num) {
  const n = Number(num);
  if (!Number.isFinite(n)) throw new Error('Invalid double value');
  const s = Number(n.toFixed(3)).toString();
  return s.includes('.') ? `${s}D` : `${s}.0D`;
}

function formatJavaInt(num) {
  const n = Math.round(Number(num));
  if (!Number.isFinite(n)) throw new Error('Invalid int value');
  return String(n);
}

function formatJavaHex(hexStr) {
  const clean = String(hexStr).replace(/^#|^0x/i, '').trim().toUpperCase();
  if (!/^[0-9A-F]{6}$/.test(clean)) throw new Error('Invalid 6-digit hex color');
  return clean;
}

function matchFloat(text, regex, fallback) {
  const m = text.match(regex);
  if (!m) return fallback;
  const parsed = Number.parseFloat(m[1]);
  return Number.isFinite(parsed) ? parsed : fallback;
}

function matchHexColor(text, regex, fallback) {
  const m = text.match(regex);
  return m ? `#${m[1].toUpperCase()}` : fallback;
}

export function parseJavaParamsFromTexts({
  livingMixin = '',
  avatarMixin = '',
  handMixin = '',
  thrownRenderer = '',
  thrownEntity = '',
  stateManager = '',
  warnings = [],
}) {
  const wheelSection = livingMixin.match(CHARGING_WHEEL_SECTION)?.[0] ?? '';
  const poseSection = livingMixin.match(CHARGING_POSE_SECTION)?.[0] ?? '';
  const slamRenderBody = extractMethodBody(livingMixin, 'renderGroundChopCenteredAxe(');
  const fpChargeBody = extractMethodBody(handMixin, 'onSubmitHandsWithItems(');
  const fpSlamBody = extractMethodBody(handMixin, 'renderFirstPersonAxePiercingGround(');

  return {
    timestamp: Date.now(),
    warnings,
    wheelAura: {
      spinSpeed: matchFloat(avatarMixin, /setWheelSpinAngle\(\(\(entity\.tickCount\s*\+\s*partialTick\)\s*\*\s*(-?[\d.]+)F\)/, 16.0),
      heightY: matchFloat(wheelSection, /poseStack\.translate\(\s*0\.0F,\s*(-?[\d.]+)F,\s*0\.0F\)/, 0.45),
      scale: matchFloat(wheelSection, /poseStack\.scale\(\s*(-?[\d.]+)F/, 4.74),
      auraRadius: matchFloat(stateManager, /AURA_RADIUS\s*=\s*(-?[\d.]+)D/, 4.0),
      auraDamage: matchFloat(stateManager, /AURA_DAMAGE\s*=\s*(-?[\d.]+)F/, 2.0),
    },
    chargingPose: {
      axeY: matchFloat(poseSection, /poseStack\.translate\(\s*0\.0F,\s*(-?[\d.]+)F,\s*0\.0F\)/, 0.88),
      axeZ: matchFloat(poseSection, /poseStack\.translate\(\s*0\.0F,\s*0\.0F,\s*(-?[\d.]+)F\)/, 0.44),
      axeTiltX: matchFloat(poseSection, /Axis\.XP\.rotationDegrees\(\s*(-?[\d.]+)F\)/, 26.0),
      axeScale: matchFloat(poseSection, /poseStack\.scale\(\s*(-?[\d.]+)F/, 1.1),
    },
    groundChop: {
      axeYawY: matchFloat(slamRenderBody, /Axis\.YP\.rotationDegrees\(\s*(-?[\d.]+)F\)/, 90.0),
      axeScale: matchFloat(slamRenderBody, /poseStack\.scale\(\s*(-?[\d.]+)F/, 1.25),
      slamRadius: matchFloat(stateManager, /SLAM_RADIUS\s*=\s*(-?[\d.]+)D/, 10.0),
      slamDamage: matchFloat(stateManager, /SLAM_DAMAGE\s*=\s*(-?[\d.]+)F/, 10.0),
      cooldownTicks: matchFloat(stateManager, /SLAM_COOLDOWN_TICKS\s*=\s*(\d+)/, 100),
      earthDustColor: matchHexColor(stateManager, /EARTH_DUST\s*=\s*new\s+DustParticleOptions\(\s*0x([0-9A-Fa-f]{6})/, '#8C7355'),
      stoneDustColor: matchHexColor(stateManager, /STONE_DUST\s*=\s*new\s+DustParticleOptions\(\s*0x([0-9A-Fa-f]{6})/, '#A69E92'),
    },
    thrownAxe: {
      spinSpeed: matchFloat(thrownRenderer, /state\.spinDeg\s*=\s*\(\(entity\.tickCount\s*\+\s*partialTick\)\s*\*\s*(-?[\d.]+)F\)/, 38.0),
      heightY: matchFloat(thrownRenderer, /poseStack\.translate\(\s*0\.0F,\s*(-?[\d.]+)F,\s*0\.0F\)/, 0.55),
      yawOffset: matchFloat(thrownRenderer, /Axis\.YP\.rotationDegrees\(state\.yRot\s*-\s*(-?[\d.]+)F\)/, 90.0),
      scale: matchFloat(thrownRenderer, /poseStack\.scale\(\s*(-?[\d.]+)F/, 2.1),
      impactAoeRadius: matchFloat(thrownEntity, /IMPACT_AOE_RADIUS\s*=\s*(-?[\d.]+)D/, 8.0),
      directImpactDamage: matchFloat(thrownEntity, /DIRECT_IMPACT_DAMAGE\s*=\s*(-?[\d.]+)F/, 600.0),
    },
    firstPerson: {
      chargeY: matchFloat(fpChargeBody, /poseStack\.translate\(shake,\s*(-?[\d.]+)F\s*\+\s*rise,\s*-?[\d.]+F\)/, -0.62),
      chargeZ: matchFloat(fpChargeBody, /poseStack\.translate\(shake,\s*-?[\d.]+F\s*\+\s*rise,\s*(-?[\d.]+)F\)/, -0.84),
      chargeTiltX: matchFloat(fpChargeBody, /Axis\.XP\.rotationDegrees\(\s*(-?[\d.]+)F\)/, -22.0),
      chargeScale: matchFloat(fpChargeBody, /poseStack\.scale\(\s*(-?[\d.]+)F/, 0.56),
      slamYawY: matchFloat(fpSlamBody, /Axis\.YP\.rotationDegrees\(\s*(-?[\d.]+)F\)/, 78.0),
      slamScale: matchFloat(fpSlamBody, /poseStack\.scale\(\s*(-?[\d.]+)F/, 0.74),
    },
  };
}

export function applyParamToSourceText(source, key, value) {
  const f = () => formatJavaFloat(value);
  const d = () => formatJavaDouble(value);
  const i = () => formatJavaInt(value);
  const scaleReplacer = () => `poseStack.scale(${f()}, ${f()}, ${f()})`;

  switch (key) {
    case 'wheelAura.spinSpeed':
      return source.replace(/(setWheelSpinAngle\(\(\(entity\.tickCount\s*\+\s*partialTick\)\s*\*\s*)-?[\d.]+F/, `$1${f()}`);
    case 'wheelAura.heightY':
      return replaceInPatternSection(source, CHARGING_WHEEL_SECTION, /(poseStack\.translate\(\s*0\.0F,\s*)-?[\d.]+F(,\s*0\.0F\))/, `$1${f()}$2`);
    case 'wheelAura.scale':
      return replaceInPatternSection(source, CHARGING_WHEEL_SECTION, /poseStack\.scale\(\s*-?[\d.]+F,\s*-?[\d.]+F,\s*-?[\d.]+F\s*\)/, scaleReplacer);
    case 'wheelAura.auraRadius':
      return source.replace(/(AURA_RADIUS\s*=\s*)-?[\d.]+D/, `$1${d()}`);
    case 'wheelAura.auraDamage':
      return source.replace(/(AURA_DAMAGE\s*=\s*)-?[\d.]+F/, `$1${f()}`);

    case 'chargingPose.axeY':
      return replaceInPatternSection(source, CHARGING_POSE_SECTION, /(poseStack\.translate\(\s*0\.0F,\s*)-?[\d.]+F(,\s*0\.0F\))/, `$1${f()}$2`);
    case 'chargingPose.axeZ':
      return replaceInPatternSection(source, CHARGING_POSE_SECTION, /(poseStack\.translate\(\s*0\.0F,\s*0\.0F,\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'chargingPose.axeTiltX':
      return replaceInPatternSection(source, CHARGING_POSE_SECTION, /(Axis\.XP\.rotationDegrees\(\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'chargingPose.axeScale':
      return replaceInPatternSection(source, CHARGING_POSE_SECTION, /poseStack\.scale\(\s*-?[\d.]+F,\s*-?[\d.]+F,\s*-?[\d.]+F\s*\)/, scaleReplacer);

    case 'groundChop.axeYawY':
      return replaceInMethod(source, 'renderGroundChopCenteredAxe(', /(Axis\.YP\.rotationDegrees\(\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'groundChop.axeScale':
      return replaceInMethod(source, 'renderGroundChopCenteredAxe(', /poseStack\.scale\(\s*-?[\d.]+F,\s*-?[\d.]+F,\s*-?[\d.]+F\s*\)/, scaleReplacer);
    case 'groundChop.slamRadius':
      return source.replace(/(SLAM_RADIUS\s*=\s*)-?[\d.]+D/, `$1${d()}`);
    case 'groundChop.slamDamage':
      return source.replace(/(SLAM_DAMAGE\s*=\s*)-?[\d.]+F/, `$1${f()}`);
    case 'groundChop.cooldownTicks':
      return source.replace(/(SLAM_COOLDOWN_TICKS\s*=\s*)\d+/, `$1${i()}`);
    case 'groundChop.earthDustColor':
      return source.replace(/(EARTH_DUST\s*=\s*new\s+DustParticleOptions\(\s*0x)[0-9A-Fa-f]{6}/, `$1${formatJavaHex(value)}`);
    case 'groundChop.stoneDustColor':
      return source.replace(/(STONE_DUST\s*=\s*new\s+DustParticleOptions\(\s*0x)[0-9A-Fa-f]{6}/, `$1${formatJavaHex(value)}`);

    case 'thrownAxe.spinSpeed':
      return source.replace(/(state\.spinDeg\s*=\s*\(\(entity\.tickCount\s*\+\s*partialTick\)\s*\*\s*)-?[\d.]+F/, `$1${f()}`);
    case 'thrownAxe.heightY':
      return source.replace(/(poseStack\.translate\(\s*0\.0F,\s*)-?[\d.]+F(,\s*0\.0F\))/, `$1${f()}$2`);
    case 'thrownAxe.yawOffset':
      return source.replace(/(Axis\.YP\.rotationDegrees\(state\.yRot\s*-\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'thrownAxe.scale':
      return source.replace(/poseStack\.scale\(\s*-?[\d.]+F,\s*-?[\d.]+F,\s*-?[\d.]+F\s*\)/, scaleReplacer);
    case 'thrownAxe.impactAoeRadius':
      return source.replace(/(IMPACT_AOE_RADIUS\s*=\s*)-?[\d.]+D/, `$1${d()}`);
    case 'thrownAxe.directImpactDamage':
      return source.replace(/(DIRECT_IMPACT_DAMAGE\s*=\s*)-?[\d.]+F/, `$1${f()}`);

    case 'firstPerson.chargeY':
      return replaceInMethod(source, 'onSubmitHandsWithItems(', /(poseStack\.translate\(shake,\s*)-?[\d.]+F(\s*\+\s*rise,\s*-?[\d.]+F\))/, `$1${f()}$2`);
    case 'firstPerson.chargeZ':
      return replaceInMethod(source, 'onSubmitHandsWithItems(', /(poseStack\.translate\(shake,\s*-?[\d.]+F\s*\+\s*rise,\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'firstPerson.chargeTiltX':
      return replaceInMethod(source, 'onSubmitHandsWithItems(', /(Axis\.XP\.rotationDegrees\(\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'firstPerson.chargeScale':
      return replaceInMethod(source, 'onSubmitHandsWithItems(', /poseStack\.scale\(\s*-?[\d.]+F,\s*-?[\d.]+F,\s*-?[\d.]+F\s*\)/, scaleReplacer);
    case 'firstPerson.slamYawY':
      return replaceInMethod(source, 'renderFirstPersonAxePiercingGround(', /(Axis\.YP\.rotationDegrees\(\s*)-?[\d.]+F(\))/, `$1${f()}$2`);
    case 'firstPerson.slamScale':
      return replaceInMethod(source, 'renderFirstPersonAxePiercingGround(', /poseStack\.scale\(\s*-?[\d.]+F,\s*-?[\d.]+F,\s*-?[\d.]+F\s*\)/, scaleReplacer);

    default:
      throw new Error(`Unknown param key: ${key}`);
  }
}
