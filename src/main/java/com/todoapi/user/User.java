package com.todoapi.user;

import com.todoapi.auth.RefreshSession;
import com.todoapi.todo.Todo;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

// One account, with its to-dos and login sessions embedded. Each request reads or writes the whole
// account in one operation. The sparse unique indexes keep to-do ids and token hashes unique across
// all users.
@Document("users")
@CompoundIndexes({
    @CompoundIndex(
            name = "todo_id_unique",
            def = "{'todos.todoId': 1}",
            unique = true,
            sparse = true),
    @CompoundIndex(
            name = "session_token_unique",
            def = "{'sessions.tokenHash': 1}",
            unique = true,
            sparse = true)
})
public class User {

    @Id private Long id;

    private String name;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;

    private Instant createdAt;

    private List<Todo> todos = new ArrayList<>();

    private List<RefreshSession> sessions = new ArrayList<>();

    protected User() {}

    public User(
            long id,
            String name,
            String email,
            String passwordHash,
            Instant createdAt,
            List<RefreshSession> sessions) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
        this.sessions = new ArrayList<>(sessions);
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public List<Todo> getTodos() {
        return todos;
    }

    public List<RefreshSession> getSessions() {
        return sessions;
    }
}
