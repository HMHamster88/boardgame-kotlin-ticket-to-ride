<template>
    <span class="game-icon-badge" :style="badgeStyle" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
            <rect x="5" y="7" width="14" height="8.5" rx="2.6" />
            <path d="M8 15.5l-1.8 3M16 15.5l1.8 3M8 7V5h8v2M8.5 10h7M10.5 13h3" />
        </svg>
    </span>
</template>

<script setup lang="ts">
import { computed } from 'vue';

const props = defineProps({
    size: {
        type: Number,
        default: 40
    }
});

const badgeStyle = computed(() => ({
    width: `${props.size}px`,
    height: `${props.size}px`,
    borderRadius: `${Math.max(8, Math.round(props.size * 0.31))}px`
}));
</script>

<style scoped>
.game-icon-badge {
    display: grid;
    place-items: center;
    flex: 0 0 auto;
    color: #fff;
    background: linear-gradient(145deg, #3d7fb8, #2c5d8a);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, .32), 0 4px 10px rgba(44, 93, 138, .26);
}

.game-icon-badge svg {
    width: 56%;
    height: 56%;
    display: block;
}
</style>
