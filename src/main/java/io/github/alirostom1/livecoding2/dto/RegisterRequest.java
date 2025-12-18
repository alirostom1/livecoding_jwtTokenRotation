package io.github.alirostom1.livecoding2.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {
    @NotBlank(message = "email is Required")
    @Email(message = "must be a valid email")
    private String email;
    @NotBlank(message = "password is Required")
    private String password;
    @NotBlank(message = "role is Required")
    private String role;
}
