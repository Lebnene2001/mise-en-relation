import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api'
import { ProfilTravailleur } from './Profil'
import './style.css'

type Moi = { id: string; role: string }
const champ = 'w-full rounded-lg border border-stone-300 bg-white p-3'
const bouton = 'w-full rounded-lg bg-orange-700 p-3 font-semibold text-white'
const lien = 'w-full p-2 text-orange-800 underline'

/** Formulaire commun : affiche les erreurs renvoyées par l'API. */
function Formulaire({ titre, envoyer, children }: { titre: string; envoyer: (d: Record<string, string>) => Promise<void>; children: ReactNode }) {
  const [message, setMessage] = useState('')
  async function soumettre(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setMessage('')
    const donnees = Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>
    try { await envoyer(donnees) } catch (err) { setMessage((err as Error).message) }
  }
  return (
    <form onSubmit={soumettre} className="space-y-3">
      <h2 className="text-xl font-bold">{titre}</h2>
      {children}
      {message && <p role="alert" className="rounded bg-red-100 p-2 text-red-800">{message}</p>}
    </form>
  )
}

function Accueil({ moi, sortir }: { moi: Moi; sortir: () => void }) {
  const [civile, setCivile] = useState<{ prenom: string; nom: string } | null>(null)
  const [metiers, setMetiers] = useState<{ id: string; nom: string }[]>([])
  const [info, setInfo] = useState('')
  useEffect(() => {
    api<{ prenom: string; nom: string }>('/moi/identite').then(setCivile).catch(e => setInfo(e.message))
    api<{ id: string; nom: string }[]>('/metiers').then(setMetiers).catch(e => setInfo(e.message))
  }, [])
  if (!civile) return <p>{info || 'Chargement…'}</p>
  return (
    <div className="space-y-5">
      <p className="font-semibold">Bonjour {civile.prenom} ({moi.role.toLowerCase()})</p>
      <Formulaire titre="Mon identité" envoyer={async d => { await api('/moi/identite', 'PUT', d); setCivile(d as typeof civile); setInfo('Enregistré') }}>
        <input name="prenom" aria-label="Prénom" placeholder="Prénom" defaultValue={civile.prenom} required maxLength={60} className={champ} />
        <input name="nom" aria-label="Nom" placeholder="Nom" defaultValue={civile.nom} required maxLength={60} className={champ} />
        <button className={bouton}>Enregistrer</button>
      </Formulaire>
      {info && <p role="status">{info}</p>}
      {moi.role === 'TRAVAILLEUR' && <ProfilTravailleur metiers={metiers} />}
      <div className="grid grid-cols-2 gap-3">
        {metiers.map(m => <div key={m.id} className="rounded-xl bg-white p-4 text-center font-semibold shadow">{m.nom}</div>)}
      </div>
      <button className={lien} onClick={async () => { await api('/deconnexion', 'POST'); sortir() }}>Se déconnecter</button>
    </div>
  )
}

function App() {
  const [moi, setMoi] = useState<Moi | null>(null)
  const [ecran, setEcran] = useState<'connexion' | 'inscription' | 'code'>('connexion')
  const [telephone, setTelephone] = useState('')
  useEffect(() => { api<Moi>('/moi').then(setMoi).catch(() => setMoi(null)) }, [])
  const tel = <input name="telephone" type="tel" aria-label="Téléphone" placeholder="Téléphone (8 chiffres)" required className={champ} />
  const secret = <input name="codeSecret" type="password" inputMode="numeric" aria-label="Code secret" placeholder="Code secret (6 chiffres)" pattern="\d{6}" required className={champ} />

  let vue: ReactNode
  if (moi) vue = <Accueil moi={moi} sortir={() => { setMoi(null); setEcran('connexion') }} />
  else if (ecran === 'connexion') vue = <>
    <Formulaire key="c" titre="Connexion" envoyer={async d => setMoi(await api<Moi>('/connexion', 'POST', d))}>
      {tel}{secret}<button className={bouton}>Se connecter</button>
    </Formulaire>
    <button className={lien} onClick={() => setEcran('inscription')}>Créer un compte</button>
  </>
  else if (ecran === 'inscription') vue = <>
    <Formulaire key="i" titre="Créer un compte" envoyer={async d => { await api('/inscriptions', 'POST', d); setTelephone(d.telephone); setEcran('code') }}>
      {tel}
      <select name="role" aria-label="Profil" className={champ}>
        <option value="CLIENT">Je cherche un service</option>
        <option value="TRAVAILLEUR">Je cherche du travail</option>
      </select>
      <button className={bouton}>Recevoir le code</button>
    </Formulaire>
    <button className={lien} onClick={() => setEcran('connexion')}>J’ai déjà un compte</button>
  </>
  else vue = <Formulaire key="k" titre="Vérification" envoyer={async d => { await api('/inscriptions/confirmation', 'POST', { ...d, telephone }); setEcran('connexion') }}>
      <p>1. Recopiez le code que nous venons d’envoyer au {telephone}.</p>
      <input name="codeSms" inputMode="numeric" aria-label="Code reçu" placeholder="Code reçu par SMS (6 chiffres)" required className={champ} />
      <p>2. Inventez votre code secret de 6 chiffres. Retenez-le : il servira à chaque connexion.</p>
      <input name="codeSecret" type="password" inputMode="numeric" aria-label="Nouveau code secret" placeholder="Inventez 6 chiffres" pattern="\d{6}" required className={champ} />
      <button className={bouton}>Activer mon compte</button>
    </Formulaire>

  return (
    <main className="mx-auto max-w-sm space-y-4 p-5">
      <h1 className="text-center text-2xl font-extrabold text-orange-800">Mise en relation · Niamey</h1>
      {vue}
    </main>
  )
}

createRoot(document.getElementById('root')!).render(<App />)
