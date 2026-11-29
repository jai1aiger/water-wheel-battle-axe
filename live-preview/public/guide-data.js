export const GUIDE_DATA = {
  title: 'Water Wheel Battle Axe — Modpack & Abilities Guide',
  subtitle: 'Minecraft 26.2 · Fabric >= 0.20.1 · Fabric API 0.161.0+26.2 · Java 25+',
  repoUrl: 'https://github.com/jai1aiger/water-wheel-battle-axe',
  releasesUrl: 'https://github.com/jai1aiger/water-wheel-battle-axe/releases',
  awakeningRule:
    'Hold water_wheel_axe:water_wheel_axe in either your Main Hand or Offhand. Comes Unbreakable, Fire Resistant, Epic rarity, and pre-infused with Sharpness V, Smite V, Bane of Arthropods V, Efficiency V, Fortune III, Silk Touch I, Unbreaking III, and Mending I.',
  abilities: [
    {
      name: '1. Ground-Chop Shockwave Slam',
      badge: 'Active · Double Right-Click',
      trigger: 'Double Right-Click within 450 ms (works aiming at air, blocks, or entities)',
      stats: 'Damage: 10.0 (5 hearts) · Radius: 10.0 blocks · Knockback: ~15 blocks · Cooldown: 5s (100 ticks)',
      description:
        'Executes a 16-tick overhead two-handed axe slam (impact at tick 9). Temporarily cracks surface blocks in a 3-block radius (visual cracks clear after 35 ticks without breaking blocks), launches an expanding 10-block dust shockwave, blasts enemies back, and shakes cameras within 32 blocks.',
      previewMode: 'slam',
      previewLabel: 'Preview Ground-Chop in 3D',
    },
    {
      name: '2. Water Wheel Shield & Charge',
      badge: 'Channel · Hold Right-Click',
      trigger: 'Hold Right-Click continuously (up to 10s / 200 ticks)',
      stats: 'Aura Radius: 4.0b (2.0 DMG / 10 ticks) · Inner Repel: 2.6b (1.95 push / 6 ticks) · Full Charge: 10s',
      description:
        'After 5 ticks (0.25s), activates a spinning 4.0-block horizontal Water Wheel aura and a blue Charge Boss Bar. Nearby enemies take rapid water damage and get violently pushed back inside 2.6 blocks. Releasing before 100% cancels cleanly; reaching 100% locks Ready-to-Throw state with a Trident chime.',
      previewMode: 'charging',
      previewLabel: 'Preview Charge Aura in 3D',
    },
    {
      name: '3. Thrown Vertical Water Wheel',
      badge: 'Finisher · At 100% Charge',
      trigger: 'Click Right-Click after Boss Bar hits 100% Charge',
      stats: 'Direct Hit: 600.0 DMG (300 hearts) · AoE Hydro-Slash: 8.0b TNT-scaled · Return: Bezier Boomerang',
      description:
        'Hurls the spinning axe wrapped in a vertical Water Wheel (2.15 speed, max 45 ticks outbound). Detonates an 8.0-block hydro-slash blast without breaking terrain, randomly flings targets outward, shakes cameras (32b), and returns along a curved quadratic Bezier parabola to your exact hand/slot.',
      previewMode: 'thrown',
      previewLabel: 'Preview Thrown Wheel in 3D',
    },
    {
      name: '4. Berserker Melee & Harvesting',
      badge: 'Passive · Pre-Enchanted',
      trigger: 'Left-Click attack or mine block',
      stats: 'Netherite Axe base + Sharpness V + Smite V + Bane V + Efficiency V + Fortune III + Silk Touch I',
      description:
        'Combines full melee damage enchantments with instant Unbreakable Netherite axe speed and harvesting utilities.',
      previewMode: 'axe',
      previewLabel: 'Preview Battle Axe in 3D',
    },
  ],
  combatFlow: [
    'Double Right-Click (tap-tap within 450 ms) to smash the ground, crack the floor, and knock surrounding threats ~15 blocks away.',
    'Hold Right-Click to spin up the 4.0-block defensive Water Wheel aura while filling the blue Charge Boss Bar over 10 seconds.',
    'Once Charge reaches 100% (chime plays), release and Right-Click to throw the Vertical Water Wheel for 600.0 direct impact damage + 8.0-block AoE hydro-slash and catch its boomerang return.',
  ],
  modpackSteps: [
    'Install Fabric Loader >= 0.20.1 for Minecraft 26.2 and configure Java 25+.',
    'Download water_wheel_axe-1.0.0.jar from GitHub Releases and place it with Fabric API (0.161.0+26.2) into .minecraft/mods/ (or your instance mods/ folder).',
    'Recommended 26.2 Modpack Stack: Sodium 0.9.2, Iris 1.11.4, Lithium 0.25.3, FerriteCore 9.0.0, ImmediatelyFast 1.16.5, EntityCulling 1.11.3, Cloth Config 26.2.155, Mod Menu 20.0.3, Gamma Utils 3.1.3.',
    'Compatible with companion 26.2 mods (Shang-Chi Ten Rings & Nether Spear) inside the same mods/ folder.',
    'Multiplayer: Install the mod + Fabric API on both server and clients so spinning wheel visuals, slams, and parabolic throws synchronize.',
  ],
  commands: ['/give @s water_wheel_axe:water_wheel_axe'],
  recipes: [
    {
      title: 'Pattern A (Beacon Corners)',
      note: '3x3 Crafting Table -> water_wheel_axe:water_wheel_axe (pre-enchanted)',
      grid: ['B', 'H', 'B', 'H', 'A', 'H', 'B', 'H', 'B'],
      legend: 'A = Netherite Axe · B = Beacon · H = Heart of the Sea',
    },
    {
      title: 'Pattern B (Cross / Heart Corners)',
      note: 'Alternate 3x3 Crafting Table pattern -> water_wheel_axe:water_wheel_axe',
      grid: ['H', 'B', 'H', 'B', 'A', 'B', 'H', 'B', 'H'],
      legend: 'A = Netherite Axe · B = Beacon · H = Heart of the Sea',
    },
  ],
};
