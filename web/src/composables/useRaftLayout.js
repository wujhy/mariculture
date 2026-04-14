function clamp(value, min, max) {
  return Math.min(Math.max(value, min), max)
}

function normalizeInteger(value, fallback, min, max) {
  const parsed = Number.parseInt(value, 10)
  if (!Number.isFinite(parsed)) {
    return fallback
  }
  return clamp(parsed, min, max)
}

function createLayoutId(prefix) {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(16).slice(2, 6)}`
}

function cloneLayout(layout) {
  return JSON.parse(JSON.stringify(layout))
}

function inferSerialPrefix(cageCode, fallback = 'X') {
  const match = String(cageCode ?? '').toUpperCase().match(/CAGE-([A-Z])/)
  return match?.[1] ?? fallback
}

function defaultRaftSeeds() {
  return [
    {
      id: 'raft-east',
      code: 'RAFT-E01',
      name: '东排一号',
      serialPrefix: 'A',
      width: 24,
      height: 14,
      tone: '#84d9ca'
    },
    {
      id: 'raft-mid',
      code: 'RAFT-M01',
      name: '中排一号',
      serialPrefix: 'B',
      width: 22,
      height: 14,
      tone: '#5baab9'
    },
    {
      id: 'raft-west',
      code: 'RAFT-W01',
      name: '西排一号',
      serialPrefix: 'C',
      width: 22,
      height: 14,
      tone: '#ffd59d'
    }
  ]
}

function createRaft(seed, index = 0) {
  return {
    id: seed.id ?? createLayoutId('raft'),
    code: String(seed.code ?? `RAFT-${String(index + 1).padStart(2, '0')}`),
    name: String(seed.name ?? `鱼排 ${index + 1}`),
    serialPrefix: String(seed.serialPrefix ?? 'A').slice(0, 1).toUpperCase(),
    width: normalizeInteger(seed.width, 22, 8, 48),
    height: normalizeInteger(seed.height, 14, 6, 32),
    tone: seed.tone ?? defaultRaftSeeds()[index % defaultRaftSeeds().length]?.tone ?? '#84d9ca',
    cages: Array.isArray(seed.cages) ? seed.cages : []
  }
}

function clampCageToRaft(cage, raft) {
  const width = normalizeInteger(cage.w, 4, 1, raft.width)
  const height = normalizeInteger(cage.h, 3, 1, raft.height)
  const x = normalizeInteger(cage.x, 0, 0, Math.max(raft.width - width, 0))
  const y = normalizeInteger(cage.y, 0, 0, Math.max(raft.height - height, 0))

  return {
    id: cage.id ?? createLayoutId('cage'),
    cageCode: String(cage.cageCode ?? '').toUpperCase() || `CAGE-${raft.serialPrefix}00`,
    label: String(cage.label ?? '').trim() || String(cage.cageCode ?? '').replace(/^CAGE-/, ''),
    x,
    y,
    w: width,
    h: height,
    speciesName: cage.speciesName ?? '',
    status: cage.status ?? '',
    operationState: cage.operationState ?? ''
  }
}

function intersects(left, right) {
  return !(
    left.x + left.w <= right.x ||
    right.x + right.w <= left.x ||
    left.y + left.h <= right.y ||
    right.y + right.h <= left.y
  )
}

function canPlaceCage(raft, candidate, ignoreId = '') {
  if (
    candidate.x < 0 ||
    candidate.y < 0 ||
    candidate.x + candidate.w > raft.width ||
    candidate.y + candidate.h > raft.height
  ) {
    return false
  }

  return !raft.cages.some((item) => item.id !== ignoreId && intersects(item, candidate))
}

function findAvailablePosition(raft, width = 4, height = 3) {
  for (let y = 0; y <= raft.height - height; y += 1) {
    for (let x = 0; x <= raft.width - width; x += 1) {
      if (canPlaceCage(raft, { x, y, w: width, h: height })) {
        return { x, y }
      }
    }
  }

  return { x: 0, y: 0 }
}

function buildDefaultRaftLayout(cages = []) {
  const layout = {
    version: 1,
    updatedAt: new Date().toISOString(),
    rafts: defaultRaftSeeds().map((seed, index) => createRaft(seed, index))
  }

  const prefixToRaftId = layout.rafts.reduce((map, raft) => {
    map[raft.serialPrefix] = raft.id
    return map
  }, {})

  for (const cage of cages) {
    const prefix = inferSerialPrefix(cage.cageCode, layout.rafts[0]?.serialPrefix ?? 'A')
    const raft = layout.rafts.find((item) => item.id === prefixToRaftId[prefix]) ?? layout.rafts[0]
    if (!raft) {
      continue
    }

    const size = { w: 4, h: 3 }
    const position = findAvailablePosition(raft, size.w, size.h)
    raft.cages.push(
      clampCageToRaft(
        {
          id: createLayoutId('cage'),
          cageCode: cage.cageCode,
          label: String(cage.cageCode ?? '').replace(/^CAGE-/, ''),
          x: position.x,
          y: position.y,
          w: size.w,
          h: size.h,
          speciesName: cage.speciesName,
          status: cage.status,
          operationState: cage.operationState
        },
        raft
      )
    )
  }

  return layout
}

function normalizeRaftLayout(layout, cages = []) {
  if (!layout || !Array.isArray(layout.rafts)) {
    return buildDefaultRaftLayout(cages)
  }

  const normalizedRafts = layout.rafts.map((item, index) => {
    const raft = createRaft(item, index)
    raft.cages = (raft.cages ?? []).map((cage) => clampCageToRaft(cage, raft))
    return raft
  })

  return {
    version: Number.isFinite(Number(layout.version)) ? Number(layout.version) : 1,
    updatedAt: layout.updatedAt ?? new Date().toISOString(),
    rafts: normalizedRafts
  }
}

function summarizeRaftLayout(layout, cages = []) {
  const normalized = normalizeRaftLayout(layout, cages)
  const rafts = normalized.rafts ?? []
  const placedCodes = new Set(rafts.flatMap((raft) => raft.cages.map((cage) => cage.cageCode)))
  const totalArea = rafts.reduce((sum, raft) => sum + raft.width * raft.height, 0)
  const occupiedArea = rafts.reduce(
    (sum, raft) => sum + raft.cages.reduce((total, cage) => total + cage.w * cage.h, 0),
    0
  )
  const unplacedCount = cages.filter((item) => !placedCodes.has(item.cageCode)).length

  return {
    raftCount: rafts.length,
    cageCount: placedCodes.size,
    occupancyRate: totalArea ? Number(((occupiedArea / totalArea) * 100).toFixed(1)) : 0,
    unplacedCount
  }
}

export {
  buildDefaultRaftLayout,
  canPlaceCage,
  cloneLayout,
  createLayoutId,
  findAvailablePosition,
  normalizeRaftLayout,
  summarizeRaftLayout
}
