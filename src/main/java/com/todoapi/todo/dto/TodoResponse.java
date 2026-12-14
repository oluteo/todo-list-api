package com.todoapi.todo.dto;

import com.todoapi.todo.Todo;
import java.time.Instant;

public record TodoResponse(
        Long id,
        String title,
        String description,
        boolean completed,
        Instant createdAt,
        Instant updatedAt) {

    public static TodoResponse from(Todo todo) {
        return new TodoResponse(
                todo.getTodoId(),
                todo.getTitle(),
                todo.getDescription(),
                todo.isCompleted(),
                todo.getCreatedAt(),
                todo.getUpdatedAt());
    }
}
