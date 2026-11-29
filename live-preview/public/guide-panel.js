import { GUIDE_DATA } from './guide-data.js';

function esc(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function injectGuideStyles() {
  if (document.getElementById('guide-panel-styles')) return;
  const style = document.createElement('style');
  style.id = 'guide-panel-styles';
  style.textContent = `
    .hud-top-left {
      max-height: calc(100vh - 24px);
      overflow-y: auto;
    }
    .guide-launch-btn {
      width: 100%;
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      background: rgba(255, 255, 255, 0.08);
      border: 1px solid var(--accent);
      color: #fff;
      font-weight: 600;
      padding: 7px 10px;
      border-radius: 7px;
      cursor: pointer;
      font-size: 11.5px;
      transition: 0.15s ease;
    }
    .guide-launch-btn:hover {
      background: rgba(255, 255, 255, 0.16);
      box-shadow: 0 0 14px var(--border);
    }
    .guide-overlay {
      position: fixed;
      inset: 0;
      z-index: 60;
      display: none;
      align-items: center;
      justify-content: center;
      padding: 20px;
      background: rgba(4, 8, 14, 0.78);
      backdrop-filter: blur(8px);
    }
    .guide-overlay.open {
      display: flex;
    }
    .guide-modal {
      width: min(920px, 100%);
      max-height: min(88vh, 860px);
      display: flex;
      flex-direction: column;
      background: var(--panel);
      border: 1px solid var(--accent);
      border-radius: 14px;
      box-shadow: 0 24px 60px rgba(0, 0, 0, 0.65);
      overflow: hidden;
      color: var(--text);
    }
    .guide-head {
      padding: 14px 18px;
      background: rgba(0, 0, 0, 0.28);
      border-bottom: 1px solid var(--border);
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 12px;
    }
    .guide-head h2 {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #fff;
    }
    .guide-sub {
      margin-top: 4px;
      font-size: 11.5px;
      color: var(--muted);
    }
    .guide-head-actions {
      display: flex;
      gap: 8px;
      align-items: center;
      flex-shrink: 0;
    }
    .guide-link {
      font-size: 11.5px;
      color: var(--accent);
      text-decoration: none;
      border: 1px solid var(--border);
      padding: 5px 9px;
      border-radius: 6px;
      background: rgba(255, 255, 255, 0.04);
    }
    .guide-link:hover {
      background: rgba(255, 255, 255, 0.12);
    }
    .guide-close {
      padding: 5px 10px;
      font-size: 12px;
      font-weight: 600;
      text-align: center;
    }
    .guide-tabs {
      display: flex;
      gap: 8px;
      padding: 10px 18px;
      border-bottom: 1px solid rgba(255, 255, 255, 0.08);
      background: rgba(0, 0, 0, 0.16);
    }
    .guide-tab-btn {
      padding: 6px 12px;
      font-size: 12px;
      font-weight: 600;
      border-radius: 7px;
      text-align: center;
    }
    .guide-body {
      padding: 16px 18px 20px;
      overflow-y: auto;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .guide-banner {
      padding: 10px 12px;
      border-radius: 9px;
      background: rgba(255, 255, 255, 0.04);
      border: 1px solid var(--border);
      font-size: 12.5px;
      line-height: 1.5;
    }
    .guide-banner strong {
      color: var(--accent);
    }
    .ability-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
      gap: 10px;
    }
    .ability-card {
      background: rgba(0, 0, 0, 0.28);
      border: 1px solid rgba(255, 255, 255, 0.09);
      border-radius: 10px;
      padding: 11px 12px;
      display: flex;
      flex-direction: column;
      gap: 7px;
    }
    .ability-top {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 8px;
    }
    .ability-name {
      font-size: 13px;
      font-weight: 700;
      color: #fff;
    }
    .ability-badge {
      font-size: 10px;
      font-weight: 600;
      padding: 2px 7px;
      border-radius: 999px;
      border: 1px solid var(--border);
      color: var(--accent);
      white-space: nowrap;
    }
    .ability-trigger {
      font-size: 11.5px;
      color: #d7f2ff;
      background: rgba(255, 255, 255, 0.05);
      border-radius: 6px;
      padding: 5px 8px;
      line-height: 1.4;
    }
    .ability-stats {
      font-size: 11px;
      color: var(--good);
      font-family: Consolas, Menlo, monospace;
      line-height: 1.4;
    }
    .ability-desc {
      font-size: 12px;
      color: var(--muted);
      line-height: 1.48;
      flex: 1;
    }
    .ability-preview-btn {
      align-self: flex-start;
      font-size: 11px;
      font-weight: 600;
      color: var(--accent);
      border-color: var(--border);
      padding: 4px 9px;
    }
    .guide-section-title {
      font-size: 12px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.07em;
      color: var(--accent);
      margin: 2px 0 0;
    }
    .guide-list {
      margin: 0;
      padding-left: 18px;
      display: flex;
      flex-direction: column;
      gap: 6px;
      font-size: 12.5px;
      line-height: 1.48;
      color: var(--text);
    }
    .cmd-list {
      display: flex;
      flex-direction: column;
      gap: 6px;
    }
    .cmd-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
      background: rgba(0, 0, 0, 0.36);
      border: 1px solid rgba(255, 255, 255, 0.1);
      border-radius: 7px;
      padding: 6px 10px;
      font-family: Consolas, Menlo, monospace;
      font-size: 12px;
    }
    .recipe-grid-wrap {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
      gap: 12px;
    }
    .recipe-card {
      background: rgba(0, 0, 0, 0.28);
      border: 1px solid rgba(255, 255, 255, 0.09);
      border-radius: 10px;
      padding: 12px;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }
    .recipe-title {
      font-size: 13px;
      font-weight: 700;
      color: #fff;
    }
    .recipe-note, .recipe-legend {
      font-size: 11.5px;
      color: var(--muted);
      line-height: 1.4;
    }
    .craft-3x3 {
      display: grid;
      grid-template-columns: repeat(3, 38px);
      gap: 4px;
      padding: 6px;
      width: fit-content;
      background: rgba(255, 255, 255, 0.04);
      border: 1px solid rgba(255, 255, 255, 0.12);
      border-radius: 7px;
    }
    .craft-slot {
      width: 38px;
      height: 38px;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: 5px;
      background: #0a0f18;
      border: 1px solid rgba(255, 255, 255, 0.15);
      font-family: Consolas, Menlo, monospace;
      font-weight: 700;
      font-size: 14px;
      color: var(--accent);
    }
    .craft-slot.empty {
      color: transparent;
      opacity: 0.45;
    }
  `;
  document.head.appendChild(style);
}

function renderAbilitiesTab() {
  return `
    <div class="guide-banner">
      <strong>Core Usage Rule:</strong> ${esc(GUIDE_DATA.awakeningRule)}
    </div>
    <div class="ability-grid">
      ${GUIDE_DATA.abilities
        .map(
          (ab) => `
        <div class="ability-card">
          <div class="ability-top">
            <div class="ability-name">${esc(ab.name)}</div>
            <span class="ability-badge">${esc(ab.badge)}</span>
          </div>
          <div class="ability-trigger"><strong>Trigger:</strong> ${esc(ab.trigger)}</div>
          <div class="ability-stats">${esc(ab.stats)}</div>
          <div class="ability-desc">${esc(ab.description)}</div>
          ${
            ab.previewMode
              ? `<button class="ability-preview-btn" data-preview-mode="${esc(ab.previewMode)}">${esc(
                  ab.previewLabel || 'Preview in 3D'
                )}</button>`
              : ''
          }
        </div>`
        )
        .join('')}
    </div>
    <div class="guide-section-title">Recommended Combat Flow</div>
    <ol class="guide-list">
      ${GUIDE_DATA.combatFlow.map((step) => `<li>${esc(step)}</li>`).join('')}
    </ol>
  `;
}

function renderModpackTab() {
  return `
    <div class="guide-section-title">Modpack &amp; Installation Steps</div>
    <ol class="guide-list">
      ${GUIDE_DATA.modpackSteps.map((step) => `<li>${esc(step)}</li>`).join('')}
    </ol>
    <div class="guide-section-title">Quick Creative / Operator Commands</div>
    <div class="cmd-list">
      ${GUIDE_DATA.commands
        .map(
          (cmd) => `
        <div class="cmd-row">
          <code>${esc(cmd)}</code>
          <button class="copy-cmd-btn" data-copy-cmd="${esc(cmd)}" style="flex:0 0 auto;padding:3px 9px;font-size:11px">Copy</button>
        </div>`
        )
        .join('')}
    </div>
    <div class="guide-section-title">3x3 Crafting Recipes</div>
    <div class="recipe-grid-wrap">
      ${GUIDE_DATA.recipes
        .map(
          (rec) => `
        <div class="recipe-card">
          <div class="recipe-title">${esc(rec.title)}</div>
          <div class="recipe-note">${esc(rec.note)}</div>
          <div class="craft-3x3">
            ${rec.grid
              .map((cell) => `<div class="craft-slot${cell ? '' : ' empty'}">${esc(cell || '·')}</div>`)
              .join('')}
          </div>
          <div class="recipe-legend">${esc(rec.legend)}</div>
        </div>`
        )
        .join('')}
    </div>
  `;
}

function initGuidePanel() {
  injectGuideStyles();

  const overlay = document.createElement('div');
  overlay.id = 'guide-overlay';
  overlay.className = 'guide-overlay';
  overlay.innerHTML = `
    <div class="guide-modal" role="dialog" aria-modal="true" aria-labelledby="guide-modal-title">
      <div class="guide-head">
        <div>
          <h2 id="guide-modal-title">${esc(GUIDE_DATA.title)}</h2>
          <div class="guide-sub">${esc(GUIDE_DATA.subtitle)}</div>
        </div>
        <div class="guide-head-actions">
          <a class="guide-link" href="${esc(GUIDE_DATA.repoUrl)}" target="_blank" rel="noopener noreferrer">GitHub README</a>
          <a class="guide-link" href="${esc(GUIDE_DATA.releasesUrl)}" target="_blank" rel="noopener noreferrer">Releases (.jar)</a>
          <button id="btn-close-guide" class="guide-close">Close (Esc)</button>
        </div>
      </div>
      <div class="guide-tabs">
        <button class="guide-tab-btn active" data-guide-tab="abilities">Abilities &amp; Controls</button>
        <button class="guide-tab-btn" data-guide-tab="modpack">Modpack Setup &amp; Crafting</button>
      </div>
      <div id="guide-body" class="guide-body"></div>
    </div>
  `;
  document.body.appendChild(overlay);

  const bodyEl = overlay.querySelector('#guide-body');
  const tabButtons = Array.from(overlay.querySelectorAll('[data-guide-tab]'));
  const openBtn = document.getElementById('btn-open-guide');
  const closeBtn = overlay.querySelector('#btn-close-guide');

  function setTab(tab) {
    for (const btn of tabButtons) {
      btn.classList.toggle('active', btn.dataset.guideTab === tab);
    }
    bodyEl.innerHTML = tab === 'modpack' ? renderModpackTab() : renderAbilitiesTab();
  }

  function openGuide(tab = 'abilities') {
    setTab(tab);
    overlay.classList.add('open');
  }

  function closeGuide() {
    overlay.classList.remove('open');
  }

  if (openBtn) {
    openBtn.addEventListener('click', () => openGuide('abilities'));
  }
  closeBtn.addEventListener('click', closeGuide);
  overlay.addEventListener('click', (e) => {
    if (e.target === overlay) closeGuide();
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && overlay.classList.contains('open')) {
      closeGuide();
    }
  });

  for (const btn of tabButtons) {
    btn.addEventListener('click', () => setTab(btn.dataset.guideTab));
  }

  bodyEl.addEventListener('click', async (e) => {
    const previewBtn = e.target.closest('[data-preview-mode]');
    if (previewBtn) {
      const mode = previewBtn.dataset.previewMode;
      const modeBtn = document.querySelector(`#mode-buttons button[data-mode="${mode}"]`);
      if (modeBtn) modeBtn.click();
      closeGuide();
      return;
    }

    const copyBtn = e.target.closest('[data-copy-cmd]');
    if (copyBtn) {
      const cmd = copyBtn.dataset.copyCmd;
      try {
        await navigator.clipboard.writeText(cmd);
        copyBtn.textContent = 'Copied!';
        setTimeout(() => {
          copyBtn.textContent = 'Copy';
        }, 1400);
      } catch {
        copyBtn.textContent = 'Select & Ctrl+C';
      }
    }
  });
}

initGuidePanel();
