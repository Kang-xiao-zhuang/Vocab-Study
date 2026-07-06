import { reactive } from 'vue'

// Pronunciation: real recorded voice via Youdao dictvoice (any word, no key),
// with a graceful fallback to the browser's built-in TTS if the audio can't play.
const AKEY = 'vocab-accent'
export const speakState = reactive({ accent: localStorage.getItem(AKEY) === 'uk' ? 'uk' : 'us' })

export function setAccent(a) {
  speakState.accent = a === 'uk' ? 'uk' : 'us'
  localStorage.setItem(AKEY, speakState.accent)
}

let current = null

function tts(word) {
  try {
    const s = window.speechSynthesis
    if (!s) return
    s.cancel()
    const u = new SpeechSynthesisUtterance(word)
    u.lang = speakState.accent === 'uk' ? 'en-GB' : 'en-US'
    u.rate = 0.9
    s.speak(u)
  } catch (e) { /* no speech support */ }
}

/** Optional `type` override: 2 = US, 1 = UK. Defaults to the saved accent. */
export function speakWord(word, type) {
  const w = (word || '').trim()
  if (!w) return
  const t = type != null ? type : (speakState.accent === 'uk' ? 1 : 2)
  try {
    if (current) { current.pause() }
    current = new Audio('https://dict.youdao.com/dictvoice?audio=' + encodeURIComponent(w) + '&type=' + t)
    current.play().catch(() => tts(w)) // autoplay blocked / network error → TTS
  } catch (e) {
    tts(w)
  }
}
