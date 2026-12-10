package itu.ecole.dev.repository;

import itu.ecole.dev.entity.CentreCout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CentreCoutRepository extends JpaRepository<CentreCout, Integer> {

    Optional<CentreCout> findByCode(String code);
}
