package kz.libratrack.controller;

import jakarta.servlet.http.HttpServletRequest;
import kz.libratrack.exception.BusinessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice(assignableTypes = {LoanController.class, AdminController.class})
public class WebExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException e, HttpServletRequest request, RedirectAttributes redirect) {
        return redirectWithError(e.getMessage(), request, redirect);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public String handleConflict(HttpServletRequest request, RedirectAttributes redirect) {
        return redirectWithError("Someone changed this record at the same time. Please try again.", request, redirect);
    }

    private static String redirectWithError(String message, HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", message);
        return request.isUserInRole("LIBRARIAN") ? "redirect:/admin" : "redirect:/loans";
    }
}
