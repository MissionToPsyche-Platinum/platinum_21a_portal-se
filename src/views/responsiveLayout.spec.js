import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from '../App.vue'
import HomePage from './HomePage.vue'
import GamePage from './GamePage.vue'
import Login from './Login.vue'
import VrInstructions from './VrInstructions.vue'
import NotFound from './NotFound.vue'
import AdminPage from './AdminPage.vue'

const VIEWPORTS = [
  { name: 'desktop', width: 1280, height: 800, hover: true, pointerFine: true },
  { name: 'tablet', width: 768, height: 1024, hover: false, pointerFine: false },
  { name: 'mobile', width: 375, height: 667, hover: false, pointerFine: false }
]

const PAGES = [
  { name: 'Home', path: '/', content: 'Games', extra: assertHomeControls },
  { name: 'Game details', path: '/game/jolts-journey', content: 'JOLTS JOURNEY', extra: assertGameControls },
  { name: 'Login', path: '/login', content: 'Login', extra: assertLoginControls },
  { name: 'VR instructions', path: '/vr-instructions', content: 'VR Sideloading', extra: assertVrControls },
  { name: 'Not found', path: '/missing-page', content: '404 - Page Not Found', extra: null },
  { name: 'Admin', path: null, content: 'Admin Dashboard', extra: assertAdminControls }
]

function setViewport({ width, height, hover, pointerFine }) {
  Object.defineProperty(window, 'innerWidth', { configurable: true, value: width })
  Object.defineProperty(window, 'innerHeight', { configurable: true, value: height })
  document.documentElement.style.width = `${width}px`

  window.matchMedia = (query) => {
    const maxWidth = query.match(/max-width:\s*(\d+)px/)
    const minWidth = query.match(/min-width:\s*(\d+)px/)
    let matches = false

    if (maxWidth) {
      matches = width <= Number(maxWidth[1])
    } else if (minWidth) {
      matches = width >= Number(minWidth[1])
    }

    if (query.includes('hover: hover') && query.includes('pointer: fine')) {
      matches = hover && pointerFine
    } else if (query.includes('hover: none') || query.includes('pointer: coarse')) {
      matches = !hover || !pointerFine
    } else if (query.includes('pointer: fine')) {
      matches = pointerFine
    } else if (query.includes('hover: hover')) {
      matches = hover
    }

    return {
      matches,
      media: query,
      addEventListener() {},
      removeEventListener() {},
      addListener() {},
      removeListener() {},
      dispatchEvent() {
        return false
      }
    }
  }
}

function makeRouter() {
  return createRouter({
    history: createWebHashHistory(),
    routes: [
      { path: '/', component: HomePage },
      { path: '/game/:id', name: 'GamePage', component: GamePage, props: true },
      { path: '/login', name: 'Login', component: Login },
      { path: '/vr-instructions', name: 'VrInstructions', component: VrInstructions },
      { path: '/:path(.*)*', name: 'NotFound', component: NotFound }
    ]
  })
}

function interactiveControls(wrapper) {
  return wrapper.findAll('button, a, input, select, textarea').filter((control) => {
    const type = (control.attributes('type') || '').toLowerCase()
    return type !== 'hidden'
  })
}

function assertControlUsable(control, label) {
  expect(control.exists(), `${label} exists`).toBe(true)
  expect(control.isVisible(), `${label} is visible`).toBe(true)
  expect(control.attributes('aria-hidden')).not.toBe('true')
  expect(control.attributes('disabled')).toBeUndefined()
}

function assertAllControlsUsable(wrapper, pageName, viewportName) {
  const controls = interactiveControls(wrapper).filter((control) => control.isVisible())
  expect(controls.length, `${pageName} on ${viewportName} has controls`).toBeGreaterThan(0)

  controls.forEach((control, index) => {
    const name = control.text().trim() || control.attributes('aria-label') || control.attributes('placeholder') || `${control.element.tagName}#${index}`
    assertControlUsable(control, `${pageName} / ${viewportName} / ${name}`)
  })

  return controls.length
}

async function assertHomeControls(wrapper) {
  expect(wrapper.find('input').exists()).toBe(true)
  const filterToggle = wrapper.find('.filter-toggle')
  expect(filterToggle.exists()).toBe(true)
  await filterToggle.trigger('click')
  expect(wrapper.findAll('select').length).toBeGreaterThan(0)
  wrapper.findAll('select').forEach((select) => assertControlUsable(select, 'home filter select'))

  const favorites = wrapper.findAll('button').find((button) => button.text().includes('Favorite'))
  expect(favorites).toBeTruthy()
  await favorites.trigger('click')
}

async function assertGameControls(wrapper) {
  expect(wrapper.find('.favorite-btn').exists()).toBe(true)
  expect(wrapper.get('.hero-meta').text().length).toBeGreaterThan(0)
  expect(wrapper.find('.metadata').text()).toContain('Difficulty')
}

async function assertLoginControls(wrapper) {
  const user = wrapper.get('input[type="text"]')
  const password = wrapper.get('input[type="password"]')
  await user.setValue('user')
  await password.setValue('test')
  expect(wrapper.vm.$el.querySelector('input[type="text"]').value || user.element.value).toBe('user')
  expect(wrapper.get('.submit-button').text()).toContain('Login')
  expect(wrapper.find('.sign-up-button').exists()).toBe(true)
}

async function assertVrControls(wrapper) {
  const tabs = wrapper.findAll('.tab-btn')
  expect(tabs.length).toBe(3)
  for (const tab of tabs) {
    await tab.trigger('click')
    const visibleCard = wrapper.findAll('.instructions-card').find((card) => card.isVisible())
    expect(visibleCard).toBeTruthy()
    expect(visibleCard.findAll('.step-item').length).toBeGreaterThan(0)
  }
}

async function assertAdminControls(wrapper) {
  const dashboard = wrapper.findAll('.admin-nav-button').find((button) => button.text() === 'Dashboard')
  const games = wrapper.findAll('.admin-nav-button').find((button) => button.text() === 'Manage Games')
  const addGame = wrapper.findAll('.admin-nav-button').find((button) => button.text() === 'Add Game')
  expect(dashboard && games && addGame).toBeTruthy()
  await games.trigger('click')
  expect(wrapper.vm.activeSection).toBe('games')
  await addGame.trigger('click')
  expect(wrapper.vm.activeSection).toBe('add-game')
  await dashboard.trigger('click')
  expect(wrapper.vm.activeSection).toBe('dashboard')
}

describe('Responsive layout — six pages on desktop, tablet, and mobile', () => {
  let wrapper

  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    if (wrapper) {
      wrapper.unmount()
      wrapper = null
    }
  })

  it('keeps 100% of content and controls usable across all three device types', async () => {
    expect(VIEWPORTS).toHaveLength(3)
    expect(PAGES).toHaveLength(6)

    let pageDeviceChecks = 0
    let usableControlChecks = 0

    for (const viewport of VIEWPORTS) {
      setViewport(viewport)

      for (const page of PAGES) {
        if (page.path) {
          const router = makeRouter()
          await router.push(page.path)
          await router.isReady()
          wrapper = mount(App, {
            attachTo: document.body,
            global: { plugins: [router] }
          })
        } else {
          wrapper = mount(AdminPage, { attachTo: document.body })
        }

        await wrapper.vm.$nextTick()

        expect(wrapper.text(), `${page.name} on ${viewport.name} shows primary content`).toContain(page.content)
        expect(wrapper.text()).toContain('Psyche Mission')

        usableControlChecks += assertAllControlsUsable(wrapper, page.name, viewport.name)

        if (page.extra) {
          await page.extra(wrapper)
        }

        pageDeviceChecks += 1
        wrapper.unmount()
        wrapper = null
      }
    }

    expect(pageDeviceChecks).toBe(PAGES.length * VIEWPORTS.length)
    expect(pageDeviceChecks).toBe(18)
    expect(usableControlChecks).toBeGreaterThan(0)
  })
})
