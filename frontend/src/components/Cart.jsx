import { Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { useCart } from "../context/CartContext";
import { formatPrice } from "../utils/format";

/** Danh sách biến thể đã chọn và tổng tiền dự kiến. */
export default function Cart() {
  const { items, updateQuantity, remove } = useCart();
  // Chỉ là tổng dự kiến; giá cuối cùng do Order Service lấy từ Product Service
  const total = items.reduce((sum, i) => sum + i.price * i.quantity, 0);

  if (items.length === 0) return <p className="text-muted-foreground">Giỏ hàng trống.</p>;

  return (
    <Card className="gap-0 py-0">
      <Table className="[&_td]:px-4 [&_th]:px-4">
        <TableHeader>
          <TableRow>
            <TableHead>Sản phẩm</TableHead>
            <TableHead className="text-right max-sm:hidden">Đơn giá</TableHead><TableHead>Số lượng</TableHead>
            <TableHead className="text-right">Thành tiền</TableHead><TableHead />
          </TableRow>
        </TableHeader>
        <TableBody>
          {items.map((i) => (
            <TableRow key={i.variantId}>
              <TableCell className="whitespace-normal">
                <p className="font-medium">{i.productName}</p>
                <p className="text-muted-foreground">Size {i.size} · {i.color}</p>
              </TableCell>
              <TableCell className="text-right tabular-nums max-sm:hidden">{formatPrice(i.price)}</TableCell>
              <TableCell>
                <Input
                  className="w-20"
                  type="number"
                  min="1"
                  max={Math.min(i.stock ?? 100, 100)}
                  value={i.quantity}
                  aria-label={`Số lượng ${i.productName} size ${i.size}`}
                  onChange={(e) => updateQuantity(i.variantId, e.target.value)}
                />
              </TableCell>
              <TableCell className="text-right tabular-nums">{formatPrice(i.price * i.quantity)}</TableCell>
              <TableCell className="w-0">
                <Button variant="ghost" size="icon-sm" aria-label={`Xóa ${i.productName} size ${i.size}`} title="Xóa" onClick={() => remove(i.variantId)}><Trash2 /></Button>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <div className="flex justify-between border-t px-4 py-3 text-base">
        <span className="text-muted-foreground">Tổng dự kiến</span>
        <strong className="tabular-nums">{formatPrice(total)}</strong>
      </div>
    </Card>
  );
}
