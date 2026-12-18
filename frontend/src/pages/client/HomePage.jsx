import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { promotionService } from "../../services/promotionService";
import { orderService } from "../../services/orderService";
import { productService } from "../../services/productService";
import ProductCard from "../../components/ProductCard";
import { useAuth } from "../../context/AuthContext";
import { formatPrice } from "../../utils/format";

// "Giảm 10% tối đa 200.000đ · đơn từ 3.000.000đ · đến 11/03/2027"
function describe(v) {
  const amount = v.discountType === "PERCENT"
    ? `Giảm ${Number(v.discountValue)}%${v.maxDiscountAmount ? ` tối đa ${formatPrice(v.maxDiscountAmount)}` : ""}`
    : `Giảm ${formatPrice(v.discountValue)}`;
  const min = Number(v.minOrderAmount) > 0 ? ` · đơn từ ${formatPrice(v.minOrderAmount)}` : "";
  return `${amount}${min} · đến ${new Date(v.endAt).toLocaleDateString("vi-VN")}`;
}

export default function HomePage() {
  const [vouchers, setVouchers] = useState([]);
  const [bestSellers, setBestSellers] = useState([]);
  const customerId = useAuth().user?.id;

  // Promotion tắt thì chỉ ẩn khối mã, trang chủ vẫn dùng được
  useEffect(() => {
    promotionService.available(customerId).then(setVouchers).catch(() => setVouchers([]));
  }, [customerId]);

  // Order chỉ biết productId + số bán, chi tiết mẫu lấy từ Product; lỗi thì ẩn khối
  useEffect(() => {
    Promise.all([orderService.topProducts(8), productService.getAll()])
      .then(([top, products]) => setBestSellers(top.map((t) => products.find((p) => p.id === t.productId)).filter((p) => p?.active)))
      .catch(() => setBestSellers([]));
  }, []);

  return (
    <>
      <section className="max-w-2xl py-16">
        <h1 className="mb-4 text-4xl font-semibold tracking-tight sm:text-5xl">Giày chính hãng, đủ size</h1>
        <p className="mb-8 text-lg text-muted-foreground">
          Sneaker, giày chạy bộ, giày da và sandal từ Nike, Adidas, Puma, Biti's, Converse.
          Chọn đúng size và màu, đặt hàng trong vài bước.
        </p>
        <Button asChild size="lg"><Link to="/products">Xem sản phẩm<ArrowRight /></Link></Button>
      </section>

      {bestSellers.length > 0 && (
        <section className="pb-16">
          <h2 className="mb-4 text-xl font-semibold tracking-tight">Bán chạy</h2>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {bestSellers.map((p) => <ProductCard key={p.id} product={p} />)}
          </div>
        </section>
      )}

      {vouchers.length > 0 && (
        <section className="pb-16">
          <h2 className="mb-4 text-xl font-semibold tracking-tight">Mã đang chạy</h2>
          <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {vouchers.map((v) => (
              <li key={v.id} className="rounded-lg border border-dashed p-4">
                <p className="mb-1 font-mono text-sm font-medium tracking-wide">{v.code}</p>
                <p className="mb-1 font-medium">{v.name}</p>
                <p className="text-sm text-muted-foreground">{describe(v)}</p>
              </li>
            ))}
          </ul>
          <p className="mt-3 text-sm text-muted-foreground">Nhập mã ở bước đặt hàng trong giỏ.</p>
        </section>
      )}
    </>
  );
}
