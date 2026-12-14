package com.todoapi.ui;

import com.todoapi.todo.dto.TodoResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TodoForm {

    @NotBlank
    @Size(max = 200)
    private String title;

    @Size(max = 2000)
    private String description;

    private boolean completed;

    static TodoForm from(TodoResponse todo) {
        TodoForm form = new TodoForm();
        form.setTitle(todo.title());
        form.setDescription(todo.description());
        form.setCompleted(todo.completed());
        return form;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
