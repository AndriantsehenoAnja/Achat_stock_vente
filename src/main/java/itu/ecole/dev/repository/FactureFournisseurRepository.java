package itu.ecole.dev.repository;

import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.entity.enums.StatutPaiementFacture;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface FactureFournisseurRepository extends JpaRepository<FactureFournisseur, Integer> {

    boolean existsByBonCommandeId(Integer bonCommandeId);

    boolean existsByFournisseurIdAndNumeroFactureFournisseur(
            Integer fournisseurId, String numeroFactureFournisseur);

    Optional<FactureFournisseur> findByNumeroInterne(String numeroInterne);

    Optional<FactureFournisseur> findByBonCommandeId(Integer bonCommandeId);

    Optional<FactureFournisseur> findByFournisseurIdAndNumeroFactureFournisseur(
            Integer fournisseurId, String numeroFactureFournisseur);

    List<FactureFournisseur> findByStatutValidation(StatutValidationFacture statutValidation);

    List<FactureFournisseur> findByStatutPaiement(StatutPaiementFacture statutPaiement);

    List<FactureFournisseur> findByFournisseurId(Integer fournisseurId);

    @Query(value = "select prochain_numero_document('FACTURE', 'FF')", nativeQuery = true)
    String prochainNumero();

    @Query("""
            select distinct f from FactureFournisseur f
            join fetch f.fournisseur
            left join fetch f.bonCommande bc
            left join fetch bc.fournisseur
            order by f.dateFacture desc, f.id desc
            """)
    List<FactureFournisseur> findAllDetails();

    @Query("""
            select distinct f from FactureFournisseur f
            join fetch f.fournisseur
            left join fetch f.bonCommande bc
            left join fetch bc.fournisseur
            left join fetch f.valideePar
            left join fetch f.lignes l
            left join fetch l.article
            left join fetch l.bonCommandeLigne bl
            left join fetch bl.article
            left join fetch l.receiptLine
            where f.id = :id
            """)
    Optional<FactureFournisseur> findDetailById(@Param("id") Integer id);

    @Query("""
            select distinct f from FactureFournisseur f
            join fetch f.fournisseur
            left join fetch f.bonCommande bc
            left join fetch bc.fournisseur
            where f.statutValidation in :statuts
              and f.statutPaiement <> :soldee
            order by f.dateEcheance asc, f.id asc
            """)
    List<FactureFournisseur> findPayables(
            @Param("statuts") Collection<StatutValidationFacture> statuts,
            @Param("soldee") StatutPaiementFacture soldee);
}
