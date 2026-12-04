export interface CheckoutParams {
  keyId: string;
  orderId: string;
  amount: number;
  currency: string;
  category: string;
}

function firstParam(
  params: URLSearchParams,
  names: string[],
): string | null {
  for (const name of names) {
    const value = params.get(name);

    if (value) {
      return value;
    }
  }

  return null;
}

export function readCheckoutParams(
  search: string,
): CheckoutParams | null {
  const params = new URLSearchParams(search);

  const keyId = firstParam(params, [
    'key_id',
    'keyId',
  ]);

  const orderId = firstParam(params, [
    'order_id',
    'orderId',
  ]);

  const amountValue = firstParam(params, [
    'amount',
  ]);

  const currency = firstParam(params, [
    'currency',
  ]);

  const category = params.get('category');

  const amount = Number(amountValue);

  if (
    !keyId ||
    !orderId ||
    !currency ||
    !category ||
    !Number.isFinite(amount) ||
    amount <= 0
  ) {
    return null;
  }

  return {
    keyId,
    orderId,
    amount,
    currency,
    category,
  };
}

export function buildAppReturnUrl(
  paymentParams: URLSearchParams,
  configuredUrl = import.meta.env?.VITE_APP_BASE_URL,
  development = import.meta.env?.DEV === true,
): URL | null {
  const destination = configuredUrl ?? (development ? 'http://localhost:5173' : '');
  let url: URL;
  try {
    url = new URL(destination);
  } catch {
    return null;
  }

  if (url.username || url.password) {
    return null;
  }

  const loopback = ['localhost', '127.0.0.1', '[::1]'].includes(url.hostname);
  if (url.protocol !== 'https:' && !(development && loopback && url.protocol === 'http:')) {
    return null;
  }

  for (const name of ['razorpay_payment_id', 'razorpay_order_id', 'razorpay_signature']) {
    url.searchParams.delete(name);
    const value = paymentParams.get(name);
    if (value) {
      url.searchParams.set(name, value);
    }
  }

  return url;
}
