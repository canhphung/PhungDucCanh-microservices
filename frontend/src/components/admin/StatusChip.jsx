import { Badge } from "@/components/ui/badge";
import { ORDER_STATUS } from "../../utils/orderStatus";

const TONE = {
  success: "bg-emerald-50 text-emerald-700",
  warning: "bg-amber-50 text-amber-700",
  error: "bg-red-50 text-red-700",
};
const ORDER_TONE = { PENDING: "warning", COMPLETED: "success", CANCELLED: "error", RETURNED: "error" };

/** Nhãn trạng thái: đơn hàng (status), kinh doanh (active) hoặc tone tự chọn (tone + children). */
export default function StatusChip({ status, active, tone, children }) {
  if (status) tone = ORDER_TONE[status];
  else if (active !== undefined) tone = active ? "success" : undefined;
  const text = children ?? (status ? ORDER_STATUS[status] : active ? "Đang bán" : "Ngừng bán");
  return <Badge variant="secondary" className={TONE[tone]}>{text}</Badge>;
}
