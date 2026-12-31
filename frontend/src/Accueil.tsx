import { useEffect, useState } from 'react'
import { api } from './api'

type Moi = { id: string; role: string }
type Element = { id: string; nom: string }
type Profil = { quartierId: string; metierIds: string[]; disponibilites: unknown[]; statut: string }
type Props = { moi: Moi | null; prenom: string; inscrire: (role: string) => void; ouvrirProfil: () => void }

const SERVICES = [
  { nom: 'Ménage', icone: '🧹', texte: 'Pour la maison ou le bureau, une fois ou chaque semaine.', taches: ['Balayage et lavage des sols', 'Vaisselle et cuisine', 'Rangement et poussière'] },
  { nom: 'Gardiennage', icone: '🛡️', texte: 'De jour comme de nuit, selon vos horaires.', taches: ['Surveillance de l’entrée', 'Accueil des visiteurs', 'Rondes de nuit'] },
]
const QUARTIERS = ['Plateau', 'Yantala', 'Lazaret', 'Talladjé', 'Boukoki', 'Koira Kano', 'Goudel', 'Gamkalley']
const bloc = 'rounded-2xl border border-nuit/15 bg-white p-5'

function Visiteur({ inscrire }: Pick<Props, 'inscrire'>) {
  return <div className="space-y-10">
    <section className="rounded-3xl bg-nuit p-6 text-white md:p-10">
      <h2 className="max-w-xl text-4xl font-extrabold md:text-5xl">La bonne personne, dans votre quartier.</h2>
      <p className="mt-3 max-w-lg text-lg text-sable">Ménage et gardiennage à Niamey : trouvez de l’aide, ou proposez votre travail.</p>
      <div className="mt-6 flex flex-wrap gap-3">
        <button className="rounded-xl bg-soleil px-5 py-3 font-semibold text-white" onClick={() => inscrire('CLIENT')}>Je cherche un service</button>
        <button className="rounded-xl border-2 border-sable px-5 py-3 font-semibold" onClick={() => inscrire('TRAVAILLEUR')}>Je cherche du travail</button>
      </div>
    </section>
    <section className="grid gap-4 md:grid-cols-2">
      {SERVICES.map(s => <article key={s.nom} className={bloc}>
        <h3 className="text-2xl font-extrabold text-nuit">{s.icone} {s.nom}</h3>
        <p className="mt-1">{s.texte}</p>
        <ul className="mt-3 space-y-1">{s.taches.map(t => <li key={t}><span className="text-feuille">✓</span> {t}</li>)}</ul>
      </article>)}
    </section>
    <section>
      <h3 className="mb-3 text-2xl font-extrabold text-nuit">Comment ça marche</h3>
      <ol className="grid list-inside list-decimal gap-4 md:grid-cols-3">
        <li className={bloc}>Créez votre compte avec votre numéro de téléphone.</li>
        <li className={bloc}>Complétez votre profil : quartier, métiers, horaires.</li>
        <li className={bloc}>L’administrateur vérifie les profils des travailleurs.</li>
      </ol>
    </section>
    <section>
      <h3 className="mb-3 text-2xl font-extrabold text-nuit">Quartiers de départ</h3>
      <div className="flex flex-wrap gap-2">{QUARTIERS.map(q => <span key={q} className="rounded-full bg-sable px-4 py-2 font-semibold text-nuit">{q}</span>)}</div>
    </section>
  </div>
}

function Espace({ moi, prenom, ouvrirProfil }: Props & { moi: Moi }) {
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

  const etapes: [string, boolean][] = [['Compte activé', true], ['Nom et prénom', !!prenom],
    ...(travailleur ? [['Profil complété', !!profil], ['Horaires indiqués', !!profil?.disponibilites.length], ['Profil vérifié', profil?.statut === 'VERIFIE']] as [string, boolean][] : [])]
  const faites = etapes.filter(e => e[1]).length
  const salut = new Date().getHours() < 18 ? 'Bonjour' : 'Bonsoir'
  const role = travailleur ? 'Travailleur' : moi.role === 'CLIENT' ? 'Client' : 'Administration'
  const actions = moi.role === 'ADMINISTRATEUR' ? ['✅ Profils à vérifier', '📒 Journal', '🏘️ Métiers et quartiers']
    : [travailleur ? '📨 Offres reçues' : '➕ Publier une demande', '📋 Mes missions', '🔔 Notifications', '⭐ Évaluations']

  return <div className="space-y-6">
    <section className="rounded-3xl bg-nuit p-6 text-white">
      <p className="text-sable">Espace {role.toLowerCase()}</p>
      <h2 className="text-3xl font-extrabold">{salut} {prenom}</h2>
      {profil && <p className="mt-2 text-sable">Quartier : {quartiers.find(q => q.id === profil.quartierId)?.nom ?? '…'}. Métiers : {metiers.filter(m => profil.metierIds.includes(m.id)).map(m => m.nom).join(', ')}.</p>}
    </section>
    {erreur && <p role="alert" className="rounded-lg bg-red-100 p-3 text-red-800">{erreur}</p>}
    <div className="grid gap-4 md:grid-cols-3">
      <section className={bloc}>
        <h3 className="text-xl font-extrabold text-nuit">Mon compte : {faites} sur {etapes.length}</h3>
        <progress className="my-2 w-full accent-feuille" value={faites} max={etapes.length} />
        <ul className="space-y-1">{etapes.map(([n, ok]) => <li key={n} className={ok ? '' : 'text-stone-500'}>{ok ? '✅' : '⬜'} {n}</li>)}</ul>
        <button className="mt-4 w-full rounded-xl bg-soleil p-3 font-semibold text-white" onClick={ouvrirProfil}>Modifier mon profil</button>
      </section>
      <section className="md:col-span-2">
        <h3 className="mb-2 text-xl font-extrabold text-nuit">Mes actions</h3>
        <div className="grid grid-cols-2 gap-3">{actions.map(a => <div key={a} className={bloc}>
          <p className="font-semibold">{a}</p><p className="text-sm text-stone-500">Bientôt disponible</p>
        </div>)}</div>
      </section>
    </div>
    <section className={bloc}>
      <h3 className="text-xl font-extrabold text-nuit">Services ouverts</h3>
      <p>{metiers.map(m => m.nom).join(', ') || 'Aucun pour le moment'}</p>
    </section>
  </div>
}

export function Accueil(props: Props) {
  return props.moi ? <Espace {...props} moi={props.moi} /> : <Visiteur inscrire={props.inscrire} />
}
