import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { KeycloakService } from '../../services/keycloak.service';
import { extractError } from '../../services/error.util';
import { Customer } from '../../models';

@Component({
  selector: 'app-customers',
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Clients</h1>
        <p>Customer-Service &mdash; Command / Query via Axon et projection MySQL</p>
      </div>
      @if (auth.isAdmin()) {
        <button class="btn btn-primary" type="button" (click)="openCreate()">+ Nouveau client</button>
      }
    </div>

    @if (error()) {
      <div class="alert alert-error"><span>{{ error() }}</span><button type="button" (click)="error.set(null)">&times;</button></div>
    }
    @if (success()) {
      <div class="alert alert-success"><span>{{ success() }}</span><button type="button" (click)="success.set(null)">&times;</button></div>
    }
    @if (!auth.isAdmin()) {
      <div class="alert alert-warning"><span>Compte en lecture seule (role USER). Connectez-vous en <strong>admin / admin</strong> pour creer, modifier ou supprimer.</span></div>
    }

    @if (showForm()) {
      <div class="card">
        <div class="card-title">{{ editingId() ? 'Modifier le client' : 'Nouveau client' }}</div>
        <div class="form-grid">
          <div class="form-field">
            <label>Nom complet</label>
            <input type="text" name="name" [(ngModel)]="form.name" placeholder="Ali Benali" />
          </div>
          <div class="form-field">
            <label>Email</label>
            <input type="email" name="email" [(ngModel)]="form.email" placeholder="ali@enset.ma" />
          </div>
          <div class="form-field">
            <label>Telephone</label>
            <input type="text" name="phone" [(ngModel)]="form.phone" placeholder="0601020304" />
          </div>
          <div class="form-field">
            <label>Adresse</label>
            <input type="text" name="address" [(ngModel)]="form.address" placeholder="12 Rue Mohammed V, Rabat" />
          </div>
        </div>
        <div class="form-actions">
          <button class="btn btn-outline-dark" type="button" (click)="cancel()">Annuler</button>
          <button class="btn btn-primary" type="button" [disabled]="saving()" (click)="submit()">
            {{ saving() ? 'Enregistrement...' : (editingId() ? 'Mettre a jour' : 'Creer le client') }}
          </button>
        </div>
      </div>
    }

    <div class="card mt-2">
      <div class="card-title">
        <span>Liste des clients ({{ customers().length }})</span>
        <button class="btn btn-outline-dark btn-sm" type="button" (click)="load()">Rafraichir</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Nom</th>
              <th>Email</th>
              <th>Telephone</th>
              <th>Adresse</th>
              <th>Identifiant</th>
              <th class="right">Actions</th>
            </tr>
          </thead>
          <tbody>
            @if (loading()) {
              <tr><td colspan="6" class="empty">Chargement...</td></tr>
            } @else {
              @for (c of customers(); track c.id) {
                <tr>
                  <td><strong>{{ c.name }}</strong></td>
                  <td>{{ c.email }}</td>
                  <td>{{ c.phone }}</td>
                  <td>{{ c.address }}</td>
                  <td class="mono muted">{{ c.id }}</td>
                  <td class="right">
                    <div class="flex" style="justify-content: flex-end;">
                      <button class="btn btn-outline-dark btn-sm" type="button" [disabled]="!auth.isAdmin()" (click)="edit(c)">Modifier</button>
                      <button class="btn btn-danger btn-sm" type="button" [disabled]="!auth.isAdmin()" (click)="remove(c)">Supprimer</button>
                    </div>
                  </td>
                </tr>
              } @empty {
                <tr><td colspan="6" class="empty">Aucun client. Creez le premier client.</td></tr>
              }
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class CustomersComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(KeycloakService);

  readonly customers = signal<Customer[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly showForm = signal(false);
  readonly editingId = signal<string | null>(null);

  form = { name: '', address: '', email: '', phone: '' };

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getCustomers().subscribe({
      next: (data) => {
        this.customers.set(data);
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
    this.form = { name: '', address: '', email: '', phone: '' };
    this.showForm.set(true);
  }

  edit(c: Customer): void {
    this.editingId.set(c.id);
    this.form = { name: c.name, address: c.address, email: c.email, phone: c.phone };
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
    const obs = id ? this.api.updateCustomer(id, payload) : this.api.createCustomer(payload);
    obs.subscribe({
      next: () => {
        this.saving.set(false);
        this.showForm.set(false);
        this.editingId.set(null);
        this.success.set(id ? 'Client mis a jour.' : 'Client cree avec succes.');
        this.load();
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(extractError(e));
      },
    });
  }

  remove(c: Customer): void {
    if (!window.confirm(`Supprimer le client "${c.name}" ?`)) {
      return;
    }
    this.error.set(null);
    this.success.set(null);
    this.api.deleteCustomer(c.id).subscribe({
      next: () => {
        this.success.set('Client supprime.');
        this.load();
      },
      error: (e) => this.error.set(extractError(e)),
    });
  }
}
