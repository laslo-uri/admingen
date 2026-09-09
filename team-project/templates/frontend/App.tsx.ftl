import { useState } from 'react'
import EntityPage from './EntityPage'
import { AppShell, useUi } from './ui'
import { EntityIcon } from './icons'

const ENUMS: Record<string, { value: string; label: string }[]> = {
<#list model.enumerations as en>
  '${en.name?js_string}': [
<#list en.literals as lit>
    { value: '${lit.name?js_string}', label: '${(lit.label!lit.name)?js_string}' }<#if lit?has_next>,</#if>
</#list>
  ]<#if en?has_next>,</#if>
</#list>
}

const ENTITIES = [
<#list model.entities as e>
  { key: '${e.tableName?js_string}', label: '${e.pluralLabel?js_string}', labelSr: '${e.pluralLabelSr?js_string}', singularLabel: '${e.label?js_string}', singularLabelSr: '${e.labelSr?js_string}',
    fields: [
<#list e.properties as p>
      { name: '${p.name?js_string}', label: '${p.humanLabel?js_string}', type: '${p.type?js_string}', required: ${(!p.nullable)?c}, searchable: ${p.searchable?c}, searchPath: '${p.columnName?replace("_", "-")?js_string}'<#if p.enumType>, enumOptions: ENUMS['${p.type?js_string}']</#if> }<#if p?has_next || e.references?filter(r -> r.manyToOne)?size gt 0>,</#if>
</#list>
<#list e.references?filter(r -> r.manyToOne) as r>
      { name: '${(r.name + "Id")?js_string}', label: '${r.target.label?js_string}', labelSr: '${r.target.labelSr?js_string}', type: 'Long', required: ${(!r.nullable)?c}, searchable: false, ref: '${r.target.tableName?js_string}', jsonPath: '${r.name?js_string}', refDisplay: '${r.target.displayNameProperty.name?js_string}' }<#if r?has_next>,</#if>
</#list>
    ]
  }<#if e?has_next>,</#if>
</#list>
] as const

type EntityKey = typeof ENTITIES[number]['key']

export default function App() {
  const { t, locale } = useUi()
  const [active, setActive] = useState<EntityKey>(ENTITIES[0].key)
  const current = ENTITIES.find(e => e.key === active)!
  const navLabel = (e: (typeof ENTITIES)[number]) => locale === 'sr' ? e.labelSr : e.label
  const title = locale === 'sr' ? current.labelSr : current.label

  return (
    <AppShell
      sidebar={(
        <>
          <div className="brand">
            <img className="logo" src="/favicon.svg" alt="" />
            <div>
              <strong>${model.title}</strong>
              <span>AdminGen</span>
            </div>
          </div>
          <nav>
            {ENTITIES.map(e => (
              <button
                key={e.key}
                className={e.key === active ? 'nav active' : 'nav'}
                onClick={() => setActive(e.key)}
              >
                <EntityIcon name={e.key} />
                {navLabel(e)}
              </button>
            ))}
          </nav>
        </>
      )}
    >
      <header className="page-header">
        <h1>{title}</h1>
        <p>{t('modelSubtitle', { name: '${model.name?js_string}' })}</p>
      </header>
      <EntityPage entity={current} />
    </AppShell>
  )
}
