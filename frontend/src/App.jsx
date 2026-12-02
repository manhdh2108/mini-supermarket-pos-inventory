import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, getDefaultRouteByRole, useAuth } from './auth/AuthContext';
import RequireRole from './auth/RequireRole';
import AppLayout from './components/AppLayout';
import LoginPage from './pages/LoginPage';
import OrderReceiptPage from './pages/OrderReceiptPage';
import PlaceholderPage from './pages/PlaceholderPage';
import PosPage from './pages/PosPage';
import ProductFormPage from './pages/ProductFormPage';
import ProductListPage from './pages/ProductListPage';
import RevenueReportPage from './pages/RevenueReportPage';
import StockMovementReportPage from './pages/StockMovementReportPage';

function RootRedirect() {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={getDefaultRouteByRole(user.role)} replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<RootRedirect />} />

          <Route
            element={
              <RequireRole roles={['CASHIER', 'WAREHOUSE', 'MANAGER']}>
                <AppLayout />
              </RequireRole>
            }
          >
            <Route
              path="/pos"
              element={
                <RequireRole roles={['CASHIER']}>
                  <PosPage />
                </RequireRole>
              }
            />
            <Route
              path="/pos/orders/:id"
              element={
                <RequireRole roles={['CASHIER', 'MANAGER']}>
                  <OrderReceiptPage />
                </RequireRole>
              }
            />
            <Route path="/products" element={<ProductListPage />} />
            <Route
              path="/products/new"
              element={
                <RequireRole roles={['MANAGER']}>
                  <ProductFormPage />
                </RequireRole>
              }
            />
            <Route
              path="/products/:id/edit"
              element={
                <RequireRole roles={['MANAGER']}>
                  <ProductFormPage />
                </RequireRole>
              }
            />
            <Route
              path="/inventory/receipts/new"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <PlaceholderPage title="Nhập kho theo lô (T-18)" />
                </RequireRole>
              }
            />
            <Route
              path="/inventory/stock"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <PlaceholderPage title="Tồn kho & Điều chỉnh tồn (T-18)" />
                </RequireRole>
              }
            />
            <Route
              path="/inventory/alerts"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <PlaceholderPage title="Cảnh báo kho (T-18)" />
                </RequireRole>
              }
            />
            <Route
              path="/reports/stock-movement"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <StockMovementReportPage />
                </RequireRole>
              }
            />
            <Route
              path="/reports/revenue"
              element={
                <RequireRole roles={['MANAGER']}>
                  <RevenueReportPage />
                </RequireRole>
              }
            />
          </Route>

          <Route path="*" element={<RootRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
