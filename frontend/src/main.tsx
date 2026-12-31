import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api'
import { ProfilTravailleur } from './Profil'
import { Accueil } from './Accueil'
import './style.css'

type Moi = { id: string; role: string }
type Metier = { id: string; nom: string }
type Civile = { prenom: string; nom: string }
type Ecran = 'accueil' | 'connexion' | 'inscription' | 'code' | 'profil'

const champ = 'w-full rounded-lg border border-stone-300 bg-white p-3'
const bouton = 'w-full rounded-lg bg-nuit p-3 font-semibold text-white'
const carte = 'rounded-2xl bg-white p-4 text-center shadow'
const ICONES: Record<string, string> = { 'Ménage': '🧹', 'Gardiennage': '🛡️' }

function Formulaire({ titre, envoyer, children }: { titre: string; envoyer: (d: Record<string, string>) => Promise<void>; children: ReactNode }) {
  const [message, setMessage] = useState('')
  async function soumettre(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setMessage('')
    const donnees = Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>
    try { await envoyer(donnees) } catch (err) { setMessage((err as Error).message) }
  }
  return (
    <form onSubmit={soumettre} className="mx-auto max-w-sm space-y-3">
      <h2 className="text-xl font-bold">{titre}</h2>
      {children}
      {message && <p role="alert" className="rounded bg-red-100 p-2 text-red-800">{message}</p>}
    </form>
  )
}

function App() {
  const [moi, setMoi] = useState<Moi | null>(null)
  const [ecran, setEcran] = useState<Ecran>('accueil')
  const [role, setRole] = useState('CLIENT')
  const [telephone, setTelephone] = useState('')
  const [civile, setCivile] = useState<Civile>({ prenom: '', nom: '' })
  const [metiers, setMetiers] = useState<Metier[]>([])
  const [sansProfil, setSansProfil] = useState(false)
  const [info, setInfo] = useState('')

  useEffect(() => { api<Moi>('/moi').then(setMoi).catch(() => setMoi(null)) }, [])
  useEffect(() => {
    if (!moi) return
    api<Civile>('/moi/identite').then(setCivile).catch(e => setInfo(e.message))
    api<Metier[]>('/metiers').then(setMetiers).catch(e => setInfo(e.message))
  }, [moi])
  useEffect(() => {
    if (moi?.role !== 'TRAVAILLEUR' || ecran !== 'accueil') return
    api('/travailleurs/moi/profil').then(() => setSansProfil(false)).catch(e => setSansProfil(e.statut === 404))
  }, [moi, ecran])

  const aller = (e: Ecran) => { setInfo(''); setEcran(e) }
  const inscrire = (r: string) => { setRole(r); aller('inscription') }
  async function sortir() {
    try { await api('/deconnexion', 'POST') } catch (e) { setInfo((e as Error).message); return }
    setMoi(null); setCivile({ prenom: '', nom: '' }); setSansProfil(false); aller('accueil')
  }
  const tel = <input name="telephone" type="tel" aria-label="Téléphone" placeholder="Téléphone (8 chiffres)" required className={champ} />
  const code = (libelle: string) => <input name="codeSecret" type="password" inputMode="numeric" aria-label={libelle} placeholder={libelle} pattern="\d{6}" required className={champ} />

  let vue: ReactNode
  if (ecran === 'connexion') vue =
    <Formulaire key="c" titre="Connexion" envoyer={async d => { setMoi(await api<Moi>('/connexion', 'POST', d)); aller('accueil') }}>
      {tel}{code('Code secret (6 chiffres)')}<button className={bouton}>Se connecter</button>
    </Formulaire>
  else if (ecran === 'inscription') vue =
    <Formulaire key="i" titre="Créer un compte" envoyer={async d => { await api('/inscriptions', 'POST', d); setTelephone(d.telephone); aller('code') }}>
      {tel}
      <select name="role" aria-label="Profil" defaultValue={role} className={champ}>
        <option value="CLIENT">Je cherche un service</option>
        <option value="TRAVAILLEUR">Je cherche du travail</option>
      </select>
      <button className={bouton}>Recevoir le code</button>
    </Formulaire>
  else if (ecran === 'code') vue =
    <Formulaire key="k" titre="Vérification" envoyer={async d => { await api('/inscriptions/confirmation', 'POST', { ...d, telephone }); aller('connexion') }}>
      <p>1. Recopiez le code envoyé au {telephone}.</p>
      <input name="codeSms" inputMode="numeric" aria-label="Code reçu" placeholder="Code reçu par SMS" required className={champ} />
      <p>2. Inventez votre code secret et retenez-le.</p>
      {code('Inventez 6 chiffres')}<button className={bouton}>Activer mon compte</button>
    </Formulaire>
  else if (ecran === 'profil' && moi) vue = <div className="mx-auto max-w-sm space-y-6">
    <Formulaire key="n" titre="Mon identité" envoyer={async d => { await api('/moi/identite', 'PUT', d); setCivile(d as Civile); setInfo('Identité enregistrée') }}>
      <input key={'p' + civile.prenom} name="prenom" aria-label="Prénom" placeholder="Prénom" defaultValue={civile.prenom} required maxLength={60} className={champ} />
      <input key={'n' + civile.nom} name="nom" aria-label="Nom" placeholder="Nom" defaultValue={civile.nom} required maxLength={60} className={champ} />
      <button className={bouton}>Enregistrer</button>
    </Formulaire>
    {moi.role === 'TRAVAILLEUR' && <ProfilTravailleur metiers={metiers} />}
  </div>
  else vue = <Accueil moi={moi} prenom={civile.prenom} inscrire={inscrire} ouvrirProfil={() => aller('profil')} />

  return (
    <>
      <header className="bg-nuit text-white">
        <nav className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-2 p-3">
          <button className="text-lg font-extrabold" onClick={() => aller('accueil')}>🤝 Aiki Niamey</button>
          <div className="flex gap-4">
            {moi ? <button onClick={sortir}>Déconnexion</button> : <>
              <button onClick={() => aller('connexion')}>Connexion</button>
              <button className="rounded-lg bg-white px-3 py-1 font-semibold text-nuit" onClick={() => inscrire('CLIENT')}>S’inscrire</button>
            </>}
          </div>
        </nav>
      </header>
      <div className="tissage" />
      <main className="mx-auto max-w-5xl space-y-4 p-4">
        {info && <p role="status" className="rounded bg-stone-200 p-2">{info}</p>}
        {vue}
      </main>
      <footer className="mt-10 bg-nuit p-6 text-center text-sable">Aiki Niamey, prototype universitaire (TP IF0911, UAM)</footer>
    </>
  )
}

createRoot(document.getElementById('root')!).render(<App />)
