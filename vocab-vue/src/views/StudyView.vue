<template>
  <div class="study-page">
    <div class="view-head">
      <h2 class="view-title">{{ $t('study.title') }}</h2>
      <select v-model="scope" class="scope" @change="reload">
        <option value="">{{ $t('study.allBooks') }}</option>
        <option value="wrong">{{ $t('study.mistakes') }}</option>
        <option v-for="b in books.books" :key="b.id" :value="String(b.id)">{{ b.name }}</option>
      </select>
    </div>

    <div class="mode-seg">
      <button :class="{ active: mode === 'recognize' }" @click="setMode('recognize')">{{ $t('study.modeRecognize') }}</button>
      <button :class="{ active: mode === 'reverse' }" @click="setMode('reverse')">{{ $t('study.modeReverse') }}</button>
      <button :class="{ active: mode === 'spell' }" @click="setMode('spell')">{{ $t('study.modeSpell') }}</button>
    </div>

    <div v-if="loading" class="app-loading"><span class="spinner"></span></div>

    <div v-else-if="!current" class="done-box">
      <div class="done-emoji">🎉</div>
      <p>{{ finished ? $t('study.done') : (scope === 'wrong' ? $t('study.noMistakes') : $t('study.noDue')) }}</p>
      <p v-if="finished" class="score">{{ $t('study.score', { right: right, total: questions.length }) }}</p>
      <button class="btn-primary" @click="reload">{{ $t('study.title') }}</button>
    </div>

    <div v-else class="study-wrap">
      <div class="remaining">{{ $t('study.remaining', { n: questions.length - i }) }}</div>

      <!-- prompt -->
      <div class="prompt">
        <template v-if="mode === 'recognize'">
          <div class="p-term">{{ current.term }}</div>
          <div v-if="current.phonetic" class="p-phon">{{ current.phonetic }}</div>
          <button class="speak-btn" @click="speakCurrent" aria-label="Play">🔊</button>
        </template>
        <template v-else>
          <div class="p-meaning">{{ shortMeaning(current.meaning) }}</div>
          <div v-if="answered" class="p-answer">
            {{ current.term }}
            <button class="speak-inline" @click="speakCurrent" aria-label="Play">🔊</button>
          </div>
        </template>
      </div>

      <!-- spell mode -->
      <div v-if="mode === 'spell'" class="spell">
        <input
          ref="spellInput" v-model="typed" class="spell-input" :class="spellClass"
          :disabled="answered" :placeholder="$t('study.typePlaceholder')" autocapitalize="off" autocomplete="off"
          @keyup.enter="checkSpell"
        />
        <button v-if="!answered" class="btn-primary" :disabled="!typed.trim()" @click="checkSpell">{{ $t('study.checkAnswer') }}</button>
      </div>

      <!-- choice modes -->
      <div v-else class="options-grid">
        <button
          v-for="(opt, idx) in choices"
          :key="idx"
          class="option"
          :class="optionClass(opt)"
          :disabled="answered"
          @click="choose(opt)"
        >{{ mode === 'recognize' ? shortMeaning(opt) : opt }}</button>
      </div>

      <button v-if="answered && !lastCorrect" class="btn-primary next" @click="next">{{ $t('study.next') }}</button>
    </div>
  </div>
</template>

<script>
import api from '../api'
import { tap, buzz } from '../haptics'
import { useWordbooksStore } from '../stores/wordbooks'

export default {
  name: 'StudyView',
  setup() {
    return { books: useWordbooksStore() }
  },
  data() {
    return {
      scope: this.$route.query.book ? String(this.$route.query.book) : '',
      mode: localStorage.getItem('vocab-quiz-mode') || 'recognize',
      questions: [], i: 0, chosen: null, answered: false, typed: '',
      loading: true, finished: false, right: 0, lastCorrect: false
    }
  },
  computed: {
    current() { return this.questions[this.i] || null },
    choices() { return this.mode === 'reverse' ? (this.current.termOptions || []) : (this.current.options || []) },
    correctValue() { return this.mode === 'reverse' ? this.current.term : this.current.meaning },
    spellClass() {
      if (!this.answered) return ''
      return this.lastCorrect ? 'correct' : 'wrong'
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
      } catch (e) { /* TTS unavailable */ }
    },
    speakCurrent() { if (this.current) this.speak(this.current.term) },
    shortMeaning(text) {
      if (!text) return ''
      const parts = String(text).split(/[\n;；]/).map(s => s.trim()).filter(Boolean)
      return parts.slice(0, 2).join('；') || String(text).trim()
    },
    setMode(m) {
      this.mode = m
      localStorage.setItem('vocab-quiz-mode', m)
      this.reload()
    },
    optionClass(opt) {
      if (!this.answered) return ''
      if (opt === this.correctValue) return 'correct'
      if (opt === this.chosen) return 'wrong'
      return 'dim'
    },
    async reload() {
      this.loading = true
      this.finished = false
      this.i = 0
      this.right = 0
      this.resetCard()
      try {
        const params = {}
        if (this.scope === 'wrong') params.wrong = true
        else if (this.scope) params.wordbookId = Number(this.scope)
        this.questions = await api.quiz(params)
        this.afterShow()
      } catch (e) {
        this.questions = []
      } finally {
        this.loading = false
      }
    },
    resetCard() {
      this.chosen = null
      this.answered = false
      this.typed = ''
      this.lastCorrect = false
    },
    afterShow() {
      // Auto-speak only in recognize mode (other modes would reveal the answer).
      if (this.current && this.mode === 'recognize') this.speakCurrent()
      if (this.current && this.mode === 'spell') this.$nextTick(() => { if (this.$refs.spellInput) this.$refs.spellInput.focus() })
    },
    grade(correct) {
      this.answered = true
      this.lastCorrect = correct
      if (correct) { this.right++; tap(14) } else { buzz([0, 30, 40, 30]) }
      api.grade(this.current.id, correct ? 'good' : 'again').catch(() => {})
      if (correct) {
        const at = this.i
        setTimeout(() => { if (this.i === at && this.answered) this.next() }, 500)
      }
    },
    choose(opt) {
      if (this.answered) return
      this.chosen = opt
      this.grade(opt === this.correctValue)
    },
    checkSpell() {
      if (this.answered || !this.typed.trim()) return
      this.grade(this.typed.trim().toLowerCase() === (this.current.term || '').toLowerCase())
    },
    next() {
      this.i++
      this.resetCard()
      if (this.i >= this.questions.length) {
        this.finished = true
        this.books.load()
      } else {
        this.afterShow()
      }
    }
  },
  async mounted() {
    if (this.books.books.length === 0) await this.books.load()
    await this.reload()
  }
}
</script>

<style scoped>
.study-page { height: 100%; display: flex; flex-direction: column; }
.view-head { display: flex; align-items: center; gap: 10px; margin: 4px 0 10px; flex-shrink: 0; }
.view-head .view-title { margin: 0; flex: 1; }
.scope { width: auto; max-width: 55%; padding: 7px 10px; font-size: 13px; border-radius: 9px; }

.mode-seg { display: flex; gap: 6px; margin-bottom: 12px; flex-shrink: 0; }
.mode-seg button {
  flex: 1; padding: 7px; border: 1px solid var(--border); background: var(--input);
  color: var(--muted); border-radius: 9px; font-size: 13px; font-weight: 600; cursor: pointer;
}
.mode-seg button.active { background: var(--primary); color: #fff; border-color: var(--primary); }

.done-box { text-align: center; padding: 40px 16px; color: var(--muted); }
.done-emoji { font-size: 44px; margin-bottom: 8px; }
.done-box p { margin-bottom: 12px; }
.done-box .score { font-size: 18px; font-weight: 700; color: var(--text); }
.done-box .btn-primary { margin-top: 10px; }

.study-wrap { flex: 1; min-height: 0; display: flex; flex-direction: column; padding-bottom: 4px; }
.remaining { text-align: center; font-size: 13px; color: var(--muted); margin-bottom: 10px; flex-shrink: 0; }
/* Blank: the word floats on paper — no card, no shadow, just big type. */
.prompt {
  flex: 1; min-height: 0;
  padding: 12px; text-align: center; margin-bottom: 14px;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px;
}
.p-term { font-size: clamp(40px, 12vw, 56px); font-weight: 700; letter-spacing: -0.03em; line-height: 1; }
.p-phon { font-family: var(--mono, ui-monospace); font-size: 14px; color: var(--muted); }
.p-meaning { font-size: 26px; font-weight: 700; letter-spacing: -0.01em; line-height: 1.35; }
.p-answer { font-size: 20px; font-weight: 800; color: var(--income); margin-top: 8px; display: flex; align-items: center; gap: 8px; }
.speak-btn { margin-top: 6px; width: 44px; height: 44px; border-radius: 50%; border: 1px solid var(--border); background: var(--input); color: var(--text); font-size: 20px; cursor: pointer; }
.speak-btn:hover { border-color: var(--primary); }
.speak-inline { width: 32px; height: 32px; border-radius: 50%; border: 1px solid var(--border); background: var(--input); color: var(--text); font-size: 15px; cursor: pointer; }

.options-grid { flex: 1; min-height: 0; display: grid; grid-template-columns: 1fr 1fr; grid-template-rows: 1fr 1fr; gap: 12px; }
.option {
  min-height: 0; padding: 14px; border: 1.5px solid var(--border); background: var(--card);
  color: var(--text); border-radius: 16px; font-size: 18px; font-weight: 600; letter-spacing: -0.01em;
  cursor: pointer; transition: border-color .12s, color .12s, transform .1s;
  display: flex; align-items: center; justify-content: center; text-align: center; word-break: break-word; overflow: hidden;
}
.option:hover:not(:disabled) { border-color: var(--primary); transform: translateY(-1px); }
.option:disabled { cursor: default; }
.option.correct { border-color: var(--income); color: var(--income); }
.option.wrong { border-color: var(--expense); color: var(--expense); }
.option.dim { opacity: .35; }

.spell { display: flex; flex-direction: column; gap: 12px; }
.spell-input { text-align: center; font-size: 20px; padding: 14px; letter-spacing: .04em; }
.spell-input.correct { border-color: var(--income); color: var(--income); }
.spell-input.wrong { border-color: var(--expense); color: var(--expense); }

.btn-primary { padding: 13px; border: none; background: var(--primary); color: #fff; border-radius: 11px; font-size: 16px; font-weight: 700; cursor: pointer; }
.btn-primary:hover:not(:disabled) { background: var(--primary-dark); }
.btn-primary:disabled { opacity: .5; cursor: not-allowed; }
.next { margin-top: 14px; }
</style>
