<template>
  <div>
    <h2 class="view-title">{{ $t('root.title') }}</h2>
    <p class="sub">{{ $t('root.subtitle') }}</p>

    <div class="seg">
      <button :class="{ active: mode === 'roots' }" @click="mode = 'roots'">{{ $t('root.tabRoots') }}</button>
      <button :class="{ active: mode === 'affixes' }" @click="switchAffixes">{{ $t('root.tabAffixes') }}</button>
    </div>

    <!-- Roots -->
    <template v-if="mode === 'roots'">
      <div v-if="loading" class="sk-wrap">
        <div v-for="i in 9" :key="i" class="skeleton sk-card"></div>
      </div>
      <div v-else-if="roots.length === 0" class="empty">{{ $t('root.none') }}</div>
      <div v-else class="az-wrap">
        <div class="root-groups">
          <div v-for="g in groups" :key="g.letter" :id="'root-sec-' + g.letter" class="az-group">
            <div class="az-head">{{ g.letter }}</div>
            <div class="root-list">
              <button
                v-for="r in g.items" :key="r.id" class="card root-card"
                @click="$router.push({ name: 'root', params: { id: r.id } })"
              >
                <div class="rc-main">
                  <div class="rc-code">{{ r.code }}</div>
                  <div class="rc-mean">{{ r.meaning }}</div>
                </div>
                <div class="rc-count">{{ $t('root.wordCount', { n: r.wordCount }) }}</div>
                <span class="rc-arrow">›</span>
              </button>
            </div>
          </div>
        </div>
        <nav
          class="az-rail" ref="rail" aria-label="A-Z index"
          @touchstart.prevent="railTouch" @touchmove.prevent="railTouch" @touchend="railEnd"
        >
          <button
            v-for="(L, i) in letters" :key="L" class="az-btn" :class="{ on: activeLetter === L }"
            :style="letterStyle(i)" @click="pressLetter(L)"
          >{{ L }}</button>
        </nav>
        <div v-if="activeLetter" :key="activeLetter" class="az-bubble">{{ activeLetter }}</div>
      </div>
    </template>

    <!-- Affixes -->
    <template v-else>
      <div v-if="affixLoading" class="sk-wrap">
        <div v-for="i in 8" :key="i" class="skeleton sk-card"></div>
      </div>
      <div v-else-if="affixes.length === 0" class="empty">{{ $t('root.noneAffix') }}</div>
      <template v-else>
        <div v-for="group in affixGroups" :key="group.kind" class="afx-group">
          <div class="afx-head">{{ group.kind === 'prefix' ? $t('root.prefix') : $t('root.suffix') }}</div>
          <div class="root-list">
            <button
              v-for="a in group.items" :key="a.id" class="card root-card"
              @click="$router.push({ name: 'affix', params: { id: a.id } })"
            >
              <div class="rc-main">
                <div class="rc-code">{{ a.code }}</div>
                <div class="rc-mean">{{ a.meaning }}</div>
              </div>
              <div class="rc-count">{{ $t('root.wordCount', { n: examples(a.examples).length }) }}</div>
              <span class="rc-arrow">›</span>
            </button>
          </div>
        </div>
      </template>
    </template>
  </div>
</template>

<script>
import api from '../api'
import { tap } from '../haptics'

export default {
  name: 'RootsView',
  data() {
    return { mode: 'roots', roots: [], loading: true, affixes: [], affixLoading: false, affixLoaded: false, activeLetter: null }
  },
  computed: {
    groups() {
      const map = {}
      const letterOf = (code) => {
        const ch = (code || '#')[0].toUpperCase()
        return /[A-Z]/.test(ch) ? ch : '#'
      }
      const sorted = [...this.roots].sort((a, b) => (a.code || '').localeCompare(b.code || ''))
      for (const r of sorted) {
        const L = letterOf(r.code)
        ;(map[L] = map[L] || []).push(r)
      }
      return Object.keys(map).sort().map(letter => ({ letter, items: map[letter] }))
    },
    letters() {
      return this.groups.map(g => g.letter)
    },
    activeIdx() {
      return this.activeLetter == null ? -1 : this.letters.indexOf(this.activeLetter)
    },
    affixGroups() {
      const pre = this.affixes.filter(a => a.kind === 'prefix')
      const suf = this.affixes.filter(a => a.kind === 'suffix')
      const out = []
      if (pre.length) out.push({ kind: 'prefix', items: pre })
      if (suf.length) out.push({ kind: 'suffix', items: suf })
      return out
    }
  },
  methods: {
    examples(str) {
      return (str || '').split(';').map(s => s.trim()).filter(Boolean).map(pair => {
        const sp = pair.indexOf(' ')
        return sp < 0 ? { w: pair, m: '' } : { w: pair.slice(0, sp), m: pair.slice(sp + 1) }
      })
    },
    jump(letter) {
      const el = document.getElementById('root-sec-' + letter)
      if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    },
    // iOS-style fisheye: the active letter and its neighbours bulge out toward the list
    letterStyle(i) {
      if (this.activeIdx < 0) return {}
      const d = Math.abs(i - this.activeIdx)
      if (d > 2) return {}
      const scale = [2.0, 1.5, 1.2][d]
      const shift = [16, 10, 5][d]
      return { transform: `translateX(-${shift}px) scale(${scale})`, color: 'var(--primary)' }
    },
    pressLetter(L) {
      this.activeLetter = L
      this.jump(L)
      clearTimeout(this._bt)
      this._bt = setTimeout(() => { this.activeLetter = null }, 650)
    },
    railTouch(e) {
      const t = e.touches && e.touches[0]
      if (!t || !this.$refs.rail) return
      const rect = this.$refs.rail.getBoundingClientRect()
      let idx = Math.floor(((t.clientY - rect.top) / rect.height) * this.letters.length)
      idx = Math.max(0, Math.min(idx, this.letters.length - 1))
      const L = this.letters[idx]
      if (L && L !== this.activeLetter) {
        this.activeLetter = L
        this.jump(L)
        tap(6)
      }
    },
    railEnd() {
      clearTimeout(this._bt)
      this._bt = setTimeout(() => { this.activeLetter = null }, 350)
    },
    async switchAffixes() {
      this.mode = 'affixes'
      if (this.affixLoaded) return
      this.affixLoading = true
      try {
        this.affixes = await api.listAffixes()
        this.affixLoaded = true
      } catch (e) { /* interceptor toasts */ }
      finally { this.affixLoading = false }
    }
  },
  async mounted() {
    try { this.roots = await api.listRoots() } catch (e) { /* interceptor toasts */ }
    finally { this.loading = false }
  }
}
</script>

<style scoped>
.view-title { margin-bottom: 2px; }
.sub { font-size: 13px; color: var(--muted); margin-bottom: 14px; }

.seg { display: flex; gap: 8px; margin-bottom: 16px; }
.seg button {
  flex: 1; padding: 8px; border: 1px solid var(--border); background: var(--input);
  color: var(--muted); border-radius: 9px; font-size: 13px; font-weight: 600; cursor: pointer;
}
.seg button.active { background: var(--primary); color: #fff; border-color: var(--primary); }

.az-wrap { position: relative; }
.root-groups { padding-right: 14px; }
.az-group { margin-bottom: 6px; }
.az-head {
  position: sticky; top: 0; z-index: 1;
  font-family: ui-monospace, monospace; font-size: 12px; font-weight: 700; color: var(--primary);
  padding: 6px 2px; background: var(--bg); letter-spacing: .06em;
}
/* A-Z index: fixed to the right edge, vertically centred */
.az-rail {
  position: fixed; right: 6px; top: 50%; transform: translateY(-50%); z-index: 20;
  display: flex; flex-direction: column; gap: 3px; padding: 8px 4px;
  touch-action: none; user-select: none;
}
.az-btn {
  background: none; border: none; cursor: pointer; padding: 0 5px;
  font-family: ui-monospace, monospace; font-size: 13px; font-weight: 700;
  color: var(--muted); line-height: 1.35; border-radius: 5px;
  transform-origin: right center;
  transition: transform .16s cubic-bezier(.34, 1.56, .64, 1), color .16s ease;
}
.az-btn.on, .az-btn:hover, .az-btn:active { color: var(--primary); }
/* big-letter feedback bubble (iOS-style), pops in on each letter change */
.az-bubble {
  position: fixed; left: 50%; top: 50%; z-index: 30;
  width: 100px; height: 100px; border-radius: 26px;
  background: var(--primary); color: #fff; font-size: 54px; font-weight: 800;
  display: grid; place-items: center; pointer-events: none;
  box-shadow: var(--frame-shadow);
  animation: az-pop .22s cubic-bezier(.34, 1.56, .64, 1);
}
@keyframes az-pop {
  from { opacity: 0; transform: translate(-50%, -50%) scale(.5); }
  to   { opacity: 1; transform: translate(-50%, -50%) scale(1); }
}
.az-bubble { transform: translate(-50%, -50%); }
@media (prefers-reduced-motion: reduce) {
  .az-btn { transition: none; }
  .az-bubble { animation: none; }
}

.root-list { display: flex; flex-direction: column; gap: 10px; }
.root-card {
  width: 100%; display: flex; align-items: center; gap: 12px; cursor: pointer; text-align: left;
  padding: 16px; border: 1px solid var(--border); background: var(--card); border-radius: 16px;
  color: var(--text); transition: border-color .12s, transform .1s;
}
.root-card:hover { border-color: var(--primary); transform: translateY(-1px); }
.rc-main { flex: 1; min-width: 0; }
.rc-code { font-size: 24px; font-weight: 700; letter-spacing: -0.02em; color: var(--primary); }
.rc-mean { font-size: 14px; color: var(--muted); margin-top: 3px; }
.rc-count { font-family: ui-monospace, monospace; font-size: 12px; color: var(--muted); white-space: nowrap; }
.rc-arrow { font-size: 22px; color: var(--muted); line-height: 1; }

.afx-group { margin-bottom: 18px; }
.afx-head { font-family: ui-monospace, monospace; font-size: 11px; letter-spacing: .18em; text-transform: uppercase; color: var(--muted); margin-bottom: 8px; }
</style>
