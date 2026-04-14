<template>
  <div class="raft-editor">
    <div class="raft-editor-main">
      <div class="raft-editor-toolbar">
        <div class="raft-editor-tabs">
          <button
            v-for="raft in raftList"
            :key="raft.id"
            class="chip-button"
            :class="{ 'is-active': raft.id === selectedRaftId }"
            type="button"
            @click="selectedRaftId = raft.id"
          >
            {{ raft.name }}
          </button>
        </div>
        <div class="inline-actions" v-if="editable">
          <button class="ghost-button" type="button" @click="addRaft">新增鱼排</button>
          <button class="ghost-button is-muted" type="button" @click="addCage">新增网箱</button>
        </div>
      </div>

      <div v-if="selectedRaft" class="raft-editor-shell">
        <div class="raft-editor-head">
          <div>
            <strong>{{ selectedRaft.name }}</strong>
            <span>{{ selectedRaft.code }} · {{ selectedRaft.width }} × {{ selectedRaft.height }} 网格</span>
          </div>
          <span class="status-pill is-processing">{{ selectedRaft.cages.length }} 个网箱</span>
        </div>

        <div
          class="raft-stage raft-stage--editor"
          :style="raftStageStyle(selectedRaft)"
          :ref="(element) => setStageRef(selectedRaft.id, element)"
        >
          <button
            v-for="cage in selectedRaftCages"
            :key="cage.id"
            class="raft-cage-tile raft-cage-tile--editor"
            :class="[resolveStatusClass(resolveCageStatus(cage)), { 'is-selected': cage.id === selectedCageId }]"
            :style="cageStyle(cage)"
            type="button"
            @click="selectedCageId = cage.id"
            @pointerdown.prevent="startDrag($event, selectedRaft, cage)"
          >
            <strong>{{ cage.label || cage.cageCode }}</strong>
            <span>{{ cage.cageCode }}</span>
            <small>{{ cage.w }} × {{ cage.h }}</small>
          </button>
        </div>

        <p class="raft-editor-help">
          拖拽可调整网箱位置；尺寸、标号和鱼排规格在右侧维护，系统会限制在鱼排范围内并避免重叠。
        </p>
      </div>

      <p v-else class="empty-hint">当前没有鱼排配置，可先新增鱼排后再维护网箱布局。</p>
    </div>

    <aside class="raft-editor-side">
      <section class="panel raft-inspector" v-if="selectedRaft">
        <div class="panel-header">
          <div>
            <h3>鱼排配置</h3>
            <span>维护鱼排名称、编号和整体网格</span>
          </div>
        </div>

        <div class="raft-inspector-grid">
          <label class="compact-field">
            <span>鱼排名称</span>
            <input :value="selectedRaft.name" type="text" @input="updateRaftField('name', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>鱼排编号</span>
            <input :value="selectedRaft.code" type="text" @input="updateRaftField('code', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>标号前缀</span>
            <input
              :value="selectedRaft.serialPrefix"
              type="text"
              maxlength="1"
              @input="updateRaftField('serialPrefix', $event.target.value)"
            />
          </label>
          <label class="compact-field">
            <span>鱼排宽度</span>
            <input :value="selectedRaft.width" type="number" min="8" max="48" @input="updateRaftField('width', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>鱼排高度</span>
            <input :value="selectedRaft.height" type="number" min="6" max="32" @input="updateRaftField('height', $event.target.value)" />
          </label>
        </div>

        <div class="inline-actions">
          <button class="ghost-button" type="button" @click="renumberSelectedRaft">按布局重排标签</button>
          <button class="ghost-button is-muted" type="button" :disabled="raftList.length <= 1" @click="removeSelectedRaft">
            删除当前鱼排
          </button>
        </div>
      </section>

      <section class="panel raft-inspector">
        <div class="panel-header">
          <div>
            <h3>网箱属性</h3>
            <span>支持手工改编号、尺寸和坐标微调</span>
          </div>
        </div>

        <div v-if="selectedCage" class="raft-inspector-grid">
          <label class="compact-field">
            <span>网箱编号</span>
            <input :value="selectedCage.cageCode" type="text" @input="updateCageField('cageCode', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>展示标签</span>
            <input :value="selectedCage.label" type="text" @input="updateCageField('label', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>X 坐标</span>
            <input :value="selectedCage.x" type="number" min="0" @input="updateCageField('x', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>Y 坐标</span>
            <input :value="selectedCage.y" type="number" min="0" @input="updateCageField('y', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>网箱宽度</span>
            <input :value="selectedCage.w" type="number" min="1" @input="updateCageField('w', $event.target.value)" />
          </label>
          <label class="compact-field">
            <span>网箱高度</span>
            <input :value="selectedCage.h" type="number" min="1" @input="updateCageField('h', $event.target.value)" />
          </label>
        </div>

        <div v-if="selectedCage" class="raft-inspector-meta">
          <span class="status-pill" :class="resolveStatusClass(resolveCageStatus(selectedCage))">
            {{ resolveCageStatus(selectedCage) }}
          </span>
          <span>{{ resolveSpeciesName(selectedCage) }}</span>
        </div>

        <p v-else class="empty-hint">先在鱼排平面上选择一个网箱，再进行尺寸和标号维护。</p>

        <div class="inline-actions" v-if="selectedCage">
          <button class="ghost-button is-muted" type="button" @click="removeSelectedCage">删除当前网箱</button>
        </div>
      </section>

      <section class="panel raft-inspector">
        <div class="panel-header">
          <div>
            <h3>待补位网箱</h3>
            <span>台账里已有但尚未拖入鱼排布局</span>
          </div>
        </div>

        <div v-if="unplacedCages.length" class="raft-unplaced-list">
          <article v-for="cage in unplacedCages" :key="cage.cageCode" class="signal-card">
            <div class="signal-head">
              <strong>{{ cage.cageCode }}</strong>
              <span class="status-pill" :class="resolveStatusClass(cage.status)">{{ cage.status }}</span>
            </div>
            <p>{{ cage.speciesName }}</p>
            <div class="inline-actions">
              <button class="ghost-button" type="button" @click="insertExistingCage(cage)">拉入当前鱼排</button>
            </div>
          </article>
        </div>
        <p v-else class="empty-hint">当前台账网箱都已经进入鱼排布局。</p>
      </section>
    </aside>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { canPlaceCage, cloneLayout, createLayoutId, findAvailablePosition } from '../composables/useRaftLayout'

const props = defineProps({
  modelValue: {
    type: Object,
    default: () => ({ rafts: [] })
  },
  cages: {
    type: Array,
    default: () => []
  },
  editable: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['update:modelValue'])

const selectedRaftId = ref('')
const selectedCageId = ref('')
const stageRefs = new Map()
const dragState = ref(null)

const raftList = computed(() => props.modelValue?.rafts ?? [])
const cageMap = computed(() => new Map(props.cages.map((item) => [item.cageCode, item])))

const selectedRaft = computed(() => raftList.value.find((item) => item.id === selectedRaftId.value) ?? null)
const selectedRaftCages = computed(() =>
  [...(selectedRaft.value?.cages ?? [])].sort(
    (left, right) => left.y - right.y || left.x - right.x || left.cageCode.localeCompare(right.cageCode)
  )
)
const selectedCage = computed(
  () => selectedRaft.value?.cages.find((item) => item.id === selectedCageId.value) ?? null
)

const unplacedCages = computed(() => {
  const placedCodes = new Set(raftList.value.flatMap((raft) => raft.cages.map((cage) => cage.cageCode)))
  return props.cages.filter((item) => !placedCodes.has(item.cageCode))
})

watch(
  raftList,
  (rafts) => {
    if (!rafts.length) {
      selectedRaftId.value = ''
      selectedCageId.value = ''
      return
    }

    if (!rafts.some((item) => item.id === selectedRaftId.value)) {
      selectedRaftId.value = rafts[0].id
    }

    const currentRaft = rafts.find((item) => item.id === selectedRaftId.value)
    if (currentRaft && !currentRaft.cages.some((item) => item.id === selectedCageId.value)) {
      selectedCageId.value = currentRaft.cages[0]?.id ?? ''
    }
  },
  { immediate: true }
)

function clamp(value, min, max) {
  return Math.min(Math.max(value, min), max)
}

function parseInteger(value, fallback) {
  const parsed = Number.parseInt(value, 10)
  return Number.isFinite(parsed) ? parsed : fallback
}

function mutateLayout(mutator) {
  const nextLayout = cloneLayout(props.modelValue ?? { rafts: [] })
  mutator(nextLayout)
  emit('update:modelValue', nextLayout)
}

function setStageRef(raftId, element) {
  if (element) {
    stageRefs.set(raftId, element)
    return
  }
  stageRefs.delete(raftId)
}

function raftStageStyle(raft) {
  return {
    '--cols': raft.width,
    '--rows': raft.height,
    gridTemplateColumns: `repeat(${raft.width}, minmax(0, 1fr))`,
    gridTemplateRows: `repeat(${raft.height}, minmax(0, 1fr))`
  }
}

function cageStyle(cage) {
  return {
    gridColumn: `${cage.x + 1} / span ${cage.w}`,
    gridRow: `${cage.y + 1} / span ${cage.h}`
  }
}

function resolveStatusClass(status) {
  return {
    正常: 'is-normal',
    预警: 'is-warning',
    维护: 'is-maintenance'
  }[status] ?? 'is-draft'
}

function resolveCageStatus(cage) {
  return cageMap.value.get(cage.cageCode)?.status ?? cage.status ?? '未建档'
}

function resolveSpeciesName(cage) {
  return cageMap.value.get(cage.cageCode)?.speciesName ?? cage.speciesName ?? '待建档'
}

function clampRaftCages(raft) {
  raft.cages = raft.cages.map((cage) => {
    const w = clamp(parseInteger(cage.w, 4), 1, raft.width)
    const h = clamp(parseInteger(cage.h, 3), 1, raft.height)
    return {
      ...cage,
      w,
      h,
      x: clamp(parseInteger(cage.x, 0), 0, Math.max(raft.width - w, 0)),
      y: clamp(parseInteger(cage.y, 0), 0, Math.max(raft.height - h, 0))
    }
  })
}

function updateRaftField(field, rawValue) {
  mutateLayout((layout) => {
    const raft = layout.rafts.find((item) => item.id === selectedRaftId.value)
    if (!raft) {
      return
    }

    if (field === 'serialPrefix') {
      raft.serialPrefix = String(rawValue ?? '').slice(0, 1).toUpperCase() || raft.serialPrefix
      return
    }

    if (field === 'width' || field === 'height') {
      raft[field] = clamp(parseInteger(rawValue, raft[field]), field === 'width' ? 8 : 6, field === 'width' ? 48 : 32)
      clampRaftCages(raft)
      return
    }

    raft[field] = String(rawValue ?? '')
  })
}

function updateCageField(field, rawValue) {
  mutateLayout((layout) => {
    const raft = layout.rafts.find((item) => item.id === selectedRaftId.value)
    const cage = raft?.cages.find((item) => item.id === selectedCageId.value)
    if (!raft || !cage) {
      return
    }

    const next = { ...cage }
    if (field === 'cageCode' || field === 'label') {
      next[field] = field === 'cageCode' ? String(rawValue ?? '').toUpperCase() : String(rawValue ?? '')
    } else {
      next[field] = parseInteger(rawValue, next[field])
    }

    next.w = clamp(parseInteger(next.w, cage.w), 1, raft.width)
    next.h = clamp(parseInteger(next.h, cage.h), 1, raft.height)
    next.x = clamp(parseInteger(next.x, cage.x), 0, Math.max(raft.width - next.w, 0))
    next.y = clamp(parseInteger(next.y, cage.y), 0, Math.max(raft.height - next.h, 0))

    if (!canPlaceCage(raft, next, cage.id)) {
      return
    }

    Object.assign(cage, next)
  })
}

function buildNextCageCode(raft) {
  const prefix = String(raft.serialPrefix ?? 'X').slice(0, 1).toUpperCase() || 'X'
  const usedNumbers = new Set(
    raft.cages
      .map((item) => String(item.label ?? item.cageCode).match(/(\d+)$/)?.[1])
      .filter(Boolean)
      .map((item) => Number.parseInt(item, 10))
  )

  let next = 1
  while (usedNumbers.has(next)) {
    next += 1
  }

  const serial = `${prefix}${String(next).padStart(2, '0')}`
  return {
    cageCode: `CAGE-${serial}`,
    label: serial
  }
}

function addRaft() {
  const raftId = createLayoutId('raft')
  mutateLayout((layout) => {
    const index = layout.rafts.length + 1
    layout.rafts.push({
      id: raftId,
      code: `RAFT-${String(index).padStart(2, '0')}`,
      name: `新增鱼排 ${index}`,
      serialPrefix: String.fromCharCode(64 + Math.min(index, 26)),
      width: 22,
      height: 14,
      tone: '#84d9ca',
      cages: []
    })
  })
  selectedRaftId.value = raftId
  selectedCageId.value = ''
}

function removeSelectedRaft() {
  if (raftList.value.length <= 1) {
    return
  }

  const currentIndex = raftList.value.findIndex((item) => item.id === selectedRaftId.value)
  const fallbackId = raftList.value[Math.max(currentIndex - 1, 0)]?.id ?? ''
  mutateLayout((layout) => {
    layout.rafts = layout.rafts.filter((item) => item.id !== selectedRaftId.value)
  })
  selectedRaftId.value = fallbackId
  selectedCageId.value = ''
}

function addCage(customCage) {
  if (!selectedRaft.value) {
    return
  }

  const nextSelectionId = createLayoutId('cage')
  mutateLayout((layout) => {
    const raft = layout.rafts.find((item) => item.id === selectedRaftId.value)
    if (!raft) {
      return
    }

    const size = {
      w: clamp(parseInteger(customCage?.w, 4), 1, raft.width),
      h: clamp(parseInteger(customCage?.h, 3), 1, raft.height)
    }
    const position = findAvailablePosition(raft, size.w, size.h)
    const serial = customCage
      ? {
          cageCode: String(customCage.cageCode ?? '').toUpperCase(),
          label: String(customCage.cageCode ?? '').replace(/^CAGE-/, '')
        }
      : buildNextCageCode(raft)

    raft.cages.push({
      id: nextSelectionId,
      cageCode: serial.cageCode,
      label: serial.label,
      x: position.x,
      y: position.y,
      w: size.w,
      h: size.h,
      speciesName: customCage?.speciesName ?? '',
      status: customCage?.status ?? '',
      operationState: customCage?.operationState ?? ''
    })
  })
  selectedCageId.value = nextSelectionId
}

function insertExistingCage(cage) {
  addCage(cage)
}

function removeSelectedCage() {
  mutateLayout((layout) => {
    const raft = layout.rafts.find((item) => item.id === selectedRaftId.value)
    if (!raft) {
      return
    }

    raft.cages = raft.cages.filter((item) => item.id !== selectedCageId.value)
    selectedCageId.value = raft.cages[0]?.id ?? ''
  })
}

function renumberSelectedRaft() {
  mutateLayout((layout) => {
    const raft = layout.rafts.find((item) => item.id === selectedRaftId.value)
    if (!raft) {
      return
    }

    const prefix = String(raft.serialPrefix ?? 'X').slice(0, 1).toUpperCase() || 'X'
    const sorted = [...raft.cages].sort(
      (left, right) => left.y - right.y || left.x - right.x || left.cageCode.localeCompare(right.cageCode)
    )
    sorted.forEach((cage, index) => {
      cage.label = `${prefix}${String(index + 1).padStart(2, '0')}`
    })
  })
}

function startDrag(_event, raft, cage) {
  if (!props.editable) {
    return
  }

  selectedRaftId.value = raft.id
  selectedCageId.value = cage.id
  dragState.value = {
    raftId: raft.id,
    cageId: cage.id
  }

  window.addEventListener('pointermove', handlePointerMove)
  window.addEventListener('pointerup', stopDrag)
}

function handlePointerMove(event) {
  if (!dragState.value) {
    return
  }

  const raft = raftList.value.find((item) => item.id === dragState.value.raftId)
  const cage = raft?.cages.find((item) => item.id === dragState.value.cageId)
  const stage = stageRefs.get(dragState.value.raftId)
  if (!raft || !cage || !stage) {
    return
  }

  const rect = stage.getBoundingClientRect()
  const cellWidth = rect.width / raft.width
  const cellHeight = rect.height / raft.height
  const nextX = clamp(Math.round((event.clientX - rect.left) / cellWidth - cage.w / 2), 0, Math.max(raft.width - cage.w, 0))
  const nextY = clamp(Math.round((event.clientY - rect.top) / cellHeight - cage.h / 2), 0, Math.max(raft.height - cage.h, 0))

  if (nextX === cage.x && nextY === cage.y) {
    return
  }

  mutateLayout((layout) => {
    const currentRaft = layout.rafts.find((item) => item.id === dragState.value?.raftId)
    const currentCage = currentRaft?.cages.find((item) => item.id === dragState.value?.cageId)
    if (!currentRaft || !currentCage) {
      return
    }

    const next = { ...currentCage, x: nextX, y: nextY }
    if (!canPlaceCage(currentRaft, next, currentCage.id)) {
      return
    }

    currentCage.x = nextX
    currentCage.y = nextY
  })
}

function stopDrag() {
  dragState.value = null
  window.removeEventListener('pointermove', handlePointerMove)
  window.removeEventListener('pointerup', stopDrag)
}

onBeforeUnmount(() => {
  stopDrag()
})
</script>

<style scoped>
.raft-editor {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(320px, 0.95fr);
  gap: 18px;
  align-items: start;
}

.raft-editor-main,
.raft-editor-side {
  display: grid;
  gap: 18px;
}

.raft-editor-toolbar,
.raft-editor-head,
.raft-inspector-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.raft-editor-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.raft-editor-shell {
  display: grid;
  gap: 14px;
}

.raft-editor-head strong {
  display: block;
  font-size: 18px;
}

.raft-editor-head span,
.raft-inspector-meta span:last-child,
.raft-editor-help {
  color: rgba(246, 244, 239, 0.7);
  font-size: 13px;
}

.raft-stage {
  display: grid;
  gap: 6px;
  min-height: 320px;
  padding: 10px;
  border-radius: 22px;
  border: 1px solid rgba(132, 217, 202, 0.16);
  background:
    linear-gradient(rgba(132, 217, 202, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(132, 217, 202, 0.08) 1px, transparent 1px),
    linear-gradient(160deg, rgba(7, 24, 33, 0.96), rgba(16, 43, 57, 0.72));
  background-size:
    calc(100% / var(--cols)) calc(100% / var(--rows)),
    calc(100% / var(--cols)) calc(100% / var(--rows)),
    auto;
  aspect-ratio: calc(var(--cols) / var(--rows));
}

.raft-stage--editor {
  touch-action: none;
}

.raft-cage-tile {
  display: grid;
  align-content: space-between;
  gap: 6px;
  min-width: 0;
  padding: 10px;
  border-radius: 14px;
  border: 1px solid rgba(132, 217, 202, 0.12);
  background: rgba(9, 29, 38, 0.9);
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.16);
}

.raft-cage-tile strong,
.raft-cage-tile span,
.raft-cage-tile small {
  display: block;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.raft-cage-tile strong {
  font-size: 13px;
}

.raft-cage-tile span,
.raft-cage-tile small {
  color: rgba(246, 244, 239, 0.72);
  font-size: 12px;
}

.raft-cage-tile--editor {
  cursor: grab;
}

.raft-cage-tile--editor.is-selected {
  box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.14), 0 12px 24px rgba(0, 0, 0, 0.18);
  transform: translateY(-1px);
}

.raft-cage-tile.is-normal {
  border-color: rgba(118, 232, 196, 0.22);
  background: linear-gradient(135deg, rgba(118, 232, 196, 0.18), rgba(9, 29, 38, 0.9));
}

.raft-cage-tile.is-warning {
  border-color: rgba(255, 191, 112, 0.3);
  background: linear-gradient(135deg, rgba(255, 191, 112, 0.18), rgba(9, 29, 38, 0.9));
}

.raft-cage-tile.is-maintenance {
  border-color: rgba(184, 217, 255, 0.3);
  background: linear-gradient(135deg, rgba(184, 217, 255, 0.16), rgba(9, 29, 38, 0.9));
}

.raft-cage-tile.is-draft {
  border-style: dashed;
}

.raft-inspector {
  display: grid;
  gap: 16px;
}

.raft-inspector-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.raft-unplaced-list {
  display: grid;
  gap: 12px;
}

@media (max-width: 1180px) {
  .raft-editor {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .raft-inspector-grid {
    grid-template-columns: 1fr;
  }

  .raft-stage {
    min-height: 240px;
  }
}
</style>
