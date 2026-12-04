-- V2: reference data. No user and no password here: accounts are created at
-- startup from environment variables (see BootstrapUtilisateurs).

INSERT INTO droit (code, description) VALUES
    ('USER_READ',    'Consulter les utilisateurs'),
    ('USER_WRITE',   'Creer et modifier les utilisateurs'),
    ('PROFIL_READ',  'Consulter les profils'),
    ('PROFIL_WRITE', 'Creer, modifier et supprimer les profils'),
    ('DROIT_READ',   'Consulter les droits');

INSERT INTO profil (nom, description) VALUES
    ('ADMIN',        'Administrateur : tous les droits'),
    ('GESTIONNAIRE', 'Gere les utilisateurs, consulte profils et droits'),
    ('LECTEUR',      'Consultation des utilisateurs et des profils');

-- ADMIN: every right.
INSERT INTO profil_droit (profil_id, droit_id)
SELECT p.id, d.id FROM profil p CROSS JOIN droit d WHERE p.nom = 'ADMIN';

-- GESTIONNAIRE: manage users, read profiles and rights.
INSERT INTO profil_droit (profil_id, droit_id)
SELECT p.id, d.id FROM profil p JOIN droit d
    ON d.code IN ('USER_READ', 'USER_WRITE', 'PROFIL_READ', 'DROIT_READ')
WHERE p.nom = 'GESTIONNAIRE';

-- LECTEUR: read-only.
INSERT INTO profil_droit (profil_id, droit_id)
SELECT p.id, d.id FROM profil p JOIN droit d
    ON d.code IN ('USER_READ', 'PROFIL_READ')
WHERE p.nom = 'LECTEUR';
