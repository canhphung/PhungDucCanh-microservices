import { useEffect, useState } from "react";
import { Pencil, Plus, Save, Trash2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";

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
      <PageHeader title={title} description={description} />

      <Card className="mb-6">
        <CardHeader><CardTitle className="text-lg font-semibold">{editingId ? `Sửa #${editingId}` : "Thêm mới"}</CardTitle></CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <Field label="Tên"><Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
            <Field label="Mô tả"><Input value={form.description ?? ""} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
            <ErrorAlert error={error} />
            <div className="flex flex-wrap gap-2">
              <Button type="submit">{editingId ? <><Save />Lưu</> : <><Plus />Thêm</>}</Button>
              {editingId && <Button type="button" variant="outline" onClick={reset}><X />Hủy</Button>}
            </div>
          </form>
        </CardContent>
      </Card>

      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow><TableHead>ID</TableHead><TableHead>Tên</TableHead><TableHead>Mô tả</TableHead><TableHead className="sticky right-0 bg-card" /></TableRow>
          </TableHeader>
          <TableBody>
            {items.map((item) => (
              <TableRow key={item.id}>
                <TableCell className="tabular-nums">{item.id}</TableCell>
                <TableCell className="font-medium">{item.name}</TableCell>
                <TableCell>{item.description}</TableCell>
                <TableCell className="sticky right-0 w-0 bg-card">
                  <div className="flex gap-2">
                    <Button variant="outline" size="icon-sm" aria-label="Sửa" title="Sửa" onClick={() => { setEditingId(item.id); setForm({ name: item.name, description: item.description ?? "" }); setError(null); }}><Pencil /></Button>
                    <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(item)}><Trash2 /></Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {items.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có dữ liệu. Thêm mục đầu tiên bằng form phía trên.</p>}
      </Card>
    </>
  );
}
