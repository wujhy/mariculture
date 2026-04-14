<template>
  <div class="raft-layout-board">
    <div class="raft-summary-grid">
      <article class="raft-summary-card">
        <span>鱼排单元</span>
        <strong>{{ layoutStats.raftCount }}</strong>
        <p>当前已配置鱼排数量</p>
      </article>
      <article class="raft-summary-card">
        <span>已布局网箱</span>
        <strong>{{ layoutStats.cageCount }}</strong>
        <p>已放入鱼排平面的网箱</p>
      </article>
      <article class="raft-summary-card">
        <span>布局占用率</span>
        <strong>{{ layoutStats.occupancyRate }}%</strong>
        <p>按网格面积估算当前占用</p>
      </article>
      <article class="raft-summary-card">
        <span>待补位网箱</span>
        <strong>{{ unplacedCages.length }}</strong>
        <p>台账存在但尚未进入鱼排布局</p>
      </article>
    </div>

    <div v-if="mergedRafts.length" class="raft-board-grid">
      <article v-for="raft in mergedRafts" :key="raft.id" class="raft-shell">
        <div class="raft-shell__head">
          <div>
            <strong>{{ raft.name }}</strong>
            <span>{{ raft.code }} · {{ raft.width }} × {{ raft.height }} 网格</span>
          </div>
          <span class="status-pill is-processing">{{ raft.cages.length }} 个网箱</span>
        </div>

        <div class="raft-stage" :style="raftStageStyle(raft)">
          <div
            v-for="cage in raft.cages"
            :key="cage.id"
            class="raft-cage-tile"
            :class="resolveStatusClass(cage.status)"
            :style="cageStyle(cage)"
          >
            <strong>{{ cage.label || cage.cageCode }}</strong>
            <span>{{ cage.cageCode }}</span>
            <small>{{ cage.w }} × {{ cage.h }}</small>
          </div>
        </div>

        <div class="raft-shell__foot">
          <span>占用 {{ raft.occupancyRate }}%</span>
          <span>{{ raft.warningCount }} 个重点关注</span>
          <span>{{ raft.primarySpecies }}</span>
        </div>
      </article>
    </div>

    <p v-else class="empty-hint">当前还没有鱼排配置，请先在列表维护中建立布局。</p>

    <div v-if="unplacedCages.length" class="raft-unplaced-strip">
      <span>待补位网箱</span>
      <div class="raft-unplaced-tags">
        <i v-for="cage in unplacedCages" :key="cage.cageCode">{{ cage.cageCode }}</i>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  layout: {
    type: Object,
    default: () => ({ rafts: [] })
  },
  cages: {
    type: Array,
    default: () => []
  }
})

const cageMap = computed(() => new Map(props.cages.map((item) => [item.cageCode, item])))

const mergedRafts = computed(() =>
  (props.layout?.rafts ?? []).map((raft) => {
    const cages = [...(raft.cages ?? [])]
      .map((cage) => {
        const meta = cageMap.value.get(cage.cageCode) ?? {}
        return {
          ...cage,
          status: meta.status ?? cage.status ?? '未建档',
          speciesName: meta.speciesName ?? cage.speciesName ?? '待建档'
        }
      })
      .sort((left, right) => left.y - right.y || left.x - right.x || left.cageCode.localeCompare(right.cageCode))

    const occupiedArea = cages.reduce((sum, cage) => sum + cage.w * cage.h, 0)
    const totalArea = raft.width * raft.height
    const dominantSpecies = cages.reduce((state, cage) => {
      const label = cage.speciesName || '待建档'
      state[label] = (state[label] ?? 0) + 1
      return state
    }, {})
    const primarySpecies =
      Object.entries(dominantSpecies).sort((left, right) => right[1] - left[1])[0]?.[0] ?? '待建档'

    return {
      ...raft,
      cages,
      occupancyRate: totalArea ? Number(((occupiedArea / totalArea) * 100).toFixed(1)) : 0,
      warningCount: cages.filter((item) => item.status !== '正常').length,
      primarySpecies
    }
  })
)

const layoutStats = computed(() => ({
  raftCount: mergedRafts.value.length,
  cageCount: mergedRafts.value.reduce((sum, raft) => sum + raft.cages.length, 0),
  occupancyRate: mergedRafts.value.length
    ? Number(
        (
          (mergedRafts.value.reduce(
            (sum, raft) => sum + raft.cages.reduce((total, cage) => total + cage.w * cage.h, 0),
            0
          ) /
            mergedRafts.value.reduce((sum, raft) => sum + raft.width * raft.height, 0)) *
          100
        ).toFixed(1)
      )
    : 0
}))

const unplacedCages = computed(() => {
  const placed = new Set(mergedRafts.value.flatMap((raft) => raft.cages.map((item) => item.cageCode)))
  return props.cages.filter((item) => !placed.has(item.cageCode))
})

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
</script>

<style scoped>
.raft-layout-board {
  display: grid;
  gap: 18px;
}

.raft-summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.raft-summary-card {
  padding: 16px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.raft-summary-card span,
.raft-summary-card strong,
.raft-summary-card p {
  display: block;
}

.raft-summary-card span {
  color: rgba(246, 244, 239, 0.64);
  font-size: 12px;
}

.raft-summary-card strong {
  margin-top: 8px;
  font-size: 24px;
  line-height: 1.1;
}

.raft-summary-card p {
  margin: 8px 0 0;
  color: rgba(246, 244, 239, 0.68);
  font-size: 13px;
}

.raft-board-grid {
  display: grid;
  gap: 18px;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
}

.raft-shell {
  display: grid;
  gap: 14px;
  padding: 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.raft-shell__head,
.raft-shell__foot {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.raft-shell__head strong {
  display: block;
  font-size: 17px;
}

.raft-shell__head span,
.raft-shell__foot span {
  color: rgba(246, 244, 239, 0.68);
  font-size: 13px;
}

.raft-stage {
  display: grid;
  gap: 6px;
  min-height: 240px;
  padding: 10px;
  border-radius: 20px;
  border: 1px solid rgba(132, 217, 202, 0.12);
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

.raft-cage-tile {
  display: grid;
  align-content: space-between;
  gap: 6px;
  min-width: 0;
  padding: 10px;
  border-radius: 14px;
  border: 1px solid rgba(132, 217, 202, 0.12);
  background: rgba(9, 29, 38, 0.88);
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
  color: rgba(246, 244, 239, 0.78);
}

.raft-unplaced-strip {
  display: grid;
  gap: 10px;
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.04);
}

.raft-unplaced-strip > span {
  color: #84d9ca;
  font-size: 13px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.raft-unplaced-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.raft-unplaced-tags i {
  padding: 6px 10px;
  border-radius: 999px;
  border: 1px solid rgba(255, 191, 112, 0.18);
  background: rgba(255, 191, 112, 0.08);
  color: #ffd59d;
  font-style: normal;
  font-size: 12px;
}

@media (max-width: 960px) {
  .raft-summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .raft-summary-grid,
  .raft-board-grid {
    grid-template-columns: 1fr;
  }

  .raft-stage {
    min-height: 200px;
  }
}
</style>
