import { CommonModule, CurrencyPipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { KeycloakService } from '../../services/keycloak.service';
import { AnalyticsSummary } from '../../models';

@Component({
  selector: 'app-dashboard',
  imports: [CommonModule, RouterLink],
  template: `
    <section class="hero">
      <h1>Systeme Distribue E-Commerce</h1>
      <p>
        Architecture microservices pilotee par les evenements : <strong>CQRS</strong> et <strong>Event Sourcing</strong>
        avec Axon Framework, communication OpenFeign, analytics temps reel avec Kafka Streams et securisation OAuth2/OIDC avec Keycloak.
      </p>
      <div class="tech-badges">
        <span>Spring Boot 3.4</span>
        <span>Spring Cloud Gateway</span>
        <span>Eureka</span>
        <span>Axon Server</span>
        <span>MySQL</span>
        <span>Apache Kafka</span>
        <span>Kafka Streams</span>
        <span>Keycloak (OIDC)</span>
        <span>Angular 20</span>
        <span>Docker Compose</span>
      </div>
    </section>

    @if (!auth.authenticated()) {
      <div class="alert alert-info">
        <span>
          Connectez-vous avec Keycloak pour gerer les clients, categories, produits et commandes.
          Comptes de demonstration : <strong>admin / admin</strong> (ADMIN + USER) ou <strong>user / user</strong> (lecture seule).
        </span>
        <button class="btn btn-primary btn-sm" type="button" (click)="auth.login()">Se connecter</button>
      </div>
    }

    <div class="grid grid-4">
      <div class="stat-card">
        <span class="stat-label">Commandes (temps reel)</span>
        <span class="stat-value">{{ summary()?.totalOrders ?? 0 }}</span>
        <span class="stat-sub">via Kafka Streams</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">Montant total</span>
        <span class="stat-value">{{ (summary()?.totalAmount ?? 0) | currency: 'MAD' : 'symbol' : '1.2-2' : 'fr' }}</span>
        <span class="stat-sub">toutes fenetres confondues</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">Quantite totale</span>
        <span class="stat-value">{{ summary()?.totalQuantity ?? 0 }}</span>
        <span class="stat-sub">articles commandes</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">Fenetres de 5 s</span>
        <span class="stat-value">{{ summary()?.windowsCount ?? 0 }}</span>
        <span class="stat-sub">agregations temps reel</span>
      </div>
    </div>

    <h2 class="mt-2" style="font-size: 1.1rem; margin-bottom: 0.8rem;">Modules de l'application</h2>
    <div class="grid grid-3">
      <a class="module-card" routerLink="/customers">
        <span class="module-icon">&#128101;</span>
        <h3>Clients</h3>
        <p>Customer-Service : creation, modification et suppression des clients (CQRS + Event Sourcing).</p>
      </a>
      <a class="module-card" routerLink="/categories">
        <span class="module-icon">&#128451;</span>
        <h3>Categories</h3>
        <p>Inventory-Service : gestion des categories de produits.</p>
      </a>
      <a class="module-card" routerLink="/products">
        <span class="module-icon">&#128230;</span>
        <h3>Produits</h3>
        <p>Inventory-Service : prix, stock et etat (Disponible, Rupture, Production, Abandon).</p>
      </a>
      <a class="module-card" routerLink="/orders">
        <span class="module-icon">&#128722;</span>
        <h3>Commandes</h3>
        <p>Order-Service : creation avec lignes de commande, validation OpenFeign et cycle de vie complet.</p>
      </a>
      <a class="module-card" routerLink="/analytics">
        <span class="module-icon">&#128200;</span>
        <h3>Analytics temps reel</h3>
        <p>Kafka Streams : nombre et montant total des commandes sur une fenetre glissante de 5 secondes.</p>
      </a>
      <div class="module-card" style="cursor: default;">
        <span class="module-icon">&#128274;</span>
        <h3>Securite OAuth2 / OIDC</h3>
        <p>Keycloak : authentification, rôles ADMIN / USER, JWT transmis par la Gateway aux microservices.</p>
      </div>
    </div>
  `,
})
export class DashboardComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  readonly auth = inject(KeycloakService);

  readonly summary = signal<AnalyticsSummary | null>(null);
  private timerId: any;

  ngOnInit(): void {
    this.refresh();
    this.timerId = setInterval(() => this.refresh(), 5000);
  }

  ngOnDestroy(): void {
    if (this.timerId) {
      clearInterval(this.timerId);
    }
  }

  private refresh(): void {
    this.api.getAnalyticsSummary().subscribe({
      next: (s) => this.summary.set(s),
      error: () => {},
    });
  }
}
