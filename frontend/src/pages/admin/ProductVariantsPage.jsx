import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { productService } from "../../services/productService";
import PageHeader from "../../components/admin/PageHeader";
import StatusChip from "../../components/admin/StatusChip";
import ApiError, { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import Icon from "../../components/admin/Icon";

const EMPTY = { size: "", color: "", sku: "", price: "", quantity: 0, active: true };

/** Quản lý biến thể size/màu và ảnh của 1 mẫu giày. */
export default function ProductVariantsPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);
  const [imageUrl, setImageUrl] = useState("");
  const [imageError, setImageError] = useState(null);

  const load = () => productService.getById(id).then(setProduct).catch((e) => setError(getApiError(e)));

  useEffect(() => {
    load();
  }, [id]);

  const set = (field) => (e) =>
    setForm({ ...form, [field]: e.target.type === "checkbox" ? e.target.checked : e.target.value });

  function reset() {
    setForm(EMPTY);
    setEditingId(null);
    setError(null);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const data = {
      ...form,
      price: form.price === "" ? null : Number(form.price), // trống = dùng giá mẫu giày
      quantity: form.quantity === "" ? null : Number(form.quantity),
    };
    try {
      if (editingId) await productService.updateVariant(id, editingId, data);
      else await productService.addVariant(id, data);
      reset();
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function handleDeleteVariant(v) {
    if (!confirm(`Xóa biến thể size ${v.size} màu ${v.color}?`)) return;
    try {
      await productService.removeVariant(id, v.id);
      setError(null);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function handleAddImage(e) {
    e.preventDefault();
    try {
      await productService.addImage(id, { imageUrl });
      setImageUrl("");
      setImageError(null);
      load();
    } catch (err) {
      setImageError(getApiError(err));
    }
  }

  async function handleDeleteImage(imageId) {
    if (!confirm("Xóa ảnh này?")) return;
    await productService.removeImage(id, imageId);
    load();
  }

  if (!product) return <ApiError error={error} />;

  return (
    <>
      <Link className="back" to="/admin/products"><Icon name="arrow-left" />Danh sách mẫu giày</Link>
      <PageHeader
        group="Danh mục · Mẫu giày"
        title={product.name}
        description={`Giá gốc ${formatPrice(product.price)} · ${product.brandName ?? "Chưa có thương hiệu"} · ${product.categoryName ?? "Chưa có loại"}`}
      />

      <h2>Biến thể size / màu</h2>
      <form className="panel" onSubmit={handleSubmit}>
        <h3>{editingId ? `Sửa biến thể #${editingId}` : "Thêm biến thể"}</h3>
        <div className="form-grid">
          <label>Size<input value={form.size} onChange={set("size")} /></label>
          <label>Màu<input value={form.color} onChange={set("color")} /></label>
          <label>SKU<input value={form.sku} onChange={set("sku")} /></label>
          <label>Giá riêng (trống = giá gốc)<input type="number" min="1" value={form.price} onChange={set("price")} /></label>
          <label>Tồn kho<input type="number" min="0" value={form.quantity} onChange={set("quantity")} /></label>
        </div>
        <label className="check">
          <input type="checkbox" checked={form.active} onChange={set("active")} /> Đang bán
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
            <th>Size</th><th>Màu</th><th>SKU</th><th className="num">Giá bán</th>
            <th className="num">Tồn kho</th><th>Trạng thái</th><th></th>
          </tr>
        </thead>
        <tbody>
          {product.variants.map((v) => (
            <tr key={v.id}>
              <td>{v.size}</td>
              <td>{v.color}</td>
              <td>{v.sku}</td>
              <td className="num">{formatPrice(v.finalPrice)}{v.price == null && <span className="muted"> (giá gốc)</span>}</td>
              <td className="num">{v.quantity}</td>
              <td><StatusChip active={v.active} /></td>
              <td className="actions">
                <button className="secondary small icon-only" aria-label="Sửa" title="Sửa" onClick={() => {
                  setEditingId(v.id);
                  setForm({ size: v.size, color: v.color, sku: v.sku, price: v.price ?? "", quantity: v.quantity, active: v.active });
                  setError(null);
                }}><Icon name="pen" /></button>
                <button className="danger small icon-only" aria-label="Xóa" title="Xóa" onClick={() => handleDeleteVariant(v)}><Icon name="trash" /></button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {product.variants.length === 0 && <p className="empty">Chưa có biến thể nào. Khách chỉ mua được khi mẫu giày có ít nhất một size còn hàng.</p>}
      </div>

      <h2 className="section">Ảnh</h2>
      <form className="panel inline" onSubmit={handleAddImage}>
        <label>Đường dẫn ảnh<input value={imageUrl} onChange={(e) => setImageUrl(e.target.value)} placeholder="https://..." /></label>
        <button type="submit"><Icon name="image" />Thêm ảnh</button>
      </form>
      <ApiError error={imageError} />
      <div className="thumbs">
        {product.images.map((img) => (
          <figure key={img.id}>
            <img src={img.imageUrl} alt={product.name} />
            <button className="danger small" onClick={() => handleDeleteImage(img.id)}><Icon name="trash" />Xóa ảnh</button>
          </figure>
        ))}
      </div>
    </>
  );
}
