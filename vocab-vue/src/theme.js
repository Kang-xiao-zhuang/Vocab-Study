import { reactive } from 'vue'

const KEY = 'vocab-theme'

export const themes = [
  { key: 'dark', name: 'Dark', icon: '🌙' },
  { key: 'light', name: 'Light', icon: '☀️' },
  { key: 'duotone', name: 'Duotone', icon: '🎨' },
  { key: 'ocean', name: 'Ocean', icon: '🌊' },
  { key: 'forest', name: 'Forest', icon: '🌲' },
  { key: 'sunset', name: 'Sunset', icon: '🌅' },
  { key: 'rose', name: 'Rose', icon: '🌸' },
  { key: 'slate', name: 'Slate', icon: '🪨' }
]

export const themeState = reactive({ key: localStorage.getItem(KEY) || 'dark' })

function apply() {
  document.documentElement.setAttribute('data-theme', themeState.key)
}

export function initTheme() { apply() }

export function setTheme(key) {
  themeState.key = key
  localStorage.setItem(KEY, key)
  apply()
}

export function cycleTheme() {
  const i = themes.findIndex(t => t.key === themeState.key)
  setTheme(themes[(i + 1) % themes.length].key)
}
