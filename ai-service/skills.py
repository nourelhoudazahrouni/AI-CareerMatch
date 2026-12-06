"""
Gestion des compétences : découpage, normalisation, synonymes et
dictionnaire utilisé pour détecter les compétences dans un CV.
"""

import re

# Séparateurs acceptés entre deux compétences dans un texte saisi
SEPARATORS = re.compile(r"[,;|\n]+")

# Synonymes ramenés à une forme unique ("JS" et "JavaScript" = même compétence)
ALIASES = {
    "js": "javascript",
    "ts": "typescript",
    "node": "node.js",
    "nodejs": "node.js",
    "node js": "node.js",
    "react.js": "react",
    "reactjs": "react",
    "vue.js": "vue",
    "vuejs": "vue",
    "angularjs": "angular",
    "springboot": "spring boot",
    "spring-boot": "spring boot",
    "py": "python",
    "python3": "python",
    "c sharp": "c#",
    "csharp": "c#",
    "cpp": "c++",
    "golang": "go",
    "postgres": "postgresql",
    "html5": "html",
    "css3": "css",
    "ml": "machine learning",
    "dl": "deep learning",
    "ai": "artificial intelligence",
    "ia": "artificial intelligence",
    "intelligence artificielle": "artificial intelligence",
    "apprentissage automatique": "machine learning",
    "powerbi": "power bi",
    "ms excel": "excel",
    "microsoft excel": "excel",
    "k8s": "kubernetes",
    "rest": "rest api",
    "restful api": "rest api",
    "api rest": "rest api",
    "dotnet": ".net",
    "asp.net core": "asp.net",
    "github": "git",
    "gitlab": "git",
}

# Dictionnaire des compétences reconnues dans un CV (forme affichée)
KNOWN_SKILLS = [
    # Langages
    "Java", "Python", "JavaScript", "TypeScript", "PHP", "C++", "C#", "Kotlin",
    "Swift", "Dart", "Go", "Ruby", "Scala", "R", "C", "SQL", "HTML", "CSS", "Bash",
    # Frameworks et bibliothèques
    "Spring Boot", "Spring", "Hibernate", "Laravel", "Symfony", "Django", "Flask",
    "FastAPI", "React", "Angular", "Vue", "Node.js", "Express", "Next.js",
    "Bootstrap", "Tailwind CSS", "jQuery", ".NET", "ASP.NET", "Flutter",
    "JavaFX", "Spring Security", "JPA", "JDBC",
    # Données et IA
    "MySQL", "PostgreSQL", "Oracle", "MongoDB", "SQL Server", "SQLite", "Redis",
    "Firebase", "Pandas", "NumPy", "Scikit-learn", "TensorFlow", "PyTorch",
    "Keras", "Machine Learning", "Deep Learning", "Data Analysis",
    "Data Warehouse", "Power BI", "Tableau", "Talend", "Excel", "ETL", "NLP",
    "Computer Vision", "Artificial Intelligence", "Statistics",
    # Outils et DevOps
    "Git", "Docker", "Kubernetes", "Linux", "CI/CD", "Jenkins", "AWS", "Azure",
    "Google Cloud", "Postman", "Maven", "Jira", "REST API", "GraphQL",
    "Microservices", "UML", "Agile", "Scrum", "Figma", "Selenium", "JUnit",
    # Métier
    "SAP", "ERP", "CRM", "Business Analysis", "Project Management",
    "Communication", "Teamwork", "English", "French",
]

# Compétences trop courtes ou ambiguës pour une détection libre dans un CV :
# elles ne sont reconnues que dans une formulation explicite.
EXPLICIT_PATTERNS = {
    "C": r"(?:langage\s+c\b|\bc\s+(?:language|programming)\b|\bc\s*/\s*c\+\+)",
    "R": r"(?:langage\s+r\b|\br\s+(?:language|programming|studio)\b|\brstudio\b)",
    "Go": r"(?:\bgolang\b|\bgo\s+(?:language|programming)\b|langage\s+go\b)",
}


def normalize_skill(skill: str) -> str:
    """Minuscules, espaces nettoyés, synonymes appliqués."""
    cleaned = re.sub(r"\s+", " ", (skill or "").strip().lower())
    return ALIASES.get(cleaned, cleaned)


def parse_skills(text: str) -> list[str]:
    """ "Java, Spring Boot" -> ["java", "spring boot"] (sans doublons).
    Sert aussi d'analyseur à TF-IDF : un token = une compétence complète."""
    skills = []
    for part in SEPARATORS.split(text or ""):
        skill = normalize_skill(part)
        if skill and skill not in skills:
            skills.append(skill)
    return skills


def display_labels(text: str) -> dict[str, str]:
    """Associe chaque compétence normalisée à son libellé d'origine."""
    labels = {}
    for part in SEPARATORS.split(text or ""):
        label = re.sub(r"\s+", " ", part.strip())
        key = normalize_skill(label)
        if key and key not in labels:
            labels[key] = label
    return labels


def _pattern_for(label: str) -> str:
    """Expression régulière qui trouve une compétence comme mot entier,
    y compris avec des caractères spéciaux (C++, C#, Node.js, CI/CD)."""
    escaped = re.escape(label.lower()).replace(r"\ ", r"\s+")
    return r"(?<![\w+#])" + escaped + r"(?![\w+#])"


def detect_skills(text: str, extra_skills: list[str] | None = None) -> list[str]:
    """Détecte les compétences présentes dans un texte libre (CV).
    extra_skills : compétences des offres en base, pour reconnaître aussi
    des compétences absentes du dictionnaire."""
    lowered = (text or "").lower()
    found = {}

    candidates = list(KNOWN_SKILLS)
    for skill in extra_skills or []:
        label = re.sub(r"\s+", " ", skill.strip())
        if len(label) > 1 and normalize_skill(label) not in {normalize_skill(s) for s in candidates}:
            candidates.append(label)

    # Les synonymes écrits dans le CV comptent aussi (ex. "JS", "Postgres")
    alias_labels = {alias: target for alias, target in ALIASES.items() if len(alias) > 2}

    for label in candidates:
        key = normalize_skill(label)
        if key in found:
            continue
        if label in EXPLICIT_PATTERNS:
            if re.search(EXPLICIT_PATTERNS[label], lowered):
                found[key] = label
        elif re.search(_pattern_for(label), lowered):
            found[key] = label

    for alias, target in alias_labels.items():
        if target not in found and re.search(_pattern_for(alias), lowered):
            label = next((s for s in candidates if normalize_skill(s) == target), target.title())
            found[target] = label

    # "Spring Boot" détecté rend "Spring" redondant
    if "spring boot" in found:
        found.pop("spring", None)

    return list(found.values())
