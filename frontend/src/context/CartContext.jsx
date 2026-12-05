import { createContext, useContext, useEffect, useState } from "react";

// shortcut: chưa có đăng nhập và Customer Service nên dùng khách hàng cố định; đổi khi làm đăng nhập
export const CUSTOMER_ID = 1;

const CartContext = createContext(null);

/** Giỏ hàng dùng chung cho các trang Client, lưu localStorage để tải lại trang không mất. */
export function CartProvider({ children }) {
  const [items, setItems] = useState(() => JSON.parse(localStorage.getItem("cart") || "[]"));

  useEffect(() => {
    localStorage.setItem("cart", JSON.stringify(items));
  }, [items]);

  // Cùng biến thể thì cộng dồn, không vượt tồn kho
  function add(product, variant, quantity) {
    setItems((list) => {
      const existing = list.find((i) => i.variantId === variant.id);
      if (existing) {
        return list.map((i) => i.variantId === variant.id
          ? { ...i, quantity: Math.min(i.quantity + quantity, variant.quantity) }
          : i);
      }
      return [...list, {
        variantId: variant.id,
        productId: product.id,
        productName: product.name,
        size: variant.size,
        color: variant.color,
        price: variant.finalPrice,
        stock: variant.quantity,
        quantity,
      }];
    });
  }

  function updateQuantity(variantId, value) {
    setItems((list) => list.map((i) => i.variantId === variantId
      ? { ...i, quantity: Math.max(1, Math.min(Number(value) || 1, i.stock)) }
      : i));
  }

  const remove = (variantId) => setItems((list) => list.filter((i) => i.variantId !== variantId));
  const clear = () => setItems([]);

  return (
    <CartContext.Provider value={{ items, add, updateQuantity, remove, clear }}>
      {children}
    </CartContext.Provider>
  );
}

export const useCart = () => useContext(CartContext);
