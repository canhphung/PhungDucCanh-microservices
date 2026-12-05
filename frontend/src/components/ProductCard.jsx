import { Link } from "react-router-dom";
import VariantPicker from "./VariantPicker";

/** 1 mẫu giày trong danh sách: ảnh, tên (link sang chi tiết), chọn biến thể và thêm vào giỏ. */
export default function ProductCard({ product }) {
  const image = product.images[0]?.imageUrl;

  return (
    <article className="card">
      <Link to={`/products/${product.id}`}>
        {image && <img src={image} alt={product.name} />}
      </Link>
      <div className="card-body">
        <p className="muted">{product.brandName} · {product.categoryName}</p>
        <h3><Link to={`/products/${product.id}`}>{product.name}</Link></h3>
        <VariantPicker product={product} />
      </div>
    </article>
  );
}
