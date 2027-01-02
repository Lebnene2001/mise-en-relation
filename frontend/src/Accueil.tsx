import { useEffect, useState } from 'react'
import { api } from './api'
import { Admin } from './Admin'
import { Offres } from './Offres'
import { EspaceClient } from './EspaceClient'

type Moi = { id: string; role: string }
type Element = { id: string; nom: string }
type Profil = { quartierId: string; metierIds: string[]; disponibilites: unknown[]; statut: string }
type Props = { moi: Moi | null; prenom: string; inscrire: (role: string) => void; ouvrirProfil: () => void; ouvrirMissions: () => void }

const SERVICES = [
  { nom: 'Ménage', texte: 'Entretien de la maison ou du bureau, ponctuel ou chaque semaine.', taches: ['Sols et surfaces', 'Vaisselle et cuisine', 'Rangement et dépoussiérage'] },
  { nom: 'Gardiennage', texte: 'Présence de jour ou de nuit, selon les horaires convenus.', taches: ['Surveillance de l’entrée', 'Accueil des visiteurs', 'Rondes de nuit'] },
]
const QUARTIERS = ['Plateau', 'Yantala', 'Lazaret', 'Talladjé', 'Boukoki', 'Koira Kano', 'Goudel', 'Gamkalley']
const ETAPES = [['Créez votre compte', 'Un numéro de téléphone suffit, confirmé par un code.'],
  ['Présentez-vous', 'Les travailleurs indiquent quartier, métiers et horaires.'],
  ['Profils vérifiés', 'Notre équipe contrôle les profils des travailleurs.']]
const cadre = 'rounded-lg border border-slate-200 bg-white p-6'
const large = 'mx-auto max-w-6xl px-5'

function Visiteur({ inscrire }: Pick<Props, 'inscrire'>) {
  return <>
    <section className="bg-nuit text-white">
      <div className={large + ' grid gap-10 py-16 md:grid-cols-5'}>
        <div className="md:col-span-3">
          <h1 className="text-4xl font-extrabold md:text-5xl">Le bon profil, au bon moment.</h1>
          <p className="mt-4 max-w-md text-xl text-sable">Recrutement de personnel de ménage et de gardiennage à Niamey.</p>
          <div className="mt-8 flex flex-wrap gap-3">
            <button className="rounded-md bg-rouge px-6 py-3 font-semibold" onClick={() => inscrire('CLIENT')}>Trouver du personnel</button>
            <button className="rounded-md bg-white px-6 py-3 font-semibold text-nuit" onClick={() => inscrire('TRAVAILLEUR')}>Proposer mes services</button>
          </div>
        </div>
        <ol className="rounded-lg bg-white p-6 text-encre md:col-span-2">
          {ETAPES.map(([titre, texte], i) => <li key={titre} className="flex gap-4 border-b border-slate-200 py-4 last:border-0">
            <span className="font-titre text-2xl font-extrabold text-rouge">{i + 1}</span>
            <div><p className="font-semibold text-nuit">{titre}</p><p className="text-slate-600">{texte}</p></div>
          </li>)}
        </ol>
      </div>
    </section>
    <section id="services" className={large + ' py-14'}>
      <h2 className="text-3xl font-bold text-nuit">Nos services</h2>
      <div className="mt-6 grid gap-6 md:grid-cols-2">
        {SERVICES.map(s => <article key={s.nom} className={cadre + ' border-t-4 border-t-rouge'}>
          <h3 className="text-2xl font-bold">{s.nom}</h3>
          <p className="mt-2 text-slate-600">{s.texte}</p>
          <ul className="mt-4 divide-y divide-slate-100">{s.taches.map(t => <li key={t} className="py-2">{t}</li>)}</ul>
        </article>)}
      </div>
    </section>
    <section id="quartiers" className="bg-sable py-12">
      <div className={large}>
        <h2 className="text-3xl font-bold text-nuit">Nos premiers quartiers</h2>
        <ul className="mt-5 grid grid-cols-2 gap-3 md:grid-cols-4">{QUARTIERS.map(q => <li key={q} className="rounded-md bg-white px-4 py-3 font-semibold">{q}</li>)}</ul>
      </div>
    </section>
  </>
}

function Espace({ moi, prenom, ouvrirProfil, ouvrirMissions }: Props & { moi: Moi }) {
  const travailleur = moi.role === 'TRAVAILLEUR'
  const [profil, setProfil] = useState<Profil | null>(null)
  const [quartiers, setQuartiers] = useState<Element[]>([])
  const [metiers, setMetiers] = useState<Element[]>([])
  const [erreur, setErreur] = useState('')
  useEffect(() => {
    const signaler = (e: Error & { statut?: number }) => { if (e.statut !== 404) setErreur(e.message) }
    api<Element[]>('/metiers').then(setMetiers).catch(signaler)
    api<Element[]>('/quartiers').then(setQuartiers).catch(signaler)
    if (travailleur) api<Profil>('/travailleurs/moi/profil').then(setProfil).catch(signaler)
  }, [travailleur])

  const etapes: [string, boolean][] = [['Compte activé', true], ['Identité renseignée', !!prenom],
    ...(travailleur ? [['Profil complété', !!profil], ['Horaires indiqués', !!profil?.disponibilites.length], ['Profil vérifié', profil?.statut === 'VERIFIE']] as [string, boolean][] : [])]
  const faites = etapes.filter(e => e[1]).length
  const role = travailleur ? 'Travailleur' : moi.role === 'CLIENT' ? 'Client' : 'Administrateur'
  const lignes: [string, string][] = travailleur ? [
    ['Quartier', quartiers.find(q => q.id === profil?.quartierId)?.nom ?? 'Non renseigné'],
    ['Métiers', metiers.filter(m => profil?.metierIds.includes(m.id)).map(m => m.nom).join(', ') || 'Non renseignés'],
    ['Plages horaires', String(profil?.disponibilites.length ?? 0)],
  ] : [['Services ouverts', metiers.map(m => m.nom).join(', ')]]

  return <div className={large + ' py-10'}>
    <p className="text-slate-600">Espace {role.toLowerCase()}</p>
    <h1 className="text-3xl font-bold text-nuit">{prenom ? `Bonjour ${prenom}` : 'Bienvenue'}</h1>
    {erreur && <p role="alert" className="mt-4 rounded-md bg-red-50 p-3 text-rouge">{erreur}</p>}
    <div className="mt-6 grid gap-6 md:grid-cols-3">
      <section className={cadre}>
        <h2 className="font-bold">Mon dossier : {faites} sur {etapes.length}</h2>
        <progress className="my-3 w-full accent-nuit" value={faites} max={etapes.length} />
        <ul>{etapes.map(([n, ok]) => <li key={n} className="flex justify-between py-1"><span>{n}</span><span className={ok ? 'text-nuit' : 'text-rouge'}>{ok ? 'Fait' : 'À faire'}</span></li>)}</ul>
        <button className="mt-4 w-full rounded-md bg-nuit p-3 font-semibold text-white" onClick={ouvrirProfil}>Modifier mon profil</button>
      </section>
      <section className={cadre + ' md:col-span-2'}>
        <h2 className="font-bold">Mes informations</h2>
        <dl className="mt-3 divide-y divide-slate-100">{lignes.map(([n, v]) => <div key={n} className="flex justify-between gap-4 py-3"><dt className="text-slate-600">{n}</dt><dd className="font-semibold">{v}</dd></div>)}</dl>
        {moi.role === 'CLIENT' ? <button className="mt-6 w-full rounded-md bg-rouge p-3 font-semibold text-white" onClick={ouvrirMissions}>Publier une demande et voir mes missions</button>
          : <p className="mt-6 rounded-md bg-sable p-4">Les offres disponibles sont affichées plus bas.</p>}
      </section>
    </div>
  </div>
}

export function Accueil(props: Props) {
  if (props.moi?.role === 'CLIENT') return <EspaceClient {...props} />
  if (props.moi?.role === 'TRAVAILLEUR') return <><Espace {...props} moi={props.moi} /><Offres /></>
  if (props.moi?.role === 'ADMINISTRATEUR') return <Admin />
  return props.moi ? <Espace {...props} moi={props.moi} /> : <Visiteur inscrire={props.inscrire} />
}
