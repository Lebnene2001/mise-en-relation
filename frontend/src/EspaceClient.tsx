import { useEffect, useState } from 'react'
import { api } from './api'

type Element = { id: string; nom: string }
type Mission = { id: string; metierId: string; quartierId: string; debut: string; montant: number; etat: string; details: { titre: string } }
type Fiche = { typeClient: string | null; quartierId: string | null; adresse: string | null; telephone2: string | null }
type Props = { prenom: string; ouvrirProfil: () => void; ouvrirMissions: () => void }

const ETATS: Record<string, string> = { BROUILLON: 'Brouillon', PUBLIEE: 'Publiée', ATTRIBUEE: 'Attribuée', EN_COURS: 'En cours',
  TERMINEE: 'Terminée', VALIDEE: 'Validée', EN_LITIGE: 'En litige', ANNULEE: 'Annulée', POURVUE: 'Pourvue' }
const cadre = 'rounded-lg border border-slate-200 bg-white p-5'
const fcfa = (n: number) => n.toLocaleString('fr-FR') + ' FCFA'
const date = (d: string) => new Date(d).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })

export function EspaceClient({ prenom, ouvrirProfil, ouvrirMissions }: Props) {
  const [missions, setMissions] = useState<Mission[] | null>(null)
  const [metiers, setMetiers] = useState<Element[]>([])
  const [quartiers, setQuartiers] = useState<Element[]>([])
  const [fiche, setFiche] = useState<Fiche | null>(null)
  const [filtre, setFiltre] = useState('')
  const [erreur, setErreur] = useState('')
  useEffect(() => {
    const signaler = (e: Error) => setErreur(e.message)
    api<Mission[]>('/missions').then(setMissions).catch(signaler)
    api<Element[]>('/metiers').then(setMetiers).catch(signaler)
    api<Element[]>('/quartiers').then(setQuartiers).catch(signaler)
    api<Fiche>('/moi/fiche').then(setFiche).catch(signaler)
  }, [])

  const toutes = missions ?? []
  const nom = (liste: Element[], id: string | null) => liste.find(x => x.id === id)?.nom
  const compte = (etat: string) => toutes.filter(m => m.etat === etat).length
  const publiees = toutes.filter(m => m.etat === 'PUBLIEE')
  const prochaine = publiees.filter(m => new Date(m.debut) > new Date()).sort((a, b) => a.debut.localeCompare(b.debut))[0]
  const visibles = filtre ? toutes.filter(m => m.etat === filtre) : toutes
  const infos: [string, string | null | undefined][] = [['Nom et prénom', prenom], ['Type de client', fiche?.typeClient],
    ['Quartier', nom(quartiers, fiche?.quartierId ?? null)], ['Adresse', fiche?.adresse], ['Second numéro', fiche?.telephone2]]
  const manquantes = fiche ? infos.slice(0, 4).filter(i => !i[1]).length : 0

  return (
    <div className="mx-auto grid max-w-6xl gap-6 px-5 py-8 md:grid-cols-[13rem_1fr]">
      <nav className="flex gap-2 overflow-x-auto md:flex-col">
        <span className="rounded-md bg-nuit px-4 py-3 font-semibold text-white">Tableau de bord</span>
        <button className="rounded-md px-4 py-3 text-left hover:bg-sable" onClick={ouvrirMissions}>Mes offres</button>
        <button className="rounded-md px-4 py-3 text-left hover:bg-sable" onClick={ouvrirProfil}>Mon profil</button>
      </nav>
      <div className="min-w-0 space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold text-nuit">{prenom ? `Bonjour ${prenom}` : 'Bienvenue'}</h1>
            <p className="text-slate-600">Gérez vos demandes de personnel.</p>
          </div>
          <button className="rounded-md bg-rouge px-5 py-3 font-semibold text-white" onClick={ouvrirMissions}>Publier une offre</button>
        </header>
        {erreur && <p role="alert" className="rounded-md bg-red-50 p-3 text-rouge">{erreur}</p>}
        {manquantes > 0 && <button onClick={ouvrirProfil} className="w-full rounded-md border-l-4 border-rouge bg-sable p-4 text-left font-semibold">
          Il manque {manquantes} information(s) à votre profil. Le compléter
        </button>}
        <section className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          {([['Offres publiées', compte('PUBLIEE')], ['Brouillons', compte('BROUILLON')], ['Postes pourvus', compte('POURVUE')],
            ['Budget en cours', fcfa(publiees.reduce((t, m) => t + m.montant, 0))]] as const).map(([libelle, valeur]) =>
            <div key={libelle} className={cadre}><p className="text-slate-600">{libelle}</p><p className="font-titre text-2xl font-extrabold text-nuit">{missions ? valeur : '…'}</p></div>)}
        </section>
        <section className={cadre}>
          <h2 className="font-bold">Prochaine prestation</h2>
          <p className="mt-2">{prochaine ? `${prochaine.details.titre || nom(metiers, prochaine.metierId)}, le ${date(prochaine.debut)}, à ${nom(quartiers, prochaine.quartierId) ?? '…'}` : 'Aucune prestation à venir.'}</p>
        </section>
        <section className={cadre}>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-bold">Suivi de mes offres</h2>
            <select aria-label="Filtrer par statut" value={filtre} onChange={e => setFiltre(e.target.value)} className="rounded-md border border-slate-300 p-2">
              <option value="">Tous les statuts</option>
              {Object.entries(ETATS).map(([v, n]) => <option key={v} value={v}>{n}</option>)}
            </select>
          </div>
          <div className="overflow-x-auto">
            <table className="mt-3 w-full min-w-[34rem] text-left">
              <thead className="text-slate-500"><tr>{['Offre', 'Quartier', 'Date', 'Montant', 'Statut'].map(t => <th key={t} className="border-b py-2 pr-3 font-semibold">{t}</th>)}</tr></thead>
              <tbody>{visibles.map(m => <tr key={m.id} className="border-b border-slate-100">
                <td className="py-3 pr-3 font-semibold">{m.details.titre || nom(metiers, m.metierId)}</td>
                <td className="pr-3">{nom(quartiers, m.quartierId)}</td><td className="pr-3">{date(m.debut)}</td>
                <td className="pr-3">{fcfa(m.montant)}</td><td><span className="rounded bg-sable px-2 py-1 text-nuit">{ETATS[m.etat]}</span></td>
              </tr>)}</tbody>
            </table>
          </div>
          {missions && !visibles.length && <p className="py-3 text-slate-600">Aucune offre à afficher.</p>}
          <button className="mt-3 font-semibold text-nuit underline" onClick={ouvrirMissions}>Modifier ou retirer une offre</button>
        </section>
        <section className={cadre}>
          <div className="flex justify-between gap-3"><h2 className="font-bold">Mes informations</h2>
            <button className="font-semibold text-nuit underline" onClick={ouvrirProfil}>Modifier</button></div>
          <dl className="mt-2 grid gap-3 sm:grid-cols-2">{infos.map(([n, v]) => <div key={n}><dt className="text-sm text-slate-500">{n}</dt><dd className="font-semibold">{v || 'Non renseigné'}</dd></div>)}</dl>
        </section>
      </div>
    </div>
  )
}
