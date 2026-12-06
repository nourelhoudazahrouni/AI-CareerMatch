"""
Parcours d'apprentissage personnalisé : ressources gratuites pour chaque
compétence manquante (documentation officielle + recherche de cours gratuits).
"""

from urllib.parse import quote_plus

from skills import normalize_skill

# Documentation officielle ou cours gratuit de référence
OFFICIAL_RESOURCES = {
    "python": ("Python official tutorial", "https://docs.python.org/3/tutorial/"),
    "java": ("Learn Java (dev.java)", "https://dev.java/learn/"),
    "javascript": ("MDN JavaScript Guide", "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide"),
    "typescript": ("TypeScript documentation", "https://www.typescriptlang.org/docs/"),
    "html": ("MDN HTML", "https://developer.mozilla.org/en-US/docs/Web/HTML"),
    "css": ("MDN CSS", "https://developer.mozilla.org/en-US/docs/Web/CSS"),
    "sql": ("W3Schools SQL tutorial", "https://www.w3schools.com/sql/"),
    "mysql": ("MySQL documentation", "https://dev.mysql.com/doc/"),
    "postgresql": ("PostgreSQL tutorial", "https://www.postgresql.org/docs/current/tutorial.html"),
    "spring boot": ("Spring guides", "https://spring.io/guides"),
    "spring": ("Spring guides", "https://spring.io/guides"),
    "react": ("React — Learn", "https://react.dev/learn"),
    "angular": ("Angular tutorials", "https://angular.dev/tutorials"),
    "vue": ("Vue.js guide", "https://vuejs.org/guide/introduction.html"),
    "node.js": ("Learn Node.js", "https://nodejs.org/en/learn"),
    "php": ("PHP manual — Getting started", "https://www.php.net/manual/en/getting-started.php"),
    "laravel": ("Laravel documentation", "https://laravel.com/docs"),
    "git": ("Pro Git book (free)", "https://git-scm.com/book/en/v2"),
    "docker": ("Docker — Get started", "https://docs.docker.com/get-started/"),
    "kubernetes": ("Kubernetes tutorials", "https://kubernetes.io/docs/tutorials/"),
    "c#": ("C# documentation (Microsoft Learn)", "https://learn.microsoft.com/en-us/dotnet/csharp/"),
    "asp.net": ("ASP.NET Core documentation", "https://learn.microsoft.com/en-us/aspnet/core/"),
    ".net": (".NET documentation", "https://learn.microsoft.com/en-us/dotnet/"),
    "power bi": ("Power BI training (Microsoft Learn)", "https://learn.microsoft.com/en-us/training/powerplatform/power-bi"),
    "azure": ("Azure training (Microsoft Learn)", "https://learn.microsoft.com/en-us/training/azure/"),
    "machine learning": ("Google Machine Learning Crash Course", "https://developers.google.com/machine-learning/crash-course"),
    "tensorflow": ("TensorFlow tutorials", "https://www.tensorflow.org/tutorials"),
    "pandas": ("pandas — Getting started", "https://pandas.pydata.org/docs/getting_started/index.html"),
    "numpy": ("NumPy — Absolute beginners", "https://numpy.org/doc/stable/user/absolute_beginners.html"),
    "scikit-learn": ("scikit-learn tutorials", "https://scikit-learn.org/stable/tutorial/index.html"),
    "flutter": ("Flutter — Get started", "https://docs.flutter.dev/get-started"),
    "dart": ("Dart language tour", "https://dart.dev/language"),
    "firebase": ("Firebase documentation", "https://firebase.google.com/docs"),
    "c++": ("LearnCpp.com", "https://www.learncpp.com/"),
    "c": ("Learn-C.org", "https://www.learn-c.org/"),
    "rest api": ("MDN — REST", "https://developer.mozilla.org/en-US/docs/Glossary/REST"),
    "linux": ("Linux Journey", "https://linuxjourney.com/"),
    "fastapi": ("FastAPI tutorial", "https://fastapi.tiangolo.com/tutorial/"),
    "django": ("Django tutorial", "https://docs.djangoproject.com/en/stable/intro/tutorial01/"),
    "mongodb": ("MongoDB University (free)", "https://learn.mongodb.com/"),
}


def resources_for(skill: str) -> list[dict]:
    """Ressources gratuites pour apprendre une compétence."""
    key = normalize_skill(skill)
    query = quote_plus(f"{skill} tutorial for beginners")
    resources = []

    if key in OFFICIAL_RESOURCES:
        title, url = OFFICIAL_RESOURCES[key]
        resources.append({"title": title, "url": url, "type": "Official documentation"})

    resources.append({
        "title": f"Free {skill} courses on freeCodeCamp",
        "url": f"https://www.freecodecamp.org/news/search/?query={quote_plus(skill)}",
        "type": "Free course",
    })
    resources.append({
        "title": f"{skill} video tutorials",
        "url": f"https://www.youtube.com/results?search_query={query}",
        "type": "Video",
    })
    return resources


def learning_path(gaps: list[dict]) -> list[dict]:
    """Ajoute à chaque compétence manquante (déjà classée par impact) une
    étape numérotée et ses ressources."""
    path = []
    for step, gap in enumerate(gaps, start=1):
        path.append({
            "step": step,
            **gap,
            "reason": (f"Required by {gap['offers']} offer(s); adding it raises your scores "
                       f"by {gap['totalGain']:.0f} points in total."),
            "resources": resources_for(gap["skill"]),
        })
    return path
