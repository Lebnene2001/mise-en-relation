import { useEffect, useState } from 'react'
import { api } from './api'

type Offre = { id: string; titre: string; metierId: string; quartierId: string; debut: string; fin: string; montant: number;
  description: string; lieu: string; langue: string; paiement: string; dejaPostule: boolean }
type Element = { id: string; nom: string }
const date = (d: string) => new Date(d).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })

export function Offres() {
  const [offres, setOffres] = useState<Offre[] | null>(null)
  const [noms, setNoms] = useState<Record<string, string>>({})
  const [message, setMessage] = useState('')
  const signaler = (e: Error) => setMessage(e.message)
  const charger = () => api<Offre[]>('/offres').then(setOffres).catch(signaler)
  useEffect(() => {
    for (const chemin of ['/metiers', '/quartiers'])
      api<Element[]>(chemin).then(l => setNoms(n => ({ ...n, ...Object.fromEntries(l.map(x => [x.id, x.nom])) }))).catch(signaler)
    charger()
  }, [])

  async function postuler(id: string) {
    setMessage('')
    try { await api(`/offres/${id}/candidature`, 'POST'); setMessage('Votre candidature est envoyée.') }
    catch (e) { signaler(e as Error) }
    await charger()
  }

  return (
    <section className="mx-auto max-w-6xl space-y-4 px-5 pb-10">
      <h2 className="text-2xl font-bold text-nuit">Offres pour mes métiers</h2>
      {message && <p role="status" className="rounded-md bg-sable p-3">{message}</p>}
      {offres && !offres.length && <p>Aucune offre pour le moment. Vérifiez que votre profil indique vos métiers.</p>}
      <div className="grid gap-4 md:grid-cols-2">
        {offres?.map(o => <article key={o.id} className="rounded-lg border border-slate-200 p-5">
          <h3 className="text-lg font-bold">{o.titre || noms[o.metierId]}</h3>
          <p className="text-slate-600">{noms[o.metierId]} à {noms[o.quartierId]}</p>
          <p className="my-2 text-2xl font-bold text-rouge">{o.montant.toLocaleString('fr-FR')} FCFA</p>
          <p>Du {date(o.debut)} au {date(o.fin)}</p>
          <p className="text-slate-600">{[o.lieu, o.langue && `Langue : ${o.langue}`, o.paiement].filter(Boolean).join(', ')}</p>
          <p className="my-2">{o.description}</p>
          <button disabled={o.dejaPostule} onClick={() => postuler(o.id)}
            className="w-full rounded-md bg-nuit p-3 font-semibold text-white disabled:bg-sable disabled:text-nuit">
            {o.dejaPostule ? 'Candidature envoyée' : 'Je suis intéressé'}
          </button>
        </article>)}
      </div>
    </section>
  )
}
