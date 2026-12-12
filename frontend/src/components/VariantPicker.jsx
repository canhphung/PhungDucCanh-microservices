import { useEffect, useState } from "react";
import { Check, ShoppingBag } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { useCart } from "../context/CartContext";
import { inventoryService } from "../services/inventoryService";
import { formatPrice } from "../utils/format";
import Field from "./admin/Field";

/**
 * Chọn biến thể size/màu + số lượng rồi thêm vào giỏ. Dùng ở ProductCard và trang chi tiết.
 * Số còn bán lấy từ Inventory (1 lần cho mọi size); Inventory lỗi thì vẫn cho chọn, Order kiểm tra khi đặt.
 */
export default function VariantPicker({ product }) {
  const { add } = useCart();
  const variants = product.variants.filter((v) => v.active);
  const [stock, setStock] = useState(null); // { variantId: available }, {} = không kiểm tra được
  const [picked, setPicked] = useState("");
  const [quantity, setQuantity] = useState(1);
  const [added, setAdded] = useState(false);

  const ids = variants.map((v) => v.id).join(",");
  useEffect(() => {
    if (!ids) return;
    inventoryService.availability(ids.split(",").map(Number))
      .then((list) => setStock(Object.fromEntries(list.map((a) => [a.variantId, a.available]))))
      .catch(() => setStock({}));
  }, [ids]);

  const left = (v) => stock?.[v.id]; // undefined = chưa biết
  const soldOut = (v) => left(v) === 0;

  // Chưa chọn thì mặc định size đầu tiên còn hàng
  const variantId = picked || (stock ? variants.find((v) => !soldOut(v))?.id ?? "" : "");
  const variant = variants.find((v) => v.id === Number(variantId));
  const max = variant ? left(variant) : undefined;

  function handleAdd() {
    add(product, variant, Number(quantity), max ?? null);
    setQuantity(1);
    setAdded(true);
  }

  if (variants.length === 0 || (stock && variants.every(soldOut))) {
    return <p className="text-sm text-muted-foreground">Tạm hết hàng</p>;
  }

  return (
    <div className="grid gap-3">
      <p className="text-lg font-semibold tabular-nums">{formatPrice(variant?.finalPrice ?? product.price)}</p>
      <div className="grid grid-cols-[minmax(0,1fr)_5rem] gap-2">
        <Field label="Size / màu">
          <NativeSelect className="w-full" value={variantId} disabled={!stock} onChange={(e) => { setPicked(e.target.value); setAdded(false); }}>
            {!stock && <NativeSelectOption value="">Đang kiểm tra tồn kho…</NativeSelectOption>}
            {stock && variants.map((v) => (
              <NativeSelectOption key={v.id} value={v.id} disabled={soldOut(v)}>
                Size {v.size} · {v.color} {soldOut(v) ? "(hết hàng)" : left(v) != null ? `(còn ${left(v)})` : ""}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </Field>
        <Field label="Số lượng">
          <Input
            type="number"
            min="1"
            max={max}
            value={quantity}
            onChange={(e) => { setQuantity(e.target.value); setAdded(false); }}
          />
        </Field>
      </div>
      <Button onClick={handleAdd} disabled={!variant || quantity < 1 || (max != null && quantity > max)}>
        <ShoppingBag />Thêm vào giỏ
      </Button>
      {added && <p className="flex items-center gap-1 text-sm text-emerald-700" role="status"><Check className="size-4" />Đã thêm vào giỏ</p>}
    </div>
  );
}
