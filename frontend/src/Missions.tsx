import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'

type Element = { id: string; nom: string }
type Mission = { id: string; metierId: string; quartierId: string; debut: string; fin: string; montant: number; description: string; etat: string }

const champ = 'w-full rounded-md border border-slate-300 bg-white p-3'
const ETATS: Record<string, string> = { BROUILLON: 'Brouillon', PUBLIEE: 'Publiée', ATTRIBUEE: 'Attribuée', EN_COURS: 'En cours',
  TERMINEE: 'Terminée', VALIDEE: 'Validée', EN_LITIGE: 'En litige', ANNULEE: 'Annulée' }
const date = (d: string) => new Date(d).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })

export function Missions() {
  const [metiers, setMetiers] = useState<Element[]>([])
  const [quartiers, setQuartiers] = useState<Element[]>([])
  const [missions, setMissions] = useState<Mission[]>([])
  const [message, setMessage] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const signaler = (e: unknown) => setMessage((e as Error).message)
  const charger = () => api<Mission[]>('/missions').then(setMissions).catch(signaler)
  useEffect(() => {
    api<Element[]>('/metiers').then(setMetiers).catch(signaler)
    api<Element[]>('/quartiers').then(setQuartiers).catch(signaler)
    charger()
  }, [])
  const nom = (liste: Element[], id: string) => liste.find(x => x.id === id)?.nom ?? '…'

  /** Exécute une action puis recharge la liste. */
  async function agir(action: () => Promise<unknown>, reussite: string) {
    setEnvoi(true); setMessage('')
    try { await action(); setMessage(reussite); return true }
    catch (e) { signaler(e); return false }
    finally { await charger(); setEnvoi(false) }
  }

  async function publier(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const formulaire = e.currentTarget
    const d = Object.fromEntries(new FormData(formulaire)) as Record<string, string>
    // Une fin avant le début signifie le lendemain (garde de nuit)
    const jourFin = new Date(d.jour + 'T00:00:00Z')
    if (d.fin <= d.debut) jourFin.setUTCDate(jourFin.getUTCDate() + 1)
    const ok = await agir(async () => {
      const m = await api<Mission>('/missions', 'POST', { metierId: d.metierId, quartierId: d.quartierId,
        debut: `${d.jour}T${d.debut}`, fin: `${jourFin.toISOString().slice(0, 10)}T${d.fin}`,
        montant: Number(d.montant), description: d.description })
      await api(`/missions/${m.id}/publication`, 'POST')
    }, 'Votre demande est publiée.')
    if (ok) formulaire.reset()
  }

  function annuler(id: string) {
    const motif = window.prompt('Pourquoi annulez-vous cette demande ?')
    if (motif) agir(() => api(`/missions/${id}/annulation`, 'POST', { motif }), 'Demande annulée.')
  }

  return (
    <div className="mx-auto grid max-w-6xl gap-8 px-5 py-10 md:grid-cols-2">
      <form onSubmit={publier} className="space-y-3 rounded-lg border border-slate-200 p-6">
        <h1 className="text-2xl font-bold text-nuit">Publier une demande</h1>
        {([['metierId', 'Service', metiers], ['quartierId', 'Quartier', quartiers]] as const).map(([n, libelle, liste]) =>
          <label key={n} className="block">{libelle}
            <select name={n} required className={champ}>
              <option value="">Choisir…</option>
              {liste.map(x => <option key={x.id} value={x.id}>{x.nom}</option>)}
            </select>
          </label>)}
        <label className="block">Jour<input name="jour" type="date" required className={champ} /></label>
        <div className="grid grid-cols-2 gap-3">
          <label>De<input name="debut" type="time" required className={champ} /></label>
          <label>À<input name="fin" type="time" required className={champ} /></label>
        </div>
        <label className="block">Rémunération (FCFA)<input name="montant" type="number" min="1" step="1" required className={champ} /></label>
        <label className="block">Travail à faire<textarea name="description" required maxLength={500} rows={3} className={champ} /></label>
        <button disabled={envoi} className="w-full rounded-md bg-rouge p-3 font-semibold text-white disabled:opacity-50">
          {envoi ? 'Envoi…' : 'Publier la demande'}
        </button>
      </form>
      <section className="space-y-3">
        <h2 className="text-2xl font-bold text-nuit">Mes demandes</h2>
        {message && <p role="status" className="rounded-md bg-sable p-3">{message}</p>}
        {!missions.length && <p className="text-slate-600">Aucune demande. Remplissez le formulaire pour en publier une.</p>}
        {missions.map(m => <article key={m.id} className="rounded-lg border border-slate-200 p-4">
          <div className="flex justify-between gap-3">
            <h3 className="font-bold">{nom(metiers, m.metierId)}, {nom(quartiers, m.quartierId)}</h3>
            <span className="rounded bg-sable px-2 font-semibold text-nuit">{ETATS[m.etat]}</span>
          </div>
          <p className="text-slate-600">{date(m.debut)} au {date(m.fin)}</p>
          <p>{m.description}</p>
          <p className="font-semibold">{m.montant.toLocaleString('fr-FR')} FCFA</p>
          <div className="mt-2 flex gap-4">
            {m.etat === 'BROUILLON' && <button disabled={envoi} className="font-semibold text-nuit underline"
              onClick={() => agir(() => api(`/missions/${m.id}/publication`, 'POST'), 'Demande publiée.')}>Publier</button>}
            {['BROUILLON', 'PUBLIEE', 'ATTRIBUEE'].includes(m.etat) && <button disabled={envoi} className="text-rouge underline"
              onClick={() => annuler(m.id)}>Annuler</button>}
          </div>
        </article>)}
      </section>
    </div>
  )
}
