import { Link, Navigate, Outlet, useLocation } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { useAuth } from "../context/AuthContext";

/** Chặn trang cần đăng nhập: chưa đăng nhập thì sang /login?next=..., admin=true thì cần role ADMIN. */
export default function RequireAuth({ admin = false, children }) {
  const { user, isAdmin } = useAuth();
  const location = useLocation();

  if (!user) {
    const next = encodeURIComponent(location.pathname + location.search);
    return <Navigate to={`/login?next=${next}`} replace />;
  }
  if (admin && !isAdmin) {
    return (
      <main className="mx-auto grid max-w-md justify-items-start gap-4 px-4 py-24">
        <h1 className="text-3xl font-semibold tracking-tight">403 · Không có quyền</h1>
        <p className="text-muted-foreground">Trang quản trị chỉ dành cho tài khoản quản trị viên.</p>
        <Button asChild><Link to="/">Về trang chủ</Link></Button>
      </main>
    );
  }
  return children ?? <Outlet />;
}
