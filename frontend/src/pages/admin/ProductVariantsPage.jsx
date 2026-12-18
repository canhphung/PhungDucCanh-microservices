import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, ImagePlus, Pencil, Plus, Save, Trash2, Warehouse, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { productService } from "../../services/productService";
import { inventoryService } from "../../services/inventoryService";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import SizeTag from "../../components/admin/SizeTag";
import StatusChip from "../../components/admin/StatusChip";

const EMPTY = { size: "", color: "", sku: "", price: "", active: true };
const FIT = { TIGHT: "Chật", FIT: "Vừa chân", LOOSE: "Rộng" };

/** Quản lý biến thể size/màu và ảnh của 1 mẫu giày. */
export default function ProductVariantsPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);
  const [imageUrl, setImageUrl] = useState("");
  const [imageError, setImageError] = useState(null);
  const [stock, setStock] = useState(null); // { variantId: available }, tồn kho do Inventory quản lý
  const [reviews, setReviews] = useState(null);
  const [reviewError, setReviewError] = useState(null);
  const [saving, setSaving] = useState(false); // form biến thể
  const [addingImage, setAddingImage] = useState(false);
  const [notice, setNotice] = useState(""); // báo thành công của biến thể
  const [imageNotice, setImageNotice] = useState("");

  const load = () => {
    productService.getById(id).then(setProduct).catch((e) => setError(getApiError(e)));
    inventoryService.getAll({ productId: id })
      .then((list) => setStock(Object.fromEntries(list.map((s) => [s.variantId, s.available]))))
      .catch(() => setStock("error"));
    productService.getReviews(id).then(setReviews).catch((e) => setReviewError(getApiError(e)));
  };

  useEffect(() => {
    load();
  }, [id]);

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  function reset() {
    setForm(EMPTY);
    setEditingId(null);
    setError(null);
  }

  function startEdit(v) {
    setEditingId(v.id);
    setForm({ size: v.size, color: v.color, sku: v.sku, price: v.price ?? "", active: v.active });
    setError(null);
    setNotice("");
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const data = {
      ...form,
      price: form.price === "" ? null : Number(form.price), // trống = dùng giá mẫu giày
    };
    setSaving(true);
    setNotice("");
    try {
      if (editingId) await productService.updateVariant(id, editingId, data);
      else await productService.addVariant(id, data);
      reset();
      setNotice(editingId ? "Đã lưu biến thể" : "Đã thêm biến thể");
      load();
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  async function handleDeleteVariant(v) {
    if (!confirm(`Xóa biến thể size ${v.size} màu ${v.color}?`)) return;
    setNotice("");
    try {
      await productService.removeVariant(id, v.id);
      setError(null);
      setNotice(`Đã xóa size ${v.size} màu ${v.color}`);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function handleAddImage(e) {
    e.preventDefault();
    setAddingImage(true);
    setImageNotice("");
    try {
      await productService.addImage(id, { imageUrl: imageUrl.trim() });
      setImageUrl("");
      setImageError(null);
      setImageNotice("Đã thêm ảnh");
      load();
    } catch (err) {
      setImageError(getApiError(err));
    } finally {
      setAddingImage(false);
    }
  }

  async function handleDeleteImage(imageId) {
    if (!confirm("Xóa ảnh này?")) return;
    setImageNotice("");
    try {
      await productService.removeImage(id, imageId);
      setImageError(null);
      setImageNotice("Đã xóa ảnh");
      load();
    } catch (err) {
      setImageError(getApiError(err));
    }
  }

  async function handleDeleteReview(r) {
    if (!confirm(`Gỡ đánh giá của "${r.displayName}"?`)) return;
    try {
      await productService.removeReview(r.id);
      setReviewError(null);
      load();
    } catch (err) {
      setReviewError(getApiError(err));
    }
  }

  if (!product) return error ? <ErrorAlert error={error} /> : <p className="text-muted-foreground">Đang tải mẫu giày…</p>;

  return (
    <>
      <Button asChild variant="link" className="mb-2 px-0">
        <Link to="/admin/products"><ArrowLeft />Danh sách mẫu giày</Link>
      </Button>
      <PageHeader
        title={product.name}
        description={`Giá gốc ${formatPrice(product.price)} · ${product.brandName ?? "Chưa có thương hiệu"} · ${product.categoryName ?? "Chưa có loại"}`}
      />

      <h2 className="mb-4 text-xl font-semibold tracking-tight">Biến thể size / màu</h2>
      <Card className="mb-6">
        <CardHeader><CardTitle className="text-lg font-semibold">{editingId ? `Sửa biến thể #${editingId}` : "Thêm biến thể"}</CardTitle></CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <Field label="Size"><Input value={form.size} maxLength={10} required onChange={set("size")} /></Field>
              <Field label="Màu"><Input value={form.color} maxLength={50} required onChange={set("color")} /></Field>
              <Field label="SKU"><Input value={form.sku} maxLength={50} required onChange={set("sku")} /></Field>
              <Field label="Giá riêng (trống = giá gốc)"><Input type="number" min="1" max="9999999999999" value={form.price} onChange={set("price")} /></Field>
            </div>
            <Label className="w-fit">
              <Checkbox checked={form.active} onCheckedChange={(v) => setForm({ ...form, active: v === true })} />
              Đang bán
            </Label>
            <ErrorAlert error={error} />
            <Saved text={notice} />
            <div className="flex flex-wrap gap-2">
              <Button type="submit" disabled={saving}>{editingId ? <><Save />Lưu</> : <><Plus />Thêm</>}</Button>
              {editingId && <Button type="button" variant="outline" onClick={reset}><X />Hủy</Button>}
            </div>
          </form>
        </CardContent>
      </Card>

      <Card className="mb-10 py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Size</TableHead><TableHead>Màu</TableHead><TableHead>SKU</TableHead><TableHead className="text-right">Giá bán</TableHead>
              <TableHead className="text-right">Còn bán</TableHead><TableHead>Trạng thái</TableHead>
              <TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {product.variants.map((v) => (
              <TableRow key={v.id}>
                <TableCell><SizeTag size={v.size} /></TableCell>
                <TableCell>{v.color}</TableCell>
                <TableCell className="text-muted-foreground">{v.sku}</TableCell>
                <TableCell className="text-right tabular-nums">
                  {formatPrice(v.finalPrice)}{v.price == null && <span className="text-muted-foreground"> (giá gốc)</span>}
                </TableCell>
                <TableCell className="text-right tabular-nums">{stock === null ? "…" : stock === "error" ? <span className="text-muted-foreground" title="Không kết nối được Kho hàng">—</span> : stock[v.id] ?? <span className="text-muted-foreground">Chưa nhập kho</span>}</TableCell>
                <TableCell><StatusChip active={v.active} /></TableCell>
                <TableCell className="sticky right-0 w-0 bg-card">
                  <div className="flex gap-2">
                    <Button variant="outline" size="icon-sm" aria-label="Sửa" title="Sửa" onClick={() => startEdit(v)}><Pencil /></Button>
                    <Button asChild variant="outline" size="icon-sm" aria-label="Nhập/xuất kho" title="Nhập/xuất kho">
                      <Link to={`/admin/stocks?variantId=${v.id}`}><Warehouse /></Link>
                    </Button>
                    <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" onClick={() => handleDeleteVariant(v)}><Trash2 /></Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {product.variants.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có biến thể nào. Thêm biến thể rồi nhập kho ở trang Kho hàng để khách mua được.</p>}
      </Card>

      <h2 className="mb-4 text-xl font-semibold tracking-tight">Ảnh</h2>
      <Card className="mb-4">
        <CardContent>
          <form className="flex flex-col gap-3 sm:flex-row sm:items-end" onSubmit={handleAddImage}>
            <Field label="Đường dẫn ảnh" className="flex-1">
              <Input type="url" value={imageUrl} maxLength={500} pattern="https?://.+" title="Bắt đầu bằng http:// hoặc https://" required onChange={(e) => { setImageUrl(e.target.value); setImageNotice(""); }} placeholder="https://..." />
            </Field>
            <Button type="submit" disabled={addingImage}><ImagePlus />{addingImage ? "Đang thêm..." : "Thêm ảnh"}</Button>
          </form>
          <ErrorAlert error={imageError} className="mt-4" />
          <Saved text={imageNotice} className="mt-4" />
        </CardContent>
      </Card>
      {product.images.length === 0 && <p className="text-sm text-muted-foreground">Chưa có ảnh nào.</p>}
      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
        {product.images.map((img) => (
          <figure key={img.id} className="grid gap-2">
            <img src={img.imageUrl} alt={product.name} className="aspect-[3/2] w-full rounded-lg border bg-card object-cover" />
            <Button variant="destructive" size="sm" onClick={() => handleDeleteImage(img.id)}><Trash2 />Xóa ảnh</Button>
          </figure>
        ))}
      </div>

      <h2 className="mt-10 mb-4 text-xl font-semibold tracking-tight">
        Đánh giá{reviews?.count > 0 && <span className="text-muted-foreground tabular-nums"> · {reviews.count} lượt, trung bình {reviews.averageRating.toFixed(1)}/5</span>}
      </h2>
      <ErrorAlert error={reviewError} className="mb-4" />
      <Card className="py-0">
        {reviews === null && !reviewError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải đánh giá…</p>}
        {reviews?.reviews.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có đánh giá nào cho mẫu giày này.</p>}
        {reviews?.reviews.length > 0 && (
          <ul className="divide-y">
            {reviews.reviews.map((r) => (
              <li key={r.id} className="flex flex-wrap items-start justify-between gap-3 px-4 py-3">
                <div className="min-w-0 flex-1">
                  <p className="font-medium">
                    {r.displayName} <span className="font-normal text-muted-foreground tabular-nums">· {r.rating}/5 · {FIT[r.fit]}{r.size && ` · size ${r.size}`} · {new Date(r.createdAt).toLocaleDateString("vi-VN")}</span>
                  </p>
                  {r.comment && <p className="mt-1 text-pretty">{r.comment}</p>}
                </div>
                <Button variant="outline" size="sm" onClick={() => handleDeleteReview(r)}><Trash2 />Gỡ</Button>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </>
  );
}
