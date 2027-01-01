import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'

type Element = { id: string; nom: string }
type Mission = { id: string; metierId: string; quartierId: string; debut: string; fin: string; montant: number; description: string; etat: string
  details: { titre: string; adresse: string; lieu: string; langue: string; experienceMin: number; materielFourni: boolean; paiement: string } }

const champ = 'w-full rounded-md border border-slate-300 bg-white p-3'
const ETATS: Record<string, string> = { BROUILLON: 'Brouillon', PUBLIEE: 'Publiée', ATTRIBUEE: 'Attribuée', EN_COURS: 'En cours',
  TERMINEE: 'Terminée', VALIDEE: 'Validée', EN_LITIGE: 'En litige', ANNULEE: 'Annulée', POURVUE: 'Pourvue' }
const date = (d: string) => new Date(d).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })

export function Missions() {
  const [metiers, setMetiers] = useState<Element[]>([])
  const [quartiers, setQuartiers] = useState<Element[]>([])
  const [missions, setMissions] = useState<Mission[]>([])
  const [message, setMessage] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [edite, setEdite] = useState<Mission | null>(null)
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
    const corps = { metierId: d.metierId, quartierId: d.quartierId, debut: `${d.jour}T${d.debut}`,
      fin: `${jourFin.toISOString().slice(0, 10)}T${d.fin}`, montant: Number(d.montant), description: d.description,
      details: { titre: d.titre, adresse: d.adresse, lieu: d.lieu, langue: d.langue, paiement: d.paiement,
        experienceMin: Number(d.experienceMin), materielFourni: d.materiel === 'oui' } }
    const ok = await agir(async () => {
      if (edite) await api(`/missions/${edite.id}`, 'PUT', corps)
      else {
        const m = await api<Mission>('/missions', 'POST', corps)
        await api(`/missions/${m.id}/publication`, 'POST')
      }
    }, edite ? 'Votre offre est modifiée.' : 'Votre demande est publiée.')
    if (ok) { formulaire.reset(); setEdite(null) }
  }

  function annuler(id: string) {
    const motif = window.prompt('Pourquoi annulez-vous cette demande ?')
    if (motif) agir(() => api(`/missions/${id}/annulation`, 'POST', { motif }), 'Demande annulée.')
  }

  return (
    <div className="mx-auto grid max-w-6xl gap-8 px-5 py-10 md:grid-cols-2">
      <form key={edite?.id ?? 'nouvelle'} onSubmit={publier} className="space-y-3 rounded-lg border border-slate-200 p-6">
        <h1 className="text-2xl font-bold text-nuit">{edite ? 'Modifier l’offre' : 'Publier une demande'}</h1>
        <label className="block">Titre de l’offre<input name="titre" defaultValue={edite?.details.titre} required maxLength={80} placeholder="Ex. : Ménage complet d’une villa" className={champ} /></label>
        {([['metierId', 'Service', metiers], ['quartierId', 'Quartier', quartiers]] as const).map(([n, libelle, liste]) =>
          <label key={n} className="block">{libelle}
            <select name={n} required defaultValue={edite?.[n]} className={champ}>
              <option value="">Choisir…</option>
              {liste.map(x => <option key={x.id} value={x.id}>{x.nom}</option>)}
            </select>
          </label>)}
        <label className="block">Adresse ou repère<input name="adresse" defaultValue={edite?.details.adresse} required maxLength={200} className={champ} /></label>
        {([['lieu', 'Type de lieu', ['Maison', 'Bureau', 'Commerce']], ['langue', 'Langue souhaitée', ['Indifférent', 'Français', 'Haoussa', 'Zarma']],
          ['paiement', 'Mode de paiement', ['Espèces', 'Mobile money']], ['materiel', 'Matériel fourni', ['oui', 'non']]] as const).map(([n, libelle, choix]) =>
          <label key={n} className="block">{libelle}<select name={n} defaultValue={edite ? (n === 'materiel' ? (edite.details.materielFourni ? 'oui' : 'non') : edite.details[n]) : undefined} className={champ}>{choix.map(c => <option key={c}>{c}</option>)}</select></label>)}
        <label className="block">Expérience minimale (années)<input name="experienceMin" type="number" min="0" max="40" defaultValue={edite?.details.experienceMin ?? 0} required className={champ} /></label>
        <label className="block">Jour<input name="jour" defaultValue={edite?.debut.slice(0, 10)} type="date" required className={champ} /></label>
        <div className="grid grid-cols-2 gap-3">
          <label>De<input name="debut" defaultValue={edite?.debut.slice(11, 16)} type="time" required className={champ} /></label>
          <label>À<input name="fin" defaultValue={edite?.fin.slice(11, 16)} type="time" required className={champ} /></label>
        </div>
        <label className="block">Rémunération (FCFA)<input name="montant" defaultValue={edite?.montant} type="number" min="1" step="1" required className={champ} /></label>
        <label className="block">Travail à faire<textarea name="description" defaultValue={edite?.description} required maxLength={500} rows={3} className={champ} /></label>
        <button disabled={envoi} className="w-full rounded-md bg-rouge p-3 font-semibold text-white disabled:opacity-50">
          {envoi ? 'Envoi…' : edite ? 'Enregistrer les modifications' : 'Publier la demande'}
        </button>
        {edite && <button type="button" className="w-full p-2 underline" onClick={() => setEdite(null)}>Abandonner la modification</button>}
      </form>
      <section className="space-y-3">
        <h2 className="text-2xl font-bold text-nuit">Mes demandes</h2>
        {message && <p role="status" className="rounded-md bg-sable p-3">{message}</p>}
        {!missions.length && <p className="text-slate-600">Aucune demande. Remplissez le formulaire pour en publier une.</p>}
        {missions.map(m => <article key={m.id} className="overflow-hidden rounded-lg border border-slate-200 p-5">
          <div className="flex items-start justify-between gap-3">
            <div>
              <p className="text-sm text-slate-500">Réf. {m.id.slice(0, 8).toUpperCase()}</p>
              <h3 className="text-lg font-bold">{m.details.titre || nom(metiers, m.metierId)}</h3>
              <p className="text-slate-600">{nom(metiers, m.metierId)} à {nom(quartiers, m.quartierId)}</p>
            </div>
            <span className="rounded bg-sable px-2 py-1 font-semibold text-nuit">{ETATS[m.etat]}</span>
          </div>
          <p className="mt-3 text-2xl font-bold text-rouge">{m.montant.toLocaleString('fr-FR')} FCFA</p>
          <dl className="mt-3 grid grid-cols-2 gap-3 border-y border-slate-100 py-3">
            {[['Début', date(m.debut)], ['Fin', date(m.fin)], ['Adresse', m.details.adresse], ['Lieu', m.details.lieu],
              ['Langue', m.details.langue], ['Expérience', m.details.experienceMin ? `${m.details.experienceMin} an(s)` : 'Non exigée'],
              ['Paiement', m.details.paiement], ['Matériel', m.details.materielFourni ? 'Fourni' : 'Non fourni']]
              .map(([k, v]) => <div key={k}><dt className="text-sm text-slate-500">{k}</dt><dd className="font-semibold">{v || 'Non précisé'}</dd></div>)}
          </dl>
          <p className="mt-3">{m.description}</p>
          <div className="mt-2 flex gap-4">
            {m.etat === 'BROUILLON' && <button disabled={envoi} className="font-semibold text-nuit underline"
              onClick={() => agir(() => api(`/missions/${m.id}/publication`, 'POST'), 'Demande publiée.')}>Publier</button>}
            {['BROUILLON', 'PUBLIEE', 'ATTRIBUEE'].includes(m.etat) && <button disabled={envoi} className="text-rouge underline"
              onClick={() => annuler(m.id)}>Annuler</button>}
            {['BROUILLON', 'PUBLIEE'].includes(m.etat) && <button disabled={envoi} className="font-semibold text-nuit underline"
              onClick={() => { setEdite(m); setMessage(''); window.scrollTo({ top: 0, behavior: 'smooth' }) }}>Modifier</button>}
            {m.etat === 'PUBLIEE' && <button disabled={envoi} className="rounded-md bg-nuit px-3 py-1 font-semibold text-white"
              onClick={() => { if (window.confirm('Retirer cette annonce ? Elle ne pourra plus être modifiée.'))
                agir(() => api(`/missions/${m.id}/cloture`, 'POST'), 'Annonce retirée : poste pourvu.').then(ok => { if (ok && edite?.id === m.id) setEdite(null) }) }}>
              J’ai trouvé la personne</button>}
          </div>
        </article>)}
      </section>
    </div>
  )
}
