"""
Assistant d'orientation professionnelle (sans API payante).

Fonctionnement à base de règles : on reconnaît l'intention du message par
mots-clés (anglais et français), puis on répond à partir du profil réel de
l'étudiant (ses compétences, ses meilleurs stages, ses compétences manquantes).
"""

import re

from learning import resources_for
from matching import match_internships, skill_gap
from skills import detect_skills, normalize_skill, parse_skills

INTENTS = {
    "greeting": ["hello", "hi", "hey", "bonjour", "salut", "bonsoir"],
    "thanks": ["thank", "thanks", "merci"],
    "recommend": ["internship", "stage", "offer", "offre", "recommend", "best match",
                  "which", "quel", "match"],
    "improve": ["improve", "increase", "améliorer", "ameliorer", "augmenter", "boost", "score"],
    "learn": ["learn", "apprendre", "missing", "manque", "gap", "formation", "course",
              "cours", "train", "skill"],
    "cv": ["cv", "resume", "résumé", "curriculum"],
    "interview": ["interview", "entretien"],
    "apply": ["apply", "postuler", "candidature", "application", "candidater"],
}

SUGGESTIONS = [
    "Which internships fit me best?",
    "Which skills should I learn?",
    "How can I improve my score?",
    "How do I prepare for an interview?",
]


def detect_intent(message: str) -> str:
    text = message.lower()
    # Ordre de priorité : la question la plus précise l'emporte
    for intent in ["improve", "learn", "cv", "interview", "apply", "recommend", "thanks", "greeting"]:
        if any(re.search(r"\b" + re.escape(word), text) for word in INTENTS[intent]):
            return intent
    return "help"


def answer(message: str, name: str, skills: str, internships: list[dict]) -> dict:
    """Construit la réponse de l'assistant."""
    first_name = (name or "").split(" ")[0] or "there"
    known = [i.get("requiredSkills", "") for i in internships]
    vocabulary = [s for text in known for s in text.split(",") if s.strip()]

    # Question sur une compétence précise ("What about Docker?")
    asked = [s for s in detect_skills(message, vocabulary)]
    if asked:
        return {"reply": _about_skill(asked[0], skills, internships), "suggestions": SUGGESTIONS}

    intent = detect_intent(message)
    matches = match_internships(skills, internships) if internships else []
    top = [m for m in matches if m["score"] > 0][:3]

    if intent == "greeting":
        reply = (f"Hello {first_name}! I'm your career assistant. I can tell you which internships "
                 "fit your profile, which skills to learn next, and how to improve your scores.")

    elif intent == "thanks":
        reply = "You're welcome! Keep your skills up to date and check your recommendations regularly."

    elif intent == "recommend":
        if not top:
            reply = ("None of the current offers share your skills yet. Add more skills to your profile "
                     "or upload your CV so I can detect them.")
        else:
            lines = [f"• {m['title']} at {m['company']} — {m['score']:.0f}% match" for m in top]
            reply = "Your best matches right now:\n" + "\n".join(lines) + \
                    f"\nThe first one covers {top[0]['coverage']:.0f}% of its required skills."

    elif intent in ("learn", "improve"):
        gaps = skill_gap(skills, internships, limit=3)
        if not gaps:
            reply = "You already have every skill the current offers ask for. Great profile!"
        else:
            lines = [f"• {g['skill']} — required by {g['offers']} offer(s), +{g['totalGain']:.0f} points in total"
                     for g in gaps]
            reply = ("These skills would raise your scores the most:\n" + "\n".join(lines) +
                     "\nOpen the Learning path section for free resources for each one.")
            if intent == "improve" and top and top[0].get("improvements"):
                best = top[0]["improvements"][0]
                reply += (f"\nFor example, adding {best['skill']} would take “{top[0]['title']}” "
                          f"from {top[0]['score']:.0f}% to {best['newScore']:.0f}%.")

    elif intent == "cv":
        reply = ("Upload your CV as a PDF in My profile: I extract the skills automatically, then you "
                 "check and validate them. Tips: list your skills clearly (one section), name the tools "
                 "you used in each project, and keep it to 1–2 pages.")

    elif intent == "interview":
        reply = ("To prepare: 1) re-read the offer and the required skills, 2) prepare one concrete "
                 "project example for each skill you have, 3) be honest about missing skills and say how "
                 "you are learning them, 4) prepare two questions about the team and the tasks.")

    elif intent == "apply":
        reply = ("Open Recommendations, choose an offer and click Apply. You can follow every application "
                 "and its status (pending, accepted, refused) in My applications, and you get a notification "
                 "when the recruiter answers.")
        if top:
            reply += f"\nA good first choice: {top[0]['title']} ({top[0]['score']:.0f}% match)."

    else:
        reply = ("I can help with: your best internship matches, the skills to learn next, improving your "
                 "score, your CV, applications and interview preparation. Try one of the suggestions below.")

    return {"reply": reply, "suggestions": SUGGESTIONS}


def _about_skill(skill: str, skills: str, internships: list[dict]) -> str:
    key = normalize_skill(skill)
    has_it = key in parse_skills(skills)
    offers = [i for i in internships if key in parse_skills(i.get("requiredSkills", ""))]

    if has_it:
        text = f"You already have {skill}. "
    else:
        text = f"You don't list {skill} yet. "

    if offers:
        titles = ", ".join(o.get("title", "") for o in offers[:3])
        text += f"It is required by {len(offers)} offer(s), for example: {titles}."
    else:
        text += "No current offer requires it."

    if not has_it:
        resource = resources_for(skill)[0]
        text += f"\nStart here: {resource['title']} — {resource['url']}"
    return text
