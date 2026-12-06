// Page d'accueil (index.html)
document.querySelectorAll("[data-theme-icon]").forEach(b => {
    b.addEventListener("click", toggleTheme);
    setThemeIcon(b);
});
refreshIcons();

// Déjà connecté : boutons vers son espace
(async () => {
    const user = await getCurrentUser();
    if (!user) return;

    const go = el("a", { href: homeFor(user), class: "btn btn-primary btn-lg" }, [icon("layout-dashboard"), "Go to my space"]);
    document.getElementById("heroActions").replaceChildren(go);

    const nav = document.getElementById("siteNav");
    nav.querySelectorAll('a[href="login.html"], a[href="register.html"]').forEach(a => a.remove());
    nav.append(el("a", { href: homeFor(user), class: "btn btn-primary" }, "My space"));
    refreshIcons();
})();
