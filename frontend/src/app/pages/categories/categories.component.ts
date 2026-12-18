import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { KeycloakService } from '../../services/keycloak.service';
import { extractError } from '../../services/error.util';
import { Category } from '../../models';

@Component({
  selector: 'app-categories',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Categories</h1>
        <p>Inventory-Service &mdash; gestion des categories de produits</p>
      </div>
      @if (auth.isAdmin()) {
        <button class="btn btn-primary" type="button" (click)="openCreate()">+ Nouvelle categorie</button>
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
        <div class="card-title">{{ editingId() ? 'Modifier la categorie' : 'Nouvelle categorie' }}</div>
        <div class="form-grid">
          <div class="form-field">
            <label>Nom</label>
            <input type="text" name="name" [(ngModel)]="form.name" placeholder="Informatique" />
          </div>
          <div class="form-field">
            <label>Description</label>
            <input type="text" name="description" [(ngModel)]="form.description" placeholder="Materiel informatique" />
          </div>
        </div>
        <div class="form-actions">
          <button class="btn btn-outline-dark" type="button" (click)="cancel()">Annuler</button>
          <button class="btn btn-primary" type="button" [disabled]="saving()" (click)="submit()">
            {{ saving() ? 'Enregistrement...' : (editingId() ? 'Mettre a jour' : 'Creer la categorie') }}
          </button>
        </div>
      </div>
    }

    <div class="card mt-2">
      <div class="card-title">
        <span>Liste des categories ({{ categories().length }})</span>
        <button class="btn btn-outline-dark btn-sm" type="button" (click)="load()">Rafraichir</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Nom</th>
              <th>Description</th>
              <th>Identifiant</th>
              <th class="right">Actions</th>
            </tr>
          </thead>
          <tbody>
            @if (loading()) {
              <tr><td colspan="4" class="empty">Chargement...</td></tr>
            } @else {
              @for (c of categories(); track c.id) {
                <tr>
                  <td><strong>{{ c.name }}</strong></td>
                  <td>{{ c.description }}</td>
                  <td class="mono muted">{{ c.id }}</td>
                  <td class="right">
                    <div class="flex" style="justify-content: flex-end;">
                      <button class="btn btn-outline-dark btn-sm" type="button" [disabled]="!auth.isAdmin()" (click)="edit(c)">Modifier</button>
                      <button class="btn btn-danger btn-sm" type="button" [disabled]="!auth.isAdmin()" (click)="remove(c)">Supprimer</button>
                    </div>
                  </td>
                </tr>
              } @empty {
                <tr><td colspan="4" class="empty">Aucune categorie.</td></tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class CategoriesComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(KeycloakService);

  readonly categories = signal<Category[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly showForm = signal(false);
  readonly editingId = signal<string | null>(null);

  form = { name: '', description: '' };

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getCategories().subscribe({
      next: (data) => {
        this.categories.set(data);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(extractError(e));
        this.loading.set(false);
      },
    });
  }

  openCreate(): void {
    this.editingId.set(null);
    this.form = { name: '', description: '' };
    this.showForm.set(true);
  }

  edit(c: Category): void {
    this.editingId.set(c.id);
    this.form = { name: c.name, description: c.description };
    this.showForm.set(true);
  }

  cancel(): void {
    this.showForm.set(false);
    this.editingId.set(null);
  }

  submit(): void {
    this.error.set(null);
    this.success.set(null);
    this.saving.set(true);
    const id = this.editingId();
    const payload = { ...this.form };
    const obs = id ? this.api.updateCategory(id, payload) : this.api.createCategory(payload);
    obs.subscribe({
      next: () => {
        this.saving.set(false);
        this.showForm.set(false);
        this.editingId.set(null);
        this.success.set(id ? 'Categorie mise a jour.' : 'Categorie creee avec succes.');
        this.load();
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(extractError(e));
      },
    });
  }

  remove(c: Category): void {
    if (!window.confirm(`Supprimer la categorie "${c.name}" ?`)) {
      return;
    }
    this.error.set(null);
    this.success.set(null);
    this.api.deleteCategory(c.id).subscribe({
      next: () => {
        this.success.set('Categorie supprimee.');
        this.load();
      },
      error: (e) => this.error.set(extractError(e)),
    });
  }
}
