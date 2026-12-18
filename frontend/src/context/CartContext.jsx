import { createContext, useContext, useEffect, useRef, useState } from "react";
import { useAuth } from "./AuthContext";

const CartContext = createContext(null);
const MAX_QTY = 100; // Order nhận tối đa 100 đôi mỗi dòng

/** Giỏ hàng dùng chung cho các trang Client, lưu localStorage để tải lại trang không mất. */
export function CartProvider({ children }) {
  const [items, setItems] = useState(() => JSON.parse(localStorage.getItem("cart") || "[]"));

  // Đăng xuất thì xóa giỏ, để người đăng nhập sau trên cùng máy không thấy/đặt giỏ của người trước.
  // Khách chưa đăng nhập rồi đăng nhập thì vẫn giữ giỏ.
  const { user } = useAuth();
  const prevUserId = useRef(user?.id);
  useEffect(() => {
    if (prevUserId.current != null && user == null) setItems([]);
    prevUserId.current = user?.id;
  }, [user]);

  useEffect(() => {
    localStorage.setItem("cart", JSON.stringify(items));
  }, [items]);

  // Cùng biến thể thì cộng dồn, không vượt số còn bán (stock = null: chưa biết, để Order kiểm tra khi đặt)
  function add(product, variant, quantity, stock) {
    const cap = (n) => Math.min(n, stock ?? MAX_QTY, MAX_QTY);
    setItems((list) => {
      const existing = list.find((i) => i.variantId === variant.id);
      if (existing) {
        return list.map((i) => i.variantId === variant.id
          ? { ...i, stock, quantity: cap(i.quantity + quantity) }
          : i);
      }
      return [...list, {
        variantId: variant.id,
        productId: product.id,
        productName: product.name,
        size: variant.size,
        color: variant.color,
        price: variant.finalPrice,
        stock,
        quantity,
      }];
    });
  }

  function updateQuantity(variantId, value) {
    setItems((list) => list.map((i) => i.variantId === variantId
      ? { ...i, quantity: Math.max(1, Math.min(Number(value) || 1, i.stock ?? MAX_QTY, MAX_QTY)) }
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
