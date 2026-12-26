package com.medicare.repository;
import java.util.Optional;
import com.medicare.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {

    boolean existsByNameIgnoreCase(String name);
    Optional<Role> findByNameIgnoreCase(String name);

}
