package com.todoapi.ui;

import com.todoapi.auth.AccountUserDetails;
import com.todoapi.common.PageResponse;
import com.todoapi.todo.TodoService;
import com.todoapi.todo.dto.CreateTodoRequest;
import com.todoapi.todo.dto.TodoResponse;
import com.todoapi.todo.dto.UpdateTodoRequest;
import jakarta.validation.Valid;
import java.util.regex.Pattern;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ui/todos")
class UiTodoController {

    private static final String LIST_PATH = "/ui/todos";
    private static final Pattern SAFE_RETURN_PATH = Pattern.compile("/ui/todos(\\?[\\w.~%&=+-]*)?");

    private final TodoService todoService;

    UiTodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @ModelAttribute("userEmail")
    String userEmail(@AuthenticationPrincipal AccountUserDetails user) {
        return user.getUsername();
    }

    @GetMapping
    String list(
            @AuthenticationPrincipal AccountUserDetails user,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            Model model) {
        TodoListState state = TodoListState.of(page, limit, status, search, sortBy, sortDir);
        PageResponse<TodoResponse> result = todoService.list(user.getId(), state.toQuery());
        model.addAttribute("state", state);
        model.addAttribute("result", result);
        model.addAttribute("stats", todoService.stats(user.getId()));
        return "ui/todos";
    }

    @GetMapping("/new")
    String newForm(Model model) {
        model.addAttribute("form", new TodoForm());
        return "ui/todo-form";
    }

    @PostMapping
    String create(
            @AuthenticationPrincipal AccountUserDetails user,
            @Valid @ModelAttribute("form") TodoForm form,
            BindingResult binding,
            RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "ui/todo-form";
        }
        todoService.create(
                user.getId(),
                new CreateTodoRequest(form.getTitle(), form.getDescription(), form.isCompleted()));
        redirect.addFlashAttribute("message", "To-do created.");
        return "redirect:" + LIST_PATH;
    }

    @GetMapping("/{id}/edit")
    String editForm(
            @AuthenticationPrincipal AccountUserDetails user, @PathVariable long id, Model model) {
        TodoResponse todo = todoService.get(user.getId(), id);
        model.addAttribute("form", TodoForm.from(todo));
        model.addAttribute("todoId", id);
        return "ui/todo-form";
    }

    @PostMapping("/{id}")
    String update(
            @AuthenticationPrincipal AccountUserDetails user,
            @PathVariable long id,
            @Valid @ModelAttribute("form") TodoForm form,
            BindingResult binding,
            Model model,
            RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("todoId", id);
            return "ui/todo-form";
        }
        todoService.update(
                user.getId(),
                id,
                new UpdateTodoRequest(form.getTitle(), form.getDescription(), form.isCompleted()));
        redirect.addFlashAttribute("message", "To-do saved.");
        return "redirect:" + LIST_PATH;
    }

    @PostMapping("/{id}/toggle")
    String toggle(
            @AuthenticationPrincipal AccountUserDetails user,
            @PathVariable long id,
            @RequestParam(required = false) String returnTo) {
        todoService.toggle(user.getId(), id);
        return "redirect:" + safeReturnPath(returnTo);
    }

    @PostMapping("/{id}/delete")
    String delete(
            @AuthenticationPrincipal AccountUserDetails user,
            @PathVariable long id,
            @RequestParam(required = false) String returnTo,
            RedirectAttributes redirect) {
        todoService.delete(user.getId(), id);
        redirect.addFlashAttribute("message", "To-do deleted.");
        return "redirect:" + safeReturnPath(returnTo);
    }

    private static String safeReturnPath(String returnTo) {
        return returnTo != null && SAFE_RETURN_PATH.matcher(returnTo).matches()
                ? returnTo
                : LIST_PATH;
    }
}
