import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowLeft } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardAction, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { returnService } from "../../services/returnService";
import { useAuth } from "../../context/AuthContext";
import { RETURN_STATUS, RETURN_TYPE } from "../../utils/returnStatus";
import { formatPrice } from "../../utils/format";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import StatusChip from "../../components/admin/StatusChip";
import Pagination from "../../components/admin/Pagination";
import Saved from "../../components/admin/Saved";

const TONE = { PENDING: "warning", APPROVED: "success", REJECTED: "error" };

/** Các yêu cầu đổi/trả của khách; hủy được khi còn chờ gửi hàng. */
export default function MyReturnsPage() {
  const [data, setData] = useState(null); // PageResponse, mới nhất trước
  const [page, setPage] = useState(0);
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [notice, setNotice] = useState("");
  const customerId = useAuth().user.id;
  const requests = data?.content;

  const load = () =>
    returnService.search({ customerId, page, size: 10 })
      .then(setData)
      .catch((e) => { setData((d) => d ?? { content: [] }); setError(getApiError(e)); });

  useEffect(() => {
    load();
  }, [page]);

  async function handleCancel(r) {
    if (!confirm(`Hủy yêu cầu #${r.id}?`)) return;
    setBusyId(r.id);
    setNotice("");
    try {
      await returnService.cancel(r.id, customerId);
      setError(null);
      setNotice(`Đã hủy yêu cầu #${r.id}`);
    } catch (err) {
      setError(getApiError(err));
    }
    setBusyId(null);
    load(); // lỗi cũng tải lại: admin có thể vừa xử lý yêu cầu
  }

  return (
    <>
      <Button asChild variant="link" className="mb-4 px-0"><Link to="/orders"><ArrowLeft />Đơn hàng của tôi</Link></Button>
      <h1 className="mb-6 text-3xl font-semibold tracking-tight">Đổi/Trả của tôi</h1>
      <ErrorAlert error={error} className="mb-6" />
      <Saved text={notice} className="mb-6" />
      {!requests && !error && <p className="text-muted-foreground">Đang tải...</p>}
      {requests?.length === 0 && !error && <p className="text-muted-foreground">Bạn chưa có yêu cầu đổi/trả nào.</p>}

      <div className="grid max-w-3xl gap-4">
        {requests?.map((r) => (
          <Card key={r.id}>
            <CardHeader>
              <CardTitle className="text-lg font-semibold">{RETURN_TYPE[r.type]} #{r.id}</CardTitle>
              <CardDescription>{new Date(r.createdAt).toLocaleString("vi-VN")} · Đơn #{r.orderId}</CardDescription>
              <CardAction><StatusChip tone={TONE[r.status]}>{RETURN_STATUS[r.status]}</StatusChip></CardAction>
            </CardHeader>
            <CardContent>
              <ul className="grid gap-1">
                {r.items.map((i) => (
                  <li key={i.id} className="flex justify-between gap-4">
                    <span>{i.productName} · size {i.size}{i.newSize && ` → ${i.newSize}`} · {i.color}</span>
                    <span className="shrink-0 tabular-nums text-muted-foreground">× {i.quantity}</span>
                  </li>
                ))}
              </ul>
              <p className="mt-3 text-sm text-muted-foreground">Lý do: {r.reason}</p>
              {r.adminNote && <p className="mt-1 text-sm text-muted-foreground">Ghi chú của cửa hàng: {r.adminNote}</p>}
            </CardContent>
            {(r.refundAmount != null || r.status === "PENDING") && (
              <CardFooter className="flex-wrap justify-between gap-4">
                {r.refundAmount != null ? (
                  <p className="tabular-nums">
                    {r.status === "APPROVED" ? "Số tiền hoàn" : "Hoàn dự kiến"} <strong>{formatPrice(r.refundAmount)}</strong>
                  </p>
                ) : <span />}
                {r.status === "PENDING" && (
                  <Button variant="destructive" size="sm" disabled={busyId === r.id} onClick={() => handleCancel(r)}>
                    {busyId === r.id ? "Đang hủy..." : "Hủy yêu cầu"}
                  </Button>
                )}
              </CardFooter>
            )}
          </Card>
        ))}
      </div>
      <div className="max-w-3xl"><Pagination data={data} onChange={setPage} /></div>
    </>
  );
}
