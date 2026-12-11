package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Depot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DepotRepository extends JpaRepository<Depot, Integer> {

    Optional<Depot> findByCode(String code);

    List<Depot> findByEstQuarantaineTrue();

    List<Depot> findByEstQuarantaineFalse();
}
