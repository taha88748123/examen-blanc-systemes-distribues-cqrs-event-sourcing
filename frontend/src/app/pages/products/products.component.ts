import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { KeycloakService } from '../../services/keycloak.service';
import { extractError } from '../../services/error.util';
import { Category, PRODUCT_STATES, Product, ProductState } from '../../models';

@Component({
  selector: 'app-products',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Produits</h1>
        <p>Inventory-Service &mdash; prix, quantite en stock et etat du produit</p>
      </div>
      @if (auth.isAdmin()) {
        <button class="btn btn-primary" type="button" (click)="openCreate()">+ Nouveau produit</button>
      }
    </div>

    @if (error()) {
      <div class="alert alert-error"><span>{{ error() }}</span><button type="button" (click)="error.set(null)">&times;</button></div>
    }
    @if (success()) {
      <div class="alert alert-success"><span>{{ success() }}</span><button type="button" (click)="success.set(null)">&times;</button></div>
    }
    @if (!auth.isAdmin()) {
      <div class="alert alert-warning"><span>Compte en lecture seule (role USER).</span></div>
    }

    @if (showForm()) {
      <div class="card">
        <div class="card-title">{{ editingId() ? 'Modifier le produit' : 'Nouveau produit' }}</div>
        <div class="form-grid">
          <div class="form-field">
            <label>Nom</label>
            <input type="text" name="name" [(ngModel)]="form.name" placeholder="Laptop HP ProBook" />
          </div>
          <div class="form-field">
            <label>Prix (MAD)</label>
            <input type="number" name="price" min="0" step="0.01" [(ngModel)]="form.price" />
          </div>
          <div class="form-field">
            <label>Quantite en stock</label>
            <input type="number" name="stockQuantity" min="0" [(ngModel)]="form.stockQuantity" />
          </div>
          <div class="form-field">
            <label>Etat</label>
            <select name="state" [(ngModel)]="form.state">
              @for (s of states; track s) {
                <option [ngValue]="s">{{ s }}</option>
              }
            </select>
          </div>
          <div class="form-field">
            <label>Categorie</label>
            <select name="categoryId" [(ngModel)]="form.categoryId">
              <option value="">-- Choisir une categorie --</option>
              @for (c of categories(); track c.id) {
                <option [ngValue]="c.id">{{ c.name }}</option>
              }
            </select>
          </div>
        </div>
        <div class="form-actions">
          <button class="btn btn-outline-dark" type="button" (click)="cancel()">Annuler</button>
          <button class="btn btn-primary" type="button" [disabled]="saving()" (click)="submit()">
            {{ saving() ? 'Enregistrement...' : (editingId() ? 'Mettre a jour' : 'Creer le produit') }}
          </button>
        </div>
      </div>
    }

    <div class="card mt-2">
      <div class="card-title">
        <span>Liste des produits ({{ products().length }})</span>
        <button class="btn btn-outline-dark btn-sm" type="button" (click)="load()">Rafraichir</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Produit</th>
              <th>Categorie</th>
              <th class="right">Prix</th>
              <th class="right">Stock</th>
              <th>Etat</th>
              <th class="right">Actions</th>
            </tr>
          </thead>
          <tbody>
            @if (loading()) {
              <tr><td colspan="6" class="empty">Chargement...</td></tr>
            } @else {
              @for (p of products(); track p.id) {
                <tr>
                  <td>
                    <strong>{{ p.name }}</strong>
                    <div class="mono muted">{{ p.id }}</div>
                  </td>
                  <td>{{ p.categoryName || '—' }}</td>
                  <td class="right">{{ p.price | number: '1.2-2' }} MAD</td>
                  <td class="right">{{ p.stockQuantity }}</td>
                  <td><span class="badge" [ngClass]="stateClass(p.state)">{{ p.state }}</span></td>
                  <td class="right">
                    <div class="flex" style="justify-content: flex-end;">
                      <button class="btn btn-outline-dark btn-sm" type="button" [disabled]="!auth.isAdmin()" (click)="edit(p)">Modifier</button>
                      <button class="btn btn-danger btn-sm" type="button" [disabled]="!auth.isAdmin()" (click)="remove(p)">Supprimer</button>
                    </div>
                  </td>
                </tr>
              } @empty {
                <tr><td colspan="6" class="empty">Aucun produit.</td></tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class ProductsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(KeycloakService);

  readonly states = PRODUCT_STATES;
  readonly products = signal<Product[]>([]);
  readonly categories = signal<Category[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly showForm = signal(false);
  readonly editingId = signal<string | null>(null);

  form: { name: string; price: number; stockQuantity: number; state: ProductState; categoryId: string } = {
    name: '',
    price: 0,
    stockQuantity: 0,
    state: 'DISPONIBLE',
    categoryId: '',
  };

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    forkJoin({ products: this.api.getProducts(), categories: this.api.getCategories() }).subscribe({
      next: ({ products, categories }) => {
        this.products.set(products);
        this.categories.set(categories);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(extractError(e));
        this.loading.set(false);
      },
    });
  }

  stateClass(state: ProductState): string {
    switch (state) {
      case 'DISPONIBLE': return 'badge-green';
      case 'RUPTURE': return 'badge-red';
      case 'PRODUCTION': return 'badge-orange';
      case 'ABANDON': return 'badge-gray';
      default: return 'badge-gray';
    }
  }

  openCreate(): void {
    this.editingId.set(null);
    this.form = { name: '', price: 0, stockQuantity: 0, state: 'DISPONIBLE', categoryId: '' };
    this.showForm.set(true);
  }

  edit(p: Product): void {
    this.editingId.set(p.id);
    this.form = {
      name: p.name,
      price: p.price,
      stockQuantity: p.stockQuantity,
      state: p.state,
      categoryId: p.categoryId,
    };
    this.showForm.set(true);
  }

  cancel(): void {
    this.showForm.set(false);
    this.editingId.set(null);
  }

  submit(): void {
    this.error.set(null);
    this.success.set(null);
    if (!this.form.categoryId) {
      this.error.set('Veuillez choisir une categorie.');
      return;
    }
    this.saving.set(true);
    const id = this.editingId();
    const payload = {
      name: this.form.name,
      price: Number(this.form.price),
      stockQuantity: Number(this.form.stockQuantity),
      state: this.form.state,
      categoryId: this.form.categoryId,
    };
    const obs = id ? this.api.updateProduct(id, payload) : this.api.createProduct(payload);
    obs.subscribe({
      next: () => {
        this.saving.set(false);
        this.showForm.set(false);
        this.editingId.set(null);
        this.success.set(id ? 'Produit mis a jour.' : 'Produit cree avec succes.');
        this.load();
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(extractError(e));
      },
    });
  }

  remove(p: Product): void {
    if (!window.confirm(`Supprimer le produit "${p.name}" ?`)) {
      return;
    }
    this.error.set(null);
    this.success.set(null);
    this.api.deleteProduct(p.id).subscribe({
      next: () => {
        this.success.set('Produit supprime.');
        this.load();
      },
      error: (e) => this.error.set(extractError(e)),
    });
  }
}
