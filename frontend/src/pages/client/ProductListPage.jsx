import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { productService } from "../../services/productService";
import { orderService } from "../../services/orderService";
import ProductCard from "../../components/ProductCard";
import Cart from "../../components/Cart";

// shortcut: chưa có đăng nhập và Customer Service nên dùng khách hàng cố định; đổi khi làm đăng nhập
const CUSTOMER_ID = 1;

export default function ProductListPage() {
  const [products, setProducts] = useState([]);
  const [selectedProducts, setSelectedProducts] = useState([]);
  const [shippingAddress, setShippingAddress] = useState("");
  const [note, setNote] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const navigate = useNavigate();

  // Lấy danh sách sản phẩm từ Product Service
  useEffect(() => {
    productService.getAll()
      .then((data) => setProducts(data.filter((p) => p.active)))
      .catch(() => setError("Không tải được danh sách sản phẩm. Product Service đã chạy chưa?"));
  }, []);

  // Chọn sản phẩm: cùng biến thể thì cộng dồn, không vượt tồn kho
  function handleAdd(product, variant, quantity) {
    setSelectedProducts((items) => {
      const existing = items.find((i) => i.variantId === variant.id);
      if (existing) {
        return items.map((i) => i.variantId === variant.id
          ? { ...i, quantity: Math.min(i.quantity + quantity, variant.quantity) }
          : i);
      }
      return [...items, {
        variantId: variant.id,
        productName: product.name,
        size: variant.size,
        color: variant.color,
        price: variant.finalPrice,
        stock: variant.quantity,
        quantity,
      }];
    });
  }

  function handleQuantityChange(variantId, value) {
    setSelectedProducts((items) => items.map((i) => i.variantId === variantId
      ? { ...i, quantity: Math.max(1, Math.min(Number(value) || 1, i.stock)) }
      : i));
  }

  function handleRemove(variantId) {
    setSelectedProducts((items) => items.filter((i) => i.variantId !== variantId));
  }

  // Gửi yêu cầu tạo đơn hàng đến Order Service
  async function handleCreateOrder() {
    if (selectedProducts.length === 0) {
      alert("Vui lòng chọn sản phẩm!");
      return;
    }
    const orderData = {
      customerId: CUSTOMER_ID,
      shippingAddress,
      note,
      items: selectedProducts.map((p) => ({
        variantId: p.variantId,
        quantity: Number(p.quantity),
      })),
    };

    try {
      setLoading(true);
      const result = await orderService.create(orderData);
      setSelectedProducts([]);
      navigate("/order-success", { state: { order: result } });
    } catch (error) {
      alert(error.response?.data?.message || "Không thể đặt hàng!");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="shop">
      <section>
        <h1>Sản phẩm</h1>
        {error && <p className="error">{error}</p>}
        <div className="grid">
          {products.map((p) => (
            <ProductCard key={p.id} product={p} onAdd={handleAdd} />
          ))}
        </div>
      </section>

      <Cart
        items={selectedProducts}
        onQuantityChange={handleQuantityChange}
        onRemove={handleRemove}
        shippingAddress={shippingAddress}
        onAddressChange={setShippingAddress}
        note={note}
        onNoteChange={setNote}
        onOrder={handleCreateOrder}
        loading={loading}
      />
    </div>
  );
}
