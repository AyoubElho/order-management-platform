import { ArrowRight, ArrowUpRight, Box, Pencil, Plus, Trash2 } from 'lucide-react'
import { Empty, IconButton, PrimaryButton, SectionHead, Status, TextLink } from './components.jsx'
import { date, lineTotal, money, nextActionLabels, shortId, time, transitions } from './utils.js'

function PageIntro({ eyebrow, title, description, action }) {
  return <div className="page-intro"><div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1><p>{description}</p></div>{action}</div>
}

function Metric({ label, value, note, accent }) {
  return <div className={`metric ${accent ? 'metric-accent' : ''}`}><div className="metric-label">{label}</div><div className="metric-value">{value}</div><div className="metric-note">{note}</div></div>
}

function Chart({ windows }) {
  const items = (windows || []).slice(-12)
  if (!items.length) return <Empty title="Aucune activité pour le moment" description="Les commandes activées apparaîtront ici, par fenêtre de 5 secondes" />
  const max = Math.max(2, ...items.map((item) => item.count))
  const width = 720, left = 32, right = 12, top = 12, bottom = 48, height = 248
  const plotWidth = width - left - right, plotHeight = height - top - bottom
  const step = plotWidth / items.length
  const barWidth = Math.min(44, step * .48)
  return <div className="chart-wrap"><svg className="chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label={`Commandes activées, ${items.length} fenêtres non vides`}>
    {[0, .5, 1].map((fraction) => <g key={fraction}><line x1={left} x2={width - right} y1={top + plotHeight * fraction} y2={top + plotHeight * fraction} className="chart-grid" /><text x={left - 9} y={top + plotHeight * fraction + 4} textAnchor="end" className="chart-label">{Math.round(max * (1 - fraction))}</text></g>)}
    {items.map((item, index) => {
      const barHeight = Math.max(2, (item.count / max) * plotHeight)
      const x = left + step * index + (step - barWidth) / 2
      return <g key={item.start}><title>{`${time(item.start)} : ${item.count} commande(s), total ${money(item.total)}`}</title><rect className={index === items.length - 1 ? 'chart-bar chart-bar-current' : 'chart-bar'} x={x} y={top + plotHeight - barHeight} width={barWidth} height={barHeight} rx="3" /><text className="chart-label" textAnchor="middle" x={x + barWidth / 2} y={height - 19}>{time(item.start)}</text></g>
    })}
  </svg><div className="chart-foot"><span>Fenêtres de 5 secondes contenant une activation</span><span>Heure locale</span></div></div>
}

export function Overview({ data, errors, go, open, loading }) {
  const orders = data.orders || [], customers = data.customers || [], products = data.products || [], windows = data.analytics || []
  const pending = orders.filter((order) => ['CREEE', 'ACTIVEE', 'EN_PREPARATION', 'EXPEDIEE'].includes(order.status)).length
  const latest = [...orders].sort((a, b) => new Date(b.orderDate) - new Date(a.orderDate)).slice(0, 5)
  const lastWindow = windows.at(-1)
  return <>
    <PageIntro eyebrow="Espace opérations / Vue d’ensemble" title="Vue d’ensemble" description="Suivez vos commandes, votre catalogue et l’activité en temps réel" action={<PrimaryButton onClick={() => open('order')}>Nouvelle commande</PrimaryButton>} />
    <div className="overview-caption">En un regard</div>
    <div className="metric-grid">
      <Metric label="Commandes en cours" value={data.orders ? pending : '—'} note="En traitement ou en livraison" accent />
      <Metric label="Toutes les commandes" value={data.orders ? orders.length : '—'} note="Tous statuts confondus" />
      <Metric label="Clients" value={data.customers ? customers.length : '—'} note="Clients actifs" />
      <Metric label="Produits" value={data.products ? products.length : '—'} note="Dans le catalogue" />
    </div>
    <div className="overview-grid">
      <section className="panel activity-panel"><SectionHead title="Activité des commandes" subtitle="Activations par fenêtre de 5 secondes" action={<span className={`live-label ${errors.analytics ? 'live-label-warning' : ''}`}><span /> {loading ? 'Connexion…' : errors.analytics ? 'Indisponible' : 'Temps réel'}</span>} />
        <div className="chart-summary"><div><span>Dernière fenêtre</span><strong>{data.analytics ? (lastWindow ? lastWindow.count : '0') : '—'}</strong></div><div><span>Montant de la fenêtre</span><strong>{data.analytics ? (lastWindow ? money(lastWindow.total) : money(0)) : '—'}</strong></div></div>
        {data.analytics ? <Chart windows={windows} /> : <div className="inline-empty">{loading ? 'Chargement des statistiques…' : 'Les statistiques sont indisponibles'}</div>}
      </section>
      <section className="panel aside-panel"><SectionHead title="À suivre" subtitle="État des opérations" />
        <div className="follow-number">{data.orders ? pending : '—'}<span> commande{pending === 1 ? '' : 's'} en cours</span></div>
        <p className="follow-copy">Les commandes restent ici jusqu’à leur livraison ou leur abandon</p>
        <div className="stage-list">{[['CREEE', 'À activer'], ['ACTIVEE', 'À préparer'], ['EN_PREPARATION', 'En préparation'], ['EXPEDIEE', 'En livraison']].map(([key, label]) => <div className="stage-row" key={key}><span><i className={`stage-dot stage-${key}`} />{label}</span><strong>{data.orders ? orders.filter((order) => order.status === key).length : '—'}</strong></div>)}</div>
        <button className="subtle-link" type="button" onClick={() => go('orders')}>Voir les commandes <ArrowRight size={15} /></button>
      </section>
    </div>
    <section className="panel recent-panel"><SectionHead title="Commandes récentes" subtitle="Les dernières commandes enregistrées" action={<TextLink onClick={() => go('orders')}>Toutes les commandes</TextLink>} />
      {!data.orders ? <div className="inline-empty">{loading ? 'Chargement des commandes…' : 'Les commandes sont indisponibles'}</div> : latest.length ? <OrderTable orders={latest} customers={customers} onSelect={(order) => open('orderDetails', order)} compact /> : <Empty title="Aucune commande" description="Les commandes créées apparaîtront dans cette liste" />}
    </section>
  </>
}

export function OrderTable({ orders, customers, onSelect, compact = false }) {
  return <div className="table-wrap"><table><thead><tr><th>Commande</th><th>Client</th><th>Date</th><th>Statut</th><th className="numeric">Montant</th><th><span className="sr-only">Détails</span></th></tr></thead><tbody>
    {orders.map((order) => <tr key={order.id}><td><button className="row-link mono" type="button" onClick={() => onSelect(order)}>#{shortId(order.id)}</button></td><td>{customers.find((c) => c.id === order.customerId)?.name || `Client ${shortId(order.customerId)}`}</td><td className="secondary">{date(order.orderDate)}</td><td><Status value={order.status} /></td><td className="numeric number">{money(order.total)}</td><td className="row-action"><IconButton label={`Voir la commande ${shortId(order.id)}`} icon={ArrowUpRight} onClick={() => onSelect(order)} /></td></tr>)}
  </tbody></table>{!compact && <div className="table-footer">{orders.length} commande{orders.length === 1 ? '' : 's'}</div>}</div>
}

export function Orders({ data, open, search, setSearch }) {
  const orders = [...(data.orders || [])].sort((a, b) => new Date(b.orderDate) - new Date(a.orderDate))
  const customers = data.customers || []
  const visible = orders.filter((order) => `${order.id} ${customers.find((c) => c.id === order.customerId)?.name || ''}`.toLowerCase().includes(search.toLowerCase()))
  return <><PageIntro eyebrow="Espace opérations / Commandes" title="Commandes" description="Consultez les commandes et suivez leur progression" action={<PrimaryButton onClick={() => open('order')}>Nouvelle commande</PrimaryButton>} />
    <section className="panel list-panel"><div className="list-toolbar"><div><h2>Toutes les commandes <span className="count">{data.orders ? orders.length : '—'}</span></h2><p>Du premier enregistrement à la livraison</p></div><input className="search" aria-label="Rechercher une commande" placeholder="Rechercher" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
      {visible.length ? <OrderTable orders={visible} customers={customers} onSelect={(order) => open('orderDetails', order)} /> : <Empty title={search ? 'Aucun résultat' : 'Aucune commande'} description={search ? 'Essayez un autre identifiant ou nom de client' : 'Créez votre première commande pour commencer'} />}
    </section></>
}

export function Customers({ data, open, remove, search, setSearch }) {
  const customers = data.customers || []
  const visible = customers.filter((c) => `${c.name} ${c.email} ${c.phone}`.toLowerCase().includes(search.toLowerCase()))
  return <><PageIntro eyebrow="Espace opérations / Clients" title="Clients" description="Retrouvez les coordonnées de vos clients" action={<PrimaryButton onClick={() => open('customer')}>Nouveau client</PrimaryButton>} />
    <section className="panel list-panel"><div className="list-toolbar"><div><h2>Répertoire clients <span className="count">{data.customers ? customers.length : '—'}</span></h2><p>Clients disponibles pour les commandes</p></div><input className="search" aria-label="Rechercher un client" placeholder="Rechercher" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
      {visible.length ? <div className="table-wrap"><table><thead><tr><th>Client</th><th>Adresse e-mail</th><th>Téléphone</th><th>Adresse</th><th><span className="sr-only">Actions</span></th></tr></thead><tbody>{visible.map((c) => <tr key={c.id}><td><div className="person-cell"><span className="person-mark">{c.name.slice(0, 1).toUpperCase()}</span><span><strong>{c.name}</strong><small>#{shortId(c.id)}</small></span></div></td><td className="secondary">{c.email}</td><td className="secondary">{c.phone}</td><td className="secondary">{c.address}</td><td className="row-action"><div className="action-pair"><IconButton label={`Modifier ${c.name}`} icon={Pencil} onClick={() => open('customer', c)} /><IconButton label={`Supprimer ${c.name}`} icon={Trash2} onClick={() => remove('customer', c)} /></div></td></tr>)}</tbody></table><div className="table-footer">{visible.length} client{visible.length === 1 ? '' : 's'}</div></div> : <Empty title={search ? 'Aucun résultat' : 'Aucun client'} description={search ? 'Essayez un autre nom ou une autre adresse e-mail' : 'Ajoutez un client pour créer une commande'} />}
    </section></>
}

export function Catalog({ data, open, remove, search, setSearch }) {
  const products = data.products || [], categories = data.categories || []
  const visible = products.filter((p) => `${p.name} ${categories.find((c) => c.id === p.categoryId)?.name || ''}`.toLowerCase().includes(search.toLowerCase()))
  return <><PageIntro eyebrow="Espace opérations / Catalogue" title="Catalogue" description="Gérez vos produits, vos catégories et votre stock" action={<div className="intro-actions"><button className="button button-secondary" type="button" onClick={() => open('category')}><Plus size={16} /> Nouvelle catégorie</button><PrimaryButton onClick={() => open('product')}>Nouveau produit</PrimaryButton></div>} />
    <div className="catalog-layout"><section className="panel list-panel"><div className="list-toolbar"><div><h2>Produits <span className="count">{data.products ? products.length : '—'}</span></h2><p>Prix, état et quantité disponible</p></div><input className="search" aria-label="Rechercher un produit" placeholder="Rechercher" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
      {visible.length ? <div className="table-wrap"><table><thead><tr><th>Produit</th><th>Catégorie</th><th>État</th><th className="numeric">Stock</th><th className="numeric">Prix</th><th><span className="sr-only">Actions</span></th></tr></thead><tbody>{visible.map((p) => <tr key={p.id}><td><div className="product-cell"><span className="product-mark"><Box size={17} strokeWidth={1.5} /></span><span><strong>{p.name}</strong><small>#{shortId(p.id)}</small></span></div></td><td className="secondary">{categories.find((c) => c.id === p.categoryId)?.name || '—'}</td><td><Status value={p.status} /></td><td className="numeric number">{p.quantity}</td><td className="numeric number">{money(p.price)}</td><td className="row-action"><div className="action-pair"><IconButton label={`Modifier ${p.name}`} icon={Pencil} onClick={() => open('product', p)} /><IconButton label={`Supprimer ${p.name}`} icon={Trash2} onClick={() => remove('product', p)} /></div></td></tr>)}</tbody></table><div className="table-footer">{visible.length} produit{visible.length === 1 ? '' : 's'}</div></div> : <Empty title={search ? 'Aucun résultat' : 'Aucun produit'} description={search ? 'Essayez un autre nom ou une autre catégorie' : 'Ajoutez une catégorie puis votre premier produit'} />}
    </section><section className="panel category-panel"><SectionHead title="Catégories" subtitle="Organiser le catalogue" action={<IconButton label="Ajouter une catégorie" icon={Plus} onClick={() => open('category')} />} />
      {categories.length ? <div className="category-list">{categories.map((c) => <div className="category-item" key={c.id}><div><strong>{c.name}</strong><span>{products.filter((p) => p.categoryId === c.id).length} produit(s)</span></div><IconButton label={`Modifier la catégorie ${c.name}`} icon={Pencil} onClick={() => open('category', c)} /></div>)}</div> : <div className="inline-empty">Aucune catégorie pour le moment</div>}
      <p className="category-note">Une catégorie est nécessaire pour ajouter un produit</p>
    </section></div></>
}

export function Activity({ data }) {
  const windows = data.analytics || []
  const latest = [...windows].reverse()
  return <><PageIntro eyebrow="Espace opérations / Activité" title="Activité en temps réel" description="Suivez les commandes activées par fenêtres de 5 secondes" />
    <div className="activity-layout"><section className="panel activity-panel"><SectionHead title="Activations" subtitle="Nombre de commandes par fenêtre" action={<span className="live-label"><span /> Temps réel</span>} />{data.analytics ? <Chart windows={windows} /> : <div className="inline-empty">Les statistiques sont indisponibles</div>}</section>
      <section className="panel recent-panel"><SectionHead title="Fenêtres récentes" subtitle="Seules les fenêtres avec une activation sont affichées" />{latest.length ? <div className="table-wrap"><table><thead><tr><th>Début</th><th>Fin</th><th className="numeric">Commandes</th><th className="numeric">Montant</th></tr></thead><tbody>{latest.slice(0, 20).map((w) => <tr key={w.start}><td>{date(w.start)} · {time(w.start)}</td><td className="secondary">{time(w.end)}</td><td className="numeric number">{w.count}</td><td className="numeric number">{money(w.total)}</td></tr>)}</tbody></table></div> : <Empty title="Aucune fenêtre" description="Activez une commande pour voir son activité" />}</section>
    </div></>
}

export function OrderDetails({ order, customers, products, changeStatus, busy }) {
  const client = customers.find((c) => c.id === order.customerId)
  const actions = transitions[order.status] || []
  return <div className="details"><div className="detail-summary"><div><span>Statut</span><Status value={order.status} /></div><div><span>Date</span><strong>{date(order.orderDate)}</strong></div><div><span>Client</span><strong>{client?.name || `Client ${shortId(order.customerId)}`}</strong></div><div><span>Adresse de livraison</span><strong>{order.deliveryAddress}</strong></div>{order.deliveryDate && <div><span>Livrée le</span><strong>{date(order.deliveryDate)}</strong></div>}</div>
    <div className="detail-lines"><h3>Articles</h3>{order.lines.map((line) => <div className="detail-line" key={line.id}><div><strong>{products.find((p) => p.id === line.productId)?.name || `Produit ${shortId(line.productId)}`}</strong><span>{line.quantity} × {money(line.unitPrice)} {Number(line.discount) ? `· remise ${line.discount} %` : ''}</span></div><strong className="number">{money(lineTotal(line.unitPrice, line.quantity, line.discount))}</strong></div>)}<div className="detail-total"><span>Total</span><strong className="number">{money(order.total)}</strong></div></div>
    {actions.length > 0 && <div className="detail-actions">{actions.map((status) => <button key={status} type="button" className={`button ${status === 'ABANDONNEE' ? 'button-secondary' : 'button-primary'}`} disabled={busy} onClick={() => changeStatus(order, status)}>{nextActionLabels[status]}{status !== 'ABANDONNEE' && <ArrowRight size={15} />}</button>)}</div>}
  </div>
}
