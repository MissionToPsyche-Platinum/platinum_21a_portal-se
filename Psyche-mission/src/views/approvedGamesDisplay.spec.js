import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import HomePage from './HomePage.vue'
import approvedBackendGames from '../utils/fixtures/approvedBackendGames.json'

function mockMatchMedia() {
  window.matchMedia = (query) => ({
    matches: false,
    media: query,
    addEventListener() {},
    removeEventListener() {},
    addListener() {},
    removeListener() {},
    dispatchEvent() {
      return false
    }
  })
}

function mountHomePage() {
  return mount(HomePage, {
    global: {
      stubs: {
        FeaturedGame: true,
        QuizModal: true,
        'router-link': {
          props: ['to'],
          template: '<a class="game-route"><slot /></a>'
        }
      }
    }
  })
}

describe('approved backend games on the portal', () => {
  let wrapper

  beforeEach(() => {
    localStorage.clear()
    mockMatchMedia()
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url) => {
        if (String(url).includes('/api/games')) {
          return {
            ok: true,
            json: async () => approvedBackendGames
          }
        }

        return { ok: false, json: async () => [] }
      })
    )
  })

  afterEach(() => {
    if (wrapper) {
      wrapper.unmount()
    }
    vi.unstubAllGlobals()
  })

  it('displays 100% of the approved games returned by the backend', async () => {
    const approvedResponse = await fetch('http://localhost:8080/api/games')
    const approvedGames = await approvedResponse.json()
    const approvedIds = approvedGames.map((game) => game.id)

    expect(approvedIds.length).toBeGreaterThan(0)
    expect(new Set(approvedIds).size).toBe(approvedIds.length)

    wrapper = mountHomePage()
    await wrapper.vm.$nextTick()

    const displayedIds = wrapper.vm.displayGames.map((game) => game.id)
    const displayedIdSet = new Set(displayedIds)
    const missingFromPortal = approvedIds.filter((id) => !displayedIdSet.has(id))

    expect(missingFromPortal, 'backend games missing from the portal').toEqual([])
    expect(displayedIdSet.size).toBe(approvedIds.length)
    expect(displayedIds.length / approvedIds.length).toBe(1)

    const renderedCards = wrapper.findAllComponents({ name: 'GameLink' })
    const renderedIds = renderedCards.map((card) => card.props('game').id)
    const missingCards = approvedIds.filter((id) => !renderedIds.includes(id))

    expect(missingCards, 'backend games without a catalog card').toEqual([])
    expect(new Set(renderedIds).size).toBe(approvedIds.length)

    approvedGames.forEach((game) => {
      expect(wrapper.text()).toContain(game.title)
    })
  })
})
