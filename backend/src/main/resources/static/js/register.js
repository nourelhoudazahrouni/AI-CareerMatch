// Page d'inscription (register.html) : onglets Étudiant / Entreprise
document.querySelectorAll("[data-theme-icon]").forEach(b => { b.addEventListener("click", toggleTheme); setThemeIcon(b); });
refreshIcons();

(async () => {
    const user = await getCurrentUser();
    if (user) location.replace(homeFor(user));
})();

const tabs = { student: document.getElementById("tabStudent"), company: document.getElementById("tabCompany") };
const forms = { student: document.getElementById("studentForm"), company: document.getElementById("companyForm") };

function selectTab(name) {
    Object.keys(tabs).forEach(k => {
        tabs[k].setAttribute("aria-selected", String(k === name));
        forms[k].hidden = k !== name;
    });
}
tabs.student.addEventListener("click", () => selectTab("student"));
tabs.company.addEventListener("click", () => selectTab("company"));
if (new URLSearchParams(location.search).get("type") === "company") selectTab("company");

async function submit(form, url, next) {
    const button = form.querySelector('button[type="submit"]');
    clearFormErrors(form);
    setBusy(button, true, "Creating your account…");
    try {
        await api(url, { method: "POST", body: JSON.stringify(formData(form)) });
        location.href = next;
    } catch (error) {
        showFormErrors(form, error);
        setBusy(button, false);
    }
}

forms.student.addEventListener("submit", e => { e.preventDefault(); submit(forms.student, "/api/auth/register", "student.html#profile"); });
forms.company.addEventListener("submit", e => { e.preventDefault(); submit(forms.company, "/api/auth/register-recruiter", "recruiter.html#company"); });
