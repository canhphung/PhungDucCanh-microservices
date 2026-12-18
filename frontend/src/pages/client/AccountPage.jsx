import { useEffect, useState } from "react";
import { Plus } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { customerService } from "../../services/customerService";
import { useAuth } from "../../context/AuthContext";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import Saved from "../../components/admin/Saved";

const GENDER = { MALE: "Nam", FEMALE: "Nữ", OTHER: "Khác" };
const EMPTY_ADDRESS = { receiverName: "", receiverPhone: "", addressLine: "", ward: "", district: "", province: "", isDefault: false };

// Lỗi theo ô đã hiện dưới từng ô, khối lỗi chung chỉ hiện thông báo
const summary = (error) => error && { message: error.message };

/** Hồ sơ: thông tin cá nhân + size chân. Email không đổi được. */
function Profile({ customerId }) {
  const { update } = useAuth();
  const [email, setEmail] = useState("");
  const [form, setForm] = useState(null);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    customerService.getById(customerId)
      .then((c) => {
        setEmail(c.email);
        setForm({
          fullName: c.fullName ?? "", phone: c.phone ?? "", gender: c.gender ?? "", dateOfBirth: c.dateOfBirth ?? "",
          preferredSize: c.preferredSize ?? "", footLengthCm: c.footLengthCm ?? "",
        });
      })
      .catch((e) => setError(getApiError(e)));
  }, [customerId]);

  const set = (key) => (e) => { setForm({ ...form, [key]: e.target.value }); setSaved(false); };

  async function handleSubmit(e) {
    e.preventDefault();
    setSaving(true);
    try {
      // Ô trống gửi null (backend coi là không nhập)
      const blank = (v) => (String(v).trim() === "" ? null : String(v).trim());
      const c = await customerService.update(customerId, {
        fullName: form.fullName.trim(), phone: blank(form.phone), gender: blank(form.gender), dateOfBirth: blank(form.dateOfBirth),
        preferredSize: blank(form.preferredSize), footLengthCm: blank(form.footLengthCm),
      });
      update(c);
      setError(null);
      setSaved(true);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  const errors = error?.errors ?? {};
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg font-semibold">Thông tin cá nhân</CardTitle>
        <CardDescription>{email}</CardDescription>
      </CardHeader>
      <CardContent>
        {!form ? (
          error ? <ErrorAlert error={error} /> : <p className="text-muted-foreground">Đang tải...</p>
        ) : (
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <Field label="Họ tên" error={errors.fullName}>
              <Input value={form.fullName} maxLength={100} onChange={set("fullName")} aria-invalid={!!errors.fullName} required />
            </Field>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Số điện thoại" error={errors.phone}>
                <Input type="tel" value={form.phone} maxLength={10} pattern="0\d{9}" title="10 số, bắt đầu bằng 0" onChange={set("phone")} aria-invalid={!!errors.phone} />
              </Field>
              <Field label="Giới tính" error={errors.gender}>
                <NativeSelect className="w-full" value={form.gender} onChange={set("gender")}>
                  <NativeSelectOption value="">Không chọn</NativeSelectOption>
                  {Object.entries(GENDER).map(([k, label]) => <NativeSelectOption key={k} value={k}>{label}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
              <Field label="Ngày sinh" error={errors.dateOfBirth}>
                <Input type="date" value={form.dateOfBirth} onChange={set("dateOfBirth")} aria-invalid={!!errors.dateOfBirth} />
              </Field>
              <Field label="Size hay mang" error={errors.preferredSize}>
                <Input value={form.preferredSize} maxLength={10} pattern="\d{2}(\.5)?" title="Dạng 42 hoặc 42.5" placeholder="VD: 42 hoặc 42.5" onChange={set("preferredSize")} aria-invalid={!!errors.preferredSize} />
              </Field>
              <Field label="Chiều dài chân (cm)" error={errors.footLengthCm}>
                <Input type="number" step="0.1" min="10" max="35" value={form.footLengthCm} onChange={set("footLengthCm")} aria-invalid={!!errors.footLengthCm} />
              </Field>
            </div>
            <ErrorAlert error={summary(error)} />
            {saved && <Saved text="Đã lưu thông tin" />}
            <Button type="submit" className="justify-self-start" disabled={saving}>{saving ? "Đang lưu..." : "Lưu thông tin"}</Button>
          </form>
        )}
      </CardContent>
    </Card>
  );
}

/** Form thêm/sửa 1 địa chỉ. */
function AddressForm({ customerId, address, onDone, onCancel }) {
  const [form, setForm] = useState(address ?? EMPTY_ADDRESS);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function handleSubmit(e) {
    e.preventDefault();
    setSaving(true);
    try {
      // Chỉ gửi các field của AddressRequest
      const data = Object.fromEntries(Object.keys(EMPTY_ADDRESS).map((k) => [k, k === "isDefault" ? !!form.isDefault : form[k].trim()]));
      if (address) await customerService.updateAddress(customerId, address.id, data);
      else await customerService.addAddress(customerId, data);
      onDone(address ? "Đã lưu địa chỉ" : "Đã thêm địa chỉ");
    } catch (err) {
      setError(getApiError(err));
      setSaving(false);
    }
  }

  const errors = error?.errors ?? {};
  const text = (key, label, props) => (
    <Field label={label} error={errors[key]}>
      <Input value={form[key]} onChange={set(key)} aria-invalid={!!errors[key]} required {...props} />
    </Field>
  );
  return (
    <form className="grid gap-4 rounded-lg border p-4" onSubmit={handleSubmit}>
      <div className="grid gap-4 sm:grid-cols-2">
        {text("receiverName", "Tên người nhận", { maxLength: 100 })}
        {text("receiverPhone", "Số điện thoại", { type: "tel", maxLength: 10, pattern: "0\\d{9}", title: "10 số, bắt đầu bằng 0" })}
      </div>
      {text("addressLine", "Số nhà, đường", { maxLength: 150 })}
      <div className="grid gap-4 sm:grid-cols-3">
        {text("ward", "Phường/xã", { maxLength: 100 })}
        {text("district", "Quận/huyện", { maxLength: 100 })}
        {text("province", "Tỉnh/thành", { maxLength: 100 })}
      </div>
      {!address?.isDefault && (
        <Label className="font-normal">
          <Checkbox checked={!!form.isDefault} onCheckedChange={(v) => setForm({ ...form, isDefault: v === true })} />
          Đặt làm địa chỉ mặc định
        </Label>
      )}
      <ErrorAlert error={summary(error)} />
      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>{saving ? "Đang lưu..." : address ? "Lưu địa chỉ" : "Thêm địa chỉ"}</Button>
        <Button type="button" variant="outline" onClick={onCancel}>Hủy</Button>
      </div>
    </form>
  );
}

/** Sổ địa chỉ: mặc định đứng đầu, dùng khi đặt hàng. */
function AddressBook({ customerId }) {
  const [list, setList] = useState(null);
  const [editing, setEditing] = useState(null); // null | "new" | id địa chỉ đang sửa
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [message, setMessage] = useState("");

  const load = () => customerService.getAddresses(customerId)
    .then(setList)
    .catch((e) => { setList((l) => l ?? []); setError(getApiError(e)); });

  useEffect(() => {
    customerService.getAddresses(customerId)
      .then(setList)
      .catch((e) => { setList([]); setError(getApiError(e)); });
  }, [customerId]);

  function done(text) {
    setEditing(null);
    setError(null);
    setMessage(text);
    load();
  }

  async function run(id, action, text) {
    setBusyId(id);
    setMessage("");
    try {
      await action();
      done(text);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setBusyId(null);
    }
  }

  const handleDelete = (a) => confirm(`Xóa địa chỉ của ${a.receiverName}?`)
    && run(a.id, () => customerService.removeAddress(customerId, a.id), "Đã xóa địa chỉ");

  return (
    <Card id="addresses">
      <CardHeader>
        <CardTitle className="text-lg font-semibold">Sổ địa chỉ</CardTitle>
        <CardDescription>Địa chỉ mặc định được chọn sẵn khi đặt hàng.</CardDescription>
        {editing !== "new" && (
          <CardAction>
            <Button variant="outline" size="sm" onClick={() => { setEditing("new"); setMessage(""); }}><Plus />Thêm địa chỉ</Button>
          </CardAction>
        )}
      </CardHeader>
      <CardContent className="grid gap-4">
        <ErrorAlert error={error} />
        {message && <Saved text={message} />}
        {editing === "new" && <AddressForm customerId={customerId} onDone={done} onCancel={() => setEditing(null)} />}
        {!list && <p className="text-muted-foreground">Đang tải...</p>}
        {list?.length === 0 && editing !== "new" && <p className="text-muted-foreground">Bạn chưa có địa chỉ giao hàng.</p>}
        <ul className="grid gap-3">
          {list?.map((a) => (
            <li key={a.id}>
              {editing === a.id ? (
                <AddressForm customerId={customerId} address={a} onDone={done} onCancel={() => setEditing(null)} />
              ) : (
                <div className="flex flex-wrap items-start justify-between gap-3 rounded-lg border p-4">
                  <div className="grid gap-1">
                    <p className="flex flex-wrap items-center gap-2 font-medium">
                      {a.receiverName} · <span className="tabular-nums">{a.receiverPhone}</span>
                      {a.isDefault && <Badge variant="secondary">Mặc định</Badge>}
                    </p>
                    <p className="text-muted-foreground">{a.fullAddress}</p>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {!a.isDefault && (
                      <Button variant="outline" size="sm" disabled={busyId === a.id}
                        onClick={() => run(a.id, () => customerService.setDefaultAddress(customerId, a.id), "Đã đổi địa chỉ mặc định")}>
                        Đặt mặc định
                      </Button>
                    )}
                    <Button variant="outline" size="sm" onClick={() => { setEditing(a.id); setMessage(""); }}>Sửa</Button>
                    <Button variant="ghost" size="sm" className="text-destructive" disabled={busyId === a.id} onClick={() => handleDelete(a)}>Xóa</Button>
                  </div>
                </div>
              )}
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

export default function AccountPage() {
  const customerId = useAuth().user.id;
  return (
    <>
      <h1 className="mb-6 text-3xl font-semibold tracking-tight">Tài khoản</h1>
      <div className="grid items-start gap-6 lg:grid-cols-2">
        <Profile customerId={customerId} />
        <AddressBook customerId={customerId} />
      </div>
    </>
  );
}
