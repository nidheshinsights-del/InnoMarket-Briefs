import {
  apiRequest,
} from './client';

export type Category =
  | 'NIFTY50'
  | 'NASDAQ100';

export interface CheckoutResponse {
  keyId: string;
  orderId: string;
  amount: number;
  currency: string;
  category: Category;
}

export interface Transaction {
  transactionId: string;
  category: string;
  amount: number;
  currency: string;
  paymentMethod: string;
  status: string;
  razorpayPaymentId: string;
  createdAt: string;
}

export async function createCheckout(
  category: Category,
): Promise<CheckoutResponse> {
  return apiRequest<CheckoutResponse>(
    '/api/payments/checkout',
    {
      method: 'POST',
      body: JSON.stringify({
        category,
      }),
    },
  );
}

export async function confirmPayment(input: {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}): Promise<void> {
  await apiRequest<void>(
    '/api/payments/confirm',
    {
      method: 'POST',
      body: JSON.stringify(input),
    },
  );
}

export async function getTransactions(): Promise<
  Transaction[]
> {
  return apiRequest<Transaction[]>(
    '/api/transactions',
    {
      method: 'GET',
    },
  );
}