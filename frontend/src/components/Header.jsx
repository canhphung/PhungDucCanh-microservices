import { NavLink } from "react-router-dom";

export default function Header() {
  return (
    <header className="header">
      <NavLink to="/" className="logo">Shop Giày</NavLink>
      <nav>
        <NavLink to="/" end>Trang chủ</NavLink>
        <NavLink to="/products">Sản phẩm</NavLink>
        <NavLink to="/admin">Quản trị</NavLink>
      </nav>
    </header>
  );
}
