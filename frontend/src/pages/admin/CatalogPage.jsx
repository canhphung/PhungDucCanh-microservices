import { useEffect, useState } from "react";
import PageHeader from "../../components/admin/PageHeader";
import ApiError, { getApiError } from "../../components/ApiError";
import Icon from "../../components/admin/Icon";

const EMPTY = { name: "", description: "" };

/** CRUD cho bảng chỉ có tên + mô tả: dùng chung cho Loại giày và Thương hiệu. */
export default function CatalogPage({ title, description, service }) {
  const [items, setItems] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);

  const load = () => service.getAll().then(setItems).catch((e) => setError(getApiError(e)));

  useEffect(() => {
    load();
  }, [service]);

  function reset() {
    setForm(EMPTY);
    setEditingId(null);
    setError(null);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    try {
      if (editingId) await service.update(editingId, form);
      else await service.create(form);
      reset();
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function handleDelete(item) {
    if (!confirm(`Xóa "${item.name}"?`)) return;
    try {
      await service.remove(item.id);
      setError(null);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <PageHeader group="Danh mục" title={title} description={description} />

      <form className="panel" onSubmit={handleSubmit}>
        <h2>{editingId ? `Sửa #${editingId}` : "Thêm mới"}</h2>
        <label>
          Tên
          <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        </label>
        <label>
          Mô tả
          <input value={form.description ?? ""} onChange={(e) => setForm({ ...form, description: e.target.value })} />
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
          <tr><th>ID</th><th>Tên</th><th>Mô tả</th><th></th></tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.id}>
              <td>{item.id}</td>
              <td>{item.name}</td>
              <td>{item.description}</td>
              <td className="actions">
                <button className="secondary small icon-only" aria-label="Sửa" title="Sửa" onClick={() => { setEditingId(item.id); setForm({ name: item.name, description: item.description ?? "" }); setError(null); }}><Icon name="pen" /></button>
                <button className="danger small icon-only" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(item)}><Icon name="trash" /></button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {items.length === 0 && <p className="empty">Chưa có dữ liệu. Thêm mục đầu tiên bằng form phía trên.</p>}
      </div>
    </>
  );
}
