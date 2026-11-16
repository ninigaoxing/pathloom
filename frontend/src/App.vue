<script setup lang="ts">
import ToastHost from './components/ToastHost.vue'
</script>

<template>
  <RouterView v-slot="{ Component }">
    <transition name="page" mode="out-in">
      <component :is="Component" />
    </transition>
  </RouterView>
  <ToastHost />
</template>
