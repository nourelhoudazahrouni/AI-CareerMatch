// =====================================================
// Espace recruteur (recruiter.html)
// Sections : tableau de bord, profil entreprise, offres, candidatures.
// =====================================================

const rstate = { user: null, offers: [], applications: [], stats: null };

const RSECTIONS = [
    { id: "dashboard", label: "Dashboard", icon: "layout-dashboard", title: "Recruiter dashboard", subtitle: "Your offers and applications at a glance" },
    { id: "company", label: "Company profile", icon: "building-2", title: "Company profile", subtitle: "How students see your company" },
    { id: "offers", label: "My offers", icon: "briefcase", title: "My internship offers" },
    { id: "applications", label: "Applications", icon: "users", title: "Applications received", subtitle: "Candidates ranked by AI compatibility" }
];

(async () => {
    rstate.user = await requireRole("RECRUITER");
    if (!rstate.user) return;

    buildShell({ user: rstate.user, roleLabel: "Recruiter space", sections: RSECTIONS, onShow: showSection });
})();

function showSection(id) {
    if (id === "dashboard") loadDashboard();
    if (id === "company") loadCompany();
    if (id === "offers") loadOffers();
    if (id === "applications") loadApplications();
}

/* ---------- Tableau de bord ---------- */

async function loadDashboard() {
    try {
        const [stats, apps] = await Promise.all([api("/api/recruiter/stats"), api("/api/recruiter/applications")]);
        rstate.stats = stats;
        const kpi = (ico, color, value, label) => el("div", { class: "kpi" },
            [el("div", { class: "kpi-icon " + color }, icon(ico)), el("div", {}, [el("strong", {}, String(value)), el("span", {}, label)])]);

        document.getElementById("recKpis").replaceChildren(
            kpi("briefcase", "", stats.offers, "Active offers"),
            kpi("users", "blue", stats.applications, "Applications"),
            kpi("clock", "amber", stats.pending, "To review"),
            kpi("circle-check", "green", stats.accepted, "Accepted"),
            kpi("gauge", "", stats.averageScore + "%", "Average match")
        );

        window.redrawCharts = () => drawChart("chartPerOffer", "horizontalBar", rstate.stats.applicationsPerOffer, { label: "Applications" });
        window.redrawCharts();

        const best = apps.filter(a => a.status === "PENDING").slice(0, 4);
        document.getElementById("recTop").replaceChildren(best.length
            ? el("div", { class: "offer-list" }, best.map(a => el("div", { class: "card-head", style: "margin:0" }, [
                el("div", {}, [el("div", { class: "cell-main" }, a.student.firstname + " " + a.student.lastname),
                    el("div", { class: "cell-sub" }, a.internship.title)]),
                el("span", { class: "badge " + (a.score >= 60 ? "accepted" : a.score >= 30 ? "pending" : "neutral") },
                    a.score === null || a.score === undefined ? "—" : Math.round(a.score) + "% match")])))
            : emptyState("inbox", "No pending application", "New applications will appear here."));
        refreshIcons();
    } catch (error) {
        toast(error.message, "error");
    }
}

/* ---------- Profil entreprise ---------- */

const companyForm = document.getElementById("companyForm");

async function loadCompany() {
    const c = await api("/api/recruiter/company");
    companyForm.name.value = c.name || "";
    companyForm.sector.value = c.sector || "";
    companyForm.location.value = c.location || "";
    companyForm.website.value = c.website || "";
    companyForm.description.value = c.description || "";
}

companyForm.addEventListener("submit", async event => {
    event.preventDefault();
    const button = document.getElementById("saveCompanyBtn");
    clearFormErrors(companyForm);
    setBusy(button, true, "Saving…");
    try {
        await api("/api/recruiter/company", { method: "PUT", body: JSON.stringify(formData(companyForm)) });
        toast("Company profile saved");
    } catch (error) {
        showFormErrors(companyForm, error);
    } finally {
        setBusy(button, false);
    }
});

/* ---------- Offres ---------- */

async function loadOffers() {
    rstate.offers = await api("/api/recruiter/internships");
    const box = document.getElementById("offersTable");

    if (!rstate.offers.length) {
        box.replaceChildren(el("div", { class: "card" }, emptyState("briefcase", "No offer yet", "Click New offer to publish your first internship.")));
        refreshIcons();
        return;
    }

    const rows = rstate.offers.map(o => {
        const edit = el("button", { type: "button", class: "btn btn-ghost btn-sm" }, [icon("pencil"), "Edit"]);
        edit.addEventListener("click", () => openOfferForm(o));
        const view = el("a", { href: "#applications", class: "btn btn-ghost btn-sm" }, [icon("users"), "Candidates"]);
        view.addEventListener("click", () => { document.getElementById("fOffer").dataset.pending = o.id; });
        const del = el("button", { type: "button", class: "btn btn-danger btn-sm" }, [icon("trash-2"), "Delete"]);
        del.addEventListener("click", async () => {
            if (!await confirmDialog("Delete this offer?", "“" + o.title + "” and its " + o.applications +
                " application(s) will be deleted. This cannot be undone.", "Delete offer")) return;
            try {
                await api("/api/recruiter/internships/" + o.id, { method: "DELETE" });
                toast("Offer deleted");
                loadOffers();
            } catch (error) {
                toast(error.message, "error");
            }
        });
        return el("tr", {}, [
            el("td", {}, [el("div", { class: "cell-main" }, o.title), el("div", { class: "cell-sub" }, o.location + " · " + formatDate(o.createdAt))]),
            el("td", {}, chips(splitSkills(o.requiredSkills))),
            el("td", {}, el("span", { class: "badge brand" }, o.applications + " application(s)")),
            el("td", {}, el("div", { class: "cell-actions" }, [view, edit, del]))
        ]);
    });

    box.replaceChildren(el("div", { class: "table-wrap" }, el("table", {}, [
        el("thead", {}, el("tr", {}, ["Offer", "Required skills", "Applications", ""].map(h => el("th", {}, h)))),
        el("tbody", {}, rows)
    ])));
    refreshIcons();
}

document.getElementById("newOfferBtn").addEventListener("click", () => openOfferForm(null));

function openOfferForm(offer) {
    const field = (name, label, type, value, hint) => el("div", { class: "field" }, [
        el("label", { for: "o-" + name }, label),
        type === "textarea"
            ? el("textarea", { id: "o-" + name, name, rows: "4", maxlength: "2000" }, value || "")
            : el("input", { id: "o-" + name, name, type: "text", value: value || "" }),
        hint ? el("p", { class: "hint" }, hint) : null,
        el("p", { class: "field-error", "data-for": name })
    ]);

    const form = el("form", { novalidate: true }, [
        el("p", { class: "form-error", role: "alert" }),
        field("title", "Title", "text", offer && offer.title),
        field("location", "Location", "text", offer && offer.location),
        field("requiredSkills", "Required skills", "text", offer && offer.requiredSkills, "Separate with commas, e.g. Java, Spring Boot, MySQL"),
        field("description", "Description", "textarea", offer && offer.description)
    ]);

    const cancel = el("button", { type: "button", class: "btn btn-secondary" }, "Cancel");
    const save = el("button", { type: "button", class: "btn btn-primary" }, [icon("save"), offer ? "Save changes" : "Publish offer"]);
    const dialog = openModal(offer ? "Edit offer" : "New internship offer", "Your company name is added automatically.", form, [cancel, save]);

    cancel.addEventListener("click", dialog.close);
    const submit = async () => {
        clearFormErrors(form);
        setBusy(save, true, "Saving…");
        try {
            await api("/api/recruiter/internships" + (offer ? "/" + offer.id : ""), {
                method: offer ? "PUT" : "POST", body: JSON.stringify(formData(form)) });
            dialog.close();
            toast(offer ? "Offer updated" : "Offer published");
            loadOffers();
        } catch (error) {
            showFormErrors(form, error);
            setBusy(save, false);
        }
    };
    save.addEventListener("click", submit);
    form.addEventListener("submit", e => { e.preventDefault(); submit(); });
}

/* ---------- Candidatures ---------- */

async function loadApplications() {
    const select = document.getElementById("fOffer");
    if (!rstate.offers.length) rstate.offers = await api("/api/recruiter/internships");
    const current = select.dataset.pending || select.value;
    delete select.dataset.pending;
    select.replaceChildren(new Option("All my offers", ""), ...rstate.offers.map(o => new Option(o.title, o.id)));
    select.value = current || "";

    const list = document.getElementById("candidateList");
    list.replaceChildren(el("div", { class: "skeleton" }));
    try {
        const query = select.value ? "?internshipId=" + select.value : "";
        rstate.applications = await api("/api/recruiter/applications" + query);
        renderCandidates();
    } catch (error) {
        list.replaceChildren(emptyState("circle-alert", "Applications unavailable", error.message));
        refreshIcons();
    }
}

function renderCandidates() {
    const status = document.getElementById("fStatus").value;
    const items = rstate.applications.filter(a => !status || a.status === status);
    const list = document.getElementById("candidateList");

    if (!items.length) {
        list.replaceChildren(emptyState("inbox", "No application", "Applications to your offers will appear here, ranked by compatibility."));
        refreshIcons();
        return;
    }
    list.replaceChildren(...items.map((a, i) => candidateCard(a, i + 1)));
    refreshIcons();
}

function candidateCard(a, rank) {
    const score = a.score === null || a.score === undefined ? null : a.score;
    const level = scoreLevel(score || 0);
    const name = a.student.firstname + " " + a.student.lastname;

    const card = el("article", { class: "offer" });
    card.append(
        el("div", {}, [
            el("div", { class: "offer-company" }, "#" + rank + " · " + a.internship.title),
            el("h3", {}, name),
            el("div", { class: "offer-meta" }, [
                el("span", {}, [icon("mail"), a.student.email]),
                el("span", {}, [icon("calendar"), "Applied " + timeAgo(a.createdAt)])
            ]),
            a.message ? el("p", { class: "offer-desc" }, "“" + a.message + "”") : null,
            a.matchedSkills
                ? el("div", { class: "chips" }, [...a.matchedSkills.map(s => el("span", { class: "chip have" }, s)),
                    ...a.missingSkills.map(s => el("span", { class: "chip missing" }, s))])
                : chips(splitSkills(a.student.skills))
        ]),
        el("div", { class: "offer-side " + level.css }, [
            el("div", { class: "score" }, score === null ? "—" : [String(Math.round(score)), el("small", {}, "%")]),
            statusBadge(a.status)
        ])
    );

    const actions = el("div", { class: "offer-actions" });
    const profileBtn = el("button", { type: "button", class: "btn btn-secondary btn-sm" }, [icon("user-round"), "Profile"]);
    profileBtn.addEventListener("click", () => showCandidate(a));
    actions.append(profileBtn);

    if (a.student.hasCv) {
        actions.append(el("a", { class: "btn btn-secondary btn-sm", href: "/api/cv/" + a.student.id, target: "_blank", rel: "noopener" },
            [icon("file-text"), "View CV"]));
    }

    if (a.status !== "ACCEPTED") {
        const accept = el("button", { type: "button", class: "btn btn-success btn-sm" }, [icon("check"), "Accept"]);
        accept.addEventListener("click", () => decide(a, "ACCEPTED"));
        actions.append(accept);
    }
    if (a.status !== "REJECTED") {
        const reject = el("button", { type: "button", class: "btn btn-danger btn-sm" }, [icon("x"), "Decline"]);
        reject.addEventListener("click", () => decide(a, "REJECTED"));
        actions.append(reject);
    }

    if (a.explanation) {
        const explain = el("div", { class: "explain", hidden: "" },
            el("ul", {}, a.explanation.map(line => el("li", {}, [icon("info"), line]))));
        const why = el("button", { type: "button", class: "btn btn-ghost btn-sm", "aria-expanded": "false" }, [icon("circle-help"), "Why this rank?"]);
        why.addEventListener("click", () => {
            explain.hidden = !explain.hidden;
            why.setAttribute("aria-expanded", String(!explain.hidden));
        });
        actions.append(why);
        card.append(actions, explain);
    } else {
        card.append(actions);
    }
    return card;
}

async function decide(application, status) {
    const name = application.student.firstname + " " + application.student.lastname;
    const accept = status === "ACCEPTED";
    if (!await confirmDialog(accept ? "Accept " + name + "?" : "Decline " + name + "?",
        "The student will be notified about “" + application.internship.title + "”.",
        accept ? "Accept" : "Decline", !accept)) return;
    try {
        await api("/api/recruiter/applications/" + application.id + "/status", { method: "PUT", body: JSON.stringify({ status }) });
        toast(accept ? name + " accepted" : name + " declined");
        loadApplications();
    } catch (error) {
        toast(error.message, "error");
    }
}

async function showCandidate(a) {
    try {
        const s = await api("/api/recruiter/candidates/" + a.student.id);
        const info = el("dl", { class: "info-list" }, [
            el("dt", {}, "Email"), el("dd", {}, s.email),
            el("dt", {}, "Skills"), el("dd", {}, chips(splitSkills(s.skills))),
            el("dt", {}, "CV"), el("dd", {}, s.hasCv
                ? el("a", { href: "/api/cv/" + s.id, target: "_blank", rel: "noopener" }, "Open the CV (PDF)")
                : "No CV uploaded"),
            el("dt", {}, "Offer"), el("dd", {}, a.internship.title),
            el("dt", {}, "Match"), el("dd", {}, a.score === null || a.score === undefined ? "—" : Math.round(a.score) + "%")
        ]);
        const close = el("button", { type: "button", class: "btn btn-secondary" }, "Close");
        const dialog = openModal(s.firstname + " " + s.lastname, "Candidate profile", info, [close]);
        close.addEventListener("click", dialog.close);
    } catch (error) {
        toast(error.message, "error");
    }
}

document.getElementById("fOffer").addEventListener("change", loadApplications);
document.getElementById("fStatus").addEventListener("change", renderCandidates);
