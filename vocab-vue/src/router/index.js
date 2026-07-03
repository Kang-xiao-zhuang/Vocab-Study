import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
  { path: '/today', name: 'today', component: () => import('../views/TodayView.vue') },
  { path: '/study', name: 'study', component: () => import('../views/StudyView.vue') },
  { path: '/books', name: 'books', component: () => import('../views/WordbooksView.vue') },
  { path: '/books/:id', name: 'words', component: () => import('../views/WordsView.vue') },
  { path: '/word/:id', name: 'word', component: () => import('../views/WordDetailView.vue') },
  { path: '/roots', name: 'roots', component: () => import('../views/RootsView.vue') },
  { path: '/roots/:id', name: 'root', component: () => import('../views/RootFamilyView.vue') },
  { path: '/affix/:id', name: 'affix', component: () => import('../views/AffixFamilyView.vue') },
  { path: '/me', name: 'me', component: () => import('../views/ProfileView.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/today' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (auth.isAuthed && to.name === 'login') return { name: 'today' }
    return true
  }
  if (!auth.isAuthed) return { name: 'login' }
  return true
})

export default router
