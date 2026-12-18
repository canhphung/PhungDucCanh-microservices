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

/** Đăng ký tài khoản khách (role CUSTOMER), xong đăng nhập luôn. */
export default function RegisterPage() {
  const [params] = useSearchParams();
  const next = safeNext(params.get("next"));
  const [form, setForm] = useState({ fullName: "", email: "", phone: "", password: "" });
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);
  const { register } = useAuth();
  const navigate = useNavigate();

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function handleSubmit(e) {
    e.preventDefault();
    setLoading(true);
    try {
      await register({ ...form, fullName: form.fullName.trim(), email: form.email.trim(), phone: form.phone.trim() });
      navigate(next ?? "/", { replace: true });
    } catch (err) {
      setError(getApiError(err));
      setLoading(false);
    }
  }

  const errors = error?.errors ?? {};
  return (
    <Card className="mx-auto w-full max-w-sm">
      <CardHeader>
        <CardTitle className="text-2xl font-semibold tracking-tight">Đăng ký</CardTitle>
        <CardDescription>Tạo tài khoản để đặt hàng và theo dõi đơn.</CardDescription>
      </CardHeader>
      <CardContent>
        <form className="grid gap-4" onSubmit={handleSubmit}>
          <Field label="Họ tên" error={errors.fullName}>
            <Input autoComplete="name" value={form.fullName} maxLength={100} onChange={set("fullName")} aria-invalid={!!errors.fullName} required />
          </Field>
          <Field label="Email" error={errors.email}>
            <Input type="email" autoComplete="email" value={form.email} maxLength={100} onChange={set("email")} aria-invalid={!!errors.email} required />
          </Field>
          <Field label="Số điện thoại (không bắt buộc)" error={errors.phone}>
            <Input type="tel" autoComplete="tel" value={form.phone} maxLength={10} pattern="0\d{9}" title="10 số, bắt đầu bằng 0" placeholder="0901234567" onChange={set("phone")} aria-invalid={!!errors.phone} />
          </Field>
          <Field label="Mật khẩu" error={errors.password}>
            <Input type="password" autoComplete="new-password" value={form.password} minLength={6} maxLength={72} onChange={set("password")} aria-invalid={!!errors.password} required />
          </Field>
          <ErrorAlert error={error && { message: error.message }} />
          <Button type="submit" disabled={loading}>{loading ? "Đang đăng ký..." : "Đăng ký"}</Button>
          <p className="text-sm text-muted-foreground">
            Đã có tài khoản?{" "}
            <Link to={`/login${next ? `?next=${encodeURIComponent(next)}` : ""}`} className="text-primary underline underline-offset-4">Đăng nhập</Link>
          </p>
        </form>
      </CardContent>
    </Card>
  );
}
