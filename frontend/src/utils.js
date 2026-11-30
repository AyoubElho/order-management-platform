export const orderLabels = {
  CREEE: 'Créée', ACTIVEE: 'Activée', ABANDONNEE: 'Abandonnée',
  EN_PREPARATION: 'En préparation', EXPEDIEE: 'Expédiée', LIVREE: 'Livrée',
}
export const productLabels = {
  DISPONIBLE: 'Disponible', RUPTURE: 'Rupture', PRODUCTION: 'En production', ABANDON: 'Abandonné',
}
export const transitions = {
  CREEE: ['ACTIVEE', 'ABANDONNEE'],
  ACTIVEE: ['EN_PREPARATION', 'ABANDONNEE'],
  EN_PREPARATION: ['EXPEDIEE', 'ABANDONNEE'],
  EXPEDIEE: ['LIVREE'],
  LIVREE: [], ABANDONNEE: [],
}
export const nextActionLabels = {
  ACTIVEE: 'Activer', EN_PREPARATION: 'Préparer', EXPEDIEE: 'Expédier',
  LIVREE: 'Marquer livrée', ABANDONNEE: 'Abandonner',
}
const numberFormat = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const dateFormat = new Intl.DateTimeFormat('fr-FR', { day: '2-digit', month: 'short', year: 'numeric' })
const timeFormat = new Intl.DateTimeFormat('fr-FR', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
export const money = (value) => numberFormat.format(Number(value || 0))
export const date = (value) => value ? dateFormat.format(new Date(value)) : '—'
export const time = (value) => value ? timeFormat.format(new Date(value)) : '—'
export const shortId = (id) => id ? id.slice(0, 8).toUpperCase() : '—'
const lineCents = (price, quantity, discount) => {
  const numerator = BigInt(Math.round(Number(price) * 100)) * BigInt(quantity) * BigInt(10000 - Math.round(discount * 100))
  return (numerator + 5000n) / 10000n
}
// shortcut: display totals beyond JavaScript's safe integer range may lose cents; use decimal strings for large orders.
export const lineTotal = (price, quantity, discount) => Number(lineCents(price, Number(quantity), Number(discount || 0))) / 100
export const orderTotal = (lines, products) => {
  const cents = lines.reduce((sum, line) => {
    const product = products.find((item) => item.id === line.productId)
    const quantity = Number(line.quantity)
    const discount = Number(line.discount || 0)
    if (!product || !Number.isInteger(quantity) || quantity < 1 || !Number.isFinite(discount) || discount < 0 || discount > 100) return sum
    return sum + lineCents(product.price, quantity, discount)
  }, 0n)
  return Number(cents) / 100
}
