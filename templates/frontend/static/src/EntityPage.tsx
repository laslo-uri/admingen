import { FormEvent, useEffect, useMemo, useState } from 'react'
import { createEntity, deleteEntity, listEntities, searchEntities, updateEntity, Page } from './api'
import { useUi } from './ui'

type Field = {
  name: string
  label: string
  labelSr?: string
  type: string
  required: boolean
  searchable: boolean
  ref?: string
  jsonPath?: string
  searchPath?: string
  refDisplay?: string
  enumOptions?: readonly { value: string; label: string }[]
}

type EntityDef = {
  key: string
  label: string
  labelSr?: string
  singularLabel: string
  singularLabelSr?: string
  fields: readonly Field[]
}

type Row = Record<string, unknown> & { id?: number }

function fieldLabel(field: Field, locale: string): string {
  return locale === 'sr' && field.labelSr ? field.labelSr : field.label
}

export default function EntityPage({ entity }: { entity: EntityDef }) {
  const { t, locale } = useUi()
  const [page, setPage] = useState<Page<Row> | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [query, setQuery] = useState('')
  const [form, setForm] = useState<Record<string, string>>({})
  const [editingId, setEditingId] = useState<number | null>(null)

  const searchableFields = useMemo(
    () => entity.fields.filter(f => f.searchable && f.type === 'String' && f.searchPath),
    [entity]
  )
  const [searchField, setSearchField] = useState(searchableFields[0]?.name ?? '')
  const searchable = searchableFields.find(f => f.name === searchField) ?? searchableFields[0]
  const singular = locale === 'sr' && entity.singularLabelSr ? entity.singularLabelSr : entity.singularLabel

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
    setEditingId(null)
    setSearchField(entity.fields.find(f => f.searchable && f.type === 'String')?.name ?? '')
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

  function buildBody(): Record<string, unknown> {
    const body: Record<string, unknown> = {}
    for (const field of entity.fields) {
      const raw = form[field.name] ?? ''
      if (!raw) {
        if (field.required) throw new Error(t('required', { field: fieldLabel(field, locale) }))
        continue
      }
      if (field.ref) {
        body[field.jsonPath ?? field.name.replace(/Id$/, '')] = { id: Number(raw) }
      } else if (field.type === 'Integer' || field.type === 'Long') {
        body[field.name] = Number(raw)
      } else if (field.type === 'Boolean') {
        body[field.name] = raw === 'true'
      } else if (field.type === 'BigDecimal') {
        body[field.name] = raw
      } else {
        body[field.name] = raw
      }
    }
    return body
  }

  async function onSave(e: FormEvent) {
    e.preventDefault()
    try {
      setError(null)
      const body = buildBody()
      if (editingId != null) {
        await updateEntity(entity.key, editingId, body)
      } else {
        await createEntity(entity.key, body)
      }
      setForm({})
      setEditingId(null)
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  function startEdit(row: Row) {
    if (row.id == null) return
    const next: Record<string, string> = {}
    for (const field of entity.fields) {
      if (field.ref) {
        const refObj = row[field.jsonPath ?? field.name.replace(/Id$/, '')] as Record<string, unknown> | undefined
        next[field.name] = refObj?.id != null ? String(refObj.id) : ''
      } else if (field.type === 'LocalDateTime') {
        const v = row[field.name]
        next[field.name] = v == null ? '' : String(v).slice(0, 16)
      } else {
        const v = row[field.name]
        next[field.name] = v == null ? '' : String(v)
      }
    }
    setEditingId(row.id)
    setForm(next)
  }

  async function onDelete(id: number) {
    if (!window.confirm(t('confirmDelete'))) return
    try {
      setError(null)
      await deleteEntity(entity.key, id)
      if (editingId === id) {
        setEditingId(null)
        setForm({})
      }
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  function cellValue(row: Row, field: Field): string {
    if (field.ref) {
      const refObj = row[field.jsonPath ?? field.name.replace(/Id$/, '')] as Record<string, unknown> | undefined
      if (!refObj) return ''
      if (field.refDisplay && refObj[field.refDisplay] != null) {
        return String(refObj[field.refDisplay])
      }
      return refObj.id != null ? String(refObj.id) : ''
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
          {searchableFields.length > 1 && (
            <select value={searchable.name} onChange={e => setSearchField(e.target.value)}>
              {searchableFields.map(f => (
                <option key={f.name} value={f.name}>{fieldLabel(f, locale)}</option>
              ))}
            </select>
          )}
          <input
            placeholder={t('searchPlaceholder', { field: fieldLabel(searchable, locale) })}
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
                <th key={f.name}>{fieldLabel(f, locale)}</th>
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
                  <button type="button" className="ghost" onClick={() => startEdit(row)}>
                    {t('edit')}
                  </button>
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
        <h2>{editingId != null ? t('editEntity', { name: singular }) : t('newEntity', { name: singular })}</h2>
        <form onSubmit={onSave} className="form-grid">
          {entity.fields.map(f => (
            <label key={f.name}>
              <span>
                {fieldLabel(f, locale)}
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
            <button type="submit">{editingId != null ? t('saveChanges') : t('save')}</button>
            {editingId != null && (
              <button type="button" className="ghost" onClick={() => { setEditingId(null); setForm({}) }}>
                {t('cancel')}
              </button>
            )}
          </div>
        </form>
      </section>
    </div>
  )
}
