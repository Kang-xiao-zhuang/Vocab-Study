<template>
  <BottomSheet :visible="visible" :title="$t('addto.title')" @close="$emit('close')">
    <p class="hint">{{ $t('addto.hint', { n: words.length }) }}</p>

    <div class="pick-list">
      <button
        v-for="b in books.books" :key="b.id" class="pick"
        :disabled="busy" @click="add(b.id)"
      >
        <span class="pk-accent" :style="{ background: b.color }"></span>
        <span class="pk-name">{{ b.name }}</span>
        <span class="pk-count">{{ $t('book.words', { n: b.total }) }}</span>
      </button>
    </div>

    <div class="new-row">
      <input v-model="newName" :placeholder="$t('addto.newPh')" maxlength="64" @keyup.enter="addNew" />
      <button class="new-go" :disabled="busy || !newName.trim()" @click="addNew">＋</button>
    </div>
  </BottomSheet>
</template>

<script>
import BottomSheet from './BottomSheet.vue'
import api from '../api'
import { toast } from '../toast'
import { useWordbooksStore } from '../stores/wordbooks'
import { t } from '../i18n'

export default {
  name: 'AddToWordbookSheet',
  components: { BottomSheet },
  props: {
    visible: { type: Boolean, default: false },
    words: { type: Array, default: () => [] } // [{term,phonetic,meaning,example,tags}]
  },
  emits: ['close', 'done'],
  setup() {
    return { books: useWordbooksStore() }
  },
  data() {
    return { busy: false, newName: '' }
  },
  watch: {
    visible(open) { if (open && this.books.books.length === 0) this.books.load() }
  },
  methods: {
    async add(wordbookId) {
      if (this.busy || !this.words.length) return
      this.busy = true
      try {
        const res = await api.createWords(wordbookId, this.words)
        await this.books.load()
        toast.success(t('addto.done', { n: res.added }))
        this.$emit('done')
        this.$emit('close')
      } catch (e) { /* interceptor toasts */ }
      finally { this.busy = false }
    },
    async addNew() {
      const name = this.newName.trim()
      if (!name || this.busy) return
      this.busy = true
      try {
        await this.books.add({ name })
        await this.books.load()
        const created = [...this.books.books].reverse().find(b => b.name === name)
        this.newName = ''
        if (created) await this.add(created.id)
      } catch (e) { /* interceptor toasts */ }
      finally { this.busy = false }
    }
  }
}
</script>

<style scoped>
.hint { font-size: 13px; color: var(--muted); margin-bottom: 4px; }
.pick-list { display: flex; flex-direction: column; gap: 8px; max-height: 40vh; overflow-y: auto; }
.pick {
  display: flex; align-items: center; gap: 10px; width: 100%; text-align: left; cursor: pointer;
  padding: 12px 14px; border: 1px solid var(--border); background: var(--card); border-radius: 12px; color: var(--text);
}
.pick:hover:not(:disabled) { border-color: var(--primary); }
.pick:disabled { opacity: .6; }
.pk-accent { width: 5px; align-self: stretch; border-radius: 999px; flex-shrink: 0; }
.pk-name { flex: 1; font-weight: 600; }
.pk-count { font-family: ui-monospace, monospace; font-size: 12px; color: var(--muted); }
.new-row { display: flex; gap: 8px; margin-top: 12px; }
.new-row input { flex: 1; }
.new-go { width: 46px; flex-shrink: 0; border: none; border-radius: 10px; background: var(--primary); color: #fff; font-size: 22px; cursor: pointer; }
.new-go:disabled { opacity: .5; }
</style>
