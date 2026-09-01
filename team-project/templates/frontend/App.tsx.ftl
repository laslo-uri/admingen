import { useState } from 'react'
import EntityPage from './EntityPage'
import { AppShell, useUi } from './ui'
import { EntityIcon } from './icons'

const ENUMS: Record<string, { value: string; label: string }[]> = {
<#list model.enumerations as en>
  '${en.name}': [
<#list en.literals as lit>
    { value: '${lit.name}', label: '${lit.label!lit.name}' }<#if lit?has_next>,</#if>
</#list>
  ]<#if en?has_next>,</#if>
</#list>
}

const ENTITIES = [
<#list model.entities as e>
  { key: '${e.tableName}', label: '${e.pluralLabel}', singularLabel: '${e.label}',
    fields: [
<#list e.properties as p>
      { name: '${p.name}', label: '${p.name}', type: '${p.type}', required: ${(!p.nullable)?c}, searchable: ${p.searchable?c}, searchPath: '${p.columnName?replace("_", "-")}'<#if p.enumType>, enumOptions: ENUMS['${p.type}']</#if> }<#if p?has_next || e.references?filter(r -> r.manyToOne)?size gt 0>,</#if>
</#list>
<#list e.references?filter(r -> r.manyToOne) as r>
      { name: '${r.name}Id', label: '${r.target.label} (id)', type: 'Long', required: ${(!r.nullable)?c}, searchable: false, ref: '${r.target.tableName}', jsonPath: '${r.name}' }<#if r?has_next>,</#if>
</#list>
    ]
  }<#if e?has_next>,</#if>
</#list>
] as const

type EntityKey = typeof ENTITIES[number]['key']

export default function App() {
  const { t } = useUi()
  const [active, setActive] = useState<EntityKey>(ENTITIES[0].key)
  const current = ENTITIES.find(e => e.key === active)!

  return (
    <AppShell
      sidebar={(
        <>
          <div className="brand">
            <strong>${model.title}</strong>
            <span>AdminGen</span>
          </div>
          <nav>
            {ENTITIES.map(e => (
              <button
                key={e.key}
                className={e.key === active ? 'nav active' : 'nav'}
                onClick={() => setActive(e.key)}
              >
                <EntityIcon name={e.key} />
                {e.label}
              </button>
            ))}
          </nav>
        </>
      )}
    >
      <header className="page-header">
        <h1>{current.label}</h1>
        <p>{t('modelSubtitle', { name: '${model.name}' })}</p>
      </header>
      <EntityPage entity={current} />
    </AppShell>
  )
}
