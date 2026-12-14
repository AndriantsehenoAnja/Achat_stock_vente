package itu.ecole.dev.repository;

import itu.ecole.dev.entity.FactureFournisseurLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FactureFournisseurLigneRepository extends JpaRepository<FactureFournisseurLigne, Integer> {

    List<FactureFournisseurLigne> findByFactureFournisseurId(Integer factureFournisseurId);

    void deleteByFactureFournisseurId(Integer factureFournisseurId);
}
