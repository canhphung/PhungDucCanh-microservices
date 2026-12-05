import { NavLink } from "react-router-dom";
import { useCart } from "../context/CartContext";

export default function Header() {
  const { items } = useCart();
  const count = items.reduce((sum, i) => sum + i.quantity, 0);

  return (
    <header className="header">
      <NavLink to="/" className="logo">Shop Giày</NavLink>
      <nav>
        <NavLink to="/" end>Trang chủ</NavLink>
        <NavLink to="/products">Sản phẩm</NavLink>
        <NavLink to="/cart">Giỏ hàng ({count})</NavLink>
        <NavLink to="/orders">Đơn hàng của tôi</NavLink>
        <NavLink to="/admin">Quản trị</NavLink>
      </nav>
    </header>
  );
}
