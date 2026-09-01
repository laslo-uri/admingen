import { useState } from 'react'
import EntityPage from './EntityPage'
import { configureApi } from './api'
import { AppShell, useUi } from './ui'
import { EntityIcon, TabIcon } from './icons'

const SHOWCASES = [
<#list models as model>
  {
    slug: '${model.slug}',
    name: '${model.name}',
    title: '${model.title}',
    serverPort: ${model.serverPort?c},
    entities: [
<#list model.entities as e>
      { key: '${e.tableName}', label: '${e.pluralLabel}', singularLabel: '${e.label}',
        fields: [
<#list e.properties as p>
          { name: '${p.name}', label: '${p.name}', type: '${p.type}', required: ${(!p.nullable)?c}, searchable: ${p.searchable?c}, searchPath: '${p.columnName?replace("_", "-")}'<#if p.enumType>, enumOptions: [
<#list p.enumRef.literals as lit>
            { value: '${lit.name}', label: '${lit.label!lit.name}' }<#if lit?has_next>,</#if>
</#list>
          ]</#if> }<#if p?has_next || e.references?filter(r -> r.manyToOne)?size gt 0>,</#if>
</#list>
<#list e.references?filter(r -> r.manyToOne) as r>
          { name: '${r.name}Id', label: '${r.target.label} (id)', type: 'Long', required: ${(!r.nullable)?c}, searchable: false, ref: '${r.target.tableName}', jsonPath: '${r.name}' }<#if r?has_next>,</#if>
</#list>
        ]
      }<#if e?has_next>,</#if>
</#list>
    ]
  }<#if model?has_next>,</#if>
</#list>
] as const

type Showcase = (typeof SHOWCASES)[number]
type EntityDef = Showcase['entities'][number]

configureApi('/' + SHOWCASES[0].slug, SHOWCASES[0].title, SHOWCASES[0].serverPort)

export default function App() {
  const { t } = useUi()
  const [showcase, setShowcase] = useState<Showcase>(SHOWCASES[0])
  const [entityKey, setEntityKey] = useState<string>(SHOWCASES[0].entities[0].key)
  const current = (showcase.entities.find(e => e.key === entityKey) ?? showcase.entities[0]) as EntityDef

  function openShowcase(next: Showcase) {
    configureApi('/' + next.slug, next.title, next.serverPort)
    setShowcase(next)
    setEntityKey(next.entities[0].key)
  }

  return (
    <AppShell
      renderTabs={() => SHOWCASES.map(item => (
        <button
          key={item.slug}
          className={item.slug === showcase.slug ? 'app-tab active' : 'app-tab'}
          onClick={() => openShowcase(item)}
        >
          <TabIcon slug={item.slug} />
          <span>{item.title}</span>
        </button>
      ))}
      sidebar={(
        <>
          <div className="brand">
            <strong>{showcase.title}</strong>
            <span>{t('generatedFrom', { name: showcase.name })}</span>
          </div>
          <nav>
            {showcase.entities.map(e => (
              <button
                key={e.key}
                className={e.key === current.key ? 'nav active' : 'nav'}
                onClick={() => setEntityKey(e.key)}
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
        <p>{t('hubSubtitle', { port: showcase.serverPort })}</p>
      </header>
      <EntityPage key={showcase.slug + ':' + current.key} entity={current} />
    </AppShell>
  )
}
