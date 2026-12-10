package itu.ecole.dev.repository;

import itu.ecole.dev.entity.ProformaFournisseurLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProformaFournisseurLigneRepository extends JpaRepository<ProformaFournisseurLigne, Integer> {

    List<ProformaFournisseurLigne> findByProformaFournisseurId(Integer proformaFournisseurId);
}
