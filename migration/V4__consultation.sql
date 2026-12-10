-- ============================================================================
--  CONSULTATION FOURNISSEURS & PRO-FORMAS
--
--  L'acheteur lance une consultation pour une demande d'achat approuvée,
--  sollicite plusieurs fournisseurs, enregistre leurs pro-formas puis
--  compare les prix, délais, qualités et conditions avant de retenir une
--  offre. Une seule consultation peut être ouverte par demande d'achat ;
--  une seule pro-forma peut être retenue par demande d'achat.
-- ============================================================================

CREATE TABLE consultation (
    id SERIAL PRIMARY KEY,
    numero VARCHAR(30) UNIQUE NOT NULL
        DEFAULT prochain_numero_document('CONSULTATION', 'CF'),
    demande_achat_id INT NOT NULL REFERENCES demande_achat(id),
    acheteur_id INT NOT NULL REFERENCES utilisateur(id),
    date_creation TIMESTAMPTZ NOT NULL DEFAULT now(),
    date_limite DATE NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'OUVERTE'
        CHECK (statut IN ('OUVERTE', 'CLOTUREE', 'ANNULEE')),
    critere_decision VARCHAR(20) NOT NULL DEFAULT 'GLOBAL'
        CHECK (critere_decision IN ('PRIX', 'DELAI', 'QUALITE', 'CONDITIONS', 'GLOBAL')),
    commentaire TEXT,
    date_cloture TIMESTAMPTZ,
    cloture_par_id INT REFERENCES utilisateur(id),
    proforma_retenue_id INT REFERENCES proforma_fournisseur(id),
    commentaire_decision TEXT,
    CONSTRAINT ck_consultation_dates
        CHECK (date_limite >= date_creation::date),
    CONSTRAINT ck_consultation_cloture
        CHECK (
            (statut = 'OUVERTE'
                AND date_cloture IS NULL
                AND cloture_par_id IS NULL
                AND proforma_retenue_id IS NULL)
            OR
            (statut = 'CLOTUREE'
                AND date_cloture IS NOT NULL
                AND cloture_par_id IS NOT NULL
                AND proforma_retenue_id IS NOT NULL)
            OR
            (statut = 'ANNULEE'
                AND date_cloture IS NOT NULL
                AND cloture_par_id IS NOT NULL
                AND proforma_retenue_id IS NULL)
        )
);

-- Une seule consultation ouverte à la fois pour une même demande d'achat.
CREATE UNIQUE INDEX ux_consultation_ouverte_par_da
    ON consultation (demande_achat_id)
    WHERE statut = 'OUVERTE';

CREATE TABLE consultation_fournisseur (
    id SERIAL PRIMARY KEY,
    consultation_id INT NOT NULL REFERENCES consultation(id) ON DELETE CASCADE,
    fournisseur_id INT NOT NULL REFERENCES fournisseur(id),
    date_sollicitation TIMESTAMPTZ NOT NULL DEFAULT now(),
    statut VARCHAR(20) NOT NULL DEFAULT 'SOLLICITE'
        CHECK (statut IN ('SOLLICITE', 'REPONDU', 'REFUSE', 'SANS_REPONSE')),
    commentaire TEXT,
    CONSTRAINT uq_consultation_fournisseur
        UNIQUE (consultation_id, fournisseur_id)
);

-- Rattachement de la pro-forma à sa consultation + qualité de l'offre.
ALTER TABLE proforma_fournisseur
    ADD COLUMN consultation_id INT REFERENCES consultation(id),
    ADD COLUMN date_reception DATE,
    ADD COLUMN note_qualite NUMERIC(3, 1);

ALTER TABLE proforma_fournisseur
    ADD CONSTRAINT ck_proforma_note_qualite
        CHECK (note_qualite IS NULL OR note_qualite BETWEEN 0 AND 5),
    ADD CONSTRAINT ck_proforma_delai
        CHECK (delai_annonce_jours IS NULL OR delai_annonce_jours >= 0);

-- Un fournisseur ne remet qu'une pro-forma par consultation.
CREATE UNIQUE INDEX ux_proforma_consultation_fournisseur
    ON proforma_fournisseur (consultation_id, fournisseur_id)
    WHERE consultation_id IS NOT NULL;

CREATE INDEX ix_consultation_da
    ON consultation (demande_achat_id);

CREATE INDEX ix_consultation_statut
    ON consultation (statut);

CREATE INDEX ix_consultation_fournisseur_fournisseur
    ON consultation_fournisseur (fournisseur_id);

CREATE INDEX ix_proforma_consultation
    ON proforma_fournisseur (consultation_id);

-- ----------------------------------------------------------------------------
-- Contrôles d'intégrité
-- ----------------------------------------------------------------------------

-- Une pro-forma rattachée à une consultation doit porter sur la même demande
-- d'achat et sur un fournisseur effectivement sollicité.
CREATE OR REPLACE FUNCTION verifier_proforma_consultation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_da_id INT;
BEGIN
    IF NEW.consultation_id IS NULL THEN
        RETURN NEW;
    END IF;

    SELECT demande_achat_id
      INTO v_da_id
      FROM consultation
     WHERE id = NEW.consultation_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Consultation % introuvable', NEW.consultation_id;
    END IF;

    IF v_da_id <> NEW.demande_achat_id THEN
        RAISE EXCEPTION
            'La pro-forma doit concerner la même demande d''achat que la consultation';
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM consultation_fournisseur cf
         WHERE cf.consultation_id = NEW.consultation_id
           AND cf.fournisseur_id = NEW.fournisseur_id
    ) THEN
        RAISE EXCEPTION
            'Le fournisseur % n''est pas sollicité dans cette consultation',
            NEW.fournisseur_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_proforma_consultation
    BEFORE INSERT OR UPDATE ON proforma_fournisseur
    FOR EACH ROW EXECUTE FUNCTION verifier_proforma_consultation();

-- La pro-forma retenue doit appartenir à la consultation et une consultation
-- clôturée doit compter au moins deux offres pour permettre la comparaison.
CREATE OR REPLACE FUNCTION verifier_consultation_retenue()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_nombre_proformas INT;
BEGIN
    IF NEW.proforma_retenue_id IS NOT NULL THEN
        IF NOT EXISTS (
            SELECT 1
              FROM proforma_fournisseur p
             WHERE p.id = NEW.proforma_retenue_id
               AND p.consultation_id = NEW.id
        ) THEN
            RAISE EXCEPTION
                'La pro-forma retenue doit appartenir à la consultation %',
                NEW.id;
        END IF;
    END IF;

    IF NEW.statut = 'CLOTUREE' THEN
        SELECT count(*)
          INTO v_nombre_proformas
          FROM proforma_fournisseur
         WHERE consultation_id = NEW.id;

        IF v_nombre_proformas < 2 THEN
            RAISE EXCEPTION
                'Au moins deux pro-formas sont nécessaires pour clôturer une consultation';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_consultation_retenue
    BEFORE INSERT OR UPDATE ON consultation
    FOR EACH ROW EXECUTE FUNCTION verifier_consultation_retenue();

-- ----------------------------------------------------------------------------
-- Référentiel fournisseurs de démonstration
-- ----------------------------------------------------------------------------

INSERT INTO fournisseur
    (code, raison_sociale, nif, stat, delai_livraison_jours,
     conditions_paiement, tolerance_qte_pct, tolerance_prix_pct, actif)
VALUES
    ('FRS-MINOT',   'Minoterie Centrale Antananarivo',    'NIF-1001', 'STAT-1001',  5, '30 jours fin de mois',      2.00, 1.00, TRUE),
    ('FRS-OCEAN',   'Import Céréales Océan Indien',       'NIF-1002', 'STAT-1002', 12, 'Virement à 45 jours',       1.50, 0.50, TRUE),
    ('FRS-COOP',    'Coopérative Farine Vakinankaratra',  'NIF-1003', 'STAT-1003',  7, 'Comptant avec remise',      3.00, 2.00, TRUE),
    ('FRS-SUD',     'Farines du Sud',                     'NIF-1004', 'STAT-1004',  9, '30 jours net',              2.00, 1.50, TRUE),
    ('FRS-EXPRESS', 'Distribution Express Analamanga',    'NIF-1005', 'STAT-1005',  3, 'Comptant',                  1.00, 0.00, TRUE)
ON CONFLICT (code) DO NOTHING;
