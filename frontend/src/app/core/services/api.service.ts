import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  BusinessSettings,
  Customer,
  DashboardData,
  InvoiceDetail,
  InvoiceItemRequest,
  InvoiceStatus,
  InvoiceSummary,
  InvoiceTaxPreview,
  PageResponse,
  Payment,
  PaymentMethod,
  PendingPaymentReport,
  Product,
  SalesReport,
  User
} from '../models/models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly base = environment.apiUrl;

  constructor(private http: HttpClient) {}

  // Dashboard
  getDashboard(): Observable<DashboardData> {
    return this.http.get<DashboardData>(`${this.base}/dashboard`);
  }

  // Customers
  getCustomers(params: { search?: string; state?: string; active?: boolean | null; page?: number; size?: number }): Observable<PageResponse<Customer>> {
    let p = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10));
    if (params.search) p = p.set('search', params.search);
    if (params.state) p = p.set('state', params.state);
    if (params.active !== null && params.active !== undefined) p = p.set('active', String(params.active));
    return this.http.get<PageResponse<Customer>>(`${this.base}/customers`, { params: p });
  }

  getActiveCustomers(): Observable<Customer[]> {
    return this.http.get<Customer[]>(`${this.base}/customers/active`);
  }

  createCustomer(payload: Partial<Customer>): Observable<Customer> {
    return this.http.post<Customer>(`${this.base}/customers`, payload);
  }

  updateCustomer(id: number, payload: Partial<Customer>): Observable<Customer> {
    return this.http.put<Customer>(`${this.base}/customers/${id}`, payload);
  }

  deleteCustomer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/customers/${id}`);
  }

  // Products
  getProducts(params: { search?: string; gstRate?: number | null; active?: boolean | null; page?: number; size?: number }): Observable<PageResponse<Product>> {
    let p = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10));
    if (params.search) p = p.set('search', params.search);
    if (params.gstRate !== null && params.gstRate !== undefined) p = p.set('gstRate', String(params.gstRate));
    if (params.active !== null && params.active !== undefined) p = p.set('active', String(params.active));
    return this.http.get<PageResponse<Product>>(`${this.base}/products`, { params: p });
  }

  getActiveProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.base}/products/active`);
  }

  createProduct(payload: Partial<Product>): Observable<Product> {
    return this.http.post<Product>(`${this.base}/products`, payload);
  }

  updateProduct(id: number, payload: Partial<Product>): Observable<Product> {
    return this.http.put<Product>(`${this.base}/products/${id}`, payload);
  }

  toggleProductStatus(id: number, active: boolean): Observable<void> {
    return this.http.patch<void>(`${this.base}/products/${id}/status`, null, {
      params: new HttpParams().set('active', String(active))
    });
  }

  deleteProduct(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/products/${id}`);
  }

  // Invoices
  getInvoices(params: {
    search?: string;
    status?: InvoiceStatus | '';
    customerId?: number | null;
    fromDate?: string;
    toDate?: string;
    page?: number;
    size?: number;
  }): Observable<PageResponse<InvoiceSummary>> {
    let p = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10));
    if (params.search) p = p.set('search', params.search);
    if (params.status) p = p.set('status', params.status);
    if (params.customerId) p = p.set('customerId', String(params.customerId));
    if (params.fromDate) p = p.set('fromDate', params.fromDate);
    if (params.toDate) p = p.set('toDate', params.toDate);
    return this.http.get<PageResponse<InvoiceSummary>>(`${this.base}/invoices`, { params: p });
  }

  getInvoice(id: number): Observable<InvoiceDetail> {
    return this.http.get<InvoiceDetail>(`${this.base}/invoices/${id}`);
  }

  previewInvoiceTax(customerId: number, items: InvoiceItemRequest[]): Observable<InvoiceTaxPreview> {
    return this.http.post<InvoiceTaxPreview>(`${this.base}/invoices/preview-tax`, { customerId, items });
  }

  createInvoice(payload: {
    customerId: number;
    invoiceDate: string;
    dueDate: string;
    saveAsDraft: boolean;
    notes?: string;
    items: InvoiceItemRequest[];
  }): Observable<InvoiceDetail> {
    return this.http.post<InvoiceDetail>(`${this.base}/invoices`, payload);
  }

  updateInvoice(id: number, payload: {
    customerId: number;
    invoiceDate: string;
    dueDate: string;
    saveAsDraft: boolean;
    notes?: string;
    items: InvoiceItemRequest[];
  }): Observable<InvoiceDetail> {
    return this.http.put<InvoiceDetail>(`${this.base}/invoices/${id}`, payload);
  }

  finalizeInvoice(id: number): Observable<InvoiceDetail> {
    return this.http.post<InvoiceDetail>(`${this.base}/invoices/${id}/finalize`, {});
  }

  cancelInvoice(id: number): Observable<InvoiceDetail> {
    return this.http.post<InvoiceDetail>(`${this.base}/invoices/${id}/cancel`, {});
  }

  deleteDraftInvoice(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/invoices/${id}`);
  }

  downloadInvoicePdf(id: number, inline = false): Observable<Blob> {
    return this.http.get(`${this.base}/invoices/${id}/pdf`, {
      params: new HttpParams().set('inline', String(inline)),
      responseType: 'blob'
    });
  }

  // Payments
  getPayments(params: { search?: string; invoiceId?: number | null; fromDate?: string; toDate?: string; page?: number; size?: number }): Observable<PageResponse<Payment>> {
    let p = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10));
    if (params.search) p = p.set('search', params.search);
    if (params.invoiceId) p = p.set('invoiceId', String(params.invoiceId));
    if (params.fromDate) p = p.set('fromDate', params.fromDate);
    if (params.toDate) p = p.set('toDate', params.toDate);
    return this.http.get<PageResponse<Payment>>(`${this.base}/payments`, { params: p });
  }

  recordPayment(payload: {
    invoiceId: number;
    paymentDate: string;
    amount: number;
    paymentMethod: PaymentMethod;
    transactionReference?: string;
    notes?: string;
  }): Observable<Payment> {
    return this.http.post<Payment>(`${this.base}/payments`, payload);
  }

  deletePayment(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/payments/${id}`);
  }

  // Reports
  getSalesReport(groupBy: string, fromDate?: string, toDate?: string): Observable<SalesReport> {
    let p = new HttpParams().set('groupBy', groupBy);
    if (fromDate) p = p.set('fromDate', fromDate);
    if (toDate) p = p.set('toDate', toDate);
    return this.http.get<SalesReport>(`${this.base}/reports/sales`, { params: p });
  }

  getPendingPaymentReport(): Observable<PendingPaymentReport> {
    return this.http.get<PendingPaymentReport>(`${this.base}/reports/pending-payments`);
  }

  // Users (Admin)
  getUsers(search?: string, page = 0, size = 10): Observable<PageResponse<User>> {
    let p = new HttpParams().set('page', String(page)).set('size', String(size));
    if (search) p = p.set('search', search);
    return this.http.get<PageResponse<User>>(`${this.base}/users`, { params: p });
  }

  createUser(payload: {
    username: string;
    fullName: string;
    email: string;
    password: string;
    roles: string[];
    active: boolean;
  }): Observable<User> {
    return this.http.post<User>(`${this.base}/users`, payload);
  }

  updateUser(id: number, payload: {
    fullName: string;
    email: string;
    newPassword?: string;
    roles: string[];
    active: boolean;
  }): Observable<User> {
    return this.http.put<User>(`${this.base}/users/${id}`, payload);
  }

  deleteUser(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/users/${id}`);
  }

  // Settings
  getSettings(): Observable<BusinessSettings> {
    return this.http.get<BusinessSettings>(`${this.base}/settings`);
  }

  updateSettings(payload: Partial<BusinessSettings>): Observable<BusinessSettings> {
    return this.http.put<BusinessSettings>(`${this.base}/settings`, payload);
  }
}
