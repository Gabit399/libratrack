package kz.libratrack.controller;

import kz.libratrack.entity.User;
import kz.libratrack.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

@ControllerAdvice(assignableTypes = {
        CatalogController.class, LoanController.class, ProfileController.class, AdminController.class})
@RequiredArgsConstructor
public class CurrentUserAdvice {

    private final UserService userService;

    @ModelAttribute("currentUser")
    public User currentUser(Principal principal) {
        return userService.getByEmail(principal.getName());
    }
}
