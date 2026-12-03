import { describe, it, expect } from "vitest";
import gamesData from "./fixtures/games.json";

const games = gamesData.games;
const destinations = games.map(game => ({
    title: game.title,
    url: game.src
}));

describe("Game Destination Validation", () => {
    it("DV01: All released games have a configured destination", () => {
        expect(games.length).toBe(65);
        destinations.forEach(game => {
            expect(game.url, `${game.title} is missing a destination.`).toBeTruthy();
        })
    })

    it.each(destinations)("DV02: $title destination responds successfully.", async (game) => {
        const response = await fetch(game.url, {
            method: "GET",
            redirect: "follow",
            signal: AbortSignal.timeout(15000)
        });

        expect(response.ok, `${game.title} failed: HTTP ${response.status} (${game.url})`).toBe(true);
    })
})