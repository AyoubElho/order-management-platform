import { useCallback, useEffect, useRef, useState } from 'react'
import { Activity as ActivityIcon, Boxes, CircleHelp, ClipboardList, LayoutDashboard, Menu, Package, RefreshCw, UsersRound, X } from 'lucide-react'
import { Modal } from './components.jsx'
import { CategoryForm, CustomerForm, OrderForm, ProductForm } from './forms.jsx'
import { Activity, Catalog, Customers, OrderDetails, Orders, Overview } from './pages.jsx'
import { request } from './api.js'
import { auth } from './auth.js'
import { nextActionLabels, shortId, time } from './utils.js'

const endpoints = { customers: '/customers', categories: '/categories', products: '/products', orders: '/orders', analytics: '/analytics/orders' }
const resourceLabels = { customers: 'clients', categories: 'catégories', products: 'produits', orders: 'commandes', analytics: 'statistiques' }
const pages = [
  { id: 'overview', label: 'Vue d’ensemble', icon: LayoutDashboard },
  { id: 'orders', label: 'Commandes', icon: ClipboardList },
  { id: 'customers', label: 'Clients', icon: UsersRound },
  { id: 'catalog', label: 'Catalogue', icon: Package },
  { id: 'activity', label: 'Activité en temps réel', icon: ActivityIcon },
]

export default function App() {
  const initialPage = window.location.hash.slice(1)
  const [page, setPage] = useState(pages.some((p) => p.id === initialPage) ? initialPage : 'overview')
  const [data, setData] = useState(Object.fromEntries(Object.keys(endpoints).map((key) => [key, null])))
  const [errors, setErrors] = useState({})
  const [loading, setLoading] = useState(true)
  const [syncedAt, setSyncedAt] = useState(null)
  const [modal, setModal] = useState(null)
  const [modalError, setModalError] = useState('')
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [search, setSearch] = useState('')
  const [menuOpen, setMenuOpen] = useState(false)
  const inFlight = useRef(false)

  const refresh = useCallback(async () => {
    if (inFlight.current) return
    inFlight.current = true
    const entries = Object.entries(endpoints)
    const results = await Promise.allSettled(entries.map(([, path]) => request(path)))
    inFlight.current = false
    const nextErrors = {}
    const successes = {}
    results.forEach((result, index) => {
      const key = entries[index][0]
      if (result.status === 'fulfilled') successes[key] = result.value
      else nextErrors[key] = result.reason.message
    })
    setData((previous) => ({ ...previous, ...successes }))
    setErrors(nextErrors)
    setLoading(false)
    if (Object.keys(successes).length) setSyncedAt(new Date())
  }, [])

  useEffect(() => {
    refresh()
    const interval = setInterval(refresh, 5000)
    return () => clearInterval(interval)
  }, [refresh])

  useEffect(() => {
    if (!notice) return undefined
    const timer = setTimeout(() => setNotice(''), 5500)
    return () => clearTimeout(timer)
  }, [notice])

  const go = (next) => { setPage(next); setSearch(''); setMenuOpen(false); window.location.hash = next }
  useEffect(() => {
    const onHash = () => {
      const next = window.location.hash.slice(1)
      if (pages.some((p) => p.id === next)) { setPage(next); setSearch('') }
    }
    window.addEventListener('hashchange', onHash)
    return () => window.removeEventListener('hashchange', onHash)
  }, [])

  const open = (kind, item = null) => { setModalError(''); setModal({ kind, item }) }
  const close = () => { if (!busy) { setModal(null); setModalError('') } }
  const mutate = async (path, method, body, message) => {
    setBusy(true)
    setModalError('')
    try {
      await request(path, { method, body })
      setModal(null)
      setNotice(message || 'Enregistré. La liste se met à jour dans quelques instants.')
      setTimeout(refresh, 1200)
    } catch (error) {
      if (modal) setModalError(error.message)
      else setNotice(error.message)
    } finally { setBusy(false) }
  }
  const save = (body) => {
    const { kind, item } = modal
    const paths = { customer: '/customers', category: '/categories', product: '/products', order: '/orders' }
    mutate(`${paths[kind]}${item ? `/${item.id}` : ''}`, item ? 'PUT' : 'POST', body,
      kind === 'order' ? 'Commande créée. Elle apparaîtra sous peu avec le statut « Créée ».' : undefined)
  }
  const remove = (kind, item) => {
    if (window.confirm(`Supprimer ${kind === 'customer' ? 'le client' : 'le produit'} « ${item.name} » ?`)) {
      mutate(`/${kind === 'customer' ? 'customers' : 'products'}/${item.id}`, 'DELETE')
    }
  }
  const changeStatus = (order, status) => {
    if (status === 'ABANDONNEE' && !window.confirm('Abandonner cette commande ?')) return
    mutate(`/orders/${order.id}/status`, 'PATCH', { status }, `Action « ${nextActionLabels[status]} » enregistrée. La liste se met à jour sous peu.`)
  }
  const liveOrder = modal?.kind === 'orderDetails' ? (data.orders || []).find((o) => o.id === modal.item.id) || modal.item : null
  const failed = Object.keys(errors)
  const sessionProblem = Object.values(errors).some((message) => message.toLowerCase().includes('session'))
  const pageName = pages.find((item) => item.id === page)?.label || 'Vue d’ensemble'
  const pageProps = { data, errors, go, open, remove, search, setSearch, loading }
  const missingKey = page === 'orders' ? 'orders' : page === 'customers' ? 'customers' : page === 'catalog' ? 'products' : page === 'activity' ? 'analytics' : null

  return <div className="app-shell">
    <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
      <div className="brand"><span className="brand-mark"><Boxes size={19} strokeWidth={1.7} /></span><span><strong>Order Management</strong><small>Espace opérations</small></span><button className="mobile-close" type="button" aria-label="Fermer le menu" onClick={() => setMenuOpen(false)}><X size={19} /></button></div>
      <div className="sidebar-label">Espace de travail</div>
      <nav aria-label="Navigation principale" className="navigation">{pages.map(({ id, label, icon: Icon }) => <button type="button" key={id} className={`nav-item ${page === id ? 'active' : ''}`} onClick={() => go(id)} aria-current={page === id ? 'page' : undefined}><Icon size={17} strokeWidth={1.6} /><span>{label}</span>{page === id && <span className="nav-active-mark" />}</button>)}</nav>
      <div className="sidebar-bottom"><div className="sidebar-divider" /><div className="workspace-note"><span className="workspace-icon"><CircleHelp size={16} /></span><div><strong>Besoin d’un repère ?</strong><p>Les données se synchronisent automatiquement</p></div></div><div className="sidebar-meta"><span>{auth.tokenParsed?.preferred_username || 'Compte connecté'}</span><button className="logout-button" type="button" onClick={() => auth.logout({ redirectUri: window.location.origin + '/' })}>Se déconnecter</button></div></div>
    </aside>
    {menuOpen && <button className="mobile-scrim" type="button" aria-label="Fermer le menu" onClick={() => setMenuOpen(false)} />}
    <div className="main-shell"><header className="topbar"><div className="topbar-left"><button className="mobile-menu" type="button" aria-label="Ouvrir le menu" onClick={() => setMenuOpen(true)}><Menu size={20} /></button><span className="topbar-location">Espace opérations</span><span className="topbar-separator">/</span><strong>{pageName}</strong></div><div className="topbar-right"><span className={`connection ${failed.length ? 'connection-warning' : ''}`}><span />{loading ? 'Connexion…' : failed.length === Object.keys(endpoints).length ? 'Connexion indisponible' : failed.length ? 'Connexion partielle' : 'Données disponibles'}</span><button className="refresh-button" type="button" onClick={refresh} aria-label="Actualiser les données" title="Actualiser"><RefreshCw size={16} strokeWidth={1.6} /></button></div></header>
      <main className="main-content"><div className="content-wrap">
        {failed.length > 0 && <div className="connection-banner" role="status"><strong>{sessionProblem ? 'Session expirée' : 'Certains services sont indisponibles'}</strong><span>{sessionProblem ? 'Reconnectez-vous pour continuer.' : `${failed.map((key) => resourceLabels[key]).join(', ')} · Vérifiez la Gateway et les services concernés${syncedAt ? ' ; les dernières données reçues peuvent rester affichées' : ''}`}</span><button type="button" onClick={sessionProblem ? () => auth.login() : refresh}>{sessionProblem ? 'Se reconnecter' : 'Réessayer'}</button></div>}
        {missingKey && data[missingKey] === null ? <div className="unavailable panel"><strong>{loading ? 'Chargement des données' : 'Données indisponibles'}</strong><p>{loading ? 'Connexion aux services en cours' : 'Vérifiez la Gateway et le service concerné, puis réessayez'}</p>{!loading && <button type="button" className="button button-secondary" onClick={refresh}>Réessayer</button>}</div> : <>
          {page === 'overview' && <Overview {...pageProps} />}
          {page === 'orders' && <Orders {...pageProps} />}
          {page === 'customers' && <Customers {...pageProps} />}
          {page === 'catalog' && <Catalog {...pageProps} />}
          {page === 'activity' && <Activity {...pageProps} />}
        </>}
        <footer className="page-footer"><span>Order Management Platform</span><span>{syncedAt ? `Dernière synchronisation ${time(syncedAt)}` : 'En attente de synchronisation'} <span className="footer-dot">·</span> Actualisation toutes les 5 s</span></footer>
      </div></main>
    </div>
    {notice && <div className="toast" role="status">{notice}<button type="button" aria-label="Fermer la notification" onClick={() => setNotice('')}><X size={15} /></button></div>}
    {modal && <Modal title={modal.kind === 'orderDetails' ? `Commande #${shortId(modal.item.id)}` : modal.kind === 'order' ? 'Nouvelle commande' : `${modal.item ? 'Modifier' : 'Ajouter'} ${modal.kind === 'customer' ? 'un client' : modal.kind === 'category' ? 'une catégorie' : 'un produit'}`} description={modal.kind === 'orderDetails' ? 'Détails et progression de la commande' : modal.kind === 'order' ? 'Renseignez la livraison et les articles' : 'Renseignez les informations ci-dessous'} onClose={close}>
      {modalError && <div className="modal-error" role="alert">{modalError}</div>}
      {modal.kind === 'customer' && <CustomerForm item={modal.item} save={save} close={close} busy={busy} />}
      {modal.kind === 'category' && <CategoryForm item={modal.item} save={save} close={close} busy={busy} />}
      {modal.kind === 'product' && <ProductForm item={modal.item} categories={data.categories || []} save={save} close={close} busy={busy} />}
      {modal.kind === 'order' && <OrderForm customers={data.customers || []} products={data.products || []} save={save} close={close} busy={busy} />}
      {modal.kind === 'orderDetails' && <OrderDetails order={liveOrder} customers={data.customers || []} products={data.products || []} changeStatus={changeStatus} busy={busy} />}
    </Modal>}
  </div>
}
