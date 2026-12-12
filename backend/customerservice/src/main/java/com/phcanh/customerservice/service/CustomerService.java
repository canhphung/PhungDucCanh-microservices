package com.phcanh.customerservice.service;

import com.phcanh.customerservice.dto.CustomerResponse;
import com.phcanh.customerservice.dto.CustomerUpdateRequest;
import com.phcanh.customerservice.dto.LoginRequest;
import com.phcanh.customerservice.dto.RegisterRequest;
import com.phcanh.customerservice.dto.ShippingInfoResponse;
import com.phcanh.customerservice.entity.Customer;
import com.phcanh.customerservice.entity.CustomerAddress;
import com.phcanh.customerservice.entity.CustomerStatus;
import com.phcanh.customerservice.entity.Role;
import com.phcanh.customerservice.exception.AccountLockedException;
import com.phcanh.customerservice.exception.ResourceNotFoundException;
import com.phcanh.customerservice.repository.CustomerAddressRepository;
import com.phcanh.customerservice.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CustomerService {

    private final CustomerRepository repository;
    private final CustomerAddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomerService(CustomerRepository repository, CustomerAddressRepository addressRepository,
                           PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.addressRepository = addressRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public CustomerResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (repository.existsByEmail(email)) {
            throw new IllegalStateException("Email đã được sử dụng");
        }
        String phone = blankToNull(request.phone());
        if (phone != null && repository.existsByPhone(phone)) {
            throw new IllegalStateException("Số điện thoại đã được sử dụng");
        }
        Customer customer = new Customer();
        customer.setEmail(email);
        customer.setPasswordHash(passwordEncoder.encode(request.password()));
        customer.setFullName(request.fullName().trim());
        customer.setPhone(phone);
        customer.setRole(Role.CUSTOMER);
        return toResponse(repository.save(customer));
    }

    /** Sai email hay sai mật khẩu đều báo cùng một câu để không lộ email nào đã đăng ký. */
    public CustomerResponse login(LoginRequest request) {
        Customer customer = repository.findByEmail(normalizeEmail(request.email()))
                .filter(c -> passwordEncoder.matches(request.password(), c.getPasswordHash()))
                .orElseThrow(() -> new IllegalArgumentException("Email hoặc mật khẩu không đúng"));
        if (customer.getStatus() == CustomerStatus.LOCKED) {
            throw new AccountLockedException("Tài khoản đã bị khóa");
        }
        return toResponse(customer);
    }

    public List<CustomerResponse> search(String keyword, CustomerStatus status) {
        return repository.search(blankToNull(keyword), status).stream().map(this::toResponse).toList();
    }

    public CustomerResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public CustomerResponse update(Long id, CustomerUpdateRequest request) {
        Customer customer = findEntity(id);
        String phone = blankToNull(request.phone());
        if (phone != null && repository.existsByPhoneAndIdNot(phone, id)) {
            throw new IllegalStateException("Số điện thoại đã được sử dụng");
        }
        customer.setFullName(request.fullName().trim());
        customer.setPhone(phone);
        customer.setGender(request.gender());
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setPreferredSize(blankToNull(request.preferredSize()));
        customer.setFootLengthCm(request.footLengthCm());
        return toResponse(repository.save(customer));
    }

    /** Khóa / mở khóa. Đặt lại đúng trạng thái hiện tại thì trả nguyên trạng. */
    public CustomerResponse updateStatus(Long id, CustomerStatus status) {
        Customer customer = findEntity(id);
        if (status == CustomerStatus.LOCKED && customer.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Không thể khóa tài khoản quản trị");
        }
        customer.setStatus(status);
        return toResponse(repository.save(customer));
    }

    /**
     * Nội bộ cho Order khi đặt hàng. addressId null = địa chỉ mặc định.
     * Khách LOCKED vẫn trả 200 kèm status, Order tự báo "Tài khoản đã bị khóa".
     */
    @Transactional(readOnly = true)
    public ShippingInfoResponse getShippingInfo(Long id, Long addressId) {
        Customer customer = findEntity(id);
        CustomerAddress address = addressId != null
                ? addressRepository.findByIdAndCustomerId(addressId, id)
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy địa chỉ"))
                : addressRepository.findFirstByCustomerIdAndIsDefaultTrueOrderByCreatedAtDesc(id)
                        .orElseThrow(() -> new IllegalArgumentException("Khách hàng chưa có địa chỉ giao hàng"));
        return new ShippingInfoResponse(customer.getId(), customer.getFullName(), customer.getEmail(),
                customer.getStatus(), address.getId(), address.getReceiverName(),
                address.getReceiverPhone(), address.getFullAddress());
    }

    Customer findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng"));
    }

    private CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(c.getId(), c.getEmail(), c.getFullName(), c.getPhone(), c.getGender(),
                c.getDateOfBirth(), c.getPreferredSize(), c.getFootLengthCm(), c.getRole(), c.getStatus(),
                c.getCreatedAt());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
