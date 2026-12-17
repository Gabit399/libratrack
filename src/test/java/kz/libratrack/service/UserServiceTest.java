package kz.libratrack.service;

import kz.libratrack.dto.RegisterForm;
import kz.libratrack.entity.Role;
import kz.libratrack.entity.User;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Mock
    private UserRepository userRepository;

    private UserService userService;
    private RegisterForm form;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder);
        form = new RegisterForm();
        form.setFullName("Test Reader");
        form.setEmail(" Test@University.KZ ");
        form.setStudentId("220103999");
        form.setPassword("password123");
    }

    @Test
    void registerCreatesReaderWithHashedPassword() {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User user = userService.register(form);

        assertThat(user.getEmail()).isEqualTo("test@university.kz");
        assertThat(user.getRole()).isEqualTo(Role.READER);
        assertThat(user.getPassword()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", user.getPassword())).isTrue();
    }

    @Test
    void registerFailsWhenEmailIsTaken() {
        when(userRepository.existsByEmail("test@university.kz")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(form)).isInstanceOf(BusinessException.class);
    }
}
