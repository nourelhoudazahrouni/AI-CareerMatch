# AI CareerMatch

Plateforme intelligente de recommandation de stages. L'étudiant importe son CV, l'IA en extrait les compétences, classe les offres par compatibilité en expliquant chaque score, et propose un parcours d'apprentissage. Les entreprises publient leurs offres et reçoivent les candidatures classées par l'IA. L'administrateur pilote la plateforme avec des indicateurs et des graphiques.

## Fonctionnalités

| Espace | Fonctionnalités |
|---|---|
| **Étudiant** | Import du CV (PDF) · extraction automatique des compétences · validation / modification des compétences détectées · recommandations classées · explication de chaque score · pistes pour améliorer le score · compétences manquantes · parcours d'apprentissage gratuit · favoris · candidatures et suivi · notifications · assistant d'orientation |
| **Recruteur** | Inscription entreprise · profil entreprise · tableau de bord · gestion de ses propres offres · candidatures reçues classées par l'IA · profil et CV des candidats (uniquement ceux qui ont postulé) · acceptation / refus · statistiques |
| **Administrateur** | Tableau de bord (KPI + graphiques Chart.js) · gestion des offres, étudiants, entreprises · activation / désactivation des comptes · consultation des candidatures · compétences les plus demandées · historique d'activité · export du rapport en PDF |
| **Interface** | Page d'accueil · sidebar pour chaque espace · icônes · animations · mode clair / sombre · responsive (ordinateur, tablette, téléphone) · messages de confirmation et d'erreur |
| **Sécurité** | Routes protégées par rôle côté serveur · vérification des droits dans les services · validation des formulaires · PDF uniquement, 5 Mo max, contenu vérifié · CV stockés hors du dossier public · mots de passe hachés (PBKDF2 + sel) · compte désactivé = accès coupé immédiatement |

## Technologies

| Technologie | Rôle |
|---|---|
| Java / Spring Boot (MVC) | Backend, API REST, site web |
| MySQL (XAMPP ou MySQL 8) | Base de données |
| Python / FastAPI | Service d'intelligence artificielle |
| scikit-learn (TF-IDF, similarité cosinus) | Calcul de compatibilité |
| pypdf | Lecture des CV PDF |
| HTML, CSS, JavaScript | Interface |
| Chart.js, jsPDF, Lucide | Graphiques, export PDF, icônes (fichiers inclus dans `static/vendor`, fonctionnent sans internet) |
| Postman | Tests des API |

Aucune API payante n'est utilisée : l'analyse de CV, la recommandation et l'assistant fonctionnent entièrement en local.

## Architecture

```
Navigateur (HTML / CSS / JS)
        │  fetch /api/...   (cookie de session)
        ▼
Spring Boot :8081  — contrôleurs → services → repositories ──► MySQL
        │                (AuthInterceptor : contrôle des rôles)
        │  REST : /match, /analyze-cv, /skill-gap, /rank-candidates, /assistant
        ▼
Service IA FastAPI :8000  (skills.py, matching.py, cv_parser.py, learning.py, assistant.py)
```

## Comptes de démonstration

Créés automatiquement au premier lancement (avec 10 offres, 3 étudiants, 2 entreprises et quelques candidatures) :

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | `admin@careermatch.com` | `admin123` |
| Étudiant | `sami.trabelsi@example.com` | `student123` |
| Recruteur (TechNova) | `recruiter@technova.com` | `recruiter123` |
| Recruteur (DataPulse) | `hr@datapulse.com` | `recruiter123` |

La page de connexion propose aussi ces comptes en un clic. Un CV de démonstration est fourni : `docs/demo/demo-cv-yasmine.pdf`.

## Installation (une seule fois)

1. **MySQL** démarré (XAMPP ou MySQL 8). La base `ai_careermatch` et les tables sont créées automatiquement.
2. **Mot de passe MySQL** : valeur par défaut dans `backend/src/main/resources/application.properties` (`spring.datasource.password=${DB_PASSWORD:...}`), ou variable d'environnement `DB_PASSWORD`.
3. **Bibliothèques Python** (dans le terminal VS Code, depuis le dossier du projet) :
   ```powershell
   python -m pip install -r ai-service\requirements.txt
   ```

## Lancement (à chaque fois, dans cet ordre)

1. MySQL démarré.
2. **Service IA** (terminal VS Code, laisser ouvert) :
   ```powershell
   python ai-service\main.py
   ```
   → `Uvicorn running on http://127.0.0.1:8000`
3. **Spring Boot** : `BackendApplication.java` → **Run** (ou `cd backend` puis `.\mvnw.cmd spring-boot:run`).
4. Ouvrir **http://localhost:8081** (si l'ancienne page s'affiche : `Ctrl + Shift + R`).

## Comment fonctionne l'IA

1. **Lecture du CV** (`cv_parser.py`) : pypdf extrait le texte du PDF.
2. **Détection des compétences** (`skills.py`) : dictionnaire d’environ 100 compétences + celles des offres en base, synonymes (`JS` = `JavaScript`), compétences spéciales (`C++`, `C#`, `Node.js`). Les lettres seules (`C`, `R`, `Go`) ne sont reconnues que dans une formulation explicite (« langage C ») pour éviter les erreurs.
3. **Score de compatibilité** (`matching.py`) :
   - **couverture** = part des compétences demandées que l'étudiant possède ;
   - **similarité TF-IDF + cosinus** = proximité globale des profils, une compétence rare pesant plus qu'une compétence courante ;
   - **score = 50 % couverture + 50 % similarité**.
4. **IA explicable** : chaque résultat indique les compétences possédées / manquantes, les correspondances les plus importantes et le détail du calcul.
5. **Amélioration du score** : pour chaque compétence manquante, nouveau score si l'étudiant l'ajoutait.
6. **Skill gap + parcours** (`learning.py`) : compétences manquantes classées par impact total sur les scores, avec ressources gratuites (documentation officielle, freeCodeCamp, vidéos).
7. **Classement des candidats** : même calcul, côté recruteur, pour comparer les candidats d'une offre (aide à la décision).
8. **Assistant** (`assistant.py`) : reconnaissance de l'intention par mots-clés (anglais et français) et réponse construite à partir du profil réel de l'étudiant.

## API REST (principales routes)

| Accès | Routes |
|---|---|
| Public | `POST /api/auth/register`, `/register-recruiter`, `/login`, `/logout` · `GET /api/auth/me` |
| Étudiant | `GET/PUT /api/profile` · `POST /api/profile/cv` · `GET /api/recommendations/me` · `GET /api/recommendations/me/learning-path` · `GET/POST/DELETE /api/favorites/{id}` · `POST /api/applications` · `GET /api/applications/me` · `DELETE /api/applications/{id}` · `POST /api/assistant` |
| Recruteur | `GET/PUT /api/recruiter/company` · `GET/POST/PUT/DELETE /api/recruiter/internships` · `GET /api/recruiter/applications` · `PUT /api/recruiter/applications/{id}/status` · `GET /api/recruiter/candidates/{id}` · `GET /api/recruiter/stats` |
| Admin | `GET /api/admin/stats`, `/charts`, `/users`, `/companies`, `/applications`, `/activity` · `PUT /api/admin/users/{id}/active` · `DELETE /api/admin/companies/{id}` · CRUD `/api/students`, `/api/internships` |
| Connecté | `GET /api/internships` · `GET /api/notifications` · `PUT /api/notifications/read-all` · `GET /api/cv/{studentId}` (droits vérifiés) |

Codes d'erreur : `400` données invalides (détail par champ) · `401` non connecté · `403` rôle insuffisant ou compte désactivé · `404` introuvable · `409` conflit (email déjà utilisé, candidature en double) · `413` fichier trop gros · `503` service IA arrêté.

## Tests

- **Postman** : importer `postman/AI-CareerMatch.postman_collection.json`, puis **Run collection**. 62 requêtes : sécurité, admin, espace étudiant (dont import du CV), espace recruteur, nettoyage, service IA. Pour l'import du CV : *Settings → General → Working directory* = dossier `AI-CareerMatch-Final`.
- **Service IA** : `cd ai-service` puis `python -m pytest` (15 tests : détection de compétences, scores, explications, parcours, candidats, CV PDF, assistant).

## Structure du projet

```
AI-CareerMatch-Final/
├── backend/src/main/java/com/careermatch/
│   ├── model/          Entités : Student, Internship, User, Company, Application, Favorite, Notification, ActivityLog
│   ├── repository/     Accès aux données (Spring Data JPA)
│   ├── service/        Logique métier : Auth, StudentSpace, Recruiter, Admin, Cv, AiClient...
│   ├── controller/     API REST
│   ├── security/       Contrôle d'accès par rôle, session, hachage des mots de passe
│   ├── dto/            Données échangées (formulaires, vues JSON, service IA)
│   ├── exception/      Messages d'erreur JSON
│   └── config/         Données de démonstration, configuration web
├── backend/src/main/resources/static/
│   ├── index.html, login.html, register.html
│   ├── student.html, recruiter.html, admin.html     Un fichier par espace
│   ├── css/style.css   Design (thèmes clair / sombre, responsive)
│   ├── js/             common.js (partagé), charts.js, un script par page
│   └── vendor/         Chart.js, jsPDF, Lucide (hors ligne)
├── ai-service/         main.py (API), skills.py, matching.py, cv_parser.py, learning.py, assistant.py, tests
├── database/schema.sql Modèle de données complet
├── postman/            Collection de tests
└── docs/               Avancement, liste des modifications, CV de démonstration
```

Les CV importés sont enregistrés dans `backend/uploads/cv/` (exclu de Git).

## Auteur

Akrem Ben Mansour

## Démarrage rapide (Windows)

1. Démarrer **MySQL** dans XAMPP.
2. Double-cliquer sur `start-all.bat` à la racine du projet.
   - il arrête les anciennes instances (ports 8081 et 8000) ;
   - il ouvre une fenêtre pour le service IA (`start-ai.bat`) et une pour Spring Boot (`start-backend.bat`) ;
   - il ouvre http://localhost:8081 après environ 35 secondes.
