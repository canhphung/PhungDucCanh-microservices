import { useEffect, useRef, useState } from "react";
import { Link, NavLink, Outlet } from "react-router-dom";
import "@fortawesome/fontawesome-free/css/all.min.css";
import "../admin.css";
import Icon from "../components/admin/Icon";

const NAV = [
  { label: "Tổng quan", links: [{ to: "/admin", text: "Dashboard", icon: "gauge", end: true }] },
  {
    label: "Danh mục",
    links: [
      { to: "/admin/products", text: "Mẫu giày", icon: "shoe-prints" },
      { to: "/admin/categories", text: "Loại giày", icon: "tags" },
      { to: "/admin/brands", text: "Thương hiệu", icon: "copyright" },
    ],
  },
  { label: "Bán hàng", links: [{ to: "/admin/orders", text: "Đơn hàng", icon: "receipt" }] },
];

export default function AdminLayout() {
  const [open, setOpen] = useState(false);
  const triggerRef = useRef(null);
  // Escape đóng ngăn kéo và trả focus về nút mở
  useEffect(() => {
    if (!open) return;
    const onKey = (e) => {
      if (e.key === "Escape") {
        setOpen(false);
        triggerRef.current?.focus();
      }
    };
    document.addEventListener("keydown", onKey);
    return () => document.removeEventListener("keydown", onKey);
  }, [open]);

  return (
    <div className="admin">
      <header className="topbar">
        <Link to="/admin" className="brand"><strong>Shop Giày</strong></Link>
        <button
          ref={triggerRef}
          className="secondary small"
          aria-expanded={open}
          aria-controls="admin-sidebar"
          onClick={() => setOpen(!open)}
        >
          <Icon name="bars" />Menu
        </button>
      </header>

      <aside id="admin-sidebar" className={`sidebar${open ? " open" : ""}`} aria-label="Điều hướng quản trị">
        <Link to="/admin" className="brand">
          <strong>Shop Giày</strong>
          <span>Trang quản trị</span>
        </Link>

        {NAV.map((group) => (
          <nav key={group.label} className="nav-group" aria-label={group.label}>
            <p className="nav-label">{group.label}</p>
            {group.links.map((l) => (
              <NavLink key={l.to} to={l.to} end={l.end} onClick={() => setOpen(false)}><Icon name={l.icon} />{l.text}</NavLink>
            ))}
          </nav>
        ))}

        <div className="sidebar-foot nav-group">
          <NavLink to="/"><Icon name="arrow-left" />Về trang khách hàng</NavLink>
        </div>
      </aside>
      {open && <div className="scrim" onClick={() => setOpen(false)} />}

      <main className="admin-content">
        <Outlet />
      </main>
    </div>
  );
}
