// Page de connexion (login.html)
document.querySelectorAll("[data-theme-icon]").forEach(b => { b.addEventListener("click", toggleTheme); setThemeIcon(b); });
refreshIcons();

(async () => {
    const user = await getCurrentUser();
    if (user) location.replace(homeFor(user));
})();

const loginForm = document.getElementById("loginForm");

// Comptes de démonstration : remplissage en un clic
loginForm.querySelectorAll(".demo-box button").forEach(b => b.addEventListener("click", () => {
    loginForm.email.value = b.dataset.email;
    loginForm.password.value = b.dataset.password;
    loginForm.email.focus();
}));

loginForm.addEventListener("submit", async event => {
    event.preventDefault();
    const button = document.getElementById("submitBtn");
    clearFormErrors(loginForm);
    setBusy(button, true, "Logging in…");

    try {
        const user = await api("/api/auth/login", { method: "POST", body: JSON.stringify(formData(loginForm)) });
        location.href = homeFor(user);
    } catch (error) {
        showFormErrors(loginForm, error);
        setBusy(button, false);
    }
});
