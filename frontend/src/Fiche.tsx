import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'

type Donnees = Record<string, any>
const champ = 'w-full rounded-md border border-slate-300 bg-white p-3'

export function Fiche({ role }: { role: string }) {
  const [f, setF] = useState<Donnees | null>(null)
  const [quartiers, setQuartiers] = useState<{ id: string; nom: string }[]>([])
  const [message, setMessage] = useState('')
  const signaler = (e: unknown) => setMessage((e as Error).message)
  useEffect(() => {
    api<Donnees>('/moi/fiche').then(setF).catch(signaler)
    api<{ id: string; nom: string }[]>('/quartiers').then(setQuartiers).catch(signaler)
  }, [])
  if (!f) return <p>{message || 'Chargement…'}</p>
  const client = role === 'CLIENT'
  const changer = (nom: string, v: unknown) => setF({ ...f, [nom]: v })

  const saisie = (nom: string, libelle: string, obligatoire = false, type = 'text') =>
    <label className="block">{libelle}{obligatoire ? ' *' : ''}
      <input type={type} required={obligatoire} value={f[nom] ?? ''} onChange={e => changer(nom, e.target.value)} className={champ} />
    </label>
  const choix = (nom: string, libelle: string, options: string[], obligatoire = false) =>
    <label className="block">{libelle}{obligatoire ? ' *' : ''}
      <select required={obligatoire} value={f[nom] ?? ''} onChange={e => changer(nom, e.target.value || null)} className={champ}>
        <option value="">Choisir…</option>
        {options.map(o => <option key={o}>{o}</option>)}
      </select>
    </label>

  async function enregistrer(e: FormEvent) {
    e.preventDefault()
    setMessage('')
    try {
      await api('/moi/fiche', 'PUT', { ...f, experience: f!.experience === '' || f!.experience == null ? null : Number(f!.experience) })
      setMessage('Informations enregistrées.')
    } catch (err) { signaler(err) }
  }

  return (
    <form onSubmit={enregistrer} className="space-y-3">
      <h2 className="text-xl font-bold text-nuit">Mes coordonnées{client ? '' : ' et mon parcours'}</h2>
      {client && <>
        {choix('typeClient', 'Vous êtes', ['Particulier', 'Entreprise'], true)}
        <label className="block">Quartier *
          <select required value={f.quartierId ?? ''} onChange={e => changer('quartierId', e.target.value || null)} className={champ}>
            <option value="">Choisir…</option>
            {quartiers.map(q => <option key={q.id} value={q.id}>{q.nom}</option>)}
          </select>
        </label>
      </>}
      {saisie('adresse', 'Adresse ou repère', client)}
      {saisie('telephone2', 'Second numéro à contacter', false, 'tel')}
      {!client && <>
        {choix('sexe', 'Sexe (facultatif)', ['Femme', 'Homme'])}
        <fieldset><legend>Langues parlées *</legend>
          {['Français', 'Haoussa', 'Zarma'].map(l => <label key={l} className="mr-4 inline-flex items-center gap-2 p-2">
            <input type="checkbox" className="h-5 w-5" checked={f.langues.includes(l)}
              onChange={e => changer('langues', e.target.checked ? [...f.langues, l] : f.langues.filter((x: string) => x !== l))} />{l}
          </label>)}
        </fieldset>
        {saisie('experience', 'Années d’expérience', false, 'number')}
        <label className="block">Présentation
          <textarea rows={3} maxLength={500} value={f.presentation ?? ''} onChange={e => changer('presentation', e.target.value)} className={champ} />
        </label>
        <p className="rounded-md bg-sable p-3">Pièce d’identité : visible seulement par vous et l’administrateur.</p>
        {choix('pieceType', 'Type de pièce', ['Carte d’identité', 'Passeport', 'Permis de conduire'])}
        {saisie('pieceNumero', 'Numéro de la pièce')}
        {saisie('urgenceNom', 'Personne à prévenir en cas d’urgence')}
        {saisie('urgenceTelephone', 'Son numéro', false, 'tel')}
      </>}
      <button className="w-full rounded-md bg-nuit p-3 font-semibold text-white">Enregistrer</button>
      {message && <p role="status" className="rounded-md bg-sable p-3">{message}</p>}
    </form>
  )
}
