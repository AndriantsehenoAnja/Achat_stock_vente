package itu.ecole.dev.repository;

import itu.ecole.dev.entity.DemandeAchatLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DemandeAchatLigneRepository extends JpaRepository<DemandeAchatLigne, Integer> {

    List<DemandeAchatLigne> findByDemandeAchatId(Integer demandeAchatId);
}
