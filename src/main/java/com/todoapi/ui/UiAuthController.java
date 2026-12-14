package com.todoapi.ui;

import com.todoapi.auth.AuthService;
import com.todoapi.auth.dto.RegisterRequest;
import com.todoapi.common.exception.ConflictException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
class UiAuthController {

    private final AuthService authService;

    UiAuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/ui")
    String home() {
        return "redirect:/ui/todos";
    }

    @GetMapping("/ui/login")
    String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            @RequestParam(required = false) String registered,
            Model model) {
        model.addAttribute("loginFailed", error != null);
        model.addAttribute("loggedOut", logout != null);
        model.addAttribute("registered", registered != null);
        return "ui/login";
    }

    @GetMapping("/ui/register")
    String registerPage(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "ui/register";
    }

    @PostMapping("/ui/register")
    String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult binding) {
        if (binding.hasErrors()) {
            return "ui/register";
        }
        try {
            authService.createAccount(
                    new RegisterRequest(form.getName(), form.getEmail(), form.getPassword()));
        } catch (ConflictException ex) {
            binding.rejectValue("email", "duplicate", ex.getMessage());
            return "ui/register";
        }
        return "redirect:/ui/login?registered";
    }
}
