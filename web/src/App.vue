<template>
  <div v-if="!session" class="auth-shell">
    <section class="auth-card">
      <div class="auth-copy">
        <p class="eyebrow">Marine Operations OS</p>
        <h1>海水网箱养殖平台</h1>
        <p class="auth-intro">
          二期先补登录鉴权，管理端改为先登录再进入业务看板，避免接口继续裸露。
        </p>
        <div class="auth-demo-list">
          <article v-for="account in demoAccounts" :key="account.username" class="auth-demo-item">
            <strong>{{ account.displayName }}</strong>
            <p>{{ roleLabel(account.role) }} · {{ account.username }} / {{ account.password }}</p>
            <button class="ghost-button" type="button" @click="fillDemoAccount(account)">填入此账号</button>
          </article>
        </div>
      </div>

      <form class="auth-form" @submit.prevent="submitLogin">
        <div>
          <p class="eyebrow">Secure Entry</p>
          <h2>登录后进入管理台</h2>
        </div>

        <label class="auth-field">
          <span>用户名</span>
          <input v-model.trim="loginForm.username" type="text" autocomplete="username" />
        </label>

        <label class="auth-field">
          <span>密码</span>
          <input v-model="loginForm.password" type="password" autocomplete="current-password" />
        </label>

        <p v-if="authError" class="auth-error">{{ authError }}</p>

        <button class="auth-submit" type="submit" :disabled="authLoading">
          {{ authLoading ? '登录中...' : '进入系统' }}
        </button>
      </form>
    </section>
  </div>

  <div v-else class="shell">
    <aside class="sidebar">
      <div>
        <p class="eyebrow">Marine Operations OS</p>
        <h1>海水网箱养殖平台</h1>
      </div>
      <nav class="nav-list">
        <button
          v-for="item in navigationLinks"
          :key="item.key"
          class="nav-link"
          :class="{ 'is-active': item.key === activeView }"
          type="button"
          :aria-current="item.key === activeView ? 'page' : undefined"
          @click="selectView(item.key)"
        >
          <span>{{ item.label }}</span>
          <small>{{ item.note }}</small>
        </button>
      </nav>
      <div class="sidebar-foot">
        <div class="sidebar-user">
          <strong>{{ session.user.displayName }}</strong>
          <span>{{ roleLabel(session.user.role) }} · {{ session.user.username }}</span>
          <span>令牌截止 {{ formatExpiry(session.expiresAt) }}</span>
        </div>
        <button class="ghost-button is-muted" type="button" @click="logout">退出登录</button>
      </div>
    </aside>

    <main class="content">
      <div class="content-shell">
        <section class="page-topbar">
          <div class="page-heading">
            <div class="title-with-help">
              <h2 class="page-title">{{ currentView.title }}</h2>
              <span v-if="currentView.description" class="info-tip" tabindex="0" :aria-label="currentView.description">
                <span class="info-tip__icon">?</span>
                <span class="info-tip__bubble">{{ currentView.description }}</span>
              </span>
            </div>
          </div>
          <div class="topbar-metrics">
            <span class="topbar-chip">{{ roleLabel(session.user.role) }}</span>
            <span class="topbar-chip">{{ loading ? '数据同步中' : '数据联动正常' }}</span>
            <span class="topbar-chip">待处理告警 {{ summary.pendingAlerts }}</span>
            <span class="topbar-chip">待办任务 {{ summary.dueTasks }}</span>
          </div>
        </section>

        <section v-if="feedback || pendingAction" class="action-banner-strip">
          <p v-if="feedback" class="notice-banner notice-inline">{{ feedback }}</p>
          <div v-if="pendingAction" class="confirm-strip confirm-strip--inline">
            <div>
              <p class="eyebrow">待确认</p>
              <strong>{{ pendingAction.label }}</strong>
            </div>
            <div class="inline-actions">
              <button class="ghost-button" :disabled="!!actionKey" @click="confirmPendingAction">确认执行</button>
              <button class="ghost-button is-muted" :disabled="!!actionKey" @click="cancelPendingAction">取消</button>
            </div>
          </div>
        </section>

        <section v-if="activeView === 'overview'" class="overview-grid" id="overview">
          <div class="overview-main">
            <section class="hero">
              <div>
                <p class="eyebrow">基地 · {{ summary.farmName }}</p>
                <h2>把看板从“只读演示”推进到“可处置、可流转、可回写”的运维台。</h2>
                <p class="hero-copy">
                  当前页面已经接通告警状态修改、任务流转、网箱状态更新、投喂建议执行、设备保养工单联动，以及销售履约追溯。
                  在 `demo` 模式下会走内存回退，在 `sqlite` 模式下会直接写入本地数据库。
                </p>
                <div v-if="can('ALERT_VIEW') || can('TASK_VIEW') || can('WATER_QUALITY_VIEW')" class="inline-actions">
                  <button class="ghost-button" type="button" :disabled="isBusy('report-operations')" @click="downloadOperationsReport">
                    {{ isBusy('report-operations') ? '导出中' : '导出运维日报' }}
                  </button>
                </div>
              </div>
              <div class="hero-badge">
                <span>{{ loading ? '同步中' : '联动正常' }}</span>
                <strong>{{ summary.pendingAlerts }} 条待处理告警</strong>
              </div>
            </section>

            <section class="stats-grid">
              <StatCard
                v-if="can('CAGE_VIEW')"
                label="鱼排单元"
                :value="raftSummary.raftCount"
                note="已配置的鱼排和网格布局"
              />
              <StatCard label="活跃网箱" :value="summary.activeCages" note="未处于维护状态的在役网箱" />
              <StatCard v-if="can('DEVICE_VIEW')" label="在线设备" :value="onlineDeviceCount" note="设备资产台账中的在线设备数" />
              <StatCard label="存活率" :value="`${summary.survivalRate}%`" note="近 30 天批次均值" />
              <StatCard label="料肉比" :value="summary.feedConversionRate" note="按批次投喂与称重推算" />
              <StatCard label="待办任务" :value="summary.dueTasks" note="未完成的巡检、复检与保养任务" />
            </section>

            <ModuleBoard v-if="can('CAGE_VIEW')" title="鱼排布局总览" subtitle="在经营总览页直接看整个鱼排与网箱分布">
              <RaftLayoutBoard :layout="raftLayout" :cages="cages" />
              <div class="inline-actions">
                <button class="ghost-button" type="button" @click="selectView('cages'); pageTab = 'manage'">进入鱼排维护</button>
                <button class="ghost-button is-muted" type="button" @click="selectView('cages')">查看网箱总览</button>
              </div>
            </ModuleBoard>
          </div>

          <aside class="overview-side">
            <ModuleBoard title="运行席位" subtitle="待处理动作、联动状态与工作提醒">
              <div class="ops-pulse-grid">
                <article class="pulse-card">
                  <span>账号角色</span>
                  <strong>{{ roleLabel(session.user.role) }}</strong>
                </article>
                <article class="pulse-card">
                  <span>最近令牌过期</span>
                  <strong>{{ formatExpiry(session.expiresAt) }}</strong>
                </article>
                <article class="pulse-card">
                  <span>本地回执</span>
                  <strong>{{ recentActions.length }} 条</strong>
                </article>
                <article class="pulse-card">
                  <span>设备联动</span>
                  <strong>{{ can('DEVICE_VIEW') ? `${onlineDeviceCount} 台在线` : '未开放' }}</strong>
                </article>
              </div>
            </ModuleBoard>

            <ModuleBoard title="最近操作" subtitle="保留最近 8 条本地回执">
              <div v-if="recentActions.length" class="receipt-stack">
                <article v-for="entry in recentActions" :key="entry.id" class="receipt-card">
                  <div class="receipt-head">
                    <strong>{{ entry.type }} · {{ entry.title }}</strong>
                    <span class="status-pill" :class="entry.result === 'success' ? 'is-normal' : 'is-warning'">
                      {{ entry.result === 'success' ? '成功' : '失败' }}
                    </span>
                  </div>
                  <p>{{ entry.detail }}</p>
                  <span class="receipt-time">{{ entry.happenedAt }}</span>
                </article>
              </div>
              <ul v-else class="flat-list">
                <li>尚无本地操作回执，执行一次状态更新后会出现在这里。</li>
              </ul>
            </ModuleBoard>
          </aside>
        </section>

        <section v-if="activeView !== 'overview'" class="view-shell">
          <div class="view-main">
            <div class="view-tag-row">
              <button class="chip-button" :class="{ 'is-active': pageTab === 'overview' }" type="button" @click="pageTab = 'overview'">
                功能总览
              </button>
              <button class="chip-button" :class="{ 'is-active': pageTab === 'manage' }" type="button" @click="pageTab = 'manage'">
                列表维护
              </button>
              <button class="chip-button" :class="{ 'is-active': pageTab === 'panel' }" type="button" @click="pageTab = 'panel'">
                联动面板
              </button>
              <button class="chip-button" :class="{ 'is-active': pageTab === 'activity' }" type="button" @click="pageTab = 'activity'">
                最近操作
              </button>
            </div>

            <section v-if="pageTab === 'overview'" class="function-overview">
              <ModuleBoard>
                <div class="overview-chart-grid">
                  <article class="chart-card">
                    <div class="chart-card-head">
                      <strong>关键指标</strong>
                      <span>当前功能页的核心数据对比</span>
                    </div>
                    <div class="chart-bar-grid">
                      <article v-for="item in normalizedOverviewSeries" :key="item.label" class="chart-bar-item">
                        <div class="chart-bar-track">
                          <div class="chart-bar-fill" :style="{ height: `${item.percent}%`, background: item.color }" />
                        </div>
                        <strong>{{ item.display }}</strong>
                        <span>{{ item.label }}</span>
                      </article>
                    </div>
                  </article>

                  <article class="chart-card">
                    <div class="chart-card-head">
                      <strong>状态构成</strong>
                      <span>{{ currentOverviewSegmentsTotal }} 项业务数据</span>
                    </div>
                    <div class="chart-stack">
                      <span
                        v-for="item in normalizedOverviewSegments"
                        :key="item.label"
                        class="chart-stack-segment"
                        :style="{ width: `${item.percent}%`, background: item.color }"
                      />
                    </div>
                    <div class="chart-legend">
                      <article v-for="item in normalizedOverviewSegments" :key="item.label" class="chart-legend-item">
                        <i :style="{ background: item.color }" />
                        <span>{{ item.label }}</span>
                        <strong>{{ item.display }}</strong>
                      </article>
                    </div>
                  </article>
                </div>
                <div v-if="currentOverviewTags.length" class="overview-tag-list">
                  <span v-for="tag in currentOverviewTags" :key="tag" class="overview-tag">{{ tag }}</span>
                </div>
                <div v-if="currentQuickActions.length" class="overview-actions-strip">
                  <span class="overview-actions-label">快捷入口</span>
                  <div class="quick-action-grid">
                    <button
                      v-for="item in currentQuickActions"
                      :key="item.key"
                      class="ghost-button"
                      :class="{ 'is-muted': item.tone === 'muted' }"
                      type="button"
                      :disabled="item.busyKey ? isBusy(item.busyKey) : false"
                      @click="runQuickAction(item.key)"
                    >
                      {{ item.label }}
                    </button>
                  </div>
                </div>
              </ModuleBoard>
            </section>

            <section v-if="pageTab === 'activity'" class="function-activity">
              <ModuleBoard>
                <div v-if="recentActions.length" class="receipt-stack">
                  <article v-for="entry in recentActions" :key="entry.id" class="receipt-card">
                    <div class="receipt-head">
                      <strong>{{ entry.type }} · {{ entry.title }}</strong>
                      <span class="status-pill" :class="entry.result === 'success' ? 'is-normal' : 'is-warning'">
                        {{ entry.result === 'success' ? '成功' : '失败' }}
                      </span>
                    </div>
                    <p>{{ entry.detail }}</p>
                    <span class="receipt-time">{{ entry.happenedAt }}</span>
                  </article>
                </div>
                <ul v-else class="flat-list">
                  <li>当前没有最近操作回执，进入列表维护后执行动作会在这里显示。</li>
                </ul>
              </ModuleBoard>
            </section>

            <section v-if="pageTab === 'overview' && activeView === 'cages' && can('CAGE_VIEW')" class="dashboard-section section-single">
              <ModuleBoard title="鱼排功能总览" subtitle="先看整体布局和待补位网箱，再进入维护">
                <RaftLayoutBoard :layout="raftLayout" :cages="cages" />
                <div class="inline-actions">
                  <button class="ghost-button" type="button" @click="pageTab = 'manage'">切换到鱼排维护</button>
                </div>
              </ModuleBoard>
            </section>
        <section v-if="pageTab === 'manage' && activeView === 'species' && can('SPECIES_VIEW')" class="layout-grid dashboard-section section-single" id="species">
          <div class="section-lead">
            <p class="eyebrow">Species</p>
            <h3>品种与覆盖</h3>
            <p>先看基础档案，再看当前投苗和网箱分布，方便判断排产与适养风险。</p>
          </div>
          <ModuleBoard title="品种档案" subtitle="学名、适养区间与常见病害一屏查看">
            <div v-if="speciesProfiles.length" class="task-stack">
              <article v-for="species in speciesProfiles" :key="species.code" class="task-card">
                <div class="task-head">
                  <div>
                    <strong>{{ species.name }}</strong>
                    <p>{{ species.scientificName }}</p>
                  </div>
                  <span class="status-pill is-processing">{{ species.growthCycleDays }} 天</span>
                </div>
                <p class="plan-meta">适温 {{ species.suitableTemperature }} · 盐度 {{ species.suitableSalinity }}</p>
                <p class="plan-strategy">常见病害：{{ species.commonDiseases }}</p>
              </article>
            </div>
            <p v-else class="empty-hint">当前没有品种档案数据。</p>
          </ModuleBoard>

        </section>

        <section v-if="pageTab === 'panel' && activeView === 'species' && can('SPECIES_VIEW')" class="layout-grid dashboard-section section-single" id="species-panel">
          <div class="section-lead">
            <p class="eyebrow">Species</p>
            <h3>品种联动</h3>
            <p>把当前批次和网箱覆盖单独放到联动面板，阅读压力更低。</p>
          </div>
          <ModuleBoard title="品种覆盖" subtitle="当前批次和网箱分布">
            <div v-if="speciesCoverage.length" class="task-stack">
              <article v-for="coverage in speciesCoverage" :key="coverage.name" class="task-card">
                <div class="task-head">
                  <div>
                    <strong>{{ coverage.name }}</strong>
                    <p>{{ coverage.scientificName }}</p>
                  </div>
                  <span class="status-pill" :class="coverage.batchCount ? 'is-normal' : 'is-warning'">
                    {{ coverage.batchCount ? '已投苗' : '待排产' }}
                  </span>
                </div>
                <p class="plan-meta">在养批次 {{ coverage.batchCount }} 个 · 覆盖网箱 {{ coverage.cageCount }} 个</p>
                <p class="plan-strategy">适温 {{ coverage.suitableTemperature }} · 盐度 {{ coverage.suitableSalinity }}</p>
              </article>
            </div>
            <p v-else class="empty-hint">当前没有品种覆盖数据。</p>
          </ModuleBoard>
        </section>

        <section v-if="pageTab === 'manage' && activeView === 'farming' && (can('BATCH_VIEW') || can('FEEDING_VIEW'))" class="layout-grid dashboard-section section-single" id="farming">
          <div class="section-lead">
            <p class="eyebrow">Farming</p>
            <h3>养殖执行</h3>
            <p>把批次台账和投喂动作并排展示，减少在执行层面来回切换视角。</p>
          </div>
        <ModuleBoard v-if="can('BATCH_VIEW')" title="养殖批次台账" subtitle="批次、网箱与饲料品牌联动查看">
          <div class="table-shell">
            <table class="data-table">
              <thead>
                <tr>
                  <th>批次编号</th>
                  <th>品种</th>
                  <th>网箱</th>
                  <th>投苗日期</th>
                  <th>预计出栏</th>
                  <th>饲料品牌</th>
                  <th>状态</th>
                </tr>
              </thead>
              <tbody v-if="batches.length">
                <tr v-for="batch in batches" :key="batch.batchCode">
                  <td>{{ batch.batchCode }}</td>
                  <td>{{ batch.speciesName }}</td>
                  <td>{{ batch.cageCode }}</td>
                  <td>{{ batch.seededOn }}</td>
                  <td>{{ batch.targetHarvestOn }}</td>
                  <td>{{ batch.feedBrand }}</td>
                  <td>
                    <span class="status-pill" :class="batchStatusClass(batch.status)">{{ batch.status }}</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <p v-if="!batches.length" class="empty-hint">当前没有养殖批次数据。</p>
        </ModuleBoard>

      </section>

      <section v-if="pageTab === 'panel' && activeView === 'farming' && (can('BATCH_VIEW') || can('FEEDING_VIEW'))" class="layout-grid dashboard-section section-single" id="farming-panel">
        <div class="section-lead">
          <p class="eyebrow">Farming</p>
          <h3>投喂联动</h3>
          <p>把执行建议单独拆开，批次台账和日常动作不再挤在同一屏。</p>
        </div>
        <ModuleBoard v-if="can('FEEDING_VIEW')" title="投喂建议" subtitle="按批次执行建议并记录状态">
          <div class="filter-row">
            <button
              v-for="option in feedingPlanFilters"
              :key="option.value"
              class="chip-button"
              :class="{ 'is-active': feedingPlanFilter === option.value }"
              @click="feedingPlanFilter = option.value"
            >
              {{ option.label }}
            </button>
          </div>

          <div v-if="filteredFeedingPlans.length" class="task-stack">
            <article v-for="plan in filteredFeedingPlans" :key="plan.planCode" class="task-card">
              <div class="task-head">
                <div>
                  <strong>{{ plan.planCode }}</strong>
                  <p>{{ plan.batchCode }} · {{ plan.cageCode }}</p>
                </div>
                <span class="status-pill" :class="feedingPlanStatusClass(plan.status)">{{ plan.status }}</span>
              </div>
              <p class="plan-meta">{{ plan.feedName }} · {{ plan.recommendedAmount }} · {{ plan.feedingWindow }}</p>
              <p class="plan-strategy">{{ plan.strategy }}</p>
              <div v-if="can('FEEDING_MANAGE')" class="inline-actions">
                <button
                  v-if="plan.status === '待执行'"
                  class="ghost-button"
                  :disabled="isBusy(`feeding-plan-${plan.planCode}-执行中`)"
                  @click="queueFeedingPlanAction(plan.planCode, '执行中')"
                >
                  开始执行
                </button>
                <button
                  v-if="plan.status !== '已执行'"
                  class="ghost-button is-muted"
                  :disabled="isBusy(`feeding-plan-${plan.planCode}-已执行`)"
                  @click="queueFeedingPlanAction(plan.planCode, '已执行')"
                >
                  标记已执行
                </button>
              </div>
            </article>
          </div>
          <p v-else class="empty-hint">当前筛选条件下没有投喂建议需要展示。</p>
        </ModuleBoard>
      </section>

      <section
        v-if="(pageTab === 'manage' || pageTab === 'panel') && ((activeView === 'cages' && can('CAGE_VIEW')) || (activeView === 'alerts' && can('ALERT_VIEW')))"
        class="dashboard-section section-single"
      >
        <div class="section-lead">
          <p class="eyebrow">{{ activeView === 'alerts' ? 'Alerts' : 'Operations' }}</p>
          <h3>{{ activeView === 'alerts' ? '告警中心' : '网箱设施' }}</h3>
          <p>{{ activeView === 'alerts' ? '按优先级推进处置闭环，集中处理异常并回看最近告警状态。' : '网箱状态、环境指标和作业状态集中在同一页处理，减少设施巡检时的跳转。' }}</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard
              v-if="activeView === 'cages' && can('CAGE_VIEW')"
              title="鱼排配置编辑"
              subtitle="拖拽维护网箱在鱼排内的位置、长宽、数量和标号"
            >
              <RaftLayoutEditor
                :model-value="raftLayout"
                :cages="cages"
                :editable="can('CAGE_MANAGE')"
                @update:modelValue="setRaftLayout"
              />
              <div v-if="can('CAGE_MANAGE')" class="inline-actions">
                <button class="ghost-button" type="button" :disabled="isBusy('raft-layout-save') || !raftLayoutDirty" @click="persistRaftLayout">
                  {{ isBusy('raft-layout-save') ? '保存中' : '保存鱼排布局' }}
                </button>
                <button class="ghost-button is-muted" type="button" :disabled="isBusy('raft-layout-reload')" @click="reloadRaftLayout">
                  {{ isBusy('raft-layout-reload') ? '刷新中' : '从服务端重载' }}
                </button>
                <button class="ghost-button is-muted" type="button" @click="resetRaftLayout">恢复默认布局</button>
              </div>
              <p v-if="can('CAGE_MANAGE') && raftLayoutDirty" class="empty-hint">当前鱼排布局有未保存改动，保存后总览和其他终端会同步使用新布局。</p>
            </ModuleBoard>
            <ModuleBoard v-if="activeView === 'cages' && can('CAGE_VIEW')" id="cages" title="网箱设施看板" subtitle="状态切换会同步刷新首页汇总">
              <div class="filter-row">
                <button
                  v-for="option in cageFilters"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': cageFilter === option.value }"
                  @click="cageFilter = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前筛选</span>
                <strong>{{ currentCageFilterLabel }}</strong>
                <span>{{ filteredCages.length }} 个网箱</span>
              </div>

              <div class="table-shell">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>网箱编号</th>
                      <th>品种</th>
                      <th>状态</th>
                      <th>溶解氧</th>
                      <th>pH</th>
                      <th>存塘量</th>
                      <th>作业状态</th>
                      <th>操作</th>
                    </tr>
                  </thead>
                  <tbody v-if="filteredCages.length">
                    <tr v-for="cage in displayedCages" :key="cage.cageCode">
                      <td>{{ cage.cageCode }}</td>
                      <td>{{ cage.speciesName }}</td>
                      <td>
                        <span class="status-pill" :class="statusClass(cage.status)">{{ cage.status }}</span>
                      </td>
                      <td>{{ cage.dissolvedOxygen }}</td>
                      <td>{{ cage.ph }}</td>
                      <td>{{ cage.stockCount }}</td>
                      <td>{{ cage.operationState }}</td>
                      <td class="actions-cell">
                        <div v-if="can('CAGE_MANAGE')" class="inline-actions">
                          <button
                            v-if="cage.status !== '维护'"
                            class="ghost-button"
                            :disabled="isBusy(`cage-${cage.cageCode}-维护`)"
                            @click="queueCageAction(cage, '维护', '设备保养')"
                          >
                            转维护
                          </button>
                          <button
                            v-if="cage.status !== '正常'"
                            class="ghost-button is-muted"
                            :disabled="isBusy(`cage-${cage.cageCode}-正常`)"
                            @click="queueCageAction(cage, '正常', '复检完成')"
                          >
                            恢复正常
                          </button>
                        </div>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <p v-if="!filteredCages.length" class="empty-hint">当前筛选条件下没有匹配的网箱。</p>
            </ModuleBoard>

            <ModuleBoard v-if="activeView === 'alerts' && can('ALERT_VIEW')" id="alerts" title="告警中心" subtitle="按优先级推进处置闭环">
              <div class="filter-row">
                <button
                  v-for="option in alertFilters"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': alertFilter === option.value }"
                  @click="alertFilter = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前筛选</span>
                <strong>{{ currentAlertFilterLabel }}</strong>
                <span>{{ filteredAlerts.length }} 条告警</span>
              </div>

              <ul v-if="filteredAlerts.length" class="timeline-list">
                <li v-for="alert in displayedAlerts" :key="alert.alertCode">
                  <div class="timeline-main">
                    <strong>{{ alert.title }}</strong>
                    <p>{{ alert.priority }} · {{ alert.happenedAt }}</p>
                    <div class="timeline-row">
                      <span class="status-pill" :class="alertStatusClass(alert.status)">{{ alert.status }}</span>
                      <div v-if="can('ALERT_MANAGE')" class="inline-actions">
                        <button
                          v-if="alert.status !== '处理中'"
                          class="ghost-button"
                          :disabled="isBusy(`alert-${alert.alertCode}-处理中`)"
                          @click="queueAlertAction(alert.alertCode, '处理中')"
                        >
                          转处理中
                        </button>
                        <button
                          v-if="alert.status !== '已处理'"
                          class="ghost-button is-muted"
                          :disabled="isBusy(`alert-${alert.alertCode}-已处理`)"
                          @click="queueAlertAction(alert.alertCode, '已处理')"
                        >
                          标记已处理
                        </button>
                      </div>
                    </div>
                  </div>
                </li>
              </ul>
              <p v-else class="empty-hint">当前筛选条件下没有告警需要展示。</p>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard v-if="activeView === 'cages' && can('CAGE_VIEW')" title="待处置网箱" subtitle="优先处理预警和维护中的设施">
              <div v-if="cageActionItems.length" class="signal-stack">
                <article v-for="cage in cageActionItems" :key="cage.cageCode" class="signal-card">
                  <div class="signal-head">
                    <strong>{{ cage.cageCode }}</strong>
                    <span class="status-pill" :class="statusClass(cage.status)">{{ cage.status }}</span>
                  </div>
                  <p>{{ cage.speciesName }} · 溶氧 {{ cage.dissolvedOxygen }} · pH {{ cage.ph }}</p>
                  <span>{{ cage.operationState }} · 存塘 {{ cage.stockCount }}</span>
                </article>
              </div>
              <p v-else class="empty-hint">当前筛选结果里没有需要优先处置的网箱。</p>
            </ModuleBoard>

            <ModuleBoard v-if="activeView === 'cages' && can('CAGE_VIEW')" title="作业提醒" subtitle="网箱状态切换前建议先确认以下事项">
              <ul class="flat-list">
                <li>预警网箱优先复检溶氧和 pH，再决定是否转入维护。</li>
                <li>维护中的网箱需要和设备保养工单同步推进，避免状态不同步。</li>
                <li>恢复正常前建议确认复检完成并补齐现场说明。</li>
              </ul>
            </ModuleBoard>

            <ModuleBoard v-if="activeView === 'alerts' && can('ALERT_VIEW')" title="待闭环告警" subtitle="优先跟进未处理和处理中告警">
              <div v-if="alertActionItems.length" class="task-stack">
                <article v-for="alert in alertActionItems" :key="alert.alertCode" class="task-card">
                  <div class="task-head">
                    <div>
                      <strong>{{ alert.title }}</strong>
                      <p>{{ alert.alertCode }} · {{ alert.happenedAt }}</p>
                    </div>
                    <span class="status-pill" :class="alertStatusClass(alert.status)">{{ alert.status }}</span>
                  </div>
                  <p class="plan-meta">{{ alert.priority }}</p>
                  <p class="plan-strategy">建议先推进到处理中，再补齐闭环动作。</p>
                </article>
              </div>
              <p v-else class="empty-hint">当前筛选结果里没有待跟进的告警。</p>
            </ModuleBoard>

            <ModuleBoard v-if="activeView === 'alerts' && can('ALERT_VIEW')" title="处置提示" subtitle="按后台工作流推进告警闭环">
              <ul class="flat-list">
                <li>高优先级告警先进入处理中，避免在未处理状态长期挂起。</li>
                <li>已处理前建议确认现场动作已经完成并有回执记录。</li>
                <li>如告警来源是设备或水质异常，可联动对应页面继续处理。</li>
              </ul>
            </ModuleBoard>
          </aside>
        </div>
      </section>

      <section v-if="(pageTab === 'manage' || pageTab === 'panel') && activeView === 'devices' && (can('DEVICE_VIEW') || can('MAINTENANCE_VIEW'))" class="dashboard-section section-single" id="devices">
        <div class="section-lead">
          <p class="eyebrow">Devices</p>
          <h3>设备与保养</h3>
          <p>资产、遥测和工单串成一个设备域，减少设备管理页面的碎片感。</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard v-if="can('DEVICE_VIEW')" title="设备资产台账" subtitle="增氧机、投喂机、传感器与发电机统一纳管">
              <div class="filter-row">
                <button
                  v-for="option in deviceFilters"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': deviceFilter === option.value }"
                  @click="deviceFilter = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前筛选</span>
                <strong>{{ currentDeviceFilterLabel }}</strong>
                <span>{{ filteredDevices.length }} 台设备</span>
              </div>

              <div class="table-shell">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>设备编号</th>
                      <th>设备名称</th>
                      <th>类型</th>
                      <th>片区</th>
                      <th>网箱</th>
                      <th>状态</th>
                      <th>最近通讯</th>
                      <th>下次保养</th>
                    </tr>
                  </thead>
                  <tbody v-if="filteredDevices.length">
                    <tr v-for="device in displayedDevices" :key="device.deviceCode">
                      <td>{{ device.deviceCode }}</td>
                      <td>{{ device.deviceName }}</td>
                      <td>{{ device.deviceType }}</td>
                      <td>{{ device.areaName }}</td>
                      <td>{{ device.cageCode }}</td>
                      <td>
                        <span class="status-pill" :class="deviceStatusClass(device.status)">{{ device.status }}</span>
                      </td>
                      <td>{{ device.lastReadingAt }}</td>
                      <td>{{ device.nextMaintenanceOn }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <p v-if="!filteredDevices.length" class="empty-hint">当前筛选条件下没有匹配的设备资产。</p>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard v-if="can('DEVICE_VIEW')" title="设备遥测工作台" subtitle="模拟回传与最近预警">
              <div v-if="can('DEVICE_MANAGE')" class="action-launcher">
                <p class="empty-hint">遥测回传改为弹出框，页面里只保留最近预警，减少面板拥挤。</p>
                <div class="inline-actions">
                  <button class="ghost-button" type="button" @click="openTelemetryDialog">打开回传窗口</button>
                  <button class="ghost-button is-muted" type="button" @click="resetTelemetryForm">重置草稿</button>
                </div>
              </div>
              <p v-else class="empty-hint">当前账号可查看遥测记录，但没有设备回传权限。</p>

              <div v-if="telemetryWarningRecords.length" class="signal-stack">
                <article v-for="record in telemetryWarningRecords" :key="record.recordCode" class="signal-card">
                  <div class="signal-head">
                    <strong>{{ record.deviceName }}</strong>
                    <span class="status-pill is-warning">{{ record.riskLevel }}</span>
                  </div>
                  <p>{{ record.metricName }} {{ record.metricValue }}{{ record.unit ? ` ${record.unit}` : '' }}</p>
                  <span>{{ record.recordedAt }}</span>
                </article>
              </div>
              <p v-else class="empty-hint">最近遥测里没有新的预警读数。</p>
            </ModuleBoard>

            <ModuleBoard v-if="can('MAINTENANCE_VIEW')" title="保养工单" subtitle="工单推进会同步联动设备状态">
              <div class="filter-row">
                <button
                  v-for="option in maintenanceOrderFilters"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': maintenanceOrderFilter === option.value }"
                  @click="maintenanceOrderFilter = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前筛选</span>
                <strong>{{ currentMaintenanceFilterLabel }}</strong>
                <span>{{ filteredMaintenanceOrders.length }} 条工单</span>
              </div>

              <div v-if="filteredMaintenanceOrders.length" class="task-stack">
                <article v-for="order in displayedMaintenanceOrders" :key="order.orderCode" class="task-card">
                  <div class="task-head">
                    <div>
                      <strong>{{ order.title }}</strong>
                      <p>{{ order.orderCode }} · {{ order.deviceCode }} · {{ order.assignee }}</p>
                    </div>
                    <span class="status-pill" :class="maintenanceStatusClass(order.status)">{{ order.status }}</span>
                  </div>
                  <p class="plan-meta">{{ order.priority }} · 计划 {{ order.plannedOn }}</p>
                  <p class="plan-strategy">{{ order.remark }}</p>
                  <div v-if="can('MAINTENANCE_MANAGE')" class="inline-actions">
                    <button
                      v-if="order.status === '待处理'"
                      class="ghost-button"
                      :disabled="isBusy(`maintenance-${order.orderCode}-处理中`)"
                      @click="queueMaintenanceOrderAction(order.orderCode, '处理中')"
                    >
                      开始检修
                    </button>
                    <button
                      v-if="order.status !== '已完成'"
                      class="ghost-button is-muted"
                      :disabled="isBusy(`maintenance-${order.orderCode}-已完成`)"
                      @click="queueMaintenanceOrderAction(order.orderCode, '已完成')"
                    >
                      标记完成
                    </button>
                  </div>
                </article>
              </div>
              <p v-else class="empty-hint">当前筛选条件下没有保养工单需要展示。</p>
            </ModuleBoard>
          </aside>
        </div>
      </section>

      <section v-if="(pageTab === 'manage' || pageTab === 'panel') && activeView === 'water-quality' && can('WATER_QUALITY_VIEW')" class="dashboard-section section-single" id="water-quality">
        <div class="section-lead">
          <p class="eyebrow">Environment</p>
          <h3>水质记录</h3>
          <p>录入表单和最近记录并排，保证采集后能立即回看最新环境变化。</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard title="水质录入工作台" subtitle="录入后会刷新网箱当前溶氧与 pH 指标">
              <div v-if="can('WATER_QUALITY_CREATE')" class="action-launcher">
                <p class="empty-hint">水质录入收进弹出框，列表页只保留回看和异常关注。</p>
                <div class="inline-actions">
                  <button class="ghost-button" type="button" @click="openWaterQualityDialog">打开录入窗口</button>
                  <button class="ghost-button is-muted" type="button" @click="resetWaterQualityForm">重置草稿</button>
                </div>
              </div>
              <p v-else class="empty-hint">当前账号可查看水质记录，但没有录入权限。</p>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard title="异常关注" subtitle="优先处理最近出现预警的记录">
              <div v-if="waterQualityWarningRecords.length" class="signal-stack">
                <article v-for="record in waterQualityWarningRecords" :key="record.recordCode" class="signal-card">
                  <div class="signal-head">
                    <strong>{{ record.cageCode }}</strong>
                    <span class="status-pill is-warning">{{ record.riskLevel }}</span>
                  </div>
                  <p>溶氧 {{ record.dissolvedOxygen }} · pH {{ record.ph }} · 盐度 {{ record.salinity }}</p>
                  <span>{{ record.recordedOn }} · {{ record.inspector }}</span>
                </article>
              </div>
              <p v-else class="empty-hint">最近水质记录里没有新的预警项。</p>
            </ModuleBoard>

            <ModuleBoard title="最近水质" subtitle="优先展示最近 5 条记录">
              <div v-if="recentWaterQualityRecords.length" class="task-stack">
                <article v-for="record in recentWaterQualityRecords" :key="record.recordCode" class="task-card">
                  <div class="task-head">
                    <div>
                      <strong>{{ record.cageCode }} · {{ record.recordCode }}</strong>
                      <p>{{ record.recordedOn }} · {{ record.inspector }}</p>
                    </div>
                    <span class="status-pill" :class="record.riskLevel === '预警' ? 'is-warning' : 'is-normal'">
                      {{ record.riskLevel }}
                    </span>
                  </div>
                  <p class="plan-meta">
                    水温 {{ record.waterTemperature }}℃ · 溶氧 {{ record.dissolvedOxygen }} · pH {{ record.ph }} · 盐度 {{ record.salinity }}
                  </p>
                  <p v-if="record.remark" class="plan-strategy">{{ record.remark }}</p>
                </article>
              </div>
              <p v-else class="empty-hint">当前没有水质记录。</p>
            </ModuleBoard>
          </aside>
        </div>
      </section>

      <section v-if="(pageTab === 'manage' || pageTab === 'panel') && activeView === 'sales' && (can('SALES_VIEW') || can('ANALYTICS_VIEW'))" class="dashboard-section section-single" id="sales">
        <div class="section-lead">
          <p class="eyebrow">Sales</p>
          <h3>销售与经营</h3>
          <p>把履约过程和经营指标放在同一业务段，便于从订单直接切到经营结果。</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard v-if="can('SALES_VIEW')" title="销售追溯" subtitle="订单履约、批次追溯与冷链状态联动查看">
              <div class="inline-actions">
                <button class="ghost-button" type="button" :disabled="isBusy('report-sales')" @click="downloadSalesReport">
                  {{ isBusy('report-sales') ? '导出中' : '导出经营报表 CSV' }}
                </button>
              </div>

              <div class="filter-row">
                <button
                  v-for="option in salesOrderFilters"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': salesOrderFilter === option.value }"
                  @click="salesOrderFilter = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前筛选</span>
                <strong>{{ currentSalesOrderFilterLabel }}</strong>
                <span>{{ filteredSalesOrders.length }} 条订单</span>
              </div>

              <div class="table-shell">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>订单号</th>
                      <th>追溯码</th>
                      <th>批次</th>
                      <th>客户</th>
                      <th>重量</th>
                      <th>金额</th>
                      <th>冷链</th>
                      <th>状态</th>
                      <th>操作</th>
                    </tr>
                  </thead>
                  <tbody v-if="filteredSalesOrders.length">
                    <tr v-for="order in displayedSalesOrders" :key="order.orderCode">
                      <td>{{ order.orderCode }}</td>
                      <td>{{ order.traceCode }}</td>
                      <td>{{ order.batchCode }}</td>
                      <td>{{ order.customerName }}</td>
                      <td>{{ order.quantityKg }} kg</td>
                      <td>{{ formatCurrency(order.totalAmount) }}</td>
                      <td>
                        <span class="status-pill" :class="coldChainStatusClass(order.coldChainStatus)">{{ order.coldChainStatus }}</span>
                      </td>
                      <td>
                        <span class="status-pill" :class="salesOrderStatusClass(order.status)">{{ order.status }}</span>
                      </td>
                      <td class="actions-cell">
                        <div v-if="can('SALES_MANAGE')" class="inline-actions">
                          <button
                            v-if="order.status === '待发货'"
                            class="ghost-button"
                            :disabled="isBusy(`sales-order-${order.orderCode}-运输中`)"
                            @click="queueSalesOrderAction(order.orderCode, '运输中')"
                          >
                            发起出库
                          </button>
                          <button
                            v-if="order.status !== '已签收'"
                            class="ghost-button is-muted"
                            :disabled="isBusy(`sales-order-${order.orderCode}-已签收`)"
                            @click="queueSalesOrderAction(order.orderCode, '已签收')"
                          >
                            标记签收
                          </button>
                        </div>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <p v-if="!filteredSalesOrders.length" class="empty-hint">当前筛选条件下没有销售订单。</p>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard v-if="can('ANALYTICS_VIEW')" title="经营分析" subtitle="销售、闭环与追溯覆盖的关键经营指标">
              <div class="stats-grid">
                <StatCard label="销售额" :value="formatCurrency(analyticsOverview.totalSalesAmount)" note="当前订单台账累计金额" />
                <StatCard label="均价" :value="`${analyticsOverview.averageUnitPrice} 元/kg`" note="按订单金额和重量折算" />
                <StatCard label="毛利率" :value="`${analyticsOverview.grossMarginRate}%`" note="基于订单金额和估算成本" />
                <StatCard label="签收率" :value="`${analyticsOverview.signedOrderRate}%`" note="已签收订单占比" />
                <StatCard label="追溯覆盖率" :value="`${analyticsOverview.traceabilityCoverageRate}%`" note="已配置批次追溯码的订单占比" />
                <StatCard label="告警闭环率" :value="`${analyticsOverview.alertClosureRate}%`" note="已处理告警占全部告警比重" />
                <StatCard label="保养完成率" :value="`${analyticsOverview.maintenanceCompletionRate}%`" note="已完成保养工单占比" />
              </div>
            </ModuleBoard>

            <ModuleBoard v-if="can('SALES_VIEW')" title="履约关注" subtitle="优先关注未签收订单">
              <div v-if="salesActionOrders.length" class="task-stack">
                <article v-for="order in salesActionOrders" :key="order.orderCode" class="task-card">
                  <div class="task-head">
                    <div>
                      <strong>{{ order.orderCode }}</strong>
                      <p>{{ order.customerName }} · {{ order.quantityKg }} kg</p>
                    </div>
                    <span class="status-pill" :class="salesOrderStatusClass(order.status)">{{ order.status }}</span>
                  </div>
                  <p class="plan-meta">冷链 {{ order.coldChainStatus }} · {{ formatCurrency(order.totalAmount) }}</p>
                  <p class="plan-strategy">{{ order.traceCode }} · {{ order.batchCode }}</p>
                </article>
              </div>
              <p v-else class="empty-hint">当前筛选结果里没有待跟进的履约订单。</p>
            </ModuleBoard>
          </aside>
        </div>
      </section>

        <section v-if="(pageTab === 'manage' || pageTab === 'panel') && activeView === 'tasks' && can('TASK_VIEW')" class="dashboard-section section-single" id="tasks">
        <div class="section-lead">
          <p class="eyebrow">Tasks</p>
          <h3>任务协同</h3>
          <p>任务流转改成单列主板，适合连续处理，不再和次级模块竞争阅读注意力。</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard title="任务流转" subtitle="移动端任务与管理端状态同步">
              <div class="filter-row">
                <button
                  v-for="option in taskFilters"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': taskFilter === option.value }"
                  @click="taskFilter = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前筛选</span>
                <strong>{{ currentTaskFilterLabel }}</strong>
                <span>{{ filteredTasks.length }} 条任务</span>
              </div>

              <div v-if="filteredTasks.length" class="task-stack">
                <article v-for="task in displayedTasks" :key="task.taskCode" class="task-card">
                  <div class="task-head">
                    <div>
                      <strong>{{ task.title }}</strong>
                      <p>{{ task.area }} · {{ task.deadline }}</p>
                    </div>
                    <span class="status-pill" :class="taskStatusClass(task.status)">{{ task.status }}</span>
                  </div>
                  <div v-if="can('TASK_MANAGE')" class="inline-actions">
                    <button
                      v-if="task.status === '待处理'"
                      class="ghost-button"
                      :disabled="isBusy(`task-${task.taskCode}-处理中`)"
                      @click="queueTaskAction(task.taskCode, '处理中')"
                    >
                      开始处理
                    </button>
                    <button
                      v-if="task.status !== '已完成'"
                      class="ghost-button is-muted"
                      :disabled="isBusy(`task-${task.taskCode}-已完成`)"
                      @click="queueTaskAction(task.taskCode, '已完成')"
                    >
                      标记完成
                    </button>
                  </div>
                </article>
              </div>
              <p v-else class="empty-hint">当前筛选条件下没有任务需要展示。</p>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard title="待推进任务" subtitle="优先关注未完成任务">
              <div v-if="taskActionItems.length" class="task-stack">
                <article v-for="task in taskActionItems" :key="task.taskCode" class="task-card">
                  <div class="task-head">
                    <div>
                      <strong>{{ task.title }}</strong>
                      <p>{{ task.taskCode }} · {{ task.area }}</p>
                    </div>
                    <span class="status-pill" :class="taskStatusClass(task.status)">{{ task.status }}</span>
                  </div>
                  <p class="plan-meta">{{ task.deadline }}</p>
                  <p class="plan-strategy">建议先更新状态，再补充现场处理动作。</p>
                </article>
              </div>
              <p v-else class="empty-hint">当前筛选结果里没有待推进的任务。</p>
            </ModuleBoard>

            <ModuleBoard title="处理提示" subtitle="任务页建议的推进顺序">
              <ul class="flat-list">
                <li>先清理待处理任务，再回收处理中任务，避免状态长时间停滞。</li>
                <li>截止时间靠前的任务建议优先推进。</li>
                <li>状态更新后回看工作台和最近操作确认写入结果。</li>
              </ul>
            </ModuleBoard>
          </aside>
        </div>
      </section>

      <section v-if="(pageTab === 'manage' || pageTab === 'panel') && activeView === 'audit' && can('AUDIT_VIEW')" class="dashboard-section section-single" id="audit">
        <div class="section-lead">
          <p class="eyebrow">Audit</p>
          <h3>操作审计</h3>
          <p>把导出和最近写操作放在同一个审计区，方便复盘管理端变更。</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard title="操作审计" subtitle="记录关键写操作的账号、接口和结果">
              <div class="inline-actions">
                <button class="ghost-button" type="button" :disabled="isBusy('report-audit')" @click="downloadAuditReport">
                  {{ isBusy('report-audit') ? '导出中' : '导出审计报表 CSV' }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">当前范围</span>
                <strong>最近 12 条审计日志</strong>
                <span>{{ auditLogs.length }} 条记录</span>
              </div>
              <div v-if="auditLogs.length" class="receipt-stack">
                <article v-for="entry in auditLogs" :key="entry.id" class="receipt-card">
                  <div class="receipt-head">
                    <strong>{{ entry.action }} · {{ entry.displayName }}</strong>
                    <span class="status-pill" :class="entry.result === '成功' ? 'is-normal' : 'is-warning'">
                      {{ entry.result }}
                    </span>
                  </div>
                  <p>{{ entry.requestMethod }} {{ entry.requestPath }} · {{ roleLabel(entry.role) }}</p>
                  <span class="receipt-time">{{ entry.happenedAt }}</span>
                </article>
              </div>
              <p v-else class="empty-hint">当前没有审计日志。</p>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard title="导出与异常" subtitle="优先关注失败回执和审计导出状态">
              <div class="mini-stats-grid">
                <article class="mini-stat-card">
                  <span>报表导出</span>
                  <strong>{{ isBusy('report-audit') ? '导出中' : '待命' }}</strong>
                  <p>当前审计报表导出任务状态</p>
                </article>
                <article class="mini-stat-card">
                  <span>失败回执</span>
                  <strong>{{ failedRecentActions.length }} 条</strong>
                  <p>本地操作回执里最近出现的失败记录</p>
                </article>
              </div>
            </ModuleBoard>

            <ModuleBoard title="最近失败回执" subtitle="帮助定位写操作异常">
              <div v-if="failedRecentActions.length" class="receipt-stack">
                <article v-for="entry in failedRecentActions" :key="entry.id" class="receipt-card">
                  <div class="receipt-head">
                    <strong>{{ entry.type }} · {{ entry.title }}</strong>
                    <span class="status-pill is-warning">失败</span>
                  </div>
                  <p>{{ entry.detail }}</p>
                  <span class="receipt-time">{{ entry.happenedAt }}</span>
                </article>
              </div>
              <ul v-else class="flat-list">
                <li>最近本地回执里没有失败记录。</li>
              </ul>
            </ModuleBoard>
          </aside>
        </div>
      </section>

      <section v-if="(pageTab === 'manage' || pageTab === 'panel') && activeView === 'dictionaries' && can('DICTIONARY_VIEW')" class="dashboard-section section-single" id="dictionaries">
        <div class="section-lead">
          <p class="eyebrow">Dictionary</p>
          <h3>系统字典</h3>
          <p>把状态、筛选和指标文案集中维护，业务页面只消费字典结果。</p>
        </div>
        <div class="page-workbench page-workbench--tab">
          <div v-if="pageTab === 'manage'" class="page-primary">
            <ModuleBoard title="字典维护" subtitle="业务编码固定，展示名、说明和排序可集中调整">
              <div class="filter-row">
                <button
                  v-for="option in dictionaryTypeOptions"
                  :key="option.value"
                  class="chip-button"
                  :class="{ 'is-active': selectedDictionaryType === option.value }"
                  @click="selectedDictionaryType = option.value"
                >
                  {{ option.label }}
                </button>
              </div>
              <div class="filter-summary">
                <span class="filter-summary__label">维护范围</span>
                <strong>{{ resolveFilterLabel(dictionaryTypeOptions, selectedDictionaryType) }}</strong>
                <span>{{ dictionaryGroups.length }} 类字典</span>
              </div>

              <div class="dictionary-stack">
                <article v-for="group in dictionaryGroups" :key="group.type" class="dictionary-panel">
                  <div class="dictionary-head">
                    <div>
                      <strong>{{ group.label }}</strong>
                      <p>{{ group.type }} · {{ group.items.length }} 项</p>
                    </div>
                    <span class="status-pill" :class="can('DICTIONARY_MANAGE') ? 'is-processing' : 'is-normal'">
                      {{ can('DICTIONARY_MANAGE') ? '可维护' : '只读' }}
                    </span>
                  </div>
                  <div class="table-shell">
                    <table class="data-table dictionary-table">
                      <thead>
                        <tr>
                          <th>业务编码</th>
                          <th>显示名</th>
                          <th>说明</th>
                          <th>排序</th>
                          <th>操作</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-for="item in group.items" :key="item.draftKey">
                          <td>{{ item.code }}</td>
                          <td>
                            <input
                              class="table-input"
                              :value="dictionaryDraftFor(group.type, item).label"
                              :disabled="!can('DICTIONARY_MANAGE')"
                              @input="updateDictionaryDraft(group.type, item, 'label', $event.target.value)"
                            />
                          </td>
                          <td>
                            <input
                              class="table-input table-input--wide"
                              :value="dictionaryDraftFor(group.type, item).description"
                              :disabled="!can('DICTIONARY_MANAGE')"
                              @input="updateDictionaryDraft(group.type, item, 'description', $event.target.value)"
                            />
                          </td>
                          <td>
                            <input
                              class="table-input table-input--narrow"
                              :value="dictionaryDraftFor(group.type, item).sortOrder"
                              :disabled="!can('DICTIONARY_MANAGE')"
                              type="number"
                              min="0"
                              @input="updateDictionaryDraft(group.type, item, 'sortOrder', Number($event.target.value))"
                            />
                          </td>
                          <td>
                            <button
                              class="ghost-button"
                              type="button"
                              :disabled="!can('DICTIONARY_MANAGE') || isBusy(dictionaryActionKey(group.type, item.code))"
                              @click="saveDictionaryDraft(group.type, item)"
                            >
                              {{ isBusy(dictionaryActionKey(group.type, item.code)) ? '保存中' : '保存' }}
                            </button>
                          </td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                </article>
              </div>
            </ModuleBoard>
          </div>

          <aside v-else class="page-rail">
            <ModuleBoard title="维护约束" subtitle="只维护展示层，避免破坏业务状态">
              <ul class="flat-list">
                <li>业务编码用于后端校验和状态流转，不在页面开放修改。</li>
                <li>显示名会影响筛选按钮、指标选择和字典维护页展示。</li>
                <li>说明用于表单提示和运维交接，建议写清单位或处理口径。</li>
              </ul>
            </ModuleBoard>

            <ModuleBoard title="字典概览" subtitle="当前集中维护的配置规模">
              <div class="mini-stats-grid">
                <article class="mini-stat-card">
                  <span>字典类型</span>
                  <strong>{{ Object.keys(dictionaries).length }} 类</strong>
                  <p>状态、风险、指标和优先级集中配置</p>
                </article>
                <article class="mini-stat-card">
                  <span>字典项</span>
                  <strong>{{ Object.values(dictionaries).reduce((total, items) => total + items.length, 0) }} 个</strong>
                  <p>后台页面共用同一套字典结果</p>
                </article>
              </div>
            </ModuleBoard>
          </aside>
        </div>
      </section>

        <section v-if="pageTab === 'manage' && activeView === 'roadmap'" class="layout-grid dashboard-section roadmap-grid section-single" id="roadmap">
        <div class="section-lead">
          <p class="eyebrow">Roadmap</p>
          <h3>实施路线</h3>
          <p>把现阶段交付范围和后续增强摆在页面尾部，作为管理端功能扩展的落点。</p>
        </div>
        <ModuleBoard title="一期交付" subtitle="先保证数据闭环">
          <ul class="flat-list">
            <li>品种、批次、网箱台账</li>
            <li>巡检与水质上报</li>
            <li>投喂建议与告警中心</li>
            <li>首页经营看板</li>
          </ul>
        </ModuleBoard>
        </section>

        <section v-if="pageTab === 'panel' && activeView === 'roadmap'" class="layout-grid dashboard-section roadmap-grid section-single" id="roadmap-panel">
        <div class="section-lead">
          <p class="eyebrow">Roadmap</p>
          <h3>二期增强</h3>
          <p>把后续扩展拆到单独 tag，路线信息不用和当前交付混在一起看。</p>
        </div>
        <ModuleBoard title="二期增强" subtitle="接设备与经营体系">
          <ul class="flat-list">
            <li>物联网传感器接入</li>
            <li>订单履约与追溯</li>
            <li>财务收益分析</li>
            <li>AI 图像识别与行业对标</li>
          </ul>
        </ModuleBoard>
        </section>
          </div>
        </section>
      </div>
    </main>

    <ActionDialog
      :open="isWaterQualityDialogOpen"
      title="水质录入"
      description="提交后会刷新水质记录，并同步网箱溶氧与 pH 指标。"
      @close="isWaterQualityDialogOpen = false"
    >
      <form class="water-quality-form" @submit.prevent="submitWaterQuality">
        <label class="compact-field">
          <span>巡检人</span>
          <input v-model.trim="waterQualityForm.inspector" type="text" />
        </label>
        <label class="compact-field">
          <span>网箱</span>
          <select v-model="waterQualityForm.cageCode">
            <option v-for="cage in cages" :key="cage.cageCode" :value="cage.cageCode">
              {{ cage.cageCode }} · {{ cage.speciesName }}
            </option>
          </select>
        </label>
        <label class="compact-field">
          <span>水温</span>
          <input v-model.trim="waterQualityForm.waterTemperature" type="text" inputmode="decimal" />
        </label>
        <label class="compact-field">
          <span>溶解氧</span>
          <input v-model.trim="waterQualityForm.dissolvedOxygen" type="text" inputmode="decimal" />
        </label>
        <label class="compact-field">
          <span>pH</span>
          <input v-model.trim="waterQualityForm.ph" type="text" inputmode="decimal" />
        </label>
        <label class="compact-field">
          <span>盐度</span>
          <input v-model.trim="waterQualityForm.salinity" type="text" inputmode="decimal" />
        </label>
        <label class="compact-field compact-field--wide">
          <span>现场说明</span>
          <textarea v-model.trim="waterQualityForm.remark" rows="3" placeholder="可填写复检、补氧或浪涌情况" />
        </label>
        <div class="inline-actions compact-field--wide">
          <button class="ghost-button" type="submit" :disabled="isBusy(waterQualityActionKey)">
            {{ isBusy(waterQualityActionKey) ? '提交中' : '提交水质记录' }}
          </button>
          <button class="ghost-button is-muted" type="button" @click="isWaterQualityDialogOpen = false">取消</button>
        </div>
      </form>
    </ActionDialog>

    <ActionDialog
      :open="isTelemetryDialogOpen"
      title="设备遥测回传"
      description="提交后会刷新设备读数，异常指标会联动网箱状态和告警中心。"
      @close="isTelemetryDialogOpen = false"
    >
      <form class="water-quality-form" @submit.prevent="submitTelemetry">
        <label class="compact-field">
          <span>设备</span>
          <select v-model="telemetryForm.deviceCode">
            <option v-for="device in devices" :key="device.deviceCode" :value="device.deviceCode">
              {{ device.deviceCode }} · {{ device.deviceName }}
            </option>
          </select>
        </label>
        <label class="compact-field">
          <span>指标</span>
          <select v-model="telemetryForm.metricCode">
            <option v-for="option in telemetryMetricOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <label class="compact-field">
          <span>指标值</span>
          <input v-model.trim="telemetryForm.metricValue" type="text" inputmode="decimal" />
        </label>
        <label class="compact-field">
          <span>字典说明</span>
          <input :value="currentTelemetryMetricDescription" type="text" disabled />
        </label>
        <label class="compact-field compact-field--wide">
          <span>回传说明</span>
          <textarea v-model.trim="telemetryForm.remark" rows="3" placeholder="可填写自动回传、手动补录或设备巡检说明" />
        </label>
        <div class="inline-actions compact-field--wide">
          <button class="ghost-button" type="submit" :disabled="isBusy(telemetryActionKey)">
            {{ isBusy(telemetryActionKey) ? '回传中' : '提交遥测' }}
          </button>
          <button class="ghost-button is-muted" type="button" @click="isTelemetryDialogOpen = false">取消</button>
        </div>
      </form>
    </ActionDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import ActionDialog from './components/ActionDialog.vue'
import ModuleBoard from './components/ModuleBoard.vue'
import RaftLayoutBoard from './components/RaftLayoutBoard.vue'
import RaftLayoutEditor from './components/RaftLayoutEditor.vue'
import StatCard from './components/StatCard.vue'
import { useFarmDashboard } from './composables/useFarmDashboard'
import { clearSession, demoAccounts, loadSession, login, roleLabel } from './utils/session'

const session = ref(loadSession())
const loginForm = ref({
  username: session.value?.user?.username ?? 'admin',
  password: 'Admin@123'
})
const authLoading = ref(false)
const authError = ref('')

const {
  actionKey,
  alerts,
  auditLogs,
  analyticsOverview,
  batches,
  cages,
  devices,
  deviceTelemetryRecords,
  dictionaries,
  downloadAuditReport,
  downloadOperationsReport,
  downloadSalesReport,
  feedback,
  feedingPlans,
  loading,
  maintenanceOrders,
  persistRaftLayout,
  raftLayout,
  raftLayoutDirty,
  raftSummary,
  recentActions,
  reloadRaftLayout,
  resetRaftLayout,
  refreshDashboard,
  resetDashboard,
  salesOrders,
  setRaftLayout,
  submitWaterQualityRecord,
  submitDeviceTelemetry,
  speciesProfiles,
  summary,
  tasks,
  updateDictionaryItem,
  updateAlertStatus,
  updateCageState,
  updateFeedingPlanStatus,
  updateMaintenanceOrderStatus,
  updateSalesOrderStatus,
  updateTaskStatus,
  waterQualityRecords
} = useFarmDashboard({
  onUnauthorized: handleUnauthorized
})

const alertFilter = ref('all')
const taskFilter = ref('all')
const cageFilter = ref('all')
const feedingPlanFilter = ref('all')
const deviceFilter = ref('all')
const maintenanceOrderFilter = ref('all')
const salesOrderFilter = ref('all')
const pendingAction = ref(null)
const waterQualityForm = ref(createWaterQualityForm())
const telemetryForm = ref(createTelemetryForm())
const dictionaryDrafts = ref({})
const selectedDictionaryType = ref('all')
const activeView = ref('overview')
const pageTab = ref('overview')
const isWaterQualityDialogOpen = ref(false)
const isTelemetryDialogOpen = ref(false)

const alertFilters = computed(() => buildFilterOptions('alert_status', '全部告警', { 未处理: '待处置' }))
const taskFilters = computed(() => buildFilterOptions('task_status', '全部任务', {}, ['待处理', '处理中']))
const cageFilters = computed(() => buildFilterOptions('cage_status', '全部网箱', { 预警: '预警网箱', 维护: '维护中' }))
const feedingPlanFilters = computed(() => buildFilterOptions('feeding_status', '全部建议'))
const deviceFilters = computed(() => buildFilterOptions('device_status', '全部设备'))
const maintenanceOrderFilters = computed(() => buildFilterOptions('maintenance_status', '全部工单'))
const salesOrderFilters = computed(() => buildFilterOptions('sales_order_status', '全部订单'))
const telemetryMetricOptions = computed(() => dictionaryOptions('telemetry_metric'))
const dictionaryTypeOptions = computed(() => [
  { value: 'all', label: '全部字典' },
  ...Object.keys(dictionaries.value).map((type) => ({
    value: type,
    label: dictionaryTypeLabel(type)
  }))
])
const dictionaryGroups = computed(() =>
  Object.entries(dictionaries.value)
    .filter(([type]) => selectedDictionaryType.value === 'all' || selectedDictionaryType.value === type)
    .map(([type, items]) => ({
      type,
      label: dictionaryTypeLabel(type),
      items: items.map((item) => ({
        ...item,
        draftKey: dictionaryDraftKey(type, item.code)
      }))
    }))
)

const overviewChartPalette = ['#84d9ca', '#5baab9', '#ffd59d', '#b8d9ff', '#c7d3ff']

const priorityRank = computed(() => dictionaryRank('priority'))
const alertStatusRank = computed(() => dictionaryRank('alert_status'))
const taskStatusRank = computed(() => dictionaryRank('task_status'))
const cageStatusRank = computed(() => dictionaryRank('cage_status'))
const deviceStatusRank = computed(() => dictionaryRank('device_status'))
const maintenanceStatusRank = computed(() => dictionaryRank('maintenance_status'))
const salesOrderStatusRank = computed(() => dictionaryRank('sales_order_status'))
const coldChainStatusRank = computed(() => dictionaryRank('cold_chain_status'))
const deadlineRank = {
  立即处理: 0
}

const filteredAlerts = computed(() => {
  if (alertFilter.value === 'all') {
    return alerts.value
  }
  return alerts.value.filter((item) => item.status === alertFilter.value)
})
const displayedAlerts = computed(() =>
  [...filteredAlerts.value].sort(
    (left, right) =>
      compareByRank(alertStatusRank.value, left.status, right.status) ||
      compareByRank(priorityRank.value, left.priority, right.priority) ||
      left.alertCode.localeCompare(right.alertCode)
  )
)

const filteredTasks = computed(() => {
  if (taskFilter.value === 'all') {
    return tasks.value
  }
  return tasks.value.filter((item) => item.status === taskFilter.value)
})
const displayedTasks = computed(() =>
  [...filteredTasks.value].sort(
    (left, right) =>
      compareByRank(taskStatusRank.value, left.status, right.status) ||
      compareByRank(deadlineRank, left.deadline, right.deadline) ||
      left.taskCode.localeCompare(right.taskCode)
  )
)
const taskActionItems = computed(() =>
  displayedTasks.value.filter((item) => item.status !== '已完成').slice(0, 4)
)

const filteredCages = computed(() => {
  if (cageFilter.value === 'all') {
    return cages.value
  }
  return cages.value.filter((item) => item.status === cageFilter.value)
})
const displayedCages = computed(() =>
  [...filteredCages.value].sort(
    (left, right) =>
      compareByRank(cageStatusRank.value, left.status, right.status) ||
      compareNumbers(left.dissolvedOxygen, right.dissolvedOxygen) ||
      left.cageCode.localeCompare(right.cageCode)
  )
)
const cageActionItems = computed(() =>
  displayedCages.value.filter((item) => item.status === '预警' || item.status === '维护').slice(0, 4)
)

const filteredFeedingPlans = computed(() => {
  if (feedingPlanFilter.value === 'all') {
    return feedingPlans.value
  }
  return feedingPlans.value.filter((item) => item.status === feedingPlanFilter.value)
})

const filteredDevices = computed(() => {
  if (deviceFilter.value === 'all') {
    return devices.value
  }
  return devices.value.filter((item) => item.status === deviceFilter.value)
})
const displayedDevices = computed(() =>
  [...filteredDevices.value].sort(
    (left, right) =>
      compareByRank(deviceStatusRank.value, left.status, right.status) ||
      compareDateString(left.nextMaintenanceOn, right.nextMaintenanceOn) ||
      left.deviceCode.localeCompare(right.deviceCode)
  )
)

const filteredMaintenanceOrders = computed(() => {
  if (maintenanceOrderFilter.value === 'all') {
    return maintenanceOrders.value
  }
  return maintenanceOrders.value.filter((item) => item.status === maintenanceOrderFilter.value)
})
const displayedMaintenanceOrders = computed(() =>
  [...filteredMaintenanceOrders.value].sort(
    (left, right) =>
      compareByRank(maintenanceStatusRank.value, left.status, right.status) ||
      compareByRank(priorityRank.value, left.priority, right.priority) ||
      compareDateString(left.plannedOn, right.plannedOn) ||
      left.orderCode.localeCompare(right.orderCode)
  )
)

const filteredSalesOrders = computed(() => {
  if (salesOrderFilter.value === 'all') {
    return salesOrders.value
  }
  return salesOrders.value.filter((item) => item.status === salesOrderFilter.value)
})
const displayedSalesOrders = computed(() =>
  [...filteredSalesOrders.value].sort(
    (left, right) =>
      compareByRank(salesOrderStatusRank.value, left.status, right.status) ||
      compareByRank(coldChainStatusRank.value, left.coldChainStatus, right.coldChainStatus) ||
      compareDateString(left.shippedOn, right.shippedOn) ||
      left.orderCode.localeCompare(right.orderCode)
  )
)
const alertActionItems = computed(() =>
  displayedAlerts.value.filter((item) => item.status !== '已处理').slice(0, 4)
)
const failedRecentActions = computed(() => recentActions.value.filter((item) => item.result !== 'success').slice(0, 4))

const speciesCoverage = computed(() =>
  speciesProfiles.value.map((species) => {
    const batchCount = batches.value.filter((batch) => batch.speciesName === species.name).length
    const cageCount = cages.value.filter((cage) => cage.speciesName === species.name).length
    return {
      ...species,
      batchCount,
      cageCount
    }
  })
)

const recentWaterQualityRecords = computed(() => waterQualityRecords.value.slice(0, 5))
const recentDeviceTelemetryRecords = computed(() => deviceTelemetryRecords.value.slice(0, 6))
const telemetryWarningRecords = computed(() =>
  recentDeviceTelemetryRecords.value.filter((item) => item.riskLevel === '预警').slice(0, 3)
)
const waterQualityWarningRecords = computed(() =>
  recentWaterQualityRecords.value.filter((item) => item.riskLevel === '预警').slice(0, 3)
)
const salesActionOrders = computed(() =>
  displayedSalesOrders.value.filter((item) => item.status !== '已签收').slice(0, 4)
)
const onlineDeviceCount = computed(() => devices.value.filter((item) => item.status === '在线').length)
const currentAlertFilterLabel = computed(() => resolveFilterLabel(alertFilters.value, alertFilter.value))
const currentTaskFilterLabel = computed(() => resolveFilterLabel(taskFilters.value, taskFilter.value))
const currentCageFilterLabel = computed(() => resolveFilterLabel(cageFilters.value, cageFilter.value))
const currentDeviceFilterLabel = computed(() => resolveFilterLabel(deviceFilters.value, deviceFilter.value))
const currentMaintenanceFilterLabel = computed(() => resolveFilterLabel(maintenanceOrderFilters.value, maintenanceOrderFilter.value))
const currentSalesOrderFilterLabel = computed(() => resolveFilterLabel(salesOrderFilters.value, salesOrderFilter.value))
const currentOverviewTags = computed(() => {
  if (activeView.value === 'cages') {
    return ['鱼排布局', '网箱长宽', '拖拽调整', '标号维护']
  }

  switch (activeView.value) {
    case 'species':
      return ['品种档案', '适养区间', '病害提示', '覆盖分布']
    case 'farming':
      return ['批次台账', '投喂建议', '执行节奏', '生产联动']
    case 'cages':
      return ['网箱状态', '环境指标', '作业状态', '设施处置']
    case 'alerts':
      return ['异常分级', '闭环状态', '处置推进', '联动排查']
    case 'devices':
      return ['设备资产', '遥测读数', '保养工单', '在线状态']
    case 'water-quality':
      return ['巡检录入', '异常回看', '环境记录', '复检联动']
    case 'sales':
      return ['订单履约', '冷链追溯', '经营分析', '签收跟进']
    case 'tasks':
      return ['任务池', '状态推进', '截止提醒', '移动协同']
    case 'audit':
      return ['关键写操作', '失败回执', '导出复盘', '权限排查']
    case 'dictionaries':
      return ['集中配置', '展示文案', '排序维护', '只改说明']
    case 'roadmap':
      return ['一期交付', '二期增强', '能力规划', '扩展方向']
    default:
      return []
  }
})
const currentOverviewSeries = computed(() => {
  if (activeView.value === 'cages') {
    return buildChartItems([
      ['鱼排单元', raftSummary.value.raftCount, `${raftSummary.value.raftCount}`],
      ['已布局网箱', raftSummary.value.cageCount, `${raftSummary.value.cageCount}`],
      ['待补位网箱', raftSummary.value.unplacedCount, `${raftSummary.value.unplacedCount}`]
    ])
  }

  switch (activeView.value) {
    case 'species':
      return buildChartItems([
        ['品种档案', speciesProfiles.value.length, `${speciesProfiles.value.length}`],
        ['覆盖批次', batches.value.length, `${batches.value.length}`],
        ['覆盖网箱', cages.value.length, `${cages.value.length}`]
      ])
    case 'farming':
      return buildChartItems([
        ['养殖批次', batches.value.length, `${batches.value.length}`],
        ['待执行投喂', feedingPlans.value.filter((item) => item.status === '待执行').length],
        ['执行中投喂', feedingPlans.value.filter((item) => item.status === '执行中').length]
      ])
    case 'cages':
      return buildChartItems([
        ['活跃网箱', summary.value.activeCages, `${summary.value.activeCages}`],
        ['预警网箱', cages.value.filter((item) => item.status === '预警').length],
        ['维护中', cages.value.filter((item) => item.status === '维护').length]
      ])
    case 'alerts':
      return buildChartItems([
        ['待处理', alerts.value.filter((item) => item.status === '未处理').length],
        ['处理中', alerts.value.filter((item) => item.status === '处理中').length],
        ['已处理', alerts.value.filter((item) => item.status === '已处理').length]
      ])
    case 'devices':
      return buildChartItems([
        ['设备总数', devices.value.length],
        ['在线设备', onlineDeviceCount.value],
        ['待处理工单', maintenanceOrders.value.filter((item) => item.status === '待处理').length]
      ])
    case 'water-quality':
      return buildChartItems([
        ['记录总数', waterQualityRecords.value.length],
        ['预警记录', waterQualityRecords.value.filter((item) => item.riskLevel === '预警').length],
        ['最近记录', recentWaterQualityRecords.value.length]
      ])
    case 'sales':
      return buildChartItems([
        ['订单总数', salesOrders.value.length],
        ['待发货', salesOrders.value.filter((item) => item.status === '待发货').length],
        ['运输中', salesOrders.value.filter((item) => item.status === '运输中').length]
      ])
    case 'tasks':
      return buildChartItems([
        ['任务总数', tasks.value.length],
        ['待处理', tasks.value.filter((item) => item.status === '待处理').length],
        ['处理中', tasks.value.filter((item) => item.status === '处理中').length]
      ])
    case 'audit':
      return buildChartItems([
        ['审计日志', auditLogs.value.length],
        ['失败回执', failedRecentActions.value.length],
        ['本地回执', recentActions.value.length]
      ])
    case 'dictionaries':
      return buildChartItems([
        ['字典类型', Object.keys(dictionaries.value).length],
        ['字典项', Object.values(dictionaries.value).reduce((total, items) => total + items.length, 0)],
        ['可维护', can('DICTIONARY_MANAGE') ? 1 : 0, can('DICTIONARY_MANAGE') ? '是' : '否']
      ])
    case 'roadmap':
      return buildChartItems([
        ['一期范围', 4],
        ['二期增强', 4],
        ['当前阶段', 2, '二期']
      ])
    default:
      return []
  }
})
const currentOverviewSegments = computed(() => {
  switch (activeView.value) {
    case 'species':
      return buildChartItems([
        ['已覆盖品种', speciesCoverage.value.filter((item) => item.batchCount > 0).length],
        ['待排产品种', speciesCoverage.value.filter((item) => item.batchCount === 0).length]
      ])
    case 'farming':
      return buildChartItems([
        ['待执行', feedingPlans.value.filter((item) => item.status === '待执行').length],
        ['执行中', feedingPlans.value.filter((item) => item.status === '执行中').length],
        ['已执行', feedingPlans.value.filter((item) => item.status === '已执行').length]
      ])
    case 'cages':
      return buildChartItems([
        ['正常', cages.value.filter((item) => item.status === '正常').length],
        ['预警', cages.value.filter((item) => item.status === '预警').length],
        ['维护', cages.value.filter((item) => item.status === '维护').length]
      ])
    case 'alerts':
      return buildChartItems([
        ['未处理', alerts.value.filter((item) => item.status === '未处理').length],
        ['处理中', alerts.value.filter((item) => item.status === '处理中').length],
        ['已处理', alerts.value.filter((item) => item.status === '已处理').length]
      ])
    case 'devices':
      return buildChartItems([
        ['在线', devices.value.filter((item) => item.status === '在线').length],
        ['离线', devices.value.filter((item) => item.status === '离线').length],
        ['检修中', devices.value.filter((item) => item.status === '检修中').length]
      ])
    case 'water-quality':
      return buildChartItems([
        ['正常', waterQualityRecords.value.filter((item) => item.riskLevel !== '预警').length],
        ['预警', waterQualityRecords.value.filter((item) => item.riskLevel === '预警').length]
      ])
    case 'sales':
      return buildChartItems([
        ['待发货', salesOrders.value.filter((item) => item.status === '待发货').length],
        ['运输中', salesOrders.value.filter((item) => item.status === '运输中').length],
        ['已签收', salesOrders.value.filter((item) => item.status === '已签收').length]
      ])
    case 'tasks':
      return buildChartItems([
        ['待处理', tasks.value.filter((item) => item.status === '待处理').length],
        ['处理中', tasks.value.filter((item) => item.status === '处理中').length],
        ['已完成', tasks.value.filter((item) => item.status === '已完成').length]
      ])
    case 'audit':
      return buildChartItems([
        ['成功回执', recentActions.value.filter((item) => item.result === 'success').length],
        ['失败回执', failedRecentActions.value.length]
      ])
    case 'dictionaries':
      return buildChartItems(
        Object.entries(dictionaries.value)
          .slice(0, 4)
          .map(([type, items]) => [dictionaryTypeLabel(type), items.length])
      )
    case 'roadmap':
      return buildChartItems([
        ['一期', 4],
        ['二期', 4]
      ])
    default:
      return []
  }
})
const normalizedOverviewSeries = computed(() => normalizeChartItems(currentOverviewSeries.value, 18))
const normalizedOverviewSegments = computed(() => normalizeChartSegments(currentOverviewSegments.value))
const currentOverviewSegmentsTotal = computed(() =>
  currentOverviewSegments.value.reduce((total, item) => total + item.value, 0)
)
const currentQuickActions = computed(() => {
  if (activeView.value === 'cages') {
    return [
      { key: 'goto-cage-layout', label: '进入鱼排维护' },
      { key: 'cage-warning', label: '仅看预警网箱' },
      { key: 'cage-maintenance', label: '仅看维护中' },
      { key: 'cage-all', label: '恢复全部网箱', tone: 'muted' }
    ]
  }

  switch (activeView.value) {
    case 'species':
      return [
        { key: 'goto-farming', label: '切到养殖执行' },
        { key: 'goto-roadmap', label: '查看实施路线', tone: 'muted' }
      ]
    case 'farming':
      return [
        { key: 'feeding-pending', label: '仅看待执行投喂' },
        { key: 'feeding-all', label: '恢复全部建议', tone: 'muted' }
      ]
    case 'cages':
      return [
        { key: 'cage-warning', label: '仅看预警网箱' },
        { key: 'cage-maintenance', label: '仅看维护中' },
        { key: 'cage-all', label: '恢复全部网箱', tone: 'muted' }
      ]
    case 'alerts':
      return [
        { key: 'alert-pending', label: '仅看待处置告警' },
        { key: 'alert-processing', label: '仅看处理中' },
        { key: 'alert-all', label: '恢复全部告警', tone: 'muted' }
      ]
    case 'devices':
      return [
        { key: 'device-offline', label: '仅看离线设备' },
        { key: 'maintenance-pending', label: '仅看待处理工单' },
        { key: 'device-all', label: '恢复设备筛选', tone: 'muted' }
      ]
    case 'water-quality':
      return [
        { key: 'water-reset', label: '重置录入表单' },
        { key: 'goto-cages', label: '切到网箱设施', tone: 'muted' }
      ]
    case 'sales':
      return [
        { key: 'sales-pending', label: '仅看待发货订单' },
        { key: 'sales-export', label: '导出经营报表', busyKey: 'report-sales' },
        { key: 'sales-all', label: '恢复全部订单', tone: 'muted' }
      ]
    case 'tasks':
      return [
        { key: 'task-pending', label: '仅看待处理任务' },
        { key: 'task-processing', label: '仅看处理中任务' },
        { key: 'task-all', label: '恢复全部任务', tone: 'muted' }
      ]
    case 'audit':
      return [
        { key: 'audit-export', label: '导出审计报表', busyKey: 'report-audit' },
        { key: 'goto-overview', label: '返回经营总览', tone: 'muted' }
      ]
    case 'dictionaries':
      return [
        { key: 'dictionary-all', label: '查看全部字典' },
        { key: 'dictionary-metrics', label: '仅看遥测指标', tone: 'muted' }
      ]
    case 'roadmap':
      return [
        { key: 'goto-overview', label: '返回经营总览' },
        { key: 'goto-devices', label: '切到设备与保养', tone: 'muted' }
      ]
    default:
      return []
  }
})
const waterQualityActionKey = computed(() => {
  const cageCode = waterQualityForm.value.cageCode?.trim().toUpperCase() || 'draft'
  return `water-quality-${cageCode}-${new Date().toISOString().slice(0, 10)}`
})
const telemetryActionKey = computed(() => {
  const deviceCode = telemetryForm.value.deviceCode?.trim().toUpperCase() || 'draft'
  return `device-telemetry-${deviceCode}-${telemetryForm.value.metricCode}`
})
const currentTelemetryMetricDescription = computed(
  () => telemetryMetricOptions.value.find((item) => item.value === telemetryForm.value.metricCode)?.description ?? '--'
)
const navigationLinks = computed(() => [
  {
    key: 'overview',
    label: '经营总览',
    note: '总览与运行席位',
    eyebrow: 'Overview',
    title: '经营总览',
    description: '集中查看基地总体状态、联动信号和最近操作，作为后台管理的默认首页。',
    visible: can('DASHBOARD_VIEW')
  },
  {
    key: 'species',
    label: '品种档案',
    note: '品种与覆盖',
    eyebrow: 'Species',
    title: '品种与覆盖',
    description: '查看品种基础档案、适养区间和当前批次覆盖情况，支撑排产与风险判断。',
    visible: can('SPECIES_VIEW')
  },
  {
    key: 'farming',
    label: '养殖批次',
    note: '批次与投喂',
    eyebrow: 'Farming',
    title: '养殖执行',
    description: '把养殖批次台账和投喂建议放进同一个执行页，方便按批次推进日常生产动作。',
    visible: can('BATCH_VIEW') || can('FEEDING_VIEW')
  },
  {
    key: 'cages',
    label: '网箱设施',
    note: '网箱状态切换',
    eyebrow: 'Operations',
    title: '网箱设施',
    description: '聚焦网箱状态、环境指标和作业状态，适合巡检或设施调度时连续处理。',
    visible: can('CAGE_VIEW')
  },
  {
    key: 'devices',
    label: '设备资产',
    note: '资产遥测工单',
    eyebrow: 'Devices',
    title: '设备与保养',
    description: '统一查看设备资产、遥测数据和保养工单，减少设备管理过程中的上下切换。',
    visible: can('DEVICE_VIEW') || can('MAINTENANCE_VIEW')
  },
  {
    key: 'sales',
    label: '销售追溯',
    note: '订单与经营分析',
    eyebrow: 'Sales',
    title: '销售与经营',
    description: '将订单履约、冷链追溯和经营指标集中展示，方便从订单直接切到经营结果。',
    visible: can('SALES_VIEW') || can('ANALYTICS_VIEW')
  },
  {
    key: 'alerts',
    label: '告警中心',
    note: '异常处置闭环',
    eyebrow: 'Alerts',
    title: '告警中心',
    description: '按优先级处理告警、推进闭环状态，并在当前页连续完成异常处置。',
    visible: can('ALERT_VIEW')
  },
  {
    key: 'water-quality',
    label: '水质记录',
    note: '环境录入与回看',
    eyebrow: 'Environment',
    title: '水质记录',
    description: '录入现场水质并立即回看最近记录，确保采集和复核落在同一工作页内。',
    visible: can('WATER_QUALITY_VIEW')
  },
  {
    key: 'tasks',
    label: '任务流转',
    note: '单列任务主板',
    eyebrow: 'Tasks',
    title: '任务协同',
    description: '移动端任务与管理端状态在同一页联动，适合连续清理待办和推进处理进度。',
    visible: can('TASK_VIEW')
  },
  {
    key: 'audit',
    label: '操作审计',
    note: '关键写操作记录',
    eyebrow: 'Audit',
    title: '操作审计',
    description: '统一查看关键写操作、账号和接口结果，作为后台管理复盘与追责入口。',
    visible: can('AUDIT_VIEW')
  },
  {
    key: 'dictionaries',
    label: '系统字典',
    note: '状态文案集中维护',
    eyebrow: 'Dictionary',
    title: '系统字典',
    description: '集中维护后台筛选、状态和指标文案，减少业务页面里的重复配置。',
    visible: can('DICTIONARY_VIEW')
  },
  {
    key: 'roadmap',
    label: '实施路线',
    note: '当前与后续范围',
    eyebrow: 'Roadmap',
    title: '实施路线',
    description: '沉淀当前交付范围与后续增强方向，作为后台管理页面扩展的规划落点。',
    visible: true
  }
].filter((item) => item.visible))
const currentView = computed(
  () =>
    navigationLinks.value.find((item) => item.key === activeView.value) ?? {
      key: 'overview',
      label: '经营总览',
      eyebrow: 'Overview',
      title: '经营总览',
      description: '集中查看基地总体状态、联动信号和最近操作，作为后台管理的默认首页。'
    }
)
const currentHighlights = computed(() => {
  switch (activeView.value) {
    case 'species':
      return [
        { label: '品种档案', value: `${speciesProfiles.value.length} 个`, note: '当前已维护的养殖品种' },
        { label: '覆盖批次', value: `${batches.value.length} 个`, note: '已关联到品种的在养批次' },
        { label: '覆盖网箱', value: `${cages.value.length} 个`, note: '当前品种分布到的网箱数量' }
      ]
    case 'farming':
      return [
        { label: '养殖批次', value: `${batches.value.length} 个`, note: '批次台账中的当前记录数' },
        {
          label: '待执行投喂',
          value: `${feedingPlans.value.filter((item) => item.status === '待执行').length} 条`,
          note: '建议优先处理的投喂任务'
        },
        {
          label: '执行中投喂',
          value: `${feedingPlans.value.filter((item) => item.status === '执行中').length} 条`,
          note: '正在推进中的投喂计划'
        }
      ]
    case 'cages':
      return [
        { label: '活跃网箱', value: `${summary.value.activeCages} 个`, note: '未处于维护状态的在役网箱' },
        {
          label: '预警网箱',
          value: `${cages.value.filter((item) => item.status === '预警').length} 个`,
          note: '需要优先复检的网箱'
        },
        {
          label: '维护中',
          value: `${cages.value.filter((item) => item.status === '维护').length} 个`,
          note: '当前处于设备保养或停运中的网箱'
        }
      ]
    case 'alerts':
      return [
        { label: '待处理告警', value: `${summary.value.pendingAlerts} 条`, note: '首页汇总中的当前待处理告警' },
        {
          label: '处理中',
          value: `${alerts.value.filter((item) => item.status === '处理中').length} 条`,
          note: '已经进入处置流程的告警'
        },
        {
          label: '已处理',
          value: `${alerts.value.filter((item) => item.status === '已处理').length} 条`,
          note: '已完成闭环的告警数量'
        }
      ]
    case 'devices':
      return [
        { label: '设备总数', value: `${devices.value.length} 台`, note: '已纳入资产台账的设备数量' },
        { label: '在线设备', value: `${onlineDeviceCount.value} 台`, note: '当前仍在线的设备' },
        {
          label: '待处理工单',
          value: `${maintenanceOrders.value.filter((item) => item.status === '待处理').length} 条`,
          note: '等待安排检修或保养的工单'
        }
      ]
    case 'water-quality':
      return [
        { label: '最近记录', value: `${waterQualityRecords.value.length} 条`, note: '当前可查看的水质记录总数' },
        {
          label: '预警记录',
          value: `${waterQualityRecords.value.filter((item) => item.riskLevel === '预警').length} 条`,
          note: '需要复检或补充说明的环境记录'
        },
        { label: '今日草稿', value: waterQualityForm.value.cageCode || '--', note: '当前录入表单中的目标网箱' }
      ]
    case 'sales':
      return [
        { label: '销售订单', value: `${salesOrders.value.length} 条`, note: '当前订单台账中的记录数' },
        {
          label: '运输中订单',
          value: `${salesOrders.value.filter((item) => item.status === '运输中').length} 条`,
          note: '还在履约运输链路中的订单'
        },
        { label: '累计销售额', value: formatCurrency(analyticsOverview.value.totalSalesAmount), note: '当前经营分析汇总金额' }
      ]
    case 'tasks':
      return [
        { label: '待办任务', value: `${summary.value.dueTasks} 条`, note: '首页汇总中的未完成任务数' },
        {
          label: '处理中任务',
          value: `${tasks.value.filter((item) => item.status === '处理中').length} 条`,
          note: '已经开始处理但还未闭环的任务'
        },
        {
          label: '待处理任务',
          value: `${tasks.value.filter((item) => item.status === '待处理').length} 条`,
          note: '当前最适合继续推进的任务池'
        }
      ]
    case 'audit':
      return [
        { label: '审计日志', value: `${auditLogs.value.length} 条`, note: '当前已拉取的关键写操作记录' },
        { label: '最近回执', value: `${recentActions.value.length} 条`, note: '本地缓存的操作反馈数量' },
        {
          label: '导出状态',
          value: isBusy('report-audit') ? '导出中' : '待命',
          note: '审计报表导出操作的当前状态'
        }
      ]
    case 'dictionaries':
      return [
        { label: '字典类型', value: `${Object.keys(dictionaries.value).length} 类`, note: '当前集中维护的业务字典' },
        {
          label: '字典项',
          value: `${Object.values(dictionaries.value).reduce((total, items) => total + items.length, 0)} 个`,
          note: '筛选、状态和指标的展示项'
        },
        {
          label: '维护权限',
          value: can('DICTIONARY_MANAGE') ? '可维护' : '只读',
          note: '当前账号对系统字典的操作范围'
        }
      ]
    case 'roadmap':
      return [
        { label: '一期范围', value: '4 项', note: '当前已明确的一期交付能力' },
        { label: '二期增强', value: '4 项', note: '下一步扩展的重点方向' },
        { label: '当前阶段', value: '二期扩展', note: '管理端正在往设备和经营体系延展' }
      ]
    default:
      return [
        { label: '待处理告警', value: `${summary.value.pendingAlerts} 条`, note: '需要优先推进的异常' },
        { label: '待办任务', value: `${summary.value.dueTasks} 条`, note: '还未完成的任务数量' },
        { label: '在线设备', value: `${onlineDeviceCount.value} 台`, note: '当前在线的设备资产' }
      ]
  }
})
watch(
  navigationLinks,
  (links) => {
    if (!links.length) {
      activeView.value = 'overview'
      pageTab.value = 'overview'
      return
    }

    if (!links.some((item) => item.key === activeView.value)) {
      activeView.value = links[0].key
      pageTab.value = 'overview'
    }
  },
  { immediate: true }
)

onMounted(async () => {
  if (session.value) {
    activeView.value = 'overview'
    pageTab.value = 'overview'
    await refreshDashboard()
  }
})

function can(permission) {
  return session.value?.user?.permissions?.includes(permission) ?? false
}

function selectView(viewKey) {
  activeView.value = viewKey
  pageTab.value = 'overview'
}

async function runQuickAction(actionKey) {
  switch (actionKey) {
    case 'goto-farming':
      selectView('farming')
      return
    case 'goto-roadmap':
      selectView('roadmap')
      return
    case 'goto-cages':
      selectView('cages')
      return
    case 'goto-cage-layout':
      selectView('cages')
      pageTab.value = 'manage'
      return
    case 'goto-devices':
      selectView('devices')
      return
    case 'goto-overview':
      selectView('overview')
      return
    case 'feeding-pending':
      feedingPlanFilter.value = '待执行'
      return
    case 'feeding-all':
      feedingPlanFilter.value = 'all'
      return
    case 'cage-warning':
      cageFilter.value = '预警'
      return
    case 'cage-maintenance':
      cageFilter.value = '维护'
      return
    case 'cage-all':
      cageFilter.value = 'all'
      return
    case 'alert-pending':
      alertFilter.value = '未处理'
      return
    case 'alert-processing':
      alertFilter.value = '处理中'
      return
    case 'alert-all':
      alertFilter.value = 'all'
      return
    case 'device-offline':
      deviceFilter.value = '离线'
      return
    case 'maintenance-pending':
      maintenanceOrderFilter.value = '待处理'
      return
    case 'device-all':
      deviceFilter.value = 'all'
      maintenanceOrderFilter.value = 'all'
      return
    case 'water-reset':
      resetWaterQualityForm()
      return
    case 'sales-pending':
      salesOrderFilter.value = '待发货'
      return
    case 'sales-all':
      salesOrderFilter.value = 'all'
      return
    case 'sales-export':
      await downloadSalesReport()
      return
    case 'task-pending':
      taskFilter.value = '待处理'
      return
    case 'task-processing':
      taskFilter.value = '处理中'
      return
    case 'task-all':
      taskFilter.value = 'all'
      return
    case 'audit-export':
      await downloadAuditReport()
      return
    case 'dictionary-all':
      selectedDictionaryType.value = 'all'
      return
    case 'dictionary-metrics':
      selectedDictionaryType.value = 'telemetry_metric'
      return
    default:
      return
  }
}

function dictionaryOptions(type) {
  return (dictionaries.value[type] ?? []).map((item) => ({
    value: item.code,
    label: item.label,
    description: item.description
  }))
}

function dictionaryRank(type) {
  return Object.fromEntries(
    (dictionaries.value[type] ?? []).map((item, index) => [item.code, Number(item.sortOrder ?? index)])
  )
}

function dictionaryTypeLabel(type) {
  return {
    priority: '优先级',
    alert_status: '告警状态',
    task_status: '任务状态',
    maintenance_status: '工单状态',
    cage_status: '网箱状态',
    feeding_status: '投喂状态',
    device_status: '设备状态',
    sales_order_status: '销售订单状态',
    cold_chain_status: '冷链状态',
    risk_level: '风险等级',
    telemetry_metric: '遥测指标'
  }[type] ?? type
}

function dictionaryDraftKey(type, code) {
  return `${type}:${code}`
}

function dictionaryActionKey(type, code) {
  return `dictionary-${type}-${code}`
}

function dictionaryDraftFor(type, item) {
  const key = dictionaryDraftKey(type, item.code)
  if (!dictionaryDrafts.value[key]) {
    dictionaryDrafts.value[key] = {
      label: item.label,
      description: item.description ?? '',
      sortOrder: item.sortOrder ?? 0
    }
  }
  return dictionaryDrafts.value[key]
}

function updateDictionaryDraft(type, item, field, value) {
  const draft = dictionaryDraftFor(type, item)
  dictionaryDrafts.value[dictionaryDraftKey(type, item.code)] = {
    ...draft,
    [field]: value
  }
}

async function saveDictionaryDraft(type, item) {
  const draft = dictionaryDraftFor(type, item)
  const success = await updateDictionaryItem(type, item.code, {
    label: String(draft.label ?? '').trim(),
    description: String(draft.description ?? '').trim(),
    sortOrder: Number(draft.sortOrder ?? 0)
  })
  if (success) {
    dictionaryDrafts.value[dictionaryDraftKey(type, item.code)] = {
      label: String(draft.label ?? '').trim(),
      description: String(draft.description ?? '').trim(),
      sortOrder: Number(draft.sortOrder ?? 0)
    }
  }
}

function buildFilterOptions(type, allLabel, labelOverrides = {}, visibleValues = null) {
  const allowedValues = visibleValues ? new Set(visibleValues) : null
  const options = dictionaryOptions(type)
    .filter((item) => !allowedValues || allowedValues.has(item.value))
    .map((item) => ({
      ...item,
      label: labelOverrides[item.value] ?? item.label
    }))
  return [{ value: 'all', label: allLabel }, ...options]
}

function resolveFilterLabel(options, value) {
  return options.find((item) => item.value === value)?.label ?? '全部'
}

function buildChartItems(entries) {
  return entries.map(([label, rawValue, display, color], index) => ({
    label,
    value: Number(rawValue ?? 0),
    display: display ?? `${rawValue ?? 0}`,
    color: color ?? overviewChartPalette[index % overviewChartPalette.length]
  }))
}

function normalizeChartItems(items, minPercent = 12) {
  if (!items.length) {
    return []
  }

  const maxValue = Math.max(...items.map((item) => item.value), 1)
  return items.map((item) => ({
    ...item,
    percent: item.value > 0 ? Math.max(minPercent, Math.round((item.value / maxValue) * 100)) : 0
  }))
}

function normalizeChartSegments(items) {
  const visibleItems = items.filter((item) => item.value > 0)
  if (!visibleItems.length) {
    return []
  }

  const total = visibleItems.reduce((sum, item) => sum + item.value, 0)
  return visibleItems.map((item) => ({
    ...item,
    percent: Math.max(8, Number(((item.value / total) * 100).toFixed(2)))
  }))
}

function compareByRank(rankMap, left, right) {
  return (rankMap[left] ?? 99) - (rankMap[right] ?? 99)
}

function compareNumbers(left, right) {
  return Number(left ?? Number.POSITIVE_INFINITY) - Number(right ?? Number.POSITIVE_INFINITY)
}

function compareDateString(left, right) {
  return String(left ?? '').localeCompare(String(right ?? ''))
}

function isBusy(key) {
  return actionKey.value === key
}

function fillDemoAccount(account) {
  loginForm.value = {
    username: account.username,
    password: account.password
  }
  authError.value = ''
}

async function submitLogin() {
  if (!loginForm.value.username || !loginForm.value.password || authLoading.value) {
    return
  }

  authLoading.value = true
  authError.value = ''

  try {
    session.value = await login(loginForm.value.username, loginForm.value.password)
    activeView.value = 'overview'
    pageTab.value = 'overview'
    waterQualityForm.value = createWaterQualityForm()
    telemetryForm.value = createTelemetryForm()
    await refreshDashboard()
  } catch (error) {
    authError.value = error instanceof Error ? error.message : '登录失败'
  } finally {
    authLoading.value = false
  }
}

function logout() {
  clearSession()
  pendingAction.value = null
  activeView.value = 'overview'
  pageTab.value = 'overview'
  session.value = null
  authError.value = ''
  waterQualityForm.value = createWaterQualityForm()
  telemetryForm.value = createTelemetryForm()
  resetDashboard()
}

function handleUnauthorized() {
  logout()
  authError.value = '登录已失效，请重新登录。'
}

function formatExpiry(value) {
  if (!value) {
    return '--'
  }
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

function queueAlertAction(alertCode, status) {
  pendingAction.value = {
    label: `确认将告警 ${alertCode} 更新为${status}`,
    execute: () => updateAlertStatus(alertCode, status)
  }
}

function queueTaskAction(taskCode, status) {
  pendingAction.value = {
    label: `确认将任务 ${taskCode} 更新为${status}`,
    execute: () => updateTaskStatus(taskCode, status)
  }
}

function queueCageAction(cage, status, operationState) {
  pendingAction.value = {
    label: `确认将网箱 ${cage.cageCode} 切换为${status}，作业状态更新为${operationState}`,
    execute: () => updateCageState(cage.cageCode, status, operationState)
  }
}

function queueFeedingPlanAction(planCode, status) {
  pendingAction.value = {
    label: `确认将投喂计划 ${planCode} 更新为${status}`,
    execute: () => updateFeedingPlanStatus(planCode, status)
  }
}

function queueMaintenanceOrderAction(orderCode, status) {
  pendingAction.value = {
    label: `确认将保养工单 ${orderCode} 更新为${status}`,
    execute: () => updateMaintenanceOrderStatus(orderCode, status)
  }
}

function queueSalesOrderAction(orderCode, status) {
  pendingAction.value = {
    label: `确认将销售订单 ${orderCode} 更新为${status}`,
    execute: () => updateSalesOrderStatus(orderCode, status)
  }
}

async function submitWaterQuality() {
  const success = await submitWaterQualityRecord({
    inspector: waterQualityForm.value.inspector.trim(),
    cageCode: waterQualityForm.value.cageCode.trim().toUpperCase(),
    waterTemperature: waterQualityForm.value.waterTemperature.trim(),
    dissolvedOxygen: waterQualityForm.value.dissolvedOxygen.trim(),
    ph: waterQualityForm.value.ph.trim(),
    salinity: waterQualityForm.value.salinity.trim(),
    remark: waterQualityForm.value.remark.trim(),
    recordedOn: new Date().toISOString().slice(0, 10)
  })

  if (success) {
    resetWaterQualityForm()
    isWaterQualityDialogOpen.value = false
  }
}

async function submitTelemetry() {
  const success = await submitDeviceTelemetry({
    deviceCode: telemetryForm.value.deviceCode.trim().toUpperCase(),
    metricCode: telemetryForm.value.metricCode,
    metricValue: telemetryForm.value.metricValue.trim(),
    remark: telemetryForm.value.remark.trim(),
    recordedAt: new Date().toISOString().slice(0, 16)
  })

  if (success) {
    resetTelemetryForm()
    isTelemetryDialogOpen.value = false
  }
}

function openWaterQualityDialog() {
  if (!waterQualityForm.value.cageCode && cages.value.length) {
    waterQualityForm.value.cageCode = cages.value[0].cageCode
  }
  isWaterQualityDialogOpen.value = true
}

function openTelemetryDialog() {
  if (!telemetryForm.value.deviceCode && devices.value.length) {
    telemetryForm.value.deviceCode = devices.value[0].deviceCode
  }
  if (!telemetryForm.value.metricCode && telemetryMetricOptions.value.length) {
    telemetryForm.value.metricCode = telemetryMetricOptions.value[0].value
  }
  isTelemetryDialogOpen.value = true
}

function resetWaterQualityForm() {
  waterQualityForm.value = createWaterQualityForm()
}

function resetTelemetryForm() {
  telemetryForm.value = createTelemetryForm()
}

async function confirmPendingAction() {
  if (!pendingAction.value) {
    return
  }
  const action = pendingAction.value
  pendingAction.value = null
  await action.execute()
}

function cancelPendingAction() {
  pendingAction.value = null
}

function statusClass(status) {
  return {
    'is-normal': status === '正常',
    'is-warning': status === '预警',
    'is-maintenance': status === '维护'
  }
}

function alertStatusClass(status) {
  return {
    'is-warning': status === '未处理',
    'is-processing': status === '处理中',
    'is-normal': status === '已处理'
  }
}

function taskStatusClass(status) {
  return {
    'is-warning': status === '待处理',
    'is-processing': status === '处理中',
    'is-normal': status === '已完成'
  }
}

function batchStatusClass(status) {
  return {
    'is-processing': status === '养殖中',
    'is-warning': status === '待出栏',
    'is-normal': status === '已出栏'
  }
}

function feedingPlanStatusClass(status) {
  return {
    'is-warning': status === '待执行',
    'is-processing': status === '执行中',
    'is-normal': status === '已执行'
  }
}

function deviceStatusClass(status) {
  return {
    'is-normal': status === '在线',
    'is-warning': status === '离线',
    'is-maintenance': status === '检修中'
  }
}

function maintenanceStatusClass(status) {
  return {
    'is-warning': status === '待处理',
    'is-processing': status === '处理中',
    'is-normal': status === '已完成'
  }
}

function salesOrderStatusClass(status) {
  return {
    'is-warning': status === '待发货',
    'is-processing': status === '运输中',
    'is-normal': status === '已签收'
  }
}

function coldChainStatusClass(status) {
  return {
    'is-warning': status === '待出库',
    'is-processing': status === '运输中',
    'is-normal': status === '已回传'
  }
}

function formatCurrency(value) {
  return new Intl.NumberFormat('zh-CN', {
    style: 'currency',
    currency: 'CNY',
    maximumFractionDigits: 0
  }).format(Number(value ?? 0))
}

function createWaterQualityForm() {
  return {
    inspector: session.value?.user?.displayName ?? '巡检员-01',
    cageCode: 'CAGE-A02',
    waterTemperature: '21.4',
    dissolvedOxygen: '4.2',
    ph: '7.4',
    salinity: '27.8',
    remark: ''
  }
}

function createTelemetryForm() {
  return {
    deviceCode: 'DEV-SENSOR-07',
    metricCode: 'DISSOLVED_OXYGEN',
    metricValue: '4.3',
    remark: ''
  }
}
</script>
