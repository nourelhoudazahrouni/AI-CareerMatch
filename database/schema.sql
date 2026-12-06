-- =========================================================
-- AI CareerMatch - Script de création de la base MySQL (version 3)
-- Facultatif : Spring Boot crée la base et toutes les tables au démarrage
-- (createDatabaseIfNotExist + ddl-auto=update) et ajoute les données
-- et comptes de démonstration. Ce script sert de référence (modèle de
-- données) ou pour une installation manuelle via phpMyAdmin.
-- =========================================================

CREATE DATABASE IF NOT EXISTS ai_careermatch
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ai_careermatch;

-- Étudiants (profil + compétences + CV)
CREATE TABLE IF NOT EXISTS students (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    firstname       VARCHAR(255)  NOT NULL,
    lastname        VARCHAR(255)  NOT NULL,
    email           VARCHAR(255)  NOT NULL,
    skills          VARCHAR(1000) NOT NULL,
    cv_path         VARCHAR(255)  NULL,      -- chemin du PDF sur le serveur (dossier uploads/cv)
    cv_uploaded_at  DATETIME(6)   NULL,
    PRIMARY KEY (id)
);

-- Entreprises (une par compte recruteur)
CREATE TABLE IF NOT EXISTS companies (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(255)  NOT NULL,
    sector       VARCHAR(255)  NULL,
    location     VARCHAR(255)  NULL,
    website      VARCHAR(255)  NULL,
    description  VARCHAR(1000) NULL,
    PRIMARY KEY (id)
);

-- Comptes de connexion : STUDENT (lié à students), RECRUITER (lié à companies), ADMIN
CREATE TABLE IF NOT EXISTS users (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,   -- PBKDF2 + sel, jamais le mot de passe en clair
    role           VARCHAR(20)  NOT NULL,
    student_id     BIGINT       NULL,
    company_id     BIGINT       NULL,
    active         BIT          NULL,       -- NULL ou 1 = actif, 0 = désactivé par l'admin
    created_at     DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    CONSTRAINT fk_users_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_users_company FOREIGN KEY (company_id) REFERENCES companies (id)
);

-- Offres de stage (owner_id = recruteur propriétaire, NULL si créée par l'admin)
CREATE TABLE IF NOT EXISTS internships (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    title            VARCHAR(255)  NOT NULL,
    company          VARCHAR(255)  NOT NULL,
    location         VARCHAR(255)  NOT NULL,
    required_skills  VARCHAR(1000) NOT NULL,
    description      VARCHAR(2000) NULL,
    owner_id         BIGINT        NULL,
    created_at       DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_internships_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

-- Candidatures
CREATE TABLE IF NOT EXISTS applications (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    student_id     BIGINT        NOT NULL,
    internship_id  BIGINT        NOT NULL,
    status         VARCHAR(20)   NULL,      -- PENDING, ACCEPTED, REJECTED
    score          DOUBLE        NULL,      -- compatibilité au moment de la candidature
    message        VARCHAR(1000) NULL,
    created_at     DATETIME(6)   NULL,
    updated_at     DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_applications_internship FOREIGN KEY (internship_id) REFERENCES internships (id)
);

-- Favoris
CREATE TABLE IF NOT EXISTS favorites (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    student_id     BIGINT      NOT NULL,
    internship_id  BIGINT      NOT NULL,
    created_at     DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_favorites_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_favorites_internship FOREIGN KEY (internship_id) REFERENCES internships (id)
);

-- Notifications
CREATE TABLE IF NOT EXISTS notifications (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    message     VARCHAR(500) NULL,
    seen        BIT          NULL,
    created_at  DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id)
);

-- Historique d'activité (tableau de bord admin)
CREATE TABLE IF NOT EXISTS activity_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    actor       VARCHAR(255) NULL,
    action      VARCHAR(255) NULL,
    details     VARCHAR(500) NULL,
    created_at  DATETIME(6)  NULL,
    PRIMARY KEY (id)
);

-- Mise à niveau d'une base créée par une version précédente
ALTER TABLE students MODIFY skills VARCHAR(1000) NOT NULL;
ALTER TABLE internships MODIFY required_skills VARCHAR(1000) NOT NULL;

-- Exemple de données (les comptes de démonstration sont créés par Spring Boot,
-- car les mots de passe doivent être hachés)
INSERT INTO internships (title, company, location, required_skills, created_at) VALUES
    ('Java Backend Developer Intern', 'TechNova', 'Tunis', 'Java, Spring Boot, MySQL, REST API, Git', NOW()),
    ('Data Analyst Intern', 'DataPulse', 'Tunis', 'Python, SQL, Power BI, Excel', NOW());
