export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface User {
  id: number;
  username: string;
  fullName: string;
  email: string;
  active: boolean;
  roles: string[];
  createdAt?: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: User;
}

export interface Customer {
  id: number;
  name: string;
  email?: string;
  mobile: string;
  address: string;
  city: string;
  state: string;
  pincode?: string;
  gstin?: string;
  active: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface Product {
  id: number;
  name: string;
  productCode: string;
  hsnSacCode?: string;
  description?: string;
  unitPrice: number;
  gstRate: number;
  unit: string;
  active: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export type GstType = 'INTRA_STATE' | 'INTER_STATE';
export type InvoiceStatus = 'DRAFT' | 'UNPAID' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'CANCELLED';
export type PaymentMethod = 'CASH' | 'UPI' | 'BANK_TRANSFER' | 'CHEQUE' | 'CARD' | 'OTHER';

export interface InvoiceItemRequest {
  productId?: number | null;
  productName: string;
  productCode?: string;
  hsnSacCode?: string;
  quantity: number;
  unitPrice: number;
  discountPercent: number;
  gstRate: number;
}

export interface InvoiceItemResponse {
  id?: number;
  productId?: number;
  productName: string;
  productCode?: string;
  hsnSacCode?: string;
  quantity: number;
  unitPrice: number;
  discountPercent: number;
  discountAmount: number;
  taxableAmount: number;
  gstRate: number;
  cgstRate: number;
  cgstAmount: number;
  sgstRate: number;
  sgstAmount: number;
  igstRate: number;
  igstAmount: number;
  lineTotal: number;
}

export interface InvoiceSummary {
  id: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerState: string;
  gstType: GstType;
  invoiceDate: string;
  dueDate: string;
  status: InvoiceStatus;
  taxableAmount: number;
  totalTax: number;
  grandTotal: number;
  paidAmount: number;
  balanceAmount: number;
  createdAt: string;
}

export interface Payment {
  id: number;
  invoiceId: number;
  invoiceNumber: string;
  customerName: string;
  paymentDate: string;
  amount: number;
  paymentMethod: PaymentMethod;
  transactionReference?: string;
  notes?: string;
  recordedByName: string;
  createdAt: string;
}

export interface InvoiceDetail {
  id: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerEmail?: string;
  customerMobile: string;
  customerAddress: string;
  customerCity: string;
  customerState: string;
  customerPincode?: string;
  customerGstin?: string;
  sellerState: string;
  placeOfSupply: string;
  gstType: GstType;
  invoiceDate: string;
  dueDate: string;
  status: InvoiceStatus;
  subtotal: number;
  totalDiscount: number;
  taxableAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  totalTax: number;
  grandTotal: number;
  paidAmount: number;
  balanceAmount: number;
  notes?: string;
  createdByName: string;
  items: InvoiceItemResponse[];
  payments: Payment[];
  createdAt: string;
  updatedAt: string;
}

export interface InvoiceTaxPreview {
  sellerState: string;
  placeOfSupply: string;
  gstType: GstType;
  subtotal: number;
  totalDiscount: number;
  taxableAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  totalTax: number;
  grandTotal: number;
  items: InvoiceItemResponse[];
}

export interface BusinessSettings {
  id: number;
  companyName: string;
  address: string;
  city: string;
  state: string;
  pincode?: string;
  phone?: string;
  email?: string;
  website?: string;
  gstin?: string;
  invoicePrefix: string;
  nextInvoiceNumber: number;
  defaultPaymentTermsDays: number;
  bankName?: string;
  bankAccountNo?: string;
  bankIfsc?: string;
  termsAndConditions?: string;
  updatedAt?: string;
}

export interface MonthlySalesPoint {
  month: string;
  invoiceCount: number;
  totalSales: number;
  totalTax: number;
}

export interface DashboardData {
  totalInvoices: number;
  totalSales: number;
  totalPaymentsReceived: number;
  pendingPayments: number;
  totalCustomers: number;
  paidInvoices: number;
  unpaidInvoices: number;
  overdueInvoices: number;
  draftInvoices: number;
  monthlySales: MonthlySalesPoint[];
  recentInvoices: InvoiceSummary[];
}

export interface SalesReportRow {
  period: string;
  invoiceCount: number;
  taxableAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  igstAmount: number;
  totalTax: number;
  grandTotal: number;
  paidAmount: number;
}

export interface SalesReport {
  groupBy: string;
  fromDate?: string;
  toDate?: string;
  totalInvoices: number;
  totalTaxableAmount: number;
  totalCgst: number;
  totalSgst: number;
  totalIgst: number;
  totalTax: number;
  grandTotalSales: number;
  totalCollected: number;
  rows: SalesReportRow[];
}

export interface PendingPaymentRow {
  invoiceId: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerMobile: string;
  invoiceDate: string;
  dueDate: string;
  status: InvoiceStatus;
  overdue: boolean;
  daysOverdue: number;
  grandTotal: number;
  paidAmount: number;
  balanceAmount: number;
}

export interface PendingPaymentReport {
  totalPendingInvoices: number;
  overdueCount: number;
  totalInvoiceAmount: number;
  totalPaidAmount: number;
  totalOutstandingAmount: number;
  items: PendingPaymentRow[];
}
