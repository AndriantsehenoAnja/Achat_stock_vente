package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Integer> {

    Optional<Article> findByReference(String reference);

    List<Article> findByActifTrue();
}
