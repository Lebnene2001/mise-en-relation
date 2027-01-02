import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'

type Dict = Record<string, any>
const cadre = 'rounded-lg border border-slate-200 p-5'
const bouton = 'rounded-md bg-nuit px-4 py-2 font-semibold text-white disabled:opacity-50'
const STATUTS: Record<string, string> = { NON_VERIFIE: 'À vérifier', VERIFIE: 'Vérifiés', SUSPENDU: 'Suspendus' }

export function Admin() {
  const [onglet, setOnglet] = useState('Profils')
  const [statut, setStatut] = useState('NON_VERIFIE')
  const [profils, setProfils] = useState<Dict[]>([])
  const [type, setType] = useState('metiers')
  const [elements, setElements] = useState<Dict[]>([])
  const [noms, setNoms] = useState<Record<string, string>>({})
  const [journal, setJournal] = useState<Dict[]>([])
  const [message, setMessage] = useState('')
  const signaler = (e: unknown) => setMessage((e as Error).message)

  async function charger() {
    const referentiels = [...await api<Dict[]>('/admin/metiers'), ...await api<Dict[]>('/admin/quartiers')]
    setNoms(Object.fromEntries(referentiels.map(x => [x.id, x.nom])))
    if (onglet === 'Profils') {
      const liste = await api<Dict[]>(`/admin/travailleurs?statut=${statut}`)
      setProfils(await Promise.all(liste.map(async p => ({ ...p,
        personne: await api<Dict>(`/admin/personnes/${p.utilisateurId}`), fiche: await api<Dict>(`/admin/fiches/${p.utilisateurId}`) }))))
    } else if (onglet === 'Journal') setJournal(await api<Dict[]>('/admin/journal'))
    else setElements(await api<Dict[]>(`/admin/${type}`))
  }
  useEffect(() => { setMessage(''); charger().catch(signaler) }, [onglet, statut, type])

  async function agir(action: () => Promise<unknown>, reussite: string) {
    try { await action(); await charger(); setMessage(reussite) } catch (e) { signaler(e) }
  }
  function decider(p: Dict, nouveau: 'VERIFIE' | 'SUSPENDU') {
    let motif: string | null = null
    if (nouveau === 'SUSPENDU') { motif = window.prompt('Motif de la suspension'); if (!motif) return }
    else if (!p.fiche.pieceNumero && !window.confirm('Aucune pièce d’identité renseignée. Vérifier quand même ?')) return
    agir(() => api(`/admin/travailleurs/${p.utilisateurId}/verification`, 'PATCH', { statut: nouveau, motif }), 'Décision enregistrée.')
  }
  function ajouter(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const f = e.currentTarget
    const nom = new FormData(f).get('nom')
    agir(() => api(`/admin/${type}`, 'POST', { nom }), 'Ajouté.').then(() => f.reset())
  }

  return <div className="mx-auto max-w-6xl space-y-6 px-5 py-8">
    <h1 className="text-3xl font-bold text-nuit">Administration</h1>
    <div className="flex gap-2 overflow-x-auto border-b border-slate-200">
      {['Profils', 'Métiers et quartiers', 'Journal'].map(o => <button key={o} onClick={() => setOnglet(o)}
        className={'px-4 py-3 font-semibold ' + (onglet === o ? 'border-b-4 border-rouge text-nuit' : 'text-slate-500')}>{o}</button>)}
    </div>
    {message && <p role="status" className="rounded-md bg-sable p-3">{message}</p>}

    {onglet === 'Profils' && <>
      <div className="flex flex-wrap gap-2">{Object.entries(STATUTS).map(([v, n]) =>
        <button key={v} onClick={() => setStatut(v)} className={statut === v ? bouton : 'rounded-md bg-sable px-4 py-2'}>{n}</button>)}</div>
      {!profils.length && <p>Aucun profil dans cette liste.</p>}
      <div className="grid gap-4 md:grid-cols-2">{profils.map(p => <article key={p.utilisateurId} className={cadre}>
        <h2 className="text-lg font-bold">{p.personne.prenom ? `${p.personne.prenom} ${p.personne.nom}` : 'Nom non renseigné'}</h2>
        <dl className="my-3 grid grid-cols-2 gap-2">{([['Téléphone', p.personne.telephone], ['Naissance', new Date(p.dateNaissance).toLocaleDateString('fr-FR')],
          ['Quartier', noms[p.quartierId]], ['Métiers', p.metierIds.map((i: string) => noms[i]).join(', ')], ['Langues', p.fiche.langues?.join(', ')],
          ['Pièce', p.fiche.pieceType && `${p.fiche.pieceType} ${p.fiche.pieceNumero}`]] as const).map(([k, v]) =>
          <div key={k}><dt className="text-sm text-slate-500">{k}</dt><dd className="font-semibold">{v || 'Non renseigné'}</dd></div>)}</dl>
        <div className="flex gap-3">
          {statut !== 'VERIFIE' && <button className={bouton} onClick={() => decider(p, 'VERIFIE')}>Vérifier</button>}
          {statut !== 'SUSPENDU' && <button className="rounded-md border border-rouge px-4 py-2 text-rouge" onClick={() => decider(p, 'SUSPENDU')}>Suspendre</button>}
        </div>
      </article>)}</div>
    </>}

    {onglet === 'Métiers et quartiers' && <div className={cadre + ' space-y-3'}>
      <select aria-label="Liste" value={type} onChange={e => setType(e.target.value)} className="rounded-md border p-2">
        <option value="metiers">Métiers</option><option value="quartiers">Quartiers</option>
      </select>
      <form onSubmit={ajouter} className="flex gap-2"><input name="nom" required maxLength={60} placeholder="Nouveau nom" className="flex-1 rounded-md border p-2" /><button className={bouton}>Ajouter</button></form>
      <ul className="divide-y divide-slate-100">{elements.map(x => <li key={x.id} className="flex justify-between py-2">
        <span>{x.nom}{!x.actif && ' (désactivé)'}</span>
        <button className="font-semibold text-nuit underline" onClick={() => agir(() => api(`/admin/${type}/${x.id}`, 'PATCH', { actif: !x.actif }), 'Mis à jour.')}>
          {x.actif ? 'Désactiver' : 'Activer'}</button>
      </li>)}</ul>
    </div>}

    {onglet === 'Journal' && <ul className={cadre + ' divide-y divide-slate-100'}>
      {!journal.length && <li>Aucune décision enregistrée.</li>}
      {journal.map((j, i) => <li key={i} className="py-2">{new Date(j.date).toLocaleString('fr-FR')} : <strong>{j.action === 'PROFIL_VERIFIE' ? 'Profil vérifié' : 'Profil suspendu'}</strong> (réf. {j.cibleId.slice(0, 8)}){j.detail && `, motif : ${j.detail}`}</li>)}
    </ul>}
  </div>
}
