<template>
  <div class="today">
    <div class="hello">
      <div class="hi">{{ $t('today.hi') }}</div>
      <div class="name">{{ auth.user ? auth.user.name : '' }}</div>
    </div>

    <!-- loading skeleton -->
    <template v-if="!stats">
      <div class="skeleton sk-streak"></div>
      <div class="skeleton sk-start"></div>
      <div class="grid">
        <div v-for="i in 4" :key="i" class="skeleton sk-cell"></div>
      </div>
    </template>

    <template v-else>
      <div class="streak-card card">
        <div class="flame">🔥</div>
        <div class="streak-n">{{ stats.streak }}</div>
        <div class="streak-l">{{ $t('today.streak') }}</div>
      </div>

      <button class="start" :class="{ dim: due === 0 }" @click="$router.push('/study')">
        <span class="start-big">{{ due > 0 ? $t('today.review', { n: due }) : $t('today.allDone') }}</span>
        <span class="start-sub">{{ due > 0 ? $t('today.start') : $t('today.addMore') }}</span>
      </button>

      <div class="grid">
        <div class="cell card"><b>{{ stats.todayReviewed }}</b><span>{{ $t('today.reviewed') }}</span></div>
        <div class="cell card"><b>{{ accuracy }}%</b><span>{{ $t('today.accuracy') }}</span></div>
        <div class="cell card"><b>{{ stats.learned }}</b><span>{{ $t('me.learned') }}</span></div>
        <div class="cell card"><b>{{ stats.mistakes }}</b><span>{{ $t('me.mistakes') }}</span></div>
      </div>
    </template>

    <div class="quick">
      <button class="q" @click="$router.push('/books')">📚 {{ $t('nav.books') }}</button>
      <button class="q" @click="$router.push('/roots')">🧬 {{ $t('nav.roots') }}</button>
    </div>
  </div>
</template>

<script>
import api from '../api'
import { useAuthStore } from '../stores/auth'

export default {
  name: 'TodayView',
  setup() {
    return { auth: useAuthStore() }
  },
  data() {
    return { stats: null }
  },
  computed: {
    due() { return this.stats ? this.stats.due : 0 },
    accuracy() {
      if (!this.stats || !this.stats.todayReviewed) return 0
      return Math.round((this.stats.todayCorrect / this.stats.todayReviewed) * 100)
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

.streak-card { display: flex; align-items: center; gap: 12px; padding: 16px 18px; }
.flame { font-size: 30px; }
.streak-n { font-size: 34px; font-weight: 800; font-variant-numeric: tabular-nums; }
.streak-l { font-size: 14px; color: var(--muted); align-self: flex-end; margin-bottom: 8px; }

.start {
  border: none; cursor: pointer; text-align: left;
  background: var(--primary); color: #fff; border-radius: 18px; padding: 22px 20px;
  display: flex; flex-direction: column; gap: 4px; box-shadow: var(--shadow);
  transition: transform .12s;
}
.start:active { transform: scale(.98); }
.start.dim { background: var(--card); color: var(--text); border: 1px solid var(--border); }
.start-big { font-size: 22px; font-weight: 800; }
.start-sub { font-size: 13px; opacity: .85; }

.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.cell { text-align: center; padding: 14px 8px; }
.cell b { display: block; font-size: 22px; font-weight: 700; font-variant-numeric: tabular-nums; }
.cell span { font-size: 12px; color: var(--muted); }

.sk-streak { height: 78px; }
.sk-start { height: 90px; border-radius: 18px; }
.sk-cell { height: 66px; }

.quick { display: flex; gap: 10px; }
.q {
  flex: 1; padding: 12px; border: 1px solid var(--border); background: var(--input); color: var(--text);
  border-radius: 12px; font-size: 14px; font-weight: 600; cursor: pointer;
}
.q:hover { border-color: var(--primary); }
</style>
