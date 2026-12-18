import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft, CircleCheck } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { orderService } from "../../services/orderService";
import { productService } from "../../services/productService";
import { inventoryService } from "../../services/inventoryService";
import { returnService } from "../../services/returnService";
import { useAuth } from "../../context/AuthContext";
import { RETURN_DAYS, RETURN_TYPE, canRequestReturn } from "../../utils/returnStatus";
import { formatPrice } from "../../utils/format";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import Textarea from "../../components/Textarea";

const BackLink = () => (
  <Button asChild variant="link" className="mb-4 px-0"><Link to="/orders"><ArrowLeft />Đơn hàng của tôi</Link></Button>
);

// Đọc đơn, các yêu cầu cũ của đơn, biến thể của từng mẫu (để đổi size) và tồn kho các size đó
async function loadData(orderId, customerId) {
  const [order, requests] = await Promise.all([
    orderService.getById(orderId),
    returnService.getAll({ customerId, orderId }),
  ]);
  if (order.customerId !== customerId) throw Object.assign(new Error(), { response: { data: { message: "Không tìm thấy đơn hàng" } } });

  // Yêu cầu chưa bị từ chối/hủy vẫn chiếm số lượng (Return kiểm tra cùng quy tắc)
  const used = {};
  requests.filter((r) => !["REJECTED", "CANCELLED"].includes(r.status))
    .flatMap((r) => r.items)
    .forEach((i) => { used[i.orderItemId] = (used[i.orderItemId] ?? 0) + i.quantity; });

  // Lỗi tải mẫu giày thì vẫn trả hàng được, chỉ không có size để đổi
  const productIds = [...new Set(order.items.map((i) => i.productId))];
  const products = await Promise.all(productIds.map((id) => productService.getById(id).catch(() => null)));
  const sizes = {};
  order.items.forEach((item) => {
    const product = products.find((p) => p?.id === item.productId);
    // Mẫu đã ngừng bán thì không đổi sang size nào được (Return Service cũng từ chối)
    sizes[item.id] = (product?.active ? product.variants : []).filter((v) => v.active && v.color === item.color && v.size !== item.size);
  });

  const ids = [...new Set(Object.values(sizes).flat().map((v) => v.id))];
  const stock = ids.length
    ? await inventoryService.availability(ids)
      .then((list) => Object.fromEntries(list.map((a) => [a.variantId, a.available])))
      .catch(() => ({}))
    : {};
  return { order, used, sizes, stock };
}

/** Khách gửi yêu cầu đổi size hoặc trả hàng cho đơn đã giao, trong hạn 7 ngày. */
export default function ReturnRequestPage() {
  const orderId = Number(useParams().orderId);
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [type, setType] = useState("EXCHANGE");
  const [lines, setLines] = useState({}); // { orderItemId: { quantity, newVariantId } }, có khóa = đã tích
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [created, setCreated] = useState(null);
  const customerId = useAuth().user.id;

  useEffect(() => {
    let stale = false;
    loadData(orderId, customerId).then((d) => !stale && setData(d)).catch((e) => !stale && setError(getApiError(e)));
    return () => { stale = true; };
  }, [orderId, customerId]);

  if (!data) {
    return <><BackLink />{error ? <ErrorAlert error={error} /> : <p className="text-muted-foreground">Đang tải...</p>}</>;
  }

  const { order, used, sizes, stock } = data;
  // returnedQuantity đã nằm trong used (yêu cầu RETURN đã duyệt) nên lấy số lớn hơn để không trừ 2 lần
  const maxOf = (item) => Math.max(item.quantity - Math.max(item.returnedQuantity ?? 0, used[item.id] ?? 0), 0);

  if (created) {
    return (
      <div className="max-w-xl">
        <h1 className="mb-2 flex items-center gap-2 text-3xl font-semibold tracking-tight">
          <CircleCheck className="size-7 text-emerald-600" />Đã gửi yêu cầu #{created.id}
        </h1>
        <p className="mb-1">{RETURN_TYPE[created.type]} cho đơn #{created.orderId}.</p>
        {created.type === "RETURN" && created.refundAmount != null && (
          <p className="mb-1 tabular-nums">Số tiền hoàn dự kiến: <strong>{formatPrice(created.refundAmount)}</strong></p>
        )}
        <p className="mb-6 text-muted-foreground">
          Vui lòng gửi giày về cửa hàng. {created.type === "RETURN" ? "Số tiền hoàn được chốt khi cửa hàng duyệt." : "Size mới đã được giữ cho bạn."}
        </p>
        <div className="flex flex-wrap gap-2">
          <Button asChild><Link to="/returns">Xem đổi/trả của tôi</Link></Button>
          <Button asChild variant="outline"><Link to="/orders">Đơn hàng của tôi</Link></Button>
        </div>
      </div>
    );
  }

  if (!canRequestReturn(order)) {
    return (
      <>
        <BackLink />
        <h1 className="mb-2 text-3xl font-semibold tracking-tight">Đổi/Trả đơn #{order.id}</h1>
        <p className="text-muted-foreground">Chỉ đổi/trả được đơn đã giao thành công, trong {RETURN_DAYS} ngày kể từ khi nhận hàng.</p>
      </>
    );
  }

  const exchange = type === "EXCHANGE";
  const picked = Object.entries(lines);
  const setLine = (id, patch) => setLines((all) => ({ ...all, [id]: { ...all[id], ...patch } }));
  const toggle = (item, checked) => setLines((all) => {
    const next = { ...all };
    if (checked) next[item.id] = { quantity: 1, newVariantId: "" };
    else delete next[item.id];
    return next;
  });
  const ready = picked.length > 0 && reason.trim() && (!exchange || picked.every(([, l]) => l.newVariantId));

  async function handleSubmit(e) {
    e.preventDefault();
    if (!ready || busy) return;
    setBusy(true);
    try {
      const result = await returnService.create({
        customerId,
        orderId,
        type,
        reason: reason.trim(),
        items: picked.map(([id, l]) => ({
          orderItemId: Number(id),
          quantity: Number(l.quantity),
          newVariantId: exchange ? Number(l.newVariantId) : null,
        })),
      });
      setCreated(result);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="max-w-3xl">
      <BackLink />
      <h1 className="mb-2 text-3xl font-semibold tracking-tight">Đổi/Trả đơn #{order.id}</h1>
      <p className="mb-6 text-muted-foreground">
        Nhận hàng lúc {new Date(order.completedAt).toLocaleString("vi-VN")}. Hạn đổi/trả {RETURN_DAYS} ngày.
      </p>

      <Card>
        <CardHeader>
          <CardTitle className="text-lg font-semibold">Yêu cầu mới</CardTitle>
          <CardDescription>Đổi size: cùng mẫu, cùng màu, không tính chênh lệch giá. Trả hàng: hoàn tiền theo giá đã trả.</CardDescription>
        </CardHeader>
        <CardContent>
          <form className="grid gap-5" onSubmit={handleSubmit}>
            <Field label="Loại yêu cầu" className="max-w-56">
              <NativeSelect className="w-full" value={type} onChange={(e) => setType(e.target.value)}>
                {Object.entries(RETURN_TYPE).map(([k, label]) => <NativeSelectOption key={k} value={k}>{label}</NativeSelectOption>)}
              </NativeSelect>
            </Field>

            <fieldset className="grid gap-3">
              <legend className="mb-2 text-sm font-medium">Sản phẩm</legend>
              {order.items.map((item) => {
                const max = maxOf(item);
                const line = lines[item.id];
                const options = sizes[item.id];
                return (
                  <div key={item.id} className="grid gap-3 rounded-lg border p-3">
                    <label className="flex items-start gap-3">
                      <Checkbox className="mt-0.5" aria-label={`Chọn ${item.productName} size ${item.size}`} checked={!!line} disabled={max === 0} onCheckedChange={(c) => toggle(item, c)} />
                      <span className="grid gap-0.5">
                        <span className="font-medium">{item.productName}</span>
                        <span className="text-sm text-muted-foreground">
                          Size {item.size} · {item.color} · mua {item.quantity}
                          {max === 0 ? " · đã đổi/trả hết" : max < item.quantity ? ` · còn đổi/trả được ${max}` : ""}
                        </span>
                      </span>
                    </label>
                    {line && (
                      <div className="grid gap-3 pl-7 sm:grid-cols-[6rem_minmax(0,16rem)]">
                        <Field label="Số lượng">
                          <Input type="number" min="1" max={max} value={line.quantity}
                            onChange={(e) => setLine(item.id, { quantity: Math.min(Math.max(Number(e.target.value) || 1, 1), max) })} />
                        </Field>
                        {exchange && (
                          <Field label="Size mới">
                            {options.length ? (
                              <NativeSelect className="w-full" value={line.newVariantId} onChange={(e) => setLine(item.id, { newVariantId: e.target.value })}>
                                <NativeSelectOption value="">Chọn size</NativeSelectOption>
                                {options.map((v) => {
                                  const left = stock[v.id];
                                  return (
                                    <NativeSelectOption key={v.id} value={v.id} disabled={left === 0}>
                                      Size {v.size} {left === 0 ? "(hết hàng)" : left != null ? `(còn ${left})` : ""}
                                    </NativeSelectOption>
                                  );
                                })}
                              </NativeSelect>
                            ) : (
                              <p className="font-normal text-muted-foreground">Mẫu này không còn size khác cùng màu.</p>
                            )}
                          </Field>
                        )}
                      </div>
                    )}
                  </div>
                );
              })}
            </fieldset>

            <Field label="Lý do">
              <Textarea value={reason} maxLength={500} required onChange={(e) => setReason(e.target.value)}
                placeholder={exchange ? "VD: Giày chật, muốn đổi lên 1 size" : "VD: Không vừa ý, muốn trả lại"} />
            </Field>

            <ErrorAlert error={error} />
            <Button type="submit" className="justify-self-start" disabled={!ready || busy}>
              {busy ? "Đang gửi..." : "Gửi yêu cầu"}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
