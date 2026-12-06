// =====================================================
// Espace administrateur (admin.html)
// Sections : tableau de bord (KPI, graphiques, export PDF), offres,
// étudiants, entreprises, comptes, candidatures, historique.
// =====================================================

const astate = { user: null, stats: null, charts: null, internships: [], students: [], users: [], applications: [] };

const ASECTIONS = [
    { id: "dashboard", label: "Dashboard", icon: "layout-dashboard", title: "Administration dashboard", subtitle: "Key indicators and charts" },
    { id: "internships", label: "Internships", icon: "briefcase", title: "Internship offers" },
    { id: "students", label: "Students", icon: "graduation-cap", title: "Students" },
    { id: "companies", label: "Companies", icon: "building-2", title: "Companies", subtitle: "Recruiter accounts and their activity" },
    { id: "users", label: "Accounts", icon: "user-cog", title: "Accounts", subtitle: "Activate or deactivate access" },
    { id: "applications", label: "Applications", icon: "send", title: "All applications" },
    { id: "activity", label: "Activity log", icon: "history", title: "Activity log", subtitle: "The latest 100 important actions" }
];

(async () => {
    astate.user = await requireRole("ADMIN");
    if (!astate.user) return;
    buildShell({ user: astate.user, roleLabel: "Administrator", sections: ASECTIONS, onShow: showAdmin });
})();

function showAdmin(id) {
    const loaders = {
        dashboard: loadDashboard, internships: loadInternships, students: loadStudents, companies: loadCompanies,
        users: loadUsers, applications: loadApplications, activity: loadActivity
    };
    loaders[id]().catch(error => toast(error.message, "error"));
}

function table(headers, rows, emptyIcon, emptyText) {
    if (!rows.length) return el("div", { class: "card" }, emptyState(emptyIcon, emptyText, ""));
    return el("div", { class: "table-wrap" }, el("table", {}, [
        el("thead", {}, el("tr", {}, headers.map(h => el("th", {}, h)))),
        el("tbody", {}, rows)
    ]));
}

function render(id, node) {
    document.getElementById(id).replaceChildren(node);
    refreshIcons();
}

/* ---------- Tableau de bord ---------- */

async function loadDashboard() {
    const [stats, charts] = await Promise.all([api("/api/admin/stats"), api("/api/admin/charts")]);
    astate.stats = stats;
    astate.charts = charts;

    const kpi = (ico, color, value, label) => el("div", { class: "kpi" },
        [el("div", { class: "kpi-icon " + color }, icon(ico)), el("div", {}, [el("strong", {}, String(value)), el("span", {}, label)])]);

    document.getElementById("adminKpis").replaceChildren(
        kpi("graduation-cap", "", stats.students, "Students"),
        kpi("building-2", "blue", stats.recruiters, "Recruiter companies"),
        kpi("briefcase", "", stats.internships, "Internship offers"),
        kpi("send", "blue", stats.applications, "Applications"),
        kpi("circle-check", "green", stats.acceptanceRate + "%", "Acceptance rate"),
        kpi("gauge", "amber", stats.averageScore + "%", "Average match score"),
        kpi("clock", "amber", stats.pending, "Pending applications"),
        kpi("user-x", "red", stats.inactiveAccounts, "Deactivated accounts")
    );

    window.redrawCharts = () => {
        drawChart("chartSkills", "horizontalBar", astate.charts.topSkills, { label: "Offers" });
        const s = astate.charts.applicationsByStatus;
        drawChart("chartStatus", "doughnut", { Pending: s.PENDING, Accepted: s.ACCEPTED, Declined: s.REJECTED },
            { colors: [themeColors().palette[2], themeColors().palette[1], themeColors().palette[3]] });
        drawChart("chartCompanies", "bar", astate.charts.offersPerCompany, { label: "Offers" });
        const reg = {};
        Object.entries(astate.charts.registrations).forEach(([day, n]) => {
            reg[new Date(day).toLocaleDateString(undefined, { day: "numeric", month: "short" })] = n;
        });
        drawChart("chartRegistrations", "line", reg, { label: "New accounts" });
    };
    window.redrawCharts();
    refreshIcons();
}

// Rapport PDF : indicateurs, tableaux et graphiques (généré dans le navigateur)
document.getElementById("exportPdfBtn").addEventListener("click", async () => {
    if (!astate.stats) await loadDashboard();
    const { jsPDF } = window.jspdf;
    const doc = new jsPDF({ unit: "pt", format: "a4" });
    const s = astate.stats;
    const c = astate.charts;
    const brand = [98, 88, 232];

    doc.setFillColor(...brand);
    doc.rect(0, 0, 595, 70, "F");
    doc.setTextColor(255, 255, 255);
    doc.setFontSize(20);
    doc.text("AI CareerMatch — Activity report", 40, 42);
    doc.setFontSize(10);
    doc.text("Generated on " + new Date().toLocaleString(), 40, 58);
    doc.setTextColor(23, 35, 61);

    doc.autoTable({
        startY: 90,
        head: [["Indicator", "Value"]],
        body: [
            ["Students", s.students], ["Student accounts", s.studentAccounts], ["Recruiter companies", s.recruiters],
            ["Internship offers", s.internships], ["Applications", s.applications], ["Pending", s.pending],
            ["Accepted", s.accepted], ["Declined", s.rejected], ["Acceptance rate", s.acceptanceRate + " %"],
            ["Average match score", s.averageScore + " %"], ["Deactivated accounts", s.inactiveAccounts]
        ],
        headStyles: { fillColor: brand },
        margin: { left: 40, right: 40 }
    });

    doc.autoTable({
        startY: doc.lastAutoTable.finalY + 20,
        head: [["Most requested skills", "Offers"]],
        body: Object.entries(c.topSkills),
        headStyles: { fillColor: brand },
        margin: { left: 40, right: 40 }
    });

    // Graphiques (images des canvas)
    doc.addPage();
    doc.setFontSize(14);
    doc.text("Charts", 40, 50);
    const charts = [["chartSkills", "Most requested skills"], ["chartStatus", "Applications by status"],
                    ["chartCompanies", "Offers per company"], ["chartRegistrations", "New accounts (14 days)"]];
    charts.forEach(([id, title], i) => {
        const canvas = document.getElementById(id);
        const x = 40 + (i % 2) * 265;
        const y = 75 + Math.floor(i / 2) * 260;
        doc.setFontSize(10);
        doc.text(title, x, y);
        if (canvas) doc.addImage(canvas.toDataURL("image/png"), "PNG", x, y + 8, 250, 220);
    });

    doc.autoTable({
        startY: 620,
        head: [["Offers per company", "Offers"]],
        body: Object.entries(c.offersPerCompany),
        headStyles: { fillColor: brand },
        margin: { left: 40, right: 40 }
    });

    doc.save("ai-careermatch-report-" + new Date().toISOString().slice(0, 10) + ".pdf");
    toast("PDF report downloaded");
});

/* ---------- Formulaire générique (offres, étudiants) ---------- */

function openForm(title, fields, values, onSave) {
    const form = el("form", { novalidate: true }, [el("p", { class: "form-error", role: "alert" })]);
    fields.forEach(f => {
        const id = "f-" + f.name;
        form.append(el("div", { class: "field" }, [
            el("label", { for: id }, f.label),
            f.type === "textarea"
                ? el("textarea", { id, name: f.name, rows: "4" }, (values && values[f.name]) || "")
                : el("input", { id, name: f.name, type: f.type || "text", value: (values && values[f.name]) || "" }),
            f.hint ? el("p", { class: "hint" }, f.hint) : null,
            el("p", { class: "field-error", "data-for": f.name })
        ]));
    });
    const cancel = el("button", { type: "button", class: "btn btn-secondary" }, "Cancel");
    const save = el("button", { type: "button", class: "btn btn-primary" }, [icon("save"), "Save"]);
    const dialog = openModal(title, null, form, [cancel, save]);
    cancel.addEventListener("click", dialog.close);

    const submit = async () => {
        clearFormErrors(form);
        setBusy(save, true, "Saving…");
        try {
            await onSave(formData(form));
            dialog.close();
        } catch (error) {
            showFormErrors(form, error);
            setBusy(save, false);
        }
    };
    save.addEventListener("click", submit);
    form.addEventListener("submit", e => { e.preventDefault(); submit(); });
}

function rowActions(onEdit, onDelete) {
    const edit = el("button", { type: "button", class: "btn btn-ghost btn-sm" }, [icon("pencil"), "Edit"]);
    edit.addEventListener("click", onEdit);
    const del = el("button", { type: "button", class: "btn btn-danger btn-sm" }, [icon("trash-2"), "Delete"]);
    del.addEventListener("click", onDelete);
    return el("div", { class: "cell-actions" }, [edit, del]);
}

/* ---------- Offres ---------- */

const INTERNSHIP_FIELDS = [
    { name: "title", label: "Title" }, { name: "company", label: "Company" }, { name: "location", label: "Location" },
    { name: "requiredSkills", label: "Required skills", hint: "Separate with commas" },
    { name: "description", label: "Description", type: "textarea" }
];

async function loadInternships() {
    astate.internships = await api("/api/internships");
    renderInternships();
}

function renderInternships() {
    const q = document.getElementById("searchInternships").value.trim().toLowerCase();
    const items = astate.internships.filter(i =>
        !q || [i.title, i.company, i.location, i.requiredSkills].join(" ").toLowerCase().includes(q));

    render("internshipsTable", table(["Offer", "Company", "Required skills", "Owner", ""], items.map(i => el("tr", {}, [
        el("td", {}, [el("div", { class: "cell-main" }, i.title), el("div", { class: "cell-sub" }, i.location)]),
        el("td", {}, i.company),
        el("td", {}, chips(splitSkills(i.requiredSkills))),
        el("td", {}, el("span", { class: "badge " + (i.ownerId ? "brand" : "neutral") }, i.ownerId ? "Recruiter" : "Admin")),
        el("td", {}, rowActions(() => editInternship(i), () => deleteInternship(i)))
    ])), "briefcase", "No internship found"));
}

function editInternship(item) {
    openForm(item ? "Edit offer" : "New offer", INTERNSHIP_FIELDS, item, async data => {
        await api("/api/internships" + (item ? "/" + item.id : ""), { method: item ? "PUT" : "POST", body: JSON.stringify(data) });
        toast(item ? "Offer updated" : "Offer created");
        loadInternships();
    });
}

async function deleteInternship(item) {
    if (!await confirmDialog("Delete this offer?", "“" + item.title + "” and its applications will be deleted.", "Delete")) return;
    try {
        await api("/api/internships/" + item.id, { method: "DELETE" });
        toast("Offer deleted");
        loadInternships();
    } catch (error) {
        toast(error.message, "error");
    }
}

document.getElementById("newInternshipBtn").addEventListener("click", () => editInternship(null));
document.getElementById("searchInternships").addEventListener("input", renderInternships);

/* ---------- Étudiants ---------- */

const STUDENT_FIELDS = [
    { name: "firstname", label: "First name" }, { name: "lastname", label: "Last name" },
    { name: "email", label: "Email", type: "email" }, { name: "skills", label: "Skills", hint: "Separate with commas" }
];

async function loadStudents() {
    astate.students = await api("/api/students");
    renderStudents();
}

function renderStudents() {
    const q = document.getElementById("searchStudents").value.trim().toLowerCase();
    const items = astate.students.filter(s =>
        !q || [s.firstname, s.lastname, s.email, s.skills].join(" ").toLowerCase().includes(q));

    render("studentsTable", table(["Student", "Skills", "CV", ""], items.map(s => el("tr", {}, [
        el("td", {}, [el("div", { class: "cell-main" }, s.firstname + " " + s.lastname), el("div", { class: "cell-sub" }, s.email)]),
        el("td", {}, chips(splitSkills(s.skills))),
        el("td", {}, s.hasCv
            ? el("a", { class: "btn btn-ghost btn-sm", href: "/api/cv/" + s.id, target: "_blank", rel: "noopener" }, [icon("file-text"), "View"])
            : el("span", { class: "muted" }, "—")),
        el("td", {}, rowActions(() => editStudent(s), () => deleteStudent(s)))
    ])), "graduation-cap", "No student found"));
}

function editStudent(item) {
    openForm(item ? "Edit student" : "New student", STUDENT_FIELDS, item, async data => {
        await api("/api/students" + (item ? "/" + item.id : ""), { method: item ? "PUT" : "POST", body: JSON.stringify(data) });
        toast(item ? "Student updated" : "Student created");
        loadStudents();
    });
}

async function deleteStudent(item) {
    if (!await confirmDialog("Delete " + item.firstname + " " + item.lastname + "?",
        "Their account, applications, favorites and CV will also be deleted. This cannot be undone.", "Delete")) return;
    try {
        await api("/api/students/" + item.id, { method: "DELETE" });
        toast("Student deleted");
        loadStudents();
    } catch (error) {
        toast(error.message, "error");
    }
}

document.getElementById("newStudentBtn").addEventListener("click", () => editStudent(null));
document.getElementById("searchStudents").addEventListener("input", renderStudents);

/* ---------- Entreprises ---------- */

async function loadCompanies() {
    const companies = await api("/api/admin/companies");
    render("companiesTable", table(["Company", "Sector", "Offers", "Applications", "Status", ""], companies.map(c => {
        const toggle = el("button", { type: "button", class: "btn btn-sm " + (c.active ? "btn-secondary" : "btn-success") },
            [icon(c.active ? "pause" : "play"), c.active ? "Deactivate" : "Activate"]);
        toggle.addEventListener("click", () => setActive({ id: c.userId, email: c.email, active: c.active }, loadCompanies));
        const del = el("button", { type: "button", class: "btn btn-danger btn-sm" }, [icon("trash-2"), "Delete"]);
        del.addEventListener("click", async () => {
            if (!await confirmDialog("Delete " + c.name + "?", "The recruiter account, its " + c.offers +
                " offer(s) and their applications will be deleted. This cannot be undone.", "Delete company")) return;
            try {
                await api("/api/admin/companies/" + c.id, { method: "DELETE" });
                toast(c.name + " deleted");
                loadCompanies();
            } catch (error) {
                toast(error.message, "error");
            }
        });
        return el("tr", {}, [
            el("td", {}, [el("div", { class: "cell-main" }, c.name), el("div", { class: "cell-sub" }, c.email)]),
            el("td", {}, [c.sector || "—", el("div", { class: "cell-sub" }, c.location || "")]),
            el("td", {}, String(c.offers)),
            el("td", {}, String(c.applications)),
            el("td", {}, el("span", { class: "badge " + (c.active ? "accepted" : "rejected") }, c.active ? "Active" : "Deactivated")),
            el("td", {}, el("div", { class: "cell-actions" }, [toggle, del]))
        ]);
    }), "building-2", "No company registered yet"));
}

/* ---------- Comptes ---------- */

async function loadUsers() {
    astate.users = await api("/api/admin/users");
    renderUsers();
}

function renderUsers() {
    const role = document.getElementById("fRole").value;
    const active = document.getElementById("fActive").value;
    const items = astate.users.filter(u => (!role || u.role === role) && (!active || String(u.active) === active));
    const roleLabel = { STUDENT: "Student", RECRUITER: "Recruiter", ADMIN: "Administrator" };

    render("usersTable", table(["Account", "Role", "Created", "Status", ""], items.map(u => {
        const actions = el("div", { class: "cell-actions" });
        if (u.role !== "ADMIN") {
            const toggle = el("button", { type: "button", class: "btn btn-sm " + (u.active ? "btn-secondary" : "btn-success") },
                [icon(u.active ? "pause" : "play"), u.active ? "Deactivate" : "Activate"]);
            toggle.addEventListener("click", () => setActive(u, loadUsers));
            actions.append(toggle);
        }
        return el("tr", {}, [
            el("td", {}, [el("div", { class: "cell-main" }, u.name), el("div", { class: "cell-sub" }, u.email)]),
            el("td", {}, el("span", { class: "badge brand" }, roleLabel[u.role] || u.role)),
            el("td", {}, formatDate(u.createdAt)),
            el("td", {}, el("span", { class: "badge " + (u.active ? "accepted" : "rejected") }, u.active ? "Active" : "Deactivated")),
            el("td", {}, actions)
        ]);
    }), "users", "No account found"));
}

async function setActive(user, reload) {
    const next = !user.active;
    if (!next && !await confirmDialog("Deactivate " + user.email + "?",
        "This account will be logged out and will not be able to log in until you activate it again.", "Deactivate")) return;
    try {
        await api("/api/admin/users/" + user.id + "/active", { method: "PUT", body: JSON.stringify({ active: next }) });
        toast(next ? "Account activated" : "Account deactivated");
        reload();
    } catch (error) {
        toast(error.message, "error");
    }
}

document.getElementById("fRole").addEventListener("change", renderUsers);
document.getElementById("fActive").addEventListener("change", renderUsers);

/* ---------- Candidatures ---------- */

async function loadApplications() {
    astate.applications = await api("/api/admin/applications");
    renderApplications();
}

function renderApplications() {
    const status = document.getElementById("fAppStatus").value;
    const q = document.getElementById("searchApps").value.trim().toLowerCase();
    const items = astate.applications.filter(a => (!status || a.status === status) && (!q ||
        [a.student.firstname, a.student.lastname, a.internship.title, a.internship.company].join(" ").toLowerCase().includes(q)));

    render("applicationsTable", table(["Student", "Offer", "Score", "Status", "Date"], items.map(a => el("tr", {}, [
        el("td", {}, [el("div", { class: "cell-main" }, a.student.firstname + " " + a.student.lastname), el("div", { class: "cell-sub" }, a.student.email)]),
        el("td", {}, [el("div", { class: "cell-main" }, a.internship.title), el("div", { class: "cell-sub" }, a.internship.company)]),
        el("td", {}, a.score === null || a.score === undefined ? "—" : Math.round(a.score) + "%"),
        el("td", {}, statusBadge(a.status)),
        el("td", {}, formatDate(a.createdAt))
    ])), "send", "No application found"));
}

document.getElementById("fAppStatus").addEventListener("change", renderApplications);
document.getElementById("searchApps").addEventListener("input", renderApplications);

/* ---------- Historique ---------- */

async function loadActivity() {
    const logs = await api("/api/admin/activity");
    const label = a => a.replace(/_/g, " ").toLowerCase().replace(/^./, c => c.toUpperCase());
    render("activityTable", table(["When", "Who", "Action", "Details"], logs.map(l => el("tr", {}, [
        el("td", {}, [el("div", {}, timeAgo(l.createdAt)), el("div", { class: "cell-sub" }, formatDate(l.createdAt))]),
        el("td", {}, l.actor),
        el("td", {}, el("span", { class: "badge neutral" }, label(l.action))),
        el("td", {}, l.details || "")
    ])), "history", "No activity yet"));
}
