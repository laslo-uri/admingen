import { createContext, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'

export type Locale = 'en' | 'sr'
export type Theme = 'light' | 'dark'

const LOCALES: readonly Locale[] = ['en', 'sr']
const THEMES: readonly Theme[] = ['dark', 'light']

type Dict = Record<string, string>

const STRINGS: Record<Locale, Dict> = {
  en: {
    product: 'AdminGen',
    generatedFrom: 'AdminGen · {name} model',
    hubSubtitle: 'One console · three case studies · API :{port}',
    modelSubtitle: 'CRUD view generated from model {name}',
    search: 'Search',
    searchPlaceholder: 'Search: {field}',
    reset: 'Reset',
    save: 'Save',
    saveChanges: 'Save changes',
    cancel: 'Cancel',
    edit: 'Edit',
    delete: 'Delete',
    confirmDelete: 'Delete this row?',
    newEntity: 'New {name}',
    editEntity: 'Edit {name}',
    required: 'Field {field} is required.',
    empty: 'No rows yet.',
    theme: 'Theme',
    themeLight: 'Light',
    themeDark: 'Dark',
    language: 'Language',
    menu: 'Menu',
    closeMenu: 'Close menu'
  },
  sr: {
    product: 'AdminGen',
    generatedFrom: 'AdminGen · model {name}',
    hubSubtitle: 'Jedna konzola · tri studije slučaja · API :{port}',
    modelSubtitle: 'CRUD prikaz iz modela {name}',
    search: 'Pretraga',
    searchPlaceholder: 'Pretraga: {field}',
    reset: 'Reset',
    save: 'Sačuvaj',
    saveChanges: 'Sačuvaj izmene',
    cancel: 'Otkaži',
    edit: 'Izmeni',
    delete: 'Obriši',
    confirmDelete: 'Obrisati ovaj red?',
    newEntity: 'Novi {name}',
    editEntity: 'Izmena: {name}',
    required: 'Polje {field} je obavezno.',
    empty: 'Nema redova.',
    theme: 'Tema',
    themeLight: 'Svetla',
    themeDark: 'Tamna',
    language: 'Jezik',
    menu: 'Meni',
    closeMenu: 'Zatvori meni'
  }
}

type UiValue = {
  locale: Locale
  theme: Theme
  setLocale: (locale: Locale) => void
  setTheme: (theme: Theme) => void
  t: (key: string, vars?: Record<string, string | number>) => string
}

const UiContext = createContext<UiValue | null>(null)

function readStored<T extends string>(key: string, fallback: T, allowed: readonly T[]): T {
  try {
    const value = localStorage.getItem(key) as T | null
    if (value && allowed.includes(value)) return value
  } catch {
    /* ignore */
  }
  return fallback
}

export function UiProvider({ children }: { children: ReactNode }) {
  const [locale, setLocaleState] = useState<Locale>(() => readStored('admingen-locale', 'en', LOCALES))
  const [theme, setThemeState] = useState<Theme>(() => readStored('admingen-theme', 'dark', THEMES))

  useEffect(() => {
    document.documentElement.lang = locale
    document.documentElement.dataset.theme = theme
    try {
      localStorage.setItem('admingen-locale', locale)
      localStorage.setItem('admingen-theme', theme)
    } catch {
      /* ignore */
    }
  }, [locale, theme])

  const value = useMemo<UiValue>(() => ({
    locale,
    theme,
    setLocale: setLocaleState,
    setTheme: setThemeState,
    t: (key, vars) => {
      let text = STRINGS[locale][key] ?? STRINGS.en[key] ?? key
      if (vars) {
        for (const [name, raw] of Object.entries(vars)) {
          text = text.split('{' + name + '}').join(String(raw))
        }
      }
      return text
    }
  }), [locale, theme])

  return <UiContext.Provider value={value}>{children}</UiContext.Provider>
}

export function useUi(): UiValue {
  const ctx = useContext(UiContext)
  if (!ctx) throw new Error('useUi must be used inside UiProvider')
  return ctx
}

function BarPicker<T extends string>({
  label,
  value,
  display,
  options,
  onChange
}: {
  label: string
  value: T
  display: string
  options: readonly { value: T; label: string }[]
  onChange: (value: T) => void
}) {
  const [open, setOpen] = useState(false)
  const box = useRef<HTMLDivElement>(null)

  useEffect(() => {
    function onPointer(event: MouseEvent) {
      if (!box.current?.contains(event.target as Node)) setOpen(false)
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', onPointer)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('mousedown', onPointer)
      document.removeEventListener('keydown', onKey)
    }
  }, [])

  return (
    <div className={'bar-picker' + (open ? ' open' : '')} ref={box}>
      <button
        type="button"
        className="bar-control"
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-label={label}
        onClick={() => setOpen(current => !current)}
      >
        <span className="bar-picker-label">{label}</span>
        <strong>{display}</strong>
        <span className="bar-picker-chevron" aria-hidden>▾</span>
      </button>
      {open ? (
        <ul className="bar-menu" role="listbox">
          {options.map(option => (
            <li key={option.value}>
              <button
                type="button"
                role="option"
                aria-selected={value === option.value}
                className={value === option.value ? 'active' : ''}
                onClick={() => {
                  onChange(option.value)
                  setOpen(false)
                }}
              >
                {option.label}
              </button>
            </li>
          ))}
        </ul>
      ) : null}
    </div>
  )
}

export function BarTools() {
  const { locale, theme, setLocale, setTheme, t } = useUi()
  return (
    <div className="bar-tools">
      <BarPicker
        label={t('language')}
        value={locale}
        display={locale.toUpperCase()}
        options={LOCALES.map(code => ({ value: code, label: code.toUpperCase() }))}
        onChange={setLocale}
      />
      <BarPicker
        label={t('theme')}
        value={theme}
        display={theme === 'dark' ? t('themeDark') : t('themeLight')}
        options={THEMES.map(name => ({
          value: name,
          label: name === 'dark' ? t('themeDark') : t('themeLight')
        }))}
        onChange={setTheme}
      />
    </div>
  )
}

export function AppShell({
  renderTabs,
  sidebar,
  children
}: {
  renderTabs?: () => ReactNode
  sidebar: ReactNode
  children: ReactNode
}) {
  const { t } = useUi()
  const [open, setOpen] = useState(false)

  useEffect(() => {
    function onResize() {
      if (window.matchMedia('(min-width: 861px)').matches) setOpen(false)
    }
    window.addEventListener('resize', onResize)
    return () => window.removeEventListener('resize', onResize)
  }, [])

  useEffect(() => {
    document.body.style.overflow = open ? 'hidden' : ''
    return () => { document.body.style.overflow = '' }
  }, [open])

  return (
    <div className={'shell' + (open ? ' nav-open' : '')}>
      <header className="app-bar">
        <img className="logo" src="/favicon.svg" alt="" />
        <span className="product">{t('product')}</span>
        {renderTabs ? <nav className="app-tabs desktop-tabs">{renderTabs()}</nav> : null}
        <BarTools />
        <button
          type="button"
          className="menu-btn"
          aria-expanded={open}
          aria-label={t('menu')}
          onClick={() => setOpen(value => !value)}
        >
          <span />
          <span />
          <span />
        </button>
      </header>
      {open ? (
        <button type="button" className="nav-backdrop" aria-label={t('closeMenu')} onClick={() => setOpen(false)} />
      ) : null}
      <div className="layout">
        <aside
          className="sidebar"
          onClick={event => {
            const target = event.target as HTMLElement
            if (target.closest('button.nav, button.app-tab')) setOpen(false)
          }}
        >
          {renderTabs ? <nav className="app-tabs mobile-tabs">{renderTabs()}</nav> : null}
          {sidebar}
        </aside>
        <main>{children}</main>
      </div>
    </div>
  )
}
