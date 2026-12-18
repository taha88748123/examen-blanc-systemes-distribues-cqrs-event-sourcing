import { Routes } from '@angular/router';
import { authGuard } from './services/auth.guard';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { CustomersComponent } from './pages/customers/customers.component';
import { CategoriesComponent } from './pages/categories/categories.component';
import { ProductsComponent } from './pages/products/products.component';
import { OrdersComponent } from './pages/orders/orders.component';
import { AnalyticsComponent } from './pages/analytics/analytics.component';

export const routes: Routes = [
  { path: '', component: DashboardComponent, title: 'Accueil - Examen SD' },
  { path: 'customers', component: CustomersComponent, canActivate: [authGuard], title: 'Clients' },
  { path: 'categories', component: CategoriesComponent, canActivate: [authGuard], title: 'Categories' },
  { path: 'products', component: ProductsComponent, canActivate: [authGuard], title: 'Produits' },
  { path: 'orders', component: OrdersComponent, canActivate: [authGuard], title: 'Commandes' },
  { path: 'analytics', component: AnalyticsComponent, title: 'Analytics temps reel' },
  { path: '**', redirectTo: '' },
];
