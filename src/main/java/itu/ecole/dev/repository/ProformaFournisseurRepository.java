package itu.ecole.dev.repository;

import itu.ecole.dev.entity.ProformaFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProformaFournisseurRepository extends JpaRepository<ProformaFournisseur, Integer> {

    List<ProformaFournisseur> findByDemandeAchatId(Integer demandeAchatId);

    List<ProformaFournisseur> findByDemandeAchatIdAndEstRetenueTrue(Integer demandeAchatId);

    List<ProformaFournisseur> findByConsultationId(Integer consultationId);

    Optional<ProformaFournisseur> findByConsultationIdAndFournisseurId(
            Integer consultationId, Integer fournisseurId);

    boolean existsByConsultationIdAndFournisseurId(Integer consultationId, Integer fournisseurId);

    boolean existsByFournisseurIdAndNumeroProforma(Integer fournisseurId, String numeroProforma);

    boolean existsByFournisseurIdAndNumeroProformaAndIdNot(
            Integer fournisseurId, String numeroProforma, Integer id);

    long countByConsultationIsNotNull();

    /**
     * Retire la sélection précédente avant de retenir une nouvelle offre sur
     * une même demande d'achat.
     */
    @Modifying
    @Query("""
            update ProformaFournisseur p
               set p.estRetenue = false
             where p.demandeAchat.id = :demandeAchatId
               and p.estRetenue = true
            """)
    int retirerRetenues(@Param("demandeAchatId") Integer demandeAchatId);

    /**
     * Charge les pro-formas d'une consultation avec leurs lignes et articles.
     */
    @Query("""
            select distinct p from ProformaFournisseur p
            join fetch p.fournisseur f
            left join fetch p.lignes l
            left join fetch l.article
            where p.consultation.id = :consultationId
            order by f.raisonSociale asc
            """)
    List<ProformaFournisseur> findDetailByConsultationId(@Param("consultationId") Integer consultationId);
}
