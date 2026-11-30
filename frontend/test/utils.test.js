import test from 'node:test'
import assert from 'node:assert/strict'
import { lineTotal, orderTotal, transitions } from '../src/utils.js'

test('estimates each discounted line with two decimals', () => {
  const products = [{ id: 'a', price: 199.99 }, { id: 'b', price: 10 }]
  const lines = [{ productId: 'a', quantity: 2, discount: 10 }, { productId: 'b', quantity: 3, discount: 0 }]
  assert.equal(orderTotal(lines, products), 389.98)
})

test('does not include a line whose product is not selected', () => {
  assert.equal(orderTotal([{ productId: '', quantity: 1, discount: 0 }], []), 0)
})

test('rounds half-cent discounts like the order service', () => {
  assert.equal(orderTotal([{ productId: 'a', quantity: 1, discount: 50 }], [{ id: 'a', price: 1.15 }]), 0.58)
  assert.equal(lineTotal(1.15, 1, 50), 0.58)
})

test('only offers valid order status transitions', () => {
  assert.deepEqual(transitions.CREEE, ['ACTIVEE', 'ABANDONNEE'])
  assert.deepEqual(transitions.EXPEDIEE, ['LIVREE'])
  assert.deepEqual(transitions.LIVREE, [])
  assert.deepEqual(transitions.ABANDONNEE, [])
})
