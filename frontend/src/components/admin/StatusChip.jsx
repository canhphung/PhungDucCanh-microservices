import { ORDER_STATUS } from "../../utils/orderStatus";

const ORDER_TONE = { PENDING: "warning", COMPLETED: "success", CANCELLED: "error" };

/** Chip trạng thái đơn hàng (status) hoặc trạng thái kinh doanh (active). */
export default function StatusChip({ status, active }) {
  if (status) return <span className={`chip ${ORDER_TONE[status] ?? ""}`}>{ORDER_STATUS[status]}</span>;
  return <span className={`chip ${active ? "success" : ""}`}>{active ? "Đang bán" : "Ngừng bán"}</span>;
}
