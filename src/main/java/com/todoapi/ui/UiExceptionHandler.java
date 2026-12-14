package com.todoapi.ui;

import com.todoapi.common.exception.BadRequestException;
import com.todoapi.common.exception.ConflictException;
import com.todoapi.common.exception.ForbiddenException;
import com.todoapi.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice(basePackages = "com.todoapi.ui")
@Order(Ordered.HIGHEST_PRECEDENCE)
class UiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(UiExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    ModelAndView notFound(ResourceNotFoundException ex) {
        return errorPage(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    ModelAndView forbidden() {
        return errorPage(HttpStatus.FORBIDDEN, "You can only view and change your own to-dos.");
    }

    @ExceptionHandler(BadRequestException.class)
    ModelAndView badRequest(BadRequestException ex) {
        return errorPage(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    ModelAndView conflict(ConflictException ex) {
        return errorPage(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(TypeMismatchException.class)
    ModelAndView invalidValue() {
        return errorPage(HttpStatus.BAD_REQUEST, "The request contains an invalid value.");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ModelAndView concurrentUpdate() {
        return errorPage(
                HttpStatus.CONFLICT,
                "This to-do was changed by another request. Go back and try again.");
    }

    @ExceptionHandler(Exception.class)
    ModelAndView unexpected(Exception ex) {
        log.error("Unhandled exception in the web UI", ex);
        return errorPage(
                HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.");
    }

    private static ModelAndView errorPage(HttpStatus status, String message) {
        ModelAndView view = new ModelAndView("ui/error");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("heading", status.getReasonPhrase());
        view.addObject("message", message);
        return view;
    }
}
