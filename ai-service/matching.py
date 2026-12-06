"""
Moteur de recommandation.

Score de compatibilité (0 à 100) = 50 % couverture + 50 % similarité TF-IDF
  - couverture : part des compétences demandées que l'étudiant possède
  - similarité TF-IDF + cosinus : proximité globale des deux profils, où une
    compétence rare parmi les offres pèse plus qu'une compétence courante
Chaque résultat est accompagné d'une explication (IA explicable) et des
compétences qui augmenteraient le plus le score.
"""

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from skills import display_labels, parse_skills

COVERAGE_WEIGHT = 0.5
SIMILARITY_WEIGHT = 0.5


def _fit(documents: list[str]):
    """Entraîne TF-IDF sur les textes de compétences. Renvoie None si aucun
    texte ne contient de compétence exploitable."""
    if not any(parse_skills(d) for d in documents):
        return None
    vectorizer = TfidfVectorizer(analyzer=parse_skills)
    vectorizer.fit(documents)
    return vectorizer


def _similarity(vectorizer, text_a: str, text_b: str) -> float:
    if vectorizer is None:
        return 0.0
    vectors = vectorizer.transform([text_a, text_b])
    return float(cosine_similarity(vectors[0:1], vectors[1:2])[0][0])


def _idf(vectorizer, skill: str) -> float:
    if vectorizer is None:
        return 1.0
    index = vectorizer.vocabulary_.get(skill)
    return float(vectorizer.idf_[index]) if index is not None else 1.0


def compute_score(vectorizer, student_text: str, required_text: str) -> dict:
    """Score d'un profil (compétences) face aux compétences demandées."""
    student = parse_skills(student_text)
    required = parse_skills(required_text)

    matched = [s for s in required if s in student]
    coverage = len(matched) / len(required) if required else 0.0
    similarity = _similarity(vectorizer, student_text, required_text)
    score = COVERAGE_WEIGHT * coverage + SIMILARITY_WEIGHT * similarity

    return {
        "score": round(score * 100, 2),
        "coverage": round(coverage * 100, 2),
        "similarity": round(similarity * 100, 2),
        "matched": matched,
        "missing": [s for s in required if s not in student],
    }


def explain(result: dict, labels: dict, vectorizer) -> list[str]:
    """Phrases qui justifient le score (IA explicable)."""
    matched, missing = result["matched"], result["missing"]
    total = len(matched) + len(missing)
    lines = [f"You have {len(matched)} of the {total} required skills ({result['coverage']:.0f}% coverage)."]

    if matched:
        # Les compétences rares (IDF élevé) ont le plus de poids dans TF-IDF
        key = sorted(matched, key=lambda s: -_idf(vectorizer, s))[:2]
        lines.append("Most valuable matches: " + ", ".join(labels.get(s, s) for s in key)
                     + " (rarer skills weigh more in TF-IDF).")
    if missing:
        lines.append("Missing: " + ", ".join(labels.get(s, s) for s in missing) + ".")
    else:
        lines.append("You have every required skill.")

    lines.append(f"Score = 50% coverage ({result['coverage']:.0f}%) + "
                 f"50% TF-IDF similarity ({result['similarity']:.0f}%).")
    return lines


def improvements(vectorizer, student_text: str, required_text: str,
                 result: dict, labels: dict, limit: int = 3) -> list[dict]:
    """Pour chaque compétence manquante : nouveau score si l'étudiant l'ajoutait."""
    gains = []
    for skill in result["missing"]:
        new = compute_score(vectorizer, f"{student_text}, {skill}", required_text)
        gains.append({
            "skill": labels.get(skill, skill),
            "newScore": new["score"],
            "gain": round(new["score"] - result["score"], 2),
        })
    gains.sort(key=lambda g: -g["gain"])
    return gains[:limit]


def match_internships(skills: str, internships: list[dict]) -> list[dict]:
    """Classe les stages pour un étudiant, du plus au moins pertinent."""
    if not internships:
        return []

    vectorizer = _fit([skills] + [i.get("requiredSkills", "") for i in internships])
    results = []

    for internship in internships:
        required_text = internship.get("requiredSkills", "")
        labels = display_labels(required_text)
        result = compute_score(vectorizer, skills, required_text)

        results.append({
            **internship,
            "score": result["score"],
            "coverage": result["coverage"],
            "similarity": result["similarity"],
            "matchedSkills": [labels.get(s, s) for s in result["matched"]],
            "missingSkills": [labels.get(s, s) for s in result["missing"]],
            "explanation": explain(result, labels, vectorizer),
            "improvements": improvements(vectorizer, skills, required_text, result, labels),
        })

    results.sort(key=lambda r: (-r["score"], str(r.get("title", "")).lower()))
    return results


def rank_candidates(required_skills: str, candidates: list[dict]) -> list[dict]:
    """Classe les candidats d'une offre (aide à la décision du recruteur)."""
    if not candidates:
        return []

    vectorizer = _fit([required_skills] + [c.get("skills", "") for c in candidates])
    labels = display_labels(required_skills)
    ranked = []

    for candidate in candidates:
        result = compute_score(vectorizer, candidate.get("skills", ""), required_skills)
        ranked.append({
            **candidate,
            "score": result["score"],
            "coverage": result["coverage"],
            "matchedSkills": [labels.get(s, s) for s in result["matched"]],
            "missingSkills": [labels.get(s, s) for s in result["missing"]],
            "explanation": explain(result, labels, vectorizer),
        })

    ranked.sort(key=lambda r: -r["score"])
    return ranked


def skill_gap(skills: str, internships: list[dict], limit: int = 6) -> list[dict]:
    """Compétences manquantes classées par impact : combien d'offres les
    demandent et de combien elles augmenteraient les scores au total."""
    if not internships:
        return []

    vectorizer = _fit([skills] + [i.get("requiredSkills", "") for i in internships])
    student = set(parse_skills(skills))
    gaps = {}

    for internship in internships:
        required_text = internship.get("requiredSkills", "")
        labels = display_labels(required_text)
        base = compute_score(vectorizer, skills, required_text)["score"]

        for skill in parse_skills(required_text):
            if skill in student:
                continue
            new = compute_score(vectorizer, f"{skills}, {skill}", required_text)["score"]
            entry = gaps.setdefault(skill, {"skill": labels.get(skill, skill), "offers": 0,
                                            "totalGain": 0.0, "examples": []})
            entry["offers"] += 1
            entry["totalGain"] += new - base
            if len(entry["examples"]) < 3:
                entry["examples"].append(internship.get("title", ""))

    ranked = sorted(gaps.values(), key=lambda g: (-g["totalGain"], -g["offers"]))
    for g in ranked:
        g["totalGain"] = round(g["totalGain"], 2)
    return ranked[:limit]
