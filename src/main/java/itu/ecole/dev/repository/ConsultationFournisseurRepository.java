package itu.ecole.dev.repository;

import itu.ecole.dev.entity.ConsultationFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ConsultationFournisseurRepository extends JpaRepository<ConsultationFournisseur, Integer> {

    @Query("""
            select s from ConsultationFournisseur s
            join fetch s.fournisseur
            where s.consultation.id = :consultationId
            order by s.fournisseur.raisonSociale asc
            """)
    List<ConsultationFournisseur> findAvecFournisseur(@Param("consultationId") Integer consultationId);

    Optional<ConsultationFournisseur> findByConsultationIdAndFournisseurId(
            Integer consultationId, Integer fournisseurId);

    Optional<ConsultationFournisseur> findByIdAndConsultationId(
            Integer id, Integer consultationId);

    boolean existsByConsultationIdAndFournisseurId(Integer consultationId, Integer fournisseurId);
}
