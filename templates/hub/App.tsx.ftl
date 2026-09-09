import { useState } from 'react'
import EntityPage from './EntityPage'
import { configureApi } from './api'
import { AppShell, useUi } from './ui'
import { EntityIcon, TabIcon } from './icons'

const SHOWCASES = [
<#list models as model>
  {
    slug: '${model.slug?js_string}',
    name: '${model.name?js_string}',
    title: '${model.title?js_string}',
    serverPort: ${model.serverPort?c},
    entities: [
<#list model.entities as e>
      { key: '${e.tableName?js_string}', label: '${e.pluralLabel?js_string}', labelSr: '${e.pluralLabelSr?js_string}', singularLabel: '${e.label?js_string}', singularLabelSr: '${e.labelSr?js_string}',
        fields: [
<#list e.properties as p>
          { name: '${p.name?js_string}', label: '${p.humanLabel?js_string}', type: '${p.type?js_string}', required: ${(!p.nullable)?c}, searchable: ${p.searchable?c}, searchPath: '${p.columnName?replace("_", "-")?js_string}'<#if p.enumType>, enumOptions: [
<#list p.enumRef.literals as lit>
            { value: '${lit.name?js_string}', label: '${(lit.label!lit.name)?js_string}' }<#if lit?has_next>,</#if>
</#list>
          ]</#if> }<#if p?has_next || e.references?filter(r -> r.manyToOne)?size gt 0>,</#if>
</#list>
<#list e.references?filter(r -> r.manyToOne) as r>
          { name: '${(r.name + "Id")?js_string}', label: '${r.target.label?js_string}', labelSr: '${r.target.labelSr?js_string}', type: 'Long', required: ${(!r.nullable)?c}, searchable: false, ref: '${r.target.tableName?js_string}', jsonPath: '${r.name?js_string}', refDisplay: '${r.target.displayNameProperty.name?js_string}' }<#if r?has_next>,</#if>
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
  const { t, locale } = useUi()
  const [showcase, setShowcase] = useState<Showcase>(SHOWCASES[0])
  const [entityKey, setEntityKey] = useState<string>(SHOWCASES[0].entities[0].key)
  const current = (showcase.entities.find(e => e.key === entityKey) ?? showcase.entities[0]) as EntityDef
  const navLabel = (e: EntityDef) => locale === 'sr' ? e.labelSr : e.label
  const title = locale === 'sr' ? current.labelSr : current.label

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
            <img className="logo" src="/favicon.svg" alt="" />
            <div>
              <strong>{showcase.title}</strong>
              <span>{t('generatedFrom', { name: showcase.name })}</span>
            </div>
          </div>
          <nav>
            {showcase.entities.map(e => (
              <button
                key={e.key}
                className={e.key === current.key ? 'nav active' : 'nav'}
                onClick={() => setEntityKey(e.key)}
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
        <p>{t('hubSubtitle', { port: showcase.serverPort })}</p>
      </header>
      <EntityPage key={showcase.slug + ':' + current.key} entity={current} />
    </AppShell>
  )
}
