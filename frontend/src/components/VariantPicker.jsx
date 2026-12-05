import { useState } from "react";
import { useCart } from "../context/CartContext";
import { formatPrice } from "../utils/format";

/** Chọn biến thể size/màu + số lượng rồi thêm vào giỏ. Dùng ở ProductCard và trang chi tiết. */
export default function VariantPicker({ product }) {
  const { add } = useCart();
  const variants = product.variants.filter((v) => v.active);
  const firstInStock = variants.find((v) => v.quantity > 0);
  const [variantId, setVariantId] = useState(firstInStock?.id ?? "");
  const [quantity, setQuantity] = useState(1);
  const [added, setAdded] = useState(false);

  const variant = variants.find((v) => v.id === Number(variantId));

  function handleAdd() {
    add(product, variant, Number(quantity));
    setQuantity(1);
    setAdded(true);
  }

  if (!firstInStock) return <p className="muted">Tạm hết hàng</p>;

  return (
    <>
      <p className="price">{formatPrice(variant?.finalPrice ?? product.price)}</p>
      <label>
        Size / màu
        <select value={variantId} onChange={(e) => { setVariantId(e.target.value); setAdded(false); }}>
          {variants.map((v) => (
            <option key={v.id} value={v.id} disabled={v.quantity === 0}>
              Size {v.size} · {v.color} {v.quantity === 0 ? "(hết hàng)" : `(còn ${v.quantity})`}
            </option>
          ))}
        </select>
      </label>
      <label>
        Số lượng
        <input
          type="number"
          min="1"
          max={variant?.quantity}
          value={quantity}
          onChange={(e) => { setQuantity(e.target.value); setAdded(false); }}
        />
      </label>
      <button onClick={handleAdd} disabled={!variant || quantity < 1 || quantity > variant.quantity}>
        Thêm vào giỏ
      </button>
      {added && <p className="success" role="status">Đã thêm vào giỏ</p>}
    </>
  );
}
