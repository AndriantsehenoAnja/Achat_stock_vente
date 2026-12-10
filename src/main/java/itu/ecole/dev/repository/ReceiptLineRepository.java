package itu.ecole.dev.repository;

import itu.ecole.dev.entity.ReceiptLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReceiptLineRepository extends JpaRepository<ReceiptLine, Integer> {

    List<ReceiptLine> findByReceptionId(Integer receptionId);
}
