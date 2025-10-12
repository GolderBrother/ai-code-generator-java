<template>
  <component :is="messageComponent" :data="messageData" v-if="messageComponent" />
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import ToolFileReadMessage from './ToolFileReadMessage.vue'
import ToolFileWriteMessage from './ToolFileWriteMessage.vue'
import ToolGeneralMessage from './ToolGeneralMessage.vue'

interface Props {
  type: string
  data: any
}

const props = defineProps<Props>()

const MESSAGE_TYPE_MAP: Record<string, Component> = {
  'tool_file_read': ToolFileReadMessage,
  'tool_file_write': ToolFileWriteMessage,
  'tool_file_modify': ToolGeneralMessage,
  'tool_file_delete': ToolGeneralMessage,
  'tool_file_dir_read': ToolGeneralMessage,
  'tool_project_build': ToolGeneralMessage,
  'tool_project_complete': ToolGeneralMessage,
  'tool_code_validation': ToolGeneralMessage,
  'tool_component_library_install': ToolGeneralMessage,
  'tool_vue_template_init': ToolGeneralMessage,
  'tool_exit': ToolGeneralMessage,
}

const messageComponent = computed(() => {
  return MESSAGE_TYPE_MAP[props.type] || null
})

const messageData = computed(() => props.data)
</script>
