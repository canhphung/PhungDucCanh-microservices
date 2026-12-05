import { useState } from "react";
import { formatPrice } from "../utils/format";

/** 1 mẫu giày: chọn biến thể size/màu, nhập số lượng, thêm vào giỏ. */
export default function ProductCard({ product, onAdd }) {
  const variants = product.variants.filter((v) => v.active);
  const firstInStock = variants.find((v) => v.quantity > 0);
  const [variantId, setVariantId] = useState(firstInStock?.id ?? "");
  const [quantity, setQuantity] = useState(1);

  const variant = variants.find((v) => v.id === Number(variantId));
  const image = product.images[0]?.imageUrl;

  function handleAdd() {
    onAdd(product, variant, Number(quantity));
    setQuantity(1);
  }

  return (
    <article className="card">
      {image && <img src={image} alt={product.name} />}
      <div className="card-body">
        <p className="muted">{product.brandName} · {product.categoryName}</p>
        <h3>{product.name}</h3>
        <p className="price">{formatPrice(variant?.finalPrice ?? product.price)}</p>

        {firstInStock ? (
          <>
            <label>
              Size / màu
              <select value={variantId} onChange={(e) => setVariantId(e.target.value)}>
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
                onChange={(e) => setQuantity(e.target.value)}
              />
            </label>
            <button
              onClick={handleAdd}
              disabled={!variant || quantity < 1 || quantity > variant.quantity}
            >
              Thêm vào giỏ
            </button>
          </>
        ) : (
          <p className="muted">Tạm hết hàng</p>
        )}
      </div>
    </article>
  );
}
