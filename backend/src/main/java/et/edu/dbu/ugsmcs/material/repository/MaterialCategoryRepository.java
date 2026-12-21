package et.edu.dbu.ugsmcs.material.repository;

import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialCategoryRepository extends JpaRepository<MaterialCategory, Long> {

    boolean existsByName(String name);
}