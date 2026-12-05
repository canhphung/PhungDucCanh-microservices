import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { productService } from "../../services/productService";
import { categoryService } from "../../services/categoryService";
import { brandService } from "../../services/brandService";
import PageHeader from "../../components/admin/PageHeader";
import StatusChip from "../../components/admin/StatusChip";
import ApiError, { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import Icon from "../../components/admin/Icon";

const EMPTY = { name: "", description: "", price: "", active: true, categoryId: "", brandId: "" };

export default function ProductAdminPage() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);

  const load = () => productService.getAll().then(setProducts).catch((e) => setError(getApiError(e)));

  useEffect(() => {
    load();
    categoryService.getAll().then(setCategories);
    brandService.getAll().then(setBrands);
  }, []);

  const set = (field) => (e) =>
    setForm({ ...form, [field]: e.target.type === "checkbox" ? e.target.checked : e.target.value });

  function reset() {
    setForm(EMPTY);
    setEditingId(null);
    setError(null);
  }

  function startEdit(p) {
    setEditingId(p.id);
    setForm({
      name: p.name,
      description: p.description ?? "",
      price: p.price,
      active: p.active,
      categoryId: p.categoryId ?? "",
      brandId: p.brandId ?? "",
    });
    setError(null);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    // Ô trống gửi null để backend báo lỗi validation / bỏ liên kết
    const data = {
      ...form,
      price: form.price === "" ? null : Number(form.price),
      categoryId: form.categoryId || null,
      brandId: form.brandId || null,
    };
    try {
      if (editingId) await productService.update(editingId, data);
      else await productService.create(data);
      reset();
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function handleDelete(p) {
    if (!confirm(`Xóa "${p.name}"? Ảnh và biến thể cũng bị xóa.`)) return;
    try {
      await productService.remove(p.id);
      setError(null);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <PageHeader group="Danh mục" title="Mẫu giày" description="Thông tin chung và giá gốc của từng mẫu. Size, màu, tồn kho và ảnh quản lý ở trang Biến thể & ảnh." />

      <form className="panel" onSubmit={handleSubmit}>
        <h2>{editingId ? `Sửa mẫu giày #${editingId}` : "Thêm mẫu giày"}</h2>
        <div className="form-grid">
          <label>Tên<input value={form.name} onChange={set("name")} /></label>
          <label>Giá gốc (VNĐ)<input type="number" min="1" value={form.price} onChange={set("price")} /></label>
          <label>
            Loại giày
            <select value={form.categoryId} onChange={set("categoryId")}>
              <option value="">-- Không chọn --</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </label>
          <label>
            Thương hiệu
            <select value={form.brandId} onChange={set("brandId")}>
              <option value="">-- Không chọn --</option>
              {brands.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
            </select>
          </label>
        </div>
        <label>Mô tả<input value={form.description} onChange={set("description")} /></label>
        <label className="check">
          <input type="checkbox" checked={form.active} onChange={set("active")} /> Đang kinh doanh
        </label>
        <ApiError error={error} />
        <div className="actions">
          <button type="submit">{editingId ? <><Icon name="floppy-disk" />Lưu</> : <><Icon name="plus" />Thêm</>}</button>
          {editingId && <button type="button" className="secondary" onClick={reset}><Icon name="xmark" />Hủy</button>}
        </div>
      </form>

      <div className="table-card">
      <table>
        <thead>
          <tr>
            <th>ID</th><th>Tên</th><th>Thương hiệu</th><th>Loại</th>
            <th className="num">Giá gốc</th><th>Biến thể</th><th>Trạng thái</th><th></th>
          </tr>
        </thead>
        <tbody>
          {products.map((p) => (
            <tr key={p.id}>
              <td>{p.id}</td>
              <td>{p.name}</td>
              <td>{p.brandName}</td>
              <td>{p.categoryName}</td>
              <td className="num">{formatPrice(p.price)}</td>
              <td>{p.variants.length}</td>
              <td><StatusChip active={p.active} /></td>
              <td className="actions">
                <button className="secondary small icon-only" aria-label="Sửa" title="Sửa" onClick={() => startEdit(p)}><Icon name="pen" /></button>
                <Link className="button secondary small" to={`/admin/products/${p.id}`}><Icon name="layer-group" />Biến thể & ảnh</Link>
                <button className="danger small icon-only" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(p)}><Icon name="trash" /></button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      </div>
    </>
  );
}
