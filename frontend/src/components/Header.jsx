import { useState } from "react";
import { Link, NavLink } from "react-router-dom";
import { Menu, ShoppingBag } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from "@/components/ui/sheet";
import { useCart } from "../context/CartContext";

const NAV = [
  { to: "/", label: "Trang chủ", end: true },
  { to: "/products", label: "Sản phẩm" },
  { to: "/orders", label: "Đơn hàng của tôi" },
  { to: "/admin", label: "Quản trị" },
];

const linkClass = ({ isActive }) =>
  `rounded-md px-3 py-2 text-sm transition-colors hover:bg-muted hover:text-foreground ${isActive ? "font-semibold text-foreground" : "text-muted-foreground"}`;

export default function Header() {
  const { items } = useCart();
  const count = items.reduce((sum, i) => sum + i.quantity, 0);
  const [open, setOpen] = useState(false);

  return (
    <header className="sticky top-0 z-40 border-b bg-background/95 backdrop-blur">
      <div className="mx-auto flex h-14 max-w-6xl items-center gap-2 px-4 sm:px-6">
        <Link to="/" className="mr-auto text-lg font-semibold tracking-tight">Shop Giày</Link>

        <nav className="hidden items-center gap-1 md:flex">
          {NAV.map((n) => <NavLink key={n.to} to={n.to} end={n.end} className={linkClass}>{n.label}</NavLink>)}
        </nav>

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
              {NAV.map((n) => (
                <NavLink key={n.to} to={n.to} end={n.end} className={linkClass} onClick={() => setOpen(false)}>{n.label}</NavLink>
              ))}
            </nav>
          </SheetContent>
        </Sheet>
      </div>
    </header>
  );
}
