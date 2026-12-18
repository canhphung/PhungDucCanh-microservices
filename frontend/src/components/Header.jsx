import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { LogOut, Menu, ShoppingBag, UserRound } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from "@/components/ui/sheet";
import { useCart } from "../context/CartContext";
import { useAuth } from "../context/AuthContext";

const NAV = [
  { to: "/", label: "Trang chủ", end: true },
  { to: "/products", label: "Sản phẩm" },
];

const linkClass = ({ isActive }) =>
  `rounded-md px-3 py-2 text-sm transition-colors hover:bg-muted hover:text-foreground ${isActive ? "font-semibold text-foreground" : "text-muted-foreground"}`;

export default function Header() {
  const { items } = useCart();
  const count = items.reduce((sum, i) => sum + i.quantity, 0);
  const [open, setOpen] = useState(false);
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();
  // Đơn hàng chỉ hiện khi đã đăng nhập, Quản trị chỉ cho ADMIN
  const nav = [
    ...NAV,
    ...(user ? [{ to: "/orders", label: "Đơn hàng" }] : []),
    ...(isAdmin ? [{ to: "/admin", label: "Quản trị" }] : []),
  ];

  function handleLogout() {
    setOpen(false);
    logout();
    navigate("/");
  }

  return (
    <header className="sticky top-0 z-40 border-b bg-background/95 backdrop-blur">
      <div className="mx-auto flex h-14 max-w-6xl items-center gap-2 px-4 sm:px-6">
        <Link to="/" className="mr-auto text-lg font-semibold tracking-tight">Shop Giày</Link>

        <nav className="hidden items-center gap-1 md:flex">
          {nav.map((n) => <NavLink key={n.to} to={n.to} end={n.end} className={linkClass}>{n.label}</NavLink>)}
        </nav>

        {user ? (
          <div className="hidden items-center gap-1 md:flex">
            <NavLink to="/account" className={linkClass} title="Tài khoản">
              <span className="inline-flex max-w-40 items-center gap-1.5"><UserRound className="size-4 shrink-0" /><span className="truncate">{user.fullName}</span></span>
            </NavLink>
            <Button variant="ghost" size="sm" onClick={handleLogout}><LogOut />Đăng xuất</Button>
          </div>
        ) : (
          <Button asChild variant="ghost" size="sm" className="max-md:hidden"><Link to="/login">Đăng nhập</Link></Button>
        )}

        <Button asChild variant="outline" size="sm">
          <NavLink to="/cart" aria-label={`Giỏ hàng, ${count} sản phẩm`}>
            <ShoppingBag />
            <span className="max-sm:hidden">Giỏ hàng</span>
            <Badge className="tabular-nums">{count}</Badge>
          </NavLink>
        </Button>

        <Sheet open={open} onOpenChange={setOpen}>
          <SheetTrigger asChild>
            <Button variant="ghost" size="icon-sm" className="md:hidden" aria-label="Mở menu"><Menu /></Button>
          </SheetTrigger>
          <SheetContent side="right" className="w-72 p-4 pt-12">
            <SheetTitle className="sr-only">Menu</SheetTitle>
            <nav className="grid gap-1">
              {nav.map((n) => (
                <NavLink key={n.to} to={n.to} end={n.end} className={linkClass} onClick={() => setOpen(false)}>{n.label}</NavLink>
              ))}
              <div className="mt-2 grid gap-1 border-t pt-2">
                {user ? (
                  <>
                    <NavLink to="/account" className={linkClass} onClick={() => setOpen(false)}>Tài khoản · {user.fullName}</NavLink>
                    <button type="button" className="rounded-md px-3 py-2 text-left text-sm text-muted-foreground hover:bg-muted hover:text-foreground" onClick={handleLogout}>Đăng xuất</button>
                  </>
                ) : (
                  <NavLink to="/login" className={linkClass} onClick={() => setOpen(false)}>Đăng nhập</NavLink>
                )}
              </div>
            </nav>
          </SheetContent>
        </Sheet>
      </div>
    </header>
  );
}
