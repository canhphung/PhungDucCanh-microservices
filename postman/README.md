# Postman – LTW3 ShoeShop

File: `LTW3-ShoeShop.postman_collection.json` (Postman Collection v2.1), có 200 request cho 7 service.

## Import

1. Mở Postman, chọn **Import**, kéo file `LTW3-ShoeShop.postman_collection.json` vào.
2. Bật `discovery-server`, `config-server`, `api-gateway` và đủ 7 service (`dev.bat`), cùng MariaDB, PostgreSQL và RabbitMQ.

## Chạy bằng Collection Runner

1. Chuột phải vào collection, chọn **Run collection**.
2. **Bỏ chọn** folder `Thao tác chạy tay (bỏ khi chạy Runner)` (chuyển tồn kho từ Product, chỉ chạy một lần khi nâng cấp dữ liệu).
3. Giữ nguyên thứ tự và bấm **Run**. Mỗi request kiểm tra status code. Danh sách có phân trang được kiểm tra thêm `content`/`totalElements`,
   request lỗi kiểm tra `message` và đảm bảo body không lộ `Exception`/`SQL`/`jdbc`/stack trace.

Thứ tự folder: Product → Customer → Inventory → Promotion → Order → Payment → Return → Đánh giá & dọn dẹp.
Các request phía sau dùng id do request phía trước lưu lại, nên phải chạy từ trên xuống. Muốn gửi lẻ một request thì chạy các request tạo dữ liệu trước nó.

Mỗi lần chạy, collection tự tạo dữ liệu test riêng (tên, email `test<timestamp>@shopgiay.test`, SKU, mã giảm giá có timestamp)
và không xóa hay hủy dữ liệu seed. Danh mục, thương hiệu, mẫu giày, ảnh, bảng size, mã giảm giá và địa chỉ tạm được xóa ngay sau khi tạo.
Khách hàng, đơn hàng và mẫu giày test vẫn còn lại vì service không có API xóa chúng, hoặc chúng đã có đơn và tồn kho. Mẫu giày test được ẩn (`active=false`) ở bước cuối.

## Biến (tab Variables của collection)

| Biến | Mặc định |
|---|---|
| `productUrl` | http://localhost:8080 |
| `orderUrl` | http://localhost:8080 |
| `customerUrl` | http://localhost:8080 |
| `inventoryUrl` | http://localhost:8080 |
| `paymentUrl` | http://localhost:8080 |
| `promotionUrl` | http://localhost:8080 |
| `returnUrl` | http://localhost:8080 |

Các biến còn lại (`productId`, `variantId`, `customerId`, `o2Id`, `r1Id`, `refundId`...) để trống và được script test gán bằng
`pm.collectionVariables.set(...)` trong lúc chạy. Mọi request đi qua API Gateway (8080). Muốn gọi thẳng một service thì sửa biến `...Url` tương ứng, vd `productUrl` = http://localhost:8081.
Mật khẩu trong collection là mật khẩu test, không phải tài khoản thật.
