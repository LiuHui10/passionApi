(function () {
    "use strict";

    const svg = (inner, size) => `<svg width="${size || 16}" height="${size || 16}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">${inner}</svg>`;

    const ICONS = {
        search: svg('<circle cx="7" cy="7" r="4.4"/><path d="M10.4 10.4 14 14"/>'),
        refresh: svg('<path d="M13.4 7.4A5.6 5.6 0 1 1 11.6 4"/><path d="M12.2 2.4v2.6h-2.6"/>'),
        export: svg('<path d="M8 10.5V2.6"/><path d="m5.2 5.2 2.8-2.8 2.8 2.8"/><path d="M3.2 9.4V13h9.6v-3.6"/>'),
        settings: svg('<path d="M2.8 4.2h10.4"/><path d="M2.8 8h10.4"/><path d="M2.8 11.8h10.4"/><circle cx="6" cy="4.2" r="1.35" fill="currentColor" stroke="none"/><circle cx="10.2" cy="8" r="1.35" fill="currentColor" stroke="none"/><circle cx="5.2" cy="11.8" r="1.35" fill="currentColor" stroke="none"/>'),
        send: svg('<path d="M14.4 2.2 7.6 14.2l-1.9-5.2L2 6.7z" fill="currentColor" stroke="none"/>'),
        stop: svg('<rect x="4" y="4" width="8" height="8" rx="1.6" fill="currentColor" stroke="none"/>'),
        copy: svg('<rect x="5.2" y="5.2" width="8" height="8" rx="1.6"/><path d="M3.2 10.4V3.8A0.8 0.8 0 0 1 4 3h6.4"/>'),
        code: svg('<path d="m5.2 4.2-3 3.8 3 3.8"/><path d="m10.8 4.2 3 3.8-3 3.8"/>'),
        folder: svg('<path d="M2.2 4.4A1.4 1.4 0 0 1 3.6 3h3l1.5 2h4.3A1.4 1.4 0 0 1 13.8 6.4v6A1.4 1.4 0 0 1 12.4 13.8H3.6A1.4 1.4 0 0 1 2.2 12.4z"/>'),
        chevron: svg('<path d="m5.6 3.2 4.8 4.8-4.8 4.8"/>'),
        clock: svg('<circle cx="8" cy="8" r="6"/><path d="M8 4.6V8l2.5 1.7"/>'),
        check: svg('<path d="m3 8.6 3.2 3.1L13 4.4"/>'),
        x: svg('<path d="M4 4l8 8M12 4l-8 8"/>'),
        plus: svg('<path d="M8 3v10M3 8h10"/>'),
        trash: svg('<path d="M3 4.6h10"/><path d="M6 4.6V3.2h4v1.4"/><path d="M4.5 4.6 5.2 13h5.6L11.5 4.6"/>'),
        lock: svg('<rect x="4" y="7.2" width="8" height="6.4" rx="1.5"/><path d="M6 7.2V5.2a2 2 0 0 1 4 0v2"/>'),
        spark: svg('<path d="M8 2 9.6 6.4 14 8 9.6 9.6 8 14 6.4 9.6 2 8 6.4 6.4z"/>'),
        layers: svg('<path d="m8 2 6 3.4-6 3.4L2 5.4z"/><path d="m2 8.4 6 3.4 6-3.4"/><path d="m2 11.2 6 3.4 6-3.4"/>'),
        external: svg('<path d="M9 3.2h3.8v3.8"/><path d="M12.8 3.2 7 9"/><path d="M11 9.8v3.4H3.2V5.4h3.4"/>'),
        terminal: svg('<rect x="2.2" y="3.2" width="11.6" height="9.6" rx="1.8"/><path d="m4.6 7 2 1.6-2 1.6"/><path d="M8.6 10.4h2.8"/>'),
        book: svg('<path d="M3.2 3.6A1.6 1.6 0 0 1 4.8 2H13v10.8H4.8A1.6 1.6 0 0 0 3.2 14.4z"/><path d="M3.2 12.8a1.6 1.6 0 0 1 1.6-1.6H13"/>'),
        zap: svg('<path d="M9 1.8 3.2 9.2h3.9l-1 5 5.7-7.4h-3.9z" fill="currentColor" stroke="none"/>'),
        bookmark: svg('<path d="M4.4 2.6h7.2v10.8L8 10.2l-3.6 3.2z"/>'),
        arrow: svg('<path d="M3 8h10"/><path d="m9 4 4 4-4 4"/>'),
        shield: svg('<path d="M8 2 3.4 4v4.2c0 3 2.2 4.7 4.6 5.8 2.4-1.1 4.6-2.8 4.6-5.8V4z"/><path d="m5.7 8 1.6 1.6 3.1-3.3"/>'),
        save: svg('<path d="M3.2 3.2h8.2l1.4 1.4v8.2H3.2z"/><path d="M5.2 3.2v3h5.2v-3"/><path d="M5.2 12.8v-3.6h5.6v3.6"/>')
    };

    const icon = (name, size) => ICONS[name] || '';

    const state = {
        endpoints: [],
        selectedId: null,
        filter: 'ALL',
        query: '',
        settings: {
            environments: [{ name: 'dev', baseUrl: 'http://localhost:8080', headers: [] }],
            activeEnv: 'dev',
            variables: [],
            includeComments: true,
            autoScan: true,
            scanTests: false,
            timeoutMs: 30000,
            insecureTls: false,
            exportDir: '.passionApi/exports',
            savedParams: []
        },
        drafts: {},
        history: [],
        responses: {},
        values: { path: {}, query: {}, form: {} },
        enabled: {},
        headerRows: [],
        customParams: [],
        pendingSelectId: null,
        body: '',
        bodyMode: 'json',
        bodyVariant: 'plain',
        method: 'GET',
        url: '',
        urlCustom: false,
        response: null,
        sending: false,
        cancelling: false,
        scanning: false,
        progress: { done: 0, total: 0 },
        collapsed: {},
        historyOpen: false,
        tab: 'params',
        resTab: 'body',
        theme: 'dark',
        dataDir: '.passionApi',
        dataDirPath: '',
        settingsFile: '.passionApi/settings.json',
        newIds: [],
        settingsSavedAt: 0,
        scanSilent: false,
        gitignoreIgnored: false,
        store: {
            dir: '.passionApi',
            dirPath: '',
            endpointCount: 0,
            draftCount: 0,
            historyCount: 0,
            updatedAt: 0,
            ignored: false
        }
    };

    let draftTimer = null;
    let pendingDraft = null;
    let settingsTimer = null;
    let searchTimer = null;

    /* ---------------------------------------------------------------- utils */

    const esc = (value) => String(value === undefined || value === null ? '' : value)
        .replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

    const attr = (value) => esc(value);

    function normalizeSettings(raw) {
        const fallback = {
            environments: [{ name: 'dev', baseUrl: 'http://localhost:8080', headers: [] }],
            activeEnv: 'dev',
            variables: [],
            includeComments: true,
            autoScan: true,
            scanTests: false,
            timeoutMs: 30000,
            insecureTls: false,
            exportDir: '.passionApi/exports',
            savedParams: []
        };
        const source = raw || {};
        const s = Object.assign({}, fallback, source);
        s.environments = Array.isArray(source.environments) && source.environments.length
            ? source.environments.map((e) => ({
                name: String(e.name || 'dev'),
                baseUrl: String(e.baseUrl || ''),
                headers: Array.isArray(e.headers) ? e.headers.map((h) => ({
                    name: String(h.name || ''),
                    value: String(h.value || ''),
                    enabled: h.enabled !== false
                })) : []
            }))
            : fallback.environments;
        s.variables = Array.isArray(source.variables)
            ? source.variables.map((v) => ({ name: String(v.name || ''), value: String(v.value || '') }))
            : [];
        s.savedParams = Array.isArray(source.savedParams)
            ? source.savedParams.map((p) => ({
                name: String(p.name || ''),
                value: String(p.value || ''),
                location: String(p.location || 'query'),
                comment: String(p.comment || '')
            }))
            : [];
        s.activeEnv = s.environments.some((e) => e.name === s.activeEnv) ? s.activeEnv : s.environments[0].name;
        s.timeoutMs = Number(s.timeoutMs) || 30000;
        s.includeComments = s.includeComments !== false;
        s.autoScan = s.autoScan !== false;
        s.scanTests = s.scanTests === true;
        s.insecureTls = s.insecureTls === true;
        s.exportDir = String(s.exportDir || '.passionApi/exports');
        return s;
    }

    function currentEnv() {
        return state.settings.environments.find((e) => e.name === state.settings.activeEnv) || state.settings.environments[0];
    }

    function applyVars(text) {
        return String(text === undefined || text === null ? '' : text).replace(/\{\{([\w.-]+)\}\}/g, (match, name) => {
            const variable = (state.settings.variables || []).find((v) => v.name === name);
            return variable && variable.value !== '' ? variable.value : match;
        });
    }

    function joinUrl(base, path) {
        if (/^https?:\/\//i.test(path)) return path;
        const b = String(base || '').trimEnd('/');
        const p = String(path || '');
        if (!b) return p;
        return b + (p.startsWith('/') ? p : '/' + p);
    }

    function selectedEndpoint() {
        return state.endpoints.find((e) => e.id === state.selectedId) || null;
    }

    function filteredEndpoints() {
        let list = state.endpoints;
        if (state.filter !== 'ALL') list = list.filter((e) => e.httpMethod === state.filter);
        if (state.query) {
            const q = state.query.toLowerCase();
            list = list.filter((e) => (e.path + ' ' + (e.summary || '') + ' ' + e.controller + ' ' + e.methodName).toLowerCase().includes(q));
        }
        return list;
    }

    function methodClass(method) {
        const key = String(method || '').toLowerCase();
        return ['get', 'post', 'put', 'delete', 'patch'].includes(key) ? key : 'other';
    }

    function formatBytes(size) {
        if (!size && size !== 0) return '-';
        if (size < 1024) return size + ' B';
        if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB';
        return (size / 1024 / 1024).toFixed(2) + ' MB';
    }

    function formatDuration(ms) {
        if (ms === undefined || ms === null) return '-';
        if (ms < 1000) return ms + ' ms';
        return (ms / 1000).toFixed(2) + ' s';
    }

    function formatAgo(timestamp) {
        if (!timestamp) return '';
        const diff = Math.max(0, Date.now() - Number(timestamp));
        const minutes = Math.floor(diff / 60000);
        if (minutes < 1) return '刚刚';
        if (minutes < 60) return minutes + ' 分钟前';
        const hours = Math.floor(minutes / 60);
        if (hours < 24) return hours + ' 小时前';
        return Math.floor(hours / 24) + ' 天前';
    }

    function stripJsonComments(source) {
        let out = '';
        let inString = false;
        let escaped = false;
        let inLine = false;
        let inBlock = false;
        for (let i = 0; i < source.length; i += 1) {
            const c = source[i];
            const next = source[i + 1];
            if (inLine) {
                if (c === '\n') { inLine = false; out += c; }
                continue;
            }
            if (inBlock) {
                if (c === '*' && next === '/') { inBlock = false; i += 1; }
                continue;
            }
            if (inString) {
                out += c;
                if (escaped) escaped = false;
                else if (c === '\\') escaped = true;
                else if (c === '"') inString = false;
                continue;
            }
            if (c === '"') { inString = true; out += c; continue; }
            if (c === '/' && next === '/') { inLine = true; i += 1; continue; }
            if (c === '/' && next === '*') { inBlock = true; i += 1; continue; }
            out += c;
        }
        return out;
    }

    function normalizeBody(text) {
        if (!text) return null;
        try {
            JSON.parse(text);
            return text;
        } catch (e) {
            const cleaned = stripJsonComments(text);
            try {
                JSON.parse(cleaned);
                toast('检测到 JSON 注释，已自动移除后发送', 'info');
                return cleaned;
            } catch (e2) {
                return text;
            }
        }
    }

    function jsonHighlight(source) {
        if (!source) return '';
        let pretty = source;
        try {
            pretty = JSON.stringify(JSON.parse(source), null, 2);
        } catch (e) {
            return esc(source);
        }
        const pattern = /("(?:\\u[a-fA-F0-9]{4}|\\[^u]|[^\\"])*"\s*:|"(?:\\u[a-fA-F0-9]{4}|\\[^u]|[^\\"])*"|\btrue\b|\bfalse\b|\bnull\b|-?\d+(?:\.\d+)?(?:[eE][+\-]?\d+)?)/g;
        let html = '';
        let lastIndex = 0;
        let match = pattern.exec(pretty);
        while (match) {
            html += esc(pretty.slice(lastIndex, match.index));
            let cls = 'j-num';
            const token = match[0];
            if (token.startsWith('"')) {
                cls = /:\s*$/.test(token) ? 'j-key' : 'j-str';
            } else if (token === 'true' || token === 'false') {
                cls = 'j-bool';
            } else if (token === 'null') {
                cls = 'j-null';
            }
            html += '<span class="' + cls + '">' + esc(token) + '</span>';
            lastIndex = pattern.lastIndex;
            match = pattern.exec(pretty);
        }
        html += esc(pretty.slice(lastIndex));
        return html;
    }

    /* --------------------------------------------------------------- boot */

    function boot() {
        applyBootstrap(window.BOOTSTRAP || {});
        injectStaticIcons();
        renderFilters();
        renderEnvSelect();
        renderCount();
        renderTree();
        renderHistory();
        bindEvents();
        send({ type: 'ready' });

        const first = state.endpoints[0];
        if (first) {
            selectEndpoint(first.id);
            // 已有缓存时先展示，静默增量扫描，只补充新接口
            if (state.settings.autoScan) {
                window.setTimeout(() => scan(false, { silent: true }), 900);
            }
        } else {
            renderDetail();
            if (state.settings.autoScan) {
                window.setTimeout(() => scan(true), 500);
            }
        }
    }

    function applyBootstrap(bootstrap) {
        state.settings = normalizeSettings(bootstrap.settings);
        state.endpoints = Array.isArray(bootstrap.endpoints) ? bootstrap.endpoints : [];
        state.drafts = bootstrap.drafts || {};
        state.history = Array.isArray(bootstrap.history) ? bootstrap.history : [];
        state.theme = bootstrap.theme === 'light' ? 'light' : 'dark';
        state.dataDir = bootstrap.dataDir || '.passionApi';
        state.dataDirPath = bootstrap.dataDirPath || '';
        state.settingsFile = bootstrap.settingsFile || (state.dataDir + '/settings.json');
        state.gitignoreIgnored = bootstrap.gitignoreIgnored === true;
        state.store = Object.assign({}, state.store, bootstrap.store || {});
        state.store.dirPath = state.store.dirPath || state.dataDirPath;
        state.store.ignored = state.gitignoreIgnored;
        document.documentElement.dataset.theme = state.theme;
        const version = document.getElementById('versionText');
        if (version && bootstrap.version) version.textContent = bootstrap.version;
        const projectChip = document.getElementById('projectChip');
        if (projectChip && bootstrap.projectName) projectChip.textContent = bootstrap.projectName;
    }

    function injectStaticIcons() {
        const map = {
            searchIcon: 'search',
            scanIcon: 'refresh',
            exportIcon: 'export',
            btnSettings: 'settings',
            btnExpandAll: 'layers',
            btnCollapseAll: 'chevron',
            btnGitignoreTop: 'shield',
            drawerClose: 'x',
            drawerDataIcon: 'folder',
            drawerSaveIcon: 'save'
        };
        Object.keys(map).forEach((id) => {
            const el = document.getElementById(id);
            if (el) el.innerHTML = icon(map[id]);
        });
    }

    /* --------------------------------------------------------- render: shell */

    function renderCount() {
        const el = document.getElementById('epCount');
        if (!el) return;
        const total = state.endpoints.length;
        const filtered = filteredEndpoints().length;
        el.textContent = state.query || state.filter !== 'ALL' ? filtered + '/' + total : String(total);
        const progress = document.getElementById('scanProgress');
        if (progress) {
            const bar = progress.querySelector('.progress-bar');
            const ratio = state.progress.total > 0 ? state.progress.done / state.progress.total : 0;
            progress.classList.toggle('active', state.scanning);
            if (bar) bar.style.width = Math.max(2, Math.round(ratio * 100)) + '%';
        }
    }

    function renderFilters() {
        const el = document.getElementById('filters');
        if (!el) return;
        const items = ['ALL', 'GET', 'POST', 'PUT', 'DELETE', 'PATCH'];
        el.innerHTML = items.map((item) =>
            '<button class="chip ' + (state.filter === item ? 'active' : '') + '" data-filter="' + item + '" title="' + (item === 'ALL' ? '显示全部接口' : '只显示 ' + item + ' 接口') + '">' + item + '</button>'
        ).join('');
    }

    function renderEnvSelect() {
        const select = document.getElementById('envSelect');
        if (!select) return;
        select.innerHTML = state.settings.environments.map((env) =>
            '<option value="' + attr(env.name) + '"' + (env.name === state.settings.activeEnv ? ' selected' : '') + '>' + esc(env.name) + '</option>'
        ).join('');
        select.value = state.settings.activeEnv;
    }

    function renderTree() {
        const tree = document.getElementById('tree');
        if (!tree) return;

        if (state.scanning && !state.endpoints.length) {
            tree.innerHTML = new Array(8).fill('<div class="skeleton-row"></div>').join('');
            return;
        }

        const list = filteredEndpoints();
        if (!list.length) {
            tree.innerHTML = '<div class="history-empty" style="padding:22px 10px;line-height:1.7">' +
                (state.endpoints.length ? '没有匹配的接口，换个关键词试试。' : '还没有接口缓存，点击右上角「扫描」生成 .passionApi。') +
                '</div>';
            return;
        }

        const modules = new Map();
        list.forEach((endpoint) => {
            const moduleName = endpoint.module || '当前项目';
            if (!modules.has(moduleName)) modules.set(moduleName, new Map());
            const controllers = modules.get(moduleName);
            const classKey = endpoint.controllerClass || endpoint.controller;
            if (!controllers.has(classKey)) controllers.set(classKey, []);
            controllers.get(classKey).push(endpoint);
        });

        let html = '';
        modules.forEach((controllers, moduleName) => {
            html += '<div class="module-label">' + esc(moduleName) + '</div>';
            controllers.forEach((items, classKey) => {
                const groupKey = moduleName + '|' + classKey;
                const collapsed = state.collapsed[groupKey] === true;
                html += '<div class="group ' + (collapsed ? 'collapsed' : '') + '">';
                html += '<button class="group-head" data-group="' + attr(groupKey) + '" title="' + (collapsed ? '展开该控制器的接口' : '折叠该控制器的接口') + '">';
                html += '<span class="group-chevron">' + icon('chevron') + '</span>';
                html += '<span class="group-name">' + esc(items[0].controller || classKey) + '</span>';
                html += '<span class="group-count">' + items.length + '</span>';
                html += '</button>';
                if (!collapsed) {
                    items.forEach((endpoint) => {
                        const isNew = state.newIds.indexOf(endpoint.id) >= 0;
                        html += '<div class="ep ' + (state.selectedId === endpoint.id ? 'selected' : '') + '" data-ep="' + attr(endpoint.id) + '" title="在 passionApi 中查看并测试该接口">';
                        html += '<span class="method ' + methodClass(endpoint.httpMethod) + ' ep-method">' + esc(endpoint.httpMethod) + '</span>';
                        html += '<div class="ep-main"><span class="ep-path">' + (isNew ? '<span class="ep-new" title="本次新增的接口">新</span>' : '') + esc(endpoint.path) + '</span>';
                        html += '<span class="ep-name">' + esc(endpoint.summary || endpoint.methodName) + '</span></div>';
                        html += '<button class="ep-jump" data-action="openSourceId" data-id="' + attr(endpoint.id) + '" title="在编辑器中打开该接口源码">' + icon('code', 13) + '</button>';
                        html += '</div>';
                    });
                }
                html += '</div>';
            });
        });
        tree.innerHTML = html;
    }

    function renderHistory() {
        const el = document.getElementById('history');
        if (!el) return;
        const rows = state.history.slice(0, 10);
        let html = '<div class="history-head" id="historyHead">';
        html += '<span style="display:flex;align-items:center;gap:6px">' + icon('clock') + '最近请求</span>';
        html += '<span style="display:flex;align-items:center;gap:8px">' + (rows.length ? '<span style="font-size:9px;color:var(--muted-2)">' + rows.length + '</span>' : '') + icon(state.historyOpen ? 'chevron' : 'chevron') + '</span>';
        html += '</div>';
        html += '<div class="history-list">';
        if (!rows.length) {
            html += '<div class="history-empty">发送过的请求会出现在这里。</div>';
        } else {
            rows.forEach((item, index) => {
                html += '<div class="history-row" data-history="' + index + '">';
                html += '<span class="history-dot ' + (item.ok === false ? 'bad' : item.status ? 'ok' : '') + '"></span>';
                html += '<span class="method ' + methodClass(item.method) + '" style="min-width:32px;height:15px;font-size:8px">' + esc(item.method) + '</span>';
                html += '<span class="history-path">' + esc(item.path || item.url) + '</span>';
                html += '<span class="history-time">' + esc(formatAgo(item.at)) + '</span>';
                html += '</div>';
            });
        }
        html += '</div>';
        el.innerHTML = html;
        el.classList.toggle('open', state.historyOpen);
    }

    /* --------------------------------------------------------- render: detail */

    function renderDetail() {
        const detail = document.getElementById('detail');
        if (!detail) return;
        const endpoint = selectedEndpoint();
        if (!endpoint) {
            detail.innerHTML = emptyDetailHtml();
            return;
        }

        if (!state.url || !state.urlCustom) {
            state.url = computeUrl(endpoint);
        }

        const paramsCount = endpoint.params.filter((p) => ['path', 'query', 'form'].includes(p.location)).length + state.customParams.length;
        const tabs = [
            { id: 'params', label: '参数', badge: paramsCount },
            { id: 'headers', label: '请求头', badge: state.headerRows.length },
            { id: 'body', label: 'Body', badge: endpoint.bodyJson ? 'JSON' : endpoint.params.some((p) => p.location === 'form') ? 'FORM' : '' },
            { id: 'response', label: '响应', badge: state.response ? String(state.response.status || '') : '' },
            { id: 'docs', label: '文档', badge: '' }
        ];
        if (!tabs.some((t) => t.id === state.tab)) state.tab = 'params';

        const head = '<div class="detail-head">' +
            '<div class="crumbs">' +
            '<span class="crumb">' + esc(endpoint.module || '项目') + '</span><span class="sep">/</span>' +
            '<span class="crumb class">' + esc(endpoint.controller) + '</span>' +
            '<span class="sep">/</span><span class="crumb">' + esc(endpoint.methodName) + '</span>' +
            '<span class="store-chip" title="接口与参数保存在项目 ' + attr(state.dataDir) + ' 目录">' + icon('check', 11) + ' 已保存</span>' +
            '</div>' +
            '<div class="title-row">' +
            '<span class="method big ' + methodClass(endpoint.httpMethod) + '">' + esc(endpoint.httpMethod) + '</span>' +
            '<h1 class="ep-title">' + esc(endpoint.path) + '</h1>' +
            (endpoint.deprecated ? '<span class="badge-deprecated">已废弃</span>' : '') +
            '<button class="btn small ghost jump-source" data-action="openSource" title="跳转到该接口在编辑器中的代码位置">' + icon('code') + '<span>定位源码</span></button>' +
            '</div>' +
            '<div class="summary-line">' +
            '<span class="summary">' + esc(endpoint.summary || endpoint.methodName) + '</span>' +
            '<span class="dot">·</span><span class="mono">' + esc(endpoint.methodName) + '()</span>' +
            (endpoint.tags && endpoint.tags.length ? '<span class="dot">·</span><span class="mono">' + esc(endpoint.tags[0]) + '</span>' : '') +
            '<span class="dot">·</span><span class="mono" title="参数改动会自动保存到 .passionApi/params.json">参数自动保存</span>' +
            '</div>' +
            '<div class="url-row">' +
            '<div class="urlbar" title="可直接修改本次请求的 URL"><span class="url-prefix">' + esc(state.settings.activeEnv) + '</span>' +
            '<input id="urlInput" spellcheck="false" value="' + attr(state.url) + '" placeholder="http://localhost:8080/api"/></div>' +
            '<button class="btn primary" id="sendBtn" data-action="send" title="发送请求（Ctrl+Enter）">' + icon('send') + ' 发送</button>' +
            (state.sending
                ? '<button class="btn danger" id="cancelBtn" data-action="cancelSend" title="终止当前请求" ' + (state.cancelling ? 'disabled' : '') + '>' +
                    icon('stop') + ' ' + (state.cancelling ? '终止中' : '终止') + '</button>'
                : '') +
            '</div>' +
            '<div class="tabs">' + tabs.map((tab) =>
                '<button class="tab ' + (state.tab === tab.id ? 'active' : '') + '" data-action="tab" data-tab="' + tab.id + '" title="切换到' + tab.label + '页">' + tab.label +
                (tab.badge ? '<span class="tab-badge">' + esc(tab.badge) + '</span>' : '') + '</button>'
            ).join('') + '</div>' +
            '</div>';

        let body = '';
        if (state.tab === 'params') body = renderParamsTab(endpoint);
        else if (state.tab === 'headers') body = renderHeadersTab(endpoint);
        else if (state.tab === 'body') body = renderBodyTab(endpoint);
        else if (state.tab === 'response') body = renderResponseTab();
        else body = renderDocsTab(endpoint);

        detail.innerHTML = head + '<div class="detail-body">' + body + '</div>';

        if (state.tab === 'body' && state.bodyMode !== 'form') {
            const editor = document.getElementById('bodyEditor');
            if (editor) editor.value = state.body;
        }
        if (state.sending) {
            const button = document.getElementById('sendBtn');
            if (button) {
                button.disabled = true;
                button.innerHTML = '<span class="spinner"></span> 发送中';
            }
            const cancel = document.getElementById('cancelBtn');
            if (cancel) {
                cancel.disabled = state.cancelling;
                cancel.innerHTML = icon('stop') + ' ' + (state.cancelling ? '终止中' : '终止');
            }
        }
    }

    function emptyDetailHtml() {
        return '<div class="empty">' +
            '<div class="empty-orb">' + icon('zap', 38) + '</div>' +
            '<h2>' + (state.scanning ? '正在扫描项目接口' : '把接口带进 IDE') + '</h2>' +
            '<p>' + (state.scanning
                ? '正在解析 Controller、注解与 DTO 结构，稍等片刻…'
                : '首次使用会扫描项目里的 Spring MVC / JAX-RS 接口并写入 .passionApi；之后启动直接读取缓存，只增量补充新接口。') + '</p>' +
            '<div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;justify-content:center">' +
            '<button class="btn primary" data-action="scan" title="扫描项目并把新接口补充到 .passionApi">' + icon('refresh') + ' ' + (state.endpoints.length ? '增量扫描' : '扫描项目接口') + '</button>' +
            '<button class="btn ghost" data-action="openSettings" title="打开设置中心">' + icon('settings') + ' 设置</button>' +
            '</div>' +
            '<div class="hint"><kbd>Ctrl</kbd><span>+</span><kbd>Enter</kbd><span>发送请求</span><span>·</span><kbd>Ctrl</kbd><span>+</span><kbd>K</kbd><span>搜索接口</span></div>' +
            '</div>';
    }

    function renderParamsTab(endpoint) {
        const path = endpoint.params.filter((p) => p.location === 'path');
        const query = endpoint.params.filter((p) => p.location === 'query');
        const form = endpoint.params.filter((p) => p.location === 'form');

        let html = '<div class="auto-save-hint" title="参数改动会写入项目 .passionApi/params.json">' +
            icon('save', 12) + ' 参数自动保存到 <code>' + esc(state.dataDir) + '/params.json</code></div>';
        html += savedParamsBar();
        html += paramSection('路径参数', 'URL 中的 {占位变量}', path, 'path');
        html += paramSection('查询参数', 'Query String，可勾选是否参与请求', query, 'query');
        html += paramSection('表单字段', 'application/x-www-form-urlencoded', form, 'form');

        if (!path.length && !query.length && !form.length) {
            html += '<div class="response-empty" style="margin-bottom:14px">该接口没有显式入参。<br/><span style="font-size:10.5px;color:var(--muted-2)">可以在下面的自定义参数里补充 query、header 或 form 字段。</span></div>';
        }
        html += customParamsSection();
        return html;
    }

    function paramSection(title, desc, params, location) {
        if (!params.length) return '';
        let html = '<div class="section"><div class="section-head"><h2>' + title + '</h2>' +
            '<span class="pill">' + params.length + '</span><p>' + desc + '</p></div>';
        params.forEach((param) => { html += paramCard(param, location); });
        html += '</div>';
        return html;
    }

    function paramCard(param, location) {
        const key = location + ':' + param.name;
        const enabled = state.enabled[key] !== false;
        const value = (state.values[location] && state.values[location][param.name]) || '';
        const locked = location === 'path';
        let html = '<div class="param-card ' + (enabled ? '' : 'off') + '">';
        html += '<div class="param-top">';
        html += '<label class="switch" title="' + (locked ? '路径参数必须参与请求' : '是否参与本次请求') + '"><input type="checkbox" data-toggle="' + location + '" data-name="' + attr(param.name) + '" ' +
            (enabled ? 'checked' : '') + (locked ? ' disabled' : '') + '/><span></span></label>';
        html += '<code class="pname">' + esc(param.name) + '</code>';
        html += '<span class="ptype" title="' + attr(param.type) + '">' + esc(param.type) + '</span>';
        if (param.required) html += '<span class="preq">必填</span>';
        if (param.comment) html += '<span class="pcomment" title="' + attr(param.comment) + '">' + esc(param.comment) + '</span>';
        html += '<button class="mt-btn" data-action="saveCardParam" data-loc="' + location + '" data-name="' + attr(param.name) + '" title="保存为常用参数">' + icon('bookmark') + '</button>';
        html += '</div>';
        html += '<input class="pinput" data-field="' + location + '" data-name="' + attr(param.name) + '" value="' + attr(value) +
            '" placeholder="' + attr(param.defaultValue || param.sample || '') + '" title="参数值，支持 {{变量}}；修改后自动保存"/>';
        html += '</div>';
        return html;
    }

    function savedParamsBar() {
        const saved = state.settings.savedParams || [];
        let html = '<div class="section"><div class="section-head"><h2>常用参数</h2>' +
            '<span class="pill">' + saved.length + '</span>' +
            '<p>点一下直接填入当前接口；参数卡片右侧书签可随时保存</p></div>';
        if (!saved.length) {
            html += '<div class="saved-empty">把常用的 token、租户 ID 等保存到这里，切换接口后也能一键复用。</div>';
        } else {
            html += '<div class="saved-chips">' + saved.map((param, index) =>
                '<span class="saved-chip" data-saved-param="' + index + '" title="' + attr(locationName(param.location) + (param.comment ? ' · ' + param.comment : '')) + '">' +
                '<code>' + esc(param.name) + '</code>' +
                (param.value ? '<em>' + esc(param.value) + '</em>' : '') +
                '<i>' + esc(param.location || 'query') + '</i>' +
                '<button class="x-btn" data-action="removeSavedParam" data-i="' + index + '" title="移除">' + icon('x') + '</button>' +
                '</span>'
            ).join('') + '</div>';
        }
        return html + '</div>';
    }

    function customParamsSection() {
        const list = state.customParams;
        let html = '<div class="section"><div class="section-head"><h2>自定义参数</h2>' +
            '<span class="pill">' + list.length + '</span>' +
            '<p>补充扫描不到的入参，参与 URL / 表单 / 请求头拼装</p></div>';
        if (!list.length) {
            html += '<div class="saved-empty">没有额外参数。点击「添加参数」补充 query、header、form 或 path 字段。</div>';
        } else {
            html += '<div class="custom-list">';
            list.forEach((param, index) => {
                html += '<div class="custom-row' + (param.enabled === false ? ' off' : '') + '">';
                html += '<label class="switch" title="是否参与本次请求"><input type="checkbox" data-cp-toggle="' + index + '" ' + (param.enabled !== false ? 'checked' : '') + '/><span></span></label>';
                html += '<input data-cp="' + index + '" data-cpf="name" value="' + attr(param.name) + '" placeholder="参数名" spellcheck="false" title="自定义参数名"/>';
                html += '<select data-cp="' + index + '" data-cpf="location" title="参数位置">' +
                    ['query', 'header', 'form', 'path'].map((loc) => '<option value="' + loc + '"' + (param.location === loc ? ' selected' : '') + '>' + loc + '</option>').join('') +
                    '</select>';
                html += '<input data-cp="' + index + '" data-cpf="value" value="' + attr(param.value) + '" placeholder="值，支持 {{var}}" spellcheck="false" title="参数值，支持 {{变量}}"/>';
                html += '<button class="mt-btn" data-action="saveCustomParam" data-i="' + index + '" title="保存为常用参数">' + icon('bookmark') + '</button>';
                html += '<button class="x-btn" data-action="removeCustomParam" data-i="' + index + '" title="删除这个自定义参数">' + icon('x') + '</button>';
                html += '</div>';
            });
            html += '</div>';
        }
        html += '<div class="hdr-toolbar"><button class="btn small ghost" data-action="addCustomParam" title="添加一个扫描不到的入参">' + icon('plus') + ' 添加参数</button>' +
            (list.length ? '<button class="btn small ghost" data-action="saveAllCustomParams" title="把这些参数保存到常用参数">' + icon('bookmark') + ' 全部保存</button>' : '') +
            '</div>';
        return html + '</div>';
    }

    function renderHeadersTab() {
        let html = '<div class="section"><div class="section-head"><h2>请求头</h2>' +
            '<span class="pill">' + state.headerRows.length + '</span><p>全局请求头跟随设置自动同步，可临时开关</p></div>';

        if (!state.headerRows.length) {
            html += '<div class="response-empty">还没有请求头。全局请求头可以在设置里维护。</div>';
        } else {
            state.headerRows.forEach((row, index) => {
                html += '<div class="header-row">';
                html += '<label class="switch" title="是否发送这个请求头"><input type="checkbox" data-hrow-toggle="' + index + '" ' + (row.enabled ? 'checked' : '') + '/><span></span></label>';
                html += '<input data-hrow="' + index + '" data-hf="name" value="' + attr(row.name) + '" placeholder="Header" ' + (row.global ? 'readonly' : '') + ' title="' + (row.global ? '全局请求头，请在设置中修改' : '请求头名称') + '"/>';
                html += '<input data-hrow="' + index + '" data-hf="value" value="' + attr(row.value) + '" placeholder="值" title="请求头的值，支持 {{变量}}"/>';
                html += '<div style="display:flex;align-items:center;gap:5px">';
                html += '<span class="origin ' + (row.global ? 'global' : '') + '" title="' + (row.global ? '来自当前环境的全局请求头' : '只对当前接口生效') + '">' + (row.global ? '全局' : '接口') + '</span>';
                if (!row.global) {
                    html += '<button class="x-btn" data-action="removeHeader" data-i="' + index + '" title="删除这个请求头">' + icon('x') + '</button>';
                }
                html += '</div></div>';
            });
        }

        html += '<div class="hdr-toolbar"><button class="btn small ghost" data-action="addHeader" title="为当前接口添加一个请求头">' + icon('plus') + ' 添加请求头</button>' +
            '<span class="ct" title="本次请求会使用的 Content-Type">Content-Type <b>' + esc(requestContentType(selectedEndpoint())) + '</b></span>' +
            (state.settings.environments.length ? '<button class="small-link" data-action="openSettings" title="打开设置修改全局请求头">编辑全局请求头</button>' : '') +
            '</div></div>';
        return html;
    }

    function renderBodyTab(endpoint) {
        const hasForm = endpoint.params.some((p) => p.location === 'form');
        if (!endpoint.bodyJson && !hasForm) {
            return '<div class="response-empty">该接口没有请求体。<br/><span style="font-size:10.5px;color:var(--muted-2)">如果有表单参数，会显示在参数 Tab 中。</span></div>';
        }

        if (state.bodyMode === 'form') {
            let html = '<div class="section"><div class="section-head"><h2>Form Body</h2>' +
                '<span class="pill">' + endpoint.params.filter((p) => p.location === 'form').length + '</span>' +
                '<p>application/x-www-form-urlencoded</p></div>';
            endpoint.params.filter((p) => p.location === 'form').forEach((param) => {
                html += paramCard(param, 'form');
            });
            html += '</div>';
            return html;
        }

        const variant = state.bodyVariant;
        let html = '<div class="body-toolbar"><div class="segmented">' +
            '<button data-action="bodyVariant" data-variant="annotated" class="' + (variant === 'annotated' ? 'active' : '') + '" title="查看带字段注释的 JSON 示例">带注释</button>' +
            '<button data-action="bodyVariant" data-variant="plain" class="' + (variant === 'plain' ? 'active' : '') + '" title="查看可直接发送的纯净 JSON">纯净 JSON</button>' +
            '</div><span class="toolbar-spacer"></span>' +
            '<button class="btn small ghost" data-action="formatBody" title="格式化当前 JSON">' + icon('code') + ' 格式化</button>' +
            '<button class="btn small ghost" data-action="copyBody" title="复制请求体到剪贴板">' + icon('copy') + ' 复制</button>' +
            '</div>';
        html += '<div class="editor-wrap"><div class="editor-head"><span>request.json</span><span class="dots"><i></i><i></i><i></i></span></div>' +
            '<textarea id="bodyEditor" spellcheck="false" title="请求体，修改后自动保存"></textarea></div>';
        html += '<div style="font-size:10px;color:var(--muted-2);margin-top:7px;line-height:1.7">发送时会自动去掉 <code style="color:var(--muted)">//</code> 注释；也可以切回纯净 JSON。</div>';
        return html;
    }

    function renderResponseTab() {
        const response = state.response;
        if (!response) {
            return '<div class="response-empty"><span class="big">' + icon('terminal', 30) + '</span>' +
                '还没有发送过请求。填好参数后点「发送」。' +
                '<div style="margin-top:14px"><button class="btn primary" data-action="send" title="发送请求（Ctrl+Enter）">' + icon('send') + ' 发送请求</button></div></div>';
        }

        if (response.error && !response.status) {
            return '<div class="section"><div class="section-head"><h2>请求失败</h2></div>' +
                '<div class="code-block" style="border-color:rgba(251,113,133,.35)">' + esc(response.error) + '</div>' +
                '<div style="margin-top:10px;font-size:10.5px;color:var(--muted-2);word-break:break-all">' + esc(response.url) + '</div>' +
                '<div style="margin-top:12px"><button class="btn primary" data-action="send" title="重新发送这次请求">' + icon('refresh') + ' 重试</button></div></div>';
        }

        const ok = response.status >= 200 && response.status < 400;
        let html = '<div class="metrics">' +
            '<div class="metric ' + (ok ? 'ok' : 'bad') + '"><span>Status</span><b>' + response.status + ' ' + esc(response.statusText || '') + '</b></div>' +
            '<div class="metric"><span>Duration</span><b>' + formatDuration(response.durationMs) + '</b></div>' +
            '<div class="metric"><span>Size</span><b>' + formatBytes(response.sizeBytes) + '</b></div>' +
            '</div>';

        html += '<div class="resp-toolbar">' +
            '<div class="segmented">' +
            '<button data-action="resTab" data-res-tab="body" class="' + (state.resTab === 'body' ? 'active' : '') + '" title="查看响应正文">Body</button>' +
            '<button data-action="resTab" data-res-tab="headers" class="' + (state.resTab === 'headers' ? 'active' : '') + '" title="查看响应头">Headers</button>' +
            '</div><span class="meta-url" title="本次请求的完整 URL">' + esc(response.url || '') + '</span>' +
            '<button class="btn small ghost" data-action="copyResponse" title="复制响应正文">' + icon('copy') + ' 复制</button>' +
            '</div>';

        if (state.resTab === 'headers') {
            html += '<table class="doc-table"><thead><tr><th>名称</th><th>值</th></tr></thead><tbody>';
            (response.headers || []).forEach((header) => {
                html += '<tr><td><code>' + esc(header.name) + '</code></td><td style="word-break:break-all">' + esc(header.value) + '</td></tr>';
            });
            html += '</tbody></table>';
        } else {
            const contentType = response.contentType || '';
            const isJson = contentType.includes('json') || /^\s*[{\[]/.test(response.body || '');
            html += '<pre class="code-block">' + (isJson ? jsonHighlight(response.body || '') : esc(response.body || '（空响应）')) + '</pre>';
        }
        return html;
    }

    function renderDocsTab(endpoint) {
        const params = endpoint.params.filter((p) => p.location !== 'body');
        let html = '<div class="doc-actions">' +
            '<button class="btn small" data-action="exportCurrent" data-format="md" title="把这个接口导出为 Markdown">' + icon('book') + ' Markdown</button>' +
            '<button class="btn small" data-action="exportCurrent" data-format="html" title="把这个接口导出为独立 HTML">' + icon('export') + ' HTML</button>' +
            '<button class="btn small" data-action="exportCurrent" data-format="openapi" title="把这个接口导出为 OpenAPI 3.0">' + icon('code') + ' OpenAPI</button>' +
            '<button class="btn small ghost" data-action="copyCurl" title="复制当前接口的 cURL 命令">' + icon('copy') + ' 复制 cURL</button>' +
            '</div>';

        html += '<div class="doc-card"><h2>' + esc(endpoint.summary || endpoint.path) + '</h2>';
        html += '<div class="doc-meta"><span class="method ' + methodClass(endpoint.httpMethod) + '">' + esc(endpoint.httpMethod) + '</span>' +
            '<span>' + esc(endpoint.path) + '</span></div>';
        if (endpoint.description) {
            html += '<p style="color:var(--text-2);font-size:11.5px;line-height:1.7;margin:6px 0 0">' + esc(endpoint.description) + '</p>';
        }
        html += '<div class="doc-meta" style="margin-top:10px"><span>方法 <b style="color:var(--text-2)">' + esc(endpoint.methodName) + '</b></span>' +
            '<span>返回 <b style="color:var(--text-2)">' + esc(endpoint.returnType) + '</b></span></div>';

        if (params.length) {
            html += '<h3>请求参数</h3><table class="doc-table"><thead><tr><th>名称</th><th>位置</th><th>类型</th><th>说明</th></tr></thead><tbody>';
            params.forEach((param) => {
                html += '<tr><td><code>' + esc(param.name) + '</code></td><td>' + esc(locationName(param.location)) + '</td>' +
                    '<td><code>' + esc(param.type) + '</code></td><td>' + esc(param.comment || '-') + '</td></tr>';
            });
            html += '</tbody></table>';
        }

        if (endpoint.bodyJson) {
            html += '<h3>请求体示例</h3><pre class="code-block">' + esc(endpoint.bodyJsonAnnotated || endpoint.bodyJson) + '</pre>';
        }

        html += '<h3>cURL</h3><pre class="code-block">' + esc(curlText(endpoint)) + '</pre>';
        html += '</div>';
        return html;
    }

    function locationName(location) {
        return {
            path: '路径参数',
            query: '查询参数',
            header: '请求头',
            form: '表单',
            file: '文件',
            body: '请求体'
        }[location] || location;
    }

    /* ------------------------------------------------------------ request */

    function computeUrl(endpoint) {
        let path = endpoint.path || '';
        path = path.replace(/\{([^}]+)\}/g, (match, name) => {
            const value = state.values.path[name];
            if (value !== undefined && value !== '') return encodeURIComponent(applyVars(value));
            const extra = state.customParams.find((p) => p.location === 'path' && p.enabled !== false && p.name === name);
            return extra && extra.value !== '' ? encodeURIComponent(applyVars(extra.value)) : match;
        });
        const env = currentEnv();
        let url = /^https?:\/\//i.test(path) ? path : joinUrl(applyVars(env.baseUrl || ''), path);
        const query = [];
        endpoint.params.filter((p) => p.location === 'query').forEach((param) => {
            const key = 'query:' + param.name;
            if (state.enabled[key] === false) return;
            const value = state.values.query[param.name];
            if (value === undefined || value === '') return;
            query.push(encodeURIComponent(param.name) + '=' + encodeURIComponent(applyVars(value)));
        });
        state.customParams.forEach((param) => {
            if (param.location !== 'query' || param.enabled === false) return;
            if (!param.name || param.value === '') return;
            query.push(encodeURIComponent(param.name) + '=' + encodeURIComponent(applyVars(param.value)));
        });
        if (query.length) url += (url.includes('?') ? '&' : '?') + query.join('&');
        return url;
    }

    function requestContentType(endpoint) {
        if (!endpoint) return 'application/json';
        if (state.bodyMode === 'form' || endpoint.params.some((p) => p.location === 'form')) {
            return 'application/x-www-form-urlencoded';
        }
        return endpoint.contentType || 'application/json';
    }

    function buildFormBody(endpoint) {
        const pairs = endpoint.params.filter((p) => p.location === 'form').map((param) => {
            const key = 'form:' + param.name;
            if (state.enabled[key] === false) return null;
            const value = state.values.form[param.name] || '';
            if (value === '') return null;
            return encodeURIComponent(param.name) + '=' + encodeURIComponent(applyVars(value));
        }).filter(Boolean);
        state.customParams.forEach((param) => {
            if (param.location !== 'form' || param.enabled === false) return;
            if (!param.name || param.value === '') return;
            pairs.push(encodeURIComponent(param.name) + '=' + encodeURIComponent(applyVars(param.value)));
        });
        return pairs.join('&');
    }

    function buildRequestBody(endpoint) {
        if (!endpoint || endpoint.httpMethod === 'GET' || endpoint.httpMethod === 'HEAD') return null;
        if (state.bodyMode === 'form') {
            const body = buildFormBody(endpoint);
            return body || null;
        }
        if (!state.body || !state.body.trim()) return null;
        return normalizeBody(state.body);
    }

    function buildHeaders(body) {
        const headers = state.headerRows
            .filter((row) => row.enabled && row.name.trim())
            .map((row) => ({ name: row.name.trim(), value: applyVars(row.value) }));
        state.customParams.forEach((param) => {
            if (param.location !== 'header' || param.enabled === false) return;
            if (!param.name || !param.name.trim()) return;
            headers.push({ name: param.name.trim(), value: applyVars(param.value) });
        });
        if (body && !headers.some((h) => h.name.toLowerCase() === 'content-type')) {
            headers.push({ name: 'Content-Type', value: requestContentType(selectedEndpoint()) });
        }
        return headers;
    }

    function sendRequest() {
        const endpoint = selectedEndpoint();
        if (!endpoint || state.sending) return;
        const url = (state.url || computeUrl(endpoint)).trim();
        if (!/^http(s)?:\/\//i.test(url)) {
            toast('请先填写有效的 http(s) URL', 'error');
            return;
        }
        const body = buildRequestBody(endpoint);
        const headers = buildHeaders(body);
        const payload = {
            endpointId: endpoint.id,
            method: endpoint.httpMethod,
            url: url,
            headers: headers,
            body: body,
            contentType: requestContentType(endpoint),
            timeoutMs: state.settings.timeoutMs,
            insecureTls: state.settings.insecureTls
        };
        state.sending = true;
        state.cancelling = false;
        renderDetail();
        send({ type: 'send', payload: payload });
    }

    function cancelRequest() {
        if (!state.sending || state.cancelling) return;
        state.cancelling = true;
        renderDetail();
        toast('正在终止请求…', 'info');
        send({ type: 'cancelSend' });
    }

    function curlText(endpoint) {
        if (!endpoint) return '';
        const url = state.url || computeUrl(endpoint);
        const lines = ['curl -X ' + endpoint.httpMethod + " '" + url + "'"];
        const body = buildRequestBody(endpoint);
        if (body) lines.push("-H 'Content-Type: " + requestContentType(endpoint) + "'");
        state.headerRows.filter((row) => row.enabled && row.name.trim()).forEach((row) => {
            if (body && row.name.toLowerCase() === 'content-type') return;
            lines.push("-H '" + row.name.trim() + ': ' + applyVars(row.value) + "'");
        });
        if (body) lines.push("--data-raw '" + body.replace(/'/g, "'\\''") + "'");
        return lines.join(' \\\n  ');
    }

    /* ------------------------------------------------------------- drafts */

    function defaultsFor(endpoint, location) {
        const values = {};
        endpoint.params.filter((p) => p.location === location).forEach((param) => {
            if (param.defaultValue) values[param.name] = param.defaultValue;
            else if (param.required) values[param.name] = param.sample || '';
            else if (location === 'path' && param.sample) values[param.name] = param.sample;
            else values[param.name] = '';
        });
        return values;
    }

    function defaultEnabled(endpoint) {
        const map = {};
        endpoint.params.forEach((param) => {
            const key = param.location + ':' + param.name;
            if (param.location === 'path' || param.location === 'file') map[key] = true;
            else if (param.location === 'query') map[key] = !!param.required || !!param.defaultValue;
            else if (param.location === 'form') map[key] = true;
            else if (param.location === 'header') map[key] = !!param.required || !!(param.defaultValue || param.sample);
            else map[key] = true;
        });
        return map;
    }

    function buildHeaderRows(endpoint, draft) {
        const env = currentEnv();
        let rows = (env.headers || []).filter((h) => h.name || h.value).map((h) => ({
            name: h.name, value: h.value, enabled: h.enabled !== false, global: true
        }));

        if (draft && Array.isArray(draft.headers)) {
            const draftGlobal = draft.headers.filter((h) => h.global);
            rows = rows.map((row) => {
                const saved = draftGlobal.find((h) => h.name === row.name);
                // 值始终取当前环境设置，保证改了全局请求头后每个接口都立即生效
                return saved ? Object.assign({}, row, { enabled: saved.enabled !== false }) : row;
            });
            draft.headers.filter((h) => !h.global).forEach((h) => {
                rows.push({ name: h.name, value: h.value, enabled: h.enabled !== false, global: false });
            });
        }

        endpoint.params.filter((p) => p.location === 'header').forEach((param) => {
            if (rows.some((row) => row.name === param.name)) return;
            const saved = draft && Array.isArray(draft.headers) ? draft.headers.find((h) => h.name === param.name) : null;
            rows.push({
                name: param.name,
                value: saved ? saved.value : (param.defaultValue || param.sample || ''),
                enabled: saved ? saved.enabled : (!!param.required || !!param.defaultValue),
                global: false
            });
        });
        return rows;
    }

    function selectEndpoint(id) {
        const endpoint = state.endpoints.find((e) => e.id === id);
        if (!endpoint) return;
        if (state.selectedId && state.selectedId !== id) flushPendingDraft();
        state.selectedId = id;
        state.tab = 'params';
        state.resTab = 'body';
        state.response = state.responses[id] || null;
        loadEndpointDraft(endpoint);
        renderTree();
        renderDetail();
    }

    function loadEndpointDraft(endpoint) {
        const draft = state.drafts[endpoint.id] || null;
        state.values = {
            path: Object.assign({}, defaultsFor(endpoint, 'path')),
            query: Object.assign({}, defaultsFor(endpoint, 'query')),
            form: Object.assign({}, defaultsFor(endpoint, 'form'))
        };
        state.enabled = defaultEnabled(endpoint);

        if (draft) {
            ['path', 'query', 'form'].forEach((location) => {
                if (draft[location] && typeof draft[location] === 'object') {
                    state.values[location] = Object.assign(state.values[location], draft[location]);
                }
            });
            Object.keys(draft.enabled || {}).forEach((key) => {
                state.enabled[key] = draft.enabled[key] !== false;
            });
        }

        state.headerRows = buildHeaderRows(endpoint, draft);
        state.customParams = draft && Array.isArray(draft.custom)
            ? draft.custom.map((param) => ({
                name: String(param.name || ''),
                value: String(param.value || ''),
                location: String(param.location || 'query'),
                enabled: param.enabled !== false
            }))
            : [];
        state.bodyMode = draft && draft.bodyMode ? draft.bodyMode : (endpoint.params.some((p) => p.location === 'form') ? 'form' : 'json');
        state.body = draft && typeof draft.body === 'string' && draft.body !== ''
            ? draft.body
            : (state.settings.includeComments ? (endpoint.bodyJsonAnnotated || endpoint.bodyJson) : endpoint.bodyJson);
        state.bodyVariant = state.body === endpoint.bodyJsonAnnotated && endpoint.bodyJsonAnnotated
            ? 'annotated'
            : (state.body === endpoint.bodyJson ? 'plain' : 'custom');
        state.urlCustom = !!(draft && draft.urlCustom);
        state.url = draft && draft.urlCustom && draft.url ? draft.url : computeUrl(endpoint);
    }

    /** 把当前编辑状态打包成一份草稿快照，供自动保存和切换接口时立即落盘。 */
    function draftSnapshot(endpoint) {
        return {
            path: Object.assign({}, state.values.path),
            query: Object.assign({}, state.values.query),
            form: Object.assign({}, state.values.form),
            enabled: Object.assign({}, state.enabled),
            headers: state.headerRows.map((row) => row.global
                ? { name: row.name, value: '', enabled: row.enabled, global: true }
                : Object.assign({}, row)),
            custom: state.customParams.map((param) => Object.assign({}, param)),
            body: state.body,
            bodyMode: state.bodyMode,
            method: endpoint.httpMethod,
            url: state.url,
            urlCustom: state.urlCustom
        };
    }

    function persistDraft() {
        const endpoint = selectedEndpoint();
        if (!endpoint) return;
        // 先在本地留一份，切走再切回来时不会读到旧草稿。
        pendingDraft = { endpointId: endpoint.id, draft: draftSnapshot(endpoint) };
        state.drafts[endpoint.id] = pendingDraft.draft;
        state.store.draftCount = Object.keys(state.drafts).length;
        window.clearTimeout(draftTimer);
        draftTimer = window.setTimeout(flushPendingDraft, 380);
    }

    function flushPendingDraft() {
        window.clearTimeout(draftTimer);
        draftTimer = null;
        if (!pendingDraft) return;
        const payload = pendingDraft;
        pendingDraft = null;
        send({ type: 'draft:save', endpointId: payload.endpointId, draft: payload.draft });
    }

    function syncUrlField() {
        if (state.urlCustom) return;
        const endpoint = selectedEndpoint();
        if (!endpoint) return;
        state.url = computeUrl(endpoint);
        const input = document.getElementById('urlInput');
        if (input && document.activeElement !== input) input.value = state.url;
    }

    /* ------------------------------------------------------------- events */

    function bindEvents() {
        document.addEventListener('click', onClick);
        document.addEventListener('input', onInput);
        document.addEventListener('change', onChange);
        document.addEventListener('keydown', onKeyDown);

        const scanButton = document.getElementById('btnScan');
        if (scanButton) scanButton.addEventListener('click', () => scan(true));
        const exportButton = document.getElementById('btnExport');
        if (exportButton) exportButton.addEventListener('click', () => exportDocs('all', []));
        const settingsButton = document.getElementById('btnSettings');
        if (settingsButton) settingsButton.addEventListener('click', openDrawer);
        const closeButton = document.getElementById('drawerClose');
        if (closeButton) closeButton.addEventListener('click', closeDrawer);
        const scrim = document.getElementById('scrim');
        if (scrim) scrim.addEventListener('click', closeDrawer);

        const expand = document.getElementById('btnExpandAll');
        if (expand) expand.addEventListener('click', () => { state.collapsed = {}; renderTree(); });
        const collapse = document.getElementById('btnCollapseAll');
        if (collapse) collapse.addEventListener('click', () => {
            state.collapsed = {};
            state.endpoints.forEach((e) => {
                state.collapsed[(e.module || '当前项目') + '|' + (e.controllerClass || e.controller)] = true;
            });
            renderTree();
        });
    }

    function onClick(event) {
        const actionEl = event.target.closest('[data-action]');
        if (actionEl) {
            handleAction(actionEl.dataset.action, actionEl, event);
            return;
        }

        const savedChip = event.target.closest('[data-saved-param]');
        if (savedChip) {
            applySavedParam(Number(savedChip.dataset.savedParam));
            return;
        }

        const group = event.target.closest('[data-group]');
        if (group) {
            const key = group.dataset.group;
            state.collapsed[key] = !state.collapsed[key];
            renderTree();
            return;
        }

        const chip = event.target.closest('[data-filter]');
        if (chip) {
            state.filter = chip.dataset.filter;
            renderFilters();
            renderTree();
            renderCount();
            return;
        }

        const row = event.target.closest('[data-ep]');
        if (row) {
            selectEndpoint(row.dataset.ep);
            return;
        }

        const historyRow = event.target.closest('[data-history]');
        if (historyRow) {
            const item = state.history[Number(historyRow.dataset.history)];
            if (item && item.endpointId) {
                selectEndpoint(item.endpointId);
                if (item.url) {
                    state.url = item.url;
                    state.urlCustom = true;
                    const input = document.getElementById('urlInput');
                    if (input) input.value = item.url;
                    persistDraft();
                }
            }
            return;
        }

        if (event.target.closest('#historyHead')) {
            state.historyOpen = !state.historyOpen;
            renderHistory();
        }
    }

    function onInput(event) {
        const target = event.target;

        if (target.id === 'searchInput') {
            state.query = target.value.trim();
            window.clearTimeout(searchTimer);
            searchTimer = window.setTimeout(() => {
                renderTree();
                renderCount();
            }, 140);
            return;
        }

        if (target.id === 'urlInput') {
            state.url = target.value;
            state.urlCustom = true;
            persistDraft();
            return;
        }

        if (target.id === 'bodyEditor') {
            state.body = target.value;
            state.bodyVariant = 'custom';
            document.querySelectorAll('[data-action="bodyVariant"]').forEach((button) => {
                button.classList.toggle('active', button.dataset.variant === state.bodyVariant);
            });
            persistDraft();
            return;
        }

        if (target.dataset.field) {
            const location = target.dataset.field;
            const name = target.dataset.name;
            if (!state.values[location]) state.values[location] = {};
            state.values[location][name] = target.value;
            const key = location + ':' + name;
            if (target.value !== '') state.enabled[key] = true;
            syncUrlField();
            persistDraft();
            return;
        }

        if (target.dataset.cp !== undefined) {
            const index = Number(target.dataset.cp);
            const field = target.dataset.cpf;
            const param = state.customParams[index];
            if (param) {
                param[field] = target.value;
                if (field === 'name' && target.value) param.enabled = true;
                syncUrlField();
                persistDraft();
            }
            return;
        }

        if (target.dataset.hrow !== undefined) {
            const index = Number(target.dataset.hrow);
            const field = target.dataset.hf;
            if (state.headerRows[index]) {
                state.headerRows[index][field] = target.value;
                persistDraft();
            }
            return;
        }

        if (target.dataset.setting) {
            handleSetting(target);
            return;
        }

        if (target.dataset.gh !== undefined) {
            const index = Number(target.dataset.gh);
            const field = target.dataset.ghf;
            const env = currentEnv();
            if (env.headers[index]) {
                env.headers[index][field] = target.value;
                saveSettings();
            }
            return;
        }

        if (target.dataset.var !== undefined) {
            const index = Number(target.dataset.var);
            const field = target.dataset.varf;
            if (state.settings.variables[index]) {
                state.settings.variables[index][field] = target.value;
                saveSettings();
            }
            return;
        }

        if (target.dataset.sp !== undefined) {
            const index = Number(target.dataset.sp);
            const field = target.dataset.spf;
            const saved = (state.settings.savedParams || [])[index];
            if (saved) {
                saved[field] = target.value;
                saveSettings();
            }
        }
    }

    function onChange(event) {
        const target = event.target;

        if (target.id === 'envSelect') {
            state.settings.activeEnv = target.value;
            saveSettings();
            state.urlCustom = false;
            renderDetail();
            return;
        }

        if (target.dataset.toggle) {
            state.enabled[target.dataset.toggle + ':' + target.dataset.name] = target.checked;
            syncUrlField();
            persistDraft();
            renderDetail();
            return;
        }

        if (target.dataset.hrowToggle !== undefined) {
            const index = Number(target.dataset.hrowToggle);
            if (state.headerRows[index]) {
                state.headerRows[index].enabled = target.checked;
                persistDraft();
                renderDetail();
            }
            return;
        }

        if (target.dataset.cpToggle !== undefined) {
            const index = Number(target.dataset.cpToggle);
            const param = state.customParams[index];
            if (param) {
                param.enabled = target.checked;
                syncUrlField();
                persistDraft();
                renderDetail();
            }
            return;
        }

        if (target.dataset.setting) {
            handleSetting(target);
            return;
        }

        if (target.dataset.gh !== undefined && target.dataset.ghf === 'enabled') {
            const env = currentEnv();
            const index = Number(target.dataset.gh);
            if (env.headers[index]) {
                env.headers[index].enabled = target.checked;
                saveSettings();
            }
        }
    }

    function onKeyDown(event) {
        if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
            event.preventDefault();
            const input = document.getElementById('searchInput');
            if (input) input.focus();
        }
        if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
            event.preventDefault();
            if (selectedEndpoint() && !state.sending) sendRequest();
        }
        if (event.key === 'Escape') {
            closeDrawer();
        }
    }

    function handleSetting(target) {
        const key = target.dataset.setting;
        const value = target.type === 'checkbox' ? target.checked : target.value;
        if (key === 'baseUrl') currentEnv().baseUrl = value;
        else if (key === 'envName') {
            const env = currentEnv();
            const oldName = env.name;
            env.name = String(value || '').trim() || oldName;
            if (state.settings.activeEnv === oldName) state.settings.activeEnv = env.name;
            renderEnvSelect();
        } else if (key === 'timeoutMs') state.settings.timeoutMs = Number(value) || 30000;
        else if (key === 'exportDir') state.settings.exportDir = value;
        else state.settings[key] = value;
        saveSettings();
        if (key === 'baseUrl') {
            state.urlCustom = false;
            syncUrlField();
        }
    }

    function handleAction(action, element, event) {
        switch (action) {
            case 'scan':
                scan(true);
                break;
            case 'openSettings':
                openDrawer();
                break;
            case 'gitignore':
                send({ type: 'gitignore' });
                break;
            case 'openDataDir':
                send({ type: 'openDataDir' });
                break;
            case 'copyPath':
                copyText((state.store && state.store.dirPath) || state.dataDirPath || state.dataDir);
                break;
            case 'tab':
                state.tab = element.dataset.tab;
                renderDetail();
                break;
            case 'send':
                sendRequest();
                break;
            case 'cancelSend':
                cancelRequest();
                break;
            case 'openSource':
                openSource();
                break;
            case 'openSourceId':
                openSourceById(element.dataset.id);
                break;
            case 'addHeader':
                state.headerRows.push({ name: '', value: '', enabled: true, global: false });
                renderDetail();
                focusLastHeader();
                break;
            case 'removeHeader':
                state.headerRows.splice(Number(element.dataset.i), 1);
                persistDraft();
                renderDetail();
                break;
            case 'addCustomParam':
                state.customParams.push({ name: '', value: '', location: 'query', enabled: true });
                persistDraft();
                renderDetail();
                focusLastCustomParam();
                break;
            case 'removeCustomParam':
                state.customParams.splice(Number(element.dataset.i), 1);
                syncUrlField();
                persistDraft();
                renderDetail();
                break;
            case 'saveCustomParam':
                saveParamToLibrary(state.customParams[Number(element.dataset.i)]);
                break;
            case 'saveAllCustomParams':
                saveCustomParams();
                break;
            case 'saveCardParam':
                saveParamToLibrary({
                    name: element.dataset.name,
                    value: (state.values[element.dataset.loc] || {})[element.dataset.name] || '',
                    location: element.dataset.loc
                });
                break;
            case 'removeSavedParam':
                removeSavedParam(Number(element.dataset.i));
                break;
            case 'bodyVariant':
                setBodyVariant(element.dataset.variant);
                break;
            case 'formatBody':
                formatBody();
                break;
            case 'copyBody':
                copyText(state.body || '');
                break;
            case 'copyCurl':
                copyText(curlText(selectedEndpoint()));
                break;
            case 'copyResponse':
                copyText((state.response && state.response.body) || '');
                break;
            case 'resTab':
                state.resTab = element.dataset.resTab;
                renderDetail();
                break;
            case 'exportCurrent':
                exportDocs(element.dataset.format, [state.selectedId]);
                break;
            case 'clearHistory':
                state.history = [];
                state.responses = {};
                renderHistory();
                send({ type: 'history:clear' });
                break;
            case 'addEnv':
                addEnv();
                break;
            case 'removeEnv':
                removeEnv(element.dataset.env);
                break;
            case 'selectEnv':
                setActiveEnv(element.dataset.env);
                break;
            case 'addGlobalHeader':
                currentEnv().headers.push({ name: '', value: '', enabled: true });
                saveSettings();
                renderSettings();
                break;
            case 'removeGlobalHeader':
                currentEnv().headers.splice(Number(element.dataset.i), 1);
                saveSettings();
                renderSettings();
                break;
            case 'addVariable':
                state.settings.variables.push({ name: '', value: '' });
                saveSettings();
                renderSettings();
                break;
            case 'removeVariable':
                state.settings.variables.splice(Number(element.dataset.i), 1);
                saveSettings();
                renderSettings();
                break;
            default:
                break;
        }
    }

    /* ------------------------------------------------------------- actions */

    function scan(force, options) {
        if (state.scanning) return;
        const opts = options || {};
        state.scanning = true;
        state.scanSilent = !!opts.silent;
        state.progress = { done: 0, total: 0 };
        renderCount();
        renderTree();
        renderDetail();
        send({
            type: 'scan',
            force: !!force,
            silent: !!opts.silent,
            includeTests: state.settings.scanTests
        });
    }

    function openSource() {
        if (state.selectedId) openSourceById(state.selectedId);
    }

    function openSourceById(id) {
        const endpoint = state.endpoints.find((e) => e.id === id);
        if (!endpoint) return;
        if (state.selectedId !== id) selectEndpoint(id);
        toast('正在打开 ' + (endpoint.methodName || '接口') + ' 的源码…', 'info');
        send({ type: 'openSource', path: endpoint.filePath, offset: endpoint.offset, line: endpoint.line });
    }

    function focusLastCustomParam() {
        const inputs = document.querySelectorAll('[data-cp][data-cpf="name"]');
        const last = inputs[inputs.length - 1];
        if (last) last.focus();
    }

    function saveParamToLibrary(param) {
        if (!param || !param.name) {
            toast('请先填写参数名', 'error');
            return false;
        }
        const library = state.settings.savedParams || (state.settings.savedParams = []);
        const location = param.location || 'query';
        const existing = library.find((item) => item.name === param.name && item.location === location);
        if (existing) {
            existing.value = param.value || '';
        } else {
            library.push({ name: param.name, value: param.value || '', location: location, comment: param.comment || '' });
        }
        saveSettings();
        renderDetail();
        toast('已保存常用参数 ' + param.name, 'success');
        return true;
    }

    function saveCustomParams() {
        const library = state.settings.savedParams || (state.settings.savedParams = []);
        let saved = 0;
        state.customParams.forEach((param) => {
            if (!param.name) return;
            const location = param.location || 'query';
            const existing = library.find((item) => item.name === param.name && item.location === location);
            if (existing) existing.value = param.value || '';
            else library.push({ name: param.name, value: param.value || '', location: location, comment: '' });
            saved += 1;
        });
        if (!saved) {
            toast('没有可保存的参数', 'info');
            return;
        }
        saveSettings();
        renderDetail();
        toast('已保存 ' + saved + ' 个常用参数', 'success');
    }

    function removeSavedParam(index) {
        const library = state.settings.savedParams || [];
        if (!library[index]) return;
        library.splice(index, 1);
        saveSettings();
        renderDetail();
        renderSettings();
    }

    function applySavedParam(index) {
        const saved = (state.settings.savedParams || [])[index];
        const endpoint = selectedEndpoint();
        if (!saved || !endpoint) return;
        const location = saved.location || 'query';
        if (location === 'header') {
            const row = state.headerRows.find((item) => !item.global && item.name === saved.name);
            if (row) {
                row.value = saved.value;
                row.enabled = true;
            } else {
                state.headerRows.push({ name: saved.name, value: saved.value, enabled: true, global: false });
            }
        } else if (['path', 'query', 'form'].includes(location) && endpoint.params.some((p) => p.name === saved.name && p.location === location)) {
            if (!state.values[location]) state.values[location] = {};
            state.values[location][saved.name] = saved.value;
            state.enabled[location + ':' + saved.name] = true;
        } else {
            const custom = state.customParams.find((item) => item.name === saved.name && item.location === location);
            if (custom) {
                custom.value = saved.value;
                custom.enabled = true;
            } else {
                state.customParams.push({ name: saved.name, value: saved.value, location: location, enabled: true });
            }
        }
        syncUrlField();
        persistDraft();
        renderDetail();
        toast('已填入参数 ' + saved.name, 'success');
    }

    /** 设置里改完全局请求头后，把最新值同步到当前接口的请求头列表。 */
    function refreshHeaderRows() {
        const endpoint = selectedEndpoint();
        if (!endpoint) return;
        const globals = state.headerRows.filter((row) => row.global)
            .map((row) => ({ name: row.name, value: '', enabled: row.enabled, global: true }));
        const locals = state.headerRows.filter((row) => !row.global);
        state.headerRows = buildHeaderRows(endpoint, { headers: globals.concat(locals) });
        if (state.tab === 'headers') renderDetail();
    }

    function focusLastHeader() {
        const inputs = document.querySelectorAll('[data-hrow][data-hf="name"]');
        const last = inputs[inputs.length - 1];
        if (last) last.focus();
    }

    function setBodyVariant(variant) {
        const endpoint = selectedEndpoint();
        if (!endpoint) return;
        state.bodyVariant = variant;
        state.body = variant === 'annotated'
            ? (endpoint.bodyJsonAnnotated || endpoint.bodyJson)
            : endpoint.bodyJson;
        const editor = document.getElementById('bodyEditor');
        if (editor) editor.value = state.body;
        document.querySelectorAll('[data-action="bodyVariant"]').forEach((button) => {
            button.classList.toggle('active', button.dataset.variant === variant);
        });
        persistDraft();
    }

    function formatBody() {
        try {
            const cleaned = stripJsonComments(state.body || '');
            const parsed = JSON.parse(cleaned);
            state.body = JSON.stringify(parsed, null, 2);
            state.bodyVariant = 'plain';
            const editor = document.getElementById('bodyEditor');
            if (editor) editor.value = state.body;
            document.querySelectorAll('[data-action="bodyVariant"]').forEach((button) => {
                button.classList.toggle('active', button.dataset.variant === 'plain');
            });
            persistDraft();
            toast('JSON 已格式化', 'success');
        } catch (e) {
            toast('JSON 解析失败：' + e.message, 'error');
        }
    }

    function copyText(text) {
        if (!text) {
            toast('没有可复制的内容', 'info');
            return;
        }
        if (window.__sendToIde) {
            send({ type: 'copy', text: text });
        } else if (navigator.clipboard) {
            navigator.clipboard.writeText(text).catch(() => {});
        }
        toast('已复制到剪贴板', 'success');
    }

    function exportDocs(format, endpointIds) {
        toast('正在生成文档…', 'info');
        send({ type: 'export', payload: { format: format, endpointIds: endpointIds || [] } });
    }

    function addEnv() {
        let index = 1;
        while (state.settings.environments.some((e) => e.name === 'env' + index)) index += 1;
        const name = 'env' + index;
        state.settings.environments.push({ name: name, baseUrl: 'http://localhost:8080', headers: [] });
        state.settings.activeEnv = name;
        saveSettings();
        renderEnvSelect();
        renderSettings();
        syncUrlField();
        renderDetail();
    }

    function removeEnv(name) {
        if (state.settings.environments.length <= 1) {
            toast('至少保留一个环境', 'info');
            return;
        }
        state.settings.environments = state.settings.environments.filter((e) => e.name !== name);
        if (state.settings.activeEnv === name) {
            state.settings.activeEnv = state.settings.environments[0].name;
        }
        saveSettings();
        renderEnvSelect();
        renderSettings();
        state.urlCustom = false;
        renderDetail();
    }

    function setActiveEnv(name) {
        state.settings.activeEnv = name;
        saveSettings();
        renderEnvSelect();
        renderSettings();
        state.urlCustom = false;
        renderDetail();
    }

    function saveSettings() {
        window.clearTimeout(settingsTimer);
        setSaveState('正在保存…', 'saving');
        settingsTimer = window.setTimeout(() => {
            send({ type: 'settings:save', settings: state.settings });
        }, 420);
    }

    function setSaveState(text, tone) {
        const el = document.getElementById('settingsSaveState');
        if (!el) return;
        el.textContent = text;
        el.dataset.tone = tone || '';
    }

    function openDrawer() {
        renderSettings();
        const body = document.getElementById('drawerBody');
        if (body) body.scrollTop = 0;
        setSaveState('已自动保存到 ' + state.dataDir, 'ok');
        const drawer = document.getElementById('drawer');
        const scrim = document.getElementById('scrim');
        if (drawer) drawer.classList.add('open');
        if (scrim) scrim.classList.add('open');
    }

    function closeDrawer() {
        const drawer = document.getElementById('drawer');
        const scrim = document.getElementById('scrim');
        if (drawer) drawer.classList.remove('open');
        if (scrim) scrim.classList.remove('open');
    }

    /* ------------------------------------------------------------- settings */

    function renderSettings() {
        const body = document.getElementById('drawerBody');
        if (!body) return;
        const settings = state.settings;
        const env = currentEnv();
        const info = state.store || {};
        const dir = info.dir || state.dataDir;
        const dirPath = info.dirPath || state.dataDirPath;
        const ignored = info.ignored === true;

        let html = '';

        html += '<div class="settings-hero">' +
            '<div class="settings-hero-top">' +
            '<span class="set-icon accent">' + icon('folder', 18) + '</span>' +
            '<div class="settings-hero-text"><div class="settings-hero-title">项目数据保存在 <code>' + esc(dir) + '</code></div>' +
            '<div class="settings-hero-path" title="' + attr(dirPath || '项目根目录') + '">' + esc(dirPath || '项目根目录') + '</div></div>' +
            '</div>' +
            '<div class="settings-stats">' +
            statItem(info.endpointCount || 0, '接口') +
            statItem(info.draftCount || 0, '已存参数') +
            statItem(info.historyCount || 0, '请求记录') +
            '</div>' +
            '<div class="settings-hero-actions">' +
            '<button class="btn small ghost" data-action="openDataDir" title="在文件管理器中打开 .passionApi 目录">' + icon('folder') + ' 打开目录</button>' +
            '<button class="btn small ghost" data-action="copyPath" title="复制 .passionApi 的完整路径">' + icon('copy') + ' 复制路径</button>' +
            (ignored
                ? '<span class="ignore-state ok" title=".gitignore 已经忽略 .passionApi">' + icon('check', 12) + ' 已被 git 忽略</span>'
                : '<button class="btn small" data-action="gitignore" title="把整个 .passionApi 目录加入 .gitignore">' + icon('shield') + ' 加入 .gitignore</button>') +
            '</div>' +
            '</div>';

        html += setCard(
            'layers',
            '环境与 Base URL',
            '每个环境独立维护域名和全局请求头；接口地址会自动拼在 Base URL 后面。',
            null,
            String(settings.environments.length),
            '<div class="env-chips">' + settings.environments.map((item) =>
                '<button class="env-chip ' + (item.name === settings.activeEnv ? 'active' : '') + '" data-action="selectEnv" data-env="' + attr(item.name) + '" title="切换到 ' + attr(item.name) + ' 环境">' +
                '<span>' + esc(item.name) + '</span>' +
                (settings.environments.length > 1 ? '<span class="rm" data-action="removeEnv" data-env="' + attr(item.name) + '" title="删除这个环境">×</span>' : '') +
                '</button>'
            ).join('') + '<button class="env-add" data-action="addEnv" title="新增一个环境">' + icon('plus', 12) + ' 新环境</button></div>' +
            '<div class="two-col">' +
            fieldHtml('环境名称', '<input data-setting="envName" value="' + attr(env.name) + '" spellcheck="false" title="当前环境的显示名称"/>', '用于切换环境时识别') +
            fieldHtml('Base URL', '<input data-setting="baseUrl" value="' + attr(env.baseUrl) + '" placeholder="http://localhost:8080" spellcheck="false" title="接口基础地址，例如 http://localhost:8080"/>', '留空则只用接口路径') +
            '</div>'
        );

        html += setCard(
            'terminal',
            '全局请求头',
            '这里的 Header 会跟随当前环境附加到每个请求，修改后立即同步到所有接口。',
            null,
            String(env.headers.length),
            env.headers.map((header, index) =>
                '<div class="gh-row">' +
                '<label class="switch" title="是否发送这个全局请求头"><input type="checkbox" data-gh="' + index + '" data-ghf="enabled" ' + (header.enabled ? 'checked' : '') + '/><span></span></label>' +
                '<input data-gh="' + index + '" data-ghf="name" value="' + attr(header.name) + '" placeholder="Authorization" spellcheck="false" title="请求头名称"/>' +
                '<input data-gh="' + index + '" data-ghf="value" value="' + attr(header.value) + '" placeholder="Bearer {{token}}" spellcheck="false" title="请求头的值，支持 {{变量}}"/>' +
                '<button class="x-btn" data-action="removeGlobalHeader" data-i="' + index + '" title="删除这个全局请求头">' + icon('x') + '</button>' +
                '</div>'
            ).join('') +
            '<div class="hdr-toolbar"><button class="btn small ghost" data-action="addGlobalHeader" title="为当前环境添加一个全局请求头">' + icon('plus') + ' 添加请求头</button></div>'
        );

        html += setCard(
            'spark',
            '环境变量',
            '在 URL、Header、Body 里写 <code>{{变量名}}</code>，发送时会被替换成这里的值。',
            null,
            String((settings.variables || []).length),
            (settings.variables || []).map((variable, index) =>
                '<div class="var-row">' +
                '<input data-var="' + index + '" data-varf="name" value="' + attr(variable.name) + '" placeholder="token" spellcheck="false" title="变量名，不用写花括号"/>' +
                '<input data-var="' + index + '" data-varf="value" value="' + attr(variable.value) + '" placeholder="值" spellcheck="false" title="变量实际值"/>' +
                '<button class="x-btn" data-action="removeVariable" data-i="' + index + '" title="删除这个变量">' + icon('x') + '</button>' +
                '</div>'
            ).join('') +
            '<div class="hdr-toolbar"><button class="btn small ghost" data-action="addVariable" title="新增一个环境变量">' + icon('plus') + ' 添加变量</button></div>'
        );

        html += setCard(
            'bookmark',
            '常用参数',
            '参数页保存过的键值会出现在这里，可以修正取值或清理；切换接口后也能一键复用。',
            null,
            String((settings.savedParams || []).length),
            (settings.savedParams || []).map((param, index) =>
                '<div class="sp-row">' +
                '<input data-sp="' + index + '" data-spf="name" value="' + attr(param.name) + '" placeholder="参数名" spellcheck="false" title="常用参数名称"/>' +
                '<span class="sp-loc" title="参数位置">' + esc(param.location || 'query') + '</span>' +
                '<input data-sp="' + index + '" data-spf="value" value="' + attr(param.value) + '" placeholder="值" spellcheck="false" title="常用参数的默认值"/>' +
                '<button class="x-btn" data-action="removeSavedParam" data-i="' + index + '" title="从常用参数中删除">' + icon('x') + '</button>' +
                '</div>'
            ).join('')
        );

        html += setCard(
            'zap',
            '扫描与请求',
            '打开工具窗口时先展示本地缓存，再静默增量扫描，只把新接口补进 .passionApi。',
            null,
            null,
            switchRow('autoScan', '打开时增量扫描', '启动直接读缓存，后台只补充新接口', settings.autoScan) +
            switchRow('scanTests', '扫描测试源码', '包含 src/test 下的 Controller', settings.scanTests) +
            switchRow('includeComments', 'Body 默认带注释', 'JSON 示例默认展示字段说明', settings.includeComments) +
            switchRow('insecureTls', '忽略证书校验', '仅用于本地自签名 HTTPS', settings.insecureTls) +
            '<div class="two-col">' +
            fieldHtml('请求超时（毫秒）', '<input data-setting="timeoutMs" type="number" min="1000" max="300000" value="' + attr(settings.timeoutMs) + '" title="单次请求最长等待时间"/>', '1000 ~ 300000') +
            fieldHtml('导出目录', '<input data-setting="exportDir" value="' + attr(settings.exportDir) + '" spellcheck="false" title="相对项目根目录的文档输出目录"/>', '默认随 .passionApi 忽略') +
            '</div>'
        );

        html += setCard(
            'folder',
            '数据与版本库',
            '插件生成的所有文件都在同一个目录里，按项目独立保存，不会影响其他项目。',
            null,
            null,
            '<div class="data-files">' +
            filePill('apis.json', '接口缓存') +
            filePill('params.json', '接口参数') +
            filePill('settings.json', '项目设置') +
            filePill('history.json', '请求历史') +
            '</div>' +
            '<div class="data-actions">' +
            '<button class="btn small ghost" data-action="openDataDir" title="打开 .passionApi 数据目录">' + icon('folder') + ' 打开数据目录</button>' +
            '<button class="btn small ghost" data-action="gitignore" title="把 .passionApi 整个目录加入 .gitignore">' + icon('shield') + ' 加入 .gitignore</button>' +
            '</div>' +
            '<div class="set-note" title=".gitignore 写入后的效果"><code># >>> passionApi data >>></code><br/><code>/' + esc(dir) + '/</code></div>'
        );

        html += '<div class="set-card about-card">' +
            '<div class="set-card-head"><span class="set-icon accent">' + icon('spark', 16) + '</span>' +
            '<div class="set-card-title"><div class="set-title">关于 passionApi</div>' +
            '<div class="set-desc" style="margin-bottom:0;line-height:1.8">接口扫描 · 参数记忆 · 接口调试 · 文档导出<br/>' +
            '设置保存到 <code>' + esc(dir) + '/settings.json</code>，随项目走。<br/>' +
            '<span style="color:var(--muted-2)">版本 ' + esc(document.getElementById('versionText')?.textContent || '1.0.0') + '</span></div></div></div>' +
            '</div>';

        body.innerHTML = html;
    }

    function statItem(value, label) {
        return '<div class="settings-stat"><b>' + esc(value) + '</b><span>' + esc(label) + '</span></div>';
    }

    function setCard(iconName, title, desc, _ignored, badgeText, bodyHtml) {
        const count = (badgeText === null || badgeText === undefined || badgeText === '') ? '' : String(badgeText);
        return '<div class="set-card"><div class="set-card-head">' +
            '<span class="set-icon">' + icon(iconName, 16) + '</span>' +
            '<div class="set-card-title"><div class="set-title">' + title +
            (count ? '<span class="badge">' + esc(count) + '</span>' : '') + '</div>' +
            '<div class="set-desc">' + desc + '</div></div></div>' +
            '<div class="set-card-body">' + (bodyHtml || '') + '</div></div>';
    }

    function fieldHtml(label, control, hint) {
        return '<label class="field"><span>' + label + '</span>' + control +
            (hint ? '<em>' + esc(hint) + '</em>' : '') + '</label>';
    }

    function filePill(name, desc) {
        return '<span class="file-pill" title="' + attr(desc) + '"><code>' + esc(name) + '</code><i>' + esc(desc) + '</i></span>';
    }

    function switchRow(key, title, desc, checked) {
        return '<div class="set-row"><div><span class="label">' + title + '</span><span class="desc">' + desc + '</span></div>' +
            '<label class="switch" title="' + attr(title) + '"><input type="checkbox" data-setting="' + key + '" ' + (checked ? 'checked' : '') + '/><span></span></label></div>';
    }

    /* --------------------------------------------------------------- toasts */

    function toast(message, kind) {
        const stack = document.getElementById('toasts');
        if (!stack) return;
        const type = kind || 'info';
        const item = document.createElement('div');
        item.className = 'toast ' + type;
        item.style.transition = 'opacity .2s ease, transform .2s ease';
        item.innerHTML = '<span class="toast-ico">' + icon(type === 'error' ? 'x' : type === 'success' ? 'check' : 'spark') + '</span>' +
            '<div class="toast-text">' + esc(message) + '</div>';
        stack.appendChild(item);
        window.setTimeout(() => {
            item.style.opacity = '0';
            item.style.transform = 'translateY(6px)';
            window.setTimeout(() => item.remove(), 220);
        }, 3400);
    }

    /* -------------------------------------------------------------- bridge */

    function send(message) {
        if (window.__sendToIde) {
            try {
                window.__sendToIde(JSON.stringify(message));
            } catch (e) {
                console.error('PassionApi bridge failed', e);
            }
        } else {
            console.warn('PassionApi bridge is not attached', message);
        }
    }

    window.PassionApi = {
        onScanProgress: function (payload) {
            state.progress = { done: payload.done || 0, total: payload.total || 0 };
            renderCount();
        },
        onScanDone: function (payload) {
            state.scanning = false;
            state.scanSilent = false;
            state.progress = { done: 1, total: 1 };
            state.endpoints = Array.isArray(payload.endpoints) ? payload.endpoints : [];
            state.store = Object.assign({}, state.store, payload.store || {});
            state.gitignoreIgnored = state.store.ignored === true;
            state.newIds = Array.isArray(payload.newIds) ? payload.newIds : [];
            renderCount();
            renderTree();
            const pendingId = state.pendingSelectId;
            state.pendingSelectId = null;
            const pendingEndpoint = pendingId ? state.endpoints.find((e) => e.id === pendingId) : null;
            if (pendingEndpoint) {
                selectEndpoint(pendingEndpoint.id);
                toast('已定位到接口 ' + pendingEndpoint.path, 'success');
            } else {
                const current = selectedEndpoint();
                if (current) {
                    renderDetail();
                } else if (state.endpoints.length) {
                    selectEndpoint(state.endpoints[0].id);
                } else {
                    renderDetail();
                }
            }
            if (payload.firstRun && state.endpoints.length === 0) {
                toast('已创建 ' + state.dataDir + '，但没有发现可用接口', 'info');
            } else if (payload.firstRun) {
                toast('已创建 ' + state.dataDir + '，保存 ' + state.endpoints.length + ' 个接口', 'success');
            } else if (payload.added > 0) {
                toast('新增 ' + payload.added + ' 个接口，已写入 ' + state.dataDir, 'success');
            } else if (!payload.silent && !pendingEndpoint) {
                toast('接口已是最新，共 ' + state.endpoints.length + ' 个', 'info');
            }
        },
        onScanError: function (payload) {
            state.scanning = false;
            renderCount();
            renderTree();
            renderDetail();
            toast('扫描失败：' + (payload.message || '未知错误'), 'error');
        },
        onSelectEndpoint: function (payload) {
            const id = payload && payload.endpointId;
            if (!id) return;
            state.pendingSelectId = id;
            const existing = state.endpoints.find((e) => e.id === id);
            if (existing) {
                state.pendingSelectId = null;
                selectEndpoint(id);
                return;
            }
            if (!state.scanning) scan(true);
        },
        onSendResult: function (response) {
            state.sending = false;
            state.cancelling = false;
            state.response = response;
            if (state.selectedId) state.responses[state.selectedId] = response;
            const endpoint = selectedEndpoint();
            if (endpoint && !response.cancelled) {
                state.history.unshift({
                    endpointId: endpoint.id,
                    method: endpoint.httpMethod,
                    path: endpoint.path,
                    url: response.url || state.url,
                    status: response.status,
                    ok: response.ok,
                    time: response.durationMs,
                    at: Date.now()
                });
                state.history = state.history.slice(0, 40);
            }
            state.tab = 'response';
            state.resTab = 'body';
            renderDetail();
            renderHistory();
            if (response.cancelled) toast('请求已取消', 'info');
            else if (response.ok) toast('请求完成 · ' + response.status + ' ' + (response.statusText || ''), 'success');
            else if (response.error) toast('请求失败：' + response.error, 'error');
        },
        onExportDone: function (payload) {
            const files = payload.paths || [];
            if (!files.length) {
                toast('没有生成文件，请检查项目路径', 'error');
                return;
            }
            const names = files.map((file) => String(file).split(/[\\/]/).pop()).join('、');
            toast('文档已生成：' + names, 'success');
        },
        onSettingsSaved: function (payload) {
            state.settings = normalizeSettings(payload.settings || state.settings);
            if (payload.store) state.store = Object.assign({}, state.store, payload.store);
            state.gitignoreIgnored = state.store.ignored === true;
            state.settingsSavedAt = payload.savedAt || Date.now();
            renderEnvSelect();
            refreshHeaderRows();
            if (!state.urlCustom) syncUrlField();
            setSaveState('已保存 · ' + state.dataDir + '/settings.json', 'ok');
        },
        onToast: function (payload) {
            toast(payload.message || '', payload.kind || 'info');
        },
        onTheme: function (theme) {
            state.theme = theme === 'light' ? 'light' : 'dark';
            document.documentElement.dataset.theme = state.theme;
        },
        onGitignore: function (payload) {
            state.store.ignored = payload.ignored === true;
            state.gitignoreIgnored = state.store.ignored;
            toast(payload.message || (payload.ignored ? '.passionApi 已加入 .gitignore' : '未能写入 .gitignore'),
                payload.ignored ? 'success' : 'info');
            const drawer = document.getElementById('drawer');
            if (drawer && drawer.classList.contains('open')) renderSettings();
        }
    };

    function showFatalError(error) {
        const message = error && (error.stack || error.message) ? (error.stack || error.message) : String(error || '未知错误');
        let panel = document.getElementById('passionApiFatal');
        if (!panel) {
            panel = document.createElement('div');
            panel.id = 'passionApiFatal';
            panel.style.cssText = 'position:fixed;inset:0;z-index:9999;overflow:auto;padding:28px;background:#0b1118;color:#ffb4b4;font:12px/1.6 Consolas,monospace;white-space:pre-wrap;';
            document.body.appendChild(panel);
        }
        panel.textContent = 'passionApi 页面加载失败\n\n' + message + '\n\n请查看 Help → Show Log in Explorer 中的 idea.log，或重启 IDE 后重试。';
    }

    function safeBoot() {
        try {
            boot();
        } catch (error) {
            showFatalError(error);
        }
    }

    window.addEventListener('error', function (event) {
        if (event && event.error) showFatalError(event.error);
        else if (event && event.message) showFatalError(new Error(event.message + ' @ ' + (event.filename || '') + ':' + (event.lineno || 0)));
    });

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', safeBoot);
    } else {
        safeBoot();
    }
})();
