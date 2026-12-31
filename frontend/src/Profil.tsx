import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'

type Element = { id: string; nom: string }
type Plage = { jour: string; debut: string; fin: string }
type Profil = { dateNaissance: string; quartierId: string; metierIds: string[]; disponibilites: Plage[]; statut?: string }

const URL = '/travailleurs/moi/profil'
const champ = 'w-full rounded-lg border border-stone-300 bg-white p-3'
const JOURS = [['MONDAY', 'Lundi'], ['TUESDAY', 'Mardi'], ['WEDNESDAY', 'Mercredi'], ['THURSDAY', 'Jeudi'],
  ['FRIDAY', 'Vendredi'], ['SATURDAY', 'Samedi'], ['SUNDAY', 'Dimanche']]
const STATUTS: Record<string, string> = {
  NON_VERIFIE: 'En attente de vérification', VERIFIE: 'Profil vérifié', SUSPENDU: 'Profil suspendu' }

export function ProfilTravailleur({ metiers }: { metiers: Element[] }) {
  const [quartiers, setQuartiers] = useState<Element[]>([])
  const [p, setP] = useState<Profil | null>(null)
  const [message, setMessage] = useState('')

  useEffect(() => {
    api<Element[]>('/quartiers').then(setQuartiers).catch(e => setMessage(e.message))
    api<Profil>(URL)
      .then(r => setP({ ...r, disponibilites: r.disponibilites.map(d => ({ ...d, debut: d.debut.slice(0, 5), fin: d.fin.slice(0, 5) })) }))
      .catch(e => {
        // 404 : pas encore de profil, on part d’un formulaire vide
        if (e.statut === 404) setP({ dateNaissance: '', quartierId: '', metierIds: [], disponibilites: [] })
        else setMessage(e.message)
      })
  }, [])
  if (!p) return <p>{message || 'Chargement…'}</p>

  const changer = (i: number, c: Partial<Plage>) =>
    setP({ ...p, disponibilites: p.disponibilites.map((d, j) => j === i ? { ...d, ...c } : d) })

  async function enregistrer(e: FormEvent) {
    e.preventDefault()
    setMessage('')
    try {
      const r = await api<Profil>(URL, 'PUT', p!)
      setP({ ...p!, statut: r.statut })
      setMessage('Profil enregistré')
    } catch (err) { setMessage((err as Error).message) }
  }

  return (
    <form onSubmit={enregistrer} className="space-y-3">
      <h2 className="text-xl font-bold">Mon profil de travailleur</h2>
      {p.statut && <p className="rounded bg-amber-100 p-2">{STATUTS[p.statut]}</p>}
      <label className="block">Date de naissance
        <input type="date" required value={p.dateNaissance} onChange={e => setP({ ...p, dateNaissance: e.target.value })} className={champ} />
      </label>
      <label className="block">Mon quartier
        <select required value={p.quartierId} onChange={e => setP({ ...p, quartierId: e.target.value })} className={champ}>
          <option value="">Choisir…</option>
          {quartiers.map(q => <option key={q.id} value={q.id}>{q.nom}</option>)}
        </select>
      </label>
      <fieldset>
        <legend>Mes métiers</legend>
        {metiers.map(m => <label key={m.id} className="mr-4 inline-flex items-center gap-2 p-2">
          <input type="checkbox" className="h-5 w-5" checked={p.metierIds.includes(m.id)}
            onChange={e => setP({ ...p, metierIds: e.target.checked ? [...p.metierIds, m.id] : p.metierIds.filter(x => x !== m.id) })} />
          {m.nom}
        </label>)}
      </fieldset>
      <fieldset className="space-y-2">
        <legend>Quand suis-je disponible ?</legend>
        {p.disponibilites.map((d, i) => <div key={i} className="space-y-1 rounded-lg bg-white p-2">
          <select aria-label="Jour" value={d.jour} onChange={e => changer(i, { jour: e.target.value })} className={champ}>
            {JOURS.map(([v, n]) => <option key={v} value={v}>{n}</option>)}
          </select>
          <div className="flex items-center gap-2">
            De <input type="time" required aria-label="Début" value={d.debut} onChange={e => changer(i, { debut: e.target.value })} className={champ} />
            à <input type="time" required aria-label="Fin" value={d.fin} onChange={e => changer(i, { fin: e.target.value })} className={champ} />
          </div>
          <button type="button" className="p-1 text-red-700 underline"
            onClick={() => setP({ ...p, disponibilites: p.disponibilites.filter((_, j) => j !== i) })}>Retirer</button>
        </div>)}
        <button type="button" className="w-full rounded-lg border border-orange-700 p-2 text-orange-800"
          onClick={() => setP({ ...p, disponibilites: [...p.disponibilites, { jour: 'MONDAY', debut: '08:00', fin: '12:00' }] })}>
          + Ajouter un horaire
        </button>
      </fieldset>
      <button className="w-full rounded-lg bg-orange-700 p-3 font-semibold text-white">Enregistrer mon profil</button>
      {message && <p role="status" className="rounded bg-stone-200 p-2">{message}</p>}
    </form>
  )
}
