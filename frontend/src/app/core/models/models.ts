export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export type InvoiceTemplateType = 'PROFESSIONAL_BLUE' | 'AR_ENGINEERING_CLASSIC';

export interface User {
  id: number;
  username: string;
  fullName: string;
  email: string;
  active: boolean;
  businessId?: number | null;
  businessName?: string | null;
  roles: string[];
  createdAt?: string;
}

export interface Business {
  id: number;
  name: string;
  legalName?: string;
  gstin?: string;
  address: string;
  city: string;
  state: string;
  pincode?: string;
  email?: string;
  phone?: string;
  website?: string;
  logoData?: string;
  bankName?: string;
  bankBranch?: string;
  bankAccountNo?: string;
  bankIfsc?: string;
  termsAndConditions?: string;
  defaultGstRate: number;
  defaultPaymentTermsDays: number;
  defaultInvoiceTemplate: InvoiceTemplateType;
  invoicePrefix: string;
  nextInvoiceNumber: number;
  active: boolean;
  invoiceCount: number;
  userCount: number;
  createdAt?: string;
  updatedAt?: string;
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
  businessId: number;
  businessName: string;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerGstin?: string;
  customerState: string;
  gstType: GstType;
  invoiceTemplate: InvoiceTemplateType;
  invoiceDate: string;
  dueDate: string;
  status: InvoiceStatus;
  paymentStatus: string;
  taxableAmount: number;
  totalTax: number;
  grandTotal: number;
  paidAmount: number;
  balanceAmount: number;
  createdByName: string;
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
  businessId: number;
  businessName: string;
  invoiceNumber: string;
  challanNo?: string;
  invoiceTemplate: InvoiceTemplateType;
  customerId: number;
  customerName: string;
  customerEmail?: string;
  customerMobile: string;
  customerAddress: string;
  customerCity: string;
  customerState: string;
  customerPincode?: string;
  customerGstin?: string;
  sellerName: string;
  sellerLegalName?: string;
  sellerGstin?: string;
  sellerAddress?: string;
  sellerCity?: string;
  sellerState: string;
  sellerPincode?: string;
  sellerEmail?: string;
  sellerPhone?: string;
  sellerBankName?: string;
  sellerBankBranch?: string;
  sellerBankAccountNo?: string;
  sellerBankIfsc?: string;
  sellerTerms?: string;
  placeOfSupply: string;
  gstType: GstType;
  invoiceDate: string;
  dueDate: string;
  status: InvoiceStatus;
  paymentStatus: string;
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
  legalName?: string;
  address: string;
  city: string;
  state: string;
  pincode?: string;
  phone?: string;
  email?: string;
  website?: string;
  logoData?: string;
  gstin?: string;
  invoicePrefix: string;
  nextInvoiceNumber: number;
  defaultGstRate: number;
  defaultPaymentTermsDays: number;
  defaultInvoiceTemplate: InvoiceTemplateType;
  bankName?: string;
  bankBranch?: string;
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

export interface BusinessSummaryStat {
  businessId: number;
  businessName: string;
  gstin?: string;
  active: boolean;
  invoiceCount: number;
  totalSales: number;
  pendingAmount: number;
}

export interface DashboardData {
  scope: 'SYSTEM' | 'BUSINESS' | 'STAFF';
  businessName: string;
  totalBusinesses: number;
  activeBusinesses: number;
  totalInvoices: number;
  totalSales: number;
  monthlySalesTotal: number;
  totalPaymentsReceived: number;
  pendingPayments: number;
  totalCustomers: number;
  paidInvoices: number;
  unpaidInvoices: number;
  overdueInvoices: number;
  draftInvoices: number;
  monthlySales: MonthlySalesPoint[];
  recentInvoices: InvoiceSummary[];
  businessStats: BusinessSummaryStat[];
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
