package com.ht.wifiadmin.repository;

import com.ht.wifiadmin.model.jpa.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Spring Data repository for application users (authentication / authorization). */
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    /**
     * Looks up a user by username for authentication.
     *
     * @param username the unique username
     * @return the matching user, or empty if none
     */
    Optional<UserEntity> findByUsername(String username);
}
