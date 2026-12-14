package com.todoapi.todo;

import com.todoapi.common.exception.BadRequestException;
import org.springframework.data.domain.Sort;

public record TodoQuery(
        Boolean completed,
        String search,
        TodoSortField sortBy,
        Sort.Direction direction,
        int page,
        int limit) {

    public static TodoQuery of(
            Boolean completed, String search, String sortBy, String sortDir, int page, int limit) {
        Sort.Direction direction =
                Sort.Direction.fromOptionalString(sortDir)
                        .orElseThrow(() ->
                                new BadRequestException("sortDir must be either asc or desc"));
        String term = search == null || search.isBlank() ? null : search.trim();
        return new TodoQuery(completed, term, TodoSortField.parse(sortBy), direction, page, limit);
    }
}
