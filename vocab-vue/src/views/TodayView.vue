<template>
  <div class="today">
    <div class="hello">
      <div class="hi">{{ $t('today.hi') }}</div>
      <div class="name">{{ auth.user ? auth.user.name : '' }}</div>
    </div>

    <!-- loading skeleton -->
    <template v-if="!stats">
      <div class="skeleton sk-hero"></div>
      <div class="skeleton sk-start"></div>
    </template>

    <template v-else>
      <!-- streak + the four rings, side by side -->
      <div class="hero card">
        <div class="streak">
          <div class="flame">🔥</div>
          <div class="streak-n">{{ stats.streak }}</div>
          <div class="streak-l">{{ $t('today.streak') }}</div>
        </div>
        <div class="rings">
          <div v-for="r in rings" :key="r.key" class="ring">
            <div class="ring-c">
              <svg viewBox="0 0 44 44">
                <circle class="rt" cx="22" cy="22" r="19" fill="none" stroke-width="4" />
                <circle
                  class="rp" cx="22" cy="22" r="19" fill="none" stroke-width="4" stroke-linecap="round"
                  :style="{ stroke: r.color }"
                  :stroke-dasharray="ringLen" :stroke-dashoffset="ringLen * (1 - r.pct / 100)"
                  transform="rotate(-90 22 22)"
                />
              </svg>
              <span class="ring-v">{{ r.value }}</span>
            </div>
            <span class="ring-l">{{ r.label }}</span>
          </div>
        </div>
      </div>

      <button class="start" :class="{ dim: todayRemaining === 0 }" @click="go">
        <span class="start-big">{{ todayRemaining > 0 ? $t('today.todo', { n: todayRemaining }) : $t('today.allDone') }}</span>
        <span class="start-sub">{{ subLine }}</span>
      </button>

      <button class="goal" @click="openGoal">
        <span>🎯 {{ $t('today.goal') }}</span>
        <span class="goal-val"><b>{{ stats.newLimit }}</b> {{ $t('today.goalUnit') }} ✎</span>
      </button>
    </template>

    <div class="quick">
      <button class="q" @click="$router.push('/books')">📚 {{ $t('nav.books') }}</button>
      <button class="q" @click="$router.push('/roots')">🧬 {{ $t('nav.roots') }}</button>
    </div>

    <BottomSheet :visible="showGoal" :title="$t('today.goalTitle')" @close="showGoal = false">
      <div class="goal-sheet">
        <div class="goal-big">{{ goalDraft }} <span>{{ $t('today.goalUnit') }}</span></div>
        <WheelPicker v-model="goalDraft" :min="5" :max="100" :step="5" />
        <button class="sheet-save" @click="saveGoal">{{ $t('common.save') }}</button>
      </div>
    </BottomSheet>
  </div>
</template>

<script>
import api from '../api'
import { toast } from '../toast'
import { t } from '../i18n'
import BottomSheet from '../components/BottomSheet.vue'
import WheelPicker from '../components/WheelPicker.vue'
import { useAuthStore } from '../stores/auth'

export default {
  name: 'TodayView',
  components: { BottomSheet, WheelPicker },
  setup() {
    return { auth: useAuthStore() }
  },
  data() {
    return { stats: null, ringLen: 2 * Math.PI * 19, showGoal: false, goalDraft: 20 }
  },
  computed: {
    newDone() { return this.stats ? (this.stats.newDone || 0) : 0 },
    newRemaining() { return this.stats ? (this.stats.newRemaining || 0) : 0 },
    reviewDone() { return this.stats ? (this.stats.reviewDone || 0) : 0 },
    reviewRemaining() { return this.stats ? (this.stats.reviewRemaining || 0) : 0 },
    todayRemaining() { return this.stats ? (this.stats.todayRemaining || 0) : 0 },
    accuracy() {
      if (!this.stats || !this.stats.todayReviewed) return 0
      return Math.round((this.stats.todayCorrect / this.stats.todayReviewed) * 100)
    },
    // The four rings that sit beside the streak.
    rings() {
      const s = this.stats || {}
      const total = s.total || 0
      const planDone = this.newDone + this.reviewDone
      const planTotal = planDone + this.todayRemaining
      const learned = s.learned || 0
      const mastered = s.mastered || 0
      return [
        { key: 'plan', label: this.$t('today.plan'), value: this.todayRemaining === 0 ? '✓' : this.todayRemaining,
          pct: planTotal ? (planDone / planTotal) * 100 : 100, color: '#2942ff' },
        { key: 'acc', label: this.$t('today.accuracy'), value: this.accuracy + '%', pct: this.accuracy, color: '#e6963c' },
        { key: 'learned', label: this.$t('me.learned'), value: learned, pct: total ? (learned / total) * 100 : 0, color: '#7b6cf0' },
        { key: 'mastered', label: this.$t('me.mastered'), value: mastered, pct: total ? (mastered / total) * 100 : 0, color: '#2fa66d' }
      ]
    },
    subLine() {
      if (this.todayRemaining > 0) return `🆕 ${this.newRemaining} · 🔁 ${this.reviewRemaining}`
      const tmr = this.stats ? (this.stats.tomorrowDue || 0) : 0
      return tmr > 0 ? this.$t('today.tomorrow', { n: tmr }) : this.$t('today.tomorrowNone')
    }
  },
  methods: {
    go() {
      this.$router.push(this.todayRemaining > 0 ? '/study' : '/books')
    },
    openGoal() {
      // Snap the current limit to the wheel's step (multiples of 5, 5..100).
      const cur = (this.stats && this.stats.newLimit) || 20
      this.goalDraft = Math.max(5, Math.min(100, Math.round(cur / 5) * 5))
      this.showGoal = true
    },
    async saveGoal() {
      try {
        const reviewLimit = (this.stats && this.stats.reviewLimit) || 200
        await api.saveSettings({ dailyNewLimit: this.goalDraft, dailyReviewLimit: reviewLimit })
        this.showGoal = false
        this.stats = await api.stats()
        toast.success(t('me.settingsSaved'))
      } catch (e) { /* interceptor toasts */ }
    }
  },
  async mounted() {
    try { this.stats = await api.stats() } catch (e) { /* interceptor toasts */ }
  }
}
</script>

<style scoped>
.today { display: flex; flex-direction: column; gap: 14px; }
.hello { margin: 6px 0 2px; }
.hi { font-size: 14px; color: var(--muted); }
.name { font-size: 26px; font-weight: 800; letter-spacing: -0.02em; }

.hero { display: flex; align-items: center; gap: 12px; padding: 16px 14px; }
.streak { display: flex; flex-direction: column; align-items: center; flex-shrink: 0; min-width: 46px; }
.flame { font-size: 26px; line-height: 1; }
.streak-n { font-size: 30px; font-weight: 800; font-variant-numeric: tabular-nums; line-height: 1.1; }
.streak-l { font-size: 11px; color: var(--muted); }

.rings { display: flex; flex: 1; justify-content: space-between; gap: 4px; }
.ring { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.ring-c { position: relative; width: 58px; height: 58px; }
.ring-c svg { width: 100%; height: 100%; display: block; }
.rt { stroke: var(--input); }
.rp { transition: stroke-dashoffset .5s cubic-bezier(.4,0,.2,1); }
.ring-v {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  font-size: 16px; font-weight: 800; color: var(--text); font-variant-numeric: tabular-nums;
}
.ring-l { font-size: 11px; color: var(--muted); white-space: nowrap; }

.start {
  border: none; cursor: pointer; text-align: left;
  background: var(--primary); color: #fff; border-radius: 18px; padding: 22px 20px;
  display: flex; flex-direction: column; gap: 4px; box-shadow: var(--shadow);
  transition: transform .12s;
}
.start:active { transform: scale(.98); }
.start.dim { background: var(--card); color: var(--text); border: 1px solid var(--border); box-shadow: none; }
.start-big { font-size: 22px; font-weight: 800; }
.start-sub { font-size: 13px; opacity: .85; font-variant-numeric: tabular-nums; }

.goal {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 16px; border: 1px solid var(--border); background: var(--card);
  border-radius: 14px; font-size: 14px; font-weight: 600; color: var(--text); cursor: pointer;
}
.goal:hover { border-color: var(--primary); }
.goal-val { color: var(--muted); font-weight: 600; }
.goal-val b { color: var(--primary); font-size: 16px; margin-right: 2px; }
.goal-sheet { display: flex; flex-direction: column; align-items: center; gap: 8px; }
.goal-big { font-size: 26px; font-weight: 800; }
.goal-big span { font-size: 14px; color: var(--muted); font-weight: 600; }
.goal-sheet .sheet-save { align-self: stretch; margin-top: 8px; padding: 13px; border: none; background: var(--primary); color: #fff; border-radius: 11px; font-size: 16px; font-weight: 700; cursor: pointer; }

.sk-hero { height: 92px; border-radius: 18px; }
.sk-start { height: 90px; border-radius: 18px; }

.quick { display: flex; gap: 10px; }
.q {
  flex: 1; padding: 12px; border: 1px solid var(--border); background: var(--input); color: var(--text);
  border-radius: 12px; font-size: 14px; font-weight: 600; cursor: pointer;
}
.q:hover { border-color: var(--primary); }
</style>
