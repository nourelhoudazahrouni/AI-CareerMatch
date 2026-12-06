// =====================================================
// Espace étudiant (student.html)
// Sections : tableau de bord, profil + CV, recommandations, favoris,
// candidatures, parcours d'apprentissage, assistant.
// =====================================================

const state = {
    user: null,
    profile: null,
    recos: [],
    recoError: null,
    favorites: new Set(),
    applications: [],
    path: null,
    detected: []        // compétences détectées dans le CV : { label, selected }
};

const SECTIONS = [
    { id: "dashboard", label: "Dashboard", icon: "layout-dashboard", title: "Dashboard", subtitle: "Your matches, applications and next steps" },
    { id: "profile", label: "My profile & CV", icon: "user-round", title: "My profile & CV", subtitle: "Import your CV and validate your skills" },
    { id: "recommendations", label: "Recommendations", icon: "sparkles", title: "Recommendations", subtitle: "Internships ranked by compatibility, with explanations" },
    { id: "favorites", label: "Favorites", icon: "star", title: "Favorites", subtitle: "Offers you saved" },
    { id: "applications", label: "My applications", icon: "send", title: "My applications", subtitle: "History and status of your applications" },
    { id: "learning", label: "Learning path", icon: "route", title: "Learning path", subtitle: "Skill gap analysis and free resources" },
    { id: "assistant", label: "Career assistant", icon: "message-circle", title: "Career assistant", subtitle: "Ask questions about your orientation" }
];

/* ---------- Démarrage ---------- */

(async () => {
    state.user = await requireRole("STUDENT");
    if (!state.user) return;

    buildShell({ user: state.user, roleLabel: "Student space", sections: SECTIONS, onShow: renderSection });
    await Promise.all([loadProfile(), loadFavorites(), loadApplications()]);
    await loadRecommendations();
    renderSection(currentSection());
})();

function currentSection() {
    const id = location.hash.replace("#", "");
    return SECTIONS.some(s => s.id === id) ? id : "dashboard";
}

function renderSection(id) {
    if (id === "dashboard") renderDashboard();
    if (id === "recommendations") renderRecommendations();
    if (id === "favorites") renderFavorites();
    if (id === "applications") renderApplications();
    if (id === "learning") loadLearningPath();
    if (id === "assistant") startAssistant();
    refreshIcons();
}

/* ---------- Chargement des données ---------- */

async function loadProfile() {
    state.profile = await api("/api/profile");
    const form = document.getElementById("profileForm");
    form.firstname.value = state.profile.firstname;
    form.lastname.value = state.profile.lastname;
    form.skills.value = state.profile.skills;
    document.getElementById("profileEmail").value = state.profile.email;

    const link = document.getElementById("viewCvLink");
    link.hidden = !state.profile.hasCv;
    link.href = "/api/cv/" + state.profile.id;
    if (state.profile.hasCv) {
        document.getElementById("cvStatus").textContent =
            "CV imported on " + formatDate(state.profile.cvUploadedAt) + ". Import a new one to update your skills.";
    }
}

async function loadRecommendations() {
    try {
        state.recos = await api("/api/recommendations/me");
        state.recoError = null;
    } catch (error) {
        state.recos = [];
        state.recoError = error.status === 503
            ? "The AI service is not running. Start it (python ai-service\\main.py), then reload the page."
            : error.message;
    }
    fillSelect(document.getElementById("fCompany"), state.recos.map(r => r.company), "All companies");
    fillSelect(document.getElementById("fLocation"), state.recos.map(r => r.location), "All locations");
}

async function loadFavorites() {
    const list = await api("/api/favorites");
    state.favorites = new Set(list.map(i => i.id));
    state.favoriteOffers = list;
}

async function loadApplications() {
    state.applications = await api("/api/applications/me");
}

function applicationFor(internshipId) {
    return state.applications.find(a => a.internship.id === internshipId);
}

/* ---------- Carte de stage (recommandations, favoris, tableau de bord) ---------- */

function offerCard(item, rank, compact) {
    const level = scoreLevel(item.score || 0);
    const card = el("article", { class: "offer" });

    const main = el("div", {}, [
        el("div", { class: "offer-company" }, (rank ? "#" + rank + " · " : "") + item.company),
        el("h3", {}, item.title),
        el("div", { class: "offer-meta" }, [
            el("span", {}, [icon("map-pin"), item.location]),
            item.coverage !== undefined ? el("span", {}, [icon("list-checks"), Math.round(item.coverage) + "% of required skills"]) : null
        ])
    ]);

    if (item.matchedSkills || item.missingSkills) {
        main.append(el("div", { class: "chips" }, [
            ...(item.matchedSkills || []).map(s => el("span", { class: "chip have" }, s)),
            ...(item.missingSkills || []).map(s => el("span", { class: "chip missing" }, s))
        ]));
    } else {
        main.append(chips(splitSkills(item.requiredSkills)));
    }

    const side = el("div", { class: "offer-side " + level.css });
    if (item.score !== undefined) {
        side.append(el("div", { class: "score" }, [String(Math.round(item.score)), el("small", {}, "%")]),
            el("div", { class: "score-label" }, level.label));
    }

    card.append(main, side);
    if (item.score !== undefined) {
        const meter = el("div", { class: "meter " + level.css, "aria-hidden": "true" }, el("span"));
        meter.firstChild.style.width = Math.max(item.score, 0) + "%";
        card.append(meter);
    }
    if (compact) return card;

    // Actions : favori, candidature, explication
    const actions = el("div", { class: "offer-actions" });
    const fav = state.favorites.has(item.id);
    const favBtn = el("button", { type: "button", class: "btn btn-secondary btn-sm" + (fav ? " is-on" : ""), "aria-pressed": String(fav) },
        [icon("star"), fav ? "Saved" : "Save"]);
    favBtn.addEventListener("click", () => toggleFavorite(item.id));
    actions.append(favBtn);

    const application = applicationFor(item.id);
    if (application) {
        actions.append(statusBadge(application.status));
    } else {
        const applyBtn = el("button", { type: "button", class: "btn btn-primary btn-sm" }, [icon("send"), "Apply"]);
        applyBtn.addEventListener("click", () => openApply(item));
        actions.append(applyBtn);
    }

    if (item.explanation) {
        const explain = el("div", { class: "explain", hidden: "" }, [
            el("ul", {}, item.explanation.map(line => el("li", {}, [icon("info"), line])))
        ]);
        if (item.improvements && item.improvements.length) {
            explain.append(el("h4", {}, "How to improve this score"),
                el("div", { class: "boosts" }, item.improvements.map(b =>
                    el("span", { class: "boost" }, ["Add ", el("b", {}, b.skill), " → " + Math.round(b.newScore) + "%"]))));
        }
        const whyBtn = el("button", { type: "button", class: "btn btn-ghost btn-sm", "aria-expanded": "false" }, [icon("circle-help"), "Why this score?"]);
        whyBtn.addEventListener("click", () => {
            explain.hidden = !explain.hidden;
            whyBtn.setAttribute("aria-expanded", String(!explain.hidden));
        });
        actions.append(whyBtn);
        card.append(actions, explain);
    } else {
        card.append(actions);
    }
    return card;
}

async function toggleFavorite(id) {
    const saved = state.favorites.has(id);
    try {
        await api("/api/favorites/" + id, { method: saved ? "DELETE" : "POST" });
        if (saved) state.favorites.delete(id); else state.favorites.add(id);
        await loadFavorites();
        toast(saved ? "Removed from favorites" : "Added to favorites");
        renderSection(currentSection());
    } catch (error) {
        toast(error.message, "error");
    }
}

function openApply(item) {
    const message = el("textarea", { id: "applyMessage", rows: "5", maxlength: "1000",
        placeholder: "Why are you interested? (optional)" });
    const cancel = el("button", { type: "button", class: "btn btn-secondary" }, "Cancel");
    const send = el("button", { type: "button", class: "btn btn-primary" }, [icon("send"), "Send application"]);
    const dialog = openModal("Apply to " + item.title, item.company + " · " + item.location +
        (item.score !== undefined ? " · " + Math.round(item.score) + "% match" : ""),
        [el("label", { for: "applyMessage" }, "Motivation message"), message], [cancel, send]);

    cancel.addEventListener("click", dialog.close);
    send.addEventListener("click", async () => {
        setBusy(send, true, "Sending…");
        try {
            await api("/api/applications", { method: "POST",
                body: JSON.stringify({ internshipId: item.id, message: message.value.trim() }) });
            dialog.close();
            toast("Application sent to " + item.company);
            await loadApplications();
            renderSection(currentSection());
        } catch (error) {
            setBusy(send, false);
            toast(error.message, "error");
        }
    });
}

/* ---------- Tableau de bord ---------- */

function renderDashboard() {
    const strong = state.recos.filter(r => r.score >= 60).length;
    const accepted = state.applications.filter(a => a.status === "ACCEPTED").length;
    const kpi = (ico, color, value, label) => el("div", { class: "kpi" },
        [el("div", { class: "kpi-icon " + color }, icon(ico)), el("div", {}, [el("strong", {}, String(value)), el("span", {}, label)])]);

    document.getElementById("studentKpis").replaceChildren(
        kpi("sparkles", "", strong, "Strong matches (60%+)"),
        kpi("send", "blue", state.applications.length, "Applications sent"),
        kpi("circle-check", "green", accepted, "Accepted"),
        kpi("star", "amber", state.favorites.size, "Favorites")
    );

    const top = document.getElementById("dashTop");
    if (state.recoError) {
        top.replaceChildren(emptyState("plug-zap", "Recommendations unavailable", state.recoError));
    } else {
        const best = state.recos.filter(r => r.score > 0).slice(0, 3);
        top.replaceChildren(...(best.length ? best.map((r, i) => offerCard(r, i + 1, true))
            : [emptyState("search", "No match yet", "Add skills or import your CV in My profile.")]));
    }

    const apps = document.getElementById("dashApps");
    apps.replaceChildren(state.applications.length
        ? el("div", { class: "offer-list" }, state.applications.slice(0, 3).map(a =>
            el("div", { class: "card-head", style: "margin:0" }, [
                el("div", {}, [el("div", { class: "cell-main" }, a.internship.title), el("div", { class: "cell-sub" }, a.internship.company + " · " + timeAgo(a.createdAt))]),
                statusBadge(a.status)])))
        : emptyState("send", "No application yet", "Apply from the Recommendations page."));

    const learn = document.getElementById("dashLearn");
    const best = state.recos.find(r => r.improvements && r.improvements.length && r.score > 0);
    learn.replaceChildren(best
        ? el("p", {}, ["Adding ", el("b", {}, best.improvements[0].skill), " would take “" + best.title + "” from " +
            Math.round(best.score) + "% to " + Math.round(best.improvements[0].newScore) + "%."])
        : el("p", { class: "muted" }, "Open your learning path to see which skills to learn next."));
    refreshIcons();
}

/* ---------- Recommandations ---------- */

function renderRecommendations() {
    const list = document.getElementById("recoList");
    const status = document.getElementById("recoStatus");

    if (state.recoError) {
        status.textContent = "";
        list.replaceChildren(emptyState("plug-zap", "Recommendations unavailable", state.recoError));
        return;
    }

    const q = document.getElementById("fSearch").value.trim().toLowerCase();
    const company = document.getElementById("fCompany").value;
    const where = document.getElementById("fLocation").value;
    const min = Number(document.getElementById("fScore").value);

    const filtered = state.recos.filter(r =>
        (!company || r.company === company) && (!where || r.location === where) && r.score >= min &&
        (!q || (r.title + " " + r.company + " " + r.requiredSkills).toLowerCase().includes(q)));

    const matching = state.recos.filter(r => r.score > 0).length;
    status.textContent = matching + " of " + state.recos.length + " offers match your skills · showing " + filtered.length;

    list.replaceChildren(...(filtered.length
        ? filtered.map(r => offerCard(r, state.recos.indexOf(r) + 1))
        : [emptyState("filter-x", "No offer matches these filters", "Lower the minimum score or clear the search.")]));
    refreshIcons();
}

["fSearch", "fCompany", "fLocation", "fScore"].forEach(id =>
    document.getElementById(id).addEventListener("input", renderRecommendations));

/* ---------- Favoris ---------- */

function renderFavorites() {
    const list = document.getElementById("favList");
    const offers = (state.favoriteOffers || []).map(f => state.recos.find(r => r.id === f.id) || f);
    list.replaceChildren(...(offers.length
        ? offers.map(o => offerCard(o, null))
        : [emptyState("star", "No favorites yet", "Click Save on an offer to keep it here.")]));
    refreshIcons();
}

/* ---------- Candidatures ---------- */

function renderApplications() {
    const box = document.getElementById("appsTable");
    if (!state.applications.length) {
        box.replaceChildren(el("div", { class: "card" }, emptyState("send", "No application yet", "Apply to an offer from the Recommendations page.")));
        refreshIcons();
        return;
    }

    const rows = state.applications.map(a => {
        const actions = el("div", { class: "cell-actions" });
        if (a.status === "PENDING") {
            const withdraw = el("button", { type: "button", class: "btn btn-ghost btn-sm" }, [icon("undo-2"), "Withdraw"]);
            withdraw.addEventListener("click", async () => {
                if (!await confirmDialog("Withdraw this application?", a.internship.title + " — " + a.internship.company, "Withdraw")) return;
                try {
                    await api("/api/applications/" + a.id, { method: "DELETE" });
                    toast("Application withdrawn");
                    await loadApplications();
                    renderApplications();
                } catch (error) {
                    toast(error.message, "error");
                }
            });
            actions.append(withdraw);
        }
        return el("tr", {}, [
            el("td", {}, [el("div", { class: "cell-main" }, a.internship.title), el("div", { class: "cell-sub" }, a.internship.company + " · " + a.internship.location)]),
            el("td", {}, formatDate(a.createdAt)),
            el("td", {}, a.score === null || a.score === undefined ? "—" : Math.round(a.score) + "%"),
            el("td", {}, statusBadge(a.status)),
            el("td", {}, timeAgo(a.updatedAt)),
            el("td", {}, actions)
        ]);
    });

    box.replaceChildren(el("div", { class: "table-wrap" }, el("table", {}, [
        el("thead", {}, el("tr", {}, ["Offer", "Applied on", "Score", "Status", "Last update", ""].map(h => el("th", {}, h)))),
        el("tbody", {}, rows)
    ])));
    refreshIcons();
}

/* ---------- Parcours d'apprentissage ---------- */

async function loadLearningPath() {
    const list = document.getElementById("learnPath");
    list.replaceChildren(el("div", { class: "skeleton" }));
    try {
        const data = await api("/api/recommendations/me/learning-path");
        if (!data.path.length) {
            list.replaceChildren(emptyState("trophy", "Nothing to learn for the current offers", "You already have every required skill."));
        } else {
            list.replaceChildren(...data.path.map(step => el("li", { class: "path-step" }, [
                el("span", { class: "path-num" }, String(step.step)),
                el("div", { class: "card path-body" }, [
                    el("h3", {}, step.skill),
                    el("p", { class: "muted" }, step.reason),
                    step.examples && step.examples.length ? el("p", { class: "hint" }, "For example: " + step.examples.join(", ")) : null,
                    el("div", { class: "resources" }, step.resources.map(r =>
                        el("a", { class: "resource", href: r.url, target: "_blank", rel: "noopener noreferrer" },
                            [icon(r.type === "Video" ? "play-circle" : r.type === "Free course" ? "graduation-cap" : "book-open"),
                             r.title, el("span", { class: "badge neutral" }, r.type)])))
                ])
            ])));
        }
    } catch (error) {
        list.replaceChildren(emptyState("plug-zap", "Learning path unavailable", error.message));
    }
    refreshIcons();
}

/* ---------- Assistant ---------- */

let assistantStarted = false;

function startAssistant() {
    if (assistantStarted) return;
    assistantStarted = true;
    addMessage("bot", "Hello " + state.user.name.split(" ")[0] + "! I know your profile and the current offers. " +
        "Ask me which internships fit you, which skills to learn, or how to improve your score.");
    showSuggestions(["Which internships fit me best?", "Which skills should I learn?", "How can I improve my score?", "How do I prepare for an interview?"]);
}

function addMessage(who, text) {
    const log = document.getElementById("chatLog");
    const msg = el("div", { class: "msg " + who }, text);
    log.append(msg);
    log.scrollTop = log.scrollHeight;
    return msg;
}

function showSuggestions(list) {
    const box = document.getElementById("chatSuggestions");
    box.replaceChildren(...list.map(s => {
        const b = el("button", { type: "button" }, s);
        b.addEventListener("click", () => ask(s));
        return b;
    }));
}

async function ask(question) {
    if (!question.trim()) return;
    addMessage("me", question);
    const typing = addMessage("bot typing", "Thinking…");
    try {
        const answer = await api("/api/assistant", { method: "POST", body: JSON.stringify({ message: question }) });
        typing.remove();
        addMessage("bot", answer.reply);
        showSuggestions(answer.suggestions || []);
    } catch (error) {
        typing.remove();
        addMessage("bot", error.status === 503 ? "I can't answer right now: the AI service is not running." : error.message);
    }
}

document.getElementById("chatForm").addEventListener("submit", event => {
    event.preventDefault();
    const input = document.getElementById("chatInput");
    ask(input.value);
    input.value = "";
});

/* ---------- Profil ---------- */

document.getElementById("profileForm").addEventListener("submit", async event => {
    event.preventDefault();
    const form = event.target;
    const button = document.getElementById("saveProfileBtn");
    clearFormErrors(form);
    setBusy(button, true, "Saving…");
    try {
        await saveProfile(formData(form));
        toast("Profile saved — recommendations updated");
    } catch (error) {
        showFormErrors(form, error);
    } finally {
        setBusy(button, false);
    }
});

async function saveProfile(data) {
    state.profile = await api("/api/profile", { method: "PUT", body: JSON.stringify(data) });
    document.getElementById("skills").value = state.profile.skills;
    await loadRecommendations();
    state.path = null;
}

/* ---------- Import du CV ---------- */

const cvInput = document.getElementById("cvInput");
const dropzone = document.getElementById("dropzone");

cvInput.addEventListener("change", () => { if (cvInput.files[0]) uploadCv(cvInput.files[0]); });
["dragover", "dragenter"].forEach(t => dropzone.addEventListener(t, e => { e.preventDefault(); dropzone.classList.add("is-over"); }));
["dragleave", "drop"].forEach(t => dropzone.addEventListener(t, () => dropzone.classList.remove("is-over")));
dropzone.addEventListener("drop", e => {
    e.preventDefault();
    if (e.dataTransfer.files[0]) uploadCv(e.dataTransfer.files[0]);
});

async function uploadCv(file) {
    // Vérification côté navigateur (le serveur vérifie aussi)
    if (!file.name.toLowerCase().endsWith(".pdf")) {
        toast("Only PDF files are accepted", "error");
        return;
    }
    if (file.size > 5 * 1024 * 1024) {
        toast("The PDF must be 5 MB or less", "error");
        return;
    }

    const progress = document.getElementById("cvProgress");
    progress.hidden = false;
    document.getElementById("cvResult").hidden = true;

    const body = new FormData();
    body.append("file", file);
    try {
        const result = await api("/api/profile/cv", { method: "POST", body });
        const current = splitSkills(state.profile.skills).map(s => s.toLowerCase());
        state.detected = result.skills.map(s => ({ label: s, selected: true, known: current.includes(s.toLowerCase()) }));
        document.getElementById("cvSummary").textContent = result.skills.length + " skills found in " + result.pages +
            " page(s). Click a skill to keep or remove it, then add them to your profile.";
        renderDetected();
        document.getElementById("cvResult").hidden = false;
        toast("CV analyzed: " + result.skills.length + " skills detected");
        await loadProfile();
    } catch (error) {
        toast(error.status === 503 ? "CV saved, but the AI service is not running to analyze it." : error.message, "error");
        await loadProfile();
    } finally {
        progress.hidden = true;
        cvInput.value = "";
    }
}

function renderDetected() {
    const box = document.getElementById("cvSkills");
    box.replaceChildren(...state.detected.map(d => {
        const chip = el("button", { type: "button", class: "chip chip-toggle", "aria-pressed": String(d.selected),
            title: d.known ? "Already in your profile" : "" }, [icon(d.selected ? "check" : "x"), d.label + (d.known ? " ✓" : "")]);
        chip.addEventListener("click", () => { d.selected = !d.selected; renderDetected(); });
        return chip;
    }));
    refreshIcons();
}

document.getElementById("addSkillBtn").addEventListener("click", () => {
    const input = document.getElementById("extraSkill");
    const value = input.value.trim();
    if (value && !state.detected.some(d => d.label.toLowerCase() === value.toLowerCase())) {
        state.detected.push({ label: value, selected: true, known: false });
        renderDetected();
    }
    input.value = "";
});

async function applyDetected(replace) {
    const selected = state.detected.filter(d => d.selected).map(d => d.label);
    if (!selected.length) {
        toast("Select at least one skill", "error");
        return;
    }
    const base = replace ? [] : splitSkills(state.profile.skills);
    const merged = [...base];
    selected.forEach(s => { if (!merged.some(m => m.toLowerCase() === s.toLowerCase())) merged.push(s); });

    try {
        await saveProfile({ firstname: state.profile.firstname, lastname: state.profile.lastname, skills: merged.join(", ") });
        document.getElementById("cvResult").hidden = true;
        toast("Skills saved — recommendations updated");
    } catch (error) {
        toast(error.message, "error");
    }
}

document.getElementById("mergeSkillsBtn").addEventListener("click", () => applyDetected(false));
document.getElementById("replaceSkillsBtn").addEventListener("click", async () => {
    if (await confirmDialog("Replace all your skills?", "Your current skills will be replaced by the selected CV skills.", "Replace", false)) {
        applyDetected(true);
    }
});
