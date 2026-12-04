package com.phcanh.orderservice.service;

import com.phcanh.orderservice.entity.Cart;
import com.phcanh.orderservice.entity.CartItem;
import com.phcanh.orderservice.exception.ResourceNotFoundException;
import com.phcanh.orderservice.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

    private final CartRepository repository;

    public CartService(CartRepository repository) {
        this.repository = repository;
    }

    /** Lấy giỏ của khách. Chưa có thì tự tạo giỏ rỗng. */
    @Transactional
    public Cart getByCustomer(Long customerId) {
        return repository.findByCustomerId(customerId)
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setCustomerId(customerId);
                    return repository.save(cart);
                });
    }

    /**
     * Thêm giày vào giỏ theo biến thể (size + màu).
     * Đã có ĐÚNG biến thể đó thì cộng dồn; cùng mẫu nhưng khác size là 2 dòng riêng.
     */
    @Transactional
    public Cart addItem(Long customerId, CartItem data) {
        if (data.getProductId() == null || data.getVariantId() == null
                || data.getQuantity() == null || data.getQuantity() <= 0) {
            throw new IllegalArgumentException("productId, variantId và quantity (> 0) là bắt buộc");
        }

        Cart cart = getByCustomer(customerId);

        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getVariantId().equals(data.getVariantId()))
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + data.getQuantity());
        } else {
            CartItem item = new CartItem();
            item.setProductId(data.getProductId());
            item.setVariantId(data.getVariantId());
            item.setQuantity(data.getQuantity());
            item.setCart(cart); // gán quan hệ ngược (field cart bị @JsonIgnore)
            cart.getItems().add(item);
        }

        return repository.save(cart);
    }

    /** Đổi số lượng của 1 mục trong giỏ. */
    @Transactional
    public Cart updateItem(Long customerId, Long itemId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải > 0");
        }

        Cart cart = getByCustomer(customerId);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không có mục giỏ hàng id = " + itemId));

        item.setQuantity(quantity);
        return repository.save(cart);
    }

    /** Xóa 1 mục khỏi giỏ (orphanRemoval sẽ DELETE trong DB). */
    @Transactional
    public Cart removeItem(Long customerId, Long itemId) {
        Cart cart = getByCustomer(customerId);
        boolean removed = cart.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!removed) {
            throw new ResourceNotFoundException("Không có mục giỏ hàng id = " + itemId);
        }
        return repository.save(cart);
    }

    /** Xóa hết sản phẩm trong giỏ (giữ lại giỏ rỗng). */
    @Transactional
    public void clear(Long customerId) {
        Cart cart = getByCustomer(customerId);
        cart.getItems().clear();
        repository.save(cart);
    }
}
