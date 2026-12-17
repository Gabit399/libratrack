package kz.libratrack.service;

import kz.libratrack.dto.ProfileForm;
import kz.libratrack.dto.RegisterForm;
import kz.libratrack.entity.Role;
import kz.libratrack.entity.User;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.exception.NotFoundException;
import kz.libratrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String email) {
        User user = userRepository.findByEmail(normalize(email))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .build();
    }

    public User getByEmail(String email) {
        return userRepository.findByEmail(normalize(email))
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public User register(RegisterForm form) {
        String email = normalize(form.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("An account with this email already exists");
        }
        return userRepository.save(User.builder()
                .fullName(form.getFullName().trim())
                .email(email)
                .studentId(form.getStudentId().trim())
                .password(passwordEncoder.encode(form.getPassword()))
                .role(Role.READER)
                .build());
    }

    @Transactional
    public void updateProfile(String email, ProfileForm form) {
        User user = getByEmail(email);
        user.setFullName(form.getFullName().trim());
        user.setStudentId(form.getStudentId() == null ? null : form.getStudentId().trim());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
