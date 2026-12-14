package com.todoapi.todo;

import com.todoapi.common.PageResponse;
import com.todoapi.todo.dto.CreateTodoRequest;
import com.todoapi.todo.dto.TodoResponse;
import com.todoapi.todo.dto.TodoStatsResponse;
import com.todoapi.todo.dto.UpdateTodoRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/todos")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @PostMapping
    public ResponseEntity<TodoResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateTodoRequest request) {
        TodoResponse created = todoService.create(userId(jwt), request);
        URI location =
                ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(created.id())
                        .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public PageResponse<TodoResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit,
            @RequestParam(required = false) Boolean completed,
            @RequestParam(required = false) @Size(max = 200) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return todoService.list(
                userId(jwt), TodoQuery.of(completed, search, sortBy, sortDir, page, limit));
    }

    @GetMapping("/stats")
    public TodoStatsResponse stats(@AuthenticationPrincipal Jwt jwt) {
        return todoService.stats(userId(jwt));
    }

    @GetMapping("/{id}")
    public TodoResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return todoService.get(userId(jwt), id);
    }

    @PutMapping("/{id}")
    public TodoResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @Valid @RequestBody UpdateTodoRequest request) {
        return todoService.update(userId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        todoService.delete(userId(jwt), id);
    }

    private static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
