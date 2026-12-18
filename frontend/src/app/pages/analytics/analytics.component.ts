import { CommonModule } from '@angular/common';
import { Component, NgZone, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { AnalyticsSummary, OrderAnalytics } from '../../models';

@Component({
  selector: 'app-analytics',
  imports: [CommonModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Analytics temps reel</h1>
        <p>Kafka Streams &mdash; nombre et montant total des commandes sur une fenetre temporelle de 5 secondes</p>
      </div>
      <span class="live-pill" [class.on]="connected()" [class.off]="!connected()">
        <span class="dot"></span>
        {{ connected() ? 'Flux SSE connecte' : 'SSE deconnecte (fallback polling)' }}
      </span>
    </div>

    <div class="grid grid-4">
      <div class="stat-card">
        <span class="stat-label">Commandes analysees</span>
        <span class="stat-value">{{ summary()?.totalOrders ?? 0 }}</span>
        <span class="stat-sub">depuis le demarrage</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">Montant total</span>
        <span class="stat-value">{{ summary()?.totalAmount ?? 0 | number: '1.2-2' }} <small style="font-size: 0.85rem;">MAD</small></span>
        <span class="stat-sub">somme des commandes</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">Quantite totale</span>
        <span class="stat-value">{{ summary()?.totalQuantity ?? 0 }}</span>
        <span class="stat-sub">articles commandes</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">Fenetres observees</span>
        <span class="stat-value">{{ summary()?.windowsCount ?? 0 }}</span>
        <span class="stat-sub">
          @if (summary()?.lastWindow; as w) {
            derniere : {{ w.count }} cmd / {{ w.totalAmount | number: '1.2-2' }} MAD
          } @else {
            en attente de commandes
          }
        </span>
      </div>
    </div>

    <div class="card mt-2">
      <div class="card-title">
        <span>Commandes par fenetre de 5 secondes</span>
        <button class="btn btn-outline-dark btn-sm" type="button" (click)="refresh()">Rafraichir</button>
      </div>

      @if (chartWindows().length === 0) {
        <div class="empty">
          Aucune donnee d'analytics pour le moment.<br />
          Creez des commandes (page Commandes) : leur creation est publiee sur le topic Kafka <span class="mono">order-events</span>,
          agregee par <span class="mono">analytics-service</span> puis diffusee ici en temps reel.
        </div>
      } @else {
        <div class="bars">
          @for (w of chartWindows(); track w.windowStart) {
            <div class="bar-col" [title]="'Fenetre ' + (w.windowStart | date: 'HH:mm:ss') + ' - ' + (w.windowEnd | date: 'HH:mm:ss')">
              <span class="bar-value">{{ w.count }}</span>
              <div class="bar" [style.height.%]="barHeight(w)"></div>
              <span class="bar-label">{{ w.windowStart | date: 'HH:mm:ss' }}</span>
            </div>
          }
        </div>
      }
    </div>

    <div class="card mt-2">
      <div class="card-title">
        <span>Historique des fenetres ({{ windows().length }})</span>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Fenetre</th>
              <th>Debut</th>
              <th>Fin</th>
              <th class="right">Nb commandes</th>
              <th class="right">Quantite</th>
              <th class="right">Montant total</th>
              <th>Derniere mise a jour</th>
            </tr>
          </thead>
          <tbody>
            @for (w of windows(); track w.windowStart; let i = $index) {
              <tr>
                <td>#{{ windows().length - i }}</td>
                <td>{{ w.windowStart | date: 'HH:mm:ss' }}</td>
                <td>{{ w.windowEnd | date: 'HH:mm:ss' }}</td>
                <td class="right"><span class="badge badge-blue">{{ w.count }}</span></td>
                <td class="right">{{ w.totalQuantity }}</td>
                <td class="right"><strong>{{ w.totalAmount | number: '1.2-2' }} MAD</strong></td>
                <td>{{ w.computedAt | date: 'HH:mm:ss' }}</td>
              </tr>
            } @empty {
              <tr><td colspan="7" class="empty">Aucune fenetre enregistree.</td></tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class AnalyticsComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly zone = inject(NgZone);

  readonly windows = signal<OrderAnalytics[]>([]);
  readonly summary = signal<AnalyticsSummary | null>(null);
  readonly connected = signal(false);

  /** Fenetres triees chronologiquement (pour le graphique en barres). */
  readonly chartWindows = computed(() =>
    [...this.windows()].sort((a, b) => a.windowStart - b.windowStart).slice(-12)
  );

  private readonly maxCount = computed(() =>
    Math.max(1, ...this.chartWindows().map((w) => w.count))
  );

  private eventSource?: EventSource;
  private timerId: any;

  ngOnInit(): void {
    this.refresh();
    this.connectSse();
    this.timerId = setInterval(() => this.refresh(), 5000);
  }

  ngOnDestroy(): void {
    this.eventSource?.close();
    if (this.timerId) {
      clearInterval(this.timerId);
    }
  }

  barHeight(w: OrderAnalytics): number {
    return Math.max(6, Math.round((w.count / this.maxCount()) * 100));
  }

  refresh(): void {
    forkJoin({
      latest: this.api.getAnalyticsLatest(20),
      summary: this.api.getAnalyticsSummary(),
    }).subscribe({
      next: ({ latest, summary }) => {
        this.zone.run(() => {
          this.upsertWindows(latest);
          this.summary.set(summary);
        });
      },
      error: () => {},
    });
  }

  private upsertWindows(incoming: OrderAnalytics[]): void {
    const byStart = new Map<number, OrderAnalytics>();
    for (const w of this.windows()) {
      byStart.set(w.windowStart, w);
    }
    for (const w of incoming) {
      byStart.set(w.windowStart, w);
    }
    const merged = Array.from(byStart.values())
      .sort((a, b) => b.windowStart - a.windowStart)
      .slice(0, 20);
    this.windows.set(merged);
  }

  private connectSse(): void {
    this.zone.runOutsideAngular(() => {
      try {
        this.eventSource = new EventSource(this.api.analyticsStreamUrl());
        this.eventSource.onopen = () => this.zone.run(() => this.connected.set(true));
        this.eventSource.onerror = () => this.zone.run(() => this.connected.set(false));
        this.eventSource.addEventListener('analytics', (event: MessageEvent) => {
          this.zone.run(() => {
            try {
              const w = JSON.parse(event.data) as OrderAnalytics;
              this.connected.set(true);
              this.windows.update((current) => {
                const others = current.filter((x) => x.windowStart !== w.windowStart);
                return [w, ...others].sort((a, b) => b.windowStart - a.windowStart).slice(0, 20);
              });
            } catch (e) {
              console.error('Message analytics invalide', e);
            }
          });
        });
        this.eventSource.addEventListener('summary', (event: MessageEvent) => {
          this.zone.run(() => {
            try {
              this.summary.set(JSON.parse(event.data) as AnalyticsSummary);
            } catch (e) {
              console.error('Message summary invalide', e);
            }
          });
        });
      } catch (e) {
        console.error('Impossible de se connecter au flux SSE', e);
        this.connected.set(false);
      }
    });
  }
}
