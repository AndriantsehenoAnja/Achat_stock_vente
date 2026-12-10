-- ============================================================================
--  ACHAT - STOCK - VENTE
--  Compléments de contrôles du module ACHAT (à exécuter après v1.sql)
--
--  Cette migration ne remplace pas les tables de v1.sql : elle ajoute les
--  règles de gestion décrites dans les slides :
--    - numérotation automatique des documents ;
--    - séparation créateur / approbateur ;
--    - seuils d'approbation N1 / N2 / N3 ;
--    - totaux calculés des BC et des factures ;
--    - rapprochement 3 pièces (champs d'écart par ligne) ;
--    - paiements partiels / multi-factures et statuts automatiques ;
--    - idempotence de la réception (un seul mouvement de stock) ;
--    - journal d'audit.
-- ============================================================================


-- ============================================================================
-- 1. CONTRAINTES DE BASE
-- ============================================================================

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_centre_cout_budget'
          AND conrelid = 'centre_cout'::regclass
    ) THEN
        ALTER TABLE centre_cout
            ADD CONSTRAINT ck_centre_cout_budget
                CHECK (budget_disponible >= 0);
    END IF;
END;
$$;

ALTER TABLE fournisseur
    ADD CONSTRAINT ck_fournisseur_tol_qte
        CHECK (tolerance_qte_pct BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_fournisseur_tol_prix
        CHECK (tolerance_prix_pct BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_fournisseur_delai
        CHECK (delai_livraison_jours IS NULL OR delai_livraison_jours >= 0);

ALTER TABLE article
    ADD CONSTRAINT ck_article_tva
        CHECK (taux_tva BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_article_poids
        CHECK (poids_sac_kg > 0);

ALTER TABLE demande_achat_ligne
    ADD CONSTRAINT ck_da_ligne_qte
        CHECK (quantite_demandee > 0),
    ADD CONSTRAINT ck_da_ligne_prix
        CHECK (prix_estime_unitaire IS NULL OR prix_estime_unitaire >= 0);

ALTER TABLE proforma_fournisseur_ligne
    ADD CONSTRAINT ck_proforma_ligne_qte
        CHECK (quantite > 0),
    ADD CONSTRAINT ck_proforma_ligne_prix
        CHECK (prix_unitaire_ht >= 0),
    ADD CONSTRAINT ck_proforma_ligne_tva
        CHECK (taux_tva BETWEEN 0 AND 100);


-- ============================================================================
-- 2. NUMÉROTATION AUTOMATIQUE
--    DA-2026-0001, BC-2026-0001, REC-2026-0001, FF-2026-0001, ...
-- ============================================================================

CREATE TABLE document_sequence (
    type_document   VARCHAR(30) NOT NULL,
    annee           SMALLINT    NOT NULL,
    dernier_numero  INTEGER     NOT NULL DEFAULT 0 CHECK (dernier_numero >= 0),
    PRIMARY KEY (type_document, annee)
);

CREATE OR REPLACE FUNCTION prochain_numero_document(
    p_type   VARCHAR,
    p_prefix VARCHAR
)
RETURNS VARCHAR
LANGUAGE plpgsql
AS $$
DECLARE
    v_annee SMALLINT := EXTRACT(YEAR FROM CURRENT_DATE)::SMALLINT;
    v_numero INTEGER;
BEGIN
    INSERT INTO document_sequence (type_document, annee, dernier_numero)
    VALUES (p_type, v_annee, 1)
    ON CONFLICT (type_document, annee)
    DO UPDATE SET dernier_numero = document_sequence.dernier_numero + 1
    RETURNING dernier_numero INTO v_numero;

    RETURN p_prefix || '-' || v_annee || '-' || LPAD(v_numero::TEXT, 4, '0');
END;
$$;

ALTER TABLE demande_achat
    ALTER COLUMN numero
    SET DEFAULT prochain_numero_document('DA', 'DA');

ALTER TABLE bon_commande
    ALTER COLUMN numero
    SET DEFAULT prochain_numero_document('BC', 'BC');

ALTER TABLE reception
    ALTER COLUMN numero
    SET DEFAULT prochain_numero_document('RECEPTION', 'REC');

ALTER TABLE facture_fournisseur
    ALTER COLUMN numero_interne
    SET DEFAULT prochain_numero_document('FACTURE', 'FF');

ALTER TABLE retour_fournisseur
    ALTER COLUMN numero
    SET DEFAULT prochain_numero_document('RETOUR', 'RET');

ALTER TABLE avoir_fournisseur
    ALTER COLUMN numero
    SET DEFAULT prochain_numero_document('AVOIR', 'AV');

ALTER TABLE paiement_fournisseur
    ALTER COLUMN numero_reglement
    SET DEFAULT prochain_numero_document('PAIEMENT', 'PA');


-- ============================================================================
-- 3. DEMANDE D'ACHAT : DATES, MOTIF DE REJET ET SÉPARATION DES RÔLES
-- ============================================================================

ALTER TABLE demande_achat
    ADD COLUMN date_soumission TIMESTAMPTZ,
    ADD COLUMN date_decision   TIMESTAMPTZ,
    ADD COLUMN decide_par_id   INT REFERENCES utilisateur(id);

ALTER TABLE demande_achat
    ADD CONSTRAINT ck_da_dates
        CHECK (date_souhaitee >= date_demande::date),
    ADD CONSTRAINT ck_da_rejet_motif
        CHECK (statut <> 'REJETE' OR motif_rejet IS NOT NULL),
    ADD CONSTRAINT ck_da_separation
        CHECK (decide_par_id IS NULL OR decide_par_id <> demandeur_id);

-- Un fournisseur ne peut pas avoir deux pro-forma portant le même numéro.
CREATE UNIQUE INDEX ux_proforma_numero_fournisseur
    ON proforma_fournisseur (fournisseur_id, numero_proforma);

-- Une seule pro-forma retenue par demande d'achat.
CREATE UNIQUE INDEX ux_proforma_retenue_par_da
    ON proforma_fournisseur (demande_achat_id)
    WHERE est_retenue;


-- ============================================================================
-- 4. WORKFLOW D'APPROBATION
-- ============================================================================

ALTER TABLE approval_rule
    ADD CONSTRAINT ck_approval_rule_niveau
        CHECK (niveau BETWEEN 1 AND 10),
    ADD CONSTRAINT ck_approval_rule_montants
        CHECK (montant_min >= 0
           AND (montant_max IS NULL OR montant_max >= montant_min));

CREATE UNIQUE INDEX ux_approval_rule_document_niveau
    ON approval_rule (type_document, niveau);

ALTER TABLE approval_step
    ADD COLUMN tentative INT NOT NULL DEFAULT 1;

ALTER TABLE approval_step
    ADD CONSTRAINT ck_approval_step_tentative
        CHECK (tentative > 0),
    ADD CONSTRAINT ck_approval_step_decision_date
        CHECK ((decision = 'EN_ATTENTE' AND decided_at IS NULL)
            OR (decision <> 'EN_ATTENTE' AND decided_at IS NOT NULL)),
    ADD CONSTRAINT ck_approval_step_rejet_comment
        CHECK (decision <> 'REJETE' OR commentaire IS NOT NULL),
    ADD CONSTRAINT ck_approval_step_approbateur
        CHECK (decision = 'EN_ATTENTE' OR approver_id IS NOT NULL),
    ADD CONSTRAINT uq_approval_step
        UNIQUE (type_document, document_id, level, tentative);

-- Seuils pédagogiques du cours (cumulatifs) : N1 <= 1 M Ar,
-- N2 <= 5 M Ar, N3 au-delà.
INSERT INTO approval_rule
    (type_document, niveau, montant_min, montant_max, role_approbateur, cumulatif)
VALUES
    ('DA', 1, 0::NUMERIC(15,2),      1000000::NUMERIC(15,2), 'FINANCE',   TRUE),
    ('DA', 2, 1000000::NUMERIC(15,2), 5000000::NUMERIC(15,2), 'DIRECTEUR', TRUE),
    ('DA', 3, 5000000::NUMERIC(15,2), NULL::NUMERIC(15,2),    'DIRECTEUR', TRUE),
    ('BC', 1, 0::NUMERIC(15,2),      1000000::NUMERIC(15,2), 'FINANCE',   TRUE),
    ('BC', 2, 1000000::NUMERIC(15,2), 5000000::NUMERIC(15,2), 'DIRECTEUR', TRUE),
    ('BC', 3, 5000000::NUMERIC(15,2), NULL::NUMERIC(15,2),    'DIRECTEUR', TRUE)
ON CONFLICT (type_document, niveau) DO NOTHING;

-- Horodate automatiquement une décision d'approbation.
CREATE OR REPLACE FUNCTION horodater_decision_approbation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.decision <> 'EN_ATTENTE' AND NEW.decided_at IS NULL THEN
        NEW.decided_at := now();
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_approval_step_horodatage
    BEFORE INSERT OR UPDATE ON approval_step
    FOR EACH ROW EXECUTE FUNCTION horodater_decision_approbation();

-- Le demandeur / créateur ne peut jamais être approbateur du document.
CREATE OR REPLACE FUNCTION verifier_separation_approbateur()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_createur_id INT;
BEGIN
    IF NEW.type_document = 'DA' THEN
        SELECT demandeur_id INTO v_createur_id
          FROM demande_achat WHERE id = NEW.document_id;
    ELSIF NEW.type_document = 'BC' THEN
        SELECT acheteur_id INTO v_createur_id
          FROM bon_commande WHERE id = NEW.document_id;
    ELSE
        -- Les autres documents (ex. exception de facture) sont contrôlés
        -- par le service applicatif.
        RETURN NEW;
    END IF;

    IF v_createur_id IS NULL THEN
        RAISE EXCEPTION 'Document % % introuvable',
            NEW.type_document, NEW.document_id;
    END IF;

    IF NEW.approver_id IS NOT NULL AND NEW.approver_id = v_createur_id THEN
        RAISE EXCEPTION 'Le créateur du document ne peut pas être approbateur';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_approval_step_separation
    BEFORE INSERT OR UPDATE ON approval_step
    FOR EACH ROW EXECUTE FUNCTION verifier_separation_approbateur();


-- ============================================================================
-- 5. BON DE COMMANDE : AVENANTS, TOTAUX ET TRAÇABILITÉ
-- ============================================================================

ALTER TABLE bon_commande
    ADD COLUMN bon_commande_origine_id INT REFERENCES bon_commande(id),
    ADD COLUMN proforma_fournisseur_id INT REFERENCES proforma_fournisseur(id),
    ADD COLUMN date_approbation TIMESTAMPTZ,
    ADD COLUMN approuve_par_id INT REFERENCES utilisateur(id);

ALTER TABLE bon_commande
    ADD CONSTRAINT ck_bc_dates
        CHECK (date_livraison_prevue IS NULL
            OR date_livraison_prevue >= date_commande::date),
    ADD CONSTRAINT ck_bc_montants
        CHECK (montant_total_ht >= 0
           AND montant_total_tva >= 0
           AND montant_total_ttc >= 0
           AND montant_total_ttc = montant_total_ht + montant_total_tva),
    ADD CONSTRAINT ck_bc_version
        CHECK ((bon_commande_origine_id IS NULL AND version = 1)
            OR (bon_commande_origine_id IS NOT NULL AND version > 1)),
    ADD CONSTRAINT ck_bc_separation
        CHECK (approuve_par_id IS NULL OR approuve_par_id <> acheteur_id);

CREATE UNIQUE INDEX ux_bc_version
    ON bon_commande (COALESCE(bon_commande_origine_id, id), version);

ALTER TABLE bon_commande_ligne
    ADD COLUMN quantite_retournee NUMERIC(12,2) NOT NULL DEFAULT 0;

ALTER TABLE bon_commande_ligne
    ADD CONSTRAINT ck_bc_ligne_qte
        CHECK (quantite_commandee > 0),
    ADD CONSTRAINT ck_bc_ligne_qte_recue
        CHECK (quantite_recue_acceptee >= 0),
    ADD CONSTRAINT ck_bc_ligne_qte_facturee
        CHECK (quantite_facturee >= 0),
    ADD CONSTRAINT ck_bc_ligne_qte_retournee
        CHECK (quantite_retournee >= 0),
    ADD CONSTRAINT ck_bc_ligne_prix
        CHECK (prix_unitaire_ht >= 0),
    ADD CONSTRAINT ck_bc_ligne_tva
        CHECK (taux_tva BETWEEN 0 AND 100);

-- Recalcul des totaux du BC à chaque modification de ligne.
CREATE OR REPLACE FUNCTION recalculer_totaux_bon_commande()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_ids INT[];
BEGIN
    IF TG_OP = 'INSERT' THEN
        v_ids := ARRAY[NEW.bon_commande_id];
    ELSIF TG_OP = 'DELETE' THEN
        v_ids := ARRAY[OLD.bon_commande_id];
    ELSE
        v_ids := ARRAY[NEW.bon_commande_id, OLD.bon_commande_id];
    END IF;

    WITH totaux AS (
        SELECT bc.id,
               COALESCE(SUM(ROUND(l.quantite_commandee * l.prix_unitaire_ht, 2)), 0) AS ht,
               COALESCE(SUM(ROUND(
                   ROUND(l.quantite_commandee * l.prix_unitaire_ht, 2)
                   * l.taux_tva / 100.0, 2)), 0) AS tva
        FROM bon_commande bc
        LEFT JOIN bon_commande_ligne l ON l.bon_commande_id = bc.id
        WHERE bc.id = ANY (v_ids)
        GROUP BY bc.id
    )
    UPDATE bon_commande bc
       SET montant_total_ht = totaux.ht,
           montant_total_tva = totaux.tva,
           montant_total_ttc = totaux.ht + totaux.tva
      FROM totaux
     WHERE bc.id = totaux.id;

    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_bon_commande_ligne_totaux
    AFTER INSERT OR UPDATE OR DELETE ON bon_commande_ligne
    FOR EACH ROW EXECUTE FUNCTION recalculer_totaux_bon_commande();


-- ============================================================================
-- 6. RÉCEPTION ET STOCK
-- ============================================================================

ALTER TABLE reception
    ADD COLUMN date_validation  TIMESTAMPTZ,
    ADD COLUMN validee_par_id   INT REFERENCES utilisateur(id);

ALTER TABLE reception
    ADD CONSTRAINT ck_reception_validation
        CHECK (statut <> 'VALIDEE'
            OR (date_validation IS NOT NULL AND validee_par_id IS NOT NULL));

-- Un même BL ne doit pas être réceptionné deux fois pour un BC.
CREATE UNIQUE INDEX ux_reception_bl
    ON reception (bon_commande_id, numero_bl_fournisseur);

ALTER TABLE receipt_line
    ADD CONSTRAINT ck_receipt_line_qte_positive
        CHECK (quantite_recue > 0);

-- Une ligne de réception / retour / vente ne peut générer qu'un mouvement
-- de stock pour un même article, dépôt et type. C'est ce contrôle qui garantit
-- qu'une réception validée n'augmente le stock qu'une seule fois.
CREATE UNIQUE INDEX ux_mouvement_origine
    ON mouvement_stock
       (document_origine_type, document_origine_id, article_id, depot_id, type_mouvement);

ALTER TABLE retour_fournisseur
    ADD CONSTRAINT ck_retour_statut
        CHECK (statut IN ('BROUILLON', 'VALIDE', 'ANNULE'));

ALTER TABLE retour_fournisseur_ligne
    ADD COLUMN bon_commande_ligne_id INT REFERENCES bon_commande_ligne(id);


-- ============================================================================
-- 7. FACTURE FOURNISSEUR ET RAPPROCHEMENT 3 PIÈCES
-- ============================================================================

ALTER TABLE facture_fournisseur
    ADD COLUMN date_validation TIMESTAMPTZ,
    ADD COLUMN validee_par_id   INT REFERENCES utilisateur(id);

ALTER TABLE facture_fournisseur
    ADD CONSTRAINT ck_facture_dates
        CHECK (date_echeance >= date_facture),
    ADD CONSTRAINT ck_facture_montants
        CHECK (montant_ht >= 0
           AND montant_tva >= 0
           AND montant_ttc >= 0
           AND montant_ttc = montant_ht + montant_tva),
    ADD CONSTRAINT ck_facture_regle
        CHECK (montant_regle >= 0 AND montant_regle <= montant_ttc),
    ADD CONSTRAINT ck_facture_validation
        CHECK (statut_validation IN ('EN_CONTROLE', 'BLOQUEE_ECART')
            OR (date_validation IS NOT NULL AND validee_par_id IS NOT NULL));

ALTER TABLE facture_fournisseur_ligne
    ADD COLUMN quantite_rapprochee   NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN ecart_prix_unitaire   NUMERIC(15,2) NOT NULL DEFAULT 0,
    ADD COLUMN ecart_quantite        NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN statut_rapprochement  VARCHAR(20) NOT NULL DEFAULT 'NON_VERIFIE';

ALTER TABLE facture_fournisseur_ligne
    ADD CONSTRAINT ck_facture_ligne_qte
        CHECK (quantite_facturee > 0),
    ADD CONSTRAINT ck_facture_ligne_prix
        CHECK (prix_unitaire_ht >= 0),
    ADD CONSTRAINT ck_facture_ligne_tva
        CHECK (taux_tva BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_facture_ligne_montants
        CHECK (montant_ht >= 0
           AND montant_tva >= 0
           AND montant_ttc >= 0
           AND montant_ttc = montant_ht + montant_tva),
    ADD CONSTRAINT ck_facture_ligne_calcul
        CHECK (montant_ht = ROUND(quantite_facturee * prix_unitaire_ht, 2)
           AND montant_tva = ROUND(montant_ht * taux_tva / 100.0, 2)),
    ADD CONSTRAINT ck_facture_ligne_rapprochement
        CHECK (quantite_rapprochee >= 0
           AND quantite_rapprochee <= quantite_facturee),
    ADD CONSTRAINT ck_facture_ligne_statut_rapp
        CHECK (statut_rapprochement IN
               ('NON_VERIFIE', 'CONFORME', 'ECART_TOLERE', 'ECART_BLOQUE'));

-- Recalcul des totaux de la facture à partir de ses lignes.
CREATE OR REPLACE FUNCTION recalculer_totaux_facture()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_ids INT[];
BEGIN
    IF TG_OP = 'INSERT' THEN
        v_ids := ARRAY[NEW.facture_id];
    ELSIF TG_OP = 'DELETE' THEN
        v_ids := ARRAY[OLD.facture_id];
    ELSE
        v_ids := ARRAY[NEW.facture_id, OLD.facture_id];
    END IF;

    WITH totaux AS (
        SELECT f.id,
               COALESCE(SUM(l.montant_ht), 0)  AS ht,
               COALESCE(SUM(l.montant_tva), 0) AS tva
        FROM facture_fournisseur f
        LEFT JOIN facture_fournisseur_ligne l ON l.facture_id = f.id
        WHERE f.id = ANY (v_ids)
        GROUP BY f.id
    )
    UPDATE facture_fournisseur f
       SET montant_ht = totaux.ht,
           montant_tva = totaux.tva,
           montant_ttc = totaux.ht + totaux.tva
      FROM totaux
     WHERE f.id = totaux.id;

    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_facture_ligne_totaux
    AFTER INSERT OR UPDATE OR DELETE ON facture_fournisseur_ligne
    FOR EACH ROW EXECUTE FUNCTION recalculer_totaux_facture();

ALTER TABLE avoir_fournisseur
    ADD CONSTRAINT ck_avoir_statut
        CHECK (statut IN ('DISPONIBLE', 'IMPUTE', 'ANNULE')),
    ADD CONSTRAINT ck_avoir_montant
        CHECK (montant_ttc >= 0);


-- ============================================================================
-- 8. PAIEMENTS : AFFECTATIONS, SUR-AFFECTATION ET STATUTS
-- ============================================================================

ALTER TABLE paiement_fournisseur
    ADD COLUMN statut VARCHAR(20) NOT NULL DEFAULT 'VALIDE';

ALTER TABLE paiement_fournisseur
    ADD CONSTRAINT ck_paiement_statut
        CHECK (statut IN ('VALIDE', 'ANNULE'));

-- Un paiement ne peut être affecté qu'une fois à une même facture.
CREATE UNIQUE INDEX ux_paiement_facture
    ON paiement_affectation (paiement_id, facture_id);

CREATE OR REPLACE FUNCTION verifier_affectation_paiement()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_fournisseur_facture   INT;
    v_fournisseur_paiement  INT;
    v_ttc_facture           NUMERIC(15,2);
    v_montant_paiement      NUMERIC(15,2);
    v_statut_validation     VARCHAR(30);
    v_deja_facture          NUMERIC(15,2);
    v_deja_paiement         NUMERIC(15,2);
BEGIN
    -- On modifie le montant d'une affectation, pas ses clés.
    IF TG_OP = 'UPDATE'
       AND (OLD.paiement_id <> NEW.paiement_id
            OR OLD.facture_id <> NEW.facture_id) THEN
        RAISE EXCEPTION
            'Les liens paiement/facture d''une affectation ne peuvent pas être modifiés';
    END IF;

    SELECT fournisseur_id, montant_ttc, statut_validation
      INTO v_fournisseur_facture, v_ttc_facture, v_statut_validation
      FROM facture_fournisseur
     WHERE id = NEW.facture_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Facture % introuvable', NEW.facture_id;
    END IF;

    IF v_statut_validation NOT IN ('VALIDEE', 'EXCEPTION_AUTORISEE') THEN
        RAISE EXCEPTION
            'La facture % n''est pas payable (validation : %)',
            NEW.facture_id, v_statut_validation;
    END IF;

    SELECT fournisseur_id, montant_total_verse
      INTO v_fournisseur_paiement, v_montant_paiement
      FROM paiement_fournisseur
     WHERE id = NEW.paiement_id
       AND statut = 'VALIDE';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Paiement % introuvable ou annulé', NEW.paiement_id;
    END IF;

    IF v_fournisseur_facture <> v_fournisseur_paiement THEN
        RAISE EXCEPTION
            'Le paiement et la facture doivent concerner le même fournisseur';
    END IF;

    SELECT COALESCE(SUM(montant_affecte), 0)
      INTO v_deja_facture
      FROM paiement_affectation
     WHERE facture_id = NEW.facture_id;

    SELECT COALESCE(SUM(montant_affecte), 0)
      INTO v_deja_paiement
      FROM paiement_affectation
     WHERE paiement_id = NEW.paiement_id;

    IF TG_OP = 'UPDATE' THEN
        v_deja_facture  := v_deja_facture - OLD.montant_affecte;
        v_deja_paiement := v_deja_paiement - OLD.montant_affecte;
    END IF;

    IF v_deja_facture + NEW.montant_affecte > v_ttc_facture THEN
        RAISE EXCEPTION
            'Sur-affectation facture : TTC %, déjà affecté %, nouveau %',
            v_ttc_facture, v_deja_facture, NEW.montant_affecte;
    END IF;

    IF v_deja_paiement + NEW.montant_affecte > v_montant_paiement THEN
        RAISE EXCEPTION
            'Sur-affectation paiement : versé %, déjà affecté %, nouveau %',
            v_montant_paiement, v_deja_paiement, NEW.montant_affecte;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_paiement_affectation_check
    BEFORE INSERT OR UPDATE ON paiement_affectation
    FOR EACH ROW EXECUTE FUNCTION verifier_affectation_paiement();

-- Met à jour le montant réglé et le statut de paiement de la facture.
CREATE OR REPLACE FUNCTION rafraichir_paiement_facture()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_facture_id INT;
    v_ttc        NUMERIC(15,2);
    v_regle      NUMERIC(15,2);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_facture_id := OLD.facture_id;
    ELSE
        v_facture_id := NEW.facture_id;
    END IF;

    SELECT montant_ttc
      INTO v_ttc
      FROM facture_fournisseur
     WHERE id = v_facture_id
     FOR UPDATE;

    SELECT COALESCE(SUM(montant_affecte), 0)
      INTO v_regle
      FROM paiement_affectation
     WHERE facture_id = v_facture_id;

    UPDATE facture_fournisseur
       SET montant_regle = v_regle,
           statut_paiement = CASE
               WHEN v_regle >= v_ttc AND v_ttc > 0 THEN 'SOLDEE'
               WHEN v_regle > 0 THEN 'PARTIELLEMENT_PAYEE'
               ELSE 'A_PAYER'
           END
     WHERE id = v_facture_id;

    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_paiement_affectation_statut
    AFTER INSERT OR UPDATE OR DELETE ON paiement_affectation
    FOR EACH ROW EXECUTE FUNCTION rafraichir_paiement_facture();

-- Un paiement déjà affecté ne peut pas être annulé directement.
CREATE OR REPLACE FUNCTION verifier_annulation_paiement()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.statut = 'ANNULE' AND OLD.statut <> 'ANNULE'
       AND EXISTS (
           SELECT 1 FROM paiement_affectation
           WHERE paiement_id = NEW.id
       ) THEN
        RAISE EXCEPTION
            'Annulation impossible : le paiement est affecté à au moins une facture';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_paiement_annulation
    BEFORE UPDATE ON paiement_fournisseur
    FOR EACH ROW EXECUTE FUNCTION verifier_annulation_paiement();


-- ============================================================================
-- 9. JOURNAL D'AUDIT
-- ============================================================================

CREATE TABLE journal_audit (
    id                BIGSERIAL PRIMARY KEY,
    utilisateur_id    INT REFERENCES utilisateur(id),
    action            VARCHAR(50) NOT NULL,
    entite_type       VARCHAR(50) NOT NULL,
    entite_id         INT,
    ancienne_valeur   JSONB,
    nouvelle_valeur   JSONB,
    adresse_ip        INET,
    cree_le           TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_journal_audit_entite
    ON journal_audit (entite_type, entite_id);

CREATE INDEX ix_journal_audit_date
    ON journal_audit (cree_le);

CREATE INDEX ix_journal_audit_utilisateur
    ON journal_audit (utilisateur_id);

-- Trace automatiquement les décisions d'approbation.
CREATE OR REPLACE FUNCTION auditer_decision_approbation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO journal_audit
        (utilisateur_id, action, entite_type, entite_id,
         ancienne_valeur, nouvelle_valeur)
    VALUES (
        NEW.approver_id,
        CASE WHEN TG_OP = 'INSERT' THEN 'CREATION' ELSE 'MISE_A_JOUR' END,
        NEW.type_document || '_APPROBATION',
        NEW.document_id,
        CASE WHEN TG_OP = 'UPDATE' THEN to_jsonb(OLD) ELSE NULL::JSONB END,
        to_jsonb(NEW)
    );

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_audit_approval_step
    AFTER INSERT OR UPDATE ON approval_step
    FOR EACH ROW EXECUTE FUNCTION auditer_decision_approbation();


-- ============================================================================
-- 10. INDEX DE PERFORMANCE
-- ============================================================================

CREATE INDEX ix_demande_achat_demandeur
    ON demande_achat (demandeur_id);

CREATE INDEX ix_demande_achat_statut
    ON demande_achat (statut);

CREATE INDEX ix_demande_achat_centre_cout
    ON demande_achat (centre_cout_id);

CREATE INDEX ix_proforma_demande
    ON proforma_fournisseur (demande_achat_id);

CREATE INDEX ix_proforma_fournisseur
    ON proforma_fournisseur (fournisseur_id);

CREATE INDEX ix_approval_step_document
    ON approval_step (type_document, document_id);

CREATE INDEX ix_approval_step_approbateur
    ON approval_step (approver_id);

CREATE INDEX ix_bon_commande_fournisseur
    ON bon_commande (fournisseur_id);

CREATE INDEX ix_bon_commande_statut
    ON bon_commande (statut);

CREATE INDEX ix_bon_commande_ligne_bc
    ON bon_commande_ligne (bon_commande_id);

CREATE INDEX ix_bon_commande_ligne_article
    ON bon_commande_ligne (article_id);

CREATE INDEX ix_reception_bon_commande
    ON reception (bon_commande_id);

CREATE INDEX ix_reception_statut
    ON reception (statut);

CREATE INDEX ix_receipt_line_reception
    ON receipt_line (reception_id);

CREATE INDEX ix_receipt_line_article
    ON receipt_line (article_id);

CREATE INDEX ix_receipt_line_depot
    ON receipt_line (depot_destination_id);

CREATE INDEX ix_mouvement_article_depot
    ON mouvement_stock (article_id, depot_id, date_mouvement);

CREATE INDEX ix_mouvement_origine
    ON mouvement_stock (document_origine_type, document_origine_id);

CREATE INDEX ix_facture_fournisseur
    ON facture_fournisseur (fournisseur_id);

CREATE INDEX ix_facture_statut_validation
    ON facture_fournisseur (statut_validation);

CREATE INDEX ix_facture_statut_paiement
    ON facture_fournisseur (statut_paiement);

CREATE INDEX ix_facture_echeance
    ON facture_fournisseur (date_echeance);

CREATE INDEX ix_facture_ligne_facture
    ON facture_fournisseur_ligne (facture_id);

CREATE INDEX ix_facture_ligne_bc_ligne
    ON facture_fournisseur_ligne (bon_commande_ligne_id);

CREATE INDEX ix_facture_ligne_reception_line
    ON facture_fournisseur_ligne (receipt_line_id);

CREATE INDEX ix_retour_fournisseur
    ON retour_fournisseur (fournisseur_id);

CREATE INDEX ix_retour_ligne_retour
    ON retour_fournisseur_ligne (retour_id);

CREATE INDEX ix_avoir_fournisseur
    ON avoir_fournisseur (fournisseur_id);

CREATE INDEX ix_paiement_fournisseur
    ON paiement_fournisseur (fournisseur_id);

CREATE INDEX ix_paiement_date
    ON paiement_fournisseur (date_paiement);

CREATE INDEX ix_affectation_facture
    ON paiement_affectation (facture_id);


-- ============================================================================
-- 11. VUES DE PILOTAGE
-- ============================================================================

-- Solde restant dû par facture.
CREATE VIEW v_facture_solde AS
SELECT f.id,
       f.numero_interne,
       f.numero_facture_fournisseur,
       f.fournisseur_id,
       f.date_facture,
       f.date_echeance,
       f.statut_validation,
       f.statut_paiement,
       f.montant_ttc,
       f.montant_regle,
       (f.montant_ttc - f.montant_regle) AS solde_du
FROM facture_fournisseur f;

-- Avancement des quantités d'un bon de commande.
CREATE VIEW v_avancement_bon_commande AS
SELECT bc.id,
       bc.numero,
       bc.statut,
       bc.fournisseur_id,
       COALESCE(SUM(l.quantite_commandee), 0)      AS qte_commandee,
       COALESCE(SUM(l.quantite_recue_acceptee), 0) AS qte_acceptee,
       COALESCE(SUM(l.quantite_facturee), 0)       AS qte_facturee,
       COALESCE(SUM(l.quantite_retournee), 0)      AS qte_retournee,
       COALESCE(SUM(ROUND(l.quantite_commandee * l.prix_unitaire_ht, 2)), 0) AS total_ht
FROM bon_commande bc
LEFT JOIN bon_commande_ligne l ON l.bon_commande_id = bc.id
GROUP BY bc.id, bc.numero, bc.statut, bc.fournisseur_id;

-- Comparaison des pro-forma d'une demande d'achat.
CREATE VIEW v_comparaison_proforma AS
SELECT pf.id,
       pf.demande_achat_id,
       pf.fournisseur_id,
       f.raison_sociale,
       pf.numero_proforma,
       pf.date_proforma,
       pf.delai_annonce_jours,
       pf.conditions,
       pf.est_retenue,
       COALESCE(SUM(ROUND(l.quantite * l.prix_unitaire_ht, 2)), 0) AS total_ht,
       COALESCE(SUM(ROUND(ROUND(l.quantite * l.prix_unitaire_ht, 2)
                          * l.taux_tva / 100.0, 2)), 0) AS total_tva,
       COALESCE(SUM(ROUND(l.quantite * l.prix_unitaire_ht, 2)), 0)
       + COALESCE(SUM(ROUND(ROUND(l.quantite * l.prix_unitaire_ht, 2)
                            * l.taux_tva / 100.0, 2)), 0) AS total_ttc
FROM proforma_fournisseur pf
JOIN fournisseur f ON f.id = pf.fournisseur_id
LEFT JOIN proforma_fournisseur_ligne l ON l.proforma_id = pf.id
GROUP BY pf.id, pf.demande_achat_id, pf.fournisseur_id, f.raison_sociale,
         pf.numero_proforma, pf.date_proforma, pf.delai_annonce_jours,
         pf.conditions, pf.est_retenue;


-- ============================================================================
-- 12. RAPPEL MÉTIER
--
-- Réception (exemple du cours) : BC 100, reçu 60 dont 5 refusés
--   -> 55 acceptés deviennent disponibles ;
--   -> reliquat accepté = 45.
--
-- Rapprochement 3 pièces : 55 acceptés, facture de 60
--   -> 5 unités en écart ; statut_rapprochement = 'ECART_BLOQUE'
--      et facture en 'BLOQUEE_ECART' selon la tolérance fournisseur.
--
-- Facture : 55 x 10 000 Ar = 550 000 Ar HT
--           TVA 20 %      = 110 000 Ar
--           TTC           = 660 000 Ar.
--
-- Seule une réception validée crée les mouvements de stock. L'index
-- ux_mouvement_origine empêche la double comptabilisation.
-- ============================================================================
