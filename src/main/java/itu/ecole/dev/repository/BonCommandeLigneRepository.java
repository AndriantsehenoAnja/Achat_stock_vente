package itu.ecole.dev.repository;

import itu.ecole.dev.entity.BonCommandeLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BonCommandeLigneRepository extends JpaRepository<BonCommandeLigne, Integer> {

    List<BonCommandeLigne> findByBonCommandeId(Integer bonCommandeId);
}
