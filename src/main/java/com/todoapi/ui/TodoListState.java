package com.todoapi.ui;

import com.todoapi.todo.TodoQuery;
import org.springframework.web.util.UriComponentsBuilder;

public record TodoListState(
        int page, int limit, String status, String search, String sortBy, String sortDir) {

    public static TodoListState of(
            int page, int limit, String status, String search, String sortBy, String sortDir) {
        return new TodoListState(
                Math.max(1, page),
                Math.clamp(limit, 1, 100),
                status,
                search.trim(),
                sortBy,
                sortDir);
    }

    TodoQuery toQuery() {
        return TodoQuery.of(completed(), search, sortBy, sortDir, page, limit);
    }

    public String url(int targetPage) {
        return UriComponentsBuilder.fromPath("/ui/todos")
                .queryParam("page", targetPage)
                .queryParam("limit", limit)
                .queryParam("status", status)
                .queryParam("search", search)
                .queryParam("sortBy", sortBy)
                .queryParam("sortDir", sortDir)
                .build()
                .encode()
                .toUriString();
    }

    private Boolean completed() {
        return switch (status) {
            case "open" -> Boolean.FALSE;
            case "done" -> Boolean.TRUE;
            default -> null;
        };
    }
}
