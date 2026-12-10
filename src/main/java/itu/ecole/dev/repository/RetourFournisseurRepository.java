package itu.ecole.dev.repository;

import itu.ecole.dev.entity.RetourFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface RetourFournisseurRepository extends JpaRepository<RetourFournisseur, Integer> {

    Optional<RetourFournisseur> findByNumero(String numero);

    List<RetourFournisseur> findByFournisseurId(Integer fournisseurId);
}
