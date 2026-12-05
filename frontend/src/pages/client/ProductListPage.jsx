import { useEffect, useState } from "react";
import { productService } from "../../services/productService";
import { categoryService } from "../../services/categoryService";
import ProductCard from "../../components/ProductCard";

export default function ProductListPage() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [keyword, setKeyword] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    categoryService.getAll().then(setCategories).catch(() => {});
  }, []);

  // Lấy danh sách sản phẩm từ Product Service (backend lọc theo từ khóa hoặc loại)
  useEffect(() => {
    const params = keyword.trim() ? { keyword: keyword.trim() } : categoryId ? { categoryId } : undefined;
    productService.getAll(params)
      .then((data) => { setProducts(data.filter((p) => p.active)); setError(""); })
      .catch(() => setError("Không tải được danh sách sản phẩm. Product Service đã chạy chưa?"));
  }, [keyword, categoryId]);

  return (
    <>
      <h1>Sản phẩm</h1>

      <div className="filters">
        <label>
          Tìm theo tên
          <input type="search" value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="VD: Nike, Samba..." />
        </label>
        <label>
          Loại giày
          <select value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setKeyword(""); }}>
            <option value="">Tất cả</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </label>
      </div>

      {error && <p className="error">{error}</p>}
      <div className="grid">
        {products.map((p) => <ProductCard key={p.id} product={p} />)}
      </div>
      {!error && products.length === 0 && <p className="muted">Không tìm thấy sản phẩm.</p>}
    </>
  );
}
