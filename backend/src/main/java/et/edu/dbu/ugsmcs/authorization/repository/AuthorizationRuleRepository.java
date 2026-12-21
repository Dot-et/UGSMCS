package et.edu.dbu.ugsmcs.authorization.repository;

import et.edu.dbu.ugsmcs.authorization.entity.AuthorizationRule;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthorizationRuleRepository extends JpaRepository<AuthorizationRule, Long> {

    @Query("select r from AuthorizationRule r where r.category.id = :categoryId")
    Optional<AuthorizationRule> findByCategoryId(@Param("categoryId") Long categoryId);
}