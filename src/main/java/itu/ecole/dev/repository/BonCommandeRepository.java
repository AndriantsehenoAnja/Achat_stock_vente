package itu.ecole.dev.repository;

import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.enums.StatutBonCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BonCommandeRepository extends JpaRepository<BonCommande, Integer> {

    Optional<BonCommande> findByNumero(String numero);

    List<BonCommande> findByStatut(StatutBonCommande statut);

    List<BonCommande> findByFournisseurId(Integer fournisseurId);

    @Query("select count(ligne) > 0 from BonCommandeLigne ligne where ligne.demandeAchatLigne.demandeAchat.id = :demandeAchatId")
    boolean existePourDemande(@Param("demandeAchatId") Integer demandeAchatId);

    @Query("select distinct bc from BonCommande bc join bc.lignes ligne join ligne.demandeAchatLigne daLigne where daLigne.demandeAchat.id = :demandeAchatId")
    Optional<BonCommande> trouverPourDemande(@Param("demandeAchatId") Integer demandeAchatId);

    @Query(value = "select prochain_numero_document('BC', 'BC')", nativeQuery = true)
    String prochainNumero();
}
