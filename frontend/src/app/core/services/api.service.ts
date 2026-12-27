import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Business,
  BusinessSettings,
  Customer,
  DashboardData,
  InvoiceDetail,
  InvoiceItemRequest,
  InvoiceStatus,
  InvoiceSummary,
  InvoiceTaxPreview,
  InvoiceTemplateType,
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
  getDashboard(businessId?: number | null): Observable<DashboardData> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.get<DashboardData>(`${this.base}/dashboard`, { params: p });
  }

  // Businesses (SUPER_ADMIN only)
  getBusinesses(params: { search?: string; active?: boolean | null; page?: number; size?: number }): Observable<PageResponse<Business>> {
    let p = new HttpParams().set('page', String(params.page ?? 0)).set('size', String(params.size ?? 10));
    if (params.search) p = p.set('search', params.search);
    if (params.active !== null && params.active !== undefined) p = p.set('active', String(params.active));
    return this.http.get<PageResponse<Business>>(`${this.base}/businesses`, { params: p });
  }

  getAllBusinesses(): Observable<Business[]> {
    return this.http.get<Business[]>(`${this.base}/businesses/all`);
  }

  createBusiness(payload: any): Observable<Business> {
    return this.http.post<Business>(`${this.base}/businesses`, payload);
  }

  updateBusiness(id: number, payload: any): Observable<Business> {
    return this.http.put<Business>(`${this.base}/businesses/${id}`, payload);
  }

  toggleBusinessStatus(id: number, active: boolean): Observable<Business> {
    return this.http.patch<Business>(`${this.base}/businesses/${id}/status`, null, {
      params: new HttpParams().set('active', String(active))
    });
  }

  // Customers
  getCustomers(params: { businessId?: number | null; search?: string; state?: string; active?: boolean | null; page?: number; size?: number }): Observable<PageResponse<Customer>> {
    let p = new HttpParams().set('page', String(params.page ?? 0)).set('size', String(params.size ?? 10));
    if (params.businessId) p = p.set('businessId', String(params.businessId));
    if (params.search) p = p.set('search', params.search);
    if (params.state) p = p.set('state', params.state);
    if (params.active !== null && params.active !== undefined) p = p.set('active', String(params.active));
    return this.http.get<PageResponse<Customer>>(`${this.base}/customers`, { params: p });
  }

  getActiveCustomers(businessId?: number | null): Observable<Customer[]> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.get<Customer[]>(`${this.base}/customers/active`, { params: p });
  }

  createCustomer(payload: Partial<Customer>, businessId?: number | null): Observable<Customer> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.post<Customer>(`${this.base}/customers`, payload, { params: p });
  }

  updateCustomer(id: number, payload: Partial<Customer>, businessId?: number | null): Observable<Customer> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.put<Customer>(`${this.base}/customers/${id}`, payload, { params: p });
  }

  deleteCustomer(id: number, businessId?: number | null): Observable<void> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.delete<void>(`${this.base}/customers/${id}`, { params: p });
  }

  // Products
  getProducts(params: { businessId?: number | null; search?: string; gstRate?: number | null; active?: boolean | null; page?: number; size?: number }): Observable<PageResponse<Product>> {
    let p = new HttpParams().set('page', String(params.page ?? 0)).set('size', String(params.size ?? 10));
    if (params.businessId) p = p.set('businessId', String(params.businessId));
    if (params.search) p = p.set('search', params.search);
    if (params.gstRate !== null && params.gstRate !== undefined) p = p.set('gstRate', String(params.gstRate));
    if (params.active !== null && params.active !== undefined) p = p.set('active', String(params.active));
    return this.http.get<PageResponse<Product>>(`${this.base}/products`, { params: p });
  }

  getActiveProducts(businessId?: number | null): Observable<Product[]> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.get<Product[]>(`${this.base}/products/active`, { params: p });
  }

  createProduct(payload: Partial<Product>, businessId?: number | null): Observable<Product> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.post<Product>(`${this.base}/products`, payload, { params: p });
  }

  updateProduct(id: number, payload: Partial<Product>, businessId?: number | null): Observable<Product> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.put<Product>(`${this.base}/products/${id}`, payload, { params: p });
  }

  toggleProductStatus(id: number, active: boolean, businessId?: number | null): Observable<void> {
    let p = new HttpParams().set('active', String(active));
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.patch<void>(`${this.base}/products/${id}/status`, null, { params: p });
  }

  deleteProduct(id: number, businessId?: number | null): Observable<void> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.delete<void>(`${this.base}/products/${id}`, { params: p });
  }

  // Invoices & Invoice History
  getInvoices(params: {
    businessId?: number | null;
    search?: string;
    status?: InvoiceStatus | '';
    paymentStatus?: string;
    customerId?: number | null;
    fromDate?: string;
    toDate?: string;
    page?: number;
    size?: number;
    sortBy?: string;
    sortDir?: string;
  }): Observable<PageResponse<InvoiceSummary>> {
    let p = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? 10))
      .set('sortBy', params.sortBy || 'invoiceDate')
      .set('sortDir', params.sortDir || 'desc');
    if (params.businessId) p = p.set('businessId', String(params.businessId));
    if (params.search) p = p.set('search', params.search);
    if (params.status) p = p.set('status', params.status);
    if (params.paymentStatus) p = p.set('paymentStatus', params.paymentStatus);
    if (params.customerId) p = p.set('customerId', String(params.customerId));
    if (params.fromDate) p = p.set('fromDate', params.fromDate);
    if (params.toDate) p = p.set('toDate', params.toDate);
    return this.http.get<PageResponse<InvoiceSummary>>(`${this.base}/invoices`, { params: p });
  }

  getInvoice(id: number): Observable<InvoiceDetail> {
    return this.http.get<InvoiceDetail>(`${this.base}/invoices/${id}`);
  }

  previewInvoiceTax(customerId: number, items: InvoiceItemRequest[], businessId?: number | null): Observable<InvoiceTaxPreview> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.post<InvoiceTaxPreview>(`${this.base}/invoices/preview-tax`, { customerId, items }, { params: p });
  }

  createInvoice(payload: {
    businessId?: number | null;
    customerId: number;
    invoiceDate: string;
    dueDate: string;
    saveAsDraft: boolean;
    challanNo?: string;
    invoiceTemplate?: InvoiceTemplateType;
    notes?: string;
    items: InvoiceItemRequest[];
  }): Observable<InvoiceDetail> {
    return this.http.post<InvoiceDetail>(`${this.base}/invoices`, payload);
  }

  updateInvoice(id: number, payload: {
    businessId?: number | null;
    customerId: number;
    invoiceDate: string;
    dueDate: string;
    saveAsDraft: boolean;
    challanNo?: string;
    invoiceTemplate?: InvoiceTemplateType;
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
  getPayments(params: { businessId?: number | null; search?: string; invoiceId?: number | null; fromDate?: string; toDate?: string; page?: number; size?: number }): Observable<PageResponse<Payment>> {
    let p = new HttpParams().set('page', String(params.page ?? 0)).set('size', String(params.size ?? 10));
    if (params.businessId) p = p.set('businessId', String(params.businessId));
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
  }, businessId?: number | null): Observable<Payment> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.post<Payment>(`${this.base}/payments`, payload, { params: p });
  }

  deletePayment(id: number, businessId?: number | null): Observable<void> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.delete<void>(`${this.base}/payments/${id}`, { params: p });
  }

  // Reports
  getSalesReport(groupBy: string, fromDate?: string, toDate?: string, businessId?: number | null): Observable<SalesReport> {
    let p = new HttpParams().set('groupBy', groupBy);
    if (businessId) p = p.set('businessId', String(businessId));
    if (fromDate) p = p.set('fromDate', fromDate);
    if (toDate) p = p.set('toDate', toDate);
    return this.http.get<SalesReport>(`${this.base}/reports/sales`, { params: p });
  }

  getPendingPaymentReport(businessId?: number | null): Observable<PendingPaymentReport> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.get<PendingPaymentReport>(`${this.base}/reports/pending-payments`, { params: p });
  }

  // Users
  getUsers(search?: string, page = 0, size = 10, businessId?: number | null): Observable<PageResponse<User>> {
    let p = new HttpParams().set('page', String(page)).set('size', String(size));
    if (businessId) p = p.set('businessId', String(businessId));
    if (search) p = p.set('search', search);
    return this.http.get<PageResponse<User>>(`${this.base}/users`, { params: p });
  }

  createUser(payload: {
    businessId?: number | null;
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

  resetUserPassword(id: number, newPassword: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.base}/users/${id}/reset-password`, { newPassword });
  }

  deleteUser(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/users/${id}`);
  }

  // Settings
  getSettings(businessId?: number | null): Observable<BusinessSettings> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.get<BusinessSettings>(`${this.base}/settings`, { params: p });
  }

  updateSettings(payload: Partial<BusinessSettings>, businessId?: number | null): Observable<BusinessSettings> {
    let p = new HttpParams();
    if (businessId) p = p.set('businessId', String(businessId));
    return this.http.put<BusinessSettings>(`${this.base}/settings`, payload, { params: p });
  }
}
