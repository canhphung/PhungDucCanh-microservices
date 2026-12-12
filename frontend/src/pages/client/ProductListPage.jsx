import { useEffect, useState } from "react";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { productService } from "../../services/productService";
import { categoryService } from "../../services/categoryService";
import ProductCard from "../../components/ProductCard";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";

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
      <h1 className="mb-6 text-3xl font-semibold tracking-tight">Sản phẩm</h1>

      <div className="mb-6 grid gap-4 sm:grid-cols-[minmax(0,20rem)_14rem]">
        <Field label="Tìm theo tên">
          <Input type="search" value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="VD: Nike, Samba..." />
        </Field>
        <Field label="Loại giày">
          <NativeSelect className="w-full" value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setKeyword(""); }}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {categories.map((c) => <NativeSelectOption key={c.id} value={c.id}>{c.name}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
      </div>

      <ErrorAlert error={error && { message: error }} className="mb-6" />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {products.map((p) => <ProductCard key={p.id} product={p} />)}
      </div>
      {!error && products.length === 0 && <p className="text-muted-foreground">Không tìm thấy sản phẩm.</p>}
    </>
  );
}
