import { Link } from "react-router-dom";

export default function HomePage() {
  return (
    <section className="hero">
      <h1>Giày chính hãng, đủ size</h1>
      <p className="muted">
        Sneaker, giày chạy bộ, giày da và sandal từ Nike, Adidas, Puma, Biti's, Converse.
        Chọn đúng size và màu, đặt hàng trong vài bước.
      </p>
      <Link to="/products" className="button">Xem sản phẩm</Link>
    </section>
  );
}
