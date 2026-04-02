const API = 'http://localhost:8081/api';

// ── Session helpers ──────────────────────────────────────────────────────────
function getToken() { return localStorage.getItem('sessionId'); }
function setToken(id) { localStorage.setItem('sessionId', id); }
function clearToken() { localStorage.removeItem('sessionId'); localStorage.removeItem('userInfo'); }

function authHeaders(extra = {}) {
    const h = { 'Content-Type': 'application/json', ...extra };
    const t = getToken();
    if (t) h['X-Session-Token'] = t;
    return h;
}

async function apiFetch(path, options = {}) {
    const token = getToken();
    const headers = { ...(options.headers || {}) };
    if (token) headers['X-Session-Token'] = token;
    if (options.body && !headers['Content-Type']) headers['Content-Type'] = 'application/json';
    return fetch(`${API}${path}`, { ...options, headers });
}

// ── Auth ─────────────────────────────────────────────────────────────────────
async function checkAuth() {
    const res = await apiFetch('/auth/me');
    if (!res.ok) { window.location.href = 'index.html'; return null; }
    const user = await res.json();
    localStorage.setItem('userInfo', JSON.stringify(user));
    return user;
}

async function logout() {
    await apiFetch('/auth/logout', { method: 'POST' });
    clearToken();
    window.location.href = 'index.html';
}

// ── Formatting ────────────────────────────────────────────────────────────────
function formatCurrency(amount) {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(amount);
}

function formatDate(dateStr) {
    if (!dateStr) return '—';
    return new Date(dateStr + 'T00:00:00').toLocaleDateString('en-IN', { year: 'numeric', month: 'short', day: 'numeric' });
}

function setUserInfo(user) {
    const nameEl = document.getElementById('userName');
    const emailEl = document.getElementById('userEmail');
    if (nameEl) nameEl.textContent = user.name;
    if (emailEl) emailEl.textContent = user.email;
}

function showAlert(id, msg, type = 'error') {
    const el = document.getElementById(id);
    if (!el) return;
    el.textContent = msg;
    el.className = `alert alert-${type} show`;
    setTimeout(() => el.className = 'alert', 4000);
}

// ── Constants ─────────────────────────────────────────────────────────────────
const CATEGORIES = ['Food & Dining', 'Transportation', 'Housing', 'Healthcare', 'Entertainment', 'Shopping', 'Education', 'Utilities', 'Travel', 'Other'];
