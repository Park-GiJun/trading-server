/* 생성 파일 — design-system/elements/*.js 를 고치고 node design-system/scripts/build.mjs 를 돌린다 */
(() => {
if (globalThis.DsElements) return;
const DS_ICONS = {
  "arrow-down": "<path d=\"M12 5v14\" /><path d=\"m19 12-7 7-7-7\" />",
  "arrow-left": "<path d=\"m12 19-7-7 7-7\" /><path d=\"M19 12H5\" />",
  "arrow-right": "<path d=\"M5 12h14\" /><path d=\"m12 5 7 7-7 7\" />",
  "arrow-up": "<path d=\"m5 12 7-7 7 7\" /><path d=\"M12 19V5\" />",
  "calendar": "<path d=\"M8 2v3\" /><path d=\"M16 2v3\" /><rect x=\"3\" y=\"3\" width=\"18\" height=\"18\" rx=\"2\" /><path d=\"M3 9h18\" />",
  "check": "<path d=\"M20 6 9 17l-5-5\" />",
  "chevron-down": "<path d=\"m6 9 6 6 6-6\" />",
  "chevron-left": "<path d=\"m15 18-6-6 6-6\" />",
  "chevron-right": "<path d=\"m9 18 6-6-6-6\" />",
  "chevrons-left": "<path d=\"m11 17-5-5 5-5\" /><path d=\"m18 17-5-5 5-5\" />",
  "chevrons-right": "<path d=\"m6 17 5-5-5-5\" /><path d=\"m13 17 5-5-5-5\" />",
  "circle-alert": "<circle cx=\"12\" cy=\"12\" r=\"10\" /><line x1=\"12\" x2=\"12\" y1=\"8\" y2=\"12\" /><line x1=\"12\" x2=\"12.01\" y1=\"16\" y2=\"16\" />",
  "circle-check": "<circle cx=\"12\" cy=\"12\" r=\"10\" /><path d=\"m16 9-5.5 5.5L8 12\" />",
  "circle-x": "<circle cx=\"12\" cy=\"12\" r=\"10\" /><path d=\"m15 9-6 6\" /><path d=\"m9 9 6 6\" />",
  "columns-3": "<rect width=\"18\" height=\"18\" x=\"3\" y=\"3\" rx=\"2\" /><path d=\"M9 3v18\" /><path d=\"M15 3v18\" />",
  "copy": "<rect width=\"14\" height=\"14\" x=\"8\" y=\"8\" rx=\"2\" ry=\"2\" /><path d=\"M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2\" />",
  "download": "<path d=\"M12 15V3\" /><path d=\"M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4\" /><path d=\"m7 10 5 5 5-5\" />",
  "eye": "<path d=\"M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0\" /><circle cx=\"12\" cy=\"12\" r=\"3\" />",
  "eye-off": "<path d=\"M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49\" /><path d=\"M14.084 14.158a3 3 0 0 1-4.242-4.242\" /><path d=\"M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143\" /><path d=\"m2 2 20 20\" />",
  "file-spreadsheet": "<path d=\"M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z\" /><path d=\"M14 2v5a1 1 0 0 0 1 1h5\" /><path d=\"M8 13h2\" /><path d=\"M14 13h2\" /><path d=\"M8 17h2\" /><path d=\"M14 17h2\" />",
  "info": "<circle cx=\"12\" cy=\"12\" r=\"10\" /><path d=\"M12 16v-4\" /><path d=\"M12 8h.01\" />",
  "loader-circle": "<path d=\"M21 12a9 9 0 1 1-6.219-8.56\" />",
  "rotate-ccw": "<path d=\"M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8\" /><path d=\"M3 3v5h5\" />",
  "save": "<path d=\"M15.2 3a2 2 0 0 1 1.4.6l3.8 3.8a2 2 0 0 1 .6 1.4V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z\" /><path d=\"M17 21v-7a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v7\" /><path d=\"M7 3v4a1 1 0 0 0 1 1h7\" />",
  "search": "<path d=\"m21 21-4.34-4.34\" /><circle cx=\"11\" cy=\"11\" r=\"8\" />",
  "sliders-horizontal": "<path d=\"M10 5H3\" /><path d=\"M12 19H3\" /><path d=\"M14 3v4\" /><path d=\"M16 17v4\" /><path d=\"M21 12h-9\" /><path d=\"M21 19h-5\" /><path d=\"M21 5h-7\" /><path d=\"M8 10v4\" /><path d=\"M8 12H3\" />",
  "triangle-alert": "<path d=\"m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3\" /><path d=\"M12 9v4\" /><path d=\"M12 17h.01\" />",
  "x": "<path d=\"M18 6 6 18\" /><path d=\"m6 6 12 12\" />"
};

let dsUidSeq = 0;
const dsUid = prefix => `${prefix}-${(++dsUidSeq).toString(36)}`;

const dsEscape = value =>
  String(value ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);

function dsIcon(name, extraClass = '') {
  const body = DS_ICONS[name] ?? '';
  return `<svg class="ds-icon${extraClass ? ` ${extraClass}` : ''}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">${body}</svg>`;
}

function dsEmit(el, type, detail) {
  return el.dispatchEvent(new CustomEvent(type, { detail, bubbles: true, composed: true, cancelable: true }));
}

function dsUpgradeProperties(el) {
  const seen = new Set();
  let proto = Object.getPrototypeOf(el);
  while (proto && proto !== HTMLElement.prototype) {
    for (const [key, descriptor] of Object.entries(Object.getOwnPropertyDescriptors(proto))) {
      if (seen.has(key)) continue;
      seen.add(key);
      if (!descriptor.set || !Object.prototype.hasOwnProperty.call(el, key)) continue;
      const value = el[key];
      delete el[key];
      el[key] = value;
    }
    proto = Object.getPrototypeOf(proto);
  }
}

function dsDefine(tag, ctor) {
  if (customElements.get(tag)) return;
  const connected = ctor.prototype.connectedCallback;
  ctor.prototype.connectedCallback = function () {
    dsUpgradeProperties(this);
    connected?.call(this);
  };
  customElements.define(tag, ctor);
}

const dsBoolAttr = (el, name) => el.hasAttribute(name) && el.getAttribute(name) !== 'false';

function dsSetBoolAttr(el, name, on) {
  if (on) el.setAttribute(name, '');
  else el.removeAttribute(name);
}

function dsInheritScope(from, to) {
  const density = from.closest('[data-density]')?.getAttribute('data-density');
  const theme = from.closest('[data-theme]')?.getAttribute('data-theme');
  if (density) to.setAttribute('data-density', density);
  else to.removeAttribute('data-density');
  if (theme && from.closest('[data-theme]') !== document.documentElement) to.setAttribute('data-theme', theme);
  else to.removeAttribute('data-theme');
}

class DsPopover {
  constructor(anchor, panel, options = {}) {
    this.anchor = anchor;
    this.panel = panel;
    this.options = { matchWidth: true, gap: 4, padding: 8, desiredHeight: 280, minHeight: 120, flipBelow: 180, align: 'start', ...options };
    this.isOpen = false;
    this.onDocPointer = e => {
      const path = e.composedPath();
      if (path.includes(this.anchor) || path.includes(this.panel)) return;
      if ((this.options.ignore ?? []).some(el => path.includes(el))) return;
      this.close('outside');
    };
    this.onMove = () => this.isOpen && this.reposition();
  }

  open() {
    if (this.isOpen) return;
    this.isOpen = true;
    dsInheritScope(this.anchor, this.panel);
    document.body.appendChild(this.panel);
    this.reposition();
    requestAnimationFrame(() => this.isOpen && this.reposition());
    document.addEventListener('pointerdown', this.onDocPointer, true);
    window.addEventListener('scroll', this.onMove, true);
    window.addEventListener('resize', this.onMove);
  }

  close(reason = 'api') {
    if (!this.isOpen) return;
    this.isOpen = false;
    this.panel.remove();
    document.removeEventListener('pointerdown', this.onDocPointer, true);
    window.removeEventListener('scroll', this.onMove, true);
    window.removeEventListener('resize', this.onMove);
    this.options.onClose?.(reason);
  }

  reposition() {
    const { matchWidth, gap, padding, desiredHeight, minHeight, flipBelow, align } = this.options;
    const rect = this.anchor.getBoundingClientRect();
    const style = this.panel.style;
    style.position = 'fixed';
    if (matchWidth) style.width = `${rect.width}px`;
    const width = matchWidth ? rect.width : this.panel.offsetWidth;
    const wanted = align === 'end' ? rect.right - width : rect.left;
    const left = Math.max(padding, Math.min(wanted, window.innerWidth - width - padding));
    const below = window.innerHeight - rect.bottom - padding - gap;
    const above = rect.top - padding - gap;
    const openAbove = below < flipBelow && above > below;
    const maxHeight = Math.max(minHeight, openAbove ? above : below);
    style.maxHeight = `${maxHeight}px`;
    style.left = `${left}px`;
    if (openAbove) {
      const height = Math.min(this.panel.offsetHeight || desiredHeight, maxHeight);
      style.top = `${Math.max(padding, rect.top - gap - height)}px`;
    } else {
      style.top = `${Math.max(padding, rect.bottom + gap)}px`;
    }
    this.panel.toggleAttribute('data-above', openAbove);
  }
}

function dsScrollIntoList(list, index) {
  const item = list?.children?.[index];
  if (item) item.scrollIntoView({ block: 'nearest' });
}

function dsTrapFocus(container, event) {
  if (event.key !== 'Tab') return;
  const items = [...container.querySelectorAll('a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])')].filter(
    el => el.offsetParent !== null,
  );
  if (!items.length) {
    event.preventDefault();
    return;
  }
  const first = items[0];
  const last = items[items.length - 1];
  if (event.shiftKey && document.activeElement === first) {
    event.preventDefault();
    last.focus();
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault();
    first.focus();
  }
}

const dsApi = {};
globalThis.DsElements = dsApi;

const dsCascaderText = { loading: '불러오는 중…', placeholder: '선택' };

class DsCascader extends HTMLElement {
  static get observedAttributes() {
    return ['disabled', 'searchable'];
  }

  constructor() {
    super();
    this._levels = [];
    this._value = {};
    this._state = [];
    this._selects = [];
    this._ready = false;
    this._onChange = e => this._changed(e);
  }

  get levels() {
    return this._levels;
  }

  set levels(list) {
    this._levels = (Array.isArray(list) ? list : []).filter(l => l && l.key != null).map(l => ({ ...l, key: String(l.key) }));
    this._state = this._levels.map(() => ({ options: [], loading: false, failed: false, token: 0 }));
    this._render();
    this._loadFrom(0);
  }

  get value() {
    return { ...this._value };
  }

  set value(next) {
    this._value = {};
    for (const [key, value] of Object.entries(next ?? {})) if (value != null && value !== '') this._value[key] = String(value);
    this._loadFrom(0);
  }

  connectedCallback() {
    for (const name of ['levels', 'value']) {
      if (!Object.prototype.hasOwnProperty.call(this, name)) continue;
      const given = this[name];
      delete this[name];
      this[name] = given;
    }
    this.addEventListener('change', this._onChange, true);
    this._ready = true;
    this.setAttribute('role', 'group');
    this._render();
    this._loadFrom(0);
  }

  disconnectedCallback() {
    this.removeEventListener('change', this._onChange, true);
    this._ready = false;
    for (const state of this._state) state.token++;
  }

  attributeChangedCallback(name, before, after) {
    if (before !== after) this._apply();
  }

  _render() {
    if (!this._ready) return;
    this.innerHTML = this._levels
      .map(
        level =>
          `<div class="ds-cascader-item ds-field" data-key="${dsEscape(level.key)}">` +
          (level.label ? `<span class="ds-field-label">${dsEscape(level.label)}</span>` : '') +
          `<ds-select data-key="${dsEscape(level.key)}"${level.label ? ` aria-label="${dsEscape(level.label)}"` : ''}></ds-select></div>`,
      )
      .join('');
    this._selects = [...this.querySelectorAll('ds-select')];
    this._apply();
  }

  _parents(index) {
    const out = {};
    for (const level of this._levels.slice(0, index)) out[level.key] = this._value[level.key] ?? '';
    return out;
  }

  _blocked(index) {
    return index > 0 && !this._value[this._levels[index - 1].key];
  }

  _loadFrom(start) {
    if (!this._ready) return;
    this._levels.forEach((level, index) => {
      if (index < start) return;
      const state = this._state[index];
      const token = ++state.token;
      state.failed = false;
      if (this._blocked(index)) {
        state.options = [];
        state.loading = false;
        return;
      }
      const parents = this._parents(index);
      let source = level.options;
      if (typeof source === 'function') source = source(parents);
      if (source == null && typeof level.load === 'function') {
        state.loading = true;
        state.options = [];
        new Promise(resolve => resolve(level.load(parents))).then(
          list => {
            if (state.token !== token) return;
            state.loading = false;
            state.options = Array.isArray(list) ? list : [];
            this._apply();
          },
          () => {
            if (state.token !== token) return;
            state.loading = false;
            state.failed = true;
            state.options = [];
            this._apply();
          },
        );
        return;
      }
      state.loading = false;
      state.options = Array.isArray(source) ? source : [];
    });
    this._apply();
  }

  _apply() {
    if (!this._ready) return;
    const off = dsBoolAttr(this, 'disabled');
    this._selects.forEach((select, index) => {
      const level = this._levels[index];
      const state = this._state[index];
      if (!level || !state) return;
      select.options = state.options;
      select.value = this._value[level.key] ?? '';
      select.setAttribute('placeholder', state.loading ? dsCascaderText.loading : (level.placeholder ?? dsCascaderText.placeholder));
      dsSetBoolAttr(select, 'disabled', off || !!level.disabled || state.loading || this._blocked(index));
      dsSetBoolAttr(select, 'searchable', level.searchable ?? dsBoolAttr(this, 'searchable'));
      if (level.clearable === false) select.setAttribute('clearable', 'false');
      else select.removeAttribute('clearable');
      const item = select.parentElement;
      dsSetBoolAttr(item, 'data-loading', state.loading);
      dsSetBoolAttr(item, 'data-failed', state.failed);
      if (state.loading) select.setAttribute('aria-busy', 'true');
      else select.removeAttribute('aria-busy');
    });
  }

  _changed(e) {
    if (e.target === this) return;
    const index = this._selects.indexOf(e.target);
    if (index < 0) return;
    e.stopPropagation();
    const key = this._levels[index].key;
    const next = String(e.detail?.value ?? '');
    if ((this._value[key] ?? '') === next) return;
    if (next === '') delete this._value[key];
    else this._value[key] = next;
    for (const level of this._levels.slice(index + 1)) delete this._value[level.key];
    this._loadFrom(index + 1);
    dsEmit(this, 'change', { value: this.value, key });
  }
}

dsDefine('ds-cascader', DsCascader);

const DS_DATE_MODES = ['date', 'month', 'year'];
const DS_DATE_YEAR_PAGE = 12;
const DS_DATE_GRID_COLUMNS = 4;

const dsDateLabels = {
  ko: { date: '날짜 선택', month: '월 선택', year: '연도 선택', clear: '지우기', prev: '이전', next: '다음', start: '시작', end: '끝', unit: '기간 단위' },
  en: { date: 'Select date', month: 'Select month', year: 'Select year', clear: 'Clear', prev: 'Previous', next: 'Next', start: 'Start', end: 'End', unit: 'Period unit' },
};

const dsDatePad = (n, len = 2) => String(n).padStart(len, '0');

function dsDateUtc(y, m, d) {
  const t = new Date(0);
  t.setUTCFullYear(y, m - 1, d);
  return t;
}

const dsDateDaysIn = (y, m) => dsDateUtc(y, m + 1, 0).getUTCDate();

function dsDateParse(text) {
  const found = /^(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?$/.exec(String(text ?? '').trim());
  if (!found) return null;
  const y = Number(found[1]);
  const m = found[2] ? Number(found[2]) : 0;
  const d = found[3] ? Number(found[3]) : 0;
  if (y < 1) return null;
  if (found[2] && (m < 1 || m > 12)) return null;
  if (found[3] && (d < 1 || d > dsDateDaysIn(y, m))) return null;
  return { y, m, d };
}

function dsDateText(p, mode = 'date') {
  if (mode === 'year') return dsDatePad(p.y, 4);
  if (mode === 'month') return `${dsDatePad(p.y, 4)}-${dsDatePad(p.m)}`;
  return `${dsDatePad(p.y, 4)}-${dsDatePad(p.m)}-${dsDatePad(p.d)}`;
}

function dsDateNormalize(text, mode) {
  const p = dsDateParse(text);
  if (!p) return '';
  if (mode === 'year') return dsDateText(p, 'year');
  if (!p.m) return '';
  if (mode === 'month') return dsDateText(p, 'month');
  return p.d ? dsDateText(p, 'date') : '';
}

function dsDateBound(text, mode, upper) {
  const p = dsDateParse(text);
  if (!p) return '';
  const m = p.m || (upper ? 12 : 1);
  const d = p.d || (upper ? dsDateDaysIn(p.y, m) : 1);
  return dsDateText({ y: p.y, m, d }, mode);
}

function dsDateShift(p, unit, amount) {
  let next;
  if (unit === 'day') {
    const t = dsDateUtc(p.y, p.m, p.d + amount);
    next = { y: t.getUTCFullYear(), m: t.getUTCMonth() + 1, d: t.getUTCDate() };
  } else {
    const total = p.y * 12 + (p.m - 1) + amount * (unit === 'year' ? 12 : 1);
    const y = Math.floor(total / 12);
    const m = (((total % 12) + 12) % 12) + 1;
    next = { y, m, d: y >= 1 ? Math.min(p.d, dsDateDaysIn(y, m)) : p.d };
  }
  return next.y < 1 || next.y > 9999 ? p : next;
}

function dsDateToday() {
  const now = new Date();
  return { y: now.getFullYear(), m: now.getMonth() + 1, d: now.getDate() };
}

function dsDateLocale(el) {
  const wanted = el.getAttribute('locale') || el.closest('[lang]')?.getAttribute('lang') || document.documentElement.lang || navigator.language || 'ko';
  try {
    return Intl.DateTimeFormat.supportedLocalesOf([wanted])[0] || 'ko';
  } catch {
    return 'ko';
  }
}

const dsDateLabelsOf = locale => (locale.toLowerCase().startsWith('ko') ? dsDateLabels.ko : dsDateLabels.en);

const dsDateFormatCache = new Map();
const dsDateFormatOptions = {
  display: { dateStyle: 'medium' },
  full: { dateStyle: 'full' },
  monthTitle: { year: 'numeric', month: 'long' },
  monthCell: { month: 'short' },
  year: { year: 'numeric' },
  weekdayShort: { weekday: 'short' },
  weekdayLong: { weekday: 'long' },
};

function dsDateFormat(locale, kind, p) {
  const key = `${locale}|${kind}`;
  if (!dsDateFormatCache.has(key)) dsDateFormatCache.set(key, new Intl.DateTimeFormat(locale, { ...dsDateFormatOptions[kind], timeZone: 'UTC' }));
  return dsDateFormatCache.get(key).format(dsDateUtc(p.y, p.m || 1, p.d || 1));
}

function dsDateDisplay(locale, value, mode) {
  const p = dsDateParse(value);
  if (!p) return '';
  if (mode === 'year') return dsDateFormat(locale, 'year', p);
  if (mode === 'month') return dsDateFormat(locale, 'monthTitle', p);
  return dsDateFormat(locale, 'display', p);
}

function dsDateRelative(locale, unit, offset = 0) {
  try {
    const text = new Intl.RelativeTimeFormat(locale, { numeric: 'auto' }).format(offset, unit);
    return text.charAt(0).toLocaleUpperCase(locale) + text.slice(1);
  } catch {
    return unit;
  }
}

function dsDateUnitName(locale, mode) {
  try {
    const text = new Intl.DisplayNames(locale, { type: 'dateTimeField' }).of(mode === 'date' ? 'day' : mode);
    return text.charAt(0).toLocaleUpperCase(locale) + text.slice(1);
  } catch {
    return mode;
  }
}

const dsDateModeOf = el => (DS_DATE_MODES.includes(el.getAttribute('mode')) ? el.getAttribute('mode') : 'date');

function dsDatePassAttr(from, to, name, target = name) {
  if (from.hasAttribute(name)) to.setAttribute(target, from.getAttribute(name));
  else to.removeAttribute(target);
}

class DsDatePicker extends HTMLElement {
  static get observedAttributes() {
    return ['value', 'mode', 'min', 'max', 'placeholder', 'disabled', 'clearable', 'invalid', 'name', 'locale', 'label'];
  }

  constructor() {
    super();
    this.dsBuilt = false;
    this.dsView = 'date';
    this.dsCursor = dsDateToday();
    this.dsPanel = null;
    this.dsPop = null;
  }

  get mode() {
    return dsDateModeOf(this);
  }
  set mode(v) {
    this.setAttribute('mode', v);
  }
  get value() {
    return dsDateNormalize(this.getAttribute('value'), this.mode);
  }
  set value(v) {
    if (v) this.setAttribute('value', v);
    else this.removeAttribute('value');
  }
  get min() {
    return this.getAttribute('min') ?? '';
  }
  set min(v) {
    if (v) this.setAttribute('min', v);
    else this.removeAttribute('min');
  }
  get max() {
    return this.getAttribute('max') ?? '';
  }
  set max(v) {
    if (v) this.setAttribute('max', v);
    else this.removeAttribute('max');
  }
  get disabled() {
    return dsBoolAttr(this, 'disabled');
  }
  set disabled(v) {
    dsSetBoolAttr(this, 'disabled', v);
  }
  get clearable() {
    return dsBoolAttr(this, 'clearable');
  }
  set clearable(v) {
    dsSetBoolAttr(this, 'clearable', v);
  }
  get invalid() {
    return dsBoolAttr(this, 'invalid');
  }
  set invalid(v) {
    dsSetBoolAttr(this, 'invalid', v);
  }
  get isOpen() {
    return !!this.dsPop?.isOpen;
  }
  get displayText() {
    return dsDateDisplay(dsDateLocale(this), this.value, this.mode);
  }
  get summaryText() {
    return this.displayText;
  }

  connectedCallback() {
    if (!this.dsBuilt) this.dsBuild();
    this.dsSyncTrigger();
  }

  disconnectedCallback() {
    this.dsPop?.close('detach');
  }

  attributeChangedCallback(name) {
    if (!this.dsBuilt) return;
    if (name === 'mode' || name === 'disabled') this.dsPop?.close('api');
    this.dsSyncTrigger();
    if (this.isOpen) this.dsRenderPanel();
  }

  dsBuild() {
    this.dsBuilt = true;
    this.innerHTML = `<button type="button" class="ds-date-trigger" aria-haspopup="dialog" aria-expanded="false">${dsIcon('calendar', 'ds-date-trigger-icon')}<span class="ds-date-trigger-text"></span>${dsIcon('chevron-down', 'ds-date-trigger-chevron')}</button><button type="button" class="ds-date-clear" tabindex="-1" hidden>${dsIcon('x')}</button><input type="hidden" />`;
    this.dsTrigger = this.querySelector('.ds-date-trigger');
    this.dsText = this.querySelector('.ds-date-trigger-text');
    this.dsClear = this.querySelector('.ds-date-clear');
    this.dsInput = this.querySelector('input');
    this.dsTrigger.addEventListener('click', () => (this.isOpen ? this.close() : this.open()));
    this.dsTrigger.addEventListener('keydown', e => this.dsOnTriggerKey(e));
    this.dsClear.addEventListener('click', () => this.dsClearValue());
  }

  dsSyncTrigger() {
    const locale = dsDateLocale(this);
    const labels = dsDateLabelsOf(locale);
    const mode = this.mode;
    const value = this.value;
    const text = value ? dsDateDisplay(locale, value, mode) : this.getAttribute('placeholder') || labels[mode];
    const label = this.getAttribute('label');
    this.dsText.textContent = text;
    this.toggleAttribute('data-empty', !value);
    this.dsTrigger.disabled = this.disabled;
    if (label) this.dsTrigger.setAttribute('aria-label', `${label} ${text}`);
    else this.dsTrigger.removeAttribute('aria-label');
    if (this.invalid) this.dsTrigger.setAttribute('aria-invalid', 'true');
    else this.dsTrigger.removeAttribute('aria-invalid');
    const canClear = this.clearable && !!value && !this.disabled;
    this.dsClear.hidden = !canClear;
    this.dsClear.setAttribute('aria-label', label ? `${label} ${labels.clear}` : labels.clear);
    this.toggleAttribute('data-clear', canClear);
    const name = this.getAttribute('name');
    if (name) this.dsInput.name = name;
    else this.dsInput.removeAttribute('name');
    this.dsInput.value = value;
    this.dsInput.disabled = this.disabled;
  }

  dsOutOfRange(p, unit) {
    const text = dsDateText(p, unit);
    const lower = dsDateBound(this.min, unit, false);
    const upper = dsDateBound(this.max, unit, true);
    return (!!lower && text < lower) || (!!upper && text > upper);
  }

  dsClamp(p) {
    const text = dsDateText(p, 'date');
    const lower = dsDateBound(this.min, 'date', false);
    const upper = dsDateBound(this.max, 'date', true);
    if (lower && upper && lower > upper) return p;
    if (lower && text < lower) return dsDateParse(lower);
    if (upper && text > upper) return dsDateParse(upper);
    return p;
  }

  open() {
    if (this.disabled || this.isOpen || !this.dsBuilt) return;
    const picked = dsDateParse(this.value);
    const today = dsDateToday();
    const base = picked ? { y: picked.y, m: picked.m || 1, d: picked.d || 1 } : today;
    this.dsCursor = this.dsClamp(base);
    this.dsView = this.mode;
    if (!this.dsPanel) {
      this.dsPanel = document.createElement('div');
      this.dsPanel.className = 'ds-date-panel';
      this.dsPanel.setAttribute('role', 'dialog');
      this.dsPanel.id = dsUid('ds-date');
      this.dsPanel.addEventListener('click', e => this.dsOnPanelClick(e));
      this.dsPanel.addEventListener('keydown', e => this.dsOnPanelKey(e));
      this.dsPop = new DsPopover(this.dsTrigger, this.dsPanel, {
        matchWidth: false,
        desiredHeight: 340,
        flipBelow: 340,
        ignore: [this.dsClear],
        onClose: reason => this.dsOnClosed(reason),
      });
    }
    this.dsRenderPanel();
    this.dsPop.open();
    this.dsTrigger.setAttribute('aria-expanded', 'true');
    this.dsTrigger.setAttribute('aria-controls', this.dsPanel.id);
    this.setAttribute('data-open', '');
    this.dsFocusCursor();
  }

  close(reason = 'api') {
    this.dsPop?.close(reason);
  }

  dsOnClosed(reason) {
    this.dsTrigger.setAttribute('aria-expanded', 'false');
    this.dsTrigger.removeAttribute('aria-controls');
    this.removeAttribute('data-open');
    if (reason === 'escape' || reason === 'select') this.dsTrigger.focus();
  }

  dsFocusCursor() {
    this.dsPanel?.querySelector('.ds-date-cell[tabindex="0"]')?.focus();
  }

  dsYearPageStart() {
    return Math.max(1, Math.floor(this.dsCursor.y / DS_DATE_YEAR_PAGE) * DS_DATE_YEAR_PAGE);
  }

  dsRenderPanel() {
    const locale = dsDateLocale(this);
    const labels = dsDateLabelsOf(locale);
    const mode = this.mode;
    const view = this.dsView;
    const cursor = this.dsCursor;
    const value = this.value;
    const today = dsDateToday();
    const titleId = `${this.dsPanel.id}-title`;
    let title;
    let prevOff;
    let nextOff;
    let prevLabel;
    let nextLabel;
    let grid;
    const cell = (p, unit, text, extra = '') => {
      const id = dsDateText(p, unit);
      const off = this.dsOutOfRange(p, unit);
      const selected = !!value && (value === id || value.startsWith(`${id}-`));
      const current = dsDateText(today, unit) === id;
      const focusable = dsDateText(cursor, unit) === id;
      return `<button type="button" role="gridcell" class="ds-date-cell" data-value="${id}" tabindex="${focusable ? 0 : -1}" aria-selected="${selected}"${current ? ' aria-current="date"' : ''}${off ? ' disabled' : ''}${extra}>${dsEscape(text)}</button>`;
    };
    if (view === 'date') {
      title = dsDateFormat(locale, 'monthTitle', cursor);
      prevOff = this.dsOutOfRange(dsDateShift({ ...cursor, d: 1 }, 'month', -1), 'month');
      nextOff = this.dsOutOfRange(dsDateShift({ ...cursor, d: 1 }, 'month', 1), 'month');
      prevLabel = dsDateRelative(locale, 'month', -1);
      nextLabel = dsDateRelative(locale, 'month', 1);
      const first = { y: cursor.y, m: cursor.m, d: 1 };
      const lead = dsDateUtc(first.y, first.m, 1).getUTCDay();
      const heads = Array.from({ length: 7 }, (_, i) => {
        const day = { y: 2023, m: 1, d: 1 + i };
        return `<span role="columnheader" class="ds-date-weekday" aria-label="${dsEscape(dsDateFormat(locale, 'weekdayLong', day))}">${dsEscape(dsDateFormat(locale, 'weekdayShort', day))}</span>`;
      }).join('');
      const weeks = [];
      for (let w = 0; w < 6; w++) {
        const cells = [];
        for (let i = 0; i < 7; i++) {
          const t = dsDateUtc(first.y, first.m, 1 + w * 7 + i - lead);
          const p = { y: t.getUTCFullYear(), m: t.getUTCMonth() + 1, d: t.getUTCDate() };
          if (p.y < 1 || p.y > 9999) {
            cells.push('<span role="gridcell" class="ds-date-cell" aria-hidden="true"></span>');
            continue;
          }
          const outside = p.m !== cursor.m ? ' data-outside' : '';
          cells.push(cell(p, 'date', String(p.d), `${outside} aria-label="${dsEscape(dsDateFormat(locale, 'full', p))}"`));
        }
        weeks.push(`<div role="row" class="ds-date-row">${cells.join('')}</div>`);
      }
      grid = `<div role="row" class="ds-date-row">${heads}</div>${weeks.join('')}`;
    } else if (view === 'month') {
      title = dsDateFormat(locale, 'year', cursor);
      prevOff = cursor.y <= 1 || this.dsOutOfRange({ y: cursor.y - 1, m: 1, d: 1 }, 'year');
      nextOff = cursor.y >= 9999 || this.dsOutOfRange({ y: cursor.y + 1, m: 1, d: 1 }, 'year');
      prevLabel = dsDateRelative(locale, 'year', -1);
      nextLabel = dsDateRelative(locale, 'year', 1);
      const rows = [];
      for (let r = 0; r < 12 / DS_DATE_GRID_COLUMNS; r++) {
        const cells = [];
        for (let c = 0; c < DS_DATE_GRID_COLUMNS; c++) {
          const p = { y: cursor.y, m: r * DS_DATE_GRID_COLUMNS + c + 1, d: 1 };
          cells.push(cell(p, 'month', dsDateFormat(locale, 'monthCell', p), ` aria-label="${dsEscape(dsDateFormat(locale, 'monthTitle', p))}"`));
        }
        rows.push(`<div role="row" class="ds-date-row">${cells.join('')}</div>`);
      }
      grid = rows.join('');
    } else {
      const start = this.dsYearPageStart();
      const end = Math.min(9999, start + DS_DATE_YEAR_PAGE - 1);
      title = `${dsDatePad(start, 4)} – ${dsDatePad(end, 4)}`;
      prevOff = start <= 1 || this.dsOutOfRange({ y: start - 1, m: 1, d: 1 }, 'year');
      nextOff = end >= 9999 || this.dsOutOfRange({ y: end + 1, m: 1, d: 1 }, 'year');
      prevLabel = labels.prev;
      nextLabel = labels.next;
      const rows = [];
      for (let r = 0; r < DS_DATE_YEAR_PAGE / DS_DATE_GRID_COLUMNS; r++) {
        const cells = [];
        for (let c = 0; c < DS_DATE_GRID_COLUMNS; c++) {
          const y = start + r * DS_DATE_GRID_COLUMNS + c;
          if (y > 9999) continue;
          cells.push(cell({ y, m: 1, d: 1 }, 'year', dsDatePad(y, 4)));
        }
        rows.push(`<div role="row" class="ds-date-row">${cells.join('')}</div>`);
      }
      grid = rows.join('');
    }
    const todayUnit = mode === 'date' ? 'day' : mode;
    const todayOff = this.dsOutOfRange(today, mode);
    this.dsPanel.setAttribute('aria-label', this.getAttribute('label') || labels[mode]);
    this.dsPanel.setAttribute('data-view', view);
    this.dsPanel.innerHTML = `<div class="ds-date-head"><button type="button" class="ds-date-nav" data-step="-1" aria-label="${dsEscape(prevLabel)}"${prevOff ? ' disabled' : ''}>${dsIcon('chevron-left')}</button><button type="button" class="ds-date-title" id="${titleId}" aria-live="polite"${view === 'year' ? ' disabled' : ''}>${dsEscape(title)}</button><button type="button" class="ds-date-nav" data-step="1" aria-label="${dsEscape(nextLabel)}"${nextOff ? ' disabled' : ''}>${dsIcon('chevron-right')}</button></div><div class="ds-date-grid" role="grid" aria-labelledby="${titleId}" data-view="${view}">${grid}</div><div class="ds-date-foot"><button type="button" class="ds-date-today"${todayOff ? ' disabled' : ''}>${dsEscape(dsDateRelative(locale, todayUnit))}</button></div>`;
    if (!this.dsPanel.querySelector('.ds-date-cell[tabindex="0"]')) this.dsPanel.querySelector('button.ds-date-cell:not([disabled])')?.setAttribute('tabindex', '0');
    if (this.dsPop?.isOpen) this.dsPop.reposition();
  }

  dsOnTriggerKey(e) {
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault();
      this.open();
    } else if (e.key === 'Escape' && this.isOpen) {
      e.preventDefault();
      e.stopPropagation();
      this.close('escape');
    } else if ((e.key === 'Delete' || e.key === 'Backspace') && this.clearable && this.value && !this.disabled) {
      e.preventDefault();
      this.dsClearValue();
    }
  }

  dsOnPanelClick(e) {
    const target = e.target instanceof Element ? e.target.closest('button') : null;
    if (!target || target.disabled || !this.dsPanel.contains(target)) return;
    if (target.dataset.step) {
      this.dsStep(Number(target.dataset.step));
      const again = this.dsPanel.querySelector(`.ds-date-nav[data-step="${target.dataset.step}"]`);
      if (again && !again.disabled) again.focus();
      else this.dsFocusCursor();
    } else if (target.classList.contains('ds-date-title')) {
      this.dsView = this.dsView === 'date' ? 'month' : 'year';
      this.dsRenderPanel();
      this.dsFocusCursor();
    } else if (target.classList.contains('ds-date-today')) {
      this.dsCommit(dsDateText(dsDateToday(), this.mode));
    } else if (target.classList.contains('ds-date-cell')) {
      this.dsPick(target.dataset.value);
    }
  }

  dsStep(dir) {
    const unit = this.dsView === 'date' ? 'month' : 'year';
    const amount = this.dsView === 'year' ? dir * DS_DATE_YEAR_PAGE : dir;
    this.dsCursor = this.dsClamp(dsDateShift(this.dsCursor, unit, amount));
    this.dsRenderPanel();
  }

  dsPick(text) {
    const p = dsDateParse(text);
    if (!p) return;
    if (this.dsView === this.mode) {
      this.dsCommit(text);
      return;
    }
    const m = p.m || this.dsCursor.m;
    const next = { y: p.y, m, d: Math.min(this.dsCursor.d, dsDateDaysIn(p.y, m)) };
    this.dsCursor = this.dsClamp(next);
    this.dsView = this.dsView === 'year' ? 'month' : 'date';
    this.dsRenderPanel();
    this.dsFocusCursor();
  }

  dsCommit(text) {
    const changed = text !== this.value;
    if (changed) this.value = text;
    this.close('select');
    if (changed) dsEmit(this, 'change', { value: this.value });
  }

  dsClearValue() {
    if (!this.value) return;
    this.value = '';
    this.dsTrigger.focus();
    dsEmit(this, 'change', { value: '' });
  }

  dsOnPanelKey(e) {
    if (e.key === 'Escape') {
      e.preventDefault();
      e.stopPropagation();
      this.close('escape');
      return;
    }
    if (e.key === 'Tab') {
      dsTrapFocus(this.dsPanel, e);
      return;
    }
    const onCell = e.target instanceof Element && e.target.classList.contains('ds-date-cell');
    if (onCell && (e.key === 'Enter' || e.key === ' ')) {
      e.preventDefault();
      if (!e.target.disabled) this.dsPick(e.target.dataset.value);
      return;
    }
    const view = this.dsView;
    const unit = view === 'date' ? 'day' : view;
    const row = view === 'date' ? 7 : DS_DATE_GRID_COLUMNS;
    const pageUnit = view === 'date' ? (e.shiftKey ? 'year' : 'month') : 'year';
    const pageSize = view === 'year' ? DS_DATE_YEAR_PAGE : 1;
    let next = null;
    if (e.key === 'PageUp') next = dsDateShift(this.dsCursor, pageUnit, -pageSize);
    else if (e.key === 'PageDown') next = dsDateShift(this.dsCursor, pageUnit, pageSize);
    else if (!onCell) return;
    else if (e.key === 'ArrowLeft') next = dsDateShift(this.dsCursor, unit, -1);
    else if (e.key === 'ArrowRight') next = dsDateShift(this.dsCursor, unit, 1);
    else if (e.key === 'ArrowUp') next = dsDateShift(this.dsCursor, unit, -row);
    else if (e.key === 'ArrowDown') next = dsDateShift(this.dsCursor, unit, row);
    else if (e.key === 'Home' || e.key === 'End') {
      const last = e.key === 'End';
      if (view === 'date') {
        const weekday = dsDateUtc(this.dsCursor.y, this.dsCursor.m, this.dsCursor.d).getUTCDay();
        next = dsDateShift(this.dsCursor, 'day', last ? 6 - weekday : -weekday);
      } else if (view === 'month') {
        next = { y: this.dsCursor.y, m: last ? 12 : 1, d: 1 };
      } else {
        const start = this.dsYearPageStart();
        next = { ...this.dsCursor, y: last ? Math.min(9999, start + DS_DATE_YEAR_PAGE - 1) : start };
      }
    }
    if (!next) return;
    e.preventDefault();
    this.dsCursor = this.dsClamp(next);
    this.dsRenderPanel();
    this.dsFocusCursor();
  }
}

class DsDateRange extends HTMLElement {
  static get observedAttributes() {
    return ['start', 'end', 'min', 'max', 'mode', 'disabled', 'clearable', 'invalid', 'locale', 'start-placeholder', 'end-placeholder', 'start-name', 'end-name'];
  }

  constructor() {
    super();
    this.dsBuilt = false;
  }

  get mode() {
    return dsDateModeOf(this);
  }
  set mode(v) {
    this.setAttribute('mode', v);
  }
  get start() {
    return dsDateNormalize(this.getAttribute('start'), this.mode);
  }
  set start(v) {
    if (v) this.setAttribute('start', v);
    else this.removeAttribute('start');
  }
  get end() {
    return dsDateNormalize(this.getAttribute('end'), this.mode);
  }
  set end(v) {
    if (v) this.setAttribute('end', v);
    else this.removeAttribute('end');
  }
  get value() {
    return { start: this.start, end: this.end };
  }
  set value(v) {
    this.start = v?.start ?? '';
    this.end = v?.end ?? '';
  }
  get disabled() {
    return dsBoolAttr(this, 'disabled');
  }
  set disabled(v) {
    dsSetBoolAttr(this, 'disabled', v);
  }
  get summaryText() {
    if (!this.dsBuilt) return '';
    const from = this.dsStart.displayText;
    const to = this.dsEnd.displayText;
    return from || to ? `${from} ~ ${to}`.trim() : '';
  }

  connectedCallback() {
    if (!this.dsBuilt) this.dsBuild();
    this.dsSync();
  }

  attributeChangedCallback() {
    if (this.dsBuilt) this.dsSync();
  }

  dsBuild() {
    this.dsBuilt = true;
    this.innerHTML = '<ds-date-picker class="ds-date-range-start"></ds-date-picker><span class="ds-date-range-sep" aria-hidden="true">~</span><ds-date-picker class="ds-date-range-end"></ds-date-picker>';
    this.dsStart = this.querySelector('.ds-date-range-start');
    this.dsEnd = this.querySelector('.ds-date-range-end');
    if (!this.hasAttribute('role')) this.setAttribute('role', 'group');
    this.dsStart.addEventListener('change', e => this.dsOnPick(e, 'start'));
    this.dsEnd.addEventListener('change', e => this.dsOnPick(e, 'end'));
  }

  dsSync() {
    if (this.dsSyncing) return;
    const start = this.start;
    const end = this.end;
    if (start && end && start > end) {
      this.dsSyncing = true;
      this.setAttribute('end', start);
      this.dsSyncing = false;
    }
    const labels = dsDateLabelsOf(dsDateLocale(this));
    const pairs = [
      [this.dsStart, 'start', labels.start],
      [this.dsEnd, 'end', labels.end],
    ];
    for (const [picker, side, label] of pairs) {
      for (const name of ['min', 'max', 'mode', 'disabled', 'clearable', 'invalid', 'locale']) dsDatePassAttr(this, picker, name);
      dsDatePassAttr(this, picker, `${side}-placeholder`, 'placeholder');
      dsDatePassAttr(this, picker, `${side}-name`, 'name');
      picker.setAttribute('label', label);
      picker.value = this[side];
    }
  }

  dsOnPick(e, side) {
    e.stopPropagation();
    let start = this.dsStart.value;
    let end = this.dsEnd.value;
    if (start && end && start > end) {
      if (side === 'start') end = start;
      else start = end;
    }
    this.dsSyncing = true;
    this.start = start;
    this.end = end;
    this.dsSyncing = false;
    this.dsSync();
    dsEmit(this, 'change', { start: this.start, end: this.end });
  }
}

class DsPeriodRange extends HTMLElement {
  static get observedAttributes() {
    return ['unit', 'units', 'start', 'end', 'min', 'max', 'disabled', 'clearable', 'invalid', 'locale', 'hide-unit'];
  }

  constructor() {
    super();
    this.dsBuilt = false;
    this.dsMemo = {};
  }

  get units() {
    const list = (this.getAttribute('units') ?? 'month,date')
      .split(',')
      .map(s => s.trim())
      .filter(s => DS_DATE_MODES.includes(s));
    return list.length ? [...new Set(list)] : ['month', 'date'];
  }
  set units(v) {
    this.setAttribute('units', Array.isArray(v) ? v.join(',') : v);
  }
  get unit() {
    const units = this.units;
    const wanted = this.getAttribute('unit');
    return units.includes(wanted) ? wanted : units[0];
  }
  set unit(v) {
    this.setAttribute('unit', v);
  }
  get start() {
    return dsDateNormalize(this.getAttribute('start'), this.unit);
  }
  set start(v) {
    if (v) this.setAttribute('start', v);
    else this.removeAttribute('start');
  }
  get end() {
    return dsDateNormalize(this.getAttribute('end'), this.unit);
  }
  set end(v) {
    if (v) this.setAttribute('end', v);
    else this.removeAttribute('end');
  }
  get value() {
    return { unit: this.unit, start: this.start, end: this.end };
  }
  get disabled() {
    return dsBoolAttr(this, 'disabled');
  }
  set disabled(v) {
    dsSetBoolAttr(this, 'disabled', v);
  }
  get summaryText() {
    return this.dsBuilt ? this.dsRange.summaryText : '';
  }

  connectedCallback() {
    if (!this.dsBuilt) this.dsBuild();
    this.dsSync();
  }

  attributeChangedCallback() {
    if (this.dsBuilt) this.dsSync();
  }

  dsBuild() {
    this.dsBuilt = true;
    this.innerHTML = '<div class="ds-segmented ds-period-range-units" role="group"></div><ds-date-range class="ds-period-range-range"></ds-date-range>';
    this.dsUnits = this.querySelector('.ds-period-range-units');
    this.dsRange = this.querySelector('.ds-period-range-range');
    this.dsUnits.addEventListener('click', e => {
      const button = e.target instanceof Element ? e.target.closest('.ds-segment') : null;
      if (button && !button.disabled) this.dsSwitch(button.dataset.unit);
    });
    this.dsRange.addEventListener('change', e => {
      e.stopPropagation();
      this.dsSyncing = true;
      this.start = e.detail.start;
      this.end = e.detail.end;
      this.dsSyncing = false;
      this.dsSync();
      dsEmit(this, 'change', this.value);
    });
  }

  dsSync() {
    if (this.dsSyncing) return;
    const locale = dsDateLocale(this);
    const unit = this.unit;
    this.dsUnits.hidden = dsBoolAttr(this, 'hide-unit') || this.units.length < 2;
    this.dsUnits.setAttribute('aria-label', dsDateLabelsOf(locale).unit);
    this.dsUnits.innerHTML = this.units
      .map(u => `<button type="button" class="ds-segment" data-unit="${u}" aria-pressed="${u === unit}"${this.disabled ? ' disabled' : ''}>${dsEscape(dsDateUnitName(locale, u))}</button>`)
      .join('');
    for (const name of ['min', 'max', 'disabled', 'clearable', 'invalid', 'locale']) dsDatePassAttr(this, this.dsRange, name);
    this.dsRange.setAttribute('mode', unit);
    this.dsRange.start = this.start;
    this.dsRange.end = this.end;
    this.dsMemo[unit] = { start: this.dsRange.start, end: this.dsRange.end };
  }

  dsSwitch(next) {
    const from = this.unit;
    if (next === from || !this.units.includes(next)) return;
    const now = { start: this.dsRange.start, end: this.dsRange.end };
    this.dsMemo[from] = now;
    const kept = this.dsMemo[next];
    const same = kept && dsDateBound(kept.start, from, false) === now.start && dsDateBound(kept.end, from, true) === now.end;
    const target = same ? kept : { start: dsDateBound(now.start, next, false), end: dsDateBound(now.end, next, true) };
    this.dsSyncing = true;
    this.unit = next;
    this.start = target.start;
    this.end = target.end;
    this.dsSyncing = false;
    this.dsSync();
    this.dsUnits.querySelector('[aria-pressed="true"]')?.focus();
    dsEmit(this, 'change', this.value);
  }
}

dsDefine('ds-date-picker', DsDatePicker);
dsDefine('ds-date-range', DsDateRange);
dsDefine('ds-period-range', DsPeriodRange);

const dsFilterLabels = {
  ko: {
    title: '조회 조건',
    search: '조회',
    reset: '초기화',
    dirty: '조건이 바뀌었습니다. 조회를 눌러 반영하세요',
    lookup: '찾기',
    clear: '선택 지우기',
    manage: '선택 관리',
    count: '선택 수',
    pick: '선택',
  },
  en: {
    title: 'Filter',
    search: 'Search',
    reset: 'Reset',
    dirty: 'Conditions changed. Search again to apply',
    lookup: 'Look up',
    clear: 'Clear selection',
    manage: 'Manage selection',
    count: 'Selected',
    pick: 'Select',
  },
};

function dsFilterLabelsOf(el) {
  const lang = el.closest('[lang]')?.getAttribute('lang') || document.documentElement.lang || navigator.language || 'ko';
  return lang.toLowerCase().startsWith('ko') ? dsFilterLabels.ko : dsFilterLabels.en;
}

const DS_FILTER_SKIP_INPUTS = ['hidden', 'button', 'submit', 'reset', 'image', 'file', 'password'];
const DS_FILTER_ENTER_INPUTS = ['text', 'search', 'number', 'tel', 'email', 'url'];
const DS_FILTER_ENTRY = 'ds-filter-item, ds-search-row';

function dsFilterCollect(node, out) {
  for (const el of node.children) {
    if (el.hidden || el.classList.contains('ds-filter-item-label')) continue;
    if (typeof el.summaryText === 'string') {
      if (el.summaryText.trim()) out.push(el.summaryText.trim());
      continue;
    }
    if (el.hasAttribute('data-summary')) {
      if (el.getAttribute('data-summary').trim()) out.push(el.getAttribute('data-summary').trim());
      continue;
    }
    if (el instanceof HTMLInputElement) {
      if (DS_FILTER_SKIP_INPUTS.includes(el.type)) continue;
      if (el.type === 'checkbox' || el.type === 'radio') {
        const text = (el.labels?.[0]?.textContent ?? el.value).trim();
        if (el.checked && text) out.push(text);
      } else if (el.value.trim()) out.push(el.value.trim());
      continue;
    }
    if (el instanceof HTMLSelectElement) {
      for (const option of el.selectedOptions) if (option.value !== '' && option.textContent.trim()) out.push(option.textContent.trim());
      continue;
    }
    if (el instanceof HTMLTextAreaElement) {
      if (el.value.trim()) out.push(el.value.trim());
      continue;
    }
    dsFilterCollect(el, out);
  }
}

function dsFilterSummary(body) {
  const parts = [];
  for (const entry of body.querySelectorAll(DS_FILTER_ENTRY)) {
    if (entry.parentElement?.closest(DS_FILTER_ENTRY) || entry.closest('[hidden]') !== body.closest('[hidden]')) continue;
    const values = [];
    if (typeof entry.summaryText === 'string') {
      if (entry.summaryText.trim()) values.push(entry.summaryText.trim());
    } else dsFilterCollect(entry, values);
    if (!values.length) continue;
    const label = (entry.getAttribute('label') ?? '').trim();
    parts.push(label ? `${label}: ${values.join(' / ')}` : values.join(' / '));
  }
  return parts.join(' · ');
}

class DsFilterPanel extends HTMLElement {
  static get observedAttributes() {
    return ['title', 'heading', 'collapsed', 'dirty', 'search-label', 'reset-label', 'dirty-label', 'no-search', 'no-reset'];
  }

  constructor() {
    super();
    this.dsSummary = '';
    this.dsObserver = new MutationObserver(() => this.dsAdopt());
  }

  get collapsed() {
    return dsBoolAttr(this, 'collapsed');
  }
  set collapsed(v) {
    dsSetBoolAttr(this, 'collapsed', v);
  }
  get dirty() {
    return dsBoolAttr(this, 'dirty');
  }
  set dirty(v) {
    dsSetBoolAttr(this, 'dirty', v);
  }
  get summary() {
    return this.dsSummary;
  }
  set summary(v) {
    this.dsSummary = String(v ?? '');
    if (this.dsHead) this.dsSync();
  }
  get body() {
    return this.dsBody ?? null;
  }

  connectedCallback() {
    this.dsBuild();
    this.dsAdopt();
    this.dsObserver.observe(this, { childList: true });
    this.dsSync();
  }

  disconnectedCallback() {
    this.dsObserver.disconnect();
  }

  attributeChangedCallback() {
    if (this.dsHead) this.dsSync();
  }

  dsBuild() {
    if (this.dsHead && this.dsHead.parentNode === this && this.dsBody.parentNode === this) return;
    const stale = [...this.children].filter(el => ['ds-filter-head', 'ds-filter-summary', 'ds-filter-body'].some(c => el.classList.contains(c)));
    for (const el of stale) {
      if (el.classList.contains('ds-filter-head')) for (const kept of el.querySelectorAll('.ds-filter-slot > *')) this.appendChild(kept);
      if (el.classList.contains('ds-filter-body')) while (el.firstChild) this.appendChild(el.firstChild);
      el.remove();
    }
    const bodyId = dsUid('ds-filter');
    const head = document.createElement('div');
    head.className = 'ds-filter-head';
    head.innerHTML = `<button type="button" class="ds-filter-toggle" aria-controls="${bodyId}">${dsIcon('chevron-down')}<span class="ds-filter-title"></span></button><span class="ds-filter-dirty" role="status" hidden>${dsIcon('triangle-alert')}<span class="ds-filter-dirty-text"></span></span><div class="ds-filter-actions"><span class="ds-filter-slot"></span><span class="ds-filter-divider" aria-hidden="true" hidden></span><button type="button" class="ds-button ds-button-sm ds-filter-search">${dsIcon('search')}<span></span></button><button type="button" class="ds-button ds-button-secondary ds-button-sm ds-filter-reset">${dsIcon('rotate-ccw')}<span></span></button></div>`;
    const summary = document.createElement('div');
    summary.className = 'ds-filter-summary';
    summary.hidden = true;
    const body = document.createElement('div');
    body.className = 'ds-filter-body';
    body.id = bodyId;
    this.dsHead = head;
    this.dsSummaryEl = summary;
    this.dsBody = body;
    this.dsSlot = head.querySelector('.ds-filter-slot');
    head.querySelector('.ds-filter-toggle').addEventListener('click', () => this.dsToggle());
    head.querySelector('.ds-filter-search').addEventListener('click', () => this.dsSearch());
    head.querySelector('.ds-filter-reset').addEventListener('click', () => dsEmit(this, 'reset', {}));
    body.addEventListener('keydown', e => this.dsOnKey(e));
    body.addEventListener('input', () => this.dsTouch());
    body.addEventListener('change', () => this.dsTouch());
    this.prepend(head, summary, body);
  }

  dsAdopt() {
    if (!this.dsBody) return;
    let moved = false;
    for (const node of [...this.childNodes]) {
      if (node === this.dsHead || node === this.dsSummaryEl || node === this.dsBody) continue;
      if (node.nodeType === 1 && node.getAttribute('data-slot') === 'actions') this.dsSlot.appendChild(node);
      else this.dsBody.appendChild(node);
      moved = true;
    }
    if (moved) this.dsSync();
  }

  dsSync() {
    const labels = dsFilterLabelsOf(this);
    const head = this.dsHead;
    const collapsed = this.collapsed;
    const toggle = head.querySelector('.ds-filter-toggle');
    head.querySelector('.ds-filter-title').textContent = this.getAttribute('heading') || this.getAttribute('title') || labels.title;
    toggle.setAttribute('aria-expanded', String(!collapsed));
    this.dsBody.hidden = collapsed;
    const dirty = head.querySelector('.ds-filter-dirty');
    dirty.hidden = !this.dirty;
    head.querySelector('.ds-filter-dirty-text').textContent = this.dirty ? this.getAttribute('dirty-label') || labels.dirty : '';
    const search = head.querySelector('.ds-filter-search');
    const reset = head.querySelector('.ds-filter-reset');
    search.hidden = dsBoolAttr(this, 'no-search');
    reset.hidden = dsBoolAttr(this, 'no-reset');
    search.lastElementChild.textContent = this.getAttribute('search-label') || labels.search;
    reset.lastElementChild.textContent = this.getAttribute('reset-label') || labels.reset;
    head.querySelector('.ds-filter-divider').hidden = !this.dsSlot.childElementCount || (search.hidden && reset.hidden);
    const text = collapsed ? this.dsSummary || dsFilterSummary(this.dsBody) : '';
    this.dsSummaryEl.textContent = text;
    this.dsSummaryEl.hidden = !text;
    if (text) this.dsSummaryEl.setAttribute('title', text);
    else this.dsSummaryEl.removeAttribute('title');
  }

  refreshSummary() {
    if (this.dsHead) this.dsSync();
  }

  dsToggle() {
    this.collapsed = !this.collapsed;
    dsEmit(this, 'toggle', { collapsed: this.collapsed });
  }

  dsSearch() {
    const proceed = dsEmit(this, 'search', {});
    if (proceed && dsBoolAttr(this, 'track-dirty')) this.dirty = false;
  }

  dsTouch() {
    if (dsBoolAttr(this, 'track-dirty')) this.dirty = true;
  }

  dsOnKey(e) {
    if (e.key !== 'Enter' || e.isComposing || e.defaultPrevented || dsBoolAttr(this, 'no-search')) return;
    const target = e.target;
    if (!(target instanceof HTMLInputElement) || target.readOnly || !DS_FILTER_ENTER_INPUTS.includes(target.type)) return;
    if (target.getAttribute('role') === 'combobox' || target.getAttribute('aria-expanded') === 'true') return;
    e.preventDefault();
    this.dsSearch();
  }
}

class DsFilterGroup extends HTMLElement {
  static get observedAttributes() {
    return ['columns'];
  }

  connectedCallback() {
    this.dsSync();
  }

  attributeChangedCallback() {
    this.dsSync();
  }

  dsSync() {
    const columns = Number.parseInt(this.getAttribute('columns') ?? '', 10);
    if (columns >= 1 && columns <= 12) this.style.setProperty('--ds-filter-group-columns', String(columns));
    else this.style.removeProperty('--ds-filter-group-columns');
  }
}

class DsFilterItem extends HTMLElement {
  static get observedAttributes() {
    return ['label', 'span', 'required'];
  }

  connectedCallback() {
    this.dsSync();
  }

  attributeChangedCallback() {
    if (this.isConnected) this.dsSync();
  }

  dsSync() {
    const text = this.getAttribute('label') ?? '';
    let label = [...this.children].find(el => el.classList.contains('ds-filter-item-label'));
    if (label && label !== this.dsLabel) {
      label.remove();
      label = null;
    }
    if (!text) {
      this.dsLabel?.remove();
      if (this.getAttribute('aria-labelledby') === this.dsLabel?.id) this.removeAttribute('aria-labelledby');
      if (this.dsOwnRole) this.removeAttribute('role');
    } else {
      if (!this.dsLabel) {
        this.dsLabel = document.createElement('div');
        this.dsLabel.className = 'ds-filter-item-label';
        this.dsLabel.id = dsUid('ds-filter-label');
        this.dsLabel.addEventListener('click', () => this.dsFocusControl());
      }
      if (this.firstChild !== this.dsLabel) this.prepend(this.dsLabel);
      this.dsLabel.innerHTML = `${dsEscape(text)}${dsBoolAttr(this, 'required') ? '<span class="ds-filter-item-required" aria-hidden="true">*</span>' : ''}`;
      if (!this.hasAttribute('role')) {
        this.setAttribute('role', 'group');
        this.dsOwnRole = true;
      }
      if (!this.hasAttribute('aria-labelledby')) this.setAttribute('aria-labelledby', this.dsLabel.id);
    }
    const span = Number.parseInt(this.getAttribute('span') ?? '', 10);
    if (span > 1 && span <= 12) this.style.setProperty('--ds-filter-item-span', String(span));
    else this.style.removeProperty('--ds-filter-item-span');
  }

  dsFocusControl() {
    const control = [...this.querySelectorAll('input:not([type="hidden"]), select, textarea, button')].find(el => !el.disabled && !this.dsLabel.contains(el));
    control?.focus();
  }
}

class DsSearchRow extends HTMLElement {
  static get observedAttributes() {
    return ['label', 'value', 'count', 'placeholder', 'disabled', 'manageable'];
  }

  constructor() {
    super();
    this.dsBuilt = false;
  }

  get value() {
    return this.getAttribute('value') ?? '';
  }
  set value(v) {
    if (v) this.setAttribute('value', v);
    else this.removeAttribute('value');
  }
  get count() {
    const n = Number.parseInt(this.getAttribute('count') ?? '', 10);
    return n > 0 ? n : 0;
  }
  set count(v) {
    if (v > 0) this.setAttribute('count', String(v));
    else this.removeAttribute('count');
  }
  get disabled() {
    return dsBoolAttr(this, 'disabled');
  }
  set disabled(v) {
    dsSetBoolAttr(this, 'disabled', v);
  }
  get summaryText() {
    return this.value;
  }

  connectedCallback() {
    if (!this.dsBuilt) this.dsBuild();
    this.dsSync();
  }

  attributeChangedCallback() {
    if (this.dsBuilt) this.dsSync();
  }

  dsBuild() {
    this.dsBuilt = true;
    const inputId = dsUid('ds-search-row');
    this.innerHTML = `<label class="ds-search-row-label" for="${inputId}" hidden></label><div class="ds-search-row-box"><input class="ds-search-row-input" id="${inputId}" type="text" readonly /><button type="button" class="ds-search-row-button" data-act="lookup">${dsIcon('search')}</button><span class="ds-search-row-count"></span><button type="button" class="ds-search-row-button" data-act="clear">${dsIcon('x')}</button><button type="button" class="ds-search-row-button" data-act="manage" hidden>${dsIcon('sliders-horizontal')}</button></div>`;
    this.dsInput = this.querySelector('.ds-search-row-input');
    this.addEventListener('click', e => {
      const button = e.target instanceof Element ? e.target.closest('.ds-search-row-button') : null;
      if (button && !button.disabled && this.contains(button)) dsEmit(this, button.dataset.act, { value: this.value, count: this.count });
    });
    this.dsInput.addEventListener('keydown', e => {
      if (e.key !== 'Enter' || e.isComposing || this.disabled) return;
      e.preventDefault();
      dsEmit(this, 'lookup', { value: this.value, count: this.count });
    });
  }

  dsSync() {
    const labels = dsFilterLabelsOf(this);
    const text = this.getAttribute('label') ?? '';
    const label = this.querySelector('.ds-search-row-label');
    const count = this.count;
    const managed = dsBoolAttr(this, 'manageable') && count > 0;
    const disabled = this.disabled;
    label.textContent = text;
    label.hidden = !text;
    this.dsInput.value = this.value;
    this.dsInput.placeholder = this.getAttribute('placeholder') || labels.pick;
    this.dsInput.disabled = disabled;
    if (this.value) this.dsInput.setAttribute('title', this.value);
    else this.dsInput.removeAttribute('title');
    const badge = this.querySelector('.ds-search-row-count');
    badge.textContent = String(count);
    badge.setAttribute('aria-label', `${labels.count} ${count}`);
    badge.toggleAttribute('data-active', count > 0);
    for (const button of this.querySelectorAll('.ds-search-row-button')) {
      const act = button.dataset.act;
      button.setAttribute('aria-label', text ? `${text} ${labels[act]}` : labels[act]);
      button.title = labels[act];
      if (act === 'manage') button.hidden = !managed;
      if (act === 'clear') button.hidden = managed;
      button.disabled = disabled || (act === 'clear' && !this.value && !count);
    }
  }
}

dsDefine('ds-filter-panel', DsFilterPanel);
dsDefine('ds-filter-group', DsFilterGroup);
dsDefine('ds-filter-item', DsFilterItem);
dsDefine('ds-search-row', DsSearchRow);

const DS_GRID_TONES = ['total', 'subtotal', 'success', 'warning', 'danger', 'info'];
const DS_GRID_SCALES = {
  unit: { divisor: 1, suffix: '', decimals: null },
  k: { divisor: 1000, suffix: 'K', decimals: 1 },
  m: { divisor: 1000000, suffix: 'M', decimals: 2 },
};
const DS_GRID_OVERSCAN = 8;
const DS_GRID_LABEL = {
  copy: '복사',
  copyHeaders: '머리글 포함 복사',
  csv: 'CSV 내보내기',
  xlsx: 'Excel 내보내기',
  scale: '숫자 단위',
  paren: '음수를 괄호로',
  hideZero: '0 감추기',
  empty: '표시할 데이터가 없습니다',
  loading: '불러오는 중',
  cells: '셀',
  numeric: '숫자',
  sum: '합계',
  avg: '평균',
  selectAll: '전체 선택',
  selectRow: '행 선택',
  pinLeft: '왼쪽에 고정',
  pinRight: '오른쪽에 고정',
  unpin: '고정 해제',
  hide: '열 숨기기',
  showAll: '모든 열 보이기',
  fit: '폭 자동 맞춤',
  reset: '열 초기화',
  first: '첫 페이지',
  prev: '이전 페이지',
  next: '다음 페이지',
  last: '마지막 페이지',
  total: '총',
  unit: '건',
  pager: '페이지',
  sort: '정렬',
};

function dsGridToNumber(value) {
  if (typeof value === 'number') return Number.isFinite(value) ? value : null;
  if (typeof value !== 'string') return null;
  const text = value.replace(/,/g, '').trim();
  if (text === '') return null;
  const n = Number(text);
  return Number.isFinite(n) ? n : null;
}

const dsGridNumberDefaults = () => ({ scale: 'unit', parenNegative: false, hideZero: false });

function dsGridFormatNumber(value, options, decimals = 0, unit = 1) {
  const o = { ...dsGridNumberDefaults(), ...options };
  if (value === 0 && o.hideZero) return '';
  const spec = DS_GRID_SCALES[o.scale] ?? DS_GRID_SCALES.unit;
  const scaled = spec.divisor === 1 ? value : (value * unit) / spec.divisor;
  const fraction = spec.decimals ?? decimals;
  const body = Math.abs(scaled).toLocaleString('en-US', { minimumFractionDigits: fraction, maximumFractionDigits: fraction }) + spec.suffix;
  if (scaled < 0) return o.parenNegative ? `(${body})` : `-${body}`;
  return body;
}

function dsGridDateValue(value) {
  if (value instanceof Date) return value.getTime();
  if (value == null || value === '') return NaN;
  if (typeof value === 'number') return value;
  return Date.parse(String(value));
}

function dsGridFormatDate(value, withTime) {
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value) && !withTime) return value;
  const time = dsGridDateValue(value);
  if (Number.isNaN(time)) return String(value ?? '');
  const d = new Date(time);
  const p = n => String(n).padStart(2, '0');
  const day = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
  return withTime ? `${day} ${p(d.getHours())}:${p(d.getMinutes())}` : day;
}

const dsGridSame = (a, b) => a === b || ((a == null || a === '') && (b == null || b === ''));

const dsGridPx = value => {
  if (typeof value === 'number') return Number.isFinite(value) ? value : null;
  const n = parseFloat(value);
  return Number.isFinite(n) ? n : null;
};

function dsGridLeaf(def, index) {
  const type = def.type ?? 'text';
  const numeric = type === 'number' || ['number', 'percent', 'currency'].includes(def.format);
  return {
    def,
    index,
    key: def.key ?? `c${index}`,
    label: String(def.label ?? ''),
    title: String(def.label ?? ''),
    type,
    numeric,
    align: def.align ?? (numeric ? 'right' : type === 'checkbox' ? 'center' : 'left'),
    fixedWidth: dsGridPx(def.width),
    minWidth: dsGridPx(def.minWidth) ?? 40,
    width: 0,
    left: 0,
    pin: null,
    edge: null,
    style: '',
  };
}

function dsGridCellText(col, row, options) {
  const def = col.def;
  const value = row?.[col.key];
  if (typeof def.format === 'function') return String(def.format(value, row) ?? '');
  if (col.type === 'checkbox') return value ? 'Y' : '';
  if (value == null || value === '') return '';
  if (col.type === 'date') return dsGridFormatDate(value, def.format === 'datetime');
  if (!col.numeric) return String(value);
  const n = dsGridToNumber(value);
  if (n === null) return String(value);
  if (def.format === 'percent') {
    const o = { ...dsGridNumberDefaults(), ...options };
    if (n === 0 && o.hideZero) return '';
    const fraction = def.decimals ?? 1;
    const body = Math.abs(n).toLocaleString('en-US', { minimumFractionDigits: fraction, maximumFractionDigits: fraction }) + '%';
    return n < 0 ? (o.parenNegative ? `(${body})` : `-${body}`) : body;
  }
  const text = dsGridFormatNumber(n, options, def.decimals ?? 0, def.unit ?? 1);
  if (def.format === 'currency' && text) return text.replace(/^([(-]?)/, `$1${def.currency ?? '₩'}`);
  return text;
}

function dsGridStripHtml(html) {
  const holder = document.createElement('template');
  holder.innerHTML = String(html ?? '');
  return (holder.content.textContent ?? '').replace(/\s+/g, ' ').trim();
}

class DsGridSelection {
  constructor() {
    this.anchor = null;
    this.head = null;
    this.dragging = false;
  }

  get range() {
    if (!this.anchor || !this.head) return null;
    return {
      rowFrom: Math.min(this.anchor.row, this.head.row),
      rowTo: Math.max(this.anchor.row, this.head.row),
      colFrom: Math.min(this.anchor.col, this.head.col),
      colTo: Math.max(this.anchor.col, this.head.col),
    };
  }

  get count() {
    const r = this.range;
    return r ? (r.rowTo - r.rowFrom + 1) * (r.colTo - r.colFrom + 1) : 0;
  }

  begin(row, col, drag = false) {
    this.anchor = { row, col };
    this.head = { row, col };
    this.dragging = drag;
  }

  extend(row, col) {
    if (!this.anchor) this.anchor = { row, col };
    this.head = { row, col };
  }

  contains(row, col) {
    const r = this.range;
    return !!r && row >= r.rowFrom && row <= r.rowTo && col >= r.colFrom && col <= r.colTo;
  }

  ensure(row, col) {
    if (!this.contains(row, col)) this.begin(row, col);
  }

  clear() {
    this.anchor = null;
    this.head = null;
    this.dragging = false;
  }
}

const dsGridDelimited = (matrix, separator, pattern) =>
  matrix
    .map(cells =>
      cells
        .map(cell => {
          const text = String(cell ?? '');
          return pattern.test(text) ? `"${text.replace(/"/g, '""')}"` : text;
        })
        .join(separator),
    )
    .join('\r\n');

const dsGridTsv = matrix => dsGridDelimited(matrix, '\t', /[\t\r\n"]/);
const dsGridCsv = matrix => dsGridDelimited(matrix, ',', /[",\r\n]/);

async function dsGridWriteClipboard(text) {
  if (navigator.clipboard?.writeText) {
    const wait = new Promise(resolve => setTimeout(() => resolve(false), 800));
    const write = navigator.clipboard.writeText(text).then(
      () => true,
      () => false,
    );
    if (await Promise.race([write, wait])) return true;
  }
  try {
    const active = document.activeElement;
    const area = document.createElement('textarea');
    area.value = text;
    area.setAttribute('readonly', '');
    area.className = 'ds-grid-clip';
    document.body.appendChild(area);
    area.select();
    const ok = document.execCommand('copy');
    area.remove();
    active?.focus?.({ preventScroll: true });
    return ok;
  } catch {
    return false;
  }
}

let dsGridCrcTable = null;

function dsGridCrc32(bytes) {
  if (!dsGridCrcTable) {
    dsGridCrcTable = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let c = n;
      for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
      dsGridCrcTable[n] = c >>> 0;
    }
  }
  let crc = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) crc = dsGridCrcTable[(crc ^ bytes[i]) & 0xff] ^ (crc >>> 8);
  return (crc ^ 0xffffffff) >>> 0;
}

function dsGridZip(files) {
  const encoder = new TextEncoder();
  const now = new Date();
  const time = (now.getHours() << 11) | (now.getMinutes() << 5) | (now.getSeconds() >> 1);
  const date = ((Math.max(1980, now.getFullYear()) - 1980) << 9) | ((now.getMonth() + 1) << 5) | now.getDate();
  const parts = [];
  const central = [];
  let offset = 0;
  for (const file of files) {
    const name = encoder.encode(file.name);
    const data = typeof file.data === 'string' ? encoder.encode(file.data) : file.data;
    const crc = dsGridCrc32(data);
    const local = new Uint8Array(30 + name.length);
    const lv = new DataView(local.buffer);
    lv.setUint32(0, 0x04034b50, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(6, 0x0800, true);
    lv.setUint16(8, 0, true);
    lv.setUint16(10, time, true);
    lv.setUint16(12, date, true);
    lv.setUint32(14, crc, true);
    lv.setUint32(18, data.length, true);
    lv.setUint32(22, data.length, true);
    lv.setUint16(26, name.length, true);
    lv.setUint16(28, 0, true);
    local.set(name, 30);
    const entry = new Uint8Array(46 + name.length);
    const cv = new DataView(entry.buffer);
    cv.setUint32(0, 0x02014b50, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint16(8, 0x0800, true);
    cv.setUint16(10, 0, true);
    cv.setUint16(12, time, true);
    cv.setUint16(14, date, true);
    cv.setUint32(16, crc, true);
    cv.setUint32(20, data.length, true);
    cv.setUint32(24, data.length, true);
    cv.setUint16(28, name.length, true);
    cv.setUint32(42, offset, true);
    entry.set(name, 46);
    parts.push(local, data);
    central.push(entry);
    offset += local.length + data.length;
  }
  const centralSize = central.reduce((sum, c) => sum + c.length, 0);
  const end = new Uint8Array(22);
  const ev = new DataView(end.buffer);
  ev.setUint32(0, 0x06054b50, true);
  ev.setUint16(8, files.length, true);
  ev.setUint16(10, files.length, true);
  ev.setUint32(12, centralSize, true);
  ev.setUint32(16, offset, true);
  const all = [...parts, ...central, end];
  const out = new Uint8Array(all.reduce((sum, p) => sum + p.length, 0));
  let at = 0;
  for (const part of all) {
    out.set(part, at);
    at += part.length;
  }
  return out;
}

const dsGridXml = value =>
  String(value ?? '')
    .replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f￾￿]/g, '')
    .replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);

function dsGridColName(index) {
  let n = index + 1;
  let name = '';
  while (n > 0) {
    const rest = (n - 1) % 26;
    name = String.fromCharCode(65 + rest) + name;
    n = Math.floor((n - 1) / 26);
  }
  return name;
}

function dsGridXlsx(sheet) {
  const headers = sheet.headers ?? [];
  const rows = sheet.rows ?? [];
  const merges = sheet.merges ?? [];
  const widths = sheet.widths ?? [];
  const name = (String(sheet.name ?? 'Sheet1').replace(/[\[\]:*?/\\]/g, ' ').trim() || 'Sheet1').slice(0, 31);
  const ref = (r, c) => `${dsGridColName(c)}${r + 1}`;
  const text = (r, c, v, s) => `<c r="${ref(r, c)}" t="inlineStr"${s ? ` s="${s}"` : ''}><is><t xml:space="preserve">${dsGridXml(v)}</t></is></c>`;
  const lines = [];
  headers.forEach((cells, r) => {
    lines.push(`<row r="${r + 1}">${cells.map((v, c) => (v == null || v === '' ? `<c r="${ref(r, c)}" s="1"/>` : text(r, c, v, 1))).join('')}</row>`);
  });
  rows.forEach((cells, i) => {
    const r = headers.length + i;
    const body = cells
      .map((v, c) => {
        if (v == null || v === '') return '';
        if (typeof v === 'number' && Number.isFinite(v)) return `<c r="${ref(r, c)}" s="${Number.isInteger(v) ? 2 : 3}"><v>${v}</v></c>`;
        return text(r, c, v, 0);
      })
      .join('');
    lines.push(`<row r="${r + 1}">${body}</row>`);
  });
  const main = 'http://schemas.openxmlformats.org/spreadsheetml/2006/main';
  const rel = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
  const pkg = 'http://schemas.openxmlformats.org/package/2006';
  const head = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n';
  const pane = headers.length ? `<pane ySplit="${headers.length}" topLeftCell="A${headers.length + 1}" activePane="bottomLeft" state="frozen"/>` : '';
  const cols = widths.length ? `<cols>${widths.map((w, i) => `<col min="${i + 1}" max="${i + 1}" width="${Math.max(4, Math.round((w / 7) * 10) / 10)}" customWidth="1"/>`).join('')}</cols>` : '';
  const merged = merges.length
    ? `<mergeCells count="${merges.length}">${merges.map(m => `<mergeCell ref="${ref(m.row, m.col)}:${ref(m.row + m.rowspan - 1, m.col + m.colspan - 1)}"/>`).join('')}</mergeCells>`
    : '';
  const sheetXml = `${head}<worksheet xmlns="${main}"><sheetViews><sheetView workbookViewId="0">${pane}</sheetView></sheetViews><sheetFormatPr defaultRowHeight="15"/>${cols}<sheetData>${lines.join('')}</sheetData>${merged}</worksheet>`;
  const side = '<left style="thin"/><right style="thin"/><top style="thin"/><bottom style="thin"/><diagonal/>';
  const styles = `${head}<styleSheet xmlns="${main}"><fonts count="2"><font><sz val="10"/><name val="Arial"/></font><font><b/><sz val="10"/><name val="Arial"/></font></fonts><fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills><borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border><border>${side}</border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="4"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf><xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="4" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs></styleSheet>`;
  return dsGridZip([
    {
      name: '[Content_Types].xml',
      data: `${head}<Types xmlns="${pkg}/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>`,
    },
    { name: '_rels/.rels', data: `${head}<Relationships xmlns="${pkg}/relationships"><Relationship Id="rId1" Type="${rel}/officeDocument" Target="xl/workbook.xml"/></Relationships>` },
    { name: 'xl/workbook.xml', data: `${head}<workbook xmlns="${main}" xmlns:r="${rel}"><sheets><sheet name="${dsGridXml(name)}" sheetId="1" r:id="rId1"/></sheets></workbook>` },
    {
      name: 'xl/_rels/workbook.xml.rels',
      data: `${head}<Relationships xmlns="${pkg}/relationships"><Relationship Id="rId1" Type="${rel}/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="${rel}/styles" Target="styles.xml"/></Relationships>`,
    },
    { name: 'xl/styles.xml', data: styles },
    { name: 'xl/worksheets/sheet1.xml', data: sheetXml },
  ]);
}

function dsGridDownload(data, filename, type) {
  const url = URL.createObjectURL(new Blob([data], { type }));
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

let dsGridCanvas = null;
let dsGridCanvasFont = '';

function dsGridTextWidth(text, font) {
  if (dsGridCanvas === null) dsGridCanvas = document.createElement('canvas').getContext('2d') ?? false;
  if (!dsGridCanvas) return String(text).length * 7;
  if (dsGridCanvasFont !== font) {
    dsGridCanvas.font = font;
    dsGridCanvasFont = font;
  }
  return dsGridCanvas.measureText(String(text)).width;
}

function dsGridTree(defs, keep) {
  return (Array.isArray(defs) ? defs : [])
    .filter(d => d && (!keep || keep(d)))
    .map(d => ({ def: d, children: Array.isArray(d.children) && d.children.length ? dsGridTree(d.children, keep) : null }))
    .filter(n => !n.children || n.children.length);
}

function dsGridHeader(nodes) {
  const depthOf = n => (n.children ? 1 + Math.max(...n.children.map(depthOf)) : 1);
  const depth = nodes.length ? Math.max(...nodes.map(depthOf)) : 1;
  const cells = [];
  const leaves = [];
  const walk = (node, level, top) => {
    const label = String(node.def.label ?? '');
    if (node.children) {
      const start = leaves.length;
      node.children.forEach(kid => walk(kid, level + 1, top));
      cells.push({ label, row: level, col: start, colspan: leaves.length - start, rowspan: 1, def: node.def, leaf: null, top });
    } else {
      cells.push({ label, row: level, col: leaves.length, colspan: 1, rowspan: depth - level, def: node.def, leaf: leaves.length, top });
      leaves.push({ def: node.def, top });
    }
  };
  nodes.forEach(node => walk(node, 0, node));
  return { cells, leaves, depth };
}

function dsGridNumberPanel(options, onChange) {
  let current = { ...dsGridNumberDefaults(), ...options };
  const root = document.createElement('div');
  root.className = 'ds-grid-numfmt';
  const segment = (value, label) => `<button type="button" class="ds-segment" data-scale="${value}" aria-pressed="${current.scale === value}">${label}</button>`;
  const check = (name, label) => `<label class="ds-check"><input type="checkbox" class="ds-checkbox" data-opt="${name}"${current[name] ? ' checked' : ''} /><span>${dsEscape(label)}</span></label>`;
  root.innerHTML = `<div class="ds-grid-numfmt-row"><span class="ds-grid-numfmt-label">${dsEscape(DS_GRID_LABEL.scale)}</span><div class="ds-segmented" role="group" aria-label="${dsEscape(DS_GRID_LABEL.scale)}">${segment('unit', '1')}${segment('k', 'K')}${segment('m', 'M')}</div></div>${check('parenNegative', DS_GRID_LABEL.paren)}${check('hideZero', DS_GRID_LABEL.hideZero)}`;
  root.addEventListener('click', e => {
    const button = e.target.closest('[data-scale]');
    if (!button) return;
    current = { ...current, scale: button.dataset.scale };
    for (const b of root.querySelectorAll('[data-scale]')) b.setAttribute('aria-pressed', String(b === button));
    onChange({ ...current });
  });
  root.addEventListener('change', e => {
    const input = e.target.closest('[data-opt]');
    if (!input) return;
    e.stopPropagation();
    current = { ...current, [input.dataset.opt]: input.checked };
    onChange({ ...current });
  });
  return root;
}

class DsGridMenu {
  constructor(host) {
    this.host = host;
    this.popover = null;
  }

  get isOpen() {
    return !!this.popover;
  }

  open(x, y, items) {
    this.close();
    const anchor = document.createElement('span');
    anchor.className = 'ds-grid-menu-anchor';
    anchor.style.left = `${x}px`;
    anchor.style.top = `${y}px`;
    this.host.appendChild(anchor);
    const panel = document.createElement('div');
    panel.className = 'ds-grid-menu';
    panel.setAttribute('role', 'menu');
    panel.tabIndex = -1;
    for (const item of items) {
      if (item.separator) {
        const line = document.createElement('div');
        line.className = 'ds-grid-menu-sep';
        line.setAttribute('role', 'separator');
        panel.appendChild(line);
      } else if (item.element) {
        panel.appendChild(item.element);
      } else {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'ds-grid-menu-item';
        button.setAttribute('role', 'menuitem');
        button.disabled = !!item.disabled;
        button.innerHTML = `${item.icon ?? ''}<span class="ds-grid-menu-label">${dsEscape(item.label)}</span>${item.hint ? `<span class="ds-grid-menu-hint">${dsEscape(item.hint)}</span>` : ''}`;
        button.addEventListener('click', () => {
          this.close();
          item.action?.();
        });
        panel.appendChild(button);
      }
    }
    panel.addEventListener('keydown', e => {
      const list = [...panel.querySelectorAll('.ds-grid-menu-item:not(:disabled)')];
      const at = list.indexOf(document.activeElement);
      if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
        e.preventDefault();
        if (!list.length) return;
        const step = e.key === 'ArrowDown' ? 1 : -1;
        list[(at + step + list.length) % list.length].focus();
      } else if (e.key === 'Home' || e.key === 'End') {
        e.preventDefault();
        list[e.key === 'Home' ? 0 : list.length - 1]?.focus();
      } else if (e.key === 'Escape' || e.key === 'Tab') {
        e.preventDefault();
        this.close();
        this.host._viewport?.focus({ preventScroll: true });
      }
    });
    this.popover = new DsPopover(anchor, panel, {
      matchWidth: false,
      gap: 0,
      onClose: () => {
        anchor.remove();
        this.popover = null;
      },
    });
    this.popover.open();
    (panel.querySelector('.ds-grid-menu-item:not(:disabled)') ?? panel).focus({ preventScroll: true });
    this.panel = panel;
  }

  close() {
    this.popover?.close();
  }
}

class DsGridBase extends HTMLElement {
  constructor() {
    super();
    this._uid = dsUid('dsg');
    this._px = 'ds-grid';
    this._rows = [];
    this._view = [];
    this._bodyCount = 0;
    this._leaves = [];
    this._headCells = [];
    this._depth = 1;
    this._info = { leftW: 0, rightW: 0, headH: 0, footH: 0 };
    this._numberOptions = dsGridNumberDefaults();
    this._sel = new DsGridSelection();
    this._widths = new Map();
    this._autoWidths = new Map();
    this._baseline = new WeakMap();
    this._metrics = { row: 0, head: 0, check: 0, padX: 0, font: '', headFont: '' };
    this._win = { start: 0, end: 0 };
    this._edit = null;
    this._built = false;
    this._pending = false;
    this._size = { w: -1, h: -1 };
    this._menu = new DsGridMenu(this);
    this._off = [];
  }

  connectedCallback() {
    if (!this.hasAttribute('data-density')) this.setAttribute('data-density', 'compact');
    for (const name of this._upgradable()) {
      if (Object.prototype.hasOwnProperty.call(this, name)) {
        const value = this[name];
        delete this[name];
        this[name] = value;
      }
    }
    if (!this._built) {
      this._build();
      this._built = true;
    }
    this._applyHeight();
    this._listen();
    this._render();
  }

  disconnectedCallback() {
    for (const off of this._off) off();
    this._off = [];
    this._ro?.disconnect();
    this._ro = null;
    this._menu.close();
    this._edit = null;
  }

  attributeChangedCallback(name, old, value) {
    if (old === value) return;
    if (name === 'height') this._applyHeight();
    this._invalidate();
  }

  _upgradable() {
    return ['rows', 'numberOptions', 'rowClass', 'isCellChanged', 'cellTone', 'suppressColumns'];
  }

  _applyHeight() {
    const value = this.getAttribute('height');
    if (value == null || value === '') return;
    this.style.height = /^\d+(\.\d+)?$/.test(value.trim()) ? `${value.trim()}px` : value;
  }

  _listen() {
    const vp = this._viewport;
    const on = (target, type, fn, options) => {
      target.addEventListener(type, fn, options);
      this._off.push(() => target.removeEventListener(type, fn, options));
    };
    on(vp, 'scroll', () => this._onScroll(), { passive: true });
    on(window, 'scroll', e => e.target !== vp && this._onScroll(), { passive: true, capture: true });
    on(this, 'mousedown', e => this._onMouseDown(e));
    on(this, 'mouseover', e => this._onMouseOver(e));
    on(this, 'mouseleave', e => this._onMouseLeave(e));
    on(document, 'mouseup', () => {
      this._sel.dragging = false;
    });
    on(this, 'click', e => this._onClick(e));
    on(this, 'dblclick', e => this._onDblClick(e));
    on(this, 'contextmenu', e => this._onContextMenu(e));
    on(this, 'change', e => this._onChange(e));
    on(this, 'select', e => !(e instanceof CustomEvent) && e.stopPropagation(), true);
    on(vp, 'keydown', e => this._onKeyDown(e));
    this._ro = new ResizeObserver(() => {
      if (vp.clientWidth === this._size.w && vp.clientHeight === this._size.h) return;
      this._render();
    });
    this._ro.observe(vp);
  }

  get rows() {
    return this._rows;
  }

  set rows(value) {
    this._rows = Array.isArray(value) ? value : [];
    for (const row of this._rows) if (row && typeof row === 'object' && !this._baseline.has(row)) this._baseline.set(row, { ...row });
    this._autoWidths.clear();
    this._sel.clear();
    this._rowsChanged();
    this._invalidate();
  }

  _rowsChanged() {}

  get numberOptions() {
    return { ...this._numberOptions };
  }

  set numberOptions(value) {
    this._numberOptions = { ...dsGridNumberDefaults(), ...value };
    this._invalidate();
  }

  _setNumberOptions(value) {
    this._numberOptions = { ...dsGridNumberDefaults(), ...value };
    this._render();
    dsEmit(this, 'number-format', { options: this.numberOptions });
  }

  resetChanges() {
    this._baseline = new WeakMap();
    for (const row of this._rows) if (row && typeof row === 'object') this._baseline.set(row, { ...row });
    this._invalidate();
  }

  refresh() {
    this._autoWidths.clear();
    this._render();
  }

  _invalidate() {
    if (!this.isConnected || !this._built || this._pending) return;
    this._pending = true;
    queueMicrotask(() => this._pending && this._render());
  }

  _flush() {
    if (this._pending) this._render();
  }

  _render() {
    this._pending = false;
    if (!this.isConnected || !this._built) return;
    if (this._edit) this._applyEdit();
    this._measure();
    this._model();
    const head = this._sel.head;
    const anchor = this._sel.anchor;
    const rows = this._view.length;
    const cols = this._leaves.length;
    if (head && (head.row >= rows || head.col >= cols || anchor.row >= rows || anchor.col >= cols)) this._sel.clear();
    this._draw();
    this._renderRows();
    this._overlays();
    this._size = { w: this._viewport.clientWidth, h: this._viewport.clientHeight };
    this._edges();
  }

  _measure() {
    const pick = name => this._probe.querySelector(`[data-m="${name}"]`);
    const size = (el, prop) => (el ? parseFloat(getComputedStyle(el)[prop]) || 0 : 0);
    const cell = pick('cell');
    const cs = cell ? getComputedStyle(cell) : null;
    const hs = pick('head') ? getComputedStyle(pick('head')) : null;
    const font = s => (s ? `${s.fontStyle} ${s.fontWeight} ${s.fontSize} ${s.fontFamily}` : '');
    this._metrics = {
      row: size(pick('row'), 'height'),
      head: size(pick('head'), 'height'),
      check: size(pick('check'), 'width'),
      padX: cs ? (parseFloat(cs.paddingLeft) || 0) + (parseFloat(cs.paddingRight) || 0) : 0,
      icon: cs ? parseFloat(cs.fontSize) * 1.5 || 0 : 0,
      font: font(cs),
      headFont: font(hs),
    };
  }

  _probeHtml() {
    const px = this._px;
    return `<div class="${px}-probe" aria-hidden="true"><div class="${px}-row" data-m="row"><div class="${px}-cell" data-m="cell"></div></div><div class="${px}-hcell" data-m="head"></div><div class="${px}-check" data-m="check"></div></div>`;
  }

  _titles() {
    for (const col of this._leaves) {
      col.title = this._headCells
        .filter(c => c.col <= col.index && c.col + c.colspan > col.index)
        .sort((a, b) => a.row - b.row)
        .map(c => c.label)
        .filter(Boolean)
        .join(' ');
    }
  }

  _contentWidth(col, limit) {
    const m = this._metrics;
    let max = dsGridTextWidth(col.label, m.headFont) + m.icon;
    if (col.type === 'checkbox') return Math.ceil(Math.max(max, m.check) + m.padX + 2);
    const rows = this._sampleRows(limit);
    for (const row of rows) {
      const text = this._plainText(col, row);
      if (text) max = Math.max(max, dsGridTextWidth(text, m.font));
    }
    return Math.ceil(max + m.padX + 2);
  }

  _sampleRows(limit) {
    return this._rows.slice(0, limit);
  }

  _resolveWidths(space) {
    for (const col of this._leaves) {
      const user = this._widths.get(col.key);
      col.flexible = user == null && col.fixedWidth == null;
      if (user != null) col.width = user;
      else if (col.fixedWidth != null) col.width = col.fixedWidth;
      else {
        if (!this._autoWidths.has(col.key)) this._autoWidths.set(col.key, Math.min(320, Math.max(col.minWidth, this._contentWidth(col, 60))));
        col.width = this._autoWidths.get(col.key);
      }
      col.width = Math.max(col.minWidth, Math.round(col.width));
    }
    const flex = this._leaves.filter(c => c.flexible);
    const total = this._leaves.reduce((sum, c) => sum + c.width, 0);
    if (!flex.length || total >= space) return;
    const add = Math.floor((space - total) / flex.length);
    flex.forEach(c => (c.width += add));
    flex[flex.length - 1].width += space - total - add * flex.length;
  }

  _window() {
    const count = this._bodyCount;
    const rowH = this._metrics.row;
    const vp = this._viewport;
    if (!count || !rowH) return { start: 0, end: 0 };
    const rect = vp.getBoundingClientRect();
    const visible = Math.min(vp.clientHeight || window.innerHeight, window.innerHeight || vp.clientHeight);
    const top = vp.scrollTop + Math.max(0, -rect.top);
    const start = Math.max(0, Math.min(count - 1, Math.floor(top / rowH) - DS_GRID_OVERSCAN));
    const end = Math.min(count, Math.ceil((top + visible) / rowH) + DS_GRID_OVERSCAN);
    return { start, end: Math.max(end, start + 1) };
  }

  _syncWindow() {
    const next = this._window();
    if (next.start !== this._win.start || next.end !== this._win.end) this._renderRows();
  }

  _onScroll() {
    if (!this._built) return;
    this._syncWindow();
    this._edges();
  }

  _edges() {
    const vp = this._viewport;
    vp.toggleAttribute('data-scrolled-x', vp.scrollLeft > 0);
    vp.toggleAttribute('data-scrolled-end', vp.scrollLeft + vp.clientWidth >= vp.scrollWidth - 1);
  }

  _tone(row, r) {
    const fn = this.rowClass;
    const names = String((typeof fn === 'function' ? fn(row, r) : '') ?? '')
      .split(/\s+/)
      .filter(Boolean);
    const tone = names.find(n => DS_GRID_TONES.includes(n)) ?? (r >= this._bodyCount ? 'total' : '');
    return { tone, cls: names.filter(n => !DS_GRID_TONES.includes(n)).join(' ') };
  }

  _canEdit(col, row, r) {
    if (r != null && r >= this._bodyCount) return false;
    const rule = col.def.editable;
    return typeof rule === 'function' ? !!rule(row?.[col.key], row) : !!rule;
  }

  _isChanged(col, row) {
    if (typeof this.isCellChanged === 'function') return !!this.isCellChanged(row, col.def);
    const base = this._baseline.get(row);
    return !!base && !dsGridSame(base[col.key], row[col.key]);
  }

  _plainText(col, row) {
    if (typeof col.def.render === 'function') return dsGridStripHtml(col.def.render(row?.[col.key], row));
    return dsGridCellText(col, row, this._numberOptions);
  }

  _suppressed(col, r) {
    const list = this.suppressColumns;
    if (!Array.isArray(list) || r === 0 || r >= this._bodyCount) return false;
    const upto = list.indexOf(col.key);
    if (upto < 0) return false;
    const row = this._view[r];
    const prev = this._view[r - 1];
    if (this._tone(row, r).tone || this._tone(prev, r - 1).tone) return false;
    for (let i = 0; i <= upto; i++) if (!dsGridSame(row?.[list[i]], prev?.[list[i]])) return false;
    return true;
  }

  _cellHtml(col, row, r) {
    const px = this._px;
    const def = col.def;
    const value = row?.[col.key];
    const editable = this._canEdit(col, row, r);
    let inner = '';
    let attrs = '';
    if (col.type === 'checkbox') {
      const shown = typeof def.checkboxVisible === 'function' ? def.checkboxVisible(row) : r < this._bodyCount;
      if (shown) inner = `<input type="checkbox" class="ds-checkbox ${px}-cellcheck" tabindex="-1" aria-label="${dsEscape(col.title)}"${value ? ' checked' : ''}${editable ? '' : ' disabled'} />`;
    } else if (this._suppressed(col, r)) {
      attrs += ' data-suppressed';
    } else if (typeof def.render === 'function') {
      inner = String(def.render(value, row, r) ?? '');
    } else {
      inner = dsEscape(dsGridCellText(col, row, this._numberOptions));
    }
    if (col.numeric) {
      attrs += ' data-numeric';
      if (def.colorize) {
        const n = dsGridToNumber(value);
        if (n !== null && n !== 0) attrs += ` data-sign="${n < 0 ? 'negative' : 'positive'}"`;
      }
    }
    if (editable) attrs += ' data-editable';
    if (row && this._isChanged(col, row)) attrs += ' data-changed';
    if (col.pin) attrs += ` data-pin="${col.pin}"`;
    if (col.edge) attrs += ` data-edge="${col.edge}"`;
    if (typeof this.cellTone === 'function') {
      const tone = this.cellTone(value, row, def);
      if (DS_GRID_TONES.includes(tone)) attrs += ` data-tone="${tone}"`;
    }
    return `<div class="${px}-cell" role="gridcell" id="${this._uid}-${r}-${col.index}" data-r="${r}" data-c="${col.index}" data-align="${dsEscape(col.align)}" data-type="${dsEscape(col.type)}" aria-colindex="${col.index + 1 + (this._colShift ?? 0)}"${attrs} style="${col.style}">${inner}</div>`;
  }

  _headHtml(from, to, shift = 0, lead = '') {
    const px = this._px;
    const out = [];
    for (let level = 0; level < this._depth; level++) {
      const cells = this._headCells.filter(c => c.row === level && c.col >= from && c.col < to).sort((a, b) => a.col - b.col);
      const html = cells
        .map(cell => {
          const leaf = cell.leaf != null ? this._leaves[cell.leaf] : null;
          const parts = this._headParts(cell, leaf);
          const align = leaf ? leaf.align : 'center';
          const span = cell.colspan > 1 ? ` aria-colspan="${cell.colspan}"` : '';
          const rows = cell.rowspan > 1 ? ` aria-rowspan="${cell.rowspan}"` : '';
          const style = `grid-column:${cell.col - from + 1 + shift}/span ${cell.colspan};grid-row:${cell.row + 1}/span ${cell.rowspan};${parts.style ?? ''}`;
          const body = parts.inner ?? `<span class="${px}-hlabel">${dsEscape(cell.label)}</span>`;
          const grip = leaf ? `<span class="${px}-resizer" data-resize="${leaf.index}" aria-hidden="true"></span>` : '';
          return `<div class="${px}-hcell" role="columnheader" aria-colindex="${cell.col + 1 + (this._colShift ?? 0)}"${span}${rows} data-align="${dsEscape(align)}"${leaf ? ` data-leaf="${leaf.index}"` : ' data-group'} data-col="${cell.col}" title="${dsEscape(cell.label)}"${parts.attrs ?? ''} style="${style}">${body}${grip}</div>`;
        })
        .join('');
      out.push(`<div class="${px}-hrow" role="row" aria-rowindex="${level + 1}">${level === 0 ? lead : ''}${html}</div>`);
    }
    return out.join('');
  }

  _headParts() {
    return {};
  }

  _headerMatrix() {
    const n = this._leaves.length;
    const rows = Array.from({ length: this._depth }, () => Array(n).fill(''));
    const merges = [];
    for (const c of this._headCells) {
      if (c.row >= this._depth || c.col >= n) continue;
      rows[c.row][c.col] = c.label;
      if (c.colspan > 1 || c.rowspan > 1) merges.push({ row: c.row, col: c.col, rowspan: c.rowspan, colspan: c.colspan });
    }
    return { rows, merges };
  }

  _cellEl(r, c) {
    return document.getElementById(`${this._uid}-${r}-${c}`);
  }

  _paint() {
    const sel = this._sel;
    const head = sel.head;
    for (const el of this.querySelectorAll(`.${this._px}-cell[data-c]`)) {
      const r = +el.dataset.r;
      const c = +el.dataset.c;
      const on = sel.contains(r, c);
      if (on) el.setAttribute('aria-selected', 'true');
      else el.removeAttribute('aria-selected');
      el.toggleAttribute('data-active', !!head && head.row === r && head.col === c);
    }
    const active = head ? this._cellEl(head.row, head.col) : null;
    if (active) this._viewport.setAttribute('aria-activedescendant', active.id);
    else this._viewport.removeAttribute('aria-activedescendant');
    this._paintStatus();
  }

  _paintStatus() {
    const range = this._sel.range;
    const el = this._status;
    if (!el) return;
    if (!range || this._sel.count < 2) {
      el.hidden = true;
      el.textContent = '';
      return;
    }
    let count = 0;
    let sum = 0;
    if (this._sel.count <= 200000) {
      for (let r = range.rowFrom; r <= range.rowTo; r++) {
        const row = this._view[r];
        for (let c = range.colFrom; c <= range.colTo; c++) {
          const col = this._leaves[c];
          const value = row?.[col.key];
          const n = typeof value === 'number' ? (Number.isFinite(value) ? value : null) : col.numeric ? dsGridToNumber(value) : null;
          if (n !== null) {
            count++;
            sum += n;
          }
        }
      }
    }
    const fmt = n => n.toLocaleString('en-US', { maximumFractionDigits: 2 });
    const L = DS_GRID_LABEL;
    el.hidden = false;
    el.textContent = `${L.cells} ${fmt(this._sel.count)}` + (count ? ` · ${L.numeric} ${fmt(count)} · ${L.sum} ${fmt(sum)} · ${L.avg} ${fmt(sum / count)}` : '');
  }

  _overlays() {
    const px = this._px;
    const vp = this._viewport;
    const loading = dsBoolAttr(this, 'loading');
    if (loading) vp.setAttribute('aria-busy', 'true');
    else vp.removeAttribute('aria-busy');
    const empty = !this._bodyCount && !loading;
    this._empty.hidden = !empty;
    if (empty) {
      this._empty.textContent = this.getAttribute('empty-text') || DS_GRID_LABEL.empty;
      this._empty.style.width = `${vp.clientWidth}px`;
    }
    this._loading.hidden = !loading;
    if (loading && !this._loading.firstChild) this._loading.innerHTML = `${dsIcon('loader-circle', `${px}-spin`)}<span>${dsEscape(DS_GRID_LABEL.loading)}</span>`;
  }

  _reveal(r, c) {
    const vp = this._viewport;
    const m = this._metrics;
    const info = this._info;
    if (r < this._bodyCount && m.row) {
      const top = r * m.row;
      const bodyH = Math.max(m.row, vp.clientHeight - info.headH - info.footH);
      if (top < vp.scrollTop) vp.scrollTop = top;
      else if (top + m.row > vp.scrollTop + bodyH) vp.scrollTop = top + m.row - bodyH;
    }
    const col = this._leaves[c];
    if (col && !col.pin) {
      if (col.left < vp.scrollLeft + info.leftW) vp.scrollLeft = col.left - info.leftW;
      else if (col.left + col.width > vp.scrollLeft + vp.clientWidth - info.rightW) vp.scrollLeft = col.left + col.width - vp.clientWidth + info.rightW;
    }
    this._syncWindow();
  }

  scrollToRow(index) {
    this._flush();
    const vp = this._viewport;
    const m = this._metrics;
    const bodyH = Math.max(m.row, vp.clientHeight - this._info.headH - this._info.footH);
    vp.scrollTop = Math.max(0, index * m.row - Math.max(0, (bodyH - m.row) / 2));
    this._syncWindow();
  }

  getSelection() {
    this._flush();
    const range = this._sel.range;
    if (!range) return { range: null, rows: [], columns: [], values: [], text: '' };
    const cols = this._leaves.slice(range.colFrom, range.colTo + 1);
    const rows = this._view.slice(range.rowFrom, range.rowTo + 1);
    return {
      range,
      rows,
      columns: cols.map(c => c.key),
      values: rows.map(row => cols.map(c => row?.[c.key])),
      text: this.getSelectionText(false),
    };
  }

  selectCells(rowFrom, colFrom, rowTo = rowFrom, colTo = colFrom) {
    this._flush();
    const rows = this._view.length;
    const cols = this._leaves.length;
    if (!rows || !cols) return;
    const clamp = (v, max) => Math.max(0, Math.min(max, v));
    this._sel.begin(clamp(rowFrom, rows - 1), clamp(colFrom, cols - 1));
    this._sel.extend(clamp(rowTo, rows - 1), clamp(colTo, cols - 1));
    this._paint();
  }

  clearSelection() {
    this._sel.clear();
    if (this._built) this._paint();
  }

  _copyText(col, row) {
    const value = row?.[col.key];
    if (typeof value === 'number') return String(value);
    return this._plainText(col, row);
  }

  getSelectionText(withHeaders = false) {
    this._flush();
    const range = this._sel.range;
    if (!range) return '';
    const cols = this._leaves.slice(range.colFrom, range.colTo + 1);
    const out = [];
    if (withHeaders) out.push(cols.map(c => c.title));
    for (let r = range.rowFrom; r <= range.rowTo; r++) {
      const row = this._view[r];
      if (row) out.push(cols.map(c => this._copyText(c, row)));
    }
    return dsGridTsv(out);
  }

  async copySelection(withHeaders = false) {
    const text = this.getSelectionText(withHeaders);
    if (!this._sel.range) return false;
    const ok = await dsGridWriteClipboard(text);
    const range = this._sel.range;
    dsEmit(this, 'copy-cells', { ok, text, rows: range ? range.rowTo - range.rowFrom + 1 : 0, columns: range ? range.colTo - range.colFrom + 1 : 0 });
    return ok;
  }

  _exportRows() {
    return this._view;
  }

  _exportValue(col, row) {
    const value = row?.[col.key];
    if (col.type === 'checkbox') return value ? 'Y' : '';
    if (col.numeric) {
      const n = dsGridToNumber(value);
      if (n !== null) return n;
    }
    if (typeof value === 'number') return value;
    return this._plainText(col, row);
  }

  toMatrix() {
    this._flush();
    const header = this._headerMatrix();
    return { headers: header.rows, merges: header.merges, rows: this._exportRows().map(row => this._leaves.map(col => this._exportValue(col, row))), widths: this._leaves.map(c => c.width) };
  }

  toCsv() {
    const data = this.toMatrix();
    return dsGridCsv([...data.headers, ...data.rows]);
  }

  toXlsx() {
    return dsGridXlsx({ ...this.toMatrix(), name: this.getAttribute('sheet-name') || 'Sheet1' });
  }

  _fileName(name, ext) {
    const base = String(name || this.getAttribute('export-name') || 'export');
    return base.toLowerCase().endsWith(`.${ext}`) ? base : `${base}.${ext}`;
  }

  exportCsv(filename) {
    dsGridDownload(`﻿${this.toCsv()}`, this._fileName(filename, 'csv'), 'text/csv;charset=utf-8');
  }

  exportXlsx(filename) {
    dsGridDownload(this.toXlsx(), this._fileName(filename, 'xlsx'), 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet');
  }

  setColumnWidth(key, width) {
    const col = this._leaves.find(c => c.key === key);
    this._widths.set(key, Math.max(col?.minWidth ?? 40, Math.round(width)));
    this._render();
  }

  autoFitColumn(key) {
    this._flush();
    const col = this._leaves.find(c => c.key === key);
    if (!col) return 0;
    const width = Math.min(800, Math.max(col.minWidth, this._contentWidth(col, 1000)));
    this._widths.set(key, width);
    this._render();
    return width;
  }

  _startResize(e, col) {
    if (!col || e.button !== 0) return;
    e.preventDefault();
    e.stopPropagation();
    const startX = e.clientX;
    const startW = col.width;
    let width = startW;
    let frame = 0;
    this.setAttribute('data-resizing', '');
    const move = ev => {
      width = Math.max(col.minWidth, Math.round(startW + ev.clientX - startX));
      this._widths.set(col.key, width);
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(() => this._render());
    };
    const up = () => {
      document.removeEventListener('mousemove', move);
      document.removeEventListener('mouseup', up);
      cancelAnimationFrame(frame);
      this.removeAttribute('data-resizing');
      this._skipClick = true;
      setTimeout(() => (this._skipClick = false), 0);
      if (width !== startW) {
        this._render();
        dsEmit(this, 'column-resize', { key: col.key, width });
      }
    };
    document.addEventListener('mousemove', move);
    document.addEventListener('mouseup', up);
  }

  _cellAt(target) {
    const cell = target?.closest?.(`.${this._px}-cell[data-c]`);
    return cell && this.contains(cell) ? { el: cell, r: +cell.dataset.r, c: +cell.dataset.c } : null;
  }

  _onMouseDown(e) {
    const grip = e.target.closest?.(`.${this._px}-resizer`);
    if (grip) {
      this._startResize(e, this._leaves[+grip.dataset.resize]);
      return;
    }
    if (e.button !== 0 || e.target.closest('input, select, textarea, button, a')) return;
    const hit = this._cellAt(e.target);
    if (!hit) return;
    if (this._edit) this._endEdit(null, false, false);
    e.preventDefault();
    this._viewport.focus({ preventScroll: true });
    if (e.shiftKey && this._sel.anchor) this._sel.extend(hit.r, hit.c);
    else this._sel.begin(hit.r, hit.c, true);
    this._paint();
  }

  _onMouseOver(e) {
    if (!this._sel.dragging) return;
    const hit = this._cellAt(e.target);
    if (!hit) return;
    this._sel.extend(hit.r, hit.c);
    this._paint();
  }

  _onMouseLeave() {}

  _onClick(e) {
    if (this._skipClick || e.target.closest('input, select, textarea, button, a')) return;
    const hit = this._cellAt(e.target);
    if (!hit || hit.r >= this._bodyCount) return;
    dsEmit(this, 'row-click', { row: this._view[hit.r], index: hit.r, key: this._leaves[hit.c]?.key });
  }

  _onDblClick(e) {
    const grip = e.target.closest?.(`.${this._px}-resizer`);
    if (grip) {
      const col = this._leaves[+grip.dataset.resize];
      if (col) dsEmit(this, 'column-resize', { key: col.key, width: this.autoFitColumn(col.key) });
      return;
    }
    if (e.target.closest('input, select, textarea, button, a')) return;
    const hit = this._cellAt(e.target);
    if (!hit) return;
    if (hit.r < this._bodyCount) dsEmit(this, 'row-dblclick', { row: this._view[hit.r], index: hit.r, key: this._leaves[hit.c]?.key });
    this._startEdit(hit.r, hit.c);
  }

  _onContextMenu(e) {
    if (e.target.closest('input, textarea, select')) return;
    const hit = this._cellAt(e.target);
    e.preventDefault();
    if (hit) {
      this._sel.ensure(hit.r, hit.c);
      this._paint();
    }
    this._menu.open(e.clientX, e.clientY, this._menuItems());
  }

  _menuItems() {
    const L = DS_GRID_LABEL;
    const has = !!this._sel.range;
    const items = [
      { label: L.copy, icon: dsIcon('copy'), hint: 'Ctrl+C', disabled: !has, action: () => this.copySelection(false) },
      { label: L.copyHeaders, icon: dsIcon('copy'), hint: 'Ctrl+Shift+C', disabled: !has, action: () => this.copySelection(true) },
      { separator: true },
      { label: L.csv, icon: dsIcon('download'), action: () => this.exportCsv() },
      { label: L.xlsx, icon: dsIcon('file-spreadsheet'), action: () => this.exportXlsx() },
    ];
    if (this._leaves.some(c => c.numeric)) items.push({ separator: true }, { element: dsGridNumberPanel(this._numberOptions, o => this._setNumberOptions(o)) });
    return items;
  }

  _onChange(e) {
    const box = e.target.closest?.(`.${this._px}-cellcheck`);
    if (!box) return false;
    e.stopPropagation();
    const hit = this._cellAt(box);
    if (!hit) return true;
    const col = this._leaves[hit.c];
    const row = this._view[hit.r];
    const previous = row[col.key];
    row[col.key] = box.checked;
    if (!dsEmit(this, 'cell-edit', { row, key: col.key, value: box.checked, previous, index: hit.r })) row[col.key] = previous;
    this._afterCheck();
    return true;
  }

  _afterCheck() {
    this._renderRows();
  }

  _onSpace() {
    return false;
  }

  _onKeyDown(e) {
    if (this._edit || e.target !== this._viewport) return;
    const rows = this._view.length;
    const cols = this._leaves.length;
    if (!rows || !cols) return;
    const mod = e.ctrlKey || e.metaKey;
    const key = e.key;
    const sel = this._sel;
    if (mod && key.toLowerCase() === 'c') {
      e.preventDefault();
      this.copySelection(e.shiftKey);
      return;
    }
    if (mod && key.toLowerCase() === 'a') {
      e.preventDefault();
      sel.begin(0, 0);
      sel.extend(rows - 1, cols - 1);
      this._paint();
      return;
    }
    if (key === 'Escape') {
      if (sel.range) e.preventDefault();
      this.clearSelection();
      return;
    }
    const fresh = !sel.head;
    let { row, col } = sel.head ?? { row: 0, col: 0 };
    const page = Math.max(1, Math.floor((this._viewport.clientHeight - this._info.headH - this._info.footH) / (this._metrics.row || 1)) - 1);
    if (key === 'ArrowUp') row = mod ? 0 : row - (fresh ? 0 : 1);
    else if (key === 'ArrowDown') row = mod ? rows - 1 : row + (fresh ? 0 : 1);
    else if (key === 'ArrowLeft') col = mod ? 0 : col - (fresh ? 0 : 1);
    else if (key === 'ArrowRight') col = mod ? cols - 1 : col + (fresh ? 0 : 1);
    else if (key === 'Home') {
      col = 0;
      if (mod) row = 0;
    } else if (key === 'End') {
      col = cols - 1;
      if (mod) row = rows - 1;
    } else if (key === 'PageUp') row -= page;
    else if (key === 'PageDown') row += page;
    else if (key === 'Enter' || key === 'F2') {
      if (fresh) return;
      e.preventDefault();
      if (!this._startEdit(row, col) && key === 'Enter') {
        sel.begin(Math.min(rows - 1, row + 1), col);
        this._reveal(sel.head.row, col);
        this._paint();
      }
      return;
    } else if (key === ' ') {
      if (!fresh && this._onSpace(row)) e.preventDefault();
      return;
    } else {
      if (!fresh && key.length === 1 && !mod && !e.altKey && this._startEdit(row, col, key)) e.preventDefault();
      return;
    }
    e.preventDefault();
    row = Math.max(0, Math.min(rows - 1, row));
    col = Math.max(0, Math.min(cols - 1, col));
    if (e.shiftKey && !fresh) sel.extend(row, col);
    else sel.begin(row, col);
    this._reveal(row, col);
    this._paint();
  }

  editCell(index, key) {
    this._flush();
    const col = this._leaves.find(c => c.key === key);
    return col ? this._startEdit(index, col.index) : false;
  }

  _startEdit(r, c, seed) {
    const col = this._leaves[c];
    const row = this._view[r];
    if (!col || !row || col.type === 'checkbox' || !this._canEdit(col, row, r)) return false;
    if (this._edit) this._endEdit(null, false, false);
    this._reveal(r, c);
    const cell = this._cellEl(r, c);
    if (!cell) return false;
    const previous = row[col.key];
    const options = col.def.options;
    let editor;
    if (Array.isArray(options)) {
      editor = document.createElement('select');
      for (const option of options) {
        const item = document.createElement('option');
        const value = option && typeof option === 'object' ? option.value : option;
        item.value = String(value ?? '');
        item.textContent = String((option && typeof option === 'object' ? option.label : option) ?? '');
        item.selected = dsGridSame(value, previous) || String(value) === String(previous);
        editor.appendChild(item);
      }
    } else {
      editor = document.createElement('input');
      editor.type = col.type === 'date' ? 'date' : 'text';
      if (col.numeric) editor.inputMode = 'decimal';
      editor.value = seed ?? (col.type === 'date' ? dsGridFormatDate(previous, false) : String(previous ?? ''));
    }
    editor.className = `${this._px}-editor`;
    editor.setAttribute('aria-label', col.title);
    this._sel.begin(r, c);
    this._paint();
    cell.setAttribute('data-editing', '');
    cell.textContent = '';
    cell.appendChild(editor);
    this._edit = { r, c, col, row, editor, previous, cancelled: false };
    editor.focus({ preventScroll: true });
    if (seed == null) editor.select?.();
    editor.addEventListener('keydown', e => {
      e.stopPropagation();
      if (e.key === 'Enter') {
        e.preventDefault();
        this._endEdit(e.shiftKey ? 'up' : 'down');
      } else if (e.key === 'Tab') {
        e.preventDefault();
        this._endEdit(e.shiftKey ? 'prev' : 'next');
      } else if (e.key === 'Escape') {
        e.preventDefault();
        this._endEdit(null, true);
      }
    });
    editor.addEventListener('change', e => {
      e.stopPropagation();
      if (editor.tagName === 'SELECT') this._endEdit(null);
    });
    editor.addEventListener('input', e => e.stopPropagation());
    editor.addEventListener('blur', () => {
      if (this._edit?.editor === editor) this._endEdit(null, false, false);
    });
    return true;
  }

  _applyEdit() {
    const edit = this._edit;
    if (!edit) return;
    this._edit = null;
    if (edit.cancelled) return;
    const { col, row, editor, previous } = edit;
    let value = editor.value;
    const options = col.def.options;
    if (Array.isArray(options)) {
      const hit = options.find(o => String((o && typeof o === 'object' ? o.value : o) ?? '') === value);
      if (hit !== undefined) value = hit && typeof hit === 'object' ? hit.value : hit;
    } else if (col.numeric) {
      if (value.trim() === '') value = null;
      else {
        const n = dsGridToNumber(value);
        if (n === null) return;
        value = n;
      }
    }
    if (dsGridSame(value, previous)) return;
    row[col.key] = value;
    if (!dsEmit(this, 'cell-edit', { row, key: col.key, value, previous, index: edit.r })) row[col.key] = previous;
  }

  _nextEditable(r, c, dir) {
    const n = this._leaves.length;
    const max = this._bodyCount * n;
    for (let i = r * n + c + dir; i >= 0 && i < max; i += dir) {
      const rr = Math.floor(i / n);
      const col = this._leaves[i % n];
      if (col.type !== 'checkbox' && this._canEdit(col, this._view[rr], rr)) return { r: rr, c: i % n };
    }
    return null;
  }

  _endEdit(move, cancel = false, refocus = true) {
    const edit = this._edit;
    if (!edit) return;
    if (cancel) edit.cancelled = true;
    this._applyEdit();
    this._renderRows();
    if (refocus) this._viewport.focus({ preventScroll: true });
    if (move === 'down' || move === 'up') {
      const row = Math.max(0, Math.min(this._bodyCount - 1, edit.r + (move === 'down' ? 1 : -1)));
      this._sel.begin(row, edit.c);
      this._reveal(row, edit.c);
      this._paint();
    } else if (move === 'next' || move === 'prev') {
      const next = this._nextEditable(edit.r, edit.c, move === 'next' ? 1 : -1);
      if (next) this._startEdit(next.r, next.c);
    }
  }
}

for (const name of ['rowClass', 'isCellChanged', 'cellTone', 'suppressColumns']) {
  Object.defineProperty(DsGridBase.prototype, name, {
    configurable: true,
    get() {
      return this[`_p_${name}`] ?? null;
    },
    set(value) {
      this[`_p_${name}`] = value;
      this._invalidate();
    },
  });
}

function dsGridCompare(a, b, type) {
  if (type === 'number') {
    const x = dsGridToNumber(a);
    const y = dsGridToNumber(b);
    if (x !== null && y !== null) return x - y;
  }
  if (type === 'date') {
    const x = dsGridDateValue(a);
    const y = dsGridDateValue(b);
    if (!Number.isNaN(x) && !Number.isNaN(y)) return x - y;
  }
  if (typeof a === 'number' && typeof b === 'number') return a - b;
  if (typeof a === 'boolean' || typeof b === 'boolean') return Number(!!a) - Number(!!b);
  return String(a).localeCompare(String(b), undefined, { numeric: true, sensitivity: 'base' });
}

function dsGridSortRows(rows, sorts, columnOf) {
  const specs = sorts.map(s => ({ key: s.key, sign: s.dir === 'desc' ? -1 : 1, col: columnOf(s.key) })).filter(s => s.col);
  if (!specs.length) return rows;
  const blank = v => v == null || v === '';
  return rows
    .map((row, index) => ({ row, index }))
    .sort((p, q) => {
      for (const spec of specs) {
        const pick = spec.col.def.sortValue;
        const a = typeof pick === 'function' ? pick(p.row) : p.row?.[spec.key];
        const b = typeof pick === 'function' ? pick(q.row) : q.row?.[spec.key];
        if (blank(a) || blank(b)) {
          if (blank(a) && blank(b)) continue;
          return blank(a) ? 1 : -1;
        }
        const diff = dsGridCompare(a, b, spec.col.numeric ? 'number' : spec.col.type);
        if (diff) return diff * spec.sign;
      }
      return p.index - q.index;
    })
    .map(p => p.row);
}

class DsGrid extends DsGridBase {
  static get observedAttributes() {
    return ['selectable', 'paginated', 'page-size', 'height', 'fill-height', 'empty-text', 'loading', 'striped', 'filter', 'manual-sort', 'data-density'];
  }

  constructor() {
    super();
    this._px = 'ds-grid';
    this._columns = [];
    this._rowKey = null;
    this._index = new Map();
    this._selected = new Set();
    this._sorts = [];
    this._page = 1;
    this._pages = 1;
    this._pageSize = 20;
    this._all = [];
    this._pins = new Map();
    this._hidden = new Set();
    this._footerRows = [];
    this._current = undefined;
    this._lastCheck = null;
    this._flash = null;
  }

  _upgradable() {
    return [...super._upgradable(), 'columns', 'rowKey', 'selected', 'sorts', 'page', 'pageSize', 'footerRows', 'current', 'isRowSelectable', 'isTotalRow'];
  }

  get columns() {
    return this._columns;
  }

  set columns(value) {
    this._columns = Array.isArray(value) ? value : [];
    this._autoWidths.clear();
    this._sel.clear();
    this._invalidate();
  }

  get rowKey() {
    return this._rowKey;
  }

  set rowKey(value) {
    this._rowKey = value ?? null;
    this._invalidate();
  }

  get selected() {
    return [...this._selected];
  }

  set selected(value) {
    this._selected = new Set(Array.isArray(value) ? value : []);
    this._invalidate();
  }

  get selectedRows() {
    return this._rows.filter(row => this._selected.has(this._keyOf(row)));
  }

  get sorts() {
    return this._sorts.map(s => ({ ...s }));
  }

  set sorts(value) {
    this._sorts = (Array.isArray(value) ? value : []).filter(s => s && s.key).map(s => ({ key: s.key, dir: s.dir === 'desc' ? 'desc' : 'asc' }));
    this._sel.clear();
    this._invalidate();
  }

  get page() {
    return this._page;
  }

  set page(value) {
    this._page = Math.max(1, parseInt(value, 10) || 1);
    this._sel.clear();
    this._invalidate();
  }

  get pageSize() {
    return this._pageSize;
  }

  set pageSize(value) {
    const n = parseInt(value, 10);
    if (n > 0) this.setAttribute('page-size', String(n));
    else this.removeAttribute('page-size');
  }

  get pageCount() {
    this._flush();
    return this._pages;
  }

  get footerRows() {
    return this._footerRows;
  }

  set footerRows(value) {
    this._footerRows = Array.isArray(value) ? value : [];
    this._invalidate();
  }

  get current() {
    return this._current;
  }

  set current(value) {
    this._current = value;
    this._invalidate();
  }

  get viewRows() {
    this._flush();
    return this._view.slice(0, this._bodyCount);
  }

  _rowsChanged() {
    this._index = new Map(this._rows.map((row, i) => [row, i]));
    if (this._rowKey == null) this._selected.clear();
    this._lastCheck = null;
  }

  _keyOf(row) {
    const key = this._rowKey;
    if (typeof key === 'function') return key(row);
    if (typeof key === 'string' && key) return row?.[key];
    return this._index.get(row);
  }

  _canSelect(row) {
    return typeof this.isRowSelectable === 'function' ? !!this.isRowSelectable(row) : true;
  }

  _isTotal(row) {
    if (typeof this.isTotalRow === 'function') return !!this.isTotalRow(row);
    const fn = this.rowClass;
    return typeof fn === 'function' && String(fn(row) ?? '').split(/\s+/).includes('total');
  }

  _build() {
    const px = this._px;
    this.innerHTML = `<div class="${px}-viewport" role="grid" tabindex="0" aria-multiselectable="true"><div class="${px}-head" role="rowgroup"></div><div class="${px}-body" role="rowgroup"></div><div class="${px}-empty" hidden></div><div class="${px}-foot" role="rowgroup"></div></div><div class="${px}-status" aria-live="polite" hidden></div><div class="${px}-pager" role="navigation" aria-label="${DS_GRID_LABEL.pager}" hidden></div><div class="${px}-loading" role="status" hidden></div>${this._probeHtml()}`;
    this._viewport = this.querySelector(`.${px}-viewport`);
    this._head = this.querySelector(`.${px}-head`);
    this._body = this.querySelector(`.${px}-body`);
    this._foot = this.querySelector(`.${px}-foot`);
    this._empty = this.querySelector(`.${px}-empty`);
    this._status = this.querySelector(`.${px}-status`);
    this._pager = this.querySelector(`.${px}-pager`);
    this._loading = this.querySelector(`.${px}-loading`);
    this._probe = this.querySelector(`.${px}-probe`);
  }

  _sampleRows(limit) {
    return (this._all.length ? this._all : this._rows).slice(0, limit);
  }

  _model() {
    const selectable = dsBoolAttr(this, 'selectable');
    const pinOf = def => (this._pins.has(def.key) ? this._pins.get(def.key) : def.pinned === 'left' || def.pinned === 'right' ? def.pinned : null);
    const nodes = dsGridTree(this._columns, def => !this._hidden.has(def.key));
    const ordered = [...nodes.filter(n => pinOf(n.def) === 'left'), ...nodes.filter(n => !pinOf(n.def)), ...nodes.filter(n => pinOf(n.def) === 'right')];
    const header = dsGridHeader(ordered);
    this._headCells = header.cells;
    this._depth = header.depth;
    this._leaves = header.leaves.map((leaf, i) => {
      const col = dsGridLeaf(leaf.def, i);
      col.pin = pinOf(leaf.top.def);
      col.top = leaf.top.def;
      return col;
    });
    this._titles();
    this._colShift = selectable ? 1 : 0;
    this._selectable = selectable;
    this._computeView();
    const m = this._metrics;
    const checkW = selectable ? m.check : 0;
    this._resolveWidths(this._viewport.clientWidth - checkW);
    let x = checkW;
    for (const col of this._leaves) {
      col.left = x;
      x += col.width;
    }
    this._totalW = x;
    const lefts = this._leaves.filter(c => c.pin === 'left');
    const rights = this._leaves.filter(c => c.pin === 'right');
    if (lefts.length) lefts[lefts.length - 1].edge = 'left';
    if (rights.length) rights[0].edge = 'right';
    this._checkEdge = selectable && !lefts.length;
    for (const col of this._leaves) {
      col.style = `width:${col.width}px;` + (col.pin === 'left' ? `left:${col.left}px;` : col.pin === 'right' ? `right:${this._totalW - col.left - col.width}px;` : '');
    }
    this._info = {
      leftW: checkW + lefts.reduce((sum, c) => sum + c.width, 0),
      rightW: rights.reduce((sum, c) => sum + c.width, 0),
      headH: m.head * this._depth,
      footH: m.row * this._footerRows.length,
    };
  }

  _computeView() {
    let rows = this._rows;
    const filter = (this.getAttribute('filter') ?? '').trim().toLowerCase();
    if (filter) rows = rows.filter(row => this._leaves.some(col => col.type !== 'checkbox' && this._plainText(col, row).toLowerCase().includes(filter)));
    if (this._sorts.length && !dsBoolAttr(this, 'manual-sort')) {
      const totals = rows.filter(row => this._isTotal(row));
      const plain = totals.length ? rows.filter(row => !this._isTotal(row)) : rows;
      const byKey = key => this._leaves.find(c => c.key === key);
      rows = [...dsGridSortRows(plain, this._sorts, byKey), ...totals];
    }
    this._all = rows;
    let page = rows;
    this._pager.hidden = !dsBoolAttr(this, 'paginated');
    if (!this._pager.hidden) {
      const size = this._resolvePageSize();
      this._pageSize = size;
      this._pages = Math.max(1, Math.ceil(rows.length / size));
      this._page = Math.max(1, Math.min(this._pages, this._page));
      page = rows.slice((this._page - 1) * size, this._page * size);
    } else {
      this._pages = 1;
      this._page = 1;
    }
    this._bodyCount = page.length;
    this._view = this._footerRows.length ? [...page, ...this._footerRows] : page;
  }

  _resolvePageSize() {
    const attr = parseInt(this.getAttribute('page-size'), 10);
    if (attr > 0) return attr;
    if (dsBoolAttr(this, 'fill-height') || this.hasAttribute('height')) {
      const m = this._metrics;
      const space = this._viewport.clientHeight - m.head * this._depth - m.row * this._footerRows.length;
      if (space > 0 && m.row) return Math.max(1, Math.floor(space / m.row));
    }
    return 20;
  }

  _headParts(cell, leaf) {
    const px = this._px;
    const first = this._leaves[cell.col];
    const last = this._leaves[cell.col + cell.colspan - 1];
    const pin = first?.pin;
    let attrs = '';
    let style = '';
    if (pin === 'left') style = `left:${first.left}px;`;
    if (pin === 'right') style = `right:${this._totalW - last.left - last.width}px;`;
    if (pin) attrs += ` data-pin="${pin}"`;
    if (pin === 'left' && last.edge) attrs += ' data-edge="left"';
    if (pin === 'right' && first.edge) attrs += ' data-edge="right"';
    if (!leaf) return { attrs, style };
    const label = `<span class="${px}-hlabel">${dsEscape(cell.label)}</span>`;
    if (leaf.type === 'checkbox') {
      if (leaf.def.headerCheckbox === false) return { attrs, style };
      const targets = this._all.filter(row => this._canEdit(leaf, row));
      const all = targets.length > 0 && targets.every(row => !!row[leaf.key]);
      const box = `<input type="checkbox" class="ds-checkbox ${px}-colcheck" data-col-check="${leaf.index}" aria-label="${dsEscape(leaf.title)} ${DS_GRID_LABEL.selectAll}"${all ? ' checked' : ''}${targets.length ? '' : ' disabled'} />`;
      return { attrs, style, inner: `${box}${cell.label ? label : ''}` };
    }
    if (leaf.def.sortable === false) return { attrs, style };
    const at = this._sorts.findIndex(s => s.key === leaf.key);
    const sort = at >= 0 ? this._sorts[at] : null;
    attrs += ` aria-sort="${sort ? (sort.dir === 'asc' ? 'ascending' : 'descending') : 'none'}"`;
    const mark = sort ? `<span class="${px}-sortmark">${sort.dir === 'asc' ? dsIcon('arrow-up') : dsIcon('arrow-down')}${this._sorts.length > 1 ? `<span class="${px}-sortorder">${at + 1}</span>` : ''}</span>` : '';
    return { attrs, style, inner: `<button type="button" class="${px}-sortbtn" data-sort="${dsEscape(leaf.key)}">${label}${mark}</button>` };
  }

  _draw() {
    const px = this._px;
    const m = this._metrics;
    const vp = this._viewport;
    const L = DS_GRID_LABEL;
    const selectable = this._selectable;
    vp.setAttribute('aria-rowcount', String(this._all.length + this._depth + this._footerRows.length));
    vp.setAttribute('aria-colcount', String(this._leaves.length + this._colShift));
    const edge = this._checkEdge ? ' data-edge="left"' : '';
    let lead = '';
    if (selectable) {
      const targets = this._all.filter(row => this._canSelect(row));
      const hits = targets.filter(row => this._selected.has(this._keyOf(row))).length;
      lead = `<div class="${px}-hcell ${px}-check" role="columnheader" aria-colindex="1" data-pin="left"${edge} style="grid-column:1;grid-row:1/span ${this._depth};left:0;"><input type="checkbox" class="ds-checkbox ${px}-allcheck" aria-label="${L.selectAll}"${targets.length && hits === targets.length ? ' checked' : ''}${targets.length ? '' : ' disabled'} data-some="${hits > 0 && hits < targets.length}" /></div>`;
    }
    this._head.style.width = `${this._totalW}px`;
    this._head.style.gridTemplateColumns = (selectable ? `${m.check}px ` : '') + this._leaves.map(c => `${c.width}px`).join(' ');
    this._head.innerHTML = this._headHtml(0, this._leaves.length, this._colShift, lead);
    const all = this._head.querySelector(`.${px}-allcheck`);
    if (all) all.indeterminate = all.dataset.some === 'true';
    this._body.style.width = `${this._totalW}px`;
    this._body.style.height = `${this._bodyCount * m.row}px`;
    this._foot.style.width = `${this._totalW}px`;
    this._foot.hidden = !this._footerRows.length;
    this._foot.innerHTML = this._footerRows.map((row, i) => this._rowHtml(row, this._bodyCount + i)).join('');
    const paginated = dsBoolAttr(this, 'paginated');
    this._pager.hidden = !paginated;
    if (paginated) this._pager.innerHTML = this._pagerHtml();
  }

  _pagerHtml() {
    const px = this._px;
    const L = DS_GRID_LABEL;
    const total = this._all.length;
    const size = this._pageSize;
    const page = this._page;
    const pages = this._pages;
    const fmt = n => n.toLocaleString('en-US');
    const from = total ? (page - 1) * size + 1 : 0;
    const to = Math.min(total, page * size);
    const button = (target, label, icon, off) =>
      `<button type="button" class="ds-button ds-button-ghost ds-button-icon ds-button-sm" data-page="${target}" aria-label="${label}" title="${label}"${off ? ' disabled' : ''}>${icon}</button>`;
    return `<span class="${px}-pager-info">${fmt(from)}–${fmt(to)} / ${L.total} ${fmt(total)}${L.unit}</span><span class="${px}-pager-nav">${button(1, L.first, dsIcon('chevrons-left'), page <= 1)}${button(page - 1, L.prev, dsIcon('chevron-left'), page <= 1)}<span class="${px}-pager-page" aria-live="polite">${fmt(page)} / ${fmt(pages)}</span>${button(page + 1, L.next, dsIcon('chevron-right'), page >= pages)}${button(pages, L.last, dsIcon('chevrons-right'), page >= pages)}</span>`;
  }

  _rowHtml(row, r) {
    const px = this._px;
    const foot = r >= this._bodyCount;
    const tone = this._tone(row, r);
    const key = foot ? undefined : this._keyOf(row);
    const checked = !foot && this._selectable && this._selected.has(key);
    const offset = dsBoolAttr(this, 'paginated') ? (this._page - 1) * this._pageSize : 0;
    let attrs = ` aria-rowindex="${r + offset + this._depth + 1}" data-r="${r}"`;
    if (tone.tone) attrs += ` data-tone="${tone.tone}"`;
    if (r % 2) attrs += ' data-odd';
    if (this._selectable && !foot) attrs += ` aria-selected="${checked}"`;
    if (!foot && this._current !== undefined && this._current !== null && (this._current === key || this._current === row)) attrs += ' data-current';
    if (this._flash === row) attrs += ' data-flash';
    let lead = '';
    if (this._selectable) {
      const edge = this._checkEdge ? ' data-edge="left"' : '';
      const box = foot ? '' : `<input type="checkbox" class="ds-checkbox ${px}-rowcheck" tabindex="-1" aria-label="${DS_GRID_LABEL.selectRow}"${checked ? ' checked' : ''}${this._canSelect(row) ? '' : ' disabled'} />`;
      lead = `<div class="${px}-check" role="gridcell" aria-colindex="1" data-pin="left"${edge} style="width:${this._metrics.check}px;left:0;">${box}</div>`;
    }
    const cells = this._leaves.map(col => this._cellHtml(col, row, r)).join('');
    return `<div class="${px}-row${tone.cls ? ` ${dsEscape(tone.cls)}` : ''}" role="row"${attrs} style="${foot ? '' : `top:${r * this._metrics.row}px;`}">${lead}${cells}</div>`;
  }

  _renderRows() {
    if (this._edit) this._applyEdit();
    const win = this._window();
    this._win = win;
    let html = '';
    for (let r = win.start; r < win.end; r++) html += this._rowHtml(this._view[r], r);
    this._body.innerHTML = html;
    this._paint();
  }

  _toggleSort(key, additive) {
    const current = this._sorts.find(s => s.key === key);
    const next = !current ? 'asc' : current.dir === 'asc' ? 'desc' : null;
    if (additive) {
      if (!current) this._sorts = [...this._sorts, { key, dir: 'asc' }];
      else this._sorts = this._sorts.map(s => (s.key === key ? { key, dir: next } : s)).filter(s => s.dir);
    } else {
      this._sorts = next ? [{ key, dir: next }] : [];
    }
    this._page = 1;
    this._sel.clear();
    this._lastCheck = null;
    this._viewport.scrollTop = 0;
    this._render();
    this._head.querySelector(`[data-sort="${CSS.escape(key)}"]`)?.focus({ preventScroll: true });
    dsEmit(this, 'sort', { sorts: this.sorts });
  }

  _goPage(target, user) {
    const page = Math.max(1, Math.min(this._pages, target));
    if (page === this._page) return;
    this._page = page;
    this._sel.clear();
    this._lastCheck = null;
    this._viewport.scrollTop = 0;
    this._render();
    if (user) dsEmit(this, 'page', { page: this._page, pageSize: this._pageSize });
  }

  _emitSelect() {
    dsEmit(this, 'select', { keys: this.selected, rows: this.selectedRows });
  }

  _toggleRows(rows, on) {
    for (const row of rows) {
      if (!this._canSelect(row)) continue;
      const key = this._keyOf(row);
      if (on) this._selected.add(key);
      else this._selected.delete(key);
    }
    this._render();
    this._emitSelect();
  }

  _onSpace(r) {
    if (!this._selectable || r >= this._bodyCount) return false;
    const row = this._view[r];
    this._toggleRows([row], !this._selected.has(this._keyOf(row)));
    return true;
  }

  _onClick(e) {
    if (this._skipClick) return;
    const sort = e.target.closest('[data-sort]');
    if (sort) {
      this._toggleSort(sort.dataset.sort, e.shiftKey);
      return;
    }
    const page = e.target.closest('[data-page]');
    if (page) {
      this._goPage(parseInt(page.dataset.page, 10), true);
      return;
    }
    if (e.target.closest(`.${this._px}-rowcheck`)) this._shift = e.shiftKey;
    const hit = this._cellAt(e.target);
    if (hit && hit.r < this._bodyCount && dsBoolAttr(this, 'track-current') && !e.target.closest('input, select, textarea, button, a')) {
      this._current = this._keyOf(this._view[hit.r]);
      this._renderRows();
    }
    super._onClick(e);
  }

  _onChange(e) {
    if (super._onChange(e)) return true;
    const px = this._px;
    if (e.target.closest(`.${px}-allcheck`)) {
      e.stopPropagation();
      const targets = this._all.filter(row => this._canSelect(row));
      const all = targets.length > 0 && targets.every(row => this._selected.has(this._keyOf(row)));
      this._toggleRows(targets, !all);
      return true;
    }
    const rowBox = e.target.closest(`.${px}-rowcheck`);
    if (rowBox) {
      e.stopPropagation();
      const r = +rowBox.closest(`.${px}-row`).dataset.r;
      const from = this._shift && this._lastCheck != null ? Math.min(this._lastCheck, r) : r;
      const to = this._shift && this._lastCheck != null ? Math.max(this._lastCheck, r) : r;
      this._lastCheck = r;
      this._shift = false;
      this._toggleRows(this._view.slice(from, Math.min(to + 1, this._bodyCount)), rowBox.checked);
      return true;
    }
    const colBox = e.target.closest('[data-col-check]');
    if (colBox) {
      e.stopPropagation();
      const col = this._leaves[+colBox.dataset.colCheck];
      const rows = this._all.filter(row => this._canEdit(col, row));
      for (const row of rows) row[col.key] = colBox.checked;
      this._render();
      dsEmit(this, 'column-check', { key: col.key, checked: colBox.checked, rows });
      return true;
    }
    return false;
  }

  _afterCheck() {
    this._render();
  }

  _onContextMenu(e) {
    const headCell = e.target.closest(`.${this._px}-hcell[data-col]`);
    if (!headCell) {
      super._onContextMenu(e);
      return;
    }
    e.preventDefault();
    const L = DS_GRID_LABEL;
    const leaf = this._leaves[+headCell.dataset.col];
    const top = leaf.top;
    const pin = leaf.pin;
    const setPin = side => {
      this._pins.set(top.key, side);
      this._sel.clear();
      this._render();
      dsEmit(this, 'column-change', { pinned: Object.fromEntries(this._pins), hidden: [...this._hidden] });
    };
    const items = [
      { label: L.pinLeft, icon: dsIcon('arrow-left'), disabled: pin === 'left', action: () => setPin('left') },
      { label: L.pinRight, icon: dsIcon('arrow-right'), disabled: pin === 'right', action: () => setPin('right') },
      { label: L.unpin, icon: dsIcon('x'), disabled: !pin, action: () => setPin(null) },
      { separator: true },
      {
        label: L.hide,
        icon: dsIcon('eye-off'),
        disabled: this._leaves.length < 2,
        action: () => {
          this._hidden.add(headCell.hasAttribute('data-group') ? top.key : leaf.key);
          this._sel.clear();
          this._render();
          dsEmit(this, 'column-change', { pinned: Object.fromEntries(this._pins), hidden: [...this._hidden] });
        },
      },
      {
        label: L.showAll,
        icon: dsIcon('eye'),
        disabled: !this._hidden.size,
        action: () => {
          this._hidden.clear();
          this._sel.clear();
          this._render();
          dsEmit(this, 'column-change', { pinned: Object.fromEntries(this._pins), hidden: [] });
        },
      },
      { separator: true },
      { label: L.fit, icon: dsIcon('columns-3'), action: () => dsEmit(this, 'column-resize', { key: leaf.key, width: this.autoFitColumn(leaf.key) }) },
      { label: L.reset, icon: dsIcon('rotate-ccw'), action: () => this.resetColumns() },
    ];
    this._menu.open(e.clientX, e.clientY, items);
  }

  pinColumn(key, side) {
    this._pins.set(key, side === 'left' || side === 'right' ? side : null);
    this._sel.clear();
    this._render();
  }

  hideColumn(key, hidden = true) {
    if (hidden) this._hidden.add(key);
    else this._hidden.delete(key);
    this._sel.clear();
    this._render();
  }

  resetColumns() {
    this._pins.clear();
    this._hidden.clear();
    this._widths.clear();
    this._autoWidths.clear();
    this._sel.clear();
    this._render();
    dsEmit(this, 'column-change', { pinned: {}, hidden: [] });
  }

  _exportRows() {
    return this._footerRows.length ? [...this._all, ...this._footerRows] : this._all;
  }

  revealRow(row) {
    this._flush();
    const at = this._all.indexOf(row);
    if (at < 0) return false;
    let index = at;
    if (dsBoolAttr(this, 'paginated')) {
      const page = Math.floor(at / this._pageSize) + 1;
      index = at % this._pageSize;
      if (page !== this._page) {
        this._page = page;
        this._sel.clear();
        this._render();
      }
    }
    this._flash = row;
    this.scrollToRow(index);
    this._renderRows();
    clearTimeout(this._flashTimer);
    this._flashTimer = setTimeout(() => {
      this._flash = null;
      if (this.isConnected) this._renderRows();
    }, 1600);
    return true;
  }
}

for (const name of ['isRowSelectable', 'isTotalRow']) {
  Object.defineProperty(DsGrid.prototype, name, {
    configurable: true,
    get() {
      return this[`_p_${name}`] ?? null;
    },
    set(value) {
      this[`_p_${name}`] = value;
      this._invalidate();
    },
  });
}

dsDefine('ds-grid', DsGrid);

dsApi.grid = {
  toNumber: dsGridToNumber,
  formatNumber: dsGridFormatNumber,
  formatDate: dsGridFormatDate,
  tsv: dsGridTsv,
  csv: dsGridCsv,
  crc32: dsGridCrc32,
  zip: dsGridZip,
  xlsx: dsGridXlsx,
  header: defs => dsGridHeader(dsGridTree(defs)),
  compare: dsGridCompare,
};

const dsModalStack = [];
const dsModalSizes = ['sm', 'md', 'lg', 'xl', 'full'];
const dsModalEdges = ['n', 's', 'e', 'w', 'ne', 'nw', 'se', 'sw'];
const dsModalLimits = { minWidth: 280, minHeight: 160, keep: 48, minViewport: 640 };
const dsModalFocusable = 'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';
const dsModalToneIcons = {
  info: dsIcon('info'),
  success: dsIcon('circle-check'),
  warning: dsIcon('triangle-alert'),
  danger: dsIcon('circle-alert'),
};
let dsModalLockCount = 0;
let dsModalLockSaved = null;

const dsModalFlag = (el, name, fallback = true) => (el.hasAttribute(name) ? el.getAttribute(name) !== 'false' : fallback);

function dsModalLock(on) {
  const root = document.documentElement;
  if (on) {
    if (dsModalLockCount++ > 0) return;
    const gap = window.innerWidth - root.clientWidth;
    dsModalLockSaved = { overflow: root.style.overflow, paddingRight: root.style.paddingRight };
    root.style.overflow = 'hidden';
    if (gap > 0) root.style.paddingRight = `${gap}px`;
    return;
  }
  if (dsModalLockCount === 0 || --dsModalLockCount > 0) return;
  root.style.overflow = dsModalLockSaved?.overflow ?? '';
  root.style.paddingRight = dsModalLockSaved?.paddingRight ?? '';
  dsModalLockSaved = null;
}

function dsModalOnKey(event) {
  dsModalStack[dsModalStack.length - 1]?.handleKey(event);
}

function dsModalOnResize() {
  for (const modal of dsModalStack) modal.clampFrame();
}

function dsModalResized(start, edge, dx, dy) {
  let { x, y, w, h } = start;
  if (edge.includes('e')) w = Math.max(dsModalLimits.minWidth, Math.min(start.w + dx, window.innerWidth - start.x));
  if (edge.includes('s')) h = Math.max(dsModalLimits.minHeight, Math.min(start.h + dy, window.innerHeight - start.y));
  if (edge.includes('w')) {
    const right = start.x + start.w;
    x = Math.max(0, Math.min(start.x + dx, right - dsModalLimits.minWidth));
    w = right - x;
  }
  if (edge.includes('n')) {
    const bottom = start.y + start.h;
    y = Math.max(0, Math.min(start.y + dy, bottom - dsModalLimits.minHeight));
    h = bottom - y;
  }
  return { x, y, w, h };
}

function dsModalMoved(frame, x, y) {
  return {
    ...frame,
    x: Math.min(Math.max(x, dsModalLimits.keep - frame.w), window.innerWidth - dsModalLimits.keep),
    y: Math.min(Math.max(y, 0), window.innerHeight - dsModalLimits.keep),
  };
}

function dsModalTrack(event, onMove) {
  const target = event.currentTarget;
  if (event.isTrusted) target.setPointerCapture(event.pointerId);
  const stop = () => {
    window.removeEventListener('pointermove', onMove);
    window.removeEventListener('pointerup', stop);
    window.removeEventListener('pointercancel', stop);
  };
  window.addEventListener('pointermove', onMove);
  window.addEventListener('pointerup', stop);
  window.addEventListener('pointercancel', stop);
  event.preventDefault();
}

class DsModal extends HTMLElement {
  static get observedAttributes() {
    return ['open', 'title', 'size', 'closable', 'movable', 'resizable', 'loading', 'loading-label'];
  }

  constructor() {
    super();
    this.active = false;
    this.frame = null;
    this.returnFocus = null;
    this.pressedBackdrop = false;
    this.observer = new MutationObserver(() => this.distribute());
  }

  get open() {
    return dsBoolAttr(this, 'open');
  }

  set open(on) {
    dsSetBoolAttr(this, 'open', Boolean(on));
  }

  connectedCallback() {
    this.build();
    this.distribute();
    this.observer.observe(this, { childList: true });
    this.sync();
    if (this.open) this.enter();
  }

  disconnectedCallback() {
    this.observer.disconnect();
    this.leave();
  }

  attributeChangedCallback(name) {
    if (!this.backdrop) return;
    if (name === 'open') {
      if (!this.isConnected) return;
      if (this.open) this.enter();
      else this.leave();
      return;
    }
    this.sync();
  }

  build() {
    if (this.backdrop) return;
    this.titleId = dsUid('ds-modal-title');
    const backdrop = document.createElement('div');
    backdrop.className = 'ds-modal-backdrop';
    backdrop.setAttribute('title', '');
    backdrop.innerHTML = `<div class="ds-modal-dialog" role="dialog" aria-modal="true" tabindex="-1">
<div class="ds-modal-header"><h2 class="ds-modal-title" id="${this.titleId}"></h2><div class="ds-modal-header-actions"><span class="ds-modal-header-slot"></span><button type="button" class="ds-modal-icon-button ds-modal-reset" aria-label="크기와 위치 되돌리기" hidden>${dsIcon('rotate-ccw')}</button><button type="button" class="ds-modal-icon-button ds-modal-close" aria-label="닫기">${dsIcon('x')}</button></div></div>
<div class="ds-modal-body"></div>
<div class="ds-modal-footer" hidden></div>
${dsModalEdges.map(edge => `<div class="ds-modal-resize ds-modal-resize-${edge}" data-edge="${edge}" role="presentation"></div>`).join('')}
<div class="ds-modal-busy" role="status" aria-live="polite" hidden><ds-spinner size="lg"></ds-spinner><span class="ds-modal-busy-label"></span></div>
</div>`;
    this.backdrop = backdrop;
    this.dialog = backdrop.querySelector('.ds-modal-dialog');
    this.header = backdrop.querySelector('.ds-modal-header');
    this.titleEl = backdrop.querySelector('.ds-modal-title');
    this.headerSlot = backdrop.querySelector('.ds-modal-header-slot');
    this.resetButton = backdrop.querySelector('.ds-modal-reset');
    this.closeButton = backdrop.querySelector('.ds-modal-close');
    this.body = backdrop.querySelector('.ds-modal-body');
    this.footer = backdrop.querySelector('.ds-modal-footer');
    this.busy = backdrop.querySelector('.ds-modal-busy');
    this.busyLabel = backdrop.querySelector('.ds-modal-busy-label');
    this.appendChild(backdrop);

    backdrop.addEventListener('pointerdown', e => {
      this.pressedBackdrop = e.target === backdrop;
    });
    backdrop.addEventListener('click', e => {
      const pressed = this.pressedBackdrop;
      this.pressedBackdrop = false;
      if (e.target !== backdrop || !pressed) return;
      if (dsModalFlag(this, 'closable') && dsModalFlag(this, 'close-on-backdrop')) this.close('backdrop');
    });
    this.closeButton.addEventListener('click', () => this.close('button'));
    this.resetButton.addEventListener('click', () => this.resetFrame());
    this.dialog.addEventListener('click', e => {
      const closer = e.target.closest('[data-close]');
      if (!closer || closer.closest('ds-modal') !== this) return;
      this.close(closer.getAttribute('data-close') || 'action');
    });
    this.header.addEventListener('pointerdown', e => this.startMove(e));
    this.header.addEventListener('dblclick', e => {
      if (!e.target.closest('button')) this.resetFrame();
    });
    for (const handle of backdrop.querySelectorAll('.ds-modal-resize')) {
      handle.addEventListener('pointerdown', e => this.startResize(e, handle.getAttribute('data-edge')));
    }
  }

  distribute() {
    if (!this.backdrop) return;
    if (this.backdrop.parentNode !== this) this.appendChild(this.backdrop);
    let moved = false;
    for (const node of [...this.childNodes]) {
      if (node === this.backdrop) continue;
      const slot = node.nodeType === 1 ? node.getAttribute('data-slot') : null;
      const target = slot === 'footer' ? this.footer : slot === 'header-actions' ? this.headerSlot : this.body;
      target.appendChild(node);
      moved = true;
    }
    this.footer.hidden = !this.footer.children.length;
    if (moved && this.active && document.activeElement === this.dialog) this.focusFirst();
  }

  sync() {
    if (!this.backdrop) return;
    const title = this.getAttribute('title') ?? '';
    const size = dsModalSizes.includes(this.getAttribute('size')) ? this.getAttribute('size') : 'md';
    const closable = dsModalFlag(this, 'closable');
    this.titleEl.textContent = title;
    if (title) {
      this.dialog.setAttribute('aria-labelledby', this.titleId);
      this.dialog.removeAttribute('aria-label');
    } else {
      this.dialog.removeAttribute('aria-labelledby');
      this.dialog.setAttribute('aria-label', this.getAttribute('aria-label') ?? '대화 상자');
    }
    this.dialog.setAttribute('data-size', size);
    this.dialog.toggleAttribute('data-movable', dsModalFlag(this, 'movable'));
    this.dialog.toggleAttribute('data-resizable', dsModalFlag(this, 'resizable'));
    this.closeButton.hidden = !closable;
    const loading = dsBoolAttr(this, 'loading');
    this.busy.hidden = !loading;
    this.busyLabel.textContent = this.getAttribute('loading-label') ?? '';
    if (loading) this.dialog.setAttribute('aria-busy', 'true');
    else this.dialog.removeAttribute('aria-busy');
  }

  show() {
    if (this.open) return;
    this.setAttribute('open', '');
    dsEmit(this, 'open', {});
  }

  close(reason = 'api') {
    if (!this.open) return false;
    if (!dsEmit(this, 'before-close', { reason })) return false;
    this.removeAttribute('open');
    dsEmit(this, 'close', { reason });
    return true;
  }

  enter() {
    if (this.active) return;
    this.active = true;
    const focused = document.activeElement;
    this.returnFocus = focused && focused !== document.body ? focused : null;
    if (!dsModalStack.length) {
      document.addEventListener('keydown', dsModalOnKey);
      window.addEventListener('resize', dsModalOnResize);
    }
    dsModalStack.push(this);
    dsModalLock(true);
    this.backdrop.style.zIndex = `calc(var(--ds-z-modal) + ${Math.min(dsModalStack.length - 1, 9)})`;
    this.setFrame(null);
    this.focusFirst();
  }

  leave() {
    if (!this.active) return;
    this.active = false;
    const index = dsModalStack.indexOf(this);
    if (index >= 0) dsModalStack.splice(index, 1);
    if (!dsModalStack.length) {
      document.removeEventListener('keydown', dsModalOnKey);
      window.removeEventListener('resize', dsModalOnResize);
    }
    dsModalLock(false);
    const back = this.returnFocus;
    this.returnFocus = null;
    if (back?.isConnected) back.focus();
  }

  focusables() {
    return [...this.dialog.querySelectorAll(dsModalFocusable)].filter(el => el.offsetParent !== null && el.closest('ds-modal') === this);
  }

  focusFirst() {
    const items = this.focusables();
    const wanted =
      items.find(el => el.hasAttribute('autofocus')) ??
      items.find(el => this.body.contains(el)) ??
      items.find(el => this.footer.contains(el)) ??
      this.dialog;
    wanted.focus();
  }

  handleKey(event) {
    if (event.key === 'Escape') {
      if (event.defaultPrevented) return;
      event.preventDefault();
      if (dsModalFlag(this, 'closable') && dsModalFlag(this, 'close-on-esc')) this.close('esc');
      return;
    }
    if (event.key !== 'Tab') return;
    const focused = document.activeElement;
    if (!focused || focused === document.body) {
      event.preventDefault();
      this.focusFirst();
      return;
    }
    if (focused === this.dialog && event.shiftKey) {
      event.preventDefault();
      const items = this.focusables();
      (items[items.length - 1] ?? this.dialog).focus();
      return;
    }
    if (this.dialog.contains(focused)) dsTrapFocus(this.dialog, event);
  }

  setFrame(frame) {
    this.frame = frame;
    const style = this.dialog.style;
    this.dialog.toggleAttribute('data-pinned', Boolean(frame));
    this.resetButton.hidden = !frame;
    style.left = frame ? `${frame.x}px` : '';
    style.top = frame ? `${frame.y}px` : '';
    style.width = frame ? `${frame.w}px` : '';
    style.height = frame ? `${frame.h}px` : '';
  }

  resetFrame() {
    this.setFrame(null);
  }

  clampFrame() {
    if (this.frame) this.setFrame(dsModalMoved(this.frame, this.frame.x, this.frame.y));
  }

  pin() {
    if (this.frame) return this.frame;
    if (window.innerWidth <= dsModalLimits.minViewport) return null;
    const rect = this.dialog.getBoundingClientRect();
    this.setFrame({ x: rect.left, y: rect.top, w: rect.width, h: rect.height });
    return this.frame;
  }

  startMove(event) {
    if (!dsModalFlag(this, 'movable') || event.button !== 0) return;
    if (event.target.closest('button, a, input, select, textarea, .ds-modal-header-slot')) return;
    const start = this.pin();
    if (!start) return;
    const origin = { px: event.clientX, py: event.clientY, x: start.x, y: start.y };
    dsModalTrack(event, e => {
      if (this.frame) this.setFrame(dsModalMoved(this.frame, origin.x + e.clientX - origin.px, origin.y + e.clientY - origin.py));
    });
  }

  startResize(event, edge) {
    if (!dsModalFlag(this, 'resizable') || event.button !== 0) return;
    const start = this.pin();
    if (!start) return;
    const origin = { px: event.clientX, py: event.clientY, frame: { ...start } };
    event.stopPropagation();
    dsModalTrack(event, e => this.setFrame(dsModalResized(origin.frame, edge, e.clientX - origin.px, e.clientY - origin.py)));
  }
}

dsDefine('ds-modal', DsModal);

function dsModalAsk({ title = '', size = 'sm', content = '', actions = [], role = 'alertdialog', describedBy = '', setup }) {
  return new Promise(resolve => {
    const modal = document.createElement('ds-modal');
    modal.setAttribute('size', size);
    modal.setAttribute('movable', 'false');
    modal.setAttribute('resizable', 'false');
    modal.setAttribute('data-transient', '');
    if (title) modal.setAttribute('title', title);
    const body = document.createElement('div');
    body.className = 'ds-modal-ask';
    body.innerHTML = content;
    modal.appendChild(body);
    for (const action of actions) {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = action.className;
      button.textContent = action.label;
      button.setAttribute('data-slot', 'footer');
      button.setAttribute('data-action', action.reason);
      if (action.autofocus) button.setAttribute('autofocus', '');
      button.addEventListener('click', () => (action.onClick ? action.onClick(modal) : modal.close(action.reason)));
      modal.appendChild(button);
    }
    modal.addEventListener('close', e => {
      if (e.target !== modal) return;
      modal.remove();
      resolve(e.detail.reason);
    });
    document.body.appendChild(modal);
    modal.dialog.setAttribute('role', role);
    if (describedBy) modal.dialog.setAttribute('aria-describedby', describedBy);
    setup?.(modal);
    modal.show();
  });
}

function dsModalMessage(message, tone, id) {
  const icon = dsModalToneIcons[tone] ? `<span class="ds-modal-ask-icon" data-tone="${tone}">${dsModalToneIcons[tone]}</span>` : '';
  return `<div class="ds-modal-ask-row">${icon}<p class="ds-modal-ask-message" id="${id}">${dsEscape(message)}</p></div>`;
}

const dsModalOptions = options => (typeof options === 'string' ? { message: options } : (options ?? {}));
const dsModalConfirmClass = tone => (tone === 'danger' ? 'ds-button ds-button-danger' : 'ds-button');

dsApi.confirm = options => {
  const { title = '확인', message = '', confirmText = '확인', cancelText = '취소', tone = 'info' } = dsModalOptions(options);
  const id = dsUid('ds-modal-message');
  return dsModalAsk({
    title,
    describedBy: id,
    content: dsModalMessage(message, tone, id),
    actions: [
      { label: cancelText, reason: 'cancel', className: 'ds-button ds-button-secondary' },
      { label: confirmText, reason: 'confirm', className: dsModalConfirmClass(tone), autofocus: true },
    ],
  }).then(reason => reason === 'confirm');
};

dsApi.alert = options => {
  const { title = '알림', message = '', confirmText = '확인', tone = 'info' } = dsModalOptions(options);
  const id = dsUid('ds-modal-message');
  return dsModalAsk({
    title,
    describedBy: id,
    content: dsModalMessage(message, tone, id),
    actions: [{ label: confirmText, reason: 'confirm', className: 'ds-button', autofocus: true }],
  }).then(() => undefined);
};

dsApi.prompt = options => {
  const {
    title = '입력',
    label = '',
    value = '',
    placeholder = '',
    validate,
    confirmText = '확인',
    cancelText = '취소',
    required = true,
    requiredMessage = '값을 입력하세요.',
    maxLength = 0,
    tooLongMessage = '',
  } = dsModalOptions(options);
  const inputId = dsUid('ds-modal-input');
  const errorId = dsUid('ds-modal-error');
  let result = null;
  let input = null;
  let error = null;
  const fail = text => {
    error.textContent = text;
    error.hidden = false;
    input.setAttribute('aria-invalid', 'true');
    input.focus();
  };
  const submit = async modal => {
    if (dsBoolAttr(modal, 'loading')) return;
    const text = input.value.trim();
    if (required && !text) return fail(requiredMessage);
    if (maxLength > 0 && text.length > maxLength) return fail(tooLongMessage || `${maxLength}자까지 입력할 수 있습니다.`);
    let problem = null;
    if (typeof validate === 'function') {
      modal.setAttribute('loading', '');
      try {
        problem = await validate(text);
      } catch (e) {
        problem = String(e?.message ?? e);
      }
      modal.removeAttribute('loading');
    }
    if (typeof problem === 'string' && problem) return fail(problem);
    if (problem === false) return fail('올바르지 않은 값입니다.');
    result = text;
    modal.close('confirm');
  };
  return dsModalAsk({
    title,
    role: 'dialog',
    content: `<label class="ds-field" for="${inputId}"><span class="ds-field-label">${dsEscape(label)}</span><input class="ds-input" id="${inputId}" type="text" autocomplete="off" autofocus aria-describedby="${errorId}" value="${dsEscape(value)}" placeholder="${dsEscape(placeholder)}" /><span class="ds-field-error" id="${errorId}" role="alert" hidden></span></label>`,
    actions: [
      { label: cancelText, reason: 'cancel', className: 'ds-button ds-button-secondary' },
      { label: confirmText, reason: 'confirm', className: 'ds-button', onClick: submit },
    ],
    setup: modal => {
      input = modal.querySelector('.ds-input');
      error = modal.querySelector('.ds-field-error');
      if (!label) modal.querySelector('.ds-field-label').hidden = true;
      if (!label) input.setAttribute('aria-label', title);
      input.addEventListener('input', () => {
        error.hidden = true;
        input.removeAttribute('aria-invalid');
      });
      input.addEventListener('keydown', e => {
        if (e.key !== 'Enter' || e.isComposing) return;
        e.preventDefault();
        submit(modal);
      });
      queueMicrotask(() => input.select());
    },
  }).then(reason => (reason === 'confirm' ? result : null));
};

dsApi.confirmList = options => {
  const {
    title = '확인',
    message = '',
    items = [],
    confirmText = '확인',
    cancelText = '취소',
    warning = '',
    tone = 'info',
    limit = 5,
    countLabel = '대상',
  } = dsModalOptions(options);
  const id = dsUid('ds-modal-message');
  const shown = items.slice(0, limit > 0 ? limit : items.length);
  const rest = items.length - shown.length;
  const rows = shown
    .map(item => {
      const entry = typeof item === 'string' ? { label: item } : (item ?? {});
      const sub = entry.sub ? `<span class="ds-modal-ask-item-sub">${dsEscape(entry.sub)}</span>` : '';
      return `<li class="ds-modal-ask-item"><span class="ds-modal-ask-item-label">${dsEscape(entry.label)}</span>${sub}</li>`;
    })
    .join('');
  const more = rest > 0 ? `<li class="ds-modal-ask-item ds-modal-ask-more">외 ${rest}건</li>` : '';
  const list = items.length
    ? `<div class="ds-modal-ask-targets"><p class="ds-modal-ask-count">${dsEscape(countLabel)} ${items.length}건</p><ul class="ds-modal-ask-list">${rows}${more}</ul></div>`
    : '';
  const caution = warning ? `<p class="ds-modal-ask-warning">${dsIcon('triangle-alert')}<span>${dsEscape(warning)}</span></p>` : '';
  return dsModalAsk({
    title,
    describedBy: id,
    content: `<p class="ds-modal-ask-message" id="${id}">${dsEscape(message)}</p>${list}${caution}`,
    actions: [
      { label: cancelText, reason: 'cancel', className: 'ds-button ds-button-secondary' },
      { label: confirmText, reason: 'confirm', className: dsModalConfirmClass(tone), autofocus: true },
    ],
  }).then(reason => reason === 'confirm');
};

function dsMhGridFromRows(rows) {
  const occupied = [];
  const cells = [];
  const depth = Math.max(1, rows.length);
  let width = 0;
  rows.forEach((row, r) => {
    occupied[r] ??= [];
    let c = 0;
    for (const def of Array.isArray(row) ? row : []) {
      if (!def) continue;
      while (occupied[r][c]) c++;
      const colspan = Math.max(1, parseInt(def.colspan, 10) || 1);
      const rowspan = Math.max(1, Math.min(depth - r, parseInt(def.rowspan, 10) || 1));
      for (let rr = r; rr < r + rowspan; rr++) {
        occupied[rr] ??= [];
        for (let cc = c; cc < c + colspan; cc++) occupied[rr][cc] = true;
      }
      cells.push({ label: String(def.label ?? ''), row: r, col: c, colspan, rowspan, def, leaf: null });
      c += colspan;
      width = Math.max(width, c);
    }
  });
  return { cells, width, depth };
}

function dsMhGridFixedCount(cells, wanted, total) {
  let fixed = Math.max(0, Math.min(total, parseInt(wanted, 10) || 0));
  let moved = true;
  while (moved && fixed > 0 && fixed < total) {
    moved = false;
    for (const cell of cells) {
      if (cell.col < fixed && cell.col + cell.colspan > fixed) {
        fixed = cell.col + cell.colspan;
        moved = true;
      }
    }
  }
  return fixed >= total ? 0 : fixed;
}

class DsMhGrid extends DsGridBase {
  static get observedAttributes() {
    return ['fixed-columns', 'height', 'fill-height', 'empty-text', 'loading', 'sticky-total', 'striped', 'data-density'];
  }

  constructor() {
    super();
    this._px = 'ds-mhgrid';
    this._headers = [];
    this._columnDefs = null;
    this._fixed = null;
    this._fixedCount = 0;
    this._hover = null;
    this._panes = [];
  }

  _upgradable() {
    return [...super._upgradable(), 'headers', 'columns', 'fixedColumns'];
  }

  get headers() {
    return this._headers;
  }

  set headers(value) {
    this._headers = Array.isArray(value) ? value : [];
    this._autoWidths.clear();
    this._sel.clear();
    this._invalidate();
  }

  get columns() {
    return this._columnDefs;
  }

  set columns(value) {
    this._columnDefs = Array.isArray(value) ? value : null;
    this._autoWidths.clear();
    this._sel.clear();
    this._invalidate();
  }

  get fixedColumns() {
    return this._fixed ?? (parseInt(this.getAttribute('fixed-columns'), 10) || 0);
  }

  set fixedColumns(value) {
    this._fixed = value == null ? null : parseInt(value, 10) || 0;
    this._invalidate();
  }

  get fixedCount() {
    this._flush();
    return this._fixedCount;
  }

  get leafColumns() {
    this._flush();
    return this._leaves.map(col => ({ key: col.key, label: col.label, title: col.title, width: col.width }));
  }

  _build() {
    const px = this._px;
    const pane = name => `<div class="${px}-pane" data-pane="${name}"><div class="${px}-head" role="rowgroup"></div><div class="${px}-body" role="rowgroup"></div><div class="${px}-foot" role="rowgroup"></div></div>`;
    this.innerHTML = `<div class="${px}-viewport" role="grid" tabindex="0" aria-multiselectable="true"><div class="${px}-canvas">${pane('fixed')}${pane('scroll')}</div><div class="${px}-empty" hidden></div></div><div class="${px}-status" aria-live="polite" hidden></div><div class="${px}-loading" role="status" hidden></div>${this._probeHtml()}`;
    this._viewport = this.querySelector(`.${px}-viewport`);
    this._canvas = this.querySelector(`.${px}-canvas`);
    this._empty = this.querySelector(`.${px}-empty`);
    this._status = this.querySelector(`.${px}-status`);
    this._loading = this.querySelector(`.${px}-loading`);
    this._probe = this.querySelector(`.${px}-probe`);
    this._panes = ['fixed', 'scroll'].map(name => {
      const el = this.querySelector(`[data-pane="${name}"]`);
      return { name, el, head: el.querySelector(`.${px}-head`), body: el.querySelector(`.${px}-body`), foot: el.querySelector(`.${px}-foot`), from: 0, to: 0 };
    });
  }

  _isTotal(row) {
    const fn = this.rowClass;
    return typeof fn === 'function' && String(fn(row) ?? '').split(/\s+/).includes('total');
  }

  _model() {
    const source = this._headers;
    const extra = Array.isArray(this._columnDefs) ? this._columnDefs : [];
    let cells;
    let defs;
    let depth;
    if (source.some(Array.isArray)) {
      const parsed = dsMhGridFromRows(source);
      cells = parsed.cells;
      depth = parsed.depth;
      defs = Array.from({ length: parsed.width || extra.length }, (_, i) => {
        const owner = cells.filter(c => c.col === i && c.colspan === 1).sort((a, b) => b.row + b.rowspan - (a.row + a.rowspan))[0];
        if (owner) owner.leaf = i;
        const { colspan, rowspan, children, ...rest } = owner?.def ?? {};
        const own = extra[i] ?? {};
        return { ...rest, ...own, key: own.key ?? rest.key ?? `c${i}`, label: own.label ?? rest.label ?? '' };
      });
    } else {
      const header = dsGridHeader(dsGridTree(source));
      cells = header.cells;
      depth = header.depth;
      defs = header.leaves.map(leaf => ({ ...leaf.def, ...(extra.find(e => e && e.key === leaf.def.key) ?? {}) }));
    }
    this._headCells = cells;
    this._depth = depth;
    this._leaves = defs.map((def, i) => dsGridLeaf(def, i));
    this._titles();
    const total = this._leaves.length;
    this._fixedCount = dsMhGridFixedCount(cells, this.fixedColumns, total);
    const rows = this._rows;
    const totals = dsBoolAttr(this, 'sticky-total') ? rows.filter(row => this._isTotal(row)) : [];
    const regular = totals.length ? rows.filter(row => !this._isTotal(row)) : rows;
    this._view = totals.length ? [...regular, ...totals] : rows;
    this._bodyCount = regular.length;
    this._resolveWidths(this._viewport.clientWidth);
    let x = 0;
    for (const col of this._leaves) {
      col.left = x;
      x += col.width;
      col.pin = col.index < this._fixedCount ? 'left' : null;
      col.style = `width:${col.width}px;`;
    }
    this._totalW = x;
    const fixedW = this._leaves.slice(0, this._fixedCount).reduce((sum, c) => sum + c.width, 0);
    const m = this._metrics;
    this._info = { leftW: fixedW, rightW: 0, headH: m.head * depth, footH: m.row * totals.length };
    this._panes[0].from = 0;
    this._panes[0].to = this._fixedCount;
    this._panes[1].from = this._fixedCount;
    this._panes[1].to = total;
  }

  _draw() {
    const m = this._metrics;
    const vp = this._viewport;
    vp.setAttribute('aria-rowcount', String(this._view.length + this._depth));
    vp.setAttribute('aria-colcount', String(this._leaves.length));
    this._canvas.style.width = `${this._totalW}px`;
    for (const pane of this._panes) {
      const cols = this._leaves.slice(pane.from, pane.to);
      pane.el.hidden = !cols.length;
      pane.el.style.width = `${cols.reduce((sum, c) => sum + c.width, 0)}px`;
      pane.head.style.gridTemplateColumns = cols.map(c => `${c.width}px`).join(' ');
      pane.head.innerHTML = this._headHtml(pane.from, pane.to);
      pane.body.style.height = `${this._bodyCount * m.row}px`;
      let foot = '';
      for (let r = this._bodyCount; r < this._view.length; r++) foot += this._rowHtml(this._view[r], r, pane);
      pane.foot.hidden = !foot;
      pane.foot.innerHTML = foot;
    }
  }

  _rowHtml(row, r, pane) {
    const px = this._px;
    const foot = r >= this._bodyCount;
    const tone = this._tone(row, r);
    let attrs = ` aria-rowindex="${r + this._depth + 1}" data-r="${r}"`;
    if (tone.tone) attrs += ` data-tone="${tone.tone}"`;
    if (r % 2) attrs += ' data-odd';
    let cells = '';
    for (let c = pane.from; c < pane.to; c++) cells += this._cellHtml(this._leaves[c], row, r);
    return `<div class="${px}-row${tone.cls ? ` ${dsEscape(tone.cls)}` : ''}" role="row"${attrs} style="${foot ? '' : `top:${r * this._metrics.row}px;`}">${cells}</div>`;
  }

  _renderRows() {
    if (this._edit) this._applyEdit();
    const win = this._window();
    this._win = win;
    for (const pane of this._panes) {
      let html = '';
      if (pane.to > pane.from) for (let r = win.start; r < win.end; r++) html += this._rowHtml(this._view[r], r, pane);
      pane.body.innerHTML = html;
    }
    this._paint();
    this._paintHover();
  }

  _paintHover() {
    const px = this._px;
    for (const el of this.querySelectorAll(`.${px}-row[data-hover]`)) el.removeAttribute('data-hover');
    if (this._hover == null) return;
    for (const el of this.querySelectorAll(`.${px}-row[data-r="${this._hover}"]`)) el.setAttribute('data-hover', '');
  }

  _onMouseOver(e) {
    super._onMouseOver(e);
    const row = e.target.closest?.(`.${this._px}-row`);
    const next = row ? +row.dataset.r : null;
    if (next === this._hover) return;
    this._hover = next;
    this._paintHover();
  }

  _onMouseLeave() {
    if (this._hover == null) return;
    this._hover = null;
    this._paintHover();
  }
}

dsDefine('ds-multi-header-grid', DsMhGrid);

dsApi.multiHeaderGrid = {
  fromRows: dsMhGridFromRows,
  fixedCount: dsMhGridFixedCount,
};

const dsSearchFieldText = { clear: '지우기', find: '찾기', up: '위로', down: '아래로', order: '순서 바꾸기', save: '순서 저장' };
const dsSearchFieldNative = ['text', 'number', 'password', 'email', 'tel', 'url'];
const dsSearchFieldPass = ['placeholder', 'min', 'max', 'step', 'maxlength', 'name'];

function dsSearchFieldUpgrade(el, names) {
  for (const name of names) {
    if (!Object.prototype.hasOwnProperty.call(el, name)) continue;
    const given = el[name];
    delete el[name];
    el[name] = given;
  }
}

class DsSearchField extends HTMLElement {
  static get observedAttributes() {
    return ['label', 'type', 'value', 'placeholder', 'disabled', 'clearable', 'readonly', 'required', 'invalid', 'label-width', 'searchable', 'max-tags', 'min', 'max', 'step', 'maxlength', 'name'];
  }

  constructor() {
    super();
    this._options = [];
    this._many = [];
    this._ready = false;
    this._kind = null;
    this._onChange = e => this._changed(e);
    this._onInput = e => this._typed(e);
    this._onKey = e => this._key(e);
    this._onClick = e => {
      if (e.target.closest('.ds-search-field-clear')) this._clear();
    };
  }

  get type() {
    const type = this.getAttribute('type') ?? 'text';
    return type === 'select' || type === 'multi-select' || type === 'custom' || dsSearchFieldNative.includes(type) ? type : 'text';
  }

  get options() {
    return this._options;
  }

  set options(list) {
    this._options = Array.isArray(list) ? list : [];
    if (this._control && this._kind !== 'native') this._control.options = this._options;
  }

  get value() {
    if (this.type === 'multi-select') return [...this._many];
    return this.getAttribute('value') ?? '';
  }

  set value(next) {
    if (this.type === 'multi-select') {
      this._many = (Array.isArray(next) ? next : next == null || next === '' ? [] : String(next).split(',')).map(v => String(v).trim()).filter(Boolean);
      this._apply();
      return;
    }
    const text = String(next ?? '');
    if (text === '') this.removeAttribute('value');
    else this.setAttribute('value', text);
  }

  get control() {
    return this._control ?? null;
  }

  connectedCallback() {
    dsSearchFieldUpgrade(this, ['options', 'value']);
    this.addEventListener('change', this._onChange, true);
    this.addEventListener('input', this._onInput, true);
    this.addEventListener('keydown', this._onKey);
    this.addEventListener('click', this._onClick);
    this._ready = true;
    if (this.type === 'multi-select' && this.hasAttribute('value') && !this._many.length) this.value = this.getAttribute('value');
    this._render();
  }

  disconnectedCallback() {
    this.removeEventListener('change', this._onChange, true);
    this.removeEventListener('input', this._onInput, true);
    this.removeEventListener('keydown', this._onKey);
    this.removeEventListener('click', this._onClick);
    this._ready = false;
  }

  attributeChangedCallback(name, before, after) {
    if (before === after || !this._ready) return;
    if (name === 'value' && this.type === 'multi-select') {
      this.value = after;
      return;
    }
    if (name === 'type') this._render();
    else this._apply();
  }

  focus(options) {
    this._control?.focus(options);
  }

  _render() {
    const type = this.type;
    const kind = type === 'custom' ? 'custom' : type === 'select' || type === 'multi-select' ? type : 'native';
    this.querySelector(':scope > .ds-search-field-label')?.remove();
    this.querySelector(':scope > .ds-search-field-body')?.remove();
    this._kind = kind;
    this._control = null;
    this._clearEl = null;
    this._inputId = this._inputId ?? dsUid('ds-search-field');
    const label = document.createElement(kind === 'native' ? 'label' : 'span');
    label.className = 'ds-search-field-label';
    if (kind === 'native') label.htmlFor = this._inputId;
    this._labelEl = label;
    this.prepend(label);
    if (kind !== 'custom') {
      const body = document.createElement('div');
      body.className = 'ds-search-field-body';
      if (kind === 'native') {
        body.innerHTML = `<input class="ds-search-field-input" id="${this._inputId}" autocomplete="off" /><button type="button" class="ds-search-field-clear" tabindex="-1" aria-label="${dsSearchFieldText.clear}" hidden>${dsIcon('x')}</button>`;
        this._control = body.querySelector('input');
        this._clearEl = body.querySelector('button');
      } else {
        this._control = document.createElement(kind === 'select' ? 'ds-select' : 'ds-multi-select');
        this._control.setAttribute('variant', 'bare');
        this._control.options = this._options;
        body.append(this._control);
      }
      label.after(body);
    }
    this._apply();
  }

  _apply() {
    if (!this._ready || !this._labelEl) return;
    const text = this.getAttribute('label') ?? '';
    const disabled = dsBoolAttr(this, 'disabled');
    this._labelEl.innerHTML = dsEscape(text) + (dsBoolAttr(this, 'required') ? `<span class="ds-search-field-required" aria-hidden="true">*</span>` : '');
    this._labelEl.hidden = text === '';
    this._labelEl.style.width = this.getAttribute('label-width') ?? '';
    this.setAttribute('role', 'group');
    const control = this._control;
    if (!control) return;
    if (this._kind === 'native') {
      const value = this.getAttribute('value') ?? '';
      if (control.type !== this.type) control.type = this.type;
      if (control.value !== value) control.value = value;
      for (const name of dsSearchFieldPass) {
        if (this.hasAttribute(name)) control.setAttribute(name, this.getAttribute(name));
        else control.removeAttribute(name);
      }
      control.disabled = disabled;
      control.readOnly = dsBoolAttr(this, 'readonly');
      control.required = dsBoolAttr(this, 'required');
      if (dsBoolAttr(this, 'invalid')) control.setAttribute('aria-invalid', 'true');
      else control.removeAttribute('aria-invalid');
      if (text === '' && this.hasAttribute('aria-label')) control.setAttribute('aria-label', this.getAttribute('aria-label'));
      this._clearEl.hidden = !(dsBoolAttr(this, 'clearable') && value !== '' && !disabled && !control.readOnly);
      return;
    }
    for (const name of ['placeholder', 'name', 'max-tags']) {
      if (this.hasAttribute(name)) control.setAttribute(name, this.getAttribute(name));
      else control.removeAttribute(name);
    }
    dsSetBoolAttr(control, 'disabled', disabled || dsBoolAttr(this, 'readonly'));
    dsSetBoolAttr(control, 'invalid', dsBoolAttr(this, 'invalid'));
    const label = text || this.getAttribute('aria-label');
    if (label) control.setAttribute('aria-label', label);
    else control.removeAttribute('aria-label');
    if (this._kind === 'select') {
      dsSetBoolAttr(control, 'searchable', this.getAttribute('searchable') !== 'false');
      if (this.getAttribute('clearable') === 'false') control.setAttribute('clearable', 'false');
      else control.removeAttribute('clearable');
      control.value = this.getAttribute('value') ?? '';
    } else {
      if (this.getAttribute('searchable') === 'false') control.setAttribute('searchable', 'false');
      else control.removeAttribute('searchable');
      control.value = this._many;
    }
  }

  _typed(e) {
    if (this._kind !== 'native' || e.target !== this._control) return;
    this.value = this._control.value;
  }

  _changed(e) {
    if (e.target === this || e.target !== this._control) return;
    if (this._kind === 'native') {
      e.stopPropagation();
      this.value = this._control.value;
      dsEmit(this, 'change', { value: this.value });
    } else if (this._kind === 'select') {
      this.value = e.detail?.value ?? '';
    } else {
      this._many = [...(e.detail?.value ?? [])];
    }
  }

  _key(e) {
    if (this._kind !== 'native' || e.target !== this._control) return;
    if (e.key !== 'Enter' || e.isComposing) return;
    dsEmit(this, 'search', { value: this.value });
  }

  _clear() {
    if (this._kind !== 'native' || this.value === '') return;
    this.value = '';
    this._control.focus();
    dsEmit(this, 'change', { value: '' });
  }
}

class DsSearchFieldPopup extends HTMLElement {
  static get observedAttributes() {
    return ['value', 'placeholder', 'disabled', 'readonly', 'label', 'name', 'invalid'];
  }

  get value() {
    return this.getAttribute('value') ?? '';
  }

  set value(next) {
    const text = String(next ?? '');
    if (text === '') this.removeAttribute('value');
    else this.setAttribute('value', text);
  }

  connectedCallback() {
    dsSearchFieldUpgrade(this, ['value']);
    if (!this._input) {
      this.innerHTML = `<input type="text" class="ds-popup-input-field" autocomplete="off" /><button type="button" class="ds-popup-input-button">${dsIcon('search')}</button>`;
      this._input = this.querySelector('input');
      this._button = this.querySelector('button');
      this._button.addEventListener('click', () => this._open());
      this._input.addEventListener('keydown', e => {
        if (e.key === 'Enter' && !e.isComposing && this._input.readOnly) {
          e.preventDefault();
          this._open();
        }
      });
      this._input.addEventListener('input', e => {
        e.stopPropagation();
        this.value = this._input.value;
      });
      this._input.addEventListener('change', e => {
        e.stopPropagation();
        this.value = this._input.value;
        dsEmit(this, 'change', { value: this.value });
      });
    }
    this._apply();
  }

  attributeChangedCallback(name, before, after) {
    if (before !== after) this._apply();
  }

  focus(options) {
    this._button?.focus(options);
  }

  _open() {
    if (dsBoolAttr(this, 'disabled')) return;
    dsEmit(this, 'open', { value: this.value });
  }

  _apply() {
    if (!this._input) return;
    const disabled = dsBoolAttr(this, 'disabled');
    const label = this.getAttribute('label') ?? dsSearchFieldText.find;
    if (this._input.value !== this.value) this._input.value = this.value;
    this._input.readOnly = this.getAttribute('readonly') !== 'false';
    this._input.disabled = disabled;
    this._button.disabled = disabled;
    this._button.title = label;
    this._button.setAttribute('aria-label', label);
    for (const name of ['placeholder', 'name']) {
      if (this.hasAttribute(name)) this._input.setAttribute(name, this.getAttribute(name));
      else this._input.removeAttribute(name);
    }
    if (dsBoolAttr(this, 'invalid')) this._input.setAttribute('aria-invalid', 'true');
    else this._input.removeAttribute('aria-invalid');
  }
}

class DsSearchFieldOrder extends HTMLElement {
  static get observedAttributes() {
    return ['disabled', 'disabled-up', 'disabled-down', 'disabled-save', 'save', 'save-label'];
  }

  connectedCallback() {
    if (!this._built) {
      this._built = true;
      this.setAttribute('role', 'group');
      if (!this.hasAttribute('aria-label')) this.setAttribute('aria-label', dsSearchFieldText.order);
      this.innerHTML =
        `<button type="button" class="ds-button ds-button-secondary ds-button-icon ds-button-sm ds-order-controls-button" data-move="down" aria-label="${dsSearchFieldText.down}" title="${dsSearchFieldText.down}">${dsIcon('arrow-down')}</button>` +
        `<button type="button" class="ds-button ds-button-secondary ds-button-icon ds-button-sm ds-order-controls-button" data-move="up" aria-label="${dsSearchFieldText.up}" title="${dsSearchFieldText.up}">${dsIcon('arrow-up')}</button>` +
        `<button type="button" class="ds-button ds-button-sm ds-order-controls-save" hidden>${dsIcon('save')}<span></span></button>`;
      this.addEventListener('click', e => {
        const button = e.target.closest('button');
        if (!button || button.disabled || !this.contains(button)) return;
        if (button.hasAttribute('data-move')) dsEmit(this, 'move', { direction: button.getAttribute('data-move') });
        else dsEmit(this, 'save', {});
      });
    }
    this._apply();
  }

  attributeChangedCallback(name, before, after) {
    if (before !== after) this._apply();
  }

  _apply() {
    if (!this._built) return;
    const off = dsBoolAttr(this, 'disabled');
    this.querySelector('[data-move="up"]').disabled = off || dsBoolAttr(this, 'disabled-up');
    this.querySelector('[data-move="down"]').disabled = off || dsBoolAttr(this, 'disabled-down');
    const save = this.querySelector('.ds-order-controls-save');
    save.hidden = !(dsBoolAttr(this, 'save') || this.hasAttribute('save-label'));
    save.disabled = off || dsBoolAttr(this, 'disabled-save');
    save.querySelector('span').textContent = this.getAttribute('save-label') || dsSearchFieldText.save;
  }
}

dsDefine('ds-search-field', DsSearchField);
dsDefine('ds-popup-input', DsSearchFieldPopup);
dsDefine('ds-order-controls', DsSearchFieldOrder);

const dsSelectText = {
  placeholder: '선택',
  multiPlaceholder: '선택(여러 개)',
  clear: '지우기',
  search: '검색',
  empty: '결과 없음',
  selectAll: '전체 선택',
  deselectAll: '전체 해제',
  remove: '빼기',
};

function dsSelectNormalize(list) {
  return (Array.isArray(list) ? list : []).map(o =>
    o !== null && typeof o === 'object'
      ? { value: String(o.value ?? ''), label: String(o.label ?? o.value ?? ''), disabled: !!o.disabled }
      : { value: String(o ?? ''), label: String(o ?? ''), disabled: false },
  );
}

function dsSelectFilter(options, query) {
  const q = String(query ?? '').trim().toLowerCase();
  if (!q) return options;
  return options.filter(o => o.label.toLowerCase().includes(q) || o.value.toLowerCase().includes(q));
}

function dsSelectUpgrade(el, names) {
  for (const name of names) {
    if (!Object.prototype.hasOwnProperty.call(el, name)) continue;
    const value = el[name];
    delete el[name];
    el[name] = value;
  }
}

class DsSelectBase extends HTMLElement {
  constructor() {
    super();
    this._given = null;
    this._children = [];
    this._view = [];
    this._active = -1;
    this._query = '';
    this._open = false;
    this._built = false;
  }

  get options() {
    return this._given ?? this._children;
  }

  set options(list) {
    this._given = list == null ? null : dsSelectNormalize(list);
    this._sync();
  }

  get isOpen() {
    return this._open;
  }

  get _multi() {
    return false;
  }

  get _searchable() {
    return dsBoolAttr(this, 'searchable');
  }

  get _disabled() {
    return dsBoolAttr(this, 'disabled');
  }

  connectedCallback() {
    dsSelectUpgrade(this, ['options', 'value']);
    if (!this._built) this._build();
    this._readChildren();
    this._observer = new MutationObserver(() => {
      this._readChildren();
      this._sync();
    });
    this._observer.observe(this, { childList: true });
    if (document.readyState === 'loading') {
      this._onReady = () => {
        this._readChildren();
        this._sync();
      };
      document.addEventListener('DOMContentLoaded', this._onReady, { once: true });
    }
    this._sync();
  }

  disconnectedCallback() {
    this._observer?.disconnect();
    if (this._onReady) document.removeEventListener('DOMContentLoaded', this._onReady);
    this._popover?.close('detach');
  }

  attributeChangedCallback(name, before, after) {
    if (before === after) return;
    this._attr(name, after);
    this._sync();
  }

  _attr() {}

  _readChildren() {
    const nodes = [...this.children].filter(c => c.tagName === 'OPTION');
    this._children = nodes.map(n => ({
      value: n.getAttribute('value') ?? n.textContent.trim(),
      label: n.textContent.trim(),
      disabled: n.hasAttribute('disabled'),
    }));
    this._childSelected = nodes.filter(n => n.hasAttribute('selected')).map(n => n.getAttribute('value') ?? n.textContent.trim());
  }

  _build() {
    this._built = true;
    this._listId = dsUid('ds-select-list');
    this._valueId = dsUid('ds-select-value');
    const control = document.createElement('div');
    control.className = 'ds-select-control';
    control.innerHTML =
      `<button type="button" class="ds-select-trigger" aria-haspopup="listbox" aria-expanded="false" aria-controls="${this._listId}"></button>` +
      `<span class="ds-select-value" id="${this._valueId}"></span>` +
      `<button type="button" class="ds-select-clear" tabindex="-1" aria-label="${dsSelectText.clear}" hidden>${dsIcon('x')}</button>` +
      `<span class="ds-select-chevron">${dsIcon('chevron-down')}</span>`;
    const form = document.createElement('span');
    form.className = 'ds-select-form';
    form.hidden = true;
    this.append(control, form);
    this._control = control;
    this._form = form;
    this._trigger = control.querySelector('.ds-select-trigger');
    this._valueEl = control.querySelector('.ds-select-value');
    this._clearEl = control.querySelector('.ds-select-clear');

    const panel = document.createElement('div');
    panel.className = 'ds-select-panel';
    this._panel = panel;
    this._popover = new DsPopover(control, panel, { onClose: () => this._afterClose() });

    this._trigger.addEventListener('click', () => this.toggleList());
    this._trigger.addEventListener('keydown', e => this._onKey(e));
    this._trigger.addEventListener('keyup', e => {
      if (e.key === ' ') e.preventDefault();
    });
    this._clearEl.addEventListener('click', e => {
      e.stopPropagation();
      this._clear();
    });
    this._valueEl.addEventListener('click', e => {
      const remove = e.target.closest('[data-remove]');
      if (!remove) return;
      e.stopPropagation();
      this._removeTag(remove.getAttribute('data-remove'));
    });
    panel.addEventListener('mousedown', e => {
      if (!e.target.closest('.ds-select-search-input')) e.preventDefault();
    });
    panel.addEventListener('keydown', e => this._onKey(e));
    panel.addEventListener('input', e => {
      if (!e.target.closest('.ds-select-search-input')) return;
      e.stopPropagation();
      this._query = e.target.value;
      this._renderList();
      this._setActive(this._firstEnabled(), true);
      this._popover.reposition();
    });
    panel.addEventListener('mousemove', e => {
      const item = e.target.closest('[role="option"]');
      if (!item) return;
      const index = Number(item.getAttribute('data-index'));
      if (index !== this._active && !this._view[index]?.disabled) this._setActive(index, false);
    });
    panel.addEventListener('click', e => {
      if (e.target.closest('.ds-select-all')) {
        this._toggleAll();
        return;
      }
      const item = e.target.closest('[role="option"]');
      if (!item) return;
      const option = this._view[Number(item.getAttribute('data-index'))];
      if (option && !option.disabled) this._pick(option);
    });
  }

  openList() {
    if (this._open || this._disabled || !this._built || !this.isConnected) return;
    this._readChildren();
    this._open = true;
    this._query = '';
    this._panel.className = `ds-select-panel${this._multi ? ' ds-select-panel-multi' : ''}`;
    this._panel.innerHTML =
      (this._searchable
        ? `<div class="ds-select-search">${dsIcon('search')}<input type="text" class="ds-select-search-input" autocomplete="off" spellcheck="false" placeholder="${dsEscape(this.getAttribute('search-placeholder') ?? dsSelectText.search)}" aria-label="${dsSelectText.search}" aria-autocomplete="list" aria-controls="${this._listId}" /></div>`
        : '') +
      this._panelHead() +
      `<ul class="ds-select-list" role="listbox" id="${this._listId}"${this._multi ? ' aria-multiselectable="true"' : ''}></ul>` +
      `<div class="ds-select-empty" hidden>${dsEscape(this.getAttribute('empty-text') ?? dsSelectText.empty)}</div>`;
    this._listEl = this._panel.querySelector('.ds-select-list');
    this._emptyEl = this._panel.querySelector('.ds-select-empty');
    this._searchEl = this._panel.querySelector('.ds-select-search-input');
    this._renderList();
    this._popover.open();
    this._trigger.setAttribute('aria-expanded', 'true');
    this.setAttribute('data-open', '');
    this._setActive(this._initialActive(), true);
    if (this._searchEl) this._searchEl.focus();
  }

  closeList(focusTrigger = false) {
    if (!this._open) return;
    this._popover.close('api');
    if (focusTrigger) this._trigger.focus();
  }

  toggleList() {
    if (this._open) this.closeList();
    else this.openList();
  }

  focus(options) {
    this._trigger?.focus(options);
  }

  _afterClose() {
    this._open = false;
    this._active = -1;
    this._query = '';
    this._trigger.setAttribute('aria-expanded', 'false');
    this._trigger.removeAttribute('aria-activedescendant');
    this.removeAttribute('data-open');
  }

  _panelHead() {
    return '';
  }

  _renderList() {
    if (!this._open) return;
    this._view = dsSelectFilter(this.options, this._searchable ? this._query : '');
    this._listEl.innerHTML = this._view
      .map((o, i) => {
        const selected = this._isSelected(o.value);
        return `<li class="ds-select-option" role="option" id="${this._listId}-${i}" data-index="${i}" aria-selected="${selected}"${o.disabled ? ' aria-disabled="true"' : ''}>${this._optionHtml(o, selected)}</li>`;
      })
      .join('');
    this._listEl.hidden = !this._view.length;
    this._emptyEl.hidden = !!this._view.length;
    if (this._active >= this._view.length) this._active = -1;
    this._markActive();
  }

  _markActive() {
    const id = this._active >= 0 ? `${this._listId}-${this._active}` : '';
    for (const item of this._listEl.children) item.toggleAttribute('data-active', item.id === id);
    for (const el of [this._trigger, this._searchEl]) {
      if (!el) continue;
      if (id) el.setAttribute('aria-activedescendant', id);
      else el.removeAttribute('aria-activedescendant');
    }
  }

  _setActive(index, scroll) {
    this._active = index;
    this._markActive();
    if (scroll && index >= 0) dsScrollIntoList(this._listEl, index);
  }

  _firstEnabled() {
    return this._view.findIndex(o => !o.disabled);
  }

  _step(direction) {
    let index = this._active;
    for (;;) {
      index += direction;
      if (index < 0 || index >= this._view.length) return this._active;
      if (!this._view[index].disabled) return index;
    }
  }

  _edge(direction) {
    const order = this._view.map((o, i) => i).filter(i => !this._view[i].disabled);
    if (!order.length) return -1;
    return direction > 0 ? order[order.length - 1] : order[0];
  }

  _onKey(e) {
    if (this._disabled) return;
    const inSearch = e.target === this._searchEl;
    if (!this._open) {
      if (e.key === 'Enter' || e.key === ' ' || e.key === 'ArrowDown') {
        e.preventDefault();
        this.openList();
      }
      return;
    }
    switch (e.key) {
      case 'ArrowDown':
        e.preventDefault();
        this._setActive(this._step(1), true);
        break;
      case 'ArrowUp':
        e.preventDefault();
        this._setActive(this._active < 0 ? this._edge(1) : this._step(-1), true);
        break;
      case 'Home':
        if (inSearch) break;
        e.preventDefault();
        this._setActive(this._edge(-1), true);
        break;
      case 'End':
        if (inSearch) break;
        e.preventDefault();
        this._setActive(this._edge(1), true);
        break;
      case ' ':
        if (inSearch) break;
        e.preventDefault();
        if (this._view[this._active]) this._pick(this._view[this._active]);
        break;
      case 'Enter':
        e.preventDefault();
        e.stopPropagation();
        if (this._view[this._active]) this._pick(this._view[this._active]);
        break;
      case 'Escape':
        e.preventDefault();
        e.stopPropagation();
        this.closeList(true);
        break;
      case 'Tab':
        this.closeList(inSearch);
        break;
    }
  }

  _syncForm(values) {
    const name = this.getAttribute('name');
    this._form.innerHTML = name ? values.map(v => `<input type="hidden" name="${dsEscape(name)}" value="${dsEscape(v)}" />`).join('') : '';
  }

  _syncCommon() {
    const disabled = this._disabled;
    this._trigger.disabled = disabled;
    if (dsBoolAttr(this, 'invalid')) this._trigger.setAttribute('aria-invalid', 'true');
    else this._trigger.removeAttribute('aria-invalid');
    const label = this.getAttribute('aria-label');
    if (label) {
      this._trigger.setAttribute('aria-label', label);
      this._trigger.setAttribute('aria-describedby', this._valueId);
      this._trigger.removeAttribute('aria-labelledby');
    } else {
      this._trigger.removeAttribute('aria-label');
      this._trigger.removeAttribute('aria-describedby');
      this._trigger.setAttribute('aria-labelledby', this._valueId);
    }
    if (disabled && this._open) this.closeList();
  }

  _sync() {
    if (!this._built) return;
    this._syncCommon();
    this._syncValue();
    if (this._open) this._renderList();
  }
}

class DsSelect extends DsSelectBase {
  static get observedAttributes() {
    return ['value', 'placeholder', 'disabled', 'searchable', 'clearable', 'invalid', 'name', 'aria-label'];
  }

  get value() {
    return this.getAttribute('value') ?? '';
  }

  set value(next) {
    const text = String(next ?? '');
    if (text === '') this.removeAttribute('value');
    else this.setAttribute('value', text);
  }

  get selectedOption() {
    const value = this.value;
    return value === '' ? null : (this.options.find(o => o.value === value) ?? null);
  }

  _isSelected(value) {
    return this.value !== '' && value === this.value;
  }

  _initialActive() {
    return this._view.findIndex(o => this._isSelected(o.value));
  }

  _optionHtml(option, selected) {
    return `<span class="ds-select-option-label">${dsEscape(option.label)}</span>${selected ? `<span class="ds-select-option-check">${dsIcon('check')}</span>` : ''}`;
  }

  _readChildren() {
    super._readChildren();
    if (this._childSelected.length && !this.hasAttribute('value') && !this._seeded) {
      this._seeded = true;
      this.setAttribute('value', this._childSelected[0]);
    }
  }

  _pick(option) {
    const changed = option.value !== this.value;
    this.value = option.value;
    this.closeList(true);
    if (changed) dsEmit(this, 'change', { value: this.value });
  }

  _clear() {
    if (this.value === '' || this._disabled) return;
    this.value = '';
    this._trigger.focus();
    dsEmit(this, 'change', { value: '' });
  }

  _removeTag() {}

  _toggleAll() {}

  _syncValue() {
    const option = this.selectedOption;
    const clearable = this.getAttribute('clearable') !== 'false';
    this._valueEl.textContent = option ? option.label : (this.getAttribute('placeholder') ?? dsSelectText.placeholder);
    this._valueEl.toggleAttribute('data-placeholder', !option);
    this._clearEl.hidden = !(this.value !== '' && clearable && !this._disabled);
    dsSetBoolAttr(this, 'data-has-value', this.value !== '');
    this._syncForm(this.value === '' ? [] : [this.value]);
  }
}

class DsSelectMulti extends DsSelectBase {
  static get observedAttributes() {
    return ['value', 'placeholder', 'disabled', 'searchable', 'max-tags', 'invalid', 'name', 'aria-label'];
  }

  constructor() {
    super();
    this._values = [];
  }

  get _multi() {
    return true;
  }

  get _searchable() {
    return this.getAttribute('searchable') !== 'false';
  }

  get value() {
    return [...this._values];
  }

  set value(next) {
    this._values = [...new Set((Array.isArray(next) ? next : next == null || next === '' ? [] : [next]).map(v => String(v)))];
    this._sync();
  }

  _attr(name, after) {
    if (name === 'value')
      this._values = [...new Set(String(after ?? '').split(',').map(v => v.trim()).filter(Boolean))];
  }

  _readChildren() {
    super._readChildren();
    if (this._childSelected.length && !this._values.length && !this._seeded) {
      this._seeded = true;
      this._values = [...new Set(this._childSelected)];
    }
  }

  _isSelected(value) {
    return this._values.includes(value);
  }

  _initialActive() {
    return this._searchable ? this._firstEnabled() : Math.max(this._view.findIndex(o => this._isSelected(o.value)), this._firstEnabled());
  }

  _enabled() {
    return this.options.filter(o => !o.disabled);
  }

  _allSelected() {
    const enabled = this._enabled();
    return enabled.length > 0 && enabled.every(o => this._values.includes(o.value));
  }

  _panelHead() {
    return (
      `<button type="button" class="ds-select-all" tabindex="-1">` +
      `<input type="checkbox" class="ds-checkbox ds-select-box" tabindex="-1" aria-hidden="true" />` +
      `<span class="ds-select-all-text"></span><span class="ds-select-count"></span></button>`
    );
  }

  _optionHtml(option, selected) {
    return `<input type="checkbox" class="ds-checkbox ds-select-box" tabindex="-1" aria-hidden="true"${selected ? ' checked' : ''}${option.disabled ? ' disabled' : ''} /><span class="ds-select-option-label">${dsEscape(option.label)}</span>`;
  }

  _renderList() {
    if (!this._open) return;
    super._renderList();
    const all = this._allSelected();
    const head = this._panel.querySelector('.ds-select-all');
    const box = head.querySelector('.ds-select-box');
    box.checked = all;
    box.indeterminate = !all && this._values.length > 0;
    head.querySelector('.ds-select-all-text').textContent = all ? dsSelectText.deselectAll : dsSelectText.selectAll;
    head.querySelector('.ds-select-count').textContent = `${this._values.length}/${this.options.length}`;
    head.disabled = !this._enabled().length;
  }

  _commit(values) {
    const order = this.options.map(o => o.value);
    const known = values.filter(v => order.includes(v)).sort((a, b) => order.indexOf(a) - order.indexOf(b));
    this._values = [...known, ...values.filter(v => !order.includes(v))];
    this._sync();
    if (this._open) this._popover.reposition();
    dsEmit(this, 'change', { value: this.value });
  }

  _pick(option) {
    this._commit(this._values.includes(option.value) ? this._values.filter(v => v !== option.value) : [...this._values, option.value]);
  }

  _removeTag(value) {
    if (this._disabled) return;
    this._commit(this._values.filter(v => v !== value));
  }

  _toggleAll() {
    const locked = this.options.filter(o => o.disabled && this._values.includes(o.value)).map(o => o.value);
    this._commit(this._allSelected() ? locked : [...locked, ...this._enabled().map(o => o.value)]);
  }

  _clear() {
    if (!this._values.length || this._disabled) return;
    this._commit([]);
    this._trigger.focus();
  }

  _syncValue() {
    const picked = this._values.map(v => this.options.find(o => o.value === v) ?? { value: v, label: v });
    const raw = Number(this.getAttribute('max-tags'));
    const max = this.hasAttribute('max-tags') && Number.isFinite(raw) && raw >= 0 ? Math.floor(raw) : 3;
    const hidden = Math.max(0, picked.length - max);
    const disabled = this._disabled;
    if (!picked.length) {
      this._valueEl.textContent = this.getAttribute('placeholder') ?? dsSelectText.multiPlaceholder;
    } else {
      this._valueEl.innerHTML =
        `<span class="ds-select-tags">` +
        picked
          .slice(0, max)
          .map(
            o =>
              `<span class="ds-select-tag"><span class="ds-select-tag-text">${dsEscape(o.label)}</span>` +
              (disabled ? '' : `<button type="button" class="ds-select-tag-remove" tabindex="-1" data-remove="${dsEscape(o.value)}" aria-label="${dsEscape(o.label)} ${dsSelectText.remove}">${dsIcon('x')}</button>`) +
              `</span>`,
          )
          .join('') +
        (hidden ? `<span class="ds-select-tag ds-select-tag-more">+${hidden}</span>` : '') +
        `</span>`;
    }
    this._valueEl.toggleAttribute('data-placeholder', !picked.length);
    this._clearEl.hidden = !(picked.length && !disabled);
    dsSetBoolAttr(this, 'data-has-value', picked.length > 0);
    this._syncForm(this._values);
  }
}

dsDefine('ds-select', DsSelect);
dsDefine('ds-multi-select', DsSelectMulti);

const dsTabsSlotNodes = (host, own) => [...host.childNodes].filter(node => !own.includes(node));

class DsTabPane extends HTMLElement {
  static get observedAttributes() {
    return ['label', 'name', 'closable', 'disabled'];
  }

  constructor() {
    super();
    this.revealed = false;
    this.loadState = 'idle';
    this.loaderFn = null;
    this.stateNode = null;
    this.observer = new MutationObserver(() => {
      if (this.revealed) this.stamp();
    });
  }

  get tabs() {
    const parent = this.parentElement;
    return parent && parent.localName === 'ds-tabs' ? parent : null;
  }

  get loader() {
    return this.loaderFn;
  }

  set loader(fn) {
    this.loaderFn = typeof fn === 'function' ? fn : null;
    if (this.loadState !== 'loading') this.loadState = 'idle';
    if (this.revealed && this.loaderFn) this.load();
  }

  connectedCallback() {
    this.setAttribute('role', 'tabpanel');
    if (!this.getAttribute('name')) this.setAttribute('name', dsUid('tab'));
    if (!this.id) this.id = dsUid('ds-tabs-pane');
    this.observer.observe(this, { childList: true });
    this.tabs?.render?.();
  }

  disconnectedCallback() {
    this.observer.disconnect();
  }

  attributeChangedCallback(name, before, after) {
    if (before !== after && this.isConnected) this.tabs?.render?.();
  }

  stamp() {
    for (const template of [...this.children]) {
      if (template.localName !== 'template' || template.hasAttribute('data-stamped')) continue;
      template.setAttribute('data-stamped', '');
      this.insertBefore(template.content.cloneNode(true), template);
    }
  }

  reveal() {
    const first = !this.revealed;
    this.revealed = true;
    this.stamp();
    if (first || this.loadState === 'idle') this.load();
  }

  async load() {
    if (this.loadState === 'loading' || this.loadState === 'done') return;
    const name = this.getAttribute('name');
    if (!this.loaderFn) {
      this.loadState = 'done';
      dsEmit(this, 'pane-load', { name });
      return;
    }
    this.loadState = 'loading';
    this.setAttribute('aria-busy', 'true');
    this.showState('<ds-spinner size="lg" label="불러오는 중"></ds-spinner>');
    try {
      const made = await this.loaderFn(this);
      this.stateNode?.remove();
      this.stateNode = null;
      if (made instanceof Node) this.appendChild(made);
      else if (typeof made === 'string') this.appendChild(document.createTextNode(made));
      this.loadState = 'done';
      this.removeAttribute('aria-busy');
      dsEmit(this, 'pane-load', { name });
    } catch (error) {
      this.loadState = 'error';
      this.removeAttribute('aria-busy');
      this.showState('<p class="ds-tabs-pane-message" role="alert">내용을 불러오지 못했습니다.</p><button type="button" class="ds-button ds-button-secondary ds-button-sm ds-tabs-pane-retry">다시 시도</button>');
      this.stateNode.querySelector('.ds-tabs-pane-retry').addEventListener('click', () => {
        this.loadState = 'idle';
        this.load();
      });
      dsEmit(this, 'pane-error', { name, error });
    }
  }

  showState(html) {
    if (!this.stateNode) {
      this.stateNode = document.createElement('div');
      this.stateNode.className = 'ds-tabs-pane-state';
    }
    this.stateNode.innerHTML = html;
    if (this.stateNode.parentNode !== this) this.appendChild(this.stateNode);
  }
}

dsDefine('ds-tab-pane', DsTabPane);

class DsTabs extends HTMLElement {
  static get observedAttributes() {
    return ['value', 'lazy'];
  }

  constructor() {
    super();
    this.list = null;
    this.current = '';
    this.rendering = false;
    this.onParsed = () => this.render();
    this.observer = new MutationObserver(() => this.render());
  }

  get value() {
    return this.list ? this.current : (this.getAttribute('value') ?? '');
  }

  set value(name) {
    this.setAttribute('value', String(name ?? ''));
  }

  get panes() {
    return [...this.children].filter(el => el.localName === 'ds-tab-pane');
  }

  connectedCallback() {
    if (!this.list) {
      this.list = document.createElement('div');
      this.list.className = 'ds-tabs ds-tabs-list';
      this.list.setAttribute('role', 'tablist');
      this.list.addEventListener('click', e => this.onClick(e));
      this.list.addEventListener('keydown', e => this.onKey(e));
      this.list.addEventListener('wheel', e => this.onWheel(e), { passive: false });
    }
    this.observer.observe(this, { childList: true });
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', this.onParsed, { once: true });
    this.render();
  }

  disconnectedCallback() {
    this.observer.disconnect();
    document.removeEventListener('DOMContentLoaded', this.onParsed);
  }

  attributeChangedCallback(name, before, after) {
    if (before !== after && this.isConnected) this.render();
  }

  select(name) {
    this.value = name;
  }

  closeTab(name) {
    this.requestClose(String(name), false);
  }

  render() {
    if (!this.list || this.rendering) return;
    this.rendering = true;
    if (this.firstChild !== this.list) this.insertBefore(this.list, this.firstChild);
    const label = this.getAttribute('aria-label') ?? this.getAttribute('label');
    if (label) this.list.setAttribute('aria-label', label);
    const panes = this.panes;
    const usable = panes.filter(p => !dsBoolAttr(p, 'disabled'));
    const names = panes.map(p => p.getAttribute('name') ?? '');
    let value = this.getAttribute('value');
    if (!usable.some(p => p.getAttribute('name') === value)) {
      value = value && document.readyState === 'loading' ? value : (usable[0]?.getAttribute('name') ?? '');
    }
    this.current = value ?? '';
    const hadFocus = this.list.contains(document.activeElement);
    const lazyAll = dsBoolAttr(this, 'lazy');
    this.list.innerHTML = panes
      .map((pane, index) => {
        const name = names[index];
        const text = pane.getAttribute('label') ?? name;
        const selected = name === value;
        const tabId = `${pane.id}-tab`;
        const close = dsBoolAttr(pane, 'closable')
          ? `<button type="button" class="ds-tabs-close" tabindex="-1" aria-label="${dsEscape(text)} 탭 닫기" data-close="${dsEscape(name)}">${dsIcon('x')}</button>`
          : '';
        return `<div class="ds-tabs-item" role="presentation"><button type="button" class="ds-tab" role="tab" id="${dsEscape(tabId)}" aria-selected="${selected}" aria-controls="${dsEscape(pane.id)}" tabindex="${selected ? 0 : -1}" data-name="${dsEscape(name)}"${dsBoolAttr(pane, 'disabled') ? ' disabled' : ''}>${dsEscape(text)}</button>${close}</div>`;
      })
      .join('');
    for (const [index, pane] of panes.entries()) {
      const selected = names[index] === value;
      pane.hidden = !selected;
      pane.setAttribute('aria-labelledby', `${pane.id}-tab`);
      if (selected) pane.setAttribute('tabindex', '0');
      else pane.removeAttribute('tabindex');
      if (selected || !(lazyAll || dsBoolAttr(pane, 'lazy'))) pane.reveal?.();
    }
    const current = this.list.querySelector('[aria-selected="true"]');
    if (current) {
      if (hadFocus) current.focus();
      this.keepVisible(current.parentElement);
    }
    this.rendering = false;
  }

  keepVisible(item) {
    const box = this.list.getBoundingClientRect();
    const rect = item.getBoundingClientRect();
    if (rect.left < box.left) this.list.scrollLeft -= box.left - rect.left;
    else if (rect.right > box.right) this.list.scrollLeft += rect.right - box.right;
  }

  activate(name, focus) {
    if (name !== this.value) {
      this.setAttribute('value', name);
      dsEmit(this, 'change', { value: this.value });
    }
    if (focus) this.list.querySelector('[aria-selected="true"]')?.focus();
  }

  requestClose(name, notify = true) {
    const panes = this.panes;
    const pane = panes.find(p => p.getAttribute('name') === name);
    if (!pane) return false;
    if (notify && !dsEmit(this, 'close', { value: name })) return false;
    const wasCurrent = this.current === name;
    const hadFocus = this.list.contains(document.activeElement);
    const usable = panes.filter(p => p === pane || !dsBoolAttr(p, 'disabled'));
    const at = usable.indexOf(pane);
    const next = usable[at + 1] ?? usable[at - 1] ?? null;
    pane.remove();
    if (wasCurrent && next) {
      this.setAttribute('value', next.getAttribute('name'));
      if (notify) dsEmit(this, 'change', { value: this.value });
    } else {
      this.render();
    }
    if (hadFocus) this.list.querySelector('[aria-selected="true"]')?.focus();
    return true;
  }

  onClick(event) {
    const closer = event.target.closest('.ds-tabs-close');
    if (closer) {
      this.requestClose(closer.getAttribute('data-close'));
      return;
    }
    const tab = event.target.closest('.ds-tab');
    if (tab && !tab.disabled) this.activate(tab.getAttribute('data-name'), true);
  }

  onKey(event) {
    const tab = event.target.closest('.ds-tab');
    if (!tab) return;
    const tabs = [...this.list.querySelectorAll('.ds-tab:not([disabled])')];
    const at = tabs.indexOf(tab);
    let target = null;
    if (event.key === 'ArrowRight') target = tabs[(at + 1) % tabs.length];
    else if (event.key === 'ArrowLeft') target = tabs[(at - 1 + tabs.length) % tabs.length];
    else if (event.key === 'Home') target = tabs[0];
    else if (event.key === 'End') target = tabs[tabs.length - 1];
    else if (event.key === 'Delete' && tab.parentElement.querySelector('.ds-tabs-close')) {
      event.preventDefault();
      this.requestClose(tab.getAttribute('data-name'));
      return;
    }
    if (!target) return;
    event.preventDefault();
    this.activate(target.getAttribute('data-name'), true);
  }

  onWheel(event) {
    if (event.deltaX !== 0 || event.deltaY === 0) return;
    if (this.list.scrollWidth <= this.list.clientWidth) return;
    event.preventDefault();
    this.list.scrollLeft += event.deltaY;
  }
}

dsDefine('ds-tabs', DsTabs);

class DsSectionCard extends HTMLElement {
  static get observedAttributes() {
    return ['title', 'sub', 'collapsible', 'collapsed'];
  }

  constructor() {
    super();
    this.header = null;
    this.observer = new MutationObserver(() => this.distribute());
  }

  get collapsed() {
    return dsBoolAttr(this, 'collapsed');
  }

  set collapsed(on) {
    dsSetBoolAttr(this, 'collapsed', Boolean(on));
  }

  connectedCallback() {
    this.build();
    this.distribute();
    this.observer.observe(this, { childList: true });
    this.sync();
  }

  disconnectedCallback() {
    this.observer.disconnect();
  }

  attributeChangedCallback() {
    this.sync();
  }

  build() {
    if (this.header) return;
    this.bodyId = dsUid('ds-section-card-body');
    this.header = document.createElement('div');
    this.header.className = 'ds-section-card-header';
    this.header.setAttribute('title', '');
    this.header.innerHTML = `<h3 class="ds-section-card-heading"><button type="button" class="ds-section-card-toggle" aria-controls="${this.bodyId}">${dsIcon('chevron-down')}<span class="ds-section-card-title"></span></button><span class="ds-section-card-title ds-section-card-title-plain"></span></h3><span class="ds-section-card-sub"></span><div class="ds-section-card-actions"></div>`;
    this.body = document.createElement('div');
    this.body.className = 'ds-section-card-body';
    this.body.id = this.bodyId;
    this.body.setAttribute('title', '');
    this.toggleButton = this.header.querySelector('.ds-section-card-toggle');
    this.plainTitle = this.header.querySelector('.ds-section-card-title-plain');
    this.subEl = this.header.querySelector('.ds-section-card-sub');
    this.actions = this.header.querySelector('.ds-section-card-actions');
    this.toggleButton.addEventListener('click', () => {
      this.collapsed = !this.collapsed;
      dsEmit(this, 'toggle', { collapsed: this.collapsed });
    });
  }

  distribute() {
    if (!this.header) return;
    if (this.firstChild !== this.header) this.insertBefore(this.header, this.firstChild);
    if (this.header.nextSibling !== this.body) this.insertBefore(this.body, this.header.nextSibling);
    for (const node of dsTabsSlotNodes(this, [this.header, this.body])) {
      const slot = node.nodeType === 1 ? node.getAttribute('data-slot') : null;
      (slot === 'actions' ? this.actions : this.body).appendChild(node);
    }
    this.actions.hidden = !this.actions.children.length;
  }

  sync() {
    if (!this.header) return;
    const title = this.getAttribute('title') ?? '';
    const sub = this.getAttribute('sub') ?? '';
    const collapsible = dsBoolAttr(this, 'collapsible');
    const collapsed = collapsible && this.collapsed;
    this.toggleButton.querySelector('.ds-section-card-title').textContent = title;
    this.plainTitle.textContent = title;
    this.toggleButton.hidden = !collapsible;
    this.plainTitle.hidden = collapsible;
    this.toggleButton.setAttribute('aria-expanded', String(!collapsed));
    this.subEl.textContent = sub;
    this.subEl.hidden = !sub;
    this.body.hidden = collapsed;
    this.toggleAttribute('data-collapsed', collapsed);
  }

  toggle(force) {
    this.collapsed = typeof force === 'boolean' ? force : !this.collapsed;
  }
}

dsDefine('ds-section-card', DsSectionCard);

const dsToastDurations = { info: 3000, success: 3000, warning: 5000, danger: 6000 };
const dsToastIcons = {
  info: dsIcon('info'),
  success: dsIcon('circle-check'),
  warning: dsIcon('triangle-alert'),
  danger: dsIcon('circle-x'),
};
const dsToastPositions = ['top-right', 'top-center', 'top-left', 'bottom-right', 'bottom-center', 'bottom-left'];
const dsToastResumeFloor = 1000;

class DsToastContainer extends HTMLElement {
  constructor() {
    super();
    this.entries = [];
  }

  get max() {
    const value = Number(this.getAttribute('max'));
    return Number.isInteger(value) && value > 0 ? value : 3;
  }

  connectedCallback() {
    if (!this.hasAttribute('role')) this.setAttribute('role', 'region');
    if (!this.hasAttribute('aria-label')) this.setAttribute('aria-label', '알림');
  }

  disconnectedCallback() {
    for (const entry of this.entries) clearTimeout(entry.timer);
  }

  push(message, options = {}) {
    const tone = dsToastDurations[options.tone] ? options.tone : 'info';
    const duration = Number.isFinite(options.duration) ? options.duration : dsToastDurations[tone];
    const id = options.id == null ? null : String(options.id);
    const text = String(message ?? '');
    const action = options.action?.label ? options.action : null;
    let entry =
      id !== null
        ? this.entries.find(e => e.id === id)
        : this.entries.find(e => e.id === null && !e.action && !action && e.message === text && e.tone === tone);
    if (entry) {
      entry.count = id === null ? entry.count + 1 : 1;
    } else {
      this.trim();
      entry = { id, count: 1, timer: null, paused: false, remaining: 0, startedAt: 0, node: this.createNode() };
      entry.node.dsToastEntry = entry;
      this.entries.push(entry);
      this.appendChild(entry.node);
    }
    Object.assign(entry, { message: text, tone, duration, action });
    this.paint(entry);
    if (entry.paused) entry.remaining = duration;
    else this.start(entry, duration);
    return () => this.dismiss(entry);
  }

  trim() {
    const excess = this.entries.length - this.max + 1;
    if (excess <= 0) return;
    const order = [...this.entries.filter(e => e.tone !== 'danger'), ...this.entries.filter(e => e.tone === 'danger')];
    for (const entry of order.slice(0, excess)) this.dismiss(entry);
  }

  createNode() {
    const node = document.createElement('div');
    node.className = 'ds-toast';
    node.setAttribute('aria-atomic', 'true');
    node.addEventListener('mouseenter', () => this.pause(node.dsToastEntry));
    node.addEventListener('mouseleave', () => this.resume(node.dsToastEntry));
    node.addEventListener('focusin', () => this.pause(node.dsToastEntry));
    node.addEventListener('focusout', e => {
      if (!node.contains(e.relatedTarget)) this.resume(node.dsToastEntry);
    });
    node.addEventListener('click', e => {
      const entry = node.dsToastEntry;
      if (e.target.closest('.ds-toast-close')) {
        this.dismiss(entry);
      } else if (e.target.closest('.ds-toast-action')) {
        entry.action?.onClick?.();
        this.dismiss(entry);
      }
    });
    node.addEventListener('keydown', e => {
      if (e.key !== 'Escape') return;
      e.preventDefault();
      e.stopPropagation();
      this.dismiss(node.dsToastEntry);
    });
    return node;
  }

  paint(entry) {
    const { node, tone, message, count, action } = entry;
    const urgent = tone === 'danger';
    node.setAttribute('data-tone', tone);
    node.setAttribute('role', urgent ? 'alert' : 'status');
    node.setAttribute('aria-live', urgent ? 'assertive' : 'polite');
    if (entry.id !== null) node.setAttribute('data-id', entry.id);
    node.innerHTML = `<span class="ds-toast-icon">${dsToastIcons[tone]}</span><span class="ds-toast-message">${dsEscape(message)}</span>${
      count > 1 ? `<span class="ds-toast-count" aria-label="${count}번">×${count}</span>` : ''
    }${action ? `<button type="button" class="ds-toast-action">${dsEscape(action.label)}</button>` : ''}<button type="button" class="ds-toast-close" aria-label="알림 닫기">${dsIcon('x')}</button>`;
  }

  start(entry, ms) {
    clearTimeout(entry.timer);
    entry.timer = null;
    entry.paused = false;
    if (!(ms > 0)) return;
    entry.remaining = ms;
    entry.startedAt = Date.now();
    entry.timer = setTimeout(() => this.dismiss(entry), ms);
  }

  pause(entry) {
    if (!entry || !entry.timer) return;
    clearTimeout(entry.timer);
    entry.timer = null;
    entry.paused = true;
    entry.remaining = Math.max(0, entry.remaining - (Date.now() - entry.startedAt));
  }

  resume(entry) {
    if (!entry || !entry.paused) return;
    this.start(entry, Math.max(entry.remaining, dsToastResumeFloor));
  }

  dismiss(entry) {
    const index = this.entries.indexOf(entry);
    if (index < 0) return;
    clearTimeout(entry.timer);
    entry.timer = null;
    this.entries.splice(index, 1);
    entry.node.remove();
  }

  dismissById(id) {
    const entry = this.entries.find(e => e.id === String(id));
    if (entry) this.dismiss(entry);
  }

  clear() {
    for (const entry of [...this.entries]) this.dismiss(entry);
  }
}

dsDefine('ds-toast-container', DsToastContainer);

function dsToastHost(position) {
  let host = document.querySelector('ds-toast-container');
  if (!host) {
    host = document.createElement('ds-toast-container');
    (document.body ?? document.documentElement).appendChild(host);
  }
  if (dsToastPositions.includes(position)) host.setAttribute('position', position);
  return host;
}

dsApi.toast = (message, options = {}) => dsToastHost(options.position).push(message, options);
dsApi.toast.dismiss = id => document.querySelector('ds-toast-container')?.dismissById(id);
dsApi.toast.clear = () => document.querySelector('ds-toast-container')?.clear();
for (const dsToastTone of Object.keys(dsToastDurations)) {
  dsApi.toast[dsToastTone] = (message, options = {}) => dsApi.toast(message, { ...options, tone: dsToastTone });
}

class DsSpinner extends HTMLElement {
  static get observedAttributes() {
    return ['label'];
  }

  connectedCallback() {
    this.sync();
  }

  attributeChangedCallback() {
    this.sync();
  }

  sync() {
    const label = this.getAttribute('label');
    if (label) {
      this.setAttribute('role', 'status');
      this.setAttribute('aria-label', label);
      this.removeAttribute('aria-hidden');
    } else {
      this.removeAttribute('role');
      this.removeAttribute('aria-label');
      this.setAttribute('aria-hidden', 'true');
    }
  }
}

dsDefine('ds-spinner', DsSpinner);

class DsLoadingOverlay extends HTMLElement {
  static get observedAttributes() {
    return ['active', 'label', 'size'];
  }

  constructor() {
    super();
    this.veil = null;
    this.blocked = [];
    this.observer = new MutationObserver(() => this.sync());
  }

  get active() {
    return dsBoolAttr(this, 'active');
  }

  set active(on) {
    dsSetBoolAttr(this, 'active', Boolean(on));
  }

  connectedCallback() {
    this.observer.observe(this, { childList: true });
    this.sync();
  }

  disconnectedCallback() {
    this.observer.disconnect();
  }

  attributeChangedCallback() {
    if (this.isConnected) this.sync();
  }

  sync() {
    const on = this.active;
    if (on) this.setAttribute('aria-busy', 'true');
    else this.removeAttribute('aria-busy');
    if (!on) {
      this.veil?.remove();
      for (const el of this.blocked) el.inert = false;
      this.blocked = [];
      return;
    }
    if (!this.veil) {
      this.veil = document.createElement('div');
      this.veil.className = 'ds-loading-overlay-veil';
      this.veil.setAttribute('role', 'status');
      this.veil.setAttribute('aria-live', 'polite');
      this.veil.innerHTML = '<ds-spinner></ds-spinner><span class="ds-loading-overlay-label"></span>';
    }
    const label = this.getAttribute('label') ?? '';
    const text = this.veil.querySelector('.ds-loading-overlay-label');
    const spinner = this.veil.querySelector('ds-spinner');
    if (text.textContent !== label) text.textContent = label;
    text.hidden = !label;
    const size = this.getAttribute('size') ?? 'md';
    if (spinner.getAttribute('size') !== size) spinner.setAttribute('size', size);
    if (label) this.veil.removeAttribute('aria-label');
    else this.veil.setAttribute('aria-label', '불러오는 중');
    if (this.lastChild !== this.veil) this.appendChild(this.veil);
    for (const el of this.children) {
      if (el === this.veil || el.inert) continue;
      el.inert = true;
      this.blocked.push(el);
    }
  }
}

dsDefine('ds-loading-overlay', DsLoadingOverlay);

const dsLoadingLabels = [];
let dsLoadingScreen = null;

function dsLoadingRender() {
  if (!dsLoadingLabels.length) {
    dsLoadingScreen?.remove();
    return;
  }
  if (!dsLoadingScreen) {
    dsLoadingScreen = document.createElement('div');
    dsLoadingScreen.className = 'ds-loading-screen';
    dsLoadingScreen.setAttribute('role', 'status');
    dsLoadingScreen.setAttribute('aria-live', 'polite');
    dsLoadingScreen.innerHTML = '<ds-spinner size="xl"></ds-spinner><p class="ds-loading-screen-label"></p>';
  }
  const label = [...dsLoadingLabels].reverse().find(Boolean) ?? '불러오는 중';
  dsLoadingScreen.querySelector('.ds-loading-screen-label').textContent = label;
  if (!dsLoadingScreen.isConnected) document.body.appendChild(dsLoadingScreen);
}

dsApi.loading = {
  show(label = '') {
    dsLoadingLabels.push(String(label ?? ''));
    dsLoadingRender();
    return dsLoadingLabels.length;
  },
  hide() {
    dsLoadingLabels.pop();
    dsLoadingRender();
    return dsLoadingLabels.length;
  },
  reset() {
    dsLoadingLabels.length = 0;
    dsLoadingRender();
  },
  get count() {
    return dsLoadingLabels.length;
  },
  async wrap(task, label = '') {
    this.show(label);
    try {
      return await (typeof task === 'function' ? task() : task);
    } finally {
      this.hide();
    }
  },
};
})();
