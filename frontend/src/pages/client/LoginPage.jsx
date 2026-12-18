import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { useAuth } from "../../context/AuthContext";
import { safeNext } from "../../services/authService";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";

export default function LoginPage() {
  const [params] = useSearchParams();
  const next = safeNext(params.get("next"));
  const [form, setForm] = useState({ email: "", password: "" });
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function handleSubmit(e) {
    e.preventDefault();
    setLoading(true);
    try {
      const user = await login(form.email.trim(), form.password);
      navigate(next ?? (user.role === "ADMIN" ? "/admin" : "/"), { replace: true });
    } catch (err) {
      setError(getApiError(err));
      setLoading(false);
    }
  }

  const errors = error?.errors ?? {};
  return (
    <Card className="mx-auto w-full max-w-sm">
      <CardHeader>
        <CardTitle className="text-2xl font-semibold tracking-tight">Đăng nhập</CardTitle>
        <CardDescription>Đăng nhập để đặt hàng và xem đơn của bạn.</CardDescription>
      </CardHeader>
      <CardContent>
        <form className="grid gap-4" onSubmit={handleSubmit}>
          <Field label="Email" error={errors.email}>
            <Input type="email" autoComplete="email" value={form.email} maxLength={100} onChange={set("email")} aria-invalid={!!errors.email} required />
          </Field>
          <Field label="Mật khẩu" error={errors.password}>
            <Input type="password" autoComplete="current-password" value={form.password} maxLength={72} onChange={set("password")} aria-invalid={!!errors.password} required />
          </Field>
          {/* Lỗi theo từng ô đã hiện dưới ô, ở đây chỉ hiện thông báo chung */}
          <ErrorAlert error={error && { message: error.message }} />
          <Button type="submit" disabled={loading}>{loading ? "Đang đăng nhập..." : "Đăng nhập"}</Button>
          <p className="text-sm text-muted-foreground">
            Chưa có tài khoản?{" "}
            <Link to={`/register${next ? `?next=${encodeURIComponent(next)}` : ""}`} className="text-primary underline underline-offset-4">Đăng ký</Link>
          </p>
        </form>
      </CardContent>
    </Card>
  );
}
