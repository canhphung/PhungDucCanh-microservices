import { useEffect, useState } from "react";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { productService } from "../../services/productService";
import { categoryService } from "../../services/categoryService";
import { brandService } from "../../services/brandService";
import { orderService } from "../../services/orderService";
import ProductCard from "../../components/ProductCard";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";

const SORTS = { newest: "Mới nhất", price_asc: "Giá tăng", price_desc: "Giá giảm", best: "Bán chạy" };
const EMPTY = { keyword: "", categoryId: "", brandId: "", size: "", color: "", minPrice: "", maxPrice: "", sort: "newest" };

export default function ProductListPage() {
  const [products, setProducts] = useState(null);
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [sold, setSold] = useState(null); // { productId: sold }, chỉ tải khi chọn "Bán chạy"
  const [filter, setFilter] = useState(EMPTY);
  const [error, setError] = useState("");

  useEffect(() => {
    categoryService.getAll().then(setCategories).catch(() => {});
    brandService.getAll().then(setBrands).catch(() => {});
  }, []);

  // Lấy danh sách sản phẩm từ Product Service (backend lọc kết hợp mọi điều kiện)
  useEffect(() => {
    let stale = false;
    const params = Object.fromEntries(Object.entries(filter).map(([k, v]) => [k, v.trim()]).filter(([, v]) => v));
    if (params.sort === "best") delete params.sort; // Product không biết số bán, sắp xếp ở dưới
    productService.getAll(params)
      .then((data) => { if (!stale) { setProducts(data.filter((p) => p.active)); setError(""); } })
      .catch(() => !stale && setError("Không tải được danh sách sản phẩm. Product Service đã chạy chưa?"));
    return () => { stale = true; };
  }, [filter]);

  // "Bán chạy" sắp xếp ở frontend theo top-products của Order; Order lỗi thì giữ thứ tự cũ
  useEffect(() => {
    if (filter.sort !== "best" || sold) return;
    orderService.topProducts(50)
      .then((list) => setSold(Object.fromEntries(list.map((t) => [t.productId, t.sold]))))
      .catch(() => setSold({}));
  }, [filter.sort, sold]);

  const shown = filter.sort === "best" && sold
    ? [...(products ?? [])].sort((a, b) => (sold[b.id] ?? 0) - (sold[a.id] ?? 0))
    : products;
  const set = (key) => (e) => setFilter({ ...filter, [key]: e.target.value });

  return (
    <>
      <h1 className="mb-6 text-3xl font-semibold tracking-tight">Sản phẩm</h1>

      <div className="mb-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Field label="Tìm theo tên">
          <Input type="search" value={filter.keyword} onChange={set("keyword")} placeholder="VD: Nike, Samba..." />
        </Field>
        <Field label="Loại giày">
          <NativeSelect className="w-full" value={filter.categoryId} onChange={set("categoryId")}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {categories.map((c) => <NativeSelectOption key={c.id} value={c.id}>{c.name}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <Field label="Thương hiệu">
          <NativeSelect className="w-full" value={filter.brandId} onChange={set("brandId")}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {brands.map((b) => <NativeSelectOption key={b.id} value={b.id}>{b.name}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <Field label="Sắp xếp">
          <NativeSelect className="w-full" value={filter.sort} onChange={set("sort")}>
            {Object.entries(SORTS).map(([k, label]) => <NativeSelectOption key={k} value={k}>{label}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <div className="grid grid-cols-2 gap-2">
          <Field label="Size">
            <Input value={filter.size} onChange={set("size")} placeholder="VD: 40" maxLength={10} />
          </Field>
          <Field label="Màu">
            <Input value={filter.color} onChange={set("color")} placeholder="VD: Trắng" maxLength={50} />
          </Field>
        </div>
        <div className="grid grid-cols-2 gap-2">
          <Field label="Giá từ">
            <Input type="number" min="0" step="10000" value={filter.minPrice} onChange={set("minPrice")} />
          </Field>
          <Field label="Đến">
            <Input type="number" min="0" step="10000" value={filter.maxPrice} onChange={set("maxPrice")} />
          </Field>
        </div>
      </div>

      <ErrorAlert error={error && { message: error }} className="mb-6" />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {shown?.map((p) => <ProductCard key={p.id} product={p} />)}
      </div>
      {!error && !products && <p className="text-muted-foreground">Đang tải sản phẩm...</p>}
      {!error && products?.length === 0 && <p className="text-muted-foreground">Không tìm thấy sản phẩm.</p>}
    </>
  );
}
