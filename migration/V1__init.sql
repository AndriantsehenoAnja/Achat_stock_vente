CREATE DATABASE achat_tovo; 
\c achat_tovo;
-- ============================================================================
-- 1. RÉFÉRENTIELS (ARTICLES, FOURNISSEURS, DÉPÔTS, UTILISATEURS)
-- ============================================================================

CREATE TABLE utilisateur (
    id SERIAL PRIMARY KEY,
    matricule VARCHAR(30) UNIQUE NOT NULL,
    nom VARCHAR(100) NOT NULL,
    role VARCHAR(30) NOT NULL, -- 'DEMANDEUR', 'ACHETEUR', 'FINANCE', 'MAGASINIER', 'DIRECTEUR'
    actif BOOLEAN DEFAULT TRUE
);

CREATE TABLE centre_cout (
    id SERIAL PRIMARY KEY,
    code VARCHAR(20) UNIQUE NOT NULL,
    libelle VARCHAR(100) NOT NULL,
    budget_disponible NUMERIC(15, 2) NOT NULL DEFAULT 0
);

CREATE TABLE fournisseur (
    id SERIAL PRIMARY KEY,
    code VARCHAR(30) UNIQUE NOT NULL,
    raison_sociale VARCHAR(150) NOT NULL,
    nif VARCHAR(50),
    stat VARCHAR(50),
    delai_livraison_jours INT DEFAULT 3,
    conditions_paiement VARCHAR(100), -- ex: '30 jours fin de mois', 'Comptant'
    tolerance_qte_pct NUMERIC(5, 2) DEFAULT 0.00,  -- Pour 3-way match
    tolerance_prix_pct NUMERIC(5, 2) DEFAULT 0.00, -- Pour 3-way match
    actif BOOLEAN DEFAULT TRUE
);

CREATE TABLE depot (
    id SERIAL PRIMARY KEY,
    code VARCHAR(20) UNIQUE NOT NULL,
    nom VARCHAR(100) NOT NULL,
    est_quarantaine BOOLEAN DEFAULT FALSE -- TRUE pour zone de contrôle/quarantaine
);

CREATE TABLE article (
    id SERIAL PRIMARY KEY,
    reference VARCHAR(50) UNIQUE NOT NULL,
    designation VARCHAR(150) NOT NULL, -- ex: 'Sac de farine T55 - 50 kg'
    type_farine VARCHAR(30),           -- ex: 'T45', 'T55', 'T65', 'Complète'
    poids_sac_kg NUMERIC(8, 2) NOT NULL,
    unite_mesure VARCHAR(20) DEFAULT 'SAC',
    taux_tva NUMERIC(5, 2) DEFAULT 20.00,
    gestion_lot BOOLEAN DEFAULT TRUE,  -- Recommandé pour DLC/DLUO farine
    actif BOOLEAN DEFAULT TRUE
);

-- ============================================================================
-- 2. DEMANDE D'ACHAT (DA) & PRO-FORMAS FOURNISSEURS
-- ============================================================================

CREATE TABLE demande_achat (
    id SERIAL PRIMARY KEY,
    numero VARCHAR(30) UNIQUE NOT NULL, -- ex: DA-2026-0001
    demandeur_id INT NOT NULL REFERENCES utilisateur(id),
    centre_cout_id INT NOT NULL REFERENCES centre_cout(id),
    date_demande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_souhaitee DATE NOT NULL,
    justification TEXT NOT NULL,
    budget_verifie BOOLEAN DEFAULT FALSE,
    statut VARCHAR(30) NOT NULL DEFAULT 'BROUILLON'
        CHECK (statut IN ('BROUILLON', 'SOUMIS', 'APPROUVE', 'REJETE', 'COMMANDE')),
    motif_rejet TEXT
);

CREATE TABLE demande_achat_ligne (
    id SERIAL PRIMARY KEY,
    demande_achat_id INT NOT NULL REFERENCES demande_achat(id) ON DELETE CASCADE,
    article_id INT NOT NULL REFERENCES article(id),
    quantite_demandee NUMERIC(12, 2) NOT NULL CHECK (quantite_demandee > 0),
    prix_estime_unitaire NUMERIC(15, 2)
);

CREATE TABLE proforma_fournisseur (
    id SERIAL PRIMARY KEY,
    numero_proforma VARCHAR(50) NOT NULL,
    demande_achat_id INT NOT NULL REFERENCES demande_achat(id),
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    date_proforma DATE NOT NULL,
    delai_annonce_jours INT,
    conditions TEXT,
    est_retenue BOOLEAN DEFAULT FALSE
);

CREATE TABLE proforma_fournisseur_ligne (
    id SERIAL PRIMARY KEY,
    proforma_id INT NOT NULL REFERENCES proforma_fournisseur(id) ON DELETE CASCADE,
    article_id INT NOT NULL REFERENCES article(id),
    quantite NUMERIC(12, 2) NOT NULL,
    prix_unitaire_ht NUMERIC(15, 2) NOT NULL,
    taux_tva NUMERIC(5, 2) DEFAULT 20.00
);

-- ============================================================================
-- 3. WORKFLOW D'APPROBATION CONFIGURABLE (SLIDE 5)
-- ============================================================================

CREATE TABLE approval_rule (
    id SERIAL PRIMARY KEY,
    type_document VARCHAR(30) NOT NULL, -- 'DA', 'BC', 'FACTURE_EXCEPTION'
    niveau INT NOT NULL,                -- 1 (N1), 2 (N2), 3 (N3)
    montant_min NUMERIC(15, 2) NOT NULL DEFAULT 0,
    montant_max NUMERIC(15, 2),         -- NULL = sans plafond
    role_approbateur VARCHAR(30) NOT NULL,
    cumulatif BOOLEAN DEFAULT TRUE
);

CREATE TABLE approval_step (
    id SERIAL PRIMARY KEY,
    type_document VARCHAR(30) NOT NULL, -- 'DA', 'BC', 'FACTURE_EXCEPTION'
    document_id INT NOT NULL,
    level INT NOT NULL,
    approver_id INT REFERENCES utilisateur(id),
    decision VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE'
        CHECK (decision IN ('EN_ATTENTE', 'APPROUVE', 'REJETE')),
    commentaire TEXT,
    decided_at TIMESTAMP
);

-- ============================================================================
-- 4. BON DE COMMANDE FOURNISSEUR (BC) & AVENANTS
-- ============================================================================

CREATE TABLE bon_commande (
    id SERIAL PRIMARY KEY,
    numero VARCHAR(30) UNIQUE NOT NULL, -- ex: BC-2026-0001
    version INT NOT NULL DEFAULT 1,     -- Gestion des avenants après approbation
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    acheteur_id INT NOT NULL REFERENCES utilisateur(id),
    date_commande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_livraison_prevue DATE,
    conditions_paiement VARCHAR(100),
    statut VARCHAR(30) NOT NULL DEFAULT 'BROUILLON'
        CHECK (statut IN ('BROUILLON', 'SOUMIS', 'APPROUVE', 'PARTIELLEMENT_RECU', 'CLOTURE', 'ANNULE')),
    montant_total_ht NUMERIC(15, 2) DEFAULT 0,
    montant_total_tva NUMERIC(15, 2) DEFAULT 0,
    montant_total_ttc NUMERIC(15, 2) DEFAULT 0
);

CREATE TABLE bon_commande_ligne (
    id SERIAL PRIMARY KEY,
    bon_commande_id INT NOT NULL REFERENCES bon_commande(id) ON DELETE CASCADE,
    demande_achat_ligne_id INT REFERENCES demande_achat_ligne(id), -- Traçabilité d'origine
    article_id INT NOT NULL REFERENCES article(id),
    quantite_commandee NUMERIC(12, 2) NOT NULL CHECK (quantite_commandee > 0),
    quantite_recue_acceptee NUMERIC(12, 2) NOT NULL DEFAULT 0,
    quantite_facturee NUMERIC(12, 2) NOT NULL DEFAULT 0,
    prix_unitaire_ht NUMERIC(15, 2) NOT NULL,
    taux_tva NUMERIC(5, 2) NOT NULL DEFAULT 20.00
);

-- ============================================================================
-- 5. RÉCEPTION PARTIELLE, CONTRÔLE QUALITÉ & STOCK (SLIDE 3)
-- ============================================================================

CREATE TABLE reception (
    id SERIAL PRIMARY KEY,
    numero VARCHAR(30) UNIQUE NOT NULL, -- ex: REC-2026-0001
    bon_commande_id INT NOT NULL REFERENCES bon_commande(id),
    numero_bl_fournisseur VARCHAR(50) NOT NULL, -- Bon de Livraison fournisseur
    magasinier_id INT NOT NULL REFERENCES utilisateur(id),
    date_reception TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON'
        CHECK (statut IN ('BROUILLON', 'VALIDEE')) -- Validée = augmente le stock 1 seule fois
);

CREATE TABLE receipt_line (
    id SERIAL PRIMARY KEY,
    reception_id INT NOT NULL REFERENCES reception(id) ON DELETE CASCADE,
    purchase_order_line_id INT NOT NULL REFERENCES bon_commande_ligne(id),
    article_id INT NOT NULL REFERENCES article(id),
    depot_destination_id INT NOT NULL REFERENCES depot(id),
    numero_lot VARCHAR(50),             -- Lot de mouture du sac de farine
    date_peremption DATE,               -- DLUO de la farine
    quantite_recue NUMERIC(12, 2) NOT NULL CHECK (quantite_recue >= 0),
    quantite_acceptee NUMERIC(12, 2) NOT NULL CHECK (quantite_acceptee >= 0),
    quantite_refusee NUMERIC(12, 2) NOT NULL CHECK (quantite_refusee >= 0),
    motif_refus TEXT,                   -- ex: 'Sacs déchirés ou humides'
    CONSTRAINT chk_qte_reception CHECK (quantite_recue = quantite_acceptee + quantite_refusee)
);

CREATE TABLE mouvement_stock (
    id SERIAL PRIMARY KEY,
    article_id INT NOT NULL REFERENCES article(id),
    depot_id INT NOT NULL REFERENCES depot(id),
    numero_lot VARCHAR(50),
    type_mouvement VARCHAR(30) NOT NULL
        CHECK (type_mouvement IN ('ENTREE_ACHAT', 'RETOUR_FOURNISSEUR', 'TRANSFERT', 'VENTE', 'AJUSTEMENT')),
    quantite NUMERIC(12, 2) NOT NULL,
    cout_unitaire_ht NUMERIC(15, 2) NOT NULL,
    document_origine_type VARCHAR(30) NOT NULL, -- ex: 'RECEPTION', 'RETOUR_FOURNISSEUR'
    document_origine_id INT NOT NULL,
    date_mouvement TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    utilisateur_id INT NOT NULL REFERENCES utilisateur(id)
);

-- ============================================================================
-- 6. FACTURATION, 3-WAY MATCH, RETOURS & PAIEMENTS (SLIDES 1 & 2)
-- ============================================================================

CREATE TABLE facture_fournisseur (
    id SERIAL PRIMARY KEY,
    numero_interne VARCHAR(30) UNIQUE NOT NULL,
    numero_facture_fournisseur VARCHAR(50) NOT NULL,
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    bon_commande_id INT REFERENCES bon_commande(id),
    date_facture DATE NOT NULL,
    date_echeance DATE NOT NULL,
    montant_ht NUMERIC(15, 2) NOT NULL,
    montant_tva NUMERIC(15, 2) NOT NULL,
    montant_ttc NUMERIC(15, 2) NOT NULL,
    montant_regle NUMERIC(15, 2) NOT NULL DEFAULT 0,
    statut_validation VARCHAR(30) NOT NULL DEFAULT 'EN_CONTROLE'
        CHECK (statut_validation IN ('EN_CONTROLE', 'BLOQUEE_ECART', 'VALIDEE', 'EXCEPTION_AUTORISEE')),
    statut_paiement VARCHAR(30) NOT NULL DEFAULT 'A_PAYER'
        CHECK (statut_paiement IN ('A_PAYER', 'PARTIELLEMENT_PAYEE', 'SOLDEE')),
    motif_blocage_ou_exception TEXT,
    -- Évite les doublons de facture pour un même fournisseur
    CONSTRAINT uq_facture_fournisseur UNIQUE (fournisseur_id, numero_facture_fournisseur)
);

CREATE TABLE facture_fournisseur_ligne (
    id SERIAL PRIMARY KEY,
    facture_id INT NOT NULL REFERENCES facture_fournisseur(id) ON DELETE CASCADE,
    bon_commande_ligne_id INT REFERENCES bon_commande_ligne(id),
    receipt_line_id INT REFERENCES receipt_line(id),
    article_id INT NOT NULL REFERENCES article(id),
    quantite_facturee NUMERIC(12, 2) NOT NULL,
    prix_unitaire_ht NUMERIC(15, 2) NOT NULL, -- Prix historique figé
    taux_tva NUMERIC(5, 2) NOT NULL,          -- Taux historique figé
    montant_ht NUMERIC(15, 2) NOT NULL,
    montant_tva NUMERIC(15, 2) NOT NULL,
    montant_ttc NUMERIC(15, 2) NOT NULL
);

CREATE TABLE retour_fournisseur (
    id SERIAL PRIMARY KEY,
    numero VARCHAR(30) UNIQUE NOT NULL,
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    reception_id INT REFERENCES reception(id),
    date_retour TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif TEXT NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'VALIDE'
);

CREATE TABLE retour_fournisseur_ligne (
    id SERIAL PRIMARY KEY,
    retour_id INT NOT NULL REFERENCES retour_fournisseur(id) ON DELETE CASCADE,
    article_id INT NOT NULL REFERENCES article(id),
    depot_id INT NOT NULL REFERENCES depot(id),
    numero_lot VARCHAR(50),
    quantite_retournee NUMERIC(12, 2) NOT NULL CHECK (quantite_retournee > 0)
);

CREATE TABLE avoir_fournisseur (
    id SERIAL PRIMARY KEY,
    numero VARCHAR(30) UNIQUE NOT NULL,
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    facture_origine_id INT REFERENCES facture_fournisseur(id),
    retour_fournisseur_id INT REFERENCES retour_fournisseur(id),
    date_avoir DATE NOT NULL,
    montant_ttc NUMERIC(15, 2) NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'DISPONIBLE' -- 'DISPONIBLE', 'IMPUTE'
);

CREATE TABLE paiement_fournisseur (
    id SERIAL PRIMARY KEY,
    numero_reglement VARCHAR(30) UNIQUE NOT NULL,
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    date_paiement DATE NOT NULL,
    mode_paiement VARCHAR(30) NOT NULL, -- 'VIREMENT', 'CHEQUE', 'ESPECES', 'MOBILE_MONEY'
    reference_bancaire VARCHAR(100),
    montant_total_verse NUMERIC(15, 2) NOT NULL CHECK (montant_total_verse > 0),
    utilisateur_id INT NOT NULL REFERENCES utilisateur(id)
);

-- Permet de payer plusieurs factures en un seul règlement ou de faire des paiements partiels
CREATE TABLE paiement_affectation (
    id SERIAL PRIMARY KEY,
    paiement_id INT NOT NULL REFERENCES paiement_fournisseur(id) ON DELETE CASCADE,
    facture_id INT NOT NULL REFERENCES facture_fournisseur(id),
    montant_affecte NUMERIC(15, 2) NOT NULL CHECK (montant_affecte > 0)
);