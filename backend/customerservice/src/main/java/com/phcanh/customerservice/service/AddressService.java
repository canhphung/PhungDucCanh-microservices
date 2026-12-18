package com.phcanh.customerservice.service;

import com.phcanh.customerservice.dto.AddressRequest;
import com.phcanh.customerservice.dto.AddressResponse;
import com.phcanh.customerservice.entity.Customer;
import com.phcanh.customerservice.entity.CustomerAddress;
import com.phcanh.customerservice.exception.BadRequestException;
import com.phcanh.customerservice.exception.ResourceNotFoundException;
import com.phcanh.customerservice.repository.CustomerAddressRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Sổ địa chỉ giao hàng. Mỗi khách tối đa 10 địa chỉ, đúng 1 địa chỉ mặc định khi có ít nhất 1 địa chỉ. */
@Service
public class AddressService {

    private static final Logger log = LoggerFactory.getLogger(AddressService.class);
    private static final int MAX_ADDRESSES = 10;
    // Order chụp fullAddress vào orders.shipping_address VARCHAR(255)
    private static final int MAX_FULL_ADDRESS = 255;

    private final CustomerAddressRepository repository;
    private final CustomerService customerService;

    public AddressService(CustomerAddressRepository repository, CustomerService customerService) {
        this.repository = repository;
        this.customerService = customerService;
    }

    public List<AddressResponse> getAll(Long customerId) {
        customerService.findEntity(customerId); // 404 nếu khách không tồn tại
        return repository.findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(customerId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public AddressResponse create(Long customerId, AddressRequest request) {
        Customer customer = customerService.findEntity(customerId);
        long count = repository.countByCustomerId(customerId);
        if (count >= MAX_ADDRESSES) {
            throw new BadRequestException("Mỗi tài khoản tối đa " + MAX_ADDRESSES + " địa chỉ");
        }
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        copy(request, address);
        // Địa chỉ đầu tiên tự thành mặc định
        boolean makeDefault = count == 0 || Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            clearDefault(customerId);
        }
        address.setDefault(makeDefault);
        CustomerAddress saved = repository.save(address);
        log.info("Thêm địa chỉ id={} customerId={} default={}", saved.getId(), customerId, makeDefault);
        return toResponse(saved);
    }

    @Transactional
    public AddressResponse update(Long customerId, Long addressId, AddressRequest request) {
        CustomerAddress address = findEntity(customerId, addressId);
        copy(request, address);
        if (Boolean.TRUE.equals(request.isDefault()) && !address.isDefault()) {
            clearDefault(customerId);
            address.setDefault(true);
        }
        return toResponse(repository.save(address));
    }

    @Transactional
    public AddressResponse setDefault(Long customerId, Long addressId) {
        CustomerAddress address = findEntity(customerId, addressId);
        if (!address.isDefault()) {
            clearDefault(customerId);
            address.setDefault(true);
            log.info("Đặt địa chỉ mặc định id={} customerId={}", addressId, customerId);
        }
        return toResponse(repository.save(address));
    }

    /** Xóa địa chỉ mặc định thì địa chỉ còn lại mới nhất thành mặc định. */
    @Transactional
    public void delete(Long customerId, Long addressId) {
        CustomerAddress address = findEntity(customerId, addressId);
        boolean wasDefault = address.isDefault();
        repository.delete(address);
        repository.flush();
        log.info("Xóa địa chỉ id={} customerId={} default={}", addressId, customerId, wasDefault);
        if (wasDefault) {
            repository.findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(customerId).stream()
                    .findFirst()
                    .ifPresent(next -> next.setDefault(true));
        }
    }

    // Bỏ mọi mặc định cũ bằng 1 câu UPDATE: nếu 2 request chạy song song từng để lại 2 mặc định
    // thì lần đổi kế tiếp tự sửa lại, không lỗi
    private void clearDefault(Long customerId) {
        repository.clearDefault(customerId);
    }

    private CustomerAddress findEntity(Long customerId, Long addressId) {
        return repository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy địa chỉ"));
    }

    private static void copy(AddressRequest r, CustomerAddress a) {
        a.setReceiverName(r.receiverName().trim());
        a.setReceiverPhone(r.receiverPhone().trim());
        a.setAddressLine(r.addressLine().trim());
        a.setWard(r.ward().trim());
        a.setDistrict(r.district().trim());
        a.setProvince(r.province().trim());
        if (a.getFullAddress().length() > MAX_FULL_ADDRESS) {
            throw new BadRequestException("Địa chỉ đầy đủ tối đa " + MAX_FULL_ADDRESS + " ký tự");
        }
    }

    private AddressResponse toResponse(CustomerAddress a) {
        return new AddressResponse(a.getId(), a.getReceiverName(), a.getReceiverPhone(), a.getAddressLine(),
                a.getWard(), a.getDistrict(), a.getProvince(), a.isDefault(), a.getFullAddress());
    }
}
