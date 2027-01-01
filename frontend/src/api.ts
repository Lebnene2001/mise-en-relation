export async function api<T = void>(chemin: string, methode = 'GET', corps?: object): Promise<T> {
  const entetes: Record<string, string> = { 'Content-Type': 'application/json' }
  if (methode !== 'GET') {
    await fetch('/api/csrf')
    entetes['X-XSRF-TOKEN'] = document.cookie.match(/XSRF-TOKEN=([^;]+)/)?.[1] ?? ''
  }
  const r = await fetch('/api' + chemin, { method: methode, headers: entetes, body: corps && JSON.stringify(corps) })
  const texte = await r.text()
  if (!r.ok) {
    let detail = `Erreur ${r.status} sur ${chemin}`
    try { detail = JSON.parse(texte).detail ?? detail } catch { /* réponse sans JSON */ }
    throw Object.assign(new Error(detail), { statut: r.status })
  }
  return (texte ? JSON.parse(texte) : undefined) as T
}
