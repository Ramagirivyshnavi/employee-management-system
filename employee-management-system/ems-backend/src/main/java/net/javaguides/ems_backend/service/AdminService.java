
package net.javaguides.ems_backend.service;

import net.javaguides.ems_backend.dto.AdminRegistrationDto;
import net.javaguides.ems_backend.entity.Admin;
import net.javaguides.ems_backend.repository.AdminRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AdminService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Admin registerFirstAdmin(AdminRegistrationDto dto) {

        if (dto == null
                || dto.getName() == null
                || dto.getName().isBlank()
                || dto.getEmail() == null
                || dto.getEmail().isBlank()
                || dto.getPassword() == null
                || dto.getPassword().length() < 8) {

            throw new IllegalArgumentException(
                    "Enter a name, valid email, and password of at least 8 characters."
            );
        }

        String name = dto.getName().trim();
        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address."
            );
        }

        if (adminRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists."
            );
        }

        Admin admin = new Admin();
        admin.setName(name);
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(dto.getPassword()));

        return adminRepository.save(admin);
    }
}



