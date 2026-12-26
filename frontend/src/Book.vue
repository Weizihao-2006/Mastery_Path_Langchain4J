<script setup lang="ts">
defineProps<{ index: number }>()
</script>

<template>
  <svg class="book" viewBox="0 0 48 50" aria-hidden="true">
    <path fill="#181818" opacity=".09" d="m1 43 17-6 29 5-15 7z"/>
    <path fill="currentColor" d="M7 6Q7 2 11 2L42 5V44L37 48 9 44Q6 43 6 40Z"/>
    <path fill="#fff6df" d="m37 41 4-1v3l-4 3L10 42q-3 0-2-4Z"/>
    <path fill="currentColor" d="M6 8q0-4 4-4l28 4v35L9 39Q6 39 6 42Z"/>
    <path fill="#fff" opacity=".35" d="m10 4 2-2 30 3-4 3z"/>
    <path fill="#272621" opacity=".18" d="m12 4 2 .4v35l-2-.2zM38 8l4-3v35l-4 3z"/>
    <path fill="#fff" opacity=".23" d="m8 5 2-1v35H8z"/>
    <g stroke="#fff9e9" fill="none" stroke-width="1.5" transform="translate(16,11) skewY(8)">
      <path d="M1 2h16M1 5h10" />
      <path v-if="index%3===0" d="m5 15-4 4 4 4m8-8 4 4-4 4m-3-10-2 12"/>
      <g v-else-if="index%3===1"><ellipse cx="9" cy="15" rx="7" ry="2.5"/><path d="M2 15v9c0 3 14 3 14 0v-9M2 19c0 3 14 3 14 0"/></g>
      <g v-else><circle cx="9" cy="19" r="7"/><path d="M2 19h14M9 12q-6 7 0 14 6-7 0-14Z"/></g>
    </g>
  </svg>
</template>
