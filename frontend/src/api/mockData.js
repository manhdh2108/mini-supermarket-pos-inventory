// Dữ liệu giả lập đúng JSON mẫu Mục 7.3 khi bật VITE_USE_MOCK=true
export const MOCK_USERS = {
  thungan01: { id: 1, username: 'thungan01', fullName: 'Thu ngân 01', role: 'CASHIER' },
  kho01: { id: 3, username: 'kho01', fullName: 'Nhân viên kho 01', role: 'WAREHOUSE' },
  quanly01: { id: 4, username: 'quanly01', fullName: 'Quản lý 01', role: 'MANAGER' }
};

export const MOCK_PRODUCTS = [
  {
    productId: 1,
    sku: 'SP001',
    name: 'Sữa tươi tiệt trùng 180ml',
    category: 'Sữa & chế phẩm',
    baseUnit: 'hộp',
    taxRate: 8.0,
    isTaxInclusive: true,
    hasExpiry: true,
    isDiscrete: true,
    minStockThreshold: 20,
    expiryWarnDays: null,
    isActive: true,
    hasLayers: true,
    units: [
      { unitId: 1, unitName: 'hộp', barcode: '2000000000011', conversionFactor: 1, salePrice: 8000, isBase: true, isActive: true, hasSales: false },
      { unitId: 2, unitName: 'lốc 4', barcode: '2000000000028', conversionFactor: 4, salePrice: 30000, isBase: false, isActive: true, hasSales: true },
      { unitId: 3, unitName: 'thùng 48', barcode: '2000000000035', conversionFactor: 48, salePrice: 340000, isBase: false, isActive: true, hasSales: false }
    ]
  },
  {
    productId: 2,
    sku: 'SP002',
    name: 'Nước khoáng 500ml',
    category: 'Đồ uống',
    baseUnit: 'chai',
    taxRate: 10.0,
    isTaxInclusive: false,
    hasExpiry: false,
    isDiscrete: true,
    minStockThreshold: 12,
    expiryWarnDays: null,
    isActive: true,
    hasLayers: true,
    units: [
      { unitId: 4, unitName: 'chai', barcode: '2000000000042', conversionFactor: 1, salePrice: 5000, isBase: true, isActive: true, hasSales: false },
      { unitId: 5, unitName: 'thùng 24', barcode: '2000000000059', conversionFactor: 24, salePrice: 110000, isBase: false, isActive: true, hasSales: false }
    ]
  }
];

export const MOCK_LOOKUP = {
  productId: 1,
  sku: 'SP001',
  name: 'Sữa tươi tiệt trùng 180ml',
  baseUnit: 'hộp',
  hasExpiry: true,
  isDiscrete: true,
  taxRate: 8.0,
  isTaxInclusive: true,
  unit: { unitId: 2, unitName: 'lốc 4', barcode: '2000000000028', conversionFactor: 4, salePrice: 30000 },
  sellableBaseQty: 97,
  suggestedLots: [
    { importLayerId: 2, batchCode: 'L-HOMNAY', expiryDate: '2026-12-01', nearExpiry: true, baseQty: 4 }
  ],
  enoughStock: true
};

export const MOCK_QUOTE = {
  paymentMethod: 'CASH',
  items: [
    {
      lineNo: 1, productId: 1, sku: 'SP001', productName: 'Sữa tươi tiệt trùng 180ml',
      unitId: 2, unitName: 'lốc 4', quantity: 1, baseQuantity: 4,
      unitPrice: 30000, taxRate: 8.0, isTaxInclusive: true,
      lineNet: 27778, taxAmount: 2222, lineTotal: 30000, enoughStock: true,
      lots: [{ importLayerId: 2, batchCode: 'L-HOMNAY', expiryDate: '2026-12-01', baseQty: 4 }]
    }
  ],
  subtotal: 27778,
  discountAmount: 0,
  taxAmount: 2222,
  totalAmount: 30000
};

export const MOCK_ALERTS = {
  businessDate: '2026-12-01',
  lowStock: [{ productId: 3, sku: 'SP003', name: 'Bánh mì gói', sellableQty: 8, minStockThreshold: 10 }],
  nearExpiry: [{ productId: 1, sku: 'SP001', batchId: 2, batchCode: 'L-HOMNAY', expiryDate: '2026-12-01', daysToExpiry: 0, qty: 5, warnDays: 7 }],
  expired: [{ productId: 1, sku: 'SP001', batchId: 1, batchCode: 'L-HETHAN', expiryDate: '2026-11-30', daysToExpiry: -1, qty: 10 }],
  thresholdNotSet: [{ productId: 4, sku: 'SP004', name: 'Gạo tẻ' }]
};
