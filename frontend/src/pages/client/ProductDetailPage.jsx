import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { productService } from "../../services/productService";
import VariantPicker from "../../components/VariantPicker";
import ApiError, { getApiError } from "../../components/ApiError";

export default function ProductDetailPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    productService.getById(id).then(setProduct).catch((e) => setError(getApiError(e)));
  }, [id]);

  if (error) return <><ApiError error={error} /><Link to="/products">← Danh sách sản phẩm</Link></>;
  if (!product) return <p className="muted">Đang tải...</p>;

  return (
    <>
      <p><Link to="/products">← Danh sách sản phẩm</Link></p>
      <div className="detail">
        <div className="gallery">
          {product.images.map((img) => <img key={img.id} src={img.imageUrl} alt={product.name} />)}
        </div>
        <div>
          <p className="muted">{product.brandName} · {product.categoryName}</p>
          <h1>{product.name}</h1>
          {product.description && <p>{product.description}</p>}
          {product.active ? <VariantPicker product={product} /> : <p className="muted">Mẫu giày đã ngừng kinh doanh</p>}
        </div>
      </div>
    </>
  );
}
