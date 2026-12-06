"""
AI CareerMatch - Service d'intelligence artificielle (FastAPI, port 8000).

Routes :
  POST /match            classement des stages pour un étudiant (+ explications)
  POST /analyze-cv       extraction des compétences d'un CV PDF
  POST /skill-gap        compétences manquantes + parcours d'apprentissage
  POST /rank-candidates  classement des candidats d'une offre (recruteur)
  POST /assistant        assistant d'orientation professionnelle
Les modules skills, matching, cv_parser, learning et assistant contiennent la logique.
"""

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

from assistant import answer
from cv_parser import CvError, analyze_cv
from learning import learning_path
from matching import match_internships, rank_candidates, skill_gap

app = FastAPI(title="AI CareerMatch Service", version="3.0")


class Internship(BaseModel):
    id: int
    title: str = ""
    company: str = ""
    location: str = ""
    requiredSkills: str = ""


class MatchRequest(BaseModel):
    skills: str
    internships: list[Internship]


class CvRequest(BaseModel):
    filename: str = "cv.pdf"
    contentBase64: str
    knownSkills: list[str] = []


class Candidate(BaseModel):
    id: int
    name: str = ""
    skills: str = ""


class RankRequest(BaseModel):
    requiredSkills: str
    candidates: list[Candidate]


class AssistantRequest(BaseModel):
    message: str
    name: str = ""
    skills: str = ""
    internships: list[Internship] = []


def _dicts(internships: list[Internship]) -> list[dict]:
    return [i.model_dump() for i in internships]


@app.get("/")
def home():
    return {"message": "AI CareerMatch AI Service is running"}


@app.get("/health")
def health():
    return {"status": "UP"}


@app.post("/match")
def match(request: MatchRequest):
    return match_internships(request.skills, _dicts(request.internships))


@app.post("/analyze-cv")
def analyze(request: CvRequest):
    try:
        return analyze_cv(request.contentBase64, request.knownSkills)
    except CvError as error:
        raise HTTPException(status_code=400, detail=str(error))


@app.post("/skill-gap")
def gap(request: MatchRequest):
    gaps = skill_gap(request.skills, _dicts(request.internships))
    return {"path": learning_path(gaps)}


@app.post("/rank-candidates")
def rank(request: RankRequest):
    return rank_candidates(request.requiredSkills, [c.model_dump() for c in request.candidates])


@app.post("/assistant")
def chat(request: AssistantRequest):
    return answer(request.message, request.name, request.skills, _dicts(request.internships))


# Lancement direct : bouton Run de VS Code ou "python main.py"
if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="127.0.0.1", port=8000)
