"""
Analyse automatique d'un CV au format PDF :
extraction du texte (pypdf) puis détection des compétences.
"""

import base64
import binascii
import io

from pypdf import PdfReader
from pypdf.errors import PdfReadError

from skills import detect_skills

MAX_PDF_BYTES = 5 * 1024 * 1024  # 5 Mo


class CvError(ValueError):
    """Fichier invalide (pas un PDF, trop gros, illisible)."""


def read_pdf_text(content: bytes) -> tuple[str, int]:
    """Renvoie (texte, nombre de pages)."""
    if len(content) > MAX_PDF_BYTES:
        raise CvError("The PDF is larger than 5 MB")
    if not content.startswith(b"%PDF"):
        raise CvError("The file is not a valid PDF")

    try:
        reader = PdfReader(io.BytesIO(content))
        pages = [page.extract_text() or "" for page in reader.pages]
    except (PdfReadError, ValueError, KeyError) as exc:
        raise CvError("The PDF could not be read") from exc

    return "\n".join(pages), len(pages)


def analyze_cv(content_base64: str, known_skills: list[str] | None = None) -> dict:
    """Décode le PDF reçu en base64, extrait le texte et les compétences."""
    try:
        content = base64.b64decode(content_base64, validate=True)
    except (binascii.Error, ValueError) as exc:
        raise CvError("Invalid file encoding") from exc

    text, pages = read_pdf_text(content)
    words = len(text.split())

    if words == 0:
        raise CvError("No text found in the PDF (a scanned image cannot be read)")

    skills = detect_skills(text, known_skills)
    preview = " ".join(text.split())[:400]

    return {"skills": skills, "pages": pages, "wordCount": words, "textPreview": preview}
