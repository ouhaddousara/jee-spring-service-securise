-- V1: schema for profile and right management (MySQL 8, InnoDB, utf8mb4).

CREATE TABLE droit (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_droit_code UNIQUE (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE profil (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    nom         VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_profil_nom UNIQUE (nom)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE utilisateur (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(150) NOT NULL,
    mot_de_passe  VARCHAR(100) NOT NULL,
    actif         BOOLEAN      NOT NULL DEFAULT TRUE,
    date_creation DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_utilisateur_username UNIQUE (username),
    CONSTRAINT uk_utilisateur_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE profil_droit (
    profil_id BIGINT NOT NULL,
    droit_id  BIGINT NOT NULL,
    PRIMARY KEY (profil_id, droit_id),
    CONSTRAINT fk_profil_droit_profil FOREIGN KEY (profil_id) REFERENCES profil (id),
    CONSTRAINT fk_profil_droit_droit  FOREIGN KEY (droit_id)  REFERENCES droit (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE utilisateur_profil (
    utilisateur_id BIGINT NOT NULL,
    profil_id      BIGINT NOT NULL,
    PRIMARY KEY (utilisateur_id, profil_id),
    CONSTRAINT fk_utilisateur_profil_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_utilisateur_profil_profil      FOREIGN KEY (profil_id)      REFERENCES profil (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
