package com.aichat.repository;

import com.aichat.entity.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    // Get all users except AI_BOT, ordered by online status then username
    @Query(value = "{ 'username': { $ne: 'AI_BOT' } }", sort = "{ 'online': -1, 'username': 1 }")
    List<User> findAllRegularUsersOrderedByStatus();

    Optional<User> findByUsernameIgnoreCase(String username);
}
