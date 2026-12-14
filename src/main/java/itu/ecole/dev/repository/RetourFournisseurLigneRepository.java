package itu.ecole.dev.repository;

import itu.ecole.dev.entity.RetourFournisseurLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RetourFournisseurLigneRepository extends JpaRepository<RetourFournisseurLigne, Integer> {

    List<RetourFournisseurLigne> findByRetourFournisseurId(Integer retourFournisseurId);

    void deleteByRetourFournisseurId(Integer retourFournisseurId);
}
