# Liste des modifications — version 3

## Espace étudiant
- Import du CV au format PDF (glisser-déposer ou sélection), vérifié côté navigateur et côté serveur.
- Extraction automatique des compétences du CV par le service Python (pypdf + dictionnaire de compétences).
- Validation des compétences détectées : sélection / désélection, ajout manuel, fusion ou remplacement du profil.
- Recommandations à partir du profil, avec filtres (recherche, entreprise, lieu, score minimum).
- Nouveau score de compatibilité : 50 % couverture des compétences + 50 % similarité TF-IDF.
- Explication de chaque score (« Why this score? ») et pistes d'amélioration (« Add Docker → 72 % »).
- Compétences manquantes et parcours d'apprentissage personnalisé avec ressources gratuites.
- Favoris, candidature avec message de motivation, historique et suivi, retrait d'une candidature en attente.
- Notifications (bienvenue, candidature acceptée / refusée).
- Assistant d'orientation professionnelle à base de règles (sans API payante).

## Espace recruteur (nouveau rôle)
- Inscription et connexion des entreprises, profil entreprise modifiable.
- Tableau de bord : indicateurs et graphique des candidatures par offre.
- Ajout, modification et suppression de ses propres offres uniquement.
- Candidatures reçues classées par l'IA, avec explication du classement.
- Profil et CV des candidats, uniquement s'ils ont postulé à une offre du recruteur.
- Acceptation / refus des candidatures (l'étudiant est notifié).

## Espace administrateur
- Tableau de bord enrichi : 8 indicateurs (KPI) et 4 graphiques Chart.js.
- Statistiques des compétences les plus demandées.
- Gestion des entreprises (activation, désactivation, suppression).
- Activation / désactivation de tous les comptes (sauf administrateur).
- Gestion des étudiants et des offres (fonctionnalités existantes conservées, intégrées au tableau de bord).
- Consultation de toutes les candidatures, historique d'activité.
- Export d'un rapport PDF (indicateurs, tableaux, graphiques).

## Intelligence artificielle (Python)
- Code découpé en modules : `skills.py`, `matching.py`, `cv_parser.py`, `learning.py`, `assistant.py`.
- Nouvelles routes : `/analyze-cv`, `/skill-gap`, `/rank-candidates`, `/assistant` ; `/match` enrichie.
- 15 tests automatisés (pytest).

## Design et interface
- Nouvelle page d'accueil, pages de connexion / inscription (onglets Étudiant / Entreprise).
- Sidebar pour chaque espace, barre du haut avec notifications.
- Mode clair / sombre (mémorisé), icônes Lucide, animations discrètes (désactivées si l'utilisateur le demande).
- Responsive : ordinateur, tablette, téléphone (menu latéral repliable).
- Messages de confirmation (toasts), fenêtres de confirmation avant suppression, erreurs affichées sous chaque champ.

## Sécurité et qualité
- Nouveau rôle RECRUITER dans le contrôle d'accès côté serveur ; un compte désactivé perd l'accès immédiatement.
- Vérification des droits dans les services (un recruteur ne voit que ses offres et ses candidats).
- CV : PDF uniquement, 5 Mo maximum, signature `%PDF` vérifiée, stockage hors du dossier public, accès contrôlé.
- Nouvelles erreurs gérées : 409 (doublon), 413 (fichier trop gros), JSON invalide.
- Suppression en cascade propre (candidatures, favoris, notifications, fichier CV).

## Base de données
- Nouvelles tables : `companies`, `applications`, `favorites`, `notifications`, `activity_logs`.
- Nouvelles colonnes : `users.company_id`, `users.active`, `users.created_at`, `students.cv_path`, `students.cv_uploaded_at`, `internships.description`, `internships.owner_id`, `internships.created_at`.
- Colonnes de compétences agrandies à 1000 caractères (fait automatiquement au démarrage).
- Les données existantes sont conservées.

## Livrables
- `database/schema.sql` mis à jour, collection Postman (62 requêtes), `requirements.txt` (ajout de pypdf), README, comptes de démonstration (étudiant, 2 recruteurs, administrateur), CV de démonstration.
