import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { KeycloakService } from '../../services/keycloak.service';
import { extractError } from '../../services/error.util';
import {
  CreateOrderPayload,
  Customer,
  NEXT_ORDER_STATUSES,
  Order,
  OrderLine,
  OrderStatus,
  Product,
} from '../../models';

interface OrderFormLine {
  productId: string;
  quantity: number;
  discount: number;
}

@Component({
  selector: 'app-orders',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Commandes</h1>
        <p>Order-Service &mdash; validation OpenFeign (client + produits), Event Sourcing Axon et publication Kafka</p>
      </div>
      @if (auth.isAdmin()) {
        <button class="btn btn-primary" type="button" (click)="openCreate()">+ Nouvelle commande</button>
      }
    </div>

    @if (error()) {
      <div class="alert alert-error"><span>{{ error() }}</span><button type="button" (click)="error.set(null)">&times;</button></div>
    }
    @if (success()) {
      <div class="alert alert-success"><span>{{ success() }}</span><button type="button" (click)="success.set(null)">&times;</button></div>
    }
    @if (!auth.isAdmin()) {
      <div class="alert alert-warning"><span>Compte en lecture seule (role USER). Connectez-vous en <strong>admin / admin</strong> pour creer ou modifier des commandes.</span></div>
    }

    @if (showForm()) {
      <div class="card">
        <div class="card-title">Nouvelle commande</div>
        <div class="form-grid">
          <div class="form-field">
            <label>Client</label>
            <select [(ngModel)]="form.customerId">
              <option value="">-- Choisir un client --</option>
              @for (c of customers(); track c.id) {
                <option [ngValue]="c.id">{{ c.name }} ({{ c.email }})</option>
              }
            </select>
          </div>
          <div class="form-field">
            <label>Adresse de livraison</label>
            <input type="text" [(ngModel)]="form.deliveryAddress" placeholder="12 Rue Mohammed V, Rabat" />
          </div>
          <div class="form-field">
            <label>Date de livraison souhaitee</label>
            <input type="date" [(ngModel)]="form.deliveryDate" />
          </div>
        </div>

        <div class="card-title mt-2">Lignes de commande</div>
        <div class="table-wrap">
          <table class="lines-table">
            <thead>
              <tr>
                <th>Produit</th>
                <th style="width: 110px;">Quantite</th>
                <th style="width: 120px;">Remise (%)</th>
                <th class="right" style="width: 130px;">Sous-total</th>
                <th style="width: 50px;"></th>
              </tr>
            </thead>
            <tbody>
              @for (line of form.lines; track $index) {
                <tr>
                  <td>
                    <select [(ngModel)]="line.productId">
                      <option value="">-- Choisir un produit --</option>
                      @for (p of products(); track p.id) {
                        <option [ngValue]="p.id" [disabled]="p.state === 'RUPTURE' || p.state === 'ABANDON'">
                          {{ p.name }} &mdash; {{ p.price | number: '1.2-2' }} MAD (stock {{ p.stockQuantity }}, {{ p.state }})
                        </option>
                      }
                    </select>
                  </td>
                  <td><input type="number" min="1" [(ngModel)]="line.quantity" /></td>
                  <td><input type="number" min="0" max="100" step="1" [(ngModel)]="line.discount" /></td>
                  <td class="right"><strong>{{ lineTotal(line) | number: '1.2-2' }} MAD</strong></td>
                  <td>
                    <button class="btn btn-danger btn-sm" type="button" (click)="removeLine($index)" title="Retirer la ligne">&times;</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="flex mt-1">
          <button class="btn btn-outline-dark btn-sm" type="button" (click)="addLine()">+ Ajouter une ligne</button>
          <span class="spacer"></span>
          <span>Total estime : <strong>{{ previewTotal() | number: '1.2-2' }} MAD</strong></span>
        </div>

        <div class="form-actions">
          <button class="btn btn-outline-dark" type="button" (click)="cancel()">Annuler</button>
          <button class="btn btn-primary" type="button" [disabled]="saving()" (click)="submit()">
            {{ saving() ? 'Creation en cours...' : 'Creer la commande' }}
          </button>
        </div>
      </div>
    }

    <div class="card mt-2">
      <div class="card-title">
        <span>Liste des commandes ({{ orders().length }})</span>
        <button class="btn btn-outline-dark btn-sm" type="button" (click)="load()">Rafraichir</button>
      </div>

      @if (loading()) {
        <div class="empty">Chargement...</div>
      } @else {
        @for (o of orders(); track o.id) {
          <div class="card" style="box-shadow: none; margin-bottom: 0.8rem;">
            <div class="flex" style="justify-content: space-between;">
              <div>
                <strong class="mono">{{ o.id }}</strong>
                <div class="muted" style="font-size: 0.82rem;">
                  Client : <strong>{{ customerLabel(o) }}</strong> &middot; Livraison : {{ o.deliveryAddress }}
                  &middot; Commandee le {{ o.orderDate }} &middot; Livraison prevue le {{ o.deliveryDate }}
                </div>
              </div>
              <div class="flex">
                <span class="badge" [ngClass]="statusClass(o.status)">{{ o.status }}</span>
                <strong>{{ o.totalAmount | number: '1.2-2' }} MAD</strong>
              </div>
            </div>

            <div class="mt-1">
              @for (l of o.lines; track l.id ?? l.productId) {
                <span class="line-chip">
                  {{ lineLabel(l) }} &times; {{ l.quantity }}
                  @if (l.unitPrice !== undefined) { &middot; PU {{ l.unitPrice | number: '1.2-2' }} }
                  @if (l.discount > 0) { &middot; remise {{ l.discount }}% }
                  @if (l.lineTotal !== undefined) { &middot; <strong>{{ l.lineTotal | number: '1.2-2' }} MAD</strong> }
                </span>
              }
            </div>

            @if (auth.isAdmin()) {
              <div class="status-flow">
                @for (s of nextStatuses(o.status); track s) {
                  <button class="btn btn-sm" [class.btn-success]="s !== 'ABANDONNEE'" [class.btn-danger]="s === 'ABANDONNEE'"
                          type="button" (click)="changeStatus(o, s)">
                    Passer a {{ s }}
                  </button>
                }
                @if (nextStatuses(o.status).length === 0) {
                  <span class="muted" style="font-size: 0.8rem;">Statut final &mdash; aucune transition possible.</span>
                }
              </div>
            }
          </div>
        } @empty {
          <div class="empty">Aucune commande pour le moment.</div>
        }
      }
    </div>
  `,
})
export class OrdersComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(KeycloakService);

  readonly orders = signal<Order[]>([]);
  readonly customers = signal<Customer[]>([]);
  readonly products = signal<Product[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly showForm = signal(false);

  form: { customerId: string; deliveryAddress: string; deliveryDate: string; lines: OrderFormLine[] } = this.emptyForm();

  ngOnInit(): void {
    this.load();
  }

  private emptyForm() {
    return {
      customerId: '',
      deliveryAddress: '',
      deliveryDate: '',
      lines: [{ productId: '', quantity: 1, discount: 0 }] as OrderFormLine[],
    };
  }

  load(): void {
    this.loading.set(true);
    forkJoin({
      orders: this.api.getOrders(),
      customers: this.api.getCustomers(),
      products: this.api.getProducts(),
    }).subscribe({
      next: ({ orders, customers, products }) => {
        this.orders.set(orders);
        this.customers.set(customers);
        this.products.set(products);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(extractError(e));
        this.loading.set(false);
      },
    });
  }

  openCreate(): void {
    this.form = this.emptyForm();
    if (this.customers().length > 0 && !this.form.customerId) {
      // l'utilisateur choisit explicitement son client
    }
    this.showForm.set(true);
  }

  cancel(): void {
    this.showForm.set(false);
  }

  addLine(): void {
    this.form.lines.push({ productId: '', quantity: 1, discount: 0 });
  }

  removeLine(index: number): void {
    if (this.form.lines.length > 1) {
      this.form.lines.splice(index, 1);
    }
  }

  lineTotal(line: OrderFormLine): number {
    const product = this.products().find((p) => p.id === line.productId);
    if (!product) {
      return 0;
    }
    const discount = Number(line.discount) || 0;
    const quantity = Number(line.quantity) || 0;
    return Math.round(quantity * product.price * (1 - discount / 100) * 100) / 100;
  }

  previewTotal(): number {
    return Math.round(this.form.lines.reduce((sum, line) => sum + this.lineTotal(line), 0) * 100) / 100;
  }

  submit(): void {
    this.error.set(null);
    this.success.set(null);
    if (!this.form.customerId) {
      this.error.set('Veuillez choisir un client.');
      return;
    }
    if (!this.form.deliveryAddress || this.form.deliveryAddress.trim() === '') {
      this.error.set("L'adresse de livraison est obligatoire.");
      return;
    }
    const validLines = this.form.lines.filter((l) => l.productId && Number(l.quantity) > 0);
    if (validLines.length === 0) {
      this.error.set('Ajoutez au moins une ligne de commande valide.');
      return;
    }
    const payload: CreateOrderPayload = {
      customerId: this.form.customerId,
      deliveryAddress: this.form.deliveryAddress,
      deliveryDate: this.form.deliveryDate ? this.form.deliveryDate : null,
      lines: validLines.map((l) => ({
        productId: l.productId,
        quantity: Number(l.quantity),
        discount: Number(l.discount) || 0,
      })),
    };
    this.saving.set(true);
    this.api.createOrder(payload).subscribe({
      next: (order) => {
        this.saving.set(false);
        this.showForm.set(false);
        this.form = this.emptyForm();
        this.success.set(`Commande creee (${order.id}) - total ${order.totalAmount} MAD. Elle sera visible dans Analytics apres la fenetre de 5s.`);
        this.load();
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(extractError(e));
      },
    });
  }

  changeStatus(order: Order, status: OrderStatus): void {
    if (!window.confirm(`Passer la commande ${order.id} au statut ${status} ?`)) {
      return;
    }
    this.error.set(null);
    this.success.set(null);
    this.api.updateOrderStatus(order.id, status).subscribe({
      next: () => {
        this.success.set(`Statut de la commande mis a jour : ${status}.`);
        this.load();
      },
      error: (e) => this.error.set(extractError(e)),
    });
  }

  nextStatuses(status: OrderStatus): OrderStatus[] {
    return NEXT_ORDER_STATUSES[status] ?? [];
  }

  statusClass(status: OrderStatus): string {
    switch (status) {
      case 'CREE': return 'badge-blue';
      case 'ACTIVEE': return 'badge-teal';
      case 'EN_PREPARATION': return 'badge-orange';
      case 'EXPEDIEE': return 'badge-purple';
      case 'LIVREE': return 'badge-green';
      case 'ABANDONNEE': return 'badge-red';
      default: return 'badge-gray';
    }
  }

  customerLabel(order: Order): string {
    if (order.customerName) {
      return order.customerName;
    }
    const c = this.customers().find((x) => x.id === order.customerId);
    return c ? c.name : order.customerId;
  }

  lineLabel(line: OrderLine): string {
    if (line.productName) {
      return line.productName;
    }
    const p = this.products().find((x) => x.id === line.productId);
    return p ? p.name : line.productId;
  }
}
