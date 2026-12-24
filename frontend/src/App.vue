<script setup lang="ts">
import { ref } from 'vue'
import { VueFlow, useVueFlow } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import { MiniMap } from '@vue-flow/minimap'
import '@vue-flow/core/dist/style.css'
import '@vue-flow/core/dist/theme-default.css'
import '@vue-flow/minimap/dist/style.css'

const { addNodes, addEdges, onConnect, screenToFlowCoordinate, toObject, fromObject } = useVueFlow()
onConnect(addEdges)
const message = ref('')

function onDrop(e: DragEvent) {
  const position = screenToFlowCoordinate({ x: e.clientX, y: e.clientY })
  addNodes({ id: crypto.randomUUID(), position, data: { label: '任务' } })
}

async function save() {
  const res = await fetch('/api/models/demo', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(toObject())
  })
  message.value = res.ok ? '已保存' : '保存失败'
}

async function load() {
  const res = await fetch('/api/models/demo')
  if (!res.ok) {
    message.value = '打开失败，可能还没有保存过'
    return
  }
  await fromObject(await res.json())
  message.value = '已打开'
}
</script>

<template>
  <div style="display: flex; height: 100vh; width: 100vw">
    <div style="width: 160px; padding: 12px">
      <button draggable="true"
              @dragstart="$event.dataTransfer?.setData('text/plain', 'task')">拖出任务节点</button>
      <p><button @click="save">保存</button></p>
      <p><button @click="load">打开</button></p>
      <p>{{ message }}</p>
    </div>
    <div style="flex: 1" @drop.prevent="onDrop" @dragover.prevent>
      <VueFlow>
        <Background />
        <MiniMap />
      </VueFlow>
    </div>
  </div>
</template>