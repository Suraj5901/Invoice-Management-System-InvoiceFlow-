import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { BusinessSettings, Customer, Product } from '../../core/models/models';
import { GST_RATES } from '../../core/constants/indian-states';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-invoice-form',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, RouterModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule,
    MatProgressBarModule, InrPipe
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>{{ editId ? 'Edit Invoice' : 'Create New Invoice' }}</h1>
          <p class="subtitle">Automatic intra-state (CGST + SGST) or inter-state (IGST) calculation</p>
        </div>
        <button mat-stroked-button routerLink="/invoices">
          <mat-icon>arrow_back</mat-icon> Back to Invoices
        </button>
      </div>

      <mat-progress-bar *ngIf="loading" mode="indeterminate" style="margin-bottom:16px;"></mat-progress-bar>

      <form [formGroup]="form" class="invoice-layout">
        <div class="card-surface section">
          <h3 class="section-title">Invoice Details</h3>
          <div class="form-grid">
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Select Customer</mat-label>
              <mat-select formControlName="customerId" (selectionChange)="onCustomerSelected($event.value)">
                <mat-option *ngFor="let c of customers" [value]="c.id">
                  {{ c.name }} — {{ c.city }}, {{ c.state }} {{ c.gstin ? '(' + c.gstin + ')' : '' }}
                </mat-option>
              </mat-select>
              <mat-error>Customer is required</mat-error>
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Invoice Date</mat-label>
              <input matInput type="date" formControlName="invoiceDate" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Due Date</mat-label>
              <input matInput type="date" formControlName="dueDate" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Challan No. (Optional)</mat-label>
              <input matInput formControlName="challanNo" placeholder="e.g. 10,11,13,14,15" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Invoice Template</mat-label>
              <mat-select formControlName="invoiceTemplate">
                <mat-option value="PROFESSIONAL_BLUE">Professional Blue</mat-option>
                <mat-option value="AR_ENGINEERING_CLASSIC">A.R. ENGINEERING Classic (B&amp;W)</mat-option>
              </mat-select>
            </mat-form-field>
          </div>

          <div *ngIf="selectedCustomer && settings" class="gst-banner" [ngClass]="isIntraState() ? 'intra' : 'inter'">
            <mat-icon>{{ isIntraState() ? 'location_city' : 'public' }}</mat-icon>
            <div>
              <strong>{{ isIntraState() ? 'Intra-State Supply — CGST + SGST' : 'Inter-State Supply — IGST' }}</strong>
              <div style="font-size:12.5px;">
                Seller State: <strong>{{ settings.state }}</strong> &rarr;
                Place of Supply: <strong>{{ selectedCustomer.state }}</strong>
              </div>
            </div>
          </div>
        </div>

        <!-- Line Items -->
        <div class="card-surface section" style="margin-top:16px;">
          <div class="items-header">
            <h3 class="section-title" style="margin:0;">Invoice Line Items</h3>
            <button mat-stroked-button type="button" (click)="addItem()">
              <mat-icon>add</mat-icon> Add Row
            </button>
          </div>

          <div class="items-list" formArrayName="items">
            <div *ngFor="let row of items.controls; let i = index" [formGroupName]="i" class="item-row">
              <div class="item-grid">
                <mat-form-field appearance="outline">
                  <mat-label>Product (Catalog)</mat-label>
                  <mat-select formControlName="productId" (selectionChange)="onProductSelected(i, $event.value)">
                    <mat-option [value]="null">-- Custom Item --</mat-option>
                    <mat-option *ngFor="let p of products" [value]="p.id">
                      {{ p.name }} ({{ p.unitPrice | inr }} | {{ p.gstRate }}%)
                    </mat-option>
                  </mat-select>
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Description / Item Name</mat-label>
                  <input matInput formControlName="productName" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>HSN/SAC</mat-label>
                  <input matInput formControlName="hsnSacCode" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Qty</mat-label>
                  <input matInput type="number" step="0.01" min="0.01" formControlName="quantity" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Unit Price (₹)</mat-label>
                  <input matInput type="number" step="0.01" min="0" formControlName="unitPrice" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Disc (%)</mat-label>
                  <input matInput type="number" step="0.01" min="0" max="100" formControlName="discountPercent" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>GST (%)</mat-label>
                  <mat-select formControlName="gstRate">
                    <mat-option *ngFor="let r of gstRates" [value]="r">{{ r }}%</mat-option>
                  </mat-select>
                </mat-form-field>

                <div class="line-calc">
                  <div class="text-muted" style="font-size:11px;">Line Total</div>
                  <div class="fw-700 tabular-nums">{{ calcLine(i).lineTotal | inr }}</div>
                  <div class="text-muted tabular-nums" style="font-size:10.5px;">
                    Taxable: {{ calcLine(i).taxable | inr }}
                  </div>
                </div>

                <button mat-icon-button color="warn" type="button" (click)="removeItem(i)"
                        [disabled]="items.length <= 1" style="align-self:center;">
                  <mat-icon>delete_outline</mat-icon>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Notes + Totals Summary -->
        <div class="bottom-grid">
          <div class="card-surface section">
            <h3 class="section-title">Notes / Remarks</h3>
            <mat-form-field appearance="outline" style="width:100%;">
              <mat-label>Optional note shown on invoice PDF</mat-label>
              <textarea matInput rows="4" formControlName="notes" placeholder="Thank you for your business!"></textarea>
            </mat-form-field>
          </div>

          <div class="card-surface section totals-card">
            <h3 class="section-title">GST &amp; Total Summary</h3>
            <div class="sum-row"><span>Subtotal</span><span class="tabular-nums">{{ totals().subtotal | inr }}</span></div>
            <div class="sum-row"><span>Total Discount</span><span class="tabular-nums">- {{ totals().discount | inr }}</span></div>
            <div class="sum-row bold"><span>Taxable Amount</span><span class="tabular-nums">{{ totals().taxable | inr }}</span></div>
            <ng-container *ngIf="isIntraState(); else igstRow">
              <div class="sum-row"><span>CGST</span><span class="tabular-nums">{{ totals().cgst | inr }}</span></div>
              <div class="sum-row"><span>SGST</span><span class="tabular-nums">{{ totals().sgst | inr }}</span></div>
            </ng-container>
            <ng-template #igstRow>
              <div class="sum-row"><span>IGST</span><span class="tabular-nums">{{ totals().igst | inr }}</span></div>
            </ng-template>
            <div class="sum-row"><span>Total GST</span><span class="tabular-nums">{{ totals().totalTax | inr }}</span></div>
            <div class="sum-row grand"><span>Grand Total</span><span class="tabular-nums">{{ totals().grandTotal | inr }}</span></div>

            <div class="actions-bar">
              <button mat-stroked-button type="button" (click)="submit(true)" [disabled]="saving">
                Save as Draft
              </button>
              <button mat-flat-button class="btn-primary" type="button" (click)="submit(false)" [disabled]="saving">
                <mat-icon>check_circle</mat-icon>
                {{ saving ? 'Saving...' : (editId ? 'Update & Issue' : 'Create & Issue Invoice') }}
              </button>
            </div>
          </div>
        </div>
      </form>
    </div>
  `,
  styles: [`
    .section { padding: 20px; }
    .section-title { margin: 0 0 14px; font-size: 15px; font-weight: 700; }
    .gst-banner {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-top: 8px;
      padding: 12px 14px;
      border-radius: 8px;
      &.intra { background: #eef2ff; color: #3730a3; border: 1px solid #c7d2fe; }
      &.inter { background: #fdf2f8; color: #9d174d; border: 1px solid #fbcfe8; }
    }
    .items-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 14px;
    }
    .item-row {
      padding: 12px;
      background: #f8fafc;
      border: 1px solid var(--ims-border);
      border-radius: 10px;
      margin-bottom: 10px;
    }
    .item-grid {
      display: grid;
      grid-template-columns: 1.45fr 1.55fr 0.82fr 0.65fr 0.92fr 0.82fr 0.8fr 0.95fr auto;
      gap: 8px;
      align-items: start;
      mat-form-field { margin-bottom: -1.25em; }
    }
    .line-calc {
      text-align: right;
      padding: 6px 4px 0;
      white-space: nowrap;
    }
    .bottom-grid {
      display: grid;
      grid-template-columns: 1.1fr 0.9fr;
      gap: 16px;
      margin-top: 16px;
    }
    .sum-row {
      display: flex;
      justify-content: space-between;
      padding: 6px 0;
      font-size: 13.5px;
      border-bottom: 1px solid #f1f5f9;
      &.bold { font-weight: 600; background: #f8fafc; padding: 8px 6px; border-radius: 4px; }
      &.grand {
        font-size: 18px;
        font-weight: 700;
        color: var(--ims-primary);
        border-bottom: none;
        padding-top: 12px;
        margin-top: 4px;
        border-top: 2px solid var(--ims-border);
      }
    }
    .actions-bar {
      display: flex;
      gap: 10px;
      justify-content: flex-end;
      margin-top: 18px;
    }
    @media (max-width: 1200px) {
      .item-grid { grid-template-columns: repeat(3, 1fr); }
    }
    @media (max-width: 800px) {
      .bottom-grid { grid-template-columns: 1fr; }
      .item-grid { grid-template-columns: 1fr 1fr; }
    }
  `]
})
export class InvoiceFormComponent implements OnInit {
  gstRates = GST_RATES;
  customers: Customer[] = [];
  products: Product[] = [];
  settings: BusinessSettings | null = null;
  selectedCustomer: Customer | null = null;
  editId: number | null = null;
  loading = true;
  saving = false;

  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    private notify: NotificationService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      customerId: [null as number | null, Validators.required],
      invoiceDate: [new Date().toISOString().substring(0, 10), Validators.required],
      dueDate: [this.addDays(15), Validators.required],
      challanNo: [''],
      invoiceTemplate: ['PROFESSIONAL_BLUE'],
      notes: ['Thank you for your business!'],
      items: this.fb.array<FormGroup>([])
    });
  }

  get items(): FormArray<FormGroup> {
    return this.form.get('items') as FormArray<FormGroup>;
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    this.editId = idParam ? Number(idParam) : null;

    this.api.getSettings().subscribe({
      next: s => {
        this.settings = s;
        if (!this.editId) {
          this.form.patchValue({
            invoiceTemplate: s.defaultInvoiceTemplate || 'PROFESSIONAL_BLUE',
            dueDate: this.addDays(s.defaultPaymentTermsDays || 15)
          });
        }
      }
    });
    this.api.getActiveCustomers().subscribe({
      next: cs => {
        this.customers = cs;
        this.api.getActiveProducts().subscribe({
          next: ps => {
            this.products = ps;
            if (this.editId) {
              this.loadInvoiceForEdit(this.editId);
            } else {
              this.addItem();
              this.loading = false;
            }
          },
          error: () => this.loading = false
        });
      },
      error: () => this.loading = false
    });
  }

  loadInvoiceForEdit(id: number): void {
    this.api.getInvoice(id).subscribe({
      next: inv => {
        this.form.patchValue({
          customerId: inv.customerId,
          invoiceDate: inv.invoiceDate,
          dueDate: inv.dueDate,
          challanNo: inv.challanNo || '',
          invoiceTemplate: inv.invoiceTemplate || 'PROFESSIONAL_BLUE',
          notes: inv.notes || ''
        });
        this.onCustomerSelected(inv.customerId);
        this.items.clear();
        for (const item of inv.items) {
          this.items.push(this.fb.group({
            productId: [item.productId ?? null],
            productName: [item.productName, Validators.required],
            productCode: [item.productCode ?? ''],
            hsnSacCode: [item.hsnSacCode ?? ''],
            quantity: [item.quantity, [Validators.required, Validators.min(0.01)]],
            unitPrice: [item.unitPrice, [Validators.required, Validators.min(0)]],
            discountPercent: [item.discountPercent ?? 0, [Validators.min(0), Validators.max(100)]],
            gstRate: [Number(item.gstRate), Validators.required]
          }));
        }
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load invoice'));
        this.router.navigate(['/invoices']);
      }
    });
  }

  addItem(): void {
    this.items.push(this.fb.group({
      productId: [null as number | null],
      productName: ['', Validators.required],
      productCode: [''],
      hsnSacCode: [''],
      quantity: [1, [Validators.required, Validators.min(0.01)]],
      unitPrice: [0, [Validators.required, Validators.min(0)]],
      discountPercent: [0, [Validators.min(0), Validators.max(100)]],
      gstRate: [18, Validators.required]
    }));
  }

  removeItem(index: number): void {
    if (this.items.length > 1) {
      this.items.removeAt(index);
    }
  }

  onCustomerSelected(customerId: number): void {
    this.selectedCustomer = this.customers.find(c => c.id === customerId) || null;
  }

  onProductSelected(index: number, productId: number | null): void {
    if (!productId) return;
    const p = this.products.find(x => x.id === productId);
    if (!p) return;
    this.items.at(index).patchValue({
      productName: p.name,
      productCode: p.productCode,
      hsnSacCode: p.hsnSacCode || '',
      unitPrice: p.unitPrice,
      gstRate: Number(p.gstRate)
    });
  }

  isIntraState(): boolean {
    if (!this.settings || !this.selectedCustomer) return true;
    return this.settings.state.trim().toLowerCase() === this.selectedCustomer.state.trim().toLowerCase();
  }

  private round2(n: number): number {
    return Math.round((n + Number.EPSILON) * 100) / 100;
  }

  calcLine(index: number) {
    const v = this.items.at(index).value;
    const gross = this.round2(Number(v.quantity || 0) * Number(v.unitPrice || 0));
    const discount = this.round2(gross * (Number(v.discountPercent || 0) / 100));
    const taxable = this.round2(gross - discount);
    const totalTax = this.round2(taxable * (Number(v.gstRate || 0) / 100));
    let cgst = 0, sgst = 0, igst = 0;
    if (this.isIntraState()) {
      cgst = this.round2(totalTax / 2);
      sgst = this.round2(totalTax - cgst);
    } else {
      igst = totalTax;
    }
    return { gross, discount, taxable, cgst, sgst, igst, totalTax, lineTotal: this.round2(taxable + totalTax) };
  }

  totals() {
    let subtotal = 0, discount = 0, taxable = 0, cgst = 0, sgst = 0, igst = 0, totalTax = 0, grandTotal = 0;
    for (let i = 0; i < this.items.length; i++) {
      const l = this.calcLine(i);
      subtotal += l.gross;
      discount += l.discount;
      taxable += l.taxable;
      cgst += l.cgst;
      sgst += l.sgst;
      igst += l.igst;
      totalTax += l.totalTax;
      grandTotal += l.lineTotal;
    }
    return {
      subtotal: this.round2(subtotal),
      discount: this.round2(discount),
      taxable: this.round2(taxable),
      cgst: this.round2(cgst),
      sgst: this.round2(sgst),
      igst: this.round2(igst),
      totalTax: this.round2(totalTax),
      grandTotal: this.round2(grandTotal)
    };
  }

  submit(saveAsDraft: boolean): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notify.error('Please select a customer and complete all required item fields.');
      return;
    }
    this.saving = true;
    const raw = this.form.value;
    const payload = {
      customerId: Number(raw.customerId),
      invoiceDate: raw.invoiceDate!,
      dueDate: raw.dueDate!,
      saveAsDraft,
      challanNo: raw.challanNo || undefined,
      invoiceTemplate: raw.invoiceTemplate as any,
      notes: raw.notes || undefined,
      items: (raw.items || []).map((i: any) => ({
        productId: i.productId || null,
        productName: i.productName,
        productCode: i.productCode || undefined,
        hsnSacCode: i.hsnSacCode || undefined,
        quantity: Number(i.quantity),
        unitPrice: Number(i.unitPrice),
        discountPercent: Number(i.discountPercent || 0),
        gstRate: Number(i.gstRate)
      }))
    };

    const req$ = this.editId
      ? this.api.updateInvoice(this.editId, payload)
      : this.api.createInvoice(payload);

    req$.subscribe({
      next: inv => {
        this.notify.success(`Invoice ${inv.invoiceNumber} ${saveAsDraft ? 'saved as draft' : 'issued'} successfully.`);
        this.router.navigate(['/invoices', inv.id]);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to save invoice'));
      }
    });
  }

  private addDays(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() + days);
    return d.toISOString().substring(0, 10);
  }
}
