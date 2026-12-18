import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { APP_CONFIG } from '../config';
import {
  AnalyticsSummary,
  Category,
  CreateOrderPayload,
  Customer,
  Order,
  OrderAnalytics,
  OrderStatus,
  Product,
} from '../models';

/**
 * Client REST de l'application : tous les appels passent par la Gateway (port 8080).
 * Les endpoints /api/analytics/** sont publics, les autres exigent un JWT Keycloak.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = APP_CONFIG.apiUrl;

  // ---------------- Customers ----------------
  getCustomers(): Observable<Customer[]> {
    return this.http.get<Customer[]>(`${this.base}/api/customers`);
  }

  createCustomer(customer: Omit<Customer, 'id'>): Observable<Customer> {
    return this.http.post<Customer>(`${this.base}/api/customers`, customer);
  }

  updateCustomer(id: string, customer: Omit<Customer, 'id'>): Observable<Customer> {
    return this.http.put<Customer>(`${this.base}/api/customers/${id}`, customer);
  }

  deleteCustomer(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/api/customers/${id}`);
  }

  // ---------------- Categories ----------------
  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.base}/api/categories`);
  }

  createCategory(category: Omit<Category, 'id'>): Observable<Category> {
    return this.http.post<Category>(`${this.base}/api/categories`, category);
  }

  updateCategory(id: string, category: Omit<Category, 'id'>): Observable<Category> {
    return this.http.put<Category>(`${this.base}/api/categories/${id}`, category);
  }

  deleteCategory(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/api/categories/${id}`);
  }

  // ---------------- Products ----------------
  getProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.base}/api/products`);
  }

  createProduct(product: Omit<Product, 'id' | 'categoryName'>): Observable<Product> {
    return this.http.post<Product>(`${this.base}/api/products`, product);
  }

  updateProduct(id: string, product: Omit<Product, 'id' | 'categoryName'>): Observable<Product> {
    return this.http.put<Product>(`${this.base}/api/products/${id}`, product);
  }

  deleteProduct(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/api/products/${id}`);
  }

  // ---------------- Orders ----------------
  getOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.base}/api/orders`);
  }

  createOrder(payload: CreateOrderPayload): Observable<Order> {
    return this.http.post<Order>(`${this.base}/api/orders`, payload);
  }

  updateOrderStatus(id: string, status: OrderStatus): Observable<Order> {
    return this.http.put<Order>(`${this.base}/api/orders/${id}/status`, { status });
  }

  // ---------------- Analytics (public) ----------------
  getAnalyticsLatest(limit = 20): Observable<OrderAnalytics[]> {
    return this.http.get<OrderAnalytics[]>(`${this.base}/api/analytics/latest?limit=${limit}`);
  }

  getAnalyticsSummary(): Observable<AnalyticsSummary> {
    return this.http.get<AnalyticsSummary>(`${this.base}/api/analytics/summary`);
  }

  analyticsStreamUrl(): string {
    return `${this.base}/api/analytics/stream`;
  }
}
