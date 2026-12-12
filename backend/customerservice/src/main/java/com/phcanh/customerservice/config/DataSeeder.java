package com.phcanh.customerservice.config;

import com.phcanh.customerservice.entity.Customer;
import com.phcanh.customerservice.entity.CustomerAddress;
import com.phcanh.customerservice.entity.Role;
import com.phcanh.customerservice.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Dữ liệu mẫu khi bảng customers còn trống (chỉ để chạy thử trên máy):
 *  - id 1: khách demo, trùng CUSTOMER_ID = 1 mà frontend đang dùng và các đơn cũ ở order_db
 *    email khach@shopgiay.test / mật khẩu 123456, có sẵn 1 địa chỉ mặc định
 *  - id 2: tài khoản ADMIN (role ADMIN chỉ tạo ở đây), admin@shopgiay.test / admin123
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final CustomerRepository repository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(CustomerRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        Customer customer = account("khach@shopgiay.test", "123456", "Nguyễn Văn An", "0901234567", Role.CUSTOMER);
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        address.setReceiverName("Nguyễn Văn An");
        address.setReceiverPhone("0901234567");
        address.setAddressLine("12 Nguyễn Huệ");
        address.setWard("Phường Bến Nghé");
        address.setDistrict("Quận 1");
        address.setProvince("TP. Hồ Chí Minh");
        address.setDefault(true);
        customer.getAddresses().add(address);
        repository.save(customer); // cascade => lưu luôn địa chỉ

        repository.save(account("admin@shopgiay.test", "admin123", "Quản trị viên", null, Role.ADMIN));
    }

    private Customer account(String email, String password, String fullName, String phone, Role role) {
        Customer c = new Customer();
        c.setEmail(email);
        c.setPasswordHash(passwordEncoder.encode(password));
        c.setFullName(fullName);
        c.setPhone(phone);
        c.setRole(role);
        return c;
    }
}
