package com.phcanh.customerservice.service;

import com.phcanh.customerservice.dto.CustomerResponse;
import com.phcanh.customerservice.dto.CustomerUpdateRequest;
import com.phcanh.customerservice.dto.LoginRequest;
import com.phcanh.customerservice.dto.PageResponse;
import com.phcanh.customerservice.dto.RegisterRequest;
import com.phcanh.customerservice.dto.ShippingInfoResponse;
import com.phcanh.customerservice.entity.Customer;
import com.phcanh.customerservice.entity.CustomerAddress;
import com.phcanh.customerservice.entity.CustomerStatus;
import com.phcanh.customerservice.entity.Role;
import com.phcanh.customerservice.exception.AccountLockedException;
import com.phcanh.customerservice.exception.BadRequestException;
import com.phcanh.customerservice.exception.ConflictException;
import com.phcanh.customerservice.exception.ResourceNotFoundException;
import com.phcanh.customerservice.exception.UnauthorizedException;
import com.phcanh.customerservice.repository.CustomerAddressRepository;
import com.phcanh.customerservice.repository.CustomerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);
    // BCrypt chỉ băm tối đa 72 byte (tiếng Việt 2-3 byte/ký tự nên @Size(max = 72) chưa đủ)
    private static final int MAX_PASSWORD_BYTES = 72;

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
            throw new ConflictException("Email đã được sử dụng");
        }
        String phone = blankToNull(request.phone());
        if (phone != null && repository.existsByPhone(phone)) {
            throw new ConflictException("Số điện thoại đã được sử dụng");
        }
        if (tooLong(request.password())) {
            throw new BadRequestException("Mật khẩu quá dài");
        }
        Customer customer = new Customer();
        customer.setEmail(email);
        customer.setPasswordHash(passwordEncoder.encode(request.password()));
        customer.setFullName(request.fullName().trim());
        customer.setPhone(phone);
        customer.setRole(Role.CUSTOMER);
        Customer saved = repository.save(customer);
        log.info("Đăng ký khách hàng id={}", saved.getId());
        return toResponse(saved);
    }

    /** Sai email hay sai mật khẩu đều báo cùng một câu để không lộ email nào đã đăng ký. */
    public CustomerResponse login(LoginRequest request) {
        Customer customer = repository.findByEmail(normalizeEmail(request.email()))
                .filter(c -> !tooLong(request.password())
                        && passwordEncoder.matches(request.password(), c.getPasswordHash()))
                .orElse(null);
        if (customer == null) {
            log.warn("Đăng nhập thất bại: sai email hoặc mật khẩu");
            throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
        }
        if (customer.getStatus() == CustomerStatus.LOCKED) {
            log.warn("Từ chối đăng nhập, tài khoản bị khóa id={}", customer.getId());
            throw new AccountLockedException("Tài khoản đã bị khóa");
        }
        return toResponse(customer);
    }

    /** Phân trang ở DB, mới nhất trước. */
    public PageResponse<CustomerResponse> search(String keyword, CustomerStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.of(repository.search(blankToNull(keyword), status, pageable).map(this::toResponse));
    }

    public CustomerResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public CustomerResponse update(Long id, CustomerUpdateRequest request) {
        Customer customer = findEntity(id);
        String phone = blankToNull(request.phone());
        if (phone != null && repository.existsByPhoneAndIdNot(phone, id)) {
            throw new ConflictException("Số điện thoại đã được sử dụng");
        }
        customer.setFullName(request.fullName().trim());
        customer.setPhone(phone);
        customer.setGender(request.gender());
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setPreferredSize(blankToNull(request.preferredSize()));
        customer.setFootLengthCm(request.footLengthCm());
        Customer saved = repository.save(customer);
        log.info("Cập nhật thông tin khách hàng id={}", id);
        return toResponse(saved);
    }

    /** Khóa / mở khóa. Đặt lại đúng trạng thái hiện tại thì trả nguyên trạng. */
    public CustomerResponse updateStatus(Long id, CustomerStatus status) {
        Customer customer = findEntity(id);
        if (status == CustomerStatus.LOCKED && customer.getRole() == Role.ADMIN) {
            throw new ConflictException("Không thể khóa tài khoản quản trị");
        }
        log.info("Khách hàng id={} đổi trạng thái {} -> {}", id, customer.getStatus(), status);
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
                        .orElseThrow(() -> {
                            log.warn("Shipping info: khách hàng id={} chưa có địa chỉ mặc định", id);
                            return new BadRequestException("Khách hàng chưa có địa chỉ giao hàng");
                        });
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

    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
