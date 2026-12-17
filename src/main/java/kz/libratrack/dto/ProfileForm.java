package kz.libratrack.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kz.libratrack.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileForm {

    @NotBlank(message = "Enter your full name")
    @Size(max = 100, message = "Full name must be at most 100 characters")
    private String fullName;

    @Size(max = 20, message = "Student ID must be at most 20 characters")
    private String studentId;

    public static ProfileForm from(User user) {
        return new ProfileForm(user.getFullName(), user.getStudentId());
    }
}
