package com.todoapi.todo;

import com.todoapi.common.exception.BadRequestException;
import java.util.Arrays;

public enum TodoSortField {
    ID("id"),
    TITLE("title"),
    CREATED_AT("createdAt"),
    UPDATED_AT("updatedAt");

    private final String property;

    TodoSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static TodoSortField parse(String value) {
        return Arrays.stream(values())
                .filter(field -> field.property.equals(value))
                .findFirst()
                .orElseThrow(() ->
                        new BadRequestException(
                                "sortBy must be one of: id, title, createdAt, updatedAt"));
    }
}
