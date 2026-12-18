package com.phcanh.customerservice.service;

import com.phcanh.customerservice.dto.LoginRequest;
import com.phcanh.customerservice.dto.RegisterRequest;
import com.phcanh.customerservice.entity.Customer;
import com.phcanh.customerservice.entity.CustomerStatus;
import com.phcanh.customerservice.entity.Role;
import com.phcanh.customerservice.exception.BadRequestException;
import com.phcanh.customerservice.exception.ConflictException;
import com.phcanh.customerservice.exception.UnauthorizedException;
import com.phcanh.customerservice.repository.CustomerAddressRepository;
import com.phcanh.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomerServiceTest {

    private final CustomerRepository repository = mock(CustomerRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final CustomerService service =
            new CustomerService(repository, mock(CustomerAddressRepository.class), encoder);

    @Test
    void wrongPasswordIsUnauthorized() {
        Customer c = new Customer();
        c.setPasswordHash(encoder.encode("123456"));
        when(repository.findByEmail("a@x.com")).thenReturn(Optional.of(c));
        assertThrows(UnauthorizedException.class, () -> service.login(new LoginRequest("A@x.com", "sai-mat-khau")));
    }

    @Test
    void passwordOver72BytesIsRejectedNotCrashed() {
        String vn = "ệ".repeat(30); // 30 ký tự nhưng 90 byte UTF-8
        assertThrows(BadRequestException.class,
                () -> service.register(new RegisterRequest("a@x.com", vn, "An", null)));
        Customer c = new Customer();
        c.setPasswordHash(encoder.encode("123456"));
        when(repository.findByEmail("a@x.com")).thenReturn(Optional.of(c));
        assertThrows(UnauthorizedException.class, () -> service.login(new LoginRequest("a@x.com", vn)));
    }

    @Test
    void duplicateEmailAndLockingAdminAreConflicts() {
        when(repository.existsByEmail("a@x.com")).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> service.register(new RegisterRequest("a@x.com", "123456", "An", null)));

        Customer admin = new Customer();
        admin.setRole(Role.ADMIN);
        when(repository.findById(2L)).thenReturn(Optional.of(admin));
        assertThrows(ConflictException.class, () -> service.updateStatus(2L, CustomerStatus.LOCKED));
    }
}
