import { test } from 'node:test'
import assert from 'node:assert/strict'
import { categoryTotals, reportDate } from '../src/reportData.ts'

const products = [
  { id: 1, version: 0, name: 'Parafuso', category: 'Ferragens', quantity: 97, updatedAt: '2026-02-01', history: [
    { author: 'Admin', at: '2026-02-01T02:30:00Z', changes: ['Entrada de 10 unidade(s): 90 → 100'] },
    { author: 'Admin', at: '2026-02-01T03:30:00Z', changes: ['Saída de 3 unidade(s): 100 → 97'] },
    { author: 'Admin', at: '2026-01-01T02:00:00Z', changes: ['Entrada de 2 unidade(s): 88 → 90'] },
    { author: 'Admin', at: '2026-01-12T12:00:00Z', changes: ['Produto cadastrado com 50 unidade(s).', 'Quantidade: 50 → 90', 'Nome: Entrada de 50 unidade(s): → Outro'] },
  ] },
  { id: 2, version: 0, name: 'Tinta', category: 'Pintura', quantity: 1000, updatedAt: '2026-01-01', history: [
    { author: 'Admin', at: '2026-01-10T12:00:00Z', changes: ['Entrada de 7 unidade(s): 0 → 7', 'Saída de 2 unidade(s): 7 → 5'] },
  ] },
  { id: 3, version: 0, name: 'Prego', category: 'Ferragens', quantity: 0, updatedAt: '2026-01-01' },
]

test('pizza conta produtos e inclui produtos sem estoque', () => {
  assert.deepEqual(categoryTotals(products), [{ name: 'Ferragens', count: 2 }, { name: 'Pintura', count: 1 }])
  assert.deepEqual(categoryTotals([]), [])
  assert.deepEqual(categoryTotals([], ['Fresamento']), [{ name: 'Fresamento', count: 0 }])
  assert.deepEqual(categoryTotals([{ category: 'Sem categoria' }], ['Fresamento']), [
    { name: 'Sem categoria', count: 1 }, { name: 'Fresamento', count: 0 },
  ])
})
test('agrupa datas no horário de São Paulo', () => {
  assert.deepEqual(reportDate('2026-02-01T02:30:00Z'), { year: 2026, month: 0 })
  assert.equal(reportDate('invalid'), null)
})
