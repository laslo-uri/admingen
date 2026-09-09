import { APP_NAME, SERVER_PORT } from './config'

const API_BASE = import.meta.env.VITE_API_BASE ?? ''

let apiPrefix = ''
let hintName = APP_NAME
let hintPort = SERVER_PORT

/** Hub tabs call this so each showcase talks to its own backend. */
export function configureApi(prefix: string, name: string, port: number): void {
  apiPrefix = prefix
  hintName = name
  hintPort = port
}

export type Page<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

function hint404(resource: string): string {
  return (
    `No /api/${resource} on this backend. ` +
    `Start the ${hintName} API on port ${hintPort} (not another showcase).`
  )
}

function hintDown(): string {
  return `${hintName} API is not running. Start generated backend on port ${hintPort}.`
}

async function readJson<T>(res: Response, resource: string): Promise<T> {
  const text = await res.text()
  const trimmed = text.trimStart()
  if (trimmed.startsWith('<')) {
    throw new Error(hintDown())
  }
  if (res.status === 404) throw new Error(hint404(resource))
  if (!res.ok) throw new Error(text || `Request failed: ${res.status}`)
  try {
    return JSON.parse(text) as T
  } catch {
    throw new Error(hintDown())
  }
}

async function apiFetch(path: string, init?: RequestInit): Promise<Response> {
  try {
    return await fetch(`${API_BASE}${apiPrefix}${path}`, init)
  } catch {
    throw new Error(hintDown())
  }
}

export async function listEntities<T>(resource: string, page = 0, size = 20): Promise<Page<T>> {
  const res = await apiFetch(`/api/${resource}?page=${page}&size=${size}`)
  return readJson<Page<T>>(res, resource)
}

export async function createEntity<T>(resource: string, body: unknown): Promise<T> {
  const res = await apiFetch(`/api/${resource}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  })
  return readJson<T>(res, resource)
}

export async function updateEntity<T>(resource: string, id: number, body: unknown): Promise<T> {
  const res = await apiFetch(`/api/${resource}/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  })
  return readJson<T>(res, resource)
}

export async function deleteEntity(resource: string, id: number): Promise<void> {
  const res = await apiFetch(`/api/${resource}/${id}`, { method: 'DELETE' })
  if (res.status === 204 || res.status === 200) return
  await readJson(res, resource)
}

export async function searchEntities<T>(
  resource: string,
  field: string,
  value: string,
  page = 0,
  size = 20
): Promise<Page<T>> {
  const res = await apiFetch(
    `/api/${resource}/search/by-${field}?value=${encodeURIComponent(value)}&page=${page}&size=${size}`
  )
  return readJson<Page<T>>(res, resource)
}
