import { useEffect, useId, useRef } from 'react'
import { ArrowUpRight, LoaderCircle, Plus, X } from 'lucide-react'
import { orderLabels, productLabels } from './utils.js'

export function IconButton({ label, icon: Icon, onClick, disabled = false }) {
  return <button className="icon-button" type="button" aria-label={label} title={label} onClick={onClick} disabled={disabled}><Icon size={16} strokeWidth={1.6} /></button>
}

export function PrimaryButton({ children, onClick, icon: Icon = Plus, disabled = false }) {
  return <button className="button button-primary" type="button" onClick={onClick} disabled={disabled}><Icon size={16} strokeWidth={1.7} />{children}</button>
}

export function Status({ value }) {
  const label = orderLabels[value] || productLabels[value] || value || '—'
  const tone = ['ACTIVEE', 'DISPONIBLE', 'LIVREE'].includes(value) ? 'positive'
    : ['ABANDONNEE', 'ABANDON', 'RUPTURE'].includes(value) ? 'muted'
      : ['EN_PREPARATION', 'PRODUCTION', 'EXPEDIEE'].includes(value) ? 'progress' : 'neutral'
  return <span className={`status status-${tone}`}><span className="status-dot" />{label}</span>
}

export function Empty({ title, description, action }) {
  return <div className="empty"><div className="empty-mark" aria-hidden="true"><span /><span /><span /></div><strong>{title}</strong><p>{description}</p>{action}</div>
}

export function SectionHead({ title, subtitle, action }) {
  return <div className="section-head"><div><h2>{title}</h2>{subtitle && <p>{subtitle}</p>}</div>{action}</div>
}

export function TextLink({ children, onClick }) {
  return <button className="text-link" type="button" onClick={onClick}>{children}<ArrowUpRight size={14} strokeWidth={1.7} /></button>
}

export function Modal({ title, description, onClose, children }) {
  const ref = useRef(null)
  const titleId = useId()
  useEffect(() => {
    const dialog = ref.current
    if (dialog && !dialog.open) dialog.showModal()
    return () => { if (dialog?.open) dialog.close() }
  }, [])
  return <dialog ref={ref} className="modal" aria-labelledby={titleId} onCancel={(event) => { event.preventDefault(); onClose() }}>
    <div className="modal-head"><div><h2 id={titleId}>{title}</h2>{description && <p>{description}</p>}</div><IconButton label="Fermer" icon={X} onClick={onClose} /></div>
    {children}
  </dialog>
}

export function FormActions({ onClose, busy, disabled = false, label = 'Enregistrer' }) {
  return <div className="form-actions"><button type="button" className="button button-secondary" onClick={onClose} disabled={busy}>Annuler</button><button className="button button-primary" type="submit" disabled={busy || disabled}>{busy && <LoaderCircle className="spin" size={15} />}{busy ? 'Envoi…' : label}</button></div>
}

export function Field({ label, children, hint, wide = false }) {
  return <label className={`field ${wide ? 'field-wide' : ''}`}><span>{label}</span>{children}{hint && <small>{hint}</small>}</label>
}
