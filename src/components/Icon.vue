<template>
  <svg aria-hidden="true">
    <use :href="`#${name}`" />
  </svg>
</template>

<script setup lang="ts">
interface IconProps {
  /** sprite 中的 symbol id，如 i-pos / fruit-apple */
  name: string
}

defineProps<IconProps>()
</script>