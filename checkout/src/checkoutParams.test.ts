import assert from 'node:assert/strict';
import test from 'node:test';

import { buildAppReturnUrl, readCheckoutParams } from './checkoutParams.ts';

test(
  'reads the checkout query the store page builds',
  () => {
    const search = new URLSearchParams({
      order_id: 'order_123',
      amount: '9900',
      currency: 'INR',
      key_id: 'rzp_test_key',
      category: 'NIFTY50',
    }).toString();

    assert.deepEqual(
      readCheckoutParams(`?${search}`),
      {
        keyId: 'rzp_test_key',
        orderId: 'order_123',
        amount: 9900,
        currency: 'INR',
        category: 'NIFTY50',
      },
    );
  },
);

test(
  'still reads the camelCase query names',
  () => {
    const search = new URLSearchParams({
      orderId: 'order_456',
      amount: '9900',
      currency: 'INR',
      keyId: 'rzp_live_key',
      category: 'NASDAQ100',
    }).toString();

    assert.deepEqual(
      readCheckoutParams(`?${search}`),
      {
        keyId: 'rzp_live_key',
        orderId: 'order_456',
        amount: 9900,
        currency: 'INR',
        category: 'NASDAQ100',
      },
    );
  },
);

test(
  'ignores app_url when the store passes it',
  () => {
    const search = new URLSearchParams({
      order_id: 'order_789',
      amount: '9900',
      currency: 'INR',
      key_id: 'rzp_test_key',
      category: 'NIFTY50',
      app_url: 'http://localhost:5173',
    }).toString();

    assert.deepEqual(
      readCheckoutParams(`?${search}`),
      {
        keyId: 'rzp_test_key',
        orderId: 'order_789',
        amount: 9900,
        currency: 'INR',
        category: 'NIFTY50',
      },
    );
  },
);

test(
  'rejects a link that is missing a required field',
  () => {
    assert.equal(
      readCheckoutParams('?category=NIFTY50'),
      null,
    );
  },
);

test('only sends payment details to the configured destination', () => {
  const params = new URLSearchParams({
    app_url: 'https://untrusted.example',
    appUrl: 'malformed',
    razorpay_payment_id: 'pay_1',
    razorpay_order_id: 'order_1',
    razorpay_signature: 'sig+&= value',
    unrelated: 'discard',
  });

  const url = buildAppReturnUrl(params, 'https://app.example/briefings?locale=en', false);
  assert.ok(url);
  assert.equal(url.origin, 'https://app.example');
  assert.equal(url.pathname, '/briefings');
  assert.deepEqual(Object.fromEntries(url.searchParams), {
    locale: 'en',
    razorpay_payment_id: 'pay_1',
    razorpay_order_id: 'order_1',
    razorpay_signature: 'sig+&= value',
  });
});

test('invalid production configuration fails without throwing', () => {
  const params = new URLSearchParams('app_url=https://untrusted.example');
  for (const destination of [
    undefined, '', 'not a URL', '//app.example', 'javascript:alert(1)',
    'http://localhost:5173', 'https://user:password@app.example',
  ]) {
    assert.equal(buildAppReturnUrl(params, destination, false), null, destination);
  }
});

test('development permits HTTP only on loopback', () => {
  const params = new URLSearchParams();
  assert.equal(buildAppReturnUrl(params, undefined, true)?.origin, 'http://localhost:5173');
  assert.equal(buildAppReturnUrl(params, 'http://127.0.0.1:5173', true)?.origin,
    'http://127.0.0.1:5173');
  assert.equal(buildAppReturnUrl(params, 'http://app.example', true), null);
});
