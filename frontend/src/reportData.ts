const localDate = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo', year: 'numeric', month: '2-digit' })
export function reportDate(at: string) {
  const date = new Date(at)
  if (!Number.isFinite(date.getTime())) return null
  const parts = localDate.formatToParts(date)
  return { year: Number(parts.find(part => part.type === 'year')?.value), month: Number(parts.find(part => part.type === 'month')?.value) - 1 }
}

export function categoryTotals(products: { category: string }[], categories: string[] = []) {
  const totals = new Map(categories.map(name => [name, 0]))
  for (const product of products) totals.set(product.category, (totals.get(product.category) ?? 0) + 1)
  return [...totals].map(([name, count]) => ({ name, count })).sort((a, b) => b.count - a.count || a.name.localeCompare(b.name, 'pt-BR'))
}
