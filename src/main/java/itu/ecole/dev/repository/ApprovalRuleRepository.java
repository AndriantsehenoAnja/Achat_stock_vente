package itu.ecole.dev.repository;

import itu.ecole.dev.entity.ApprovalRule;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.TypeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApprovalRuleRepository extends JpaRepository<ApprovalRule, Integer> {

    List<ApprovalRule> findByTypeDocumentOrderByNiveauAsc(TypeDocument typeDocument);

    Optional<ApprovalRule> findByTypeDocumentAndNiveau(TypeDocument typeDocument, Integer niveau);

    List<ApprovalRule> findByTypeDocumentAndRoleApprobateurOrderByNiveauAsc(
            TypeDocument typeDocument, RoleUtilisateur roleApprobateur);
}
