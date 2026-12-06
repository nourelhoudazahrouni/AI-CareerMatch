"""Tests du service IA (lancer avec : pytest)."""

import base64
from pathlib import Path

from fastapi.testclient import TestClient

from main import app
from skills import detect_skills, parse_skills

client = TestClient(app)
DEMO_CV = Path(__file__).resolve().parent.parent / "docs" / "demo" / "demo-cv-yasmine.pdf"


def internship(id, title, skills):
    return {"id": id, "title": title, "company": "TestCorp", "location": "Tunis", "requiredSkills": skills}


OFFERS = [
    internship(1, "Designer", "Figma, Photoshop"),
    internship(2, "Backend Java", "Java, Spring Boot, SQL"),
    internship(3, "Data", "Python, SQL"),
]


# ---------- Compétences ----------

def test_parse_skills_garde_les_competences_entieres():
    assert parse_skills("Java, Spring Boot, C++, C#, R") == ["java", "spring boot", "c++", "c#", "r"]


def test_parse_skills_synonymes_et_doublons():
    assert parse_skills("JS; javascript | NodeJS\nnode") == ["javascript", "node.js"]


def test_detection_dans_un_texte_libre():
    found = detect_skills("Projets en Java avec Spring Boot, base MySQL. Notions de C++ et Node.js.")
    assert {"Java", "Spring Boot", "MySQL", "C++", "Node.js"} <= set(found)
    assert "Spring" not in found


def test_lettres_seules_non_detectees_par_erreur():
    found = detect_skills("I go to the gym. R&D team. Plan C.")
    assert "Go" not in found and "R" not in found and "C" not in found


# ---------- Classement ----------

def test_classement_et_score():
    results = client.post("/match", json={"skills": "Java, Spring Boot, SQL", "internships": OFFERS}).json()
    assert [r["id"] for r in results] == [2, 3, 1]
    assert results[0]["score"] == 100.0
    assert results[2]["score"] == 0.0


def test_explication_et_ameliorations():
    result = client.post("/match", json={"skills": "python", "internships": [OFFERS[2]]}).json()[0]
    assert result["matchedSkills"] == ["Python"] and result["missingSkills"] == ["SQL"]
    assert result["coverage"] == 50.0
    assert any("1 of the 2" in line for line in result["explanation"])
    assert result["improvements"][0]["skill"] == "SQL"
    assert result["improvements"][0]["newScore"] == 100.0


def test_java_ne_correspond_pas_a_javascript():
    result = client.post("/match", json={"skills": "Java", "internships": [internship(1, "Front", "JavaScript")]}).json()
    assert result[0]["score"] == 0.0


def test_liste_vide():
    assert client.post("/match", json={"skills": "Java", "internships": []}).json() == []


# ---------- Skill gap / parcours ----------

def test_skill_gap_trie_par_impact():
    path = client.post("/skill-gap", json={"skills": "Python", "internships": OFFERS}).json()["path"]
    assert path[0]["skill"] == "SQL"
    assert path[0]["offers"] == 2
    assert path[0]["step"] == 1 and path[0]["resources"]


# ---------- Candidats ----------

def test_classement_des_candidats():
    ranked = client.post("/rank-candidates", json={
        "requiredSkills": "Java, Spring Boot, SQL",
        "candidates": [{"id": 1, "name": "A", "skills": "Python"},
                       {"id": 2, "name": "B", "skills": "Java, SQL"}],
    }).json()
    assert [c["id"] for c in ranked] == [2, 1]
    assert ranked[0]["matchedSkills"] == ["Java", "SQL"]


# ---------- CV ----------

def test_analyse_du_cv_de_demonstration():
    content = base64.b64encode(DEMO_CV.read_bytes()).decode()
    result = client.post("/analyze-cv", json={"contentBase64": content, "knownSkills": ["Data Warehouse"]}).json()
    assert {"Python", "SQL", "Power BI", "Excel", "Pandas", "Talend", "Data Warehouse"} <= set(result["skills"])
    assert result["pages"] == 1


def test_fichier_qui_n_est_pas_un_pdf():
    content = base64.b64encode(b"hello, not a pdf").decode()
    response = client.post("/analyze-cv", json={"contentBase64": content})
    assert response.status_code == 400


# ---------- Assistant ----------

def test_assistant_recommandations():
    reply = client.post("/assistant", json={"message": "Which internships fit me best?", "name": "Sami Trabelsi",
                                            "skills": "Java, SQL", "internships": OFFERS}).json()
    assert "Backend Java" in reply["reply"]


def test_assistant_competence_precise():
    reply = client.post("/assistant", json={"message": "What about Spring Boot?", "skills": "Java",
                                            "internships": OFFERS}).json()["reply"]
    assert "Spring Boot" in reply and "1 offer" in reply


def test_assistant_competences_a_apprendre():
    reply = client.post("/assistant", json={"message": "Quelles compétences apprendre ?", "skills": "Python",
                                            "internships": OFFERS}).json()["reply"]
    assert "SQL" in reply
