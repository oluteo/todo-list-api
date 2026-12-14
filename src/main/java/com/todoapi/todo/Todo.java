package com.todoapi.todo;

import java.time.Instant;

// A to-do, stored inside its owner's user document.
public class Todo {

    private long todoId;

    private String title;

    private String description;

    private boolean completed;

    private long version;

    private Instant createdAt;

    private Instant updatedAt;

    protected Todo() {}

    public Todo(long todoId, String title, String description, boolean completed, Instant now) {
        this.todoId = todoId;
        this.createdAt = now;
        apply(title, description, completed, now);
    }

    // Each change bumps the version, so a write based on an older read can be detected.
    public void update(String title, String description, boolean completed, Instant now) {
        apply(title, description, completed, now);
        version++;
    }

    private void apply(String title, String description, boolean completed, Instant now) {
        this.title = title;
        this.description = description;
        this.completed = completed;
        this.updatedAt = now;
    }

    public long getTodoId() {
        return todoId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isCompleted() {
        return completed;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
