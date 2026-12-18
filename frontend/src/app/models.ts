export interface Customer {
  id: string;
  name: string;
  address: string;
  email: string;
  phone: string;
}

export interface Category {
  id: string;
  name: string;
  description: string;
}

export type ProductState = 'DISPONIBLE' | 'RUPTURE' | 'PRODUCTION' | 'ABANDON';

export interface Product {
  id: string;
  name: string;
  price: number;
  stockQuantity: number;
  state: ProductState;
  categoryId: string;
  categoryName?: string;
}

export type OrderStatus =
  | 'CREE'
  | 'ACTIVEE'
  | 'ABANDONNEE'
  | 'EN_PREPARATION'
  | 'EXPEDIEE'
  | 'LIVREE';

export interface OrderLine {
  id?: number;
  productId: string;
  productName?: string;
  quantity: number;
  unitPrice?: number;
  discount: number;
  lineTotal?: number;
}

export interface Order {
  id: string;
  customerId: string;
  customerName?: string;
  deliveryAddress: string;
  orderDate: string;
  deliveryDate: string;
  status: OrderStatus;
  totalAmount: number;
  lines: OrderLine[];
}

export interface CreateOrderLinePayload {
  productId: string;
  quantity: number;
  discount: number;
}

export interface CreateOrderPayload {
  customerId: string;
  deliveryAddress: string;
  deliveryDate?: string | null;
  lines: CreateOrderLinePayload[];
}

export interface OrderAnalytics {
  key: string;
  count: number;
  totalAmount: number;
  totalQuantity: number;
  windowStart: number;
  windowEnd: number;
  computedAt: number;
}

export interface AnalyticsSummary {
  totalOrders: number;
  totalAmount: number;
  totalQuantity: number;
  windowsCount: number;
  lastWindow: OrderAnalytics | null;
  updatedAt: number;
}

export const PRODUCT_STATES: ProductState[] = ['DISPONIBLE', 'RUPTURE', 'PRODUCTION', 'ABANDON'];

export const NEXT_ORDER_STATUSES: Record<OrderStatus, OrderStatus[]> = {
  CREE: ['ACTIVEE', 'ABANDONNEE'],
  ACTIVEE: ['EN_PREPARATION', 'ABANDONNEE'],
  EN_PREPARATION: ['EXPEDIEE', 'ABANDONNEE'],
  EXPEDIEE: ['LIVREE'],
  LIVREE: [],
  ABANDONNEE: [],
};
