import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import GamePage from './GamePage.vue'
import gameData from '../assets/games.json'

vi.mock('qrcode', () => ({
  default: {
    toDataURL: vi.fn().mockResolvedValue('data:image/png;base64,mock-qr-code')
  }
}))

class ResizeObserverMock {
  observe() {}
  unobserve() {}
  disconnect() {}
}
vi.stubGlobal('ResizeObserver', ResizeObserverMock)

function mountGamePage(id, replace = vi.fn()) {
  return mount(GamePage, {
    props: { id },
    global: {
      mocks: {
        $router: { replace }
      },
      stubs: {
        GameLink: true,
        GameRating: true,
        StarBackground: true,
        'router-link': {
          props: ['to'],
          template: '<a :href="to"><slot /></a>'
        }
      }
    }
  })
}

describe('GamePage', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('shows title and details for a known game id', async () => {
    const wrapper = mountGamePage('jolts-journey')
    await wrapper.vm.$nextTick()

    expect(wrapper.get('h1').text()).toBe('JOLTS JOURNEY')
    expect(wrapper.get('.hero-meta').text()).toContain('Hard')
    expect(wrapper.get('.hero-meta').text()).toContain('Adventure')
    expect(wrapper.text()).toContain('Nickel - 2020-2021')
  })

  it('does not include the current game in suggestions', async () => {
    const wrapper = mountGamePage('jolts-journey')
    await wrapper.vm.$nextTick()

    expect(wrapper.vm.suggestedGames.every((game) => game.id !== 'jolts-journey')).toBe(true)
  })

  it('sends unknown game ids to the 404 page', async () => {
    const replace = vi.fn()
    const wrapper = mountGamePage('jolts-journey', replace)
    await wrapper.vm.$nextTick()

    await wrapper.setProps({ id: 'not-a-real-game' })

    expect(replace).toHaveBeenCalledWith({ name: 'NotFound' })
  })

  it('saves and unsaves the game from the details page', async () => {
    const wrapper = mountGamePage('jolts-journey')
    await wrapper.vm.$nextTick()

    await wrapper.get('.favorite-btn').trigger('click')
    expect(JSON.parse(localStorage.getItem('favoriteGames'))).toContain('jolts-journey')
    expect(wrapper.get('.favorite-btn').attributes('aria-label')).toBe('Remove from favorites')

    await wrapper.get('.favorite-btn').trigger('click')
    expect(JSON.parse(localStorage.getItem('favoriteGames'))).not.toContain('jolts-journey')
  })

  it('shows a QR prompt for an AR game', async () => {
    const wrapper = mountGamePage('Explore Psyche XR')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('.qr-code-div').exists()).toBe(true)
    expect(wrapper.text()).toContain('Scan the QR code')
  })

  it('shows a download link for a VR game', async () => {
    const wrapper = mountGamePage('psyche-scraper')
    await wrapper.vm.$nextTick()

    expect(wrapper.get('.vr-download-button').text()).toContain('Download the game here')
    expect(wrapper.get('.vr-download-button').attributes('href')).toBeTruthy()
  })
})

describe('AR and VR verification', () => {
    afterEach(() => {
      vi.restoreAllMocks()
    })

    it('generates a QR code for an AR game on desktop and hides the iframe initially', async () => {
      const wrapper = mountGamePage('Explore Psyche XR')
      await flushPromises()

      expect(wrapper.find('.qr-code-div').exists()).toBe(true)
      expect(wrapper.find('.qr-code-div img').attributes('src')).toMatch(/^data:image\/png;base64,/)
      expect(wrapper.find('iframe').exists()).toBe(false)
      expect(wrapper.find('.vr-game').exists()).toBe(false)
    })

    it('loads the AR game in an iframe when clicking "Load Game In The Browser"', async () => {
      const wrapper = mountGamePage('Explore Psyche XR')
      await flushPromises()

      await wrapper.get('.load-game-btn').trigger('click')
      await wrapper.vm.$nextTick()

      expect(wrapper.find('.qr-code-div').exists()).toBe(false)
      const iframe = wrapper.get('iframe')
      expect(iframe.attributes('src')).toBe('https://missiontopsyche-iridium.github.io/iridium_18c_ar_xr-vcu/')
    })

    it('skips the QR prompt and loads the iframe directly for AR games on mobile', async () => {
      vi.spyOn(window.navigator, 'userAgent', 'get').mockReturnValue(
        'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X)'
      )

      const wrapper = mountGamePage('Explore Psyche XR')
      await flushPromises()

      expect(wrapper.find('.qr-code-div').exists()).toBe(false)
      expect(wrapper.find('iframe').exists()).toBe(true)
    })

    it('renders VR download link and installation guide without QR or iframe', async () => {
      const wrapper = mountGamePage('psyche-scraper')
      await flushPromises()

      const downloadBtn = wrapper.get('.vr-download-button')
      expect(downloadBtn.attributes('href')).toBe(
        'https://drive.google.com/file/d/1ltWj0bBxJgQS2QGEPzgfcgw9r10a7GMP/view'
      )

      const guideLink = wrapper.get('.vr-instruction-link')
      expect(guideLink.attributes('href')).toBe('/vr-instructions')

      expect(wrapper.find('.qr-code-div').exists()).toBe(false)
      expect(wrapper.find('iframe').exists()).toBe(false)
    })

    const arGames = gameData.games.filter((g) => g.genre === 'AR Experience')
    const vrGames = gameData.games.filter((g) => g.genre === 'VR Experience')

    it.each(arGames)('verifies AR game "$title" has a valid src and renders QR prompt', async (game) => {
      const wrapper = mountGamePage(game.id)
      await flushPromises()

      expect(game.src).toMatch(/^https?:\/\//)
      expect(wrapper.find('.qr-code-div').exists()).toBe(true)
    })

    it.each(vrGames)('verifies VR game "$title" has a valid src and renders download UI', async (game) => {
      const wrapper = mountGamePage(game.id)
      await flushPromises()

      expect(game.src).toMatch(/^https?:\/\//)
      expect(wrapper.get('.vr-download-button').attributes('href')).toBe(game.src)
    })
  })
