(() => {
  const STORAGE_KEY = 'dualcalculator_state_v1';
  const DEFAULT_VARS = ['A', 'B', 'C', 'D'];
  const FUNCTIONS = new Set(['sqrt', 'sin', 'cos', 'tan', 'log', 'ln']);

  const KEYPAD_BUTTONS = [
    { label: 'C', action: 'clear', cls: 'action' },
    { label: '%', token: '%', cls: 'op' },
    { label: '÷', token: '÷', cls: 'op' },
    { label: '⌫', action: 'backspace', cls: 'action' },
    { label: '7', token: '7' },
    { label: '8', token: '8' },
    { label: '9', token: '9' },
    { label: '×', token: '×', cls: 'op' },
    { label: '4', token: '4' },
    { label: '5', token: '5' },
    { label: '6', token: '6' },
    { label: '-', token: '-', cls: 'op' },
    { label: '1', token: '1' },
    { label: '2', token: '2' },
    { label: '3', token: '3' },
    { label: '+', token: '+', cls: 'op' },
    { label: '( )', action: 'paren', cls: 'op' },
    { label: '0', token: '0' },
    { label: '.', token: '.' },
    { label: '=', action: 'equals', cls: 'equals' }
  ];

  const TOOLS = [
    { id: 'gst', cat: 'FINANCE', title: 'GST, Tax & Margin', sub: 'Add/remove GST & retail markup' },
    { id: 'emi', cat: 'FINANCE', title: 'Loan & EMI', sub: 'Monthly EMI & total interest' },
    { id: 'mortgage', cat: 'FINANCE', title: 'Mortgage', sub: 'Down payment & amortization' },
    { id: 'interest', cat: 'FINANCE', title: 'Simple & Compound Interest', sub: 'Principal, rate & tenure' },
    { id: 'discount', cat: 'FINANCE', title: 'Discount & Percentage', sub: 'Final price & savings' },
    { id: 'currency', cat: 'CONVERTER', title: 'Currency Converter', sub: 'INR, USD, EUR, GBP, AED' },
    { id: 'unit', cat: 'CONVERTER', title: 'Unit Converter', sub: 'Weight, length, volume & area' },
    { id: 'date', cat: 'CONVERTER', title: 'Date & Age', sub: 'Days between dates' },
    { id: 'tip', cat: 'CONVERTER', title: 'Tip & Bill Splitter', sub: 'Split totals per person' }
  ];

  // --- Expression Evaluator ---

  function formatNumber(num) {
    if (!Number.isFinite(num)) return 'Error';
    if (Object.is(num, -0) || Math.abs(num) < 1e-12) return '0';
    const rounded = Number(num.toFixed(10));
    return String(rounded);
  }

  function evaluateExpression(raw, variables) {
    const expr = (raw || '')
      .trim()
      .replace(/×/g, '*')
      .replace(/÷/g, '/')
      .replace(/−/g, '-')
      .replace(/π/g, 'pi')
      .replace(/√/g, 'sqrt')
      .replace(/,/g, '');
    if (!expr) return { ok: false, error: '' };

    let tokens;
    try {
      tokens = tokenize(expr);
    } catch (e) {
      return { ok: false, error: e.message || 'Invalid expression' };
    }
    if (!tokens.length) return { ok: false, error: '' };

    let pos = 0;
    const peek = () => tokens[pos] || null;
    const consume = () => tokens[pos++];

    function lookupVar(name) {
      if (Object.prototype.hasOwnProperty.call(variables, name)) return variables[name];
      const match = Object.keys(variables).find((k) => k.toLowerCase() === name.toLowerCase());
      if (match) return variables[match];
      if (name.toLowerCase() === 'pi') return Math.PI;
      if (name.toLowerCase() === 'e') return Math.E;
      throw new Error(`Variable '${name}' is not set`);
    }

    function parseFactorWithPercent() {
      const tok = peek();
      if (!tok) throw new Error('Incomplete expression');

      let val;
      if (tok.type === 'op' && (tok.val === '+' || tok.val === '-')) {
        consume();
        const inner = parseFactorWithPercent();
        return { val: tok.val === '-' ? -inner.val : inner.val, isPct: inner.isPct };
      } else if (tok.type === 'num') {
        consume();
        val = tok.val;
      } else if (tok.type === 'ident') {
        consume();
        const fn = tok.val.toLowerCase();
        if (FUNCTIONS.has(fn) && peek() && peek().type === 'lparen') {
          consume();
          const arg = parseExpr();
          if (!peek() || peek().type !== 'rparen') throw new Error("Missing ')'");
          consume();
          if (fn === 'sqrt') {
            if (arg < 0) throw new Error('Invalid sqrt input');
            val = Math.sqrt(arg);
          } else if (fn === 'sin') val = Math.sin((arg * Math.PI) / 180);
          else if (fn === 'cos') val = Math.cos((arg * Math.PI) / 180);
          else if (fn === 'tan') val = Math.tan((arg * Math.PI) / 180);
          else if (fn === 'log') val = Math.log10(arg);
          else if (fn === 'ln') val = Math.log(arg);
          if (!Number.isFinite(val)) throw new Error('Math error');
        } else {
          val = lookupVar(tok.val);
        }
      } else if (tok.type === 'lparen') {
        consume();
        val = parseExpr();
        if (!peek() || peek().type !== 'rparen') throw new Error("Missing ')'");
        consume();
      } else {
        throw new Error('Invalid syntax');
      }

      let isPct = false;
      while (peek() && peek().type === 'percent') {
        consume();
        val = val / 100;
        isPct = true;
      }
      return { val, isPct };
    }

    function parsePowerWithPercent() {
      const base = parseFactorWithPercent();
      if (peek() && peek().type === 'op' && peek().val === '^') {
        consume();
        const exp = parsePowerWithPercent().val;
        return { val: Math.pow(base.val, exp), isPct: false };
      }
      return base;
    }

    function parseTermWithPercent() {
      const first = parsePowerWithPercent();
      let result = first.val;
      let singlePct = first.isPct;

      while (peek() && peek().type === 'op' && (peek().val === '*' || peek().val === '/')) {
        singlePct = false;
        const op = consume().val;
        const right = parsePowerWithPercent().val;
        if (op === '*') {
          result = result * right;
        } else {
          if (right === 0) throw new Error('Cannot divide by zero');
          result = result / right;
        }
      }
      return { val: result, isPct: singlePct };
    }

    function parseExpr() {
      let left = parseTermWithPercent().val;
      while (peek() && peek().type === 'op' && (peek().val === '+' || peek().val === '-')) {
        const op = consume().val;
        const right = parseTermWithPercent();
        const delta = right.isPct ? left * right.val : right.val;
        left = op === '+' ? left + delta : left - delta;
      }
      return left;
    }

    try {
      const val = parseExpr();
      if (pos < tokens.length) return { ok: false, error: 'Unexpected token' };
      return { ok: true, value: val, formatted: formatNumber(val) };
    } catch (e) {
      return { ok: false, error: e.message || 'Invalid expression' };
    }
  }

  function tokenize(input) {
    const tokens = [];
    let i = 0;

    function maybeImplicitMul(isLParen) {
      const prev = tokens[tokens.length - 1];
      if (!prev) return;
      if (isLParen && prev.type === 'ident' && FUNCTIONS.has(prev.val.toLowerCase())) return;
      if (['num', 'ident', 'rparen', 'percent'].includes(prev.type)) {
        tokens.push({ type: 'op', val: '*' });
      }
    }

    while (i < input.length) {
      const ch = input[i];
      if (/\s/.test(ch)) {
        i++;
      } else if (/[0-9.]/.test(ch)) {
        const start = i;
        let dots = 0;
        while (i < input.length && /[0-9.]/.test(input[i])) {
          if (input[i] === '.') dots++;
          if (dots > 1) throw new Error('Invalid number');
          i++;
        }
        const rawNum = input.slice(start, i);
        if (rawNum === '.') throw new Error('Invalid number');
        maybeImplicitMul(false);
        tokens.push({ type: 'num', val: Number(rawNum) });
      } else if (/[A-Za-z_]/.test(ch)) {
        const start = i;
        while (i < input.length && /[A-Za-z0-9_]/.test(input[i])) i++;
        maybeImplicitMul(false);
        tokens.push({ type: 'ident', val: input.slice(start, i) });
      } else if (ch === '(') {
        maybeImplicitMul(true);
        tokens.push({ type: 'lparen' });
        i++;
      } else if (ch === ')') {
        tokens.push({ type: 'rparen' });
        i++;
      } else if (ch === '%') {
        tokens.push({ type: 'percent' });
        i++;
      } else if ('+-*/^'.includes(ch)) {
        tokens.push({ type: 'op', val: ch });
        i++;
      } else {
        throw new Error(`Unsupported character: ${ch}`);
      }
    }
    return tokens;
  }

  // --- State & Storage ---

  function uid() {
    return (crypto.randomUUID && crypto.randomUUID()) || String(Date.now() + Math.random());
  }

  function defaultState() {
    const s1 = { id: uid(), name: 'Calc 1', rows: [], currentInput: '', justEvaluated: false };
    const s2 = { id: uid(), name: 'Calc 2', rows: [], currentInput: '', justEvaluated: false };
    return {
      sessions: [s1, s2],
      primarySessionId: s1.id,
      secondarySessionId: s2.id,
      isDualMode: null,
      variables: { A: '', B: '', C: '', D: '' },
      variableNotes: {},
      settings: { theme: 'system', accent: 'teal', largeKeypad: false, scientificMode: false }
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      const parsed = JSON.parse(raw);
      if (!parsed.sessions || !parsed.sessions.length) return defaultState();
      return {
        sessions: parsed.sessions,
        primarySessionId: parsed.primarySessionId || parsed.sessions[0].id,
        secondarySessionId: parsed.secondarySessionId || (parsed.sessions[1] || parsed.sessions[0]).id,
        isDualMode: typeof parsed.isDualMode === 'boolean' ? parsed.isDualMode : null,
        variables: { A: '', B: '', C: '', D: '', ...(parsed.variables || {}) },
        variableNotes: parsed.variableNotes || {},
        settings: { theme: 'system', accent: 'teal', largeKeypad: false, scientificMode: false, ...(parsed.settings || {}) }
      };
    } catch {
      return defaultState();
    }
  }

  let state = loadState();
  let activePane = 'primary';
  let isStoreMode = false;

  function saveState() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  function applyTheme() {
    if (state.settings.theme === 'system') {
      document.documentElement.removeAttribute('data-theme');
    } else {
      document.documentElement.setAttribute('data-theme', state.settings.theme);
    }
    document.documentElement.setAttribute('data-accent', state.settings.accent || 'teal');
    document.querySelector('.app-shell').classList.toggle('large-keys', !!state.settings.largeKeypad);
  }

  function isDualEnabled() {
    if (window.innerWidth < 720) return false;
    return state.isDualMode !== null ? state.isDualMode : true;
  }

  function isCompactDual() {
    return false;
  }

  function numericVariables() {
    const out = {};
    for (const [k, v] of Object.entries(state.variables)) {
      if (v !== '' && !Number.isNaN(Number(v))) out[k] = Number(v);
    }
    return out;
  }

  function getSession(id) {
    return state.sessions.find((s) => s.id === id) || state.sessions[0];
  }

  function getActiveSession() {
    const id = isDualEnabled() && activePane === 'secondary'
      ? state.secondarySessionId
      : state.primarySessionId;
    return getSession(id);
  }

  function cycleActiveSession(step) {
    if (state.sessions.length <= 1) return;
    const curr = getActiveSession();
    const idx = Math.max(0, state.sessions.findIndex((s) => s.id === curr.id));
    const next = state.sessions[(idx + step + state.sessions.length) % state.sessions.length];
    if (isDualEnabled() && activePane === 'secondary') state.secondarySessionId = next.id;
    else state.primarySessionId = next.id;
    saveAndRender();
  }

  // --- Actions ---

  function appendToken(session, token) {
    const isOp = ['+', '-', '×', '÷', '*', '/', '%', '^'].includes(token);
    if (session.justEvaluated) {
      session.currentInput = isOp ? session.currentInput + token : token;
      session.justEvaluated = false;
    } else {
      session.currentInput += token.replace(/\*/g, '×').replace(/\//g, '÷');
    }
    saveAndRender();
  }

  function insertSmartParen(session) {
    if (session.justEvaluated) {
      session.currentInput = '(';
      session.justEvaluated = false;
      saveAndRender();
      return;
    }
    const t = session.currentInput;
    const open = (t.match(/\(/g) || []).length;
    const close = (t.match(/\)/g) || []).length;
    const last = t.trimEnd().slice(-1);
    const canClose = open > close && /[A-Za-z0-9_)%]/.test(last);
    session.currentInput += canClose ? ')' : '(';
    saveAndRender();
  }

  function insertVariable(session, name) {
    if (session.justEvaluated) {
      session.currentInput = name;
      session.justEvaluated = false;
    } else {
      const prev = session.currentInput.slice(-1);
      session.currentInput += prev && /[A-Za-z0-9_)%]/.test(prev) ? `×${name}` : name;
    }
    saveAndRender();
  }

  function evaluateSession(session) {
    const expr = session.currentInput.trim();
    if (!expr) return;
    const res = evaluateExpression(expr, numericVariables());
    if (res.ok) {
      const last = session.rows[session.rows.length - 1];
      if (!(session.justEvaluated && last && last.result === res.formatted)) {
        session.rows.push({ expression: expr, result: res.formatted });
      }
      session.currentInput = res.formatted;
      session.justEvaluated = true;
      saveAndRender();
    } else {
      render();
    }
  }

  function currentValueForStore(session) {
    const expr = session.currentInput.trim();
    if (expr) {
      const res = evaluateExpression(expr, numericVariables());
      if (res.ok) return res.formatted;
    }
    const last = session.rows[session.rows.length - 1];
    return last ? last.result : null;
  }

  function computeSessionSum(session) {
    if (!session.rows.length) return null;
    const total = session.rows.reduce((acc, r) => acc + (Number(r.result) || 0), 0);
    return formatNumber(total);
  }

  function handleKeypadClick(key, session) {
    if (key.token) appendToken(session, key.token);
    else if (key.action === 'paren') insertSmartParen(session);
    else if (key.action === 'backspace') {
      session.currentInput = session.currentInput.slice(0, -1);
      session.justEvaluated = false;
      saveAndRender();
    } else if (key.action === 'clear') {
      session.currentInput = '';
      session.justEvaluated = false;
      saveAndRender();
    } else if (key.action === 'equals') {
      evaluateSession(session);
    }
  }

  // --- Rendering ---

  function buildPaneDom(paneEl, paneKey, hideKeypad) {
    const sessionId = paneKey === 'primary' ? state.primarySessionId : state.secondarySessionId;
    const session = getSession(sessionId);
    const dual = isDualEnabled();
    const isActive = !dual || activePane === paneKey;

    paneEl.className = `calc-pane${isActive ? ' active-pane' : ''}`;
    paneEl.innerHTML = '';

    const header = document.createElement('div');
    header.className = 'pane-header';

    const titleBtn = document.createElement('button');
    titleBtn.type = 'button';
    titleBtn.className = 'pane-title';
    titleBtn.textContent = session.name;
    titleBtn.title = 'Click to rename session';
    titleBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      activePane = paneKey;
      const next = prompt('Rename calculator session:', session.name);
      if (next && next.trim()) {
        session.name = next.trim();
        saveAndRender();
      }
    });
    header.appendChild(titleBtn);

    const sum = computeSessionSum(session);
    if (sum !== null) {
      const sumBtn = document.createElement('button');
      sumBtn.type = 'button';
      sumBtn.className = 'pane-sum';
      sumBtn.textContent = `Σ ${sum}`;
      sumBtn.title = 'Insert sum of all rows';
      sumBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        activePane = paneKey;
        appendToken(session, sum);
      });
      header.appendChild(sumBtn);
    }

    if (session.rows.length) {
      const clearRowsBtn = document.createElement('button');
      clearRowsBtn.type = 'button';
      clearRowsBtn.className = 'pane-clear-rows';
      clearRowsBtn.textContent = 'Clear';
      clearRowsBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        activePane = paneKey;
        session.rows = [];
        saveAndRender();
      });
      header.appendChild(clearRowsBtn);
    }
    paneEl.appendChild(header);

    const history = document.createElement('div');
    history.className = 'history-list';
    if (!session.rows.length) {
      const empty = document.createElement('div');
      empty.className = 'history-empty';
      empty.textContent = 'Tap = to add a row';
      history.appendChild(empty);
    } else {
      for (const row of session.rows) {
        const rowEl = document.createElement('div');
        rowEl.className = 'calc-row';
        rowEl.tabIndex = 0;
        rowEl.innerHTML = `<span class="row-expr"></span><span class="row-res"></span>`;
        rowEl.querySelector('.row-expr').textContent = row.expression;
        rowEl.querySelector('.row-res').textContent = `= ${row.result}`;
        rowEl.addEventListener('click', (e) => {
          e.stopPropagation();
          activePane = paneKey;
          appendToken(session, row.result);
        });
        rowEl.addEventListener('contextmenu', (e) => {
          e.preventDefault();
          navigator.clipboard?.writeText(`${row.expression} = ${row.result}`);
        });
        history.appendChild(rowEl);
      }
    }
    paneEl.appendChild(history);

    const display = document.createElement('div');
    display.className = 'display-box';

    const exprLine = document.createElement('div');
    exprLine.className = `expr-line${session.currentInput ? '' : ' placeholder'}`;
    exprLine.textContent = session.currentInput || '0';

    const previewRow = document.createElement('div');
    previewRow.style.display = 'flex';
    previewRow.style.alignItems = 'center';
    previewRow.style.justifyContent = 'space-between';
    previewRow.style.gap = '8px';
    previewRow.style.marginTop = '4px';

    const storeVal = currentValueForStore(session);
    const savePill = document.createElement('button');
    savePill.type = 'button';
    savePill.className = 'save-var-pill' + (storeVal !== null ? '' : ' hidden');
    savePill.textContent = 'Save → Var';
    savePill.onclick = (e) => {
      e.stopPropagation();
      activePane = paneKey;
      if (storeVal !== null) openQuickSaveModal(storeVal);
    };

    const previewLine = document.createElement('div');
    previewLine.style.flex = '1';
    const evalRes = evaluateExpression(session.currentInput, numericVariables());
    if (session.currentInput.trim()) {
      previewLine.className = `preview-line${evalRes.ok ? '' : ' error'}`;
      previewLine.textContent = evalRes.ok ? `= ${evalRes.formatted}` : evalRes.error;
    } else {
      previewLine.className = 'preview-line';
    }

    previewRow.append(savePill, previewLine);
    display.appendChild(exprLine);
    display.appendChild(previewRow);
    paneEl.appendChild(display);

    if (!hideKeypad) {
      const keypad = document.createElement('div');
      keypad.className = 'keypad';
      for (const key of KEYPAD_BUTTONS) {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = `key-btn${key.cls ? ' ' + key.cls : ''}`;
        btn.textContent = key.label;
        btn.addEventListener('click', (e) => {
          e.stopPropagation();
          activePane = paneKey;
          handleKeypadClick(key, session);
        });
        keypad.appendChild(btn);
      }
      paneEl.appendChild(keypad);
    }

    paneEl.onclick = () => {
      if (activePane !== paneKey) {
        activePane = paneKey;
        render();
      }
    };

    requestAnimationFrame(() => {
      history.scrollTop = history.scrollHeight;
      exprLine.scrollLeft = exprLine.scrollWidth;
    });
  }

  function renderSharedKeypad() {
    const el = document.getElementById('sharedKeypad');
    const show = isCompactDual();
    el.classList.toggle('hidden', !show);
    if (!show) return;
    el.innerHTML = '';
    for (const key of KEYPAD_BUTTONS) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `key-btn${key.cls ? ' ' + key.cls : ''}`;
      btn.textContent = key.label;
      btn.addEventListener('click', () => handleKeypadClick(key, getActiveSession()));
      el.appendChild(btn);
    }
  }

  function renderScientificBar() {
    const bar = document.getElementById('sciBar');
    bar.classList.toggle('hidden', !state.settings.scientificMode);
    if (!state.settings.scientificMode) return;
    bar.innerHTML = '';
    for (const tok of ['sqrt(', 'sin(', 'cos(', 'tan(', 'log(', 'ln(', '^', 'π']) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'var-chip filled';
      btn.textContent = tok.replace('(', '');
      btn.addEventListener('click', () => appendToken(getActiveSession(), tok));
      bar.appendChild(btn);
    }
  }

  function renderTabs() {
    const tabsEl = document.getElementById('sessionTabs');
    tabsEl.innerHTML = '';
    const dual = isDualEnabled();

    for (const s of state.sessions) {
      const isPrimary = s.id === state.primarySessionId;
      const isSecondary = dual && s.id === state.secondarySessionId;
      const isSelectedInActive = (dual && activePane === 'secondary') ? isSecondary : isPrimary;

      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `tab-btn${isSelectedInActive ? ' active' : (isPrimary || isSecondary ? ' secondary-visible' : '')}`;

      let label = s.name;
      if (dual && isPrimary && isSecondary) label += ' (L/R)';
      else if (dual && isPrimary) label += ' (L)';
      else if (dual && isSecondary) label += ' (R)';

      const textSpan = document.createElement('span');
      textSpan.textContent = label;
      btn.appendChild(textSpan);

      if (state.sessions.length > 1) {
        const closeSpan = document.createElement('span');
        closeSpan.className = 'tab-close';
        closeSpan.textContent = '×';
        closeSpan.title = 'Close session';
        closeSpan.addEventListener('click', (e) => {
          e.stopPropagation();
          if (!confirm(`Close "${s.name}" and delete its rows?`)) return;
          state.sessions = state.sessions.filter((item) => item.id !== s.id);
          if (state.primarySessionId === s.id) state.primarySessionId = state.sessions[0].id;
          if (state.secondarySessionId === s.id) {
            state.secondarySessionId = (state.sessions[1] || state.sessions[0]).id;
          }
          saveAndRender();
        });
        btn.appendChild(closeSpan);
      }

      btn.addEventListener('click', () => {
        if (dual && activePane === 'secondary') state.secondarySessionId = s.id;
        else state.primarySessionId = s.id;
        saveAndRender();
      });

      tabsEl.appendChild(btn);
    }
  }

  function renderVariables() {
    const varsEl = document.getElementById('variablesBar');
    varsEl.innerHTML = '';

    for (const [name, val] of Object.entries(state.variables)) {
      const filled = val !== '';
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `var-chip${filled ? ' filled' : ''}`;
      btn.textContent = filled ? `${name} = ${val}` : name;
      btn.title = 'Click to insert (or save in STO mode) · Right-click to clear/delete';

      btn.addEventListener('click', () => {
        const activeSession = getActiveSession();
        if (isStoreMode) {
          const toStore = currentValueForStore(activeSession);
          if (toStore !== null) {
            state.variables[name] = toStore;
            isStoreMode = false;
            saveAndRender();
          }
          return;
        }
        if (filled) {
          insertVariable(activeSession, name);
        } else {
          const toStore = currentValueForStore(activeSession);
          if (toStore !== null) {
            state.variables[name] = toStore;
            saveAndRender();
          }
        }
      });

      btn.addEventListener('contextmenu', (e) => {
        e.preventDefault();
        if (DEFAULT_VARS.includes(name)) state.variables[name] = '';
        else {
          delete state.variables[name];
          delete state.variableNotes[name];
        }
        saveAndRender();
      });

      varsEl.appendChild(btn);
    }

    const stoBtn = document.getElementById('btnSto');
    const storeHint = document.getElementById('storeHint');
    if (isStoreMode) {
      const val = currentValueForStore(getActiveSession());
      if (val === null) isStoreMode = false;
      else {
        stoBtn.classList.add('active');
        storeHint.classList.remove('hidden');
        storeHint.textContent = `Tap any variable chip to save ${val}`;
        return;
      }
    }
    stoBtn.classList.remove('active');
    storeHint.classList.add('hidden');
  }

  function render() {
    applyTheme();
    const dual = isDualEnabled();
    const compactDual = isCompactDual();
    const secondaryEl = document.getElementById('paneSecondary');
    const primary = getSession(state.primarySessionId);
    const secondary = getSession(state.secondarySessionId);
    const modeLabel = state.settings.scientificMode ? 'Scientific' : 'Shopkeeper';

    const dualBtn = document.getElementById('btnToggleDual');
    dualBtn.classList.toggle('hidden', window.innerWidth < 720);
    dualBtn.textContent = dual ? 'Dual' : 'Single';
    document.getElementById('topTitle').textContent = dual ? `${primary.name} | ${secondary.name}` : primary.name;
    document.getElementById('topSubtitle').textContent = dual
      ? `Active: ${getActiveSession().name} · ${modeLabel}`
      : `${modeLabel} · Swipe ◀ ▶`;

    secondaryEl.classList.toggle('hidden', !dual);
    if (!dual) activePane = 'primary';

    renderTabs();
    renderVariables();
    buildPaneDom(document.getElementById('panePrimary'), 'primary', compactDual);
    if (dual) buildPaneDom(secondaryEl, 'secondary', compactDual);
    renderScientificBar();
    renderSharedKeypad();
  }

  function saveAndRender() {
    saveState();
    render();
  }

  // --- Drawer & Modals ---

  const drawerBackdrop = document.getElementById('drawerBackdrop');
  const modalBackdrop = document.getElementById('modalBackdrop');

  function openDrawer() {
    renderDrawer(document.getElementById('drawerSearch').value);
    drawerBackdrop.classList.remove('hidden');
  }
  function closeDrawer() { drawerBackdrop.classList.add('hidden'); }

  function openModal(title, buildFn, footerButtons = []) {
    document.getElementById('modalTitle').textContent = title;
    const body = document.getElementById('modalBody');
    const footer = document.getElementById('modalFooter');
    body.innerHTML = '';
    footer.innerHTML = '';
    buildFn(body);
    if (footerButtons.length) {
      footer.classList.remove('hidden');
      for (const fb of footerButtons) {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = fb.cls || 'btn btn-outline';
        b.textContent = fb.label;
        b.addEventListener('click', fb.onClick);
        footer.appendChild(b);
      }
    } else {
      footer.classList.add('hidden');
    }
    modalBackdrop.classList.remove('hidden');
  }
  function closeModal() { modalBackdrop.classList.add('hidden'); }

  function renderDrawer(query) {
    const q = (query || '').trim().toLowerCase();
    const body = document.getElementById('drawerBody');
    body.innerHTML = '';

    const sessHdr = document.createElement('div');
    sessHdr.className = 'drawer-section-hdr';
    sessHdr.innerHTML = `<span>ACTIVE CALCULATORS</span>`;
    const newInst = document.createElement('button');
    newInst.type = 'button';
    newInst.className = 'btn btn-tonal';
    newInst.style.height = '26px';
    newInst.style.fontSize = '11px';
    newInst.textContent = '+ New Instance';
    newInst.onclick = () => {
      document.getElementById('btnAddSession').click();
      closeDrawer();
    };
    sessHdr.appendChild(newInst);
    body.appendChild(sessHdr);

    const activeId = getActiveSession().id;
    for (const s of state.sessions) {
      const sum = computeSessionSum(s);
      const item = document.createElement('button');
      item.type = 'button';
      item.className = `drawer-item${s.id === activeId ? ' active' : ''}`;
      item.innerHTML = `<span class="drawer-item-title"></span><span class="drawer-item-sub"></span>`;
      item.querySelector('.drawer-item-title').textContent = s.name;
      item.querySelector('.drawer-item-sub').textContent = sum !== null ? `Σ ${sum}` : 'Empty';
      item.onclick = () => {
        if (isDualEnabled() && activePane === 'secondary') state.secondarySessionId = s.id;
        else state.primarySessionId = s.id;
        saveAndRender();
        closeDrawer();
      };
      body.appendChild(item);
    }

    const addSection = (title, items) => {
      const matching = items.filter((it) => !q || it.title.toLowerCase().includes(q) || it.sub.toLowerCase().includes(q));
      if (!matching.length) return;
      const hdr = document.createElement('div');
      hdr.className = 'drawer-section-hdr';
      hdr.textContent = title;
      body.appendChild(hdr);
      for (const it of matching) {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = `drawer-item${it.active ? ' active' : ''}`;
        btn.innerHTML = `<div><div class="drawer-item-title"></div><div class="drawer-item-sub"></div></div>`;
        btn.querySelector('.drawer-item-title').textContent = it.title;
        btn.querySelector('.drawer-item-sub').textContent = it.sub;
        if (it.active) {
          const badge = document.createElement('span');
          badge.className = 'drawer-item-sub';
          badge.style.color = 'var(--brand)';
          badge.style.fontWeight = '700';
          badge.textContent = 'Active';
          btn.appendChild(badge);
        }
        btn.onclick = it.onClick;
        body.appendChild(btn);
      }
    };

    addSection('CORE', [
      {
        title: 'Standard & Shopkeeper',
        sub: 'Dual receipt tape & quick variables',
        active: !state.settings.scientificMode,
        onClick: () => { state.settings.scientificMode = false; saveAndRender(); closeDrawer(); }
      },
      {
        title: 'Scientific',
        sub: 'Trig, log, powers & roots',
        active: state.settings.scientificMode,
        onClick: () => { state.settings.scientificMode = true; saveAndRender(); closeDrawer(); }
      }
    ]);

    addSection('FINANCE & BUSINESS', TOOLS.filter((t) => t.cat === 'FINANCE').map((t) => ({
      title: t.title, sub: t.sub,
      onClick: () => { closeDrawer(); openToolModal(t); }
    })));

    addSection('CONVERTERS & EVERYDAY', TOOLS.filter((t) => t.cat === 'CONVERTER').map((t) => ({
      title: t.title, sub: t.sub,
      onClick: () => { closeDrawer(); openToolModal(t); }
    })));
  }

  function openQuickSaveModal(valueToSave) {
    openModal(`Save ${valueToSave} to Variable`, (body) => {
      for (const [k, existing] of Object.entries(state.variables)) {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = 'drawer-item';
        b.innerHTML = `<span class="drawer-item-title">${existing ? `Overwrite ${k}` : `Save into ${k}`}</span><span class="drawer-item-sub">${existing || 'Empty'}</span>`;
        b.onclick = () => {
          state.variables[k] = valueToSave;
          isStoreMode = false;
          saveAndRender();
          closeModal();
        };
        body.appendChild(b);
      }
    }, [
      { label: '+ New Variable', cls: 'btn btn-tonal', onClick: () => { closeModal(); document.getElementById('btnAddVariable').click(); } },
      { label: 'Close', onClick: closeModal }
    ]);
  }

  function openVariablesModal() {
    openModal('Variables & Inventory', (body) => {
      const hdr1 = document.createElement('div');
      hdr1.className = 'drawer-section-hdr';
      hdr1.textContent = 'QUICK MEMORY SLOTS';
      body.appendChild(hdr1);

      const grid = document.createElement('div');
      grid.className = 'slot-grid';
      for (const k of DEFAULT_VARS) {
        const v = state.variables[k] || '';
        const card = document.createElement('button');
        card.type = 'button';
        card.className = `slot-card${v ? ' filled' : ''}`;
        card.innerHTML = `<div style="font-size:12px;color:var(--text-muted);font-weight:700;">Slot ${k}</div><div style="font-size:18px;font-weight:700;margin-top:4px;">${v || 'Empty slot'}</div>`;
        card.onclick = () => {
          if (v) {
            insertVariable(getActiveSession(), k);
            closeModal();
          } else {
            const cur = currentValueForStore(getActiveSession()) || prompt(`Value for ${k}:`) || '';
            if (cur) { state.variables[k] = cur; saveAndRender(); openVariablesModal(); }
          }
        };
        grid.appendChild(card);
      }
      body.appendChild(grid);

      const custom = Object.entries(state.variables).filter(([k]) => !DEFAULT_VARS.includes(k));
      const hdr2 = document.createElement('div');
      hdr2.className = 'drawer-section-hdr';
      hdr2.innerHTML = `<span>SAVED SHOPKEEPER PRESETS</span><span>${custom.length} active</span>`;
      body.appendChild(hdr2);

      if (!custom.length) {
        const seedBtn = document.createElement('button');
        seedBtn.type = 'button';
        seedBtn.className = 'btn btn-tonal';
        seedBtn.textContent = '+ Add Sample Shopkeeper Presets';
        seedBtn.onclick = () => {
          Object.assign(state.variables, { Milk: '45.5', GST_18: '18', Sugar_kg: '42', Delivery: '25' });
          Object.assign(state.variableNotes, { Milk: '45.50 per liter', GST_18: '18% standard tax', Sugar_kg: '42.00 per kg', Delivery: '25.00 flat fee' });
          saveAndRender();
          openVariablesModal();
        };
        body.appendChild(seedBtn);
      } else {
        for (const [k, v] of custom) {
          const row = document.createElement('div');
          row.className = 'card-box';
          row.style.display = 'flex';
          row.style.alignItems = 'center';
          row.style.gap = '8px';
          const info = document.createElement('div');
          info.style.flex = '1';
          info.innerHTML = `<div style="font-weight:700;font-size:14px;">${k}</div><div style="font-size:12px;color:var(--text-muted);">${v}${state.variableNotes[k] ? ' · ' + state.variableNotes[k] : ''}</div>`;
          const ins = document.createElement('button');
          ins.type = 'button';
          ins.className = 'btn btn-tonal';
          ins.textContent = 'Insert';
          ins.onclick = () => { insertVariable(getActiveSession(), k); closeModal(); };
          const del = document.createElement('button');
          del.type = 'button';
          del.className = 'btn btn-outline icon-btn';
          del.textContent = '✕';
          del.onclick = () => { delete state.variables[k]; delete state.variableNotes[k]; saveAndRender(); openVariablesModal(); };
          row.append(info, ins, del);
          body.appendChild(row);
        }
      }
    }, [
      { label: '+ Add Var', cls: 'btn btn-tonal', onClick: () => { closeModal(); document.getElementById('btnAddVariable').click(); } },
      { label: 'Close', onClick: closeModal }
    ]);
  }

  function openHistoryModal() {
    let totalRows = 0;
    let combined = 0;
    for (const s of state.sessions) {
      totalRows += s.rows.length;
      for (const r of s.rows) combined += Number(r.result) || 0;
    }
    const combinedStr = formatNumber(combined);
    let filterId = null;

    openModal('History & Export', (body) => {
      const stats = document.createElement('div');
      stats.className = 'stat-grid';
      stats.innerHTML = `
        <div class="card-box"><div style="font-size:11px;color:var(--text-muted);">Combined Σ</div><div style="font-size:16px;font-weight:700;">${combinedStr}</div></div>
        <div class="card-box"><div style="font-size:11px;color:var(--text-muted);">Sessions</div><div style="font-size:16px;font-weight:700;">${state.sessions.length}</div></div>
        <div class="card-box"><div style="font-size:11px;color:var(--text-muted);">Rows</div><div style="font-size:16px;font-weight:700;">${totalRows}</div></div>
      `;
      body.appendChild(stats);

      const filterBar = document.createElement('div');
      filterBar.className = 'tabs-scroll';
      body.appendChild(filterBar);

      const listWrap = document.createElement('div');
      listWrap.style.display = 'flex';
      listWrap.style.flexDirection = 'column';
      listWrap.style.gap = '8px';
      body.appendChild(listWrap);

      function draw() {
        filterBar.innerHTML = '';
        for (const [id, lbl] of [[null, 'All Sessions'], ...state.sessions.map((s) => [s.id, s.name])]) {
          const b = document.createElement('button');
          b.type = 'button';
          b.className = `tab-btn${filterId === id ? ' active' : ''}`;
          b.textContent = lbl;
          b.onclick = () => { filterId = id; draw(); };
          filterBar.appendChild(b);
        }
        listWrap.innerHTML = '';
        const list = filterId ? state.sessions.filter((s) => s.id === filterId) : state.sessions;
        let any = false;
        for (const s of list) {
          if (!s.rows.length) continue;
          any = true;
          const card = document.createElement('div');
          card.className = 'card-box';
          card.innerHTML = `<div style="display:flex;justify-content:space-between;font-weight:700;font-size:13px;color:var(--brand);margin-bottom:4px;"><span>${s.name}</span><span>Σ ${computeSessionSum(s)}</span></div>`;
          for (const r of s.rows) {
            const row = document.createElement('div');
            row.className = 'calc-row';
            row.innerHTML = `<span class="row-expr"></span><span class="row-res"></span>`;
            row.querySelector('.row-expr').textContent = r.expression;
            row.querySelector('.row-res').textContent = `= ${r.result}`;
            card.appendChild(row);
          }
          listWrap.appendChild(card);
        }
        if (!any) {
          const empty = document.createElement('div');
          empty.className = 'history-empty';
          empty.textContent = 'No calculation rows yet.';
          listWrap.appendChild(empty);
        }
      }
      draw();
    }, [
      {
        label: 'Export CSV',
        cls: 'btn btn-tonal',
        onClick: () => {
          const csvCell = (v) => `"${String(v).replace(/"/g, '""')}"`;
          const lines = ['Session,Expression,Result'];
          for (const s of state.sessions) for (const r of s.rows) lines.push(`${csvCell(s.name)},${csvCell(r.expression)},${csvCell(r.result)}`);
          const blob = new Blob([lines.join('\n')], { type: 'text/csv' });
          const a = document.createElement('a');
          a.href = URL.createObjectURL(blob);
          a.download = 'dualcalculator-history.csv';
          a.click();
        }
      },
      {
        label: 'Copy All Σ',
        onClick: () => {
          const text = state.sessions
            .filter((s) => s.rows.length)
            .map((s) => `[${s.name}]\n` + s.rows.map((r) => `  ${r.expression} = ${r.result}`).join('\n'))
            .join('\n\n');
          navigator.clipboard?.writeText(`DualCalculator Receipt (Combined Σ = ${combinedStr})\n\n${text}`);
        }
      }
    ]);
  }

  function openSettingsModal() {
    openModal('Settings & Accessibility', (body) => {
      const card1 = document.createElement('div');
      card1.className = 'card-box';
      card1.innerHTML = `<div style="font-weight:700;font-size:13px;margin-bottom:8px;">Accessibility & Ergonomics</div>`;
      const row = document.createElement('label');
      row.style.display = 'flex';
      row.style.justifyContent = 'space-between';
      row.style.alignItems = 'center';
      row.style.fontSize = '13px';
      row.innerHTML = `<span>Extra-Large Keypad</span>`;
      const cb = document.createElement('input');
      cb.type = 'checkbox';
      cb.checked = !!state.settings.largeKeypad;
      cb.onchange = () => { state.settings.largeKeypad = cb.checked; saveAndRender(); };
      row.appendChild(cb);
      card1.appendChild(row);
      body.appendChild(card1);

      const card2 = document.createElement('div');
      card2.className = 'card-box';
      card2.innerHTML = `<div style="font-weight:700;font-size:13px;margin-bottom:8px;">Appearance</div>`;
      const themeRow = document.createElement('div');
      themeRow.style.display = 'flex';
      themeRow.style.gap = '6px';
      for (const [m, lbl] of [['light', 'Light'], ['dark', 'Dark'], ['system', 'System']]) {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = `tab-btn${state.settings.theme === m ? ' active' : ''}`;
        b.style.flex = '1';
        b.textContent = lbl;
        b.onclick = () => { state.settings.theme = m; saveAndRender(); openSettingsModal(); };
        themeRow.appendChild(b);
      }
      card2.appendChild(themeRow);
      const accentRow = document.createElement('div');
      accentRow.style.display = 'flex';
      accentRow.style.gap = '6px';
      accentRow.style.flexWrap = 'wrap';
      accentRow.style.marginTop = '8px';
      for (const [aId, aLbl] of [['teal', 'Teal'], ['indigo', 'Indigo'], ['emerald', 'Emerald'], ['amber', 'Amber'], ['slate', 'Slate']]) {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = `tab-btn${(state.settings.accent || 'teal') === aId ? ' active' : ''}`;
        b.textContent = aLbl;
        b.onclick = () => { state.settings.accent = aId; saveAndRender(); openSettingsModal(); };
        accentRow.appendChild(b);
      }
      card2.appendChild(accentRow);
      const dom = document.createElement('div');
      dom.style.fontSize = '12px';
      dom.style.color = 'var(--brand)';
      dom.style.marginTop = '8px';
      dom.textContent = 'Web PWA Domain: dualcalculator.app.bluetext.in';
      card2.appendChild(dom);
      body.appendChild(card2);
    }, [{ label: 'Done', cls: 'btn btn-tonal', onClick: closeModal }]);
  }

  function openToolModal(tool) {
    let resultToInsert = '';
    openModal(tool.title, (body) => {
      const inputsWrap = document.createElement('div');
      inputsWrap.style.display = 'flex';
      inputsWrap.style.flexDirection = 'column';
      inputsWrap.style.gap = '8px';
      const resEl = document.createElement('div');
      resEl.style.fontSize = '18px';
      resEl.style.fontWeight = '700';
      resEl.style.color = 'var(--brand)';
      const detEl = document.createElement('div');
      detEl.style.fontSize = '12px';
      detEl.style.color = 'var(--text-muted)';

      function field(label, def, type = 'number') {
        const lbl = document.createElement('label');
        lbl.style.fontSize = '12px';
        lbl.style.color = 'var(--text-muted)';
        lbl.textContent = label;
        const inp = document.createElement('input');
        inp.className = 'field-input';
        inp.type = type;
        inp.step = 'any';
        inp.value = def;
        inputsWrap.append(lbl, inp);
        return inp;
      }

      if (tool.id === 'gst') {
        const a = field('Base Amount', '1000');
        const r = field('GST %', '18');
        const calc = () => {
          const amt = Number(a.value) || 0, rate = Number(r.value) || 0;
          const gst = amt * rate / 100, tot = amt + gst;
          resultToInsert = formatNumber(tot);
          resEl.textContent = `Total (Incl. GST): ${resultToInsert}`;
          detEl.textContent = `GST: ${formatNumber(gst)} · Excl: ${formatNumber(amt / (1 + rate / 100))}`;
        };
        a.oninput = r.oninput = calc; calc();
      } else if (tool.id === 'emi') {
        const p = field('Loan Principal', '100000'), r = field('Annual Rate %', '9.5'), m = field('Months', '12');
        const calc = () => {
          const P = Number(p.value) || 0, R = (Number(r.value) || 0) / 1200, N = Math.max(1, Number(m.value) || 1);
          const emi = R === 0 ? P / N : P * R * Math.pow(1 + R, N) / (Math.pow(1 + R, N) - 1);
          resultToInsert = formatNumber(emi);
          resEl.textContent = `Monthly EMI: ${resultToInsert}`;
          detEl.textContent = `Interest: ${formatNumber(emi * N - P)} · Total: ${formatNumber(emi * N)}`;
        };
        p.oninput = r.oninput = m.oninput = calc; calc();
      } else if (tool.id === 'mortgage') {
        const pr = field('Property Price', '5000000'), dn = field('Down Payment', '1000000'), r = field('Annual Rate %', '8.5'), y = field('Years', '20');
        const calc = () => {
          const P = Math.max(0, (Number(pr.value) || 0) - (Number(dn.value) || 0)), R = (Number(r.value) || 0) / 1200, N = Math.max(1, (Number(y.value) || 1) * 12);
          const pay = R === 0 ? P / N : P * R * Math.pow(1 + R, N) / (Math.pow(1 + R, N) - 1);
          resultToInsert = formatNumber(pay);
          resEl.textContent = `Monthly Payment: ${resultToInsert}`;
          detEl.textContent = `Loan: ${formatNumber(P)} · Total Interest: ${formatNumber(pay * N - P)}`;
        };
        pr.oninput = dn.oninput = r.oninput = y.oninput = calc; calc();
      } else if (tool.id === 'interest') {
        const p = field('Principal', '50000'), r = field('Rate %', '7.5'), y = field('Years', '3');
        const calc = () => {
          const P = Number(p.value) || 0, R = (Number(r.value) || 0) / 100, T = Number(y.value) || 0;
          const si = P * R * T, ci = P * Math.pow(1 + R, T) - P;
          resultToInsert = formatNumber(P + ci);
          resEl.textContent = `Compound Total: ${resultToInsert}`;
          detEl.textContent = `CI: ${formatNumber(ci)} · SI: ${formatNumber(si)} (Total ${formatNumber(P + si)})`;
        };
        p.oninput = r.oninput = y.oninput = calc; calc();
      } else if (tool.id === 'discount') {
        const p = field('Original Price', '1200'), d = field('Discount %', '15');
        const calc = () => {
          const P = Number(p.value) || 0, D = Number(d.value) || 0, saved = P * D / 100;
          resultToInsert = formatNumber(P - saved);
          resEl.textContent = `Final Price: ${resultToInsert}`;
          detEl.textContent = `Saved: ${formatNumber(saved)}`;
        };
        p.oninput = d.oninput = calc; calc();
      } else if (tool.id === 'currency') {
        const rates = { USD: 84.5, EUR: 91.2, GBP: 107.0, AED: 23.0, INR: 1.0 };
        const a = field('Amount', '100');
        const s1 = document.createElement('select'), s2 = document.createElement('select');
        s1.className = s2.className = 'field-input';
        for (const k of Object.keys(rates)) { s1.add(new Option(k, k)); s2.add(new Option(k, k)); }
        s1.value = 'USD'; s2.value = 'INR';
        inputsWrap.append(s1, s2);
        const calc = () => {
          const res = (Number(a.value) || 0) * rates[s1.value] / rates[s2.value];
          resultToInsert = formatNumber(res);
          resEl.textContent = `${resultToInsert} ${s2.value}`;
          detEl.textContent = `Offline rate: 1 ${s1.value} ≈ ${formatNumber(rates[s1.value] / rates[s2.value])} ${s2.value}`;
        };
        a.oninput = s1.onchange = s2.onchange = calc; calc();
      } else if (tool.id === 'unit') {
        const units = [
          ['kg → lb', 2.20462], ['lb → kg', 0.453592], ['m → ft', 3.28084],
          ['ft → m', 0.3048], ['L → mL', 1000], ['sqft → sqm', 0.092903]
        ];
        const v = field('Value', '10');
        const sel = document.createElement('select');
        sel.className = 'field-input';
        units.forEach(([l, f]) => sel.add(new Option(l, String(f))));
        inputsWrap.appendChild(sel);
        const calc = () => {
          const res = (Number(v.value) || 0) * Number(sel.value);
          resultToInsert = formatNumber(res);
          resEl.textContent = `Result: ${resultToInsert}`;
        };
        v.oninput = sel.onchange = calc; calc();
      } else if (tool.id === 'date') {
        const d1 = field('Start Date', '2026-01-01', 'date');
        const d2 = field('End Date', new Date().toISOString().slice(0, 10), 'date');
        const calc = () => {
          const t1 = Date.parse(d1.value), t2 = Date.parse(d2.value);
          if (!Number.isNaN(t1) && !Number.isNaN(t2)) {
            const days = Math.round(Math.abs(t2 - t1) / 86400000);
            resultToInsert = String(days);
            resEl.textContent = `${days} days`;
            detEl.textContent = `${Math.floor(days / 7)} weeks · ~${formatNumber(days / 30.4375)} months`;
          }
        };
        d1.oninput = d2.oninput = calc; calc();
      } else if (tool.id === 'tip') {
        const b = field('Bill Total', '850'), t = field('Tip %', '10'), p = field('People', '4');
        const calc = () => {
          const bill = Number(b.value) || 0, tip = Number(t.value) || 0, ppl = Math.max(1, Number(p.value) || 1);
          const tot = bill * (1 + tip / 100);
          resultToInsert = formatNumber(tot / ppl);
          resEl.textContent = `Per Person: ${resultToInsert}`;
          detEl.textContent = `Grand Total: ${formatNumber(tot)}`;
        };
        b.oninput = t.oninput = p.oninput = calc; calc();
      }

      body.append(inputsWrap, resEl, detEl);
    }, [
      { label: 'Insert to Calc', cls: 'btn btn-tonal', onClick: () => { if (resultToInsert) appendToken(getActiveSession(), resultToInsert); closeModal(); } },
      { label: 'Close', onClick: closeModal }
    ]);
  }

  // --- Event Listeners ---

  document.getElementById('btnMenu').addEventListener('click', openDrawer);
  document.getElementById('btnCloseDrawer').addEventListener('click', closeDrawer);
  drawerBackdrop.addEventListener('click', (e) => { if (e.target === drawerBackdrop) closeDrawer(); });
  document.getElementById('drawerSearch').addEventListener('input', (e) => renderDrawer(e.target.value));
  document.getElementById('btnDrawerVars').addEventListener('click', () => { closeDrawer(); openVariablesModal(); });
  document.getElementById('btnDrawerHistory').addEventListener('click', () => { closeDrawer(); openHistoryModal(); });
  document.getElementById('btnDrawerSettings').addEventListener('click', () => { closeDrawer(); openSettingsModal(); });
  document.getElementById('btnHistory').addEventListener('click', openHistoryModal);
  document.getElementById('btnCloseModal').addEventListener('click', closeModal);
  modalBackdrop.addEventListener('click', (e) => { if (e.target === modalBackdrop) closeModal(); });

  function nextSessionName() {
    const existing = new Set(state.sessions.map((s) => s.name));
    let n = state.sessions.length + 1;
    while (existing.has(`Calc ${n}`)) n++;
    return `Calc ${n}`;
  }

  document.getElementById('btnAddSession').addEventListener('click', () => {
    const s = { id: uid(), name: nextSessionName(), rows: [], currentInput: '', justEvaluated: false };
    state.sessions.push(s);
    if (isDualEnabled() && activePane === 'secondary') state.secondarySessionId = s.id;
    else state.primarySessionId = s.id;
    saveAndRender();
  });

  document.getElementById('btnToggleDual').addEventListener('click', () => {
    const next = !isDualEnabled();
    state.isDualMode = next;
    if (next && state.sessions.length < 2) {
      const s = { id: uid(), name: nextSessionName(), rows: [], currentInput: '', justEvaluated: false };
      state.sessions.push(s);
      state.secondarySessionId = s.id;
    } else if (next && state.primarySessionId === state.secondarySessionId) {
      const other = state.sessions.find((s) => s.id !== state.primarySessionId);
      if (other) state.secondarySessionId = other.id;
    }
    saveAndRender();
  });

  document.getElementById('btnSto').addEventListener('click', () => {
    if (!isStoreMode && currentValueForStore(getActiveSession()) === null) return;
    isStoreMode = !isStoreMode;
    renderVariables();
  });

  document.getElementById('btnAddVariable').addEventListener('click', () => {
    const raw = prompt('New variable name (e.g. Milk, Tax):');
    if (!raw) return;
    const clean = raw.trim().replace(/[^A-Za-z0-9_]/g, '');
    if (!clean || !/^[A-Za-z]/.test(clean)) {
      alert('Variable name must start with a letter.');
      return;
    }
    const val = currentValueForStore(getActiveSession());
    state.variables[clean] = val !== null ? val : '';
    isStoreMode = false;
    saveAndRender();
  });

  // Touch Swipe Left/Right to switch sessions
  let touchStartX = 0;
  let touchStartY = 0;
  const panesEl = document.getElementById('panesContainer');
  panesEl.addEventListener('touchstart', (e) => {
    if (e.touches.length === 1) {
      touchStartX = e.touches[0].clientX;
      touchStartY = e.touches[0].clientY;
    }
  }, { passive: true });
  panesEl.addEventListener('touchend', (e) => {
    if (e.changedTouches.length !== 1) return;
    const dx = e.changedTouches[0].clientX - touchStartX;
    const dy = e.changedTouches[0].clientY - touchStartY;
    if (Math.abs(dx) > 64 && Math.abs(dx) > Math.abs(dy) * 1.6) {
      cycleActiveSession(dx < 0 ? 1 : -1);
    }
  }, { passive: true });

  window.addEventListener('resize', () => render());

  // --- Hardware Keyboard Support ---

  window.addEventListener('keydown', (e) => {
    if (e.target && (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA' || e.target.tagName === 'SELECT')) return;
    const session = getActiveSession();

    if ((e.ctrlKey || e.metaKey) && (e.key.toLowerCase() === 'n' || e.key.toLowerCase() === 't')) {
      e.preventDefault(); document.getElementById('btnAddSession').click(); return;
    }
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
      e.preventDefault(); document.getElementById('btnSto').click(); return;
    }
    if (e.altKey && (e.key === 'ArrowLeft' || e.key === 'ArrowRight') && isDualEnabled()) {
      e.preventDefault(); activePane = e.key === 'ArrowLeft' ? 'primary' : 'secondary'; render(); return;
    }
    if (e.key === 'Enter' || e.key === '=') {
      if (document.activeElement && document.activeElement.tagName === 'BUTTON' && e.key === 'Enter') return;
      e.preventDefault(); evaluateSession(session);
    } else if (e.key === 'Backspace') {
      e.preventDefault(); session.currentInput = session.currentInput.slice(0, -1); session.justEvaluated = false; saveAndRender();
    } else if (e.key === 'Escape' || e.key === 'Delete') {
      e.preventDefault();
      if (!modalBackdrop.classList.contains('hidden')) closeModal();
      else if (!drawerBackdrop.classList.contains('hidden')) closeDrawer();
      else { session.currentInput = ''; session.justEvaluated = false; saveAndRender(); }
    } else if (/^[0-9.+\-*/()%^]$/.test(e.key)) {
      e.preventDefault(); appendToken(session, e.key);
    } else if (/^[a-zA-Z]$/.test(e.key) && !e.ctrlKey && !e.metaKey && !e.altKey) {
      e.preventDefault();
      const matched = Object.keys(state.variables).find((k) => k.toLowerCase() === e.key.toLowerCase());
      appendToken(session, matched || e.key.toUpperCase());
    }
  });

  // --- Joystick / Gamepad API Support ---

  let lastPadMove = 0;
  const prevButtons = {};

  function moveFocusSpatial(dx, dy) {
    const focusables = Array.from(document.querySelectorAll('button:not(.hidden), .calc-row'))
      .filter((el) => el.offsetParent !== null);
    if (!focusables.length) return;
    const current = document.activeElement;
    if (!focusables.includes(current)) { focusables[0].focus(); return; }
    const r = current.getBoundingClientRect();
    const cx = r.left + r.width / 2, cy = r.top + r.height / 2;
    let best = null, bestScore = Infinity;
    for (const el of focusables) {
      if (el === current) continue;
      const er = el.getBoundingClientRect();
      const vx = (er.left + er.width / 2) - cx, vy = (er.top + er.height / 2) - cy;
      if ((dx > 0 && vx <= 4) || (dx < 0 && vx >= -4) || (dy > 0 && vy <= 4) || (dy < 0 && vy >= -4)) continue;
      const score = (dx !== 0 ? Math.abs(vx) + Math.abs(vy) * 2.5 : Math.abs(vy) + Math.abs(vx) * 2.5);
      if (score < bestScore) { bestScore = score; best = el; }
    }
    if (best) best.focus();
  }

  function pollGamepads() {
    const pads = navigator.getGamepads ? navigator.getGamepads() : [];
    const now = performance.now();
    for (const pad of pads) {
      if (!pad) continue;
      const ax = pad.axes[0] || 0, ay = pad.axes[1] || 0;
      const dLeft = pad.buttons[14]?.pressed || ax < -0.55;
      const dRight = pad.buttons[15]?.pressed || ax > 0.55;
      const dUp = pad.buttons[12]?.pressed || ay < -0.55;
      const dDown = pad.buttons[13]?.pressed || ay > 0.55;

      if ((dLeft || dRight || dUp || dDown) && now - lastPadMove > 180) {
        lastPadMove = now;
        if (dLeft) moveFocusSpatial(-1, 0);
        else if (dRight) moveFocusSpatial(1, 0);
        else if (dUp) moveFocusSpatial(0, -1);
        else if (dDown) moveFocusSpatial(0, 1);
      }

      const justPressed = (idx) => {
        const key = `${pad.index}_${idx}`;
        const pressed = !!pad.buttons[idx]?.pressed;
        const edge = pressed && !prevButtons[key];
        prevButtons[key] = pressed;
        return edge;
      };

      const session = getActiveSession();
      if (justPressed(0)) {
        if (document.activeElement?.click) document.activeElement.click();
        else evaluateSession(session);
      } else if (justPressed(1)) {
        session.currentInput = session.currentInput.slice(0, -1); session.justEvaluated = false; saveAndRender();
      } else if (justPressed(2)) {
        evaluateSession(session);
      } else if (justPressed(3)) {
        session.currentInput = ''; session.justEvaluated = false; saveAndRender();
      } else if (justPressed(4)) {
        activePane = 'primary'; render();
      } else if (justPressed(5) && isDualEnabled()) {
        activePane = 'secondary'; render();
      }
    }
    requestAnimationFrame(pollGamepads);
  }
  requestAnimationFrame(pollGamepads);

  // --- PWA Install & Service Worker ---

  let deferredInstallPrompt = null;
  const installBtn = document.getElementById('btnInstallApp');
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault(); deferredInstallPrompt = e; installBtn.classList.remove('hidden');
  });
  installBtn.addEventListener('click', async () => {
    if (!deferredInstallPrompt) return;
    deferredInstallPrompt.prompt();
    await deferredInstallPrompt.userChoice;
    deferredInstallPrompt = null; installBtn.classList.add('hidden');
  });

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }

  render();
})();
