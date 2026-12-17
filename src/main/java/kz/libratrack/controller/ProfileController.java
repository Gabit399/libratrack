package kz.libratrack.controller;

import jakarta.validation.Valid;
import kz.libratrack.dto.ProfileForm;
import kz.libratrack.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public String profile(Model model, Principal principal) {
        model.addAttribute("form", ProfileForm.from(userService.getByEmail(principal.getName())));
        return "profile";
    }

    @PostMapping
    public String update(@Valid @ModelAttribute("form") ProfileForm form, BindingResult result,
                         Principal principal, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "profile";
        }
        userService.updateProfile(principal.getName(), form);
        redirect.addFlashAttribute("success", "Profile saved");
        return "redirect:/profile";
    }
}
