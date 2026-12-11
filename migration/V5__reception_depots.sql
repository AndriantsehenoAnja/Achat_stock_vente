-- Dépôts nécessaires au contrôle des réceptions. Les insertions sont idempotentes.
INSERT INTO depot (code, nom, est_quarantaine) VALUES
    ('DEPOT-STOCK', 'Stock disponible', FALSE),
    ('DEPOT-QUARANTAINE', 'Quarantaine fournisseur', TRUE)
ON CONFLICT (code) DO NOTHING;

-- Une réception peut contenir plusieurs lots du même article dans un même dépôt.
-- La clé d'idempotence des mouvements inclut donc le lot.
DROP INDEX IF EXISTS ux_mouvement_origine;

CREATE UNIQUE INDEX ux_mouvement_origine
    ON mouvement_stock
       (document_origine_type, document_origine_id, article_id, depot_id,
        type_mouvement, COALESCE(numero_lot, ''));
