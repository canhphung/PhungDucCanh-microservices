import { Route, Routes } from "react-router-dom";
import ClientLayout from "../layouts/ClientLayout";
import AdminLayout from "../layouts/AdminLayout";
import HomePage from "../pages/client/HomePage";
import ProductListPage from "../pages/client/ProductListPage";
import ProductDetailPage from "../pages/client/ProductDetailPage";
import CartPage from "../pages/client/CartPage";
import OrderSuccessPage from "../pages/client/OrderSuccessPage";
import MyOrdersPage from "../pages/client/MyOrdersPage";
import PaymentPage from "../pages/client/PaymentPage";
import ReturnRequestPage from "../pages/client/ReturnRequestPage";
import MyReturnsPage from "../pages/client/MyReturnsPage";
import PaymentAdminPage from "../pages/admin/PaymentAdminPage";
import DashboardPage from "../pages/admin/DashboardPage";
import CatalogPage from "../pages/admin/CatalogPage";
import ProductAdminPage from "../pages/admin/ProductAdminPage";
import ProductVariantsPage from "../pages/admin/ProductVariantsPage";
import OrderAdminPage from "../pages/admin/OrderAdminPage";
import StockPage from "../pages/admin/StockPage";
import VoucherPage from "../pages/admin/VoucherPage";
import ReturnAdminPage from "../pages/admin/ReturnAdminPage";
import CustomerAdminPage from "../pages/admin/CustomerAdminPage";
import SizeChartPage from "../pages/admin/SizeChartPage";
import { categoryService } from "../services/categoryService";
import { brandService } from "../services/brandService";

export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<ClientLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/products" element={<ProductListPage />} />
        <Route path="/products/:id" element={<ProductDetailPage />} />
        <Route path="/cart" element={<CartPage />} />
        <Route path="/order-success" element={<OrderSuccessPage />} />
        <Route path="/orders" element={<MyOrdersPage />} />
        <Route path="/payment/:orderId" element={<PaymentPage />} />
        <Route path="/orders/:orderId/return" element={<ReturnRequestPage />} />
        <Route path="/returns" element={<MyReturnsPage />} />
      </Route>

      <Route path="/admin" element={<AdminLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="categories" element={<CatalogPage key="categories" title="Loại giày" description="Nhóm giày theo công dụng. Không xóa được loại đang có mẫu giày." service={categoryService} />} />
        <Route path="brands" element={<CatalogPage key="brands" title="Thương hiệu" description="Không xóa được thương hiệu đang có mẫu giày." service={brandService} />} />
        <Route path="products" element={<ProductAdminPage />} />
        <Route path="products/:id" element={<ProductVariantsPage />} />
        <Route path="orders" element={<OrderAdminPage />} />
        <Route path="stocks" element={<StockPage />} />
        <Route path="vouchers" element={<VoucherPage />} />
        <Route path="payments" element={<PaymentAdminPage />} />
        <Route path="returns" element={<ReturnAdminPage />} />
        <Route path="customers" element={<CustomerAdminPage />} />
        <Route path="size-charts" element={<SizeChartPage />} />
      </Route>
    </Routes>
  );
}
