<script>
   export default {
       props: {
           isDark: Boolean
       },
       data() {
           return {
                isOpen: false,
               filters: {
                   class: "",
                   genre: "",
                   age: "",
                   difficulty: ""
               },
               sortBy: "",
               search: ""
           };
       },
       mounted() {
        // event listener for when a user clicks away from filter drop down
        document.addEventListener("click", this.handleOutsideClick);
       },
       beforeUnmount() {
        document.removeEventListener("click", this.handleOutsideClick);
       },
       watch: {
           filters: {
               deep: true,
               handler(newFilters) {
                   this.$emit('update-filter', newFilters)
               }
           }
       },
       methods: {
        // close filter drop down when user clicks outside of it
        handleOutsideClick(e) {
            if (this.isOpen && !this.$el.contains(e.target)) {
                this.isOpen = false;
            }
        },
           updateSort() {  // emit the selected sort option to the HomePage component
               this.$emit("sort-games", this.sortBy);
           },
           resetAll() {
               this.filters = {
                   class: "",
                   genre: "",
                   age: "",
                   difficulty: ""
               };
               this.sortBy = "";
               this.$emit("sort-games", "");
           }
       }
   };
</script>

<template>
   <div class="filter" :class="{ dark: isDark }">

        <button @click="isOpen = !isOpen" class="filter-toggle">
            More Filter Options {{ isOpen ? '▲' : '▼' }}
        </button>

        <div v-if="isOpen" class="filter-dropdown">
            <span class="filter-title">Filter by</span>
            <select v-model="filters.class">
                <option value="">Class</option>
                <option value="Sulfur - 2030-2031">Sulfur - 2030-2031</option>
                <option value="Phosphorus - 2029-2030">Phosphorus - 2029-2030</option>
                <option value="Silicon - 2028-2029">Silicon - 2028-2029</option>
                <option value="Palladium - 2027-2028">Palladium - 2027-2028</option>
                <option value="Gold - 2026-2027">Gold - 2026-2027</option>
                <option value="Platinum - 2025-2026">Platinum - 2025-2026</option>
                <option value="Iridium - 2024-2025">Iridium - 2024-2025</option>
                <option value="Tungsten - 2023-2024">Tungsten - 2023-2024</option>
                <option value="Silver - 2022-2023">Silver - 2022-2023</option>
                <option value="Copper - 2021-2022">Copper - 2021-2022</option>
                <option value="Nickel - 2020-2021">Nickel - 2020-2021</option>
                <option value="Cobalt - 2019-2020">Cobalt - 2019-2020</option>
                <option value="Iron - 2018-2019">Iron - 2018-2019</option>
                <option value="Titanium - 2017-2018">Titanium - 2017-2018</option>
            </select>


            <select v-model="filters.genre">
                <option value="">Genre</option>
                <option value="Arcade">Arcade</option>
                <option value="Adventure">Adventure</option>
                <option value="Simulation">Simulation</option>
                <option value="Interactive Simulation">Interactive Simulation</option>
                <option value="Trivia">Trivia</option>
                <option value="AR Experience">AR Experience</option>
                <option value="VR Experience">VR Experience</option>
            </select>


            <select v-model="filters.age">
                <option value="">Age</option>
                <option value="Elementary">Elementary</option>
                <option value="Middle School">Middle School</option>
                <option value="High School">High School</option>
            </select>


            <select v-model="filters.difficulty">
                <option value="">Difficulty</option>
                <option value="Easy">Easy</option>
                <option value="Medium">Medium</option>
                <option value="Hard">Hard</option>
            </select>


            <!-- Sorter allows users to sort games' list based on a selected criteria -->


            <select v-model="sortBy" @change="updateSort">
            <option disabled value="">Sort By</option>
            <option value="title-asc">Title A-Z</option> <!-- Sort title alphabetically (A to Z) -->
            <option value="title-desc">Title Z-A</option> <!-- Sort title alphabetically (Z to A) -->
            <option value="class-newest">Class Newest</option> <!-- Sort class by year (newest first) -->
            <option value="class-oldest">Class Oldest</option><!-- Sort class by year (oldest first) -->
            <option value="difficulty-easy">Difficulty Easy-Hard</option> <!-- Sort by difficulty (easy to hard) -->
            <option value="difficulty-hard">Difficulty Hard-Easy</option> <!-- Sort by difficulty (hard to easy) -->
            </select>
        </div>
   </div>
</template>

<style scoped>
.filter {
    position: relative;
    display: inline-block;
    max-width: 100%;
    padding: 0;
    z-index: 100;
}

.filter-toggle {
    background-color: #111111;
    color: white;
    padding: 10px 18px;
    border: 1px solid #333333;
    border-radius: 4px;
    cursor: pointer;
    font-size: 1rem;
    font-weight: bold;
    white-space: nowrap;
}

.filter-toggle:hover {
    background-color: #333333;
}

.filter-dropdown {
    position: absolute;
    top: calc(100% + 8px);
    right: 0;
    left: auto;
    box-sizing: border-box;
    width: min(420px, calc(100vw - 32px));
    max-width: calc(100vw - 32px);
    min-width: 0;
    background-color: #1a1a1a;
    padding: 14px;
    border: 1px solid #333333;
    border-radius: 4px;
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
    z-index: 200;
}

.filter-title {
    grid-column: 1 / -1;
    color: #dddddd;
    font-size: 16px;
}

.filter select {
    width: 100%;
    min-width: 0;
    color: #ffffff;
    padding: 8px;
    border-radius: 4px;
    background-color: #111111;
    border: 1px solid #444444;
}

@media (max-width: 768px) {
    .filter-dropdown {
        grid-template-columns: 1fr;
        width: min(320px, calc(100vw - 24px));
        right: 0;
    }
}
</style>
