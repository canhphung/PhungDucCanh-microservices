import { NavLink, Outlet } from "react-router-dom";

export default function AdminLayout() {
  return (
    <div className="admin">
      <aside className="sidebar">
        <NavLink to="/admin" className="logo">Quản trị</NavLink>
        <nav>
          <NavLink to="/admin" end>Dashboard</NavLink>
          <NavLink to="/">Về trang khách hàng</NavLink>
        </nav>
      </aside>
      <main className="admin-content">
        <Outlet />
      </main>
    </div>
  );
}
