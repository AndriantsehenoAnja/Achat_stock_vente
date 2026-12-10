package itu.ecole.dev.repository;

import itu.ecole.dev.entity.ApprovalStep;
import itu.ecole.dev.entity.enums.DecisionApprobation;
import itu.ecole.dev.entity.enums.TypeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Integer> {

    List<ApprovalStep> findByTypeDocumentAndDocumentIdOrderByLevelAsc(
            TypeDocument typeDocument, Integer documentId);

    List<ApprovalStep> findByTypeDocumentOrderByDocumentIdAscLevelAsc(
            TypeDocument typeDocument);

    Optional<ApprovalStep> findFirstByTypeDocumentAndDocumentIdAndDecisionOrderByLevelAsc(
            TypeDocument typeDocument, Integer documentId, DecisionApprobation decision);

    long countByTypeDocumentAndDocumentId(
            TypeDocument typeDocument, Integer documentId);
}
