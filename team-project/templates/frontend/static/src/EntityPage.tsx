import { FormEvent, useEffect, useMemo, useState } from 'react'
import { createEntity, deleteEntity, listEntities, searchEntities, Page } from './api'
import { useUi } from './ui'

type Field = {
  name: string
  label: string
  type: string
  required: boolean
  searchable: boolean
  ref?: string
  jsonPath?: string
  searchPath?: string
  enumOptions?: readonly { value: string; label: string }[]
}

type EntityDef = {
  key: string
  label: string
  singularLabel: string
  fields: readonly Field[]
}

type Row = Record<string, unknown> & { id?: number }

export default function EntityPage({ entity }: { entity: EntityDef }) {
  const { t } = useUi()
  const [page, setPage] = useState<Page<Row> | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [query, setQuery] = useState('')
  const [form, setForm] = useState<Record<string, string>>({})

  const searchable = useMemo(
    () => entity.fields.find(f => f.searchable && f.type === 'String'),
    [entity]
  )

  async function load() {
    setError(null)
    try {
      setPage(await listEntities<Row>(entity.key))
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e))
    }
  }

  useEffect(() => {
    setForm({})
    setQuery('')
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [entity.key])

  async function onSearch(e: FormEvent) {
    e.preventDefault()
    if (!searchable?.searchPath) return
    try {
      setError(null)
      setPage(await searchEntities<Row>(entity.key, searchable.searchPath, query))
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  async function onCreate(e: FormEvent) {
    e.preventDefault()
    try {
      setError(null)
      const body: Record<string, unknown> = {}
      for (const field of entity.fields) {
        const raw = form[field.name] ?? ''
        if (!raw) {
          if (field.required) throw new Error(t('required', { field: field.label }))
          continue
        }
        if (field.ref) {
          body[field.jsonPath ?? field.name.replace(/Id$/, '')] = { id: Number(raw) }
        } else if (field.type === 'Integer' || field.type === 'Long') {
          body[field.name] = Number(raw)
        } else if (field.type === 'Boolean') {
          body[field.name] = raw === 'true'
        } else {
          body[field.name] = raw
        }
      }
      await createEntity(entity.key, body)
      setForm({})
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  async function onDelete(id: number) {
    try {
      setError(null)
      await deleteEntity(entity.key, id)
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  function cellValue(row: Row, field: Field): string {
    if (field.ref) {
      const refObj = row[field.jsonPath ?? field.name.replace(/Id$/, '')] as Record<string, unknown> | undefined
      return refObj ? String(refObj.id ?? '') : ''
    }
    const v = row[field.name]
    return v == null ? '' : String(v)
  }

  const rows = page?.content ?? []

  return (
    <div className="entity-page">
      {error && <div className="error">{error}</div>}

      {searchable && (
        <form className="toolbar" onSubmit={onSearch}>
          <input
            placeholder={t('searchPlaceholder', { field: searchable.label })}
            value={query}
            onChange={e => setQuery(e.target.value)}
          />
          <button type="submit">{t('search')}</button>
          <button type="button" className="ghost" onClick={() => void load()}>
            {t('reset')}
          </button>
        </form>
      )}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              {entity.fields.map(f => (
                <th key={f.name}>{f.label}</th>
              ))}
              <th></th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 && (
              <tr>
                <td colSpan={entity.fields.length + 2} className="empty">{t('empty')}</td>
              </tr>
            )}
            {rows.map(row => (
              <tr key={String(row.id)}>
                <td>{String(row.id)}</td>
                {entity.fields.map(f => (
                  <td key={f.name}>{cellValue(row, f)}</td>
                ))}
                <td>
                  <button className="danger" onClick={() => row.id != null && void onDelete(row.id)}>
                    {t('delete')}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <section className="create">
        <h2>{t('newEntity', { name: entity.singularLabel })}</h2>
        <form onSubmit={onCreate} className="form-grid">
          {entity.fields.map(f => (
            <label key={f.name}>
              <span>
                {f.label}
                {f.required ? ' *' : ''}
              </span>
              {f.type === 'Boolean' ? (
                <select
                  value={form[f.name] ?? ''}
                  onChange={e => setForm({ ...form, [f.name]: e.target.value })}
                >
                  <option value="">-</option>
                  <option value="true">true</option>
                  <option value="false">false</option>
                </select>
              ) : f.enumOptions ? (
                <select
                  value={form[f.name] ?? ''}
                  onChange={e => setForm({ ...form, [f.name]: e.target.value })}
                  required={f.required}
                >
                  <option value="">-</option>
                  {f.enumOptions.map(opt => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              ) : (
                <input
                  type={f.type === 'LocalDate' ? 'date' : f.type === 'LocalDateTime' ? 'datetime-local' : 'text'}
                  value={form[f.name] ?? ''}
                  onChange={e => setForm({ ...form, [f.name]: e.target.value })}
                  required={f.required}
                />
              )}
            </label>
          ))}
          <div className="form-actions">
            <button type="submit">{t('save')}</button>
          </div>
        </form>
      </section>
    </div>
  )
}
