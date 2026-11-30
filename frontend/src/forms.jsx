import { useState } from 'react'
import { Plus, Trash2 } from 'lucide-react'
import { Field, FormActions, IconButton } from './components.jsx'
import { money, orderTotal, productLabels } from './utils.js'

export function CustomerForm({ item, save, close, busy }) {
  const [form, setForm] = useState({ name: item?.name || '', address: item?.address || '', email: item?.email || '', phone: item?.phone || '' })
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.value })
  return <form onSubmit={(event) => { event.preventDefault(); save(form) }}><div className="form-grid">
    <Field label="Nom complet" wide><input required maxLength={255} value={form.name} onChange={set('name')} autoFocus /></Field>
    <Field label="Adresse e-mail"><input required type="email" maxLength={255} value={form.email} onChange={set('email')} /></Field>
    <Field label="Téléphone"><input required type="tel" maxLength={30} value={form.phone} onChange={set('phone')} /></Field>
    <Field label="Adresse" wide><input required maxLength={255} value={form.address} onChange={set('address')} /></Field>
  </div><FormActions onClose={close} busy={busy} label={item ? 'Enregistrer' : 'Ajouter le client'} /></form>
}

export function CategoryForm({ item, save, close, busy }) {
  const [form, setForm] = useState({ name: item?.name || '', description: item?.description || '' })
  return <form onSubmit={(event) => { event.preventDefault(); save(form) }}><div className="form-grid">
    <Field label="Nom de la catégorie" wide><input required maxLength={255} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} autoFocus /></Field>
    <Field label="Description" wide><textarea required maxLength={255} rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
  </div><FormActions onClose={close} busy={busy} label={item ? 'Enregistrer' : 'Ajouter la catégorie'} /></form>
}

export function ProductForm({ item, categories, save, close, busy }) {
  const [form, setForm] = useState({ name: item?.name || '', categoryId: item?.categoryId || '', price: item?.price ?? '', quantity: item?.quantity ?? '', status: item?.status || 'DISPONIBLE' })
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.value })
  return <form onSubmit={(event) => { event.preventDefault(); save({ ...form, price: Number(form.price), quantity: Number(form.quantity) }) }}><div className="form-grid">
    <Field label="Nom du produit" wide><input required maxLength={255} value={form.name} onChange={set('name')} autoFocus /></Field>
    <Field label="Catégorie" wide><select required value={form.categoryId} onChange={set('categoryId')}><option value="">Sélectionner une catégorie</option>{categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
    <Field label="Prix unitaire"><input required type="number" min="0" max="999999999999.99" step="0.01" value={form.price} onChange={set('price')} /></Field>
    <Field label="Quantité en stock"><input required type="number" min="0" max="2147483647" step="1" value={form.quantity} onChange={set('quantity')} /></Field>
    <Field label="État" wide><select value={form.status} onChange={set('status')}>{Object.entries(productLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></Field>
    {!categories.length && <div className="form-note field-wide">Ajoutez une catégorie avant de créer un produit</div>}
  </div><FormActions onClose={close} busy={busy} disabled={!categories.length} label={item ? 'Enregistrer' : 'Ajouter le produit'} /></form>
}

const newLine = () => ({ productId: '', quantity: '1', discount: '0' })
export function OrderForm({ customers, products, save, close, busy }) {
  const [customerId, setCustomerId] = useState('')
  const [deliveryAddress, setDeliveryAddress] = useState('')
  const [lines, setLines] = useState([newLine()])
  const [error, setError] = useState('')
  const available = products.filter((p) => p.status === 'DISPONIBLE' && p.quantity > 0)
  const updateLine = (index, key, value) => setLines(lines.map((line, i) => i === index ? { ...line, [key]: value } : line))
  const submit = (event) => {
    event.preventDefault()
    if (new Set(lines.map((line) => line.productId)).size !== lines.length) { setError('Chaque produit ne peut apparaître qu’une fois'); return }
    if (lines.some((line) => Number(line.quantity) > (available.find((p) => p.id === line.productId)?.quantity || 0))) { setError('La quantité demandée dépasse le stock affiché'); return }
    setError('')
    save({ customerId, deliveryAddress, lines: lines.map((line) => ({ productId: line.productId, quantity: Number(line.quantity), discount: Number(line.discount) })) })
  }
  return <form onSubmit={submit}><div className="form-grid">
    <Field label="Client" wide><select required value={customerId} onChange={(e) => setCustomerId(e.target.value)} autoFocus><option value="">Sélectionner un client</option>{customers.map((c) => <option key={c.id} value={c.id}>{c.name} · {c.email}</option>)}</select></Field>
    <Field label="Adresse de livraison" wide><input required maxLength={255} value={deliveryAddress} onChange={(e) => setDeliveryAddress(e.target.value)} /></Field>
    <div className="field-wide order-form-heading"><strong>Articles</strong><span>Prix du catalogue au moment de la commande</span></div>
    {lines.map((line, index) => <div className="order-line-form field-wide" key={index}><Field label={`Produit ${index + 1}`}><select required value={line.productId} onChange={(e) => updateLine(index, 'productId', e.target.value)}><option value="">Sélectionner</option>{available.map((p) => <option key={p.id} value={p.id}>{p.name} · {money(p.price)} · stock {p.quantity}</option>)}</select></Field><Field label="Quantité"><input required type="number" min="1" max="100000" step="1" value={line.quantity} onChange={(e) => updateLine(index, 'quantity', e.target.value)} /></Field><Field label="Remise %"><input required type="number" min="0" max="100" step="0.01" value={line.discount} onChange={(e) => updateLine(index, 'discount', e.target.value)} /></Field>{lines.length > 1 && <IconButton label={`Retirer le produit ${index + 1}`} icon={Trash2} onClick={() => setLines(lines.filter((_, i) => i !== index))} />}</div>)}
    <button className="add-line field-wide" type="button" onClick={() => setLines([...lines, newLine()])} disabled={lines.length >= 100}><Plus size={15} /> Ajouter un article</button>
    <div className="estimate field-wide"><span>Total estimé</span><strong className="number">{money(orderTotal(lines, products))}</strong></div>
    {(!customers.length || !available.length) && <div className="form-note field-wide">Un client et un produit disponible en stock sont nécessaires</div>}
    {error && <div className="form-error field-wide" role="alert">{error}</div>}
  </div><FormActions onClose={close} busy={busy} disabled={!customers.length || !available.length} label="Créer la commande" /></form>
}
