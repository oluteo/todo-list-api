package com.todoapi.todo;

import com.todoapi.common.IdGenerator;
import com.todoapi.common.PageResponse;
import com.todoapi.common.exception.ConflictException;
import com.todoapi.common.exception.ForbiddenException;
import com.todoapi.common.exception.ResourceNotFoundException;
import com.todoapi.config.LimitProperties;
import com.todoapi.todo.dto.CreateTodoRequest;
import com.todoapi.todo.dto.TodoResponse;
import com.todoapi.todo.dto.TodoStatsResponse;
import com.todoapi.todo.dto.UpdateTodoRequest;
import com.todoapi.user.UserRepository;
import com.todoapi.user.UserRepositoryCustom.TodoCounts;
import java.time.Instant;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class TodoService {

    private static final int MAX_ID_ATTEMPTS = 5;

    private final UserRepository users;
    private final IdGenerator ids;
    private final LimitProperties limits;

    public TodoService(UserRepository users, IdGenerator ids, LimitProperties limits) {
        this.users = users;
        this.ids = ids;
        this.limits = limits;
    }

    public TodoResponse create(long userId, CreateTodoRequest request) {
        String title = request.title().trim();
        String description = normalizeDescription(request.description());
        boolean completed = Boolean.TRUE.equals(request.completed());
        Instant now = Instant.now();
        for (int attempt = 1; ; attempt++) {
            Todo todo = new Todo(ids.next(), title, description, completed, now);
            try {
                if (!users.insertTodo(userId, todo, limits.maxTodosPerUser())) {
                    throw new ConflictException(
                            "You can have at most " + limits.maxTodosPerUser() + " to-dos");
                }
                return TodoResponse.from(todo);
            } catch (DuplicateKeyException ex) {
                // Another instance can generate the same id, so retry with a new one.
                if (attempt == MAX_ID_ATTEMPTS) {
                    throw ex;
                }
            }
        }
    }

    public TodoResponse get(long userId, long todoId) {
        return TodoResponse.from(findOwned(userId, todoId));
    }

    public PageResponse<TodoResponse> list(long userId, TodoQuery query) {
        Sort sort = Sort.by(query.direction(), query.sortBy().property());
        // The id tie-breaker keeps page boundaries stable when sort values repeat.
        if (query.sortBy() != TodoSortField.ID) {
            sort = sort.and(Sort.by(query.direction(), "id"));
        }
        Pageable pageable = PageRequest.of(query.page() - 1, query.limit(), sort);
        return PageResponse.from(
                users.searchTodos(userId, query.completed(), query.search(), pageable)
                        .map(TodoResponse::from));
    }

    public TodoStatsResponse stats(long userId) {
        TodoCounts counts = users.countTodos(userId);
        return TodoStatsResponse.of(counts.total(), counts.completed());
    }

    public TodoResponse update(long userId, long todoId, UpdateTodoRequest request) {
        Todo todo = findOwned(userId, todoId);
        boolean completed = request.completed() != null ? request.completed() : todo.isCompleted();
        return replace(
                userId,
                todo,
                request.title().trim(),
                normalizeDescription(request.description()),
                completed);
    }

    public TodoResponse toggle(long userId, long todoId) {
        Todo todo = findOwned(userId, todoId);
        return replace(userId, todo, todo.getTitle(), todo.getDescription(), !todo.isCompleted());
    }

    public void delete(long userId, long todoId) {
        if (!users.deleteTodo(userId, todoId)) {
            throw missingTodo(todoId);
        }
    }

    private Todo findOwned(long userId, long todoId) {
        return users.findTodo(userId, todoId).orElseThrow(() -> missingTodo(todoId));
    }

    // An id that belongs to another user is 403. An unknown id is 404.
    private RuntimeException missingTodo(long todoId) {
        return users.findTodoOwner(todoId).isPresent()
                ? new ForbiddenException("Forbidden")
                : new ResourceNotFoundException("Todo not found");
    }

    private TodoResponse replace(
            long userId, Todo todo, String title, String description, boolean completed) {
        long expectedVersion = todo.getVersion();
        todo.update(title, description, completed, Instant.now());
        if (!users.updateTodo(userId, expectedVersion, todo)) {
            throw new OptimisticLockingFailureException("Todo was changed by another request");
        }
        return TodoResponse.from(todo);
    }

    private static String normalizeDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
