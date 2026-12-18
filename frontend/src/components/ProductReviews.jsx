import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Star } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { productService } from "../services/productService";
import { useAuth } from "../context/AuthContext";
import { getApiError } from "./ApiError";
import ErrorAlert from "./admin/ErrorAlert";
import Field from "./admin/Field";
import Saved from "./admin/Saved";
import Textarea from "./Textarea";

const FIT = { TIGHT: "Chật", FIT: "Vừa chân", LOOSE: "Rộng" };
const EMPTY = { rating: "5", fit: "FIT", comment: "", displayName: "", variantId: "" };

function Stars({ value }) {
  return (
    <span className="inline-flex text-amber-500" role="img" aria-label={`${value} trên 5 sao`}>
      {[1, 2, 3, 4, 5].map((n) => <Star key={n} aria-hidden="true" className={`size-4 ${n <= Math.round(value) ? "fill-current" : "text-muted-foreground/40"}`} />)}
    </span>
  );
}

/** Đánh giá của mẫu giày: điểm trung bình, độ vừa chân, danh sách và form gửi đánh giá (chỉ khách đã nhận hàng). */
export default function ProductReviews({ product }) {
  const [data, setData] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [form, setForm] = useState(EMPTY);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [sent, setSent] = useState(false);
  const { user } = useAuth();

  const [version, setVersion] = useState(0); // tăng sau khi gửi để tải lại danh sách

  useEffect(() => {
    let stale = false;
    productService.getReviews(product.id)
      .then((d) => { if (!stale) { setData(d); setLoadError(null); } })
      .catch((e) => !stale && setLoadError(getApiError(e)));
    return () => { stale = true; };
  }, [product.id, version]);

  const set = (key) => (e) => { setForm({ ...form, [key]: e.target.value }); setSent(false); };

  async function handleSubmit(e) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      await productService.addReview(product.id, {
        customerId: user.id,
        variantId: form.variantId ? Number(form.variantId) : null,
        rating: Number(form.rating),
        fit: form.fit,
        comment: form.comment.trim() || null,
        displayName: form.displayName.trim(),
      });
      setForm(EMPTY);
      setError(null);
      setSent(true);
      setVersion((v) => v + 1);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setBusy(false);
    }
  }

  const reviews = [...(data?.reviews ?? [])].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));

  return (
    <section className="mt-12 grid items-start gap-8 md:grid-cols-[minmax(0,1fr)_22rem]">
      <div>
        <h2 className="mb-4 text-xl font-semibold tracking-tight">Đánh giá</h2>
        <ErrorAlert error={loadError} className="mb-4" />
        {!data && !loadError && <p className="text-muted-foreground">Đang tải...</p>}
        {data && (
          <>
            {data.count > 0 ? (
              <div className="mb-6 flex flex-wrap items-center gap-x-6 gap-y-2">
                <p className="flex items-center gap-2">
                  <span className="text-2xl font-semibold tabular-nums">{data.averageRating.toFixed(1)}</span>
                  <Stars value={data.averageRating} />
                  <span className="text-sm text-muted-foreground tabular-nums">{data.count} đánh giá</span>
                </p>
                <p className="text-sm text-muted-foreground tabular-nums">
                  {Object.entries(FIT).map(([k, label]) => `${label} ${data.fitCounts[k] ?? 0}`).join(" · ")}
                </p>
              </div>
            ) : (
              <p className="mb-6 text-muted-foreground">Chưa có đánh giá nào.</p>
            )}
            <ul className="grid gap-4">
              {reviews.map((r) => (
                <li key={r.id} className="grid gap-1 border-b pb-4 last:border-b-0">
                  <p className="flex flex-wrap items-center gap-2">
                    <span className="font-medium">{r.displayName}</span>
                    <Stars value={r.rating} />
                  </p>
                  <p className="text-sm text-muted-foreground">
                    {r.size && `Size ${r.size} · `}{FIT[r.fit]} · {new Date(r.createdAt).toLocaleDateString("vi-VN")}
                  </p>
                  {r.comment && <p className="text-pretty">{r.comment}</p>}
                </li>
              ))}
            </ul>
          </>
        )}
      </div>

      <Card>
        <CardHeader><CardTitle className="text-lg font-semibold">Viết đánh giá</CardTitle></CardHeader>
        <CardContent>
          {!user ? (
            <div className="grid justify-items-start gap-3">
              <p className="text-muted-foreground">Đăng nhập để viết đánh giá cho mẫu giày đã mua.</p>
              <Button asChild variant="outline"><Link to={`/login?next=/products/${product.id}`}>Đăng nhập</Link></Button>
            </div>
          ) : (
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <div className="grid grid-cols-2 gap-2">
              <Field label="Số sao">
                <NativeSelect className="w-full" value={form.rating} onChange={set("rating")}>
                  {[5, 4, 3, 2, 1].map((n) => <NativeSelectOption key={n} value={n}>{n} sao</NativeSelectOption>)}
                </NativeSelect>
              </Field>
              <Field label="Độ vừa chân">
                <NativeSelect className="w-full" value={form.fit} onChange={set("fit")}>
                  {Object.entries(FIT).map(([k, label]) => <NativeSelectOption key={k} value={k}>{label}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
            </div>
            <Field label="Size đã mua (không bắt buộc)">
              <NativeSelect className="w-full" value={form.variantId} onChange={set("variantId")}>
                <NativeSelectOption value="">Không chọn</NativeSelectOption>
                {product.variants.map((v) => <NativeSelectOption key={v.id} value={v.id}>Size {v.size} · {v.color}</NativeSelectOption>)}
              </NativeSelect>
            </Field>
            <Field label="Nhận xét">
              <Textarea value={form.comment} maxLength={1000} onChange={set("comment")} />
            </Field>
            <Field label="Tên hiển thị">
              <Input value={form.displayName} maxLength={100} required onChange={set("displayName")} />
            </Field>
            <ErrorAlert error={error} />
            {sent && <Saved text="Đã gửi đánh giá" />}
            <Button type="submit" disabled={busy || !form.displayName.trim()}>{busy ? "Đang gửi..." : "Gửi đánh giá"}</Button>
          </form>
          )}
        </CardContent>
      </Card>
    </section>
  );
}
