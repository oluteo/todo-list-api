package com.todoapi.user;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface UserRepository extends MongoRepository<User, Long>, UserRepositoryCustom {

    // Sign-in needs only the credentials, so the to-dos and sessions are not loaded.
    @Query(value = "{ 'email': ?0 }", fields = "{ 'todos': 0, 'sessions': 0 }")
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
