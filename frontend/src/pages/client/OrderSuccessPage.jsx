import { Link, useLocation } from "react-router-dom";
import { CircleCheck } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatPrice } from "../../utils/format";
import StatusChip from "../../components/admin/StatusChip";
import { PAYMENT_METHOD, needsPayment } from "../../utils/payment";

export default function OrderSuccessPage() {
  const order = useLocation().state?.order;

  // Vào thẳng URL (không qua đặt hàng) thì không có dữ liệu đơn
  if (!order) {
    return (
      <>
        <h1 className="mb-4 text-3xl font-semibold tracking-tight">Không có thông tin đơn hàng</h1>
        <Button asChild><Link to="/products">Tiếp tục mua sắm</Link></Button>
      </>
    );
  }

  return (
    <div className="max-w-3xl">
      <h1 className="mb-2 flex items-center gap-2 text-3xl font-semibold tracking-tight">
        <CircleCheck className="size-7 text-emerald-600" />Đặt hàng thành công
      </h1>
      <p className="mb-1 flex flex-wrap items-center gap-2">
        Mã đơn hàng: <strong>#{order.id}</strong> · Trạng thái: <StatusChip status={order.status} />
      </p>
      <p className="mb-1">Thanh toán: {PAYMENT_METHOD[order.paymentMethod]}</p>
      {order.shippingAddress && (
        <p className="mb-6 text-muted-foreground">
          Giao đến: {order.receiverName && `${order.receiverName} · ${order.receiverPhone} · `}{order.shippingAddress}
        </p>
      )}

      <Card className="mb-6 py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Sản phẩm</TableHead>
              <TableHead className="text-right max-sm:hidden">Đơn giá</TableHead><TableHead className="text-right">SL</TableHead>
              <TableHead className="text-right">Thành tiền</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {order.items.map((i) => (
              <TableRow key={i.id}>
                <TableCell className="whitespace-normal">
                  <p className="font-medium">{i.productName}</p>
                  <p className="text-muted-foreground">Size {i.size} · {i.color}</p>
                </TableCell>
                <TableCell className="text-right tabular-nums max-sm:hidden">{formatPrice(i.unitPrice)}</TableCell>
                <TableCell className="text-right tabular-nums">{i.quantity}</TableCell>
                <TableCell className="text-right tabular-nums">{formatPrice(i.amount)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
          <TableFooter>
            {Number(order.discountAmount) > 0 && [["Tiền hàng", formatPrice(order.subtotal)], [`Mã ${order.voucherCode}`, `−${formatPrice(order.discountAmount)}`]].map(([label, value]) => (
              <TableRow key={label} className="font-normal text-muted-foreground">
                <TableCell colSpan={2} className="sm:hidden">{label}</TableCell>
                <TableCell colSpan={3} className="max-sm:hidden">{label}</TableCell>
                <TableCell className="text-right tabular-nums">{value}</TableCell>
              </TableRow>
            ))}
            <TableRow>
              <TableCell colSpan={2} className="sm:hidden">Tổng tiền</TableCell>
              <TableCell colSpan={3} className="max-sm:hidden">Tổng tiền</TableCell>
              <TableCell className="text-right font-semibold tabular-nums">{formatPrice(order.totalAmount)}</TableCell>
            </TableRow>
          </TableFooter>
        </Table>
      </Card>

      <div className="flex flex-wrap gap-2">
        {needsPayment(order) ? (
          <Button asChild><Link to={`/payment/${order.id}`}>Thanh toán ngay</Link></Button>
        ) : (
          <Button asChild><Link to="/orders">Xem đơn hàng của tôi</Link></Button>
        )}
        <Button asChild variant="outline"><Link to="/products">Tiếp tục mua sắm</Link></Button>
      </div>
    </div>
  );
}
