package com.todoapi.user;

import com.todoapi.auth.RefreshSession;
import com.todoapi.todo.Todo;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

// Each method changes one user document in a single write, which MongoDB applies atomically. A
// standalone server has no multi-document transactions, so data that must change together lives in
// one document.
public interface UserRepositoryCustom {

    record TodoCounts(long total, long completed) {}

    Optional<Long> findTodoOwner(long todoId);

    Optional<Todo> findTodo(long userId, long todoId);

    // Returns false when the user already has maxTodos to-dos.
    boolean insertTodo(long userId, Todo todo, int maxTodos);

    // Stores the to-do only if its stored version still equals expectedVersion.
    boolean updateTodo(long userId, long expectedVersion, Todo todo);

    boolean deleteTodo(long userId, long todoId);

    Page<Todo> searchTodos(long userId, Boolean completed, String titleContains, Pageable pageable);

    TodoCounts countTodos(long userId);

    // Returns the user with only the session whose token hash matches.
    Optional<User> findSessionByTokenHash(String tokenHash);

    // Revokes the presented session and adds its replacement in one write. Returns false when the
    // presented session is no longer active.
    boolean rotateSession(
            long userId,
            String presentedHash,
            RefreshSession replacement,
            Instant now,
            int maxSessions);

    void issueSession(long userId, RefreshSession session, Instant now, int maxSessions);

    void revokeSession(String tokenHash, Instant now);

    void revokeAllSessions(long userId, Instant now);
}
