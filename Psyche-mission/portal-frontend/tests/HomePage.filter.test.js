import { describe, it, expect, afterEach, vi } from "vitest";
import { mount, flushPromises } from "@vue/test-utils";
import HomePage from "../src/views/HomePage.vue";
import gamesData from "./fixtures/games.json";

vi.mock("@/utils/favoriteService", () => ({
    loadFavoritesFromServer: vi.fn()
}));

const games = gamesData.games;

describe("HomePage Filter Accuracy", () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    })

    async function applyFilters(filters) {
        vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
            ok: true,
            json: async () => games
        }));

        vi.stubGlobal("matchMedia", vi.fn().mockImplementation(() => ({
            matches: false,
            addEventListener: vi.fn(),
            removeEventListener: vi.fn(),
        })))

        const wrapper = mount(HomePage)

        await flushPromises();

        console.log("Fixture game count:", games.length);
        console.log("Loaded game count:", wrapper.vm.games.length);

        wrapper.vm.activeFilters = {
            class: "",
            genre: "",
            age: "",
            difficulty: "",
            ...filters
        }

        console.log("Active filters:", wrapper.vm.activeFilters);
        console.log("First fixture class:", games[0].className);
        console.log("Matching classes:", [...new Set(games.map(game => game.className))]);

        return wrapper;
    }

    it.each([
        {
            name: "FA-01: Class Nickel - 2021",
            filters: { class: "Nickel - 2021"},
            expected: [
                "JOLTS JOURNEY",
                "SURVIVE TO PSYCHE",
                "PASSAGE TO PSYCHE",
                "JUMP TO PSYCHE",
                "PSYCHE DRILLER",
                "JOURNEY TO PSYCHE",
                "NASA PSYCHE MISSION",
                "JOURNEY TO PSYCHE 2",
                "PSYCHE SPACE SWEEPER",
                "ADVENTURE TO PSYCHE",
                "MISSION PSYCHE"
            ]
        },
        {
            name: "FA-02: Class Copper - 2022",
            filters: { class: "Copper - 2022"},
            expected: [
                "RETURN FROM PSYCHE",
                "ASTEROID AND ASPIRATIONS",
                "PSYCHE SCANNER",
                "PSYCHE RUN",
                "ZEPHYR EXPRESS",
                "PSYCHE RECON SIM",
                "PSYCHE SUPPORT",
                "TRIVIA TREK"
            ]
        },
        {
            name: "FA-03: Genre VR Experience",
            filters: { genre: "VR Experience"},
            expected: [
                "Psyche Scraper",
                "Escape to Psyche",
                "Psyche 16: Expedition VR",
                "NASA Psyche Mission: Surface Data VR"
            ]
        },
        {
            name: "FA-04: Genre Interactive Simulation",
            filters: {genre: "Interactive Simulation"},
            expected: [
                "Welcome To Psyche",
                "Psyche 1825 - Orbital of a Metal World",
                "Understand Psyche: Psyche Comparison Simulator",
                "Shattered Psyches",
                "Year of Psyche",
                "Psych-O's",
                "Asteroid Art"
            ]
        },
        {
            name: "FA-05: Age Elementary",
            filters: {age: "Elementary"},
            expected: [
                "Psyche Scraper",
                "Escape to Psyche",
                "RETURN FROM PSYCHE",
                "SURVIVE TO PSYCHE",
                "NASA PSYCHE MISSION",
                "PSYCHE SPACE SWEEPER",
                "PSYCHE SCANNER",
                "PSYCHE RUN",
                "ZEPHYR EXPRESS",
                "PSYCHE SUPPORT",
                "SLING SHOT PSYCHE",
                "Psyche Exploration",
                "Around Psyche in 448 Days",
                "Psyche Surface Quest"
            ]
        },
        {
            name: "FA-06 Age High School",
            filters: {age: "High School"},
            expected: [
                "NASA Psyche Mission: Surface Data VR",
                "JOLTS JOURNEY",
                "PSYCHE DRILLER",
                "ASTEROID AND ASPIRATIONS",
                "PSYCHE RECON SIM",
                "CAN YOU BUILD PSYCHE?",
                "ROB'S JOURNEY",
                "EXPEDITION PSYCHE",
                "PSYCHE UNVEILED",
                "ASTRO ACADEMY",
                "MIST",
                "Astroquest: Psyche's Odyssey",
                "On Console: Psyche",
                "Psyche Miner"
            ]
        },
        {
            name: "FA07: Difficulty Hard",
            filters: {difficulty: "Hard"},
            expected: [
                "JOLTS JOURNEY",
                "JUMP TO PSYCHE",
                "PSYCHE DRILLER",
                "JOURNEY TO PSYCHE 2",
                "ASTEROID AND ASPIRATIONS",
                "TOUR DE SPACE",
                "EXPEDITION PSYCHE",
                "PSYCHE UNVEILED",
                "MIST",
                "On Console: Psyche"
            ]
        },
        {
            name: "FA08: Difficulty Easy",
            filters: {difficulty: "Easy"},
            expected: [
                "Psyche Scraper",
                "Welcome To Psyche",
                "Psyche 1825 - Orbital of a Metal World",
                "Understand Psyche: Psyche Comparison Simulator",
                "Shattered Psyches",
                "Year of Psyche",
                "Psych-O's",
                "Asteroid Art",
                "RETURN FROM PSYCHE",
                "NASA PSYCHE MISSION",
                "PSYCHE SPACE SWEEPER",
                "ADVENTURE TO PSYCHE",
                "PSYCHE RUN",
                "SLING SHOT PSYCHE",
                "Psyche Exploration",
                "Around Psyche in 448 Days",
                "Psyche Surface Quest"
            ]
        },
        {
            name: "FA09: Class Copper - 2022, Difficulty Hard",
            filters: {class: "Copper - 2022", difficulty: "Hard"},
            expected: [
                "ASTEROID AND ASPIRATIONS",
            ]
        },
        {
            name: "FA10: Class Silver - 2023, Age High School",
            filters: {class: "Silver - 2023", age: "High School"},
            expected: [
                "CAN YOU BUILD PSYCHE?",
                "ROB'S JOURNEY",
                "EXPEDITION PSYCHE",
                "PSYCHE UNVEILED"
            ]
        },
        {
            name: "FA11: Genre Adventure, Age High School",
            filters: {genre: "Adventure", age: "High School"},
            expected: [
                "JOLTS JOURNEY",
                "PSYCHE DRILLER",
                "ASTEROID AND ASPIRATIONS",
                "EXPEDITION PSYCHE",
                "PSYCHE UNVEILED"
            ]
        },
        {
            name: "FA12: Difficulty Easy, Age Middle School",
            filters: {difficulty: "Easy", age: "Middle School"},
            expected: [
                "Welcome To Psyche",
                "Psyche 1825 - Orbital of a Metal World",
                "Understand Psyche: Psyche Comparison Simulator",
                "Shattered Psyches",
                "Year of Psyche",
                "Psych-O's",
                "Asteroid Art",
                "ADVENTURE TO PSYCHE"
            ]
        },
        {
            name: "FA13: Difficulty Medium, Genre Trivia",
            filters: {difficulty: "Medium", genre: "Trivia"},
            expected: [
                "JOURNEY TO PSYCHE",
                "TRIVIA TREK",
                "METEOROID MAYHEM",
                "Astroquest: Psyche's Odyssey",
                "Asteroids and Trivia"
            ]
        },
        {
            name: "FA14: Class Tungsten - 2024, Genre Arcade",
            filters: {class: "Tungsten - 2024", genre: "Arcade"},
            expected: [
                "ASTRO ACADEMY",
                "MIST",
                "Asteriod Tycoon",
                "Psyche Rover 9000"
            ]
        },
        {
            name: "FA15: Difficulty Hard, Age High School, Genre Adventure",
            filters: {difficulty: "Hard", age: "High School", genre: "Adventure"},
            expected: [
                "JOLTS JOURNEY",
                "PSYCHE DRILLER",
                "ASTEROID AND ASPIRATIONS",
                "EXPEDITION PSYCHE",
                "PSYCHE UNVEILED"
            ]
        },
        {
            name: "FA16: Class Nickel - 2021, Difficulty Medium, Age Elementary, Genre Arcade",
            filters: {difficulty: "Medium", age: "Elementary", class: "Nickel - 2021", genre: "Arcade"},
            expected: [
                "SURVIVE TO PSYCHE"
            ]
        },
        {
            name: "FA17: Class Iridium - 2025, Difficulty Medium, Age High School, Genre VR Experience",
            filters: {difficulty: "Medium", age: "High School", class: "Iridium - 2025", genre: "VR Experience"},
            expected: [
                "NASA Psyche Mission: Surface Data VR"
            ]
        },
        {
            name: "FA18: Class Tungsten - 2024, Difficulty Easy, Age High School, Genre Arcade",
            filters: {difficulty: "Easy", age: "High School", class: "Tungsten - 2024", genre: "Arcade"},
            expected: []
        },
        {
            name: "FA19: Class Nickel - 2021, Difficulty Medium, Age High School, VR Experience",
            filters: {difficulty: "Medium", age: "High School", class: "Nickel - 2021", genre: "VR Experience"},
            expected: []
        },
        {
            name: "FA20: Silver - 2023, Difficulty Hard, Age High School, Genre AR Experience",
            filters: {difficulty: "Hard", age: "High School", class: "Silver - 2023", genre: "AR Experience"},
            expected: []
        }
    ])("$name", async ({filters, expected}) => {
        const wrapper = await applyFilters(filters);
        const result = wrapper.vm.filteredGames.map(game => game.title);

        expect(result.sort()).toEqual(expected.sort());
        expect(result).toHaveLength(expected.length);

        wrapper.unmount();
    })
})

