-- ============================================================================
--  DONNÉES DE DÉMONSTRATION
--
--  Comptes de connexion (mot de passe commun : demo123) :
--    U-DEM  demandeur
--    U-ACH  acheteur
--    U-COM  finance
--    U-APP  directeur
--    U-MAG  magasinier
--
--  Ces insertions sont idempotentes : elles ne modifient pas un référentiel
--  déjà alimenté.
-- ============================================================================

INSERT INTO utilisateur (matricule, nom, role, actif) VALUES
    ('U-DEM', 'Rakoto Demandeur',   'DEMANDEUR',  TRUE),
    ('U-ACH', 'Rasoa Acheteuse',    'ACHETEUR',   TRUE),
    ('U-COM', 'Randria Finance',    'FINANCE',    TRUE),
    ('U-APP', 'Rabe Directeur',     'DIRECTEUR',  TRUE),
    ('U-MAG', 'Ravaka Magasinier',  'MAGASINIER', TRUE)
ON CONFLICT (matricule) DO NOTHING;

INSERT INTO centre_cout (code, libelle, budget_disponible) VALUES
    ('CC-FARINE',    'Achat farine',              50000000.00),
    ('CC-EMBALLAGE', 'Emballage et conditionnement', 8000000.00),
    ('CC-LOGISTIQUE','Logistique et transport',    5000000.00),
    ('CC-ADMIN',     'Administration générale',    2000000.00)
ON CONFLICT (code) DO NOTHING;

INSERT INTO article (reference, designation, type_farine, poids_sac_kg, unite_mesure, taux_tva, gestion_lot, actif) VALUES
    ('FARINE-T55-50', 'Sac de farine T55 - 50 kg',      'T55',      50.00, 'SAC', 20.00, TRUE, TRUE),
    ('FARINE-T45-25', 'Sac de farine T45 - 25 kg',      'T45',      25.00, 'SAC', 20.00, TRUE, TRUE),
    ('FARINE-T65-50', 'Sac de farine T65 - 50 kg',      'T65',      50.00, 'SAC', 20.00, TRUE, TRUE),
    ('FARINE-COMP-50','Sac de farine complète - 50 kg', 'Complète', 50.00, 'SAC', 20.00, TRUE, TRUE),
    ('SAC-EMB-25',    'Sac d''emballage 25 kg',         NULL,        0.10, 'UNITÉ', 20.00, FALSE, TRUE)
ON CONFLICT (reference) DO NOTHING;
