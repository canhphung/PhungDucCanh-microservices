import { useState } from "react";
import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import { ArrowLeft, Award, LogOut, CreditCard, Footprints, LayoutDashboard, Menu, Receipt, RotateCcw, Ruler, TicketPercent, Tags, Users, Warehouse } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from "@/components/ui/sheet";
import { cn } from "@/lib/utils";
import { useAuth } from "../context/AuthContext";
import "../admin.css";

const NAV = [
  { links: [{ to: "/admin", text: "Tổng quan", icon: LayoutDashboard, end: true }] },
  {
    label: "Danh mục",
    links: [
      { to: "/admin/products", text: "Mẫu giày", icon: Footprints },
      { to: "/admin/categories", text: "Loại giày", icon: Tags },
      { to: "/admin/brands", text: "Thương hiệu", icon: Award },
      { to: "/admin/size-charts", text: "Bảng size", icon: Ruler },
    ],
  },
  {
    links: [
      { to: "/admin/orders", text: "Đơn hàng", icon: Receipt },
      { to: "/admin/stocks", text: "Kho hàng", icon: Warehouse },
      { to: "/admin/vouchers", text: "Khuyến mãi", icon: TicketPercent },
      { to: "/admin/payments", text: "Thanh toán", icon: CreditCard },
      { to: "/admin/returns", text: "Đổi / trả hàng", icon: RotateCcw },
      { to: "/admin/customers", text: "Khách hàng", icon: Users },
    ],
  },
];

const linkClass = ({ isActive }) =>
  cn(
    "flex h-10 items-center gap-2.5 rounded-md px-3 text-sm font-medium text-muted-foreground transition-colors hover:bg-muted hover:text-foreground [&_svg]:size-4",
    isActive && "bg-primary/10 font-semibold text-primary hover:bg-primary/10 hover:text-primary"
  );

function Brand() {
  return (
    <Link to="/admin" className="block px-3">
      <strong className="block text-xl font-semibold tracking-tight">Shop Giày</strong>
      <span className="text-sm text-muted-foreground">Trang quản trị</span>
    </Link>
  );
}

function Nav({ onNavigate }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  return (
    <div className="flex flex-1 flex-col gap-6">
      {NAV.map((group) => (
        <nav key={group.links[0].to} aria-label={group.label ?? group.links[0].text} className="grid gap-1">
          {group.label && <p className="mb-1 px-3 text-xs font-medium text-muted-foreground">{group.label}</p>}
          {group.links.map(({ to, text, icon: Icon, end }) => (
            <NavLink key={to} to={to} end={end} className={linkClass} onClick={onNavigate}>
              <Icon />{text}
            </NavLink>
          ))}
        </nav>
      ))}
      <div className="mt-auto border-t pt-4">
        <NavLink to="/" className={linkClass}><ArrowLeft />Về trang khách hàng</NavLink>
        <p className="mt-3 truncate px-3 text-sm font-medium">{user?.fullName}</p>
        <button type="button" className={linkClass({ isActive: false }) + " w-full"} onClick={() => { logout(); navigate("/login"); }}>
          <LogOut />Đăng xuất
        </button>
      </div>
    </div>
  );
}

export default function AdminLayout() {
  const [open, setOpen] = useState(false);

  return (
    <div className="admin min-h-screen bg-background text-foreground lg:grid lg:grid-cols-[248px_minmax(0,1fr)]">
      {/* Desktop: sidebar cố định */}
      <aside className="sticky top-0 hidden h-screen flex-col gap-6 overflow-y-auto border-r bg-card px-4 py-6 lg:flex" aria-label="Điều hướng quản trị">
        <Brand />
        <Nav />
      </aside>

      {/* Mobile: topbar + ngăn kéo (Sheet tự lo Escape, khóa focus và trả focus) */}
      <header className="sticky top-0 z-20 flex h-14 items-center justify-between border-b bg-card px-4 lg:hidden">
        <Link to="/admin" className="text-lg font-semibold tracking-tight">Shop Giày</Link>
        <Sheet open={open} onOpenChange={setOpen}>
          <SheetTrigger asChild>
            <Button variant="outline"><Menu />Menu</Button>
          </SheetTrigger>
          <SheetContent side="left" className="admin w-72 gap-6 px-4 py-6">
            <SheetTitle className="sr-only">Điều hướng quản trị</SheetTitle>
            <Brand />
            <Nav onNavigate={() => setOpen(false)} />
          </SheetContent>
        </Sheet>
      </header>

      <main className="w-full max-w-[1280px] min-w-0 px-4 pt-6 pb-12 lg:px-12 lg:pt-10 lg:pb-16">
        <Outlet />
      </main>
    </div>
  );
}
