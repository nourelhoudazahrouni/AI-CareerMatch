// =====================================================
// common.js — fonctions partagées par toutes les pages
//  1. Appels API          4. Mise en page (sidebar, topbar, notifications)
//  2. Connexion / rôles   5. Messages (toasts, confirmation, modale)
//  3. Thème clair/sombre  6. Petits utilitaires d'affichage
// =====================================================

/* ---------- 1. Appels API ---------- */

// Appel JSON : renvoie la réponse, ou lève { status, message, fields }
async function api(url, options = {}) {
    const isForm = options.body instanceof FormData;
    let response;
    try {
        response = await fetch(url, {
            ...options,
            headers: isForm ? {} : { "Content-Type": "application/json", ...(options.headers || {}) }
        });
    } catch (error) {
        throw { status: 0, message: "The server is not reachable. Check that Spring Boot is running." };
    }

    if (response.status === 204) return null;

    const body = await response.json().catch(() => null);

    if (!response.ok) {
        // Session expirée ou compte désactivé : retour à la connexion
        if (response.status === 401 && !url.startsWith("/api/auth")) {
            location.href = "login.html";
        }
        throw {
            status: response.status,
            message: (body && body.message) || "Request failed (" + response.status + ")",
            fields: (body && body.fields) || {}
        };
    }
    return body;
}

/* ---------- 2. Connexion et rôles ---------- */

async function getCurrentUser() {
    try {
        return await api("/api/auth/me");
    } catch (error) {
        return null;
    }
}

function homeFor(user) {
    if (!user) return "login.html";
    return { ADMIN: "admin.html", RECRUITER: "recruiter.html", STUDENT: "student.html" }[user.role] || "login.html";
}

// Protège une page : renvoie l'utilisateur, ou redirige
async function requireRole(role) {
    const user = await getCurrentUser();
    if (!user) {
        location.replace("login.html");
        return null;
    }
    if (role && user.role !== role) {
        location.replace(homeFor(user));
        return null;
    }
    return user;
}

async function logout() {
    await api("/api/auth/logout", { method: "POST" }).catch(() => {});
    location.href = "login.html";
}

/* ---------- 3. Thème clair / sombre ---------- */

function initTheme() {
    let theme = null;
    try {
        theme = localStorage.getItem("cm-theme");
    } catch (error) { /* stockage indisponible */ }
    if (!theme && window.matchMedia && matchMedia("(prefers-color-scheme: dark)").matches) {
        theme = "dark";
    }
    document.documentElement.dataset.theme = theme === "dark" ? "dark" : "light";
}

function toggleTheme() {
    const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
    document.documentElement.dataset.theme = next;
    try {
        localStorage.setItem("cm-theme", next);
    } catch (error) { /* stockage indisponible */ }
    document.querySelectorAll("[data-theme-icon]").forEach(setThemeIcon);
    document.dispatchEvent(new Event("themechange"));
}

function setThemeIcon(button) {
    const dark = document.documentElement.dataset.theme === "dark";
    button.replaceChildren(icon(dark ? "sun" : "moon"));
    if (button.dataset.themeLabel !== undefined) {
        button.append(dark ? " Light mode" : " Dark mode");
    }
    button.setAttribute("aria-label", dark ? "Switch to light mode" : "Switch to dark mode");
    refreshIcons();
}

function themeButton(withLabel) {
    const b = el("button", { type: "button", class: withLabel ? "side-link" : "btn btn-ghost btn-icon" });
    b.dataset.themeIcon = "";
    if (withLabel) b.dataset.themeLabel = "";
    b.addEventListener("click", toggleTheme);
    setThemeIcon(b);
    return b;
}

initTheme();

/* ---------- 4. Mise en page de l'application ---------- */

/**
 * Construit la sidebar et la barre du haut d'un espace, et gère la navigation
 * par sections (#dashboard, #profile...).
 * config : { user, roleLabel, sections: [{ id, label, icon, title, subtitle }], onShow(id) }
 */
function buildShell(config) {
    const app = document.querySelector(".app");
    const sidebar = document.getElementById("sidebar");
    const topbar = document.getElementById("topbar");

    // Sidebar
    const nav = el("nav", { class: "side-nav", "aria-label": "Main" });
    config.sections.forEach(s => {
        const link = el("a", { class: "side-link", href: "#" + s.id, "data-section": s.id }, [icon(s.icon), s.label]);
        if (s.badgeId) link.append(el("span", { class: "side-badge", id: s.badgeId, hidden: "" }));
        nav.append(link);
    });

    const logoutBtn = el("button", { type: "button", class: "side-link" }, [icon("log-out"), "Log out"]);
    logoutBtn.addEventListener("click", logout);

    sidebar.replaceChildren(
        logo(),
        el("p", { class: "side-role" }, config.roleLabel),
        nav,
        el("div", { class: "side-bottom" }, [themeButton(true), logoutBtn])
    );

    // Barre du haut
    const menuBtn = el("button", { type: "button", class: "btn btn-ghost btn-icon menu-toggle", "aria-label": "Open menu" }, icon("menu"));
    menuBtn.addEventListener("click", () => app.classList.toggle("menu-open"));

    const title = el("h1", { id: "pageTitle" });
    const subtitle = el("p", { class: "topbar-sub", id: "pageSubtitle" });

    const initials = config.user.name.split(" ").map(w => w[0]).join("").slice(0, 2).toUpperCase();
    const chip = el("div", { class: "user-chip" }, [el("span", { class: "avatar" }, initials), el("span", {}, config.user.name)]);

    topbar.replaceChildren(menuBtn, el("div", {}, [title, subtitle]),
        el("div", { class: "topbar-actions" }, [notificationBell(), chip]));

    // Navigation entre sections
    function show() {
        const id = location.hash.replace("#", "");
        const section = config.sections.find(s => s.id === id) || config.sections[0];

        document.querySelectorAll(".view").forEach(v => { v.hidden = v.id !== "view-" + section.id; });
        nav.querySelectorAll(".side-link").forEach(a => {
            if (a.dataset.section === section.id) a.setAttribute("aria-current", "page");
            else a.removeAttribute("aria-current");
        });
        title.textContent = section.title || section.label;
        subtitle.textContent = section.subtitle || "";
        document.title = section.label + " — AI CareerMatch";
        app.classList.remove("menu-open");
        window.scrollTo(0, 0);
        if (config.onShow) config.onShow(section.id);
    }

    window.addEventListener("hashchange", show);
    refreshIcons();
    show();
}

function logo() {
    return el("a", { class: "logo", href: "index.html" },
        [el("span", { class: "logo-mark" }, icon("sparkles")), "AI ", el("span", {}, "CareerMatch")]);
}

// Cloche de notifications avec compteur et panneau déroulant
function notificationBell() {
    const wrap = el("div", { class: "bell" });
    const button = el("button", { type: "button", class: "btn btn-ghost btn-icon", "aria-label": "Notifications", "aria-expanded": "false" }, icon("bell"));
    const count = el("span", { class: "bell-count", hidden: "" });
    const panel = el("div", { class: "notif-panel", hidden: "" });
    wrap.append(button, count, panel);

    async function load() {
        try {
            const items = await api("/api/notifications");
            const unread = items.filter(n => !n.seen).length;
            count.textContent = unread;
            count.hidden = unread === 0;
            button.setAttribute("aria-label", unread + " unread notifications");
            renderNotifications(panel, items);
        } catch (error) { /* silencieux : la cloche reste vide */ }
    }

    button.addEventListener("click", async event => {
        event.stopPropagation();
        const open = panel.hidden;
        panel.hidden = !open;
        button.setAttribute("aria-expanded", String(open));
        if (open && !count.hidden) {
            await api("/api/notifications/read-all", { method: "PUT" }).catch(() => {});
            count.hidden = true;
        }
    });
    document.addEventListener("click", e => { if (!wrap.contains(e.target)) panel.hidden = true; });

    load();
    setInterval(load, 30000);
    window.reloadNotifications = load;
    return wrap;
}

function renderNotifications(container, items) {
    const list = el("ul", { class: "notif-list" });
    items.forEach(n => {
        list.append(el("li", { class: "notif-item" + (n.seen ? "" : " unread") }, [
            icon(n.seen ? "bell" : "bell-dot"),
            el("div", {}, [n.message, el("span", { class: "notif-time" }, timeAgo(n.createdAt))])
        ]));
    });
    container.replaceChildren(el("div", { class: "notif-head" }, "Notifications"),
        items.length ? list : emptyState("bell-off", "No notifications yet", ""));
    refreshIcons();
}

/* ---------- 5. Messages ---------- */

function toast(message, type = "success") {
    let box = document.getElementById("toasts");
    if (!box) {
        box = el("div", { id: "toasts", class: "toasts", role: "status", "aria-live": "polite" });
        document.body.append(box);
    }
    const names = { success: "circle-check", error: "circle-alert", info: "info" };
    const item = el("div", { class: "toast " + type }, [icon(names[type] || "info"), el("span", {}, message)]);
    box.append(item);
    refreshIcons();
    setTimeout(() => item.remove(), 3800);
}

// Fenêtre modale ; renvoie un objet { close } — content : éléments DOM
function openModal(title, lead, content, actions) {
    const backdrop = el("div", { class: "modal-backdrop" });
    const modal = el("div", { class: "modal", role: "dialog", "aria-modal": "true", "aria-label": title });
    modal.append(el("h3", {}, title));
    if (lead) modal.append(el("p", { class: "lead" }, lead));
    if (content) modal.append(...[].concat(content));
    if (actions) modal.append(el("div", { class: "modal-actions" }, actions));
    backdrop.append(modal);
    document.body.append(backdrop);
    refreshIcons();

    const previous = document.activeElement;
    const close = () => {
        backdrop.remove();
        document.removeEventListener("keydown", onKey);
        if (previous) previous.focus();
    };
    const onKey = e => { if (e.key === "Escape") close(); };
    document.addEventListener("keydown", onKey);
    backdrop.addEventListener("click", e => { if (e.target === backdrop) close(); });

    const first = modal.querySelector("input, textarea, select, button.btn-primary, button.btn-danger");
    if (first) first.focus();
    return { close, modal };
}

// Confirmation (remplace window.confirm) ; renvoie une promesse true/false
function confirmDialog(title, message, okLabel = "Confirm", danger = true) {
    return new Promise(resolve => {
        const cancel = el("button", { type: "button", class: "btn btn-secondary" }, "Cancel");
        const ok = el("button", { type: "button", class: "btn " + (danger ? "btn-danger" : "btn-primary") }, okLabel);
        const dialog = openModal(title, message, null, [cancel, ok]);
        cancel.addEventListener("click", () => { dialog.close(); resolve(false); });
        ok.addEventListener("click", () => { dialog.close(); resolve(true); });
    });
}

// Affiche les erreurs renvoyées par l'API sous chaque champ
function showFormErrors(form, error) {
    form.querySelectorAll(".field-error").forEach(p => { p.textContent = ""; });
    form.querySelectorAll("[aria-invalid]").forEach(i => i.removeAttribute("aria-invalid"));
    const box = form.querySelector(".form-error");
    const fields = (error && error.fields) || {};

    let first = null;
    Object.entries(fields).forEach(([name, message]) => {
        const slot = form.querySelector('.field-error[data-for="' + name + '"]');
        const input = form.querySelector('[name="' + name + '"]');
        if (slot) slot.textContent = message;
        if (input) {
            input.setAttribute("aria-invalid", "true");
            first = first || input;
        }
    });
    if (box) box.textContent = Object.keys(fields).length || !error ? "" : error.message;
    if (first) first.focus();
}

function clearFormErrors(form) {
    showFormErrors(form, null);
}

/* ---------- 6. Utilitaires d'affichage ---------- */

// Crée un élément : el("a", { href: "#" }, ["texte", autreElement])
function el(tag, attrs = {}, children = []) {
    const node = document.createElement(tag);
    Object.entries(attrs).forEach(([k, v]) => {
        if (v === null || v === undefined || v === false) return;
        if (k === "class") node.className = v;
        else node.setAttribute(k, v === true ? "" : v);
    });
    [].concat(children).forEach(c => {
        if (c === null || c === undefined || c === false) return;
        node.append(c instanceof Node ? c : document.createTextNode(String(c)));
    });
    return node;
}

// Icône Lucide (remplacée par un SVG lors de refreshIcons)
function icon(name) {
    return el("i", { "data-lucide": name, class: "icon", "aria-hidden": "true" });
}

function refreshIcons() {
    if (window.lucide) window.lucide.createIcons();
}

function splitSkills(text) {
    return (text || "").split(/[,;|\n]+/).map(s => s.trim()).filter(Boolean);
}

function chips(skills, className = "") {
    return el("div", { class: "chips" }, [].concat(skills || []).map(s => el("span", { class: "chip " + className }, s)));
}

function scoreLevel(score) {
    if (score >= 60) return { css: "level-high", label: "Strong match" };
    if (score >= 30) return { css: "level-mid", label: "Partial match" };
    if (score > 0) return { css: "level-low", label: "Weak match" };
    return { css: "level-low", label: "No shared skills" };
}

function statusBadge(status) {
    const map = {
        PENDING: ["pending", "clock", "Pending"],
        ACCEPTED: ["accepted", "circle-check", "Accepted"],
        REJECTED: ["rejected", "circle-x", "Declined"]
    };
    const [css, ico, label] = map[status] || ["neutral", "circle", status];
    return el("span", { class: "badge " + css }, [icon(ico), label]);
}

function emptyState(ico, title, text) {
    return el("div", { class: "empty" }, [icon(ico), el("strong", {}, title), text || ""]);
}

function formatDate(iso) {
    if (!iso) return "—";
    const d = new Date(iso);
    return isNaN(d) ? "—" : d.toLocaleDateString(undefined, { day: "numeric", month: "short", year: "numeric" });
}

function timeAgo(iso) {
    if (!iso) return "";
    const seconds = Math.round((Date.now() - new Date(iso)) / 1000);
    if (seconds < 60) return "just now";
    if (seconds < 3600) return Math.floor(seconds / 60) + " min ago";
    if (seconds < 86400) return Math.floor(seconds / 3600) + " h ago";
    return formatDate(iso);
}

function setBusy(button, busy, label) {
    if (busy) {
        button.dataset.label = button.innerHTML;
        button.disabled = true;
        button.textContent = label || "Please wait…";
    } else {
        button.disabled = false;
        if (button.dataset.label) button.innerHTML = button.dataset.label;
    }
}

// Remplit une liste déroulante avec des valeurs distinctes
function fillSelect(select, values, allLabel) {
    const current = select.value;
    const unique = [...new Set(values.filter(Boolean))].sort((a, b) => a.localeCompare(b));
    select.replaceChildren(new Option(allLabel, ""), ...unique.map(v => new Option(v, v)));
    select.value = unique.includes(current) ? current : "";
}

// Lit un formulaire en objet { name: valeur }
function formData(form) {
    const data = {};
    form.querySelectorAll("[name]").forEach(input => {
        data[input.name] = input.type === "password" ? input.value : input.value.trim();
    });
    return data;
}
