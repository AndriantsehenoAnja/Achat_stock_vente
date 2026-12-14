package itu.ecole.dev.repository;

import itu.ecole.dev.entity.PaiementFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaiementFournisseurRepository extends JpaRepository<PaiementFournisseur, Integer> {

    Optional<PaiementFournisseur> findByNumeroReglement(String numeroReglement);

    List<PaiementFournisseur> findByFournisseurId(Integer fournisseurId);

    @Query(value = "select prochain_numero_document('PAIEMENT', 'PA')", nativeQuery = true)
    String prochainNumero();

    @Query("""
            select distinct p from PaiementFournisseur p
            join fetch p.fournisseur
            join fetch p.utilisateur
            order by p.datePaiement desc, p.id desc
            """)
    List<PaiementFournisseur> findAllDetails();

    @Query("""
            select distinct p from PaiementFournisseur p
            join fetch p.fournisseur
            join fetch p.utilisateur
            left join fetch p.affectations a
            left join fetch a.factureFournisseur f
            left join fetch f.fournisseur
            where p.id = :id
            """)
    Optional<PaiementFournisseur> findDetailById(@Param("id") Integer id);
}
