package itu.ecole.dev.repository;

import itu.ecole.dev.entity.MouvementStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MouvementStockRepository extends JpaRepository<MouvementStock, Integer> {

    List<MouvementStock> findByArticleIdOrderByDateMouvementDesc(Integer articleId);

    List<MouvementStock> findByDepotId(Integer depotId);
}
