<template>
  <div>
    <div class="more-subhead">
      <button class="page-back" @click="$router.push('/roots')" :aria-label="$t('common.back')">‹</button>
      <h2 class="view-title">{{ $t('root.title') }}</h2>
      <button v-if="affix" class="addbook-btn" @click="showAdd = true">＋ {{ $t('addto.btn') }}</button>
    </div>

    <AddToWordbookSheet :visible="showAdd" :words="addWords" @close="showAdd = false" />

    <div v-if="!affix" class="app-loading"><span class="spinner"></span></div>

    <template v-else>
      <div class="root-hero">
        <div class="rh-kicker">{{ affix.kind === 'prefix' ? $t('root.prefix') : $t('root.suffix') }}</div>
        <div class="rh-code">{{ affix.code }}</div>
        <div class="rh-mean">{{ affix.meaning }}</div>
      </div>

      <div class="fam-count">{{ $t('root.unlocked', { n: learnedCount, total: words.length }) }}</div>

      <div class="fam">
        <div
          v-for="w in words" :key="w.term"
          class="node" :class="{ open: openMap[w.term], learned: learnedMap[w.term] }"
          @click="tap(w)"
        >
          <span class="dot"></span>
          <div class="node-top">
            <span class="node-word">{{ w.term }}</span>
            <button class="say" @click.stop="speak(w.term)" aria-label="Play">🔊</button>
          </div>
          <div class="derive"><span class="final">{{ w.meaning }}</span></div>
        </div>
      </div>

      <p class="tap-hint">{{ $t('root.tapHint') }}</p>
    </template>
  </div>
</template>

<script>
import api from '../api'
import AddToWordbookSheet from '../components/AddToWordbookSheet.vue'

const LKEY = 'vocab-affix-learned'

export default {
  name: 'AffixFamilyView',
  components: { AddToWordbookSheet },
  data() {
    return { affix: null, words: [], openMap: {}, learnedMap: {}, showAdd: false }
  },
  computed: {
    id() { return Number(this.$route.params.id) },
    learnedCount() { return this.words.filter(w => this.learnedMap[w.term]).length },
    addWords() {
      const tag = this.affix ? this.affix.code : ''
      return this.words.map(w => ({ term: w.term, meaning: w.meaning, tags: tag }))
    }
  },
  methods: {
    speak(text) {
      try {
        const s = window.speechSynthesis
        if (!s || !text) return
        s.cancel()
        const u = new SpeechSynthesisUtterance(text)
        u.lang = 'en-US'; u.rate = 0.9
        s.speak(u)
      } catch (e) { /* ignore */ }
    },
    tap(w) {
      if (!this.openMap[w.term]) {
        this.openMap[w.term] = true
        this.speak(w.term)
      } else {
        this.learnedMap[w.term] = !this.learnedMap[w.term]
        this.persist()
      }
    },
    persist() {
      const arr = Object.keys(this.learnedMap).filter(k => this.learnedMap[k])
      localStorage.setItem(LKEY, JSON.stringify(arr))
    }
  },
  async mounted() {
    try {
      const saved = JSON.parse(localStorage.getItem(LKEY) || '[]')
      const m = {}
      saved.forEach(t => { m[t] = true })
      this.learnedMap = m
      const a = await api.getAffix(this.id)
      this.affix = a
      this.words = (a.examples || '').split(';').map(s => s.trim()).filter(Boolean).map(pair => {
        const sp = pair.indexOf(' ')
        return sp < 0 ? { term: pair, meaning: '' } : { term: pair.slice(0, sp), meaning: pair.slice(sp + 1) }
      })
    } catch (e) { /* interceptor toasts */ }
  }
}
</script>

<style scoped>
.more-subhead { display: flex; align-items: center; gap: 10px; margin: 4px 0 14px; }
.more-subhead .view-title { margin: 0; flex: 1; }
.addbook-btn {
  flex-shrink: 0; padding: 6px 12px; border: 1px solid var(--primary); background: var(--input);
  color: var(--primary); border-radius: 999px; font-size: 13px; font-weight: 600; cursor: pointer;
}
.addbook-btn:hover { background: var(--primary); color: #fff; }

.root-hero { margin-bottom: 6px; }
.rh-kicker { font-family: ui-monospace, monospace; font-size: 11px; letter-spacing: .22em; text-transform: uppercase; color: var(--muted); }
.rh-code { font-size: 44px; font-weight: 700; letter-spacing: -0.03em; color: var(--primary); line-height: 1; margin-top: 8px; }
.rh-mean { font-size: 18px; font-weight: 600; margin-top: 8px; }

.fam-count { font-family: ui-monospace, monospace; font-size: 12px; color: var(--muted); margin: 18px 0 12px; }

.fam { padding-left: 16px; border-left: 2px solid var(--border); margin-left: 4px; }
.node { position: relative; padding: 13px 0; border-bottom: 1px solid var(--border); cursor: pointer; }
.node:last-child { border-bottom: none; }
.node::before { content: ""; position: absolute; left: -23px; top: 22px; width: 11px; height: 2px; background: var(--border); }
.node .dot {
  position: absolute; left: -29px; top: 16px; width: 12px; height: 12px; border-radius: 50%;
  background: var(--bg); border: 2px solid var(--muted); transition: .18s;
}
.node.learned .dot { background: var(--primary); border-color: var(--primary); }
.node-top { display: flex; align-items: center; gap: 10px; }
.node-word { font-size: 22px; font-weight: 700; letter-spacing: -0.01em; }
.say { margin-left: auto; width: 32px; height: 32px; border-radius: 50%; border: 1px solid var(--border); background: var(--input); color: var(--text); font-size: 14px; cursor: pointer; flex-shrink: 0; }
.say:hover { border-color: var(--primary); }
.derive {
  font-size: 14px; line-height: 1.65; color: var(--muted);
  max-height: 0; overflow: hidden; opacity: 0; transition: max-height .28s ease, opacity .2s, margin-top .2s;
}
.node.open .derive { max-height: 120px; opacity: 1; margin-top: 9px; }
.derive .final { font-weight: 700; color: var(--text); }
.tap-hint { font-family: ui-monospace, monospace; font-size: 11px; color: var(--muted); text-align: center; margin-top: 16px; }
</style>
