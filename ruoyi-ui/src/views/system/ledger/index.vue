<template>
  <div class="app-container ledger-page">
    <!-- 顶部账套与月份控制栏 -->
    <div class="ledger-header">
      <div class="header-left">
        <div class="page-title-wrap">
          <span class="page-title">月度经营账本</span>
          <el-tag size="mini" effect="plain" type="primary">
            {{ ledgerBook }} · {{ ledgerMonth }}
          </el-tag>
        </div>
        <div class="header-controls">
          <span class="control-label">账套</span>
          <el-select
            v-model="ledgerBook"
            size="small"
            filterable
            allow-create
            default-first-option
            placeholder="选择或输入账套"
            style="width: 120px"
            @change="reloadAll"
          >
            <el-option
              v-for="book in bookOptions"
              :key="book"
              :label="book"
              :value="book"
            />
          </el-select>

          <span class="control-label">月份</span>
          <el-button-group>
            <el-button
              size="small"
              icon="el-icon-arrow-left"
              title="上一个月"
              @click="shiftMonth(-1)"
            />
            <el-date-picker
              v-model="ledgerMonth"
              type="month"
              value-format="yyyy-MM"
              :clearable="false"
              size="small"
              style="width: 130px"
              @change="reloadAll"
            />
            <el-button
              size="small"
              icon="el-icon-arrow-right"
              title="下一个月"
              @click="shiftMonth(1)"
            />
          </el-button-group>
        </div>
      </div>

      <div class="header-actions">
        <el-button
          size="small"
          plain
          type="primary"
          icon="el-icon-setting"
          v-hasPermi="['system:ledger:edit']"
          @click="openOpeningDialog"
        >
          期初设置
        </el-button>
        <el-button
          size="small"
          plain
          type="success"
          icon="el-icon-upload2"
          v-hasPermi="['system:ledger:import']"
          @click="openImportDialog"
        >
          导入 Excel
        </el-button>
        <el-button
          size="small"
          plain
          type="warning"
          icon="el-icon-download"
          v-hasPermi="['system:ledger:export']"
          @click="handleExport"
        >
          导出双页 Excel
        </el-button>
        <el-button
          size="small"
          icon="el-icon-refresh"
          :loading="loading"
          @click="reloadAll"
        >
          刷新
        </el-button>
      </div>
    </div>

    <!-- 经营实时快照卡片（原 Excel 底部快照区前置展示） -->
    <div class="kpi-grid" v-loading="dailyLoading">
      <div class="kpi-card kpi-money">
        <div class="kpi-label">当前钱余额（现金+微信）</div>
        <div class="kpi-value">¥{{ formatNum(monthTotal.moneyBalance) }}</div>
        <div class="kpi-sub">
          <span>现金 ¥{{ formatNum(latestCashBalance) }}</span>
          <span>微信 ¥{{ formatNum(latestWechatBalance) }}</span>
        </div>
      </div>
      <div class="kpi-card kpi-ticket">
        <div class="kpi-label">当前未结票余额</div>
        <div class="kpi-value">
          {{ monthTotal.ticketBalance || 0 }} 张
        </div>
        <div class="kpi-sub">
          <span>票钱余额 ¥{{ formatNum(monthTotal.ticketAmountBalance) }}</span>
        </div>
      </div>
      <div class="kpi-card kpi-stock">
        <div class="kpi-label">当前库存余额</div>
        <div class="kpi-value">{{ formatNum(monthTotal.stockBalance) }} 斤</div>
        <div class="kpi-sub">
          <span>本月卖出 {{ formatNum(monthTotal.soldWeight) }} 斤</span>
          <span>误差 {{ formatNum(monthTotal.weightError) }} 斤</span>
        </div>
      </div>
      <div class="kpi-card kpi-snapshot">
        <div class="kpi-label">
          最新记账日快照
          <span v-if="latestSnapshot" class="snap-date">{{
            latestSnapshot.bizDate
          }}</span>
        </div>
        <div v-if="latestSnapshot" class="snap-metrics">
          <div>
            开票 <b>{{ latestSnapshot.issueTicket }}</b> / 消票
            <b>{{ latestSnapshot.clearTicket }}</b>
          </div>
          <div>
            当日收现 <b>¥{{ formatNum(latestSnapshot.dailyReceive) }}</b>
            <span class="snap-muted"
              >（业务 ¥{{ formatNum(latestSnapshot.businessReceive) }} + 额外 ¥{{
                formatNum(latestSnapshot.extraReceive)
              }}）</span
            >
          </div>
          <div>
            卖出 <b>{{ formatNum(latestSnapshot.soldWeight) }} 斤</b>
            <span v-if="prevSnapshot" class="snap-muted">
              · 前日({{ prevSnapshot.bizDate.slice(5) }}) 钱余 ¥{{
                formatNum(prevSnapshot.moneyBalance)
              }}
              / 票余 {{ prevSnapshot.ticketBalance }}张
            </span>
          </div>
        </div>
        <div v-else class="snap-empty">
          本月暂无数据，可点击右上角「导入 Excel」或下方快捷按钮开始记账
        </div>
      </div>
    </div>

    <!-- 双 Tab：账本明细（汇总） + 每日汇总 -->
    <el-tabs v-model="activeTab" type="border-card" class="ledger-tabs">
      <!-- ==================== Tab 1: 账本明细（汇总） ==================== -->
      <el-tab-pane name="detail">
        <span slot="label">
          <i class="el-icon-notebook-2"></i> 账本明细（汇总）
          <el-badge
            v-if="editingRowCount > 0"
            :value="editingRowCount"
            type="warning"
            class="tab-badge"
          />
        </span>

        <!-- 筛选栏 -->
        <el-form
          :inline="true"
          size="small"
          class="detail-filter-form"
          @submit.native.prevent
        >
          <el-form-item label="业务类型">
            <el-select
              v-model="filterParams.entryTypes"
              multiple
              collapse-tags
              clearable
              placeholder="全部类型"
              style="width: 210px"
              @change="loadDetailList"
            >
              <el-option
                v-for="item in entryTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="日期">
            <el-date-picker
              v-model="filterParams.dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="yyyy-MM-dd"
              clearable
              style="width: 240px"
              @change="loadDetailList"
            />
          </el-form-item>
          <el-form-item label="关键词">
            <el-input
              v-model="filterParams.keyword"
              placeholder="姓名 / 商家 / 备注"
              clearable
              style="width: 180px"
              @keyup.enter.native="loadDetailList"
              @clear="loadDetailList"
            />
          </el-form-item>
          <el-form-item>
            <el-checkbox
              v-model="filterParams.searchAllMonths"
              @change="loadDetailList"
            >
              关键词查全部月份
            </el-checkbox>
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              icon="el-icon-search"
              size="mini"
              @click="loadDetailList"
              >查询</el-button
            >
            <el-button icon="el-icon-refresh" size="mini" @click="resetFilter"
              >重置</el-button
            >
          </el-form-item>
        </el-form>

        <el-alert
          v-if="isCrossMonthSearching"
          :title="`当前为跨月搜索结果：已在「${ledgerBook}」全部月份中检索「${filterParams.keyword.trim()}」，共命中 ${ledgerRows.length} 条记录（清空关键词或取消勾选可回到 ${ledgerMonth}）`"
          type="info"
          show-icon
          :closable="false"
          style="margin-bottom: 10px"
        />

        <!-- 小白防呆快捷录入按钮栏 -->
        <div class="quick-bar">
          <div class="quick-bar-left" v-hasPermi="['system:ledger:add']">
            <span class="quick-label">快速记一笔：</span>
            <el-button
              size="mini"
              type="primary"
              plain
              icon="el-icon-user"
              @click="addInlineRow('SALE')"
              >+ 员工销售</el-button
            >
            <el-button
              size="mini"
              type="warning"
              plain
              icon="el-icon-tickets"
              @click="addInlineRow('TICKET_CLEAR')"
              >+ 商家消票</el-button
            >
            <el-button
              size="mini"
              type="danger"
              plain
              icon="el-icon-sell"
              @click="addInlineRow('CASH_OUT')"
              >+ 资金转出/开支</el-button
            >
            <el-button
              size="mini"
              type="success"
              plain
              icon="el-icon-box"
              @click="addInlineRow('STOCK_IN')"
              >+ 采购入库</el-button
            >
            <el-button
              size="mini"
              type="info"
              plain
              icon="el-icon-coin"
              @click="addInlineRow('EXTRA_INCOME')"
              >+ 额外收款</el-button
            >
            <el-dropdown
              trigger="click"
              style="margin-left: 8px"
              @command="addInlineRow"
            >
              <el-button size="mini" plain>
                更多类型<i class="el-icon-arrow-down el-icon--right"></i>
              </el-button>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item command="STOCK_ADJUST"
                  >盘库 / 报损（扣减库存）</el-dropdown-item
                >
                <el-dropdown-item command="TRANSFER"
                  >内部互转（如现金转微信）</el-dropdown-item
                >
              </el-dropdown-menu>
            </el-dropdown>
          </div>

          <div class="quick-bar-right">
            <template v-if="editingRowCount > 0">
              <el-button
                type="primary"
                size="mini"
                icon="el-icon-check"
                :loading="batchSaving"
                @click="handleSaveAllInline"
              >
                全部保存 ({{ editingRowCount }})
              </el-button>
              <el-button
                size="mini"
                plain
                icon="el-icon-close"
                @click="handleCancelAllInline"
              >
                取消编辑
              </el-button>
            </template>
            <span class="edit-hint-tip"
              >提示：双击任意行可直接修改，按 Enter 保存、Esc 取消</span
            >
          </div>
        </div>

        <!-- 账本明细表格（类 Excel 行内编辑 + 动态汇总行） -->
        <el-table
          ref="detailTable"
          v-loading="loading"
          :data="displayedLedgerRows"
          :row-key="getRowKey"
          :row-class-name="detailRowClassName"
          :default-sort="{ prop: 'bizDate', order: 'descending' }"
          border
          size="mini"
          max-height="560"
          show-summary
          :summary-method="getDetailSummary"
          class="excel-table"
          @row-dblclick="handleDetailRowDblClick"
          @sort-change="handleDetailSortChange"
        >
          <el-table-column
            label="日期"
            prop="bizDate"
            width="136"
            align="center"
            sortable="custom"
            fixed="left"
          >
            <template slot-scope="scope">
              <el-date-picker
                v-if="scope.row._editing"
                v-model="scope.row._editData.bizDate"
                type="date"
                value-format="yyyy-MM-dd"
                :clearable="false"
                size="mini"
                style="width: 100%"
              />
              <span v-else>{{ scope.row.bizDate }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="类型"
            prop="entryType"
            width="112"
            align="center"
            fixed="left"
          >
            <template slot-scope="scope">
              <el-select
                v-if="scope.row._editing && scope.row._editData.entryType !== 'OPENING'"
                v-model="scope.row._editData.entryType"
                size="mini"
                style="width: 100%"
                @change="recalcInlineRow(scope.row)"
              >
                <el-option
                  v-for="item in editableEntryTypeOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
              <el-tag
                v-else
                :type="getEntryTypeTag(scope.row.entryType)"
                size="mini"
                effect="plain"
              >
                {{ getEntryTypeLabel(scope.row.entryType) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column
            label="姓名 / 摘要"
            prop="subjectName"
            min-width="145"
            align="center"
            fixed="left"
            show-overflow-tooltip
          >
            <template slot-scope="scope">
              <el-autocomplete
                v-if="scope.row._editing"
                v-model="scope.row._editData.subjectName"
                :fetch-suggestions="
                  (q, cb) => querySubjectSuggestions(scope.row, q, cb)
                "
                :placeholder="getSubjectPlaceholder(scope.row._editData.entryType)"
                size="mini"
                style="width: 100%"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else class="subject-text">{{ scope.row.subjectName }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="现金+微信"
            prop="cashWechatTotal"
            width="102"
            align="right"
          >
            <template slot-scope="scope">
              <span
                :class="
                  getMoneyClass(
                    scope.row._editing
                      ? scope.row._editData.cashWechatTotal
                      : scope.row.cashWechatTotal
                  )
                "
                class="bold-num"
              >
                {{
                  formatNum(
                    scope.row._editing
                      ? scope.row._editData.cashWechatTotal
                      : scope.row.cashWechatTotal
                  )
                }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="现金" prop="cashAmount" width="96" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.cashAmount"
                size="mini"
                placeholder="0"
                @input="recalcInlineRow(scope.row)"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{ formatNumOrBlank(scope.row.cashAmount) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="微信" prop="wechatAmount" width="96" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.wechatAmount"
                size="mini"
                placeholder="0"
                @input="recalcInlineRow(scope.row)"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{ formatNumOrBlank(scope.row.wechatAmount) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="票(张)" prop="ticketCount" width="80" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.ticketCount"
                size="mini"
                :placeholder="
                  scope.row._editData.entryType === 'TICKET_CLEAR' ? '如-3' : '0'
                "
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span
                v-else
                :class="scope.row.ticketCount < 0 ? 'num-neg' : ''"
              >
                {{ scope.row.ticketCount ? scope.row.ticketCount : "" }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="票钱" prop="ticketAmount" width="102" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.ticketAmount"
                size="mini"
                placeholder="0"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span
                v-else
                :class="Number(scope.row.ticketAmount) < 0 ? 'num-neg' : ''"
              >
                {{ formatNumOrBlank(scope.row.ticketAmount) }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="出库" prop="outWeight" width="90" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.outWeight"
                size="mini"
                placeholder="0"
                @input="recalcInlineRow(scope.row)"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{ formatNumOrBlank(scope.row.outWeight) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="入库" prop="inWeight" width="90" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.inWeight"
                size="mini"
                placeholder="0"
                @input="recalcInlineRow(scope.row)"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{ formatNumOrBlank(scope.row.inWeight) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="卖出" prop="soldWeight" width="90" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.soldWeight"
                size="mini"
                placeholder="0"
                @input="recalcInlineRow(scope.row)"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{ formatNumOrBlank(scope.row.soldWeight) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="误差" prop="weightError" width="84" align="right">
            <template slot-scope="scope">
              <span
                :class="
                  Math.abs(
                    Number(
                      scope.row._editing
                        ? scope.row._editData.weightError
                        : scope.row.weightError
                    )
                  ) >= 8
                    ? 'num-warn'
                    : ''
                "
              >
                {{
                  formatNumOrBlank(
                    scope.row._editing
                      ? scope.row._editData.weightError
                      : scope.row.weightError
                  )
                }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="库存变动" prop="stockChange" width="96" align="right">
            <template slot-scope="scope">
              <el-input
                v-if="
                  scope.row._editing &&
                  scope.row._editData.entryType !== 'SALE'
                "
                v-model="scope.row._editData.stockChange"
                size="mini"
                placeholder="正入/负出"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span
                v-else
                :class="
                  Number(
                    scope.row._editing
                      ? scope.row._editData.stockChange
                      : scope.row.stockChange
                  ) > 0
                    ? 'num-pos'
                    : ''
                "
              >
                {{
                  formatNumOrBlank(
                    scope.row._editing
                      ? scope.row._editData.stockChange
                      : scope.row.stockChange
                  )
                }}
              </span>
            </template>
          </el-table-column>

          <el-table-column
            label="损蛋卖出"
            prop="damagedSoldWeight"
            width="88"
            align="right"
          >
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.damagedSoldWeight"
                size="mini"
                placeholder="0"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{
                formatNumOrBlank(scope.row.damagedSoldWeight)
              }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="不计提成好蛋"
            prop="noCommissionWeight"
            width="102"
            align="right"
          >
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.noCommissionWeight"
                size="mini"
                placeholder="0"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{
                formatNumOrBlank(scope.row.noCommissionWeight)
              }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="进货件数"
            prop="purchaseBoxes"
            width="84"
            align="right"
          >
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.purchaseBoxes"
                size="mini"
                placeholder="0"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{
                scope.row.purchaseBoxes ? scope.row.purchaseBoxes : ""
              }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="备注"
            prop="remark"
            min-width="150"
            show-overflow-tooltip
          >
            <template slot-scope="scope">
              <el-input
                v-if="scope.row._editing"
                v-model="scope.row._editData.remark"
                size="mini"
                placeholder="备注"
                @keyup.enter.native="handleSaveInlineRow(scope.row)"
                @keyup.esc.native="handleCancelInlineRow(scope.row)"
              />
              <span v-else>{{ scope.row.remark }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="操作"
            width="160"
            align="center"
            fixed="right"
          >
            <template slot-scope="scope">
              <template v-if="scope.row._editing">
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-check"
                  :loading="scope.row._saving"
                  @click="handleSaveInlineRow(scope.row)"
                  >保存</el-button
                >
                <el-button
                  v-if="scope.row._editData.entryType !== 'OPENING'"
                  type="text"
                  size="mini"
                  icon="el-icon-copy-document"
                  v-hasPermi="['system:ledger:add']"
                  @click="handleCopyRow(scope.row, scope.$index)"
                  >复制</el-button
                >
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-close"
                  @click="handleCancelInlineRow(scope.row)"
                  >取消</el-button
                >
              </template>
              <template v-else>
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-edit"
                  v-hasPermi="['system:ledger:edit']"
                  @click="startEditRow(scope.row)"
                  >修改</el-button
                >
                <el-button
                  v-if="scope.row.entryType !== 'OPENING'"
                  type="text"
                  size="mini"
                  icon="el-icon-copy-document"
                  v-hasPermi="['system:ledger:add']"
                  @click="handleCopyRow(scope.row, scope.$index)"
                  >复制</el-button
                >
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-delete"
                  v-hasPermi="['system:ledger:remove']"
                  @click="handleDeleteRow(scope.row)"
                  >删除</el-button
                >
              </template>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ==================== Tab 2: 每日汇总 ==================== -->
      <el-tab-pane name="daily">
        <span slot="label">
          <i class="el-icon-date"></i> 每日汇总
        </span>

        <!-- 期初核对条 -->
        <div class="opening-check-bar">
          <div class="opening-check-info">
            <el-tag size="small" type="info" effect="dark">期初核对</el-tag>
            <span>
              期初票：<b>{{ openingCheck.openingTicket || 0 }}</b> 张
            </span>
            <span>
              期初票钱：<b>¥{{ formatNum(openingCheck.openingTicketAmount) }}</b>
            </span>
            <span>
              期初钱：<b>¥{{ formatNum(openingCheck.openingMoney) }}</b>
              <em class="sub-muted"
                >（现 ¥{{ formatNum(openingCheck.openingCash) }} / 微 ¥{{
                  formatNum(openingCheck.openingWechat)
                }}）</em
              >
            </span>
            <span>
              期初库存：<b>{{ formatNum(openingCheck.openingStock) }} 斤</b>
            </span>
            <el-tag
              v-if="openingCheck.hasPrevMonthData && openingCheck.matchedPrevMonth"
              size="mini"
              type="success"
            >
              与上月({{ openingCheck.prevMonth }})期末一致
            </el-tag>
            <el-tag
              v-else-if="openingCheck.hasPrevMonthData && !openingCheck.matchedPrevMonth"
              size="mini"
              type="danger"
            >
              与上月({{ openingCheck.prevMonth }})期末不一致
            </el-tag>
            <el-tag v-else-if="!openingCheck.hasOpeningRow" size="mini" type="warning">
              尚未设置本月期初
            </el-tag>
          </div>
          <div class="opening-check-actions">
            <el-checkbox v-model="onlyShowDataDays" style="margin-right: 12px">
              仅看有数据日期
            </el-checkbox>
            <el-button
              v-if="openingCheck.hasPrevMonthData"
              size="mini"
              type="primary"
              plain
              icon="el-icon-refresh-right"
              v-hasPermi="['system:ledger:add']"
              @click="handleCarryOver"
            >
              从上月结转期初
            </el-button>
            <el-button
              size="mini"
              plain
              icon="el-icon-edit"
              v-hasPermi="['system:ledger:edit']"
              @click="openOpeningDialog"
            >
              修改期初
            </el-button>
          </div>
        </div>

        <!-- 每日汇总 18 列表格（完整还原 17 列 + 库存余额） -->
        <el-table
          v-loading="dailyLoading"
          :data="displayedDailyRows"
          border
          size="mini"
          max-height="580"
          show-summary
          :summary-method="getDailySummary"
          class="daily-table"
        >
          <el-table-column
            label="日期"
            prop="bizDate"
            width="112"
            align="center"
            fixed="left"
          >
            <template slot-scope="scope">
              <el-link
                v-if="scope.row.hasData"
                type="primary"
                :underline="false"
                @click="drillDownDate(scope.row.bizDate)"
                title="点击查看当日流水明细"
              >
                {{ scope.row.bizDate }}
              </el-link>
              <span v-else class="empty-day-text">{{ scope.row.bizDate }}</span>
            </template>
          </el-table-column>

          <el-table-column label="票据动态" align="center">
            <el-table-column label="开票" prop="issueTicket" width="70" align="right">
              <template slot-scope="scope">
                <span>{{ scope.row.hasData ? scope.row.issueTicket : "" }}</span>
              </template>
            </el-table-column>
            <el-table-column label="消票" prop="clearTicket" width="70" align="right">
              <template slot-scope="scope">
                <span :class="scope.row.clearTicket > 0 ? 'num-pos' : ''">
                  {{ scope.row.hasData ? scope.row.clearTicket : "" }}
                </span>
              </template>
            </el-table-column>
            <el-table-column
              label="开票金额"
              prop="issueTicketAmount"
              width="98"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData ? formatNum(scope.row.issueTicketAmount) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="消票金额"
              prop="clearTicketAmount"
              width="98"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData ? formatNum(scope.row.clearTicketAmount) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="票余额"
              prop="ticketBalance"
              width="82"
              align="right"
            >
              <template slot-scope="scope">
                <span class="bold-num">{{
                  scope.row.hasData ? scope.row.ticketBalance : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="票钱余额"
              prop="ticketAmountBalance"
              width="110"
              align="right"
            >
              <template slot-scope="scope">
                <span class="bold-num">{{
                  scope.row.hasData
                    ? formatNum(scope.row.ticketAmountBalance)
                    : ""
                }}</span>
              </template>
            </el-table-column>
          </el-table-column>

          <el-table-column label="资金流水" align="center">
            <el-table-column
              label="业务收款"
              prop="businessReceive"
              width="98"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData ? formatNum(scope.row.businessReceive) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="额外收钱"
              prop="extraReceive"
              width="95"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData ? formatNum(scope.row.extraReceive) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="当日收现"
              prop="dailyReceive"
              width="98"
              align="right"
            >
              <template slot-scope="scope">
                <span class="num-pos">{{
                  scope.row.hasData ? formatNum(scope.row.dailyReceive) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="资金转出转入"
              prop="cashTransfer"
              width="108"
              align="right"
            >
              <template slot-scope="scope">
                <span :class="Number(scope.row.cashTransfer) < 0 ? 'num-neg' : ''">
                  {{
                    scope.row.hasData ? formatNum(scope.row.cashTransfer) : ""
                  }}
                </span>
              </template>
            </el-table-column>
            <el-table-column
              label="净现金流"
              prop="netCashFlow"
              width="100"
              align="right"
            >
              <template slot-scope="scope">
                <span :class="getMoneyClass(scope.row.netCashFlow)">
                  {{ scope.row.hasData ? formatNum(scope.row.netCashFlow) : "" }}
                </span>
              </template>
            </el-table-column>
            <el-table-column
              label="钱余额"
              prop="moneyBalance"
              width="108"
              align="right"
            >
              <template slot-scope="scope">
                <span class="bold-num">{{
                  scope.row.hasData ? formatNum(scope.row.moneyBalance) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="现金余额"
              prop="cashBalance"
              width="102"
              align="right"
            >
              <template slot-scope="scope">
                <span :class="Number(scope.row.cashBalance) < 0 ? 'num-neg' : 'cash-bal-num'">{{
                  scope.row.hasData ? formatNum(scope.row.cashBalance) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="微信余额"
              prop="wechatBalance"
              width="102"
              align="right"
            >
              <template slot-scope="scope">
                <span :class="Number(scope.row.wechatBalance) < 0 ? 'num-neg' : 'wechat-bal-num'">{{
                  scope.row.hasData ? formatNum(scope.row.wechatBalance) : ""
                }}</span>
              </template>
            </el-table-column>
          </el-table-column>

          <el-table-column label="蛋品销售与库存" align="center">
            <el-table-column
              label="卖出(斤)"
              prop="soldWeight"
              width="95"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData ? formatNum(scope.row.soldWeight) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="损蛋(斤)"
              prop="damagedSoldWeight"
              width="88"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData ? formatNum(scope.row.damagedSoldWeight) : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="误差(斤)"
              prop="weightError"
              width="88"
              align="right"
            >
              <template slot-scope="scope">
                <span
                  :class="
                    Number(scope.row.weightError) >= 15 ? 'num-warn' : ''
                  "
                >
                  {{ scope.row.hasData ? formatNum(scope.row.weightError) : "" }}
                </span>
              </template>
            </el-table-column>
            <el-table-column
              label="不计提成好蛋"
              prop="noCommissionWeight"
              width="104"
              align="right"
            >
              <template slot-scope="scope">
                <span>{{
                  scope.row.hasData
                    ? formatNum(scope.row.noCommissionWeight)
                    : ""
                }}</span>
              </template>
            </el-table-column>
            <el-table-column
              label="库存余额(斤)"
              prop="stockBalance"
              width="108"
              align="right"
            >
              <template slot-scope="scope">
                <span class="bold-num">{{
                  scope.row.hasData ? formatNum(scope.row.stockBalance) : ""
                }}</span>
              </template>
            </el-table-column>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 期初设置弹窗 -->
    <el-dialog
      :title="`${ledgerBook} · ${ledgerMonth} 期初余额设置`"
      :visible.sync="openingOpen"
      width="480px"
      append-to-body
    >
      <el-alert
        title="期初值对应每月 1 号的初始结余（现金、微信、未结票数、票钱与库存），用于每日滚动余额核算。"
        type="info"
        show-icon
        :closable="false"
        style="margin-bottom: 16px"
      />
      <el-form :model="openingForm" label-width="100px" size="small">
        <el-form-item label="期初现金">
          <el-input v-model="openingForm.cashAmount" placeholder="如 9393" />
        </el-form-item>
        <el-form-item label="期初微信">
          <el-input v-model="openingForm.wechatAmount" placeholder="如 20745" />
        </el-form-item>
        <el-form-item label="期初钱合计">
          <el-tag type="success" size="medium">
            ¥{{
              formatNum(
                toNumber(openingForm.cashAmount) +
                  toNumber(openingForm.wechatAmount)
              )
            }}
          </el-tag>
        </el-form-item>
        <el-form-item label="期初票数(张)">
          <el-input v-model="openingForm.ticketCount" placeholder="如 841" />
        </el-form-item>
        <el-form-item label="期初票钱">
          <el-input
            v-model="openingForm.ticketAmount"
            placeholder="如 139106.8"
          />
        </el-form-item>
        <el-form-item label="期初库存(斤)">
          <el-input
            v-model="openingForm.stockChange"
            placeholder="如 4966.98"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="openingForm.remark"
            placeholder="如：上月期末结转"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button
          v-if="openingCheck.hasPrevMonthData"
          type="success"
          plain
          style="float: left"
          @click="handleCarryOverFromDialog"
        >
          一键从上月结转
        </el-button>
        <el-button @click="openingOpen = false">取 消</el-button>
        <el-button
          type="primary"
          :loading="openingSaving"
          @click="submitOpening"
        >
          保 存
        </el-button>
      </div>
    </el-dialog>

    <!-- 导入 Excel 弹窗 -->
    <el-dialog
      title="导入经营账本 Excel"
      :visible.sync="importOpen"
      width="500px"
      append-to-body
    >
      <el-alert
        title="直接上传原记账 Excel（如《宜宾2026年11月.xlsx》），系统自动读取《汇总》页，智能识别期初、员工销售、商家消票、转出、入库等类型并自动生成《每日汇总》。"
        type="info"
        show-icon
        :closable="false"
        style="margin-bottom: 14px"
      />
      <el-form label-width="90px" size="small">
        <el-form-item label="导入账套">
          <el-select
            v-model="importBook"
            filterable
            allow-create
            default-first-option
            style="width: 100%"
          >
            <el-option
              v-for="book in bookOptions"
              :key="book"
              :label="book"
              :value="book"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="导入模式">
          <el-checkbox v-model="importOverwrite">
            覆盖文件中对应月份的已有数据（推荐，避免重复导入）
          </el-checkbox>
        </el-form-item>
      </el-form>
      <el-upload
        ref="importUpload"
        drag
        :action="importUploadUrl"
        :headers="uploadHeaders"
        :data="importUploadData"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-success="handleImportSuccess"
        :on-error="handleImportError"
        :on-exceed="handleImportExceed"
      >
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">
          将 Excel 文件拖到此处，或<em>点击上传</em>
        </div>
        <div class="el-upload__tip" slot="tip">
          支持 .xlsx / .xls，自动读取《汇总》工作表；导入完成后将自动切换到对应月份
        </div>
      </el-upload>
      <div slot="footer" class="dialog-footer">
        <el-button @click="importOpen = false">取 消</el-button>
        <el-button
          type="primary"
          :loading="importing"
          @click="submitImportUpload"
        >
          开始导入
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listLedger,
  getLedgerDaily,
  addLedger,
  addLedgerBatch,
  updateLedger,
  delLedger,
  saveLedgerOpening,
  carryOverLedger,
} from "@/api/system/ledger";
import { listUser } from "@/api/system/user";
import { listCustomer } from "@/api/system/customer";

const ENTRY_TYPE_OPTIONS = [
  { value: "OPENING", label: "期初结转", tag: "info" },
  { value: "SALE", label: "员工销售", tag: "primary" },
  { value: "TICKET_CLEAR", label: "商家消票", tag: "warning" },
  { value: "EXTRA_INCOME", label: "额外收款", tag: "success" },
  { value: "CASH_OUT", label: "资金转出/开支", tag: "danger" },
  { value: "TRANSFER", label: "内部互转", tag: "info" },
  { value: "STOCK_IN", label: "采购入库", tag: "success" },
  { value: "STOCK_ADJUST", label: "盘库/报损", tag: "warning" },
];

export default {
  name: "MonthlyLedger",
  data() {
    const now = new Date();
    const curMonth = `${now.getFullYear()}-${String(
      now.getMonth() + 1
    ).padStart(2, "0")}`;
    return {
      activeTab: "detail",
      ledgerBook: "宜宾",
      ledgerMonth: curMonth,
      bookOptions: ["宜宾", "泸州"],
      loading: false,
      dailyLoading: false,
      batchSaving: false,
      inlineRowSeq: 1,
      entryTypeOptions: ENTRY_TYPE_OPTIONS,

      filterParams: {
        entryTypes: [],
        dateRange: [],
        keyword: "",
        searchAllMonths: true,
      },

      // 明细数据
      ledgerRows: [],
      subtotal: {},
      dateSortOrder: "desc",

      // 每日汇总数据
      dailyRows: [],
      snapshots: [],
      monthTotal: {},
      openingCheck: {},
      latestCashBalance: 0,
      latestWechatBalance: 0,
      onlyShowDataDays: false,

      // 基础联想数据
      userList: [],
      customerList: [],

      // 期初弹窗
      openingOpen: false,
      openingSaving: false,
      openingForm: {
        cashAmount: 0,
        wechatAmount: 0,
        ticketCount: 0,
        ticketAmount: 0,
        stockChange: 0,
        remark: "",
      },

      // 导入弹窗
      importOpen: false,
      importing: false,
      importBook: "宜宾",
      importOverwrite: true,
      importUploadUrl: process.env.VUE_APP_BASE_API + "/system/ledger/import",
      uploadHeaders: {
        Authorization: "Bearer " + this.$store.getters.token,
      },
    };
  },
  computed: {
    editableEntryTypeOptions() {
      return this.entryTypeOptions.filter((item) => item.value !== "OPENING");
    },
    editingRowCount() {
      return this.ledgerRows.filter((row) => row._editing).length;
    },
    isCrossMonthSearching() {
      return Boolean(
        this.filterParams.searchAllMonths &&
          this.filterParams.keyword &&
          this.filterParams.keyword.trim()
      );
    },
    displayedLedgerRows() {
      const newRows = this.ledgerRows.filter((row) => row._isNew);
      const savedRows = this.ledgerRows.filter((row) => !row._isNew);
      const cmpId = (idA, idB) => {
        const sa = String(idA || "");
        const sb = String(idB || "");
        if (sa.length !== sb.length) return sa.length - sb.length;
        return sa.localeCompare(sb);
      };
      const typeRankMap = {
        SALE: 1,
        EXTRA_INCOME: 2,
        TICKET_CLEAR: 3,
        STOCK_ADJUST: 4,
        CASH_OUT: 5,
        STOCK_IN: 6,
        TRANSFER: 7,
      };
      const getTypeRank = (type) => typeRankMap[type] || 8;
      if (this.dateSortOrder === "asc") {
        savedRows.sort((a, b) => {
          const oa = a.entryType === "OPENING" ? 0 : 1;
          const ob = b.entryType === "OPENING" ? 0 : 1;
          if (oa !== ob) return oa - ob;
          const da = String(a.bizDate || "");
          const db = String(b.bizDate || "");
          if (da !== db) return da.localeCompare(db);
          const ta = getTypeRank(a.entryType);
          const tb = getTypeRank(b.entryType);
          if (ta !== tb) return ta - tb;
          const sortA = Number(a.sortOrder || 0);
          const sortB = Number(b.sortOrder || 0);
          if (sortA !== sortB) return sortA - sortB;
          return cmpId(a.id, b.id);
        });
      } else {
        savedRows.sort((a, b) => {
          const oa = a.entryType === "OPENING" ? 1 : 0;
          const ob = b.entryType === "OPENING" ? 1 : 0;
          if (oa !== ob) return oa - ob;
          const da = String(a.bizDate || "");
          const db = String(b.bizDate || "");
          if (da !== db) return db.localeCompare(da);
          const ta = getTypeRank(a.entryType);
          const tb = getTypeRank(b.entryType);
          if (ta !== tb) return ta - tb;
          const sortA = Number(a.sortOrder || 0);
          const sortB = Number(b.sortOrder || 0);
          if (sortA !== sortB) return sortA - sortB;
          return cmpId(a.id, b.id);
        });
      }
      return [...newRows, ...savedRows];
    },
    latestSnapshot() {
      return this.snapshots && this.snapshots.length > 0
        ? this.snapshots[0]
        : null;
    },
    prevSnapshot() {
      return this.snapshots && this.snapshots.length > 1
        ? this.snapshots[1]
        : null;
    },
    displayedDailyRows() {
      if (this.onlyShowDataDays) {
        return this.dailyRows.filter((r) => r.hasData);
      }
      return this.dailyRows;
    },
    importUploadData() {
      return {
        ledgerBook: this.importBook || this.ledgerBook || "宜宾",
        ledgerMonth: this.ledgerMonth,
        overwriteMonth: this.importOverwrite,
      };
    },
  },
  created() {
    this.reloadAll();
    this.loadAssistOptions();
  },
  activated() {
    this.loadAssistOptions();
  },
  methods: {
    loadAssistOptions() {
      listUser({ pageNum: 1, pageSize: 500 })
        .then((res) => {
          this.userList = res.rows || [];
        })
        .catch(() => {});
      listCustomer({ pageNum: 1, pageSize: 2000 })
        .then((res) => {
          this.customerList = res.rows || [];
        })
        .catch(() => {});
    },
    reloadAll() {
      this.loadDetailList();
      this.loadDailySummary();
    },
    loadDetailList(options = {}) {
      const preserveUnsaved = options && options.preserveUnsaved === true;
      const unsavedNewRows = preserveUnsaved
        ? this.ledgerRows.filter((r) => r._isNew && r._editing)
        : [];
      const editingMap = new Map();
      if (preserveUnsaved) {
        this.ledgerRows
          .filter((r) => !r._isNew && r._editing && r.id != null)
          .forEach((r) => {
            editingMap.set(String(r.id), r._editData);
          });
      }

      const trimmedKeyword =
        this.filterParams.keyword && this.filterParams.keyword.trim()
          ? this.filterParams.keyword.trim()
          : "";
      const allMonths = Boolean(
        this.filterParams.searchAllMonths && trimmedKeyword
      );

      const params = {
        ledgerBook: this.ledgerBook,
        ledgerMonth: this.ledgerMonth,
        allMonths,
      };
      if (this.filterParams.dateRange && this.filterParams.dateRange.length === 2) {
        params.startDate = this.filterParams.dateRange[0];
        params.endDate = this.filterParams.dateRange[1];
      }
      if (this.filterParams.entryTypes && this.filterParams.entryTypes.length > 0) {
        params.entryTypes = this.filterParams.entryTypes.join(",");
      }
      if (trimmedKeyword) {
        params.keyword = trimmedKeyword;
      }

      this.loading = true;
      listLedger(params)
        .then((res) => {
          const data = res.data || {};
          if (data.books && data.books.length > 0) {
            this.bookOptions = data.books;
          }
          const serverRows = (data.rows || []).map((row) => {
            const kept = editingMap.get(String(row.id));
            return {
              ...row,
              _rowKey: String(row.id),
              _isNew: false,
              _editing: Boolean(kept),
              _saving: false,
              _editData: kept || null,
            };
          });
          this.ledgerRows = [...unsavedNewRows, ...serverRows];
          this.subtotal = data.subtotal || {};
          this.loading = false;
        })
        .catch(() => {
          this.loading = false;
        });
    },
    loadDailySummary() {
      this.dailyLoading = true;
      getLedgerDaily({
        ledgerBook: this.ledgerBook,
        ledgerMonth: this.ledgerMonth,
      })
        .then((res) => {
          const data = res.data || {};
          this.dailyRows = data.dailyRows || [];
          this.snapshots = data.snapshots || [];
          this.monthTotal = data.monthTotal || {};
          this.openingCheck = data.openingCheck || {};
          this.latestCashBalance = data.latestCashBalance || 0;
          this.latestWechatBalance = data.latestWechatBalance || 0;
          this.dailyLoading = false;
        })
        .catch(() => {
          this.dailyLoading = false;
        });
    },
    shiftMonth(delta) {
      if (!this.ledgerMonth) return;
      const parts = this.ledgerMonth.split("-").map(Number);
      const d = new Date(parts[0], parts[1] - 1 + delta, 1);
      this.ledgerMonth = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(
        2,
        "0"
      )}`;
      this.resetFilter(false);
      this.reloadAll();
    },
    resetFilter(reload = true) {
      this.filterParams = {
        entryTypes: [],
        dateRange: [],
        keyword: "",
        searchAllMonths: true,
      };
      if (reload) {
        this.loadDetailList();
      }
    },
    drillDownDate(dateStr) {
      this.filterParams.dateRange = [dateStr, dateStr];
      this.filterParams.entryTypes = [];
      this.filterParams.keyword = "";
      this.activeTab = "detail";
      this.loadDetailList();
    },

    // ==================== 行内新增 / 编辑 / 复制 ====================
    getRowKey(row) {
      return row._rowKey || String(row.id);
    },
    detailRowClassName({ row }) {
      if (row._isNew) return "row-inline-new";
      if (row._editing) return "row-inline-editing";
      if (row.entryType === "OPENING") return "row-opening";
      if (row.entryType === "TICKET_CLEAR") return "row-ticket-clear";
      return "";
    },
    getDefaultNewDate() {
      const today = new Date();
      const todayMonth = `${today.getFullYear()}-${String(
        today.getMonth() + 1
      ).padStart(2, "0")}`;
      if (todayMonth === this.ledgerMonth) {
        return `${todayMonth}-${String(today.getDate()).padStart(2, "0")}`;
      }
      if (this.latestSnapshot && this.latestSnapshot.bizDate) {
        return this.latestSnapshot.bizDate;
      }
      return `${this.ledgerMonth}-01`;
    },
    createInlineNewRow(entryType, source = {}) {
      const bizDate = source.bizDate || this.getDefaultNewDate();
      const editData = {
        id: null,
        ledgerBook: this.ledgerBook,
        ledgerMonth: this.ledgerMonth,
        bizDate,
        entryType: entryType || source.entryType || "SALE",
        subjectName: source.subjectName || "",
        cashAmount: source.cashAmount != null ? String(source.cashAmount) : "",
        wechatAmount:
          source.wechatAmount != null ? String(source.wechatAmount) : "",
        cashWechatTotal:
          source.cashWechatTotal != null ? Number(source.cashWechatTotal) : 0,
        ticketCount: source.ticketCount ? String(source.ticketCount) : "",
        ticketAmount:
          source.ticketAmount != null ? String(source.ticketAmount) : "",
        outWeight: source.outWeight != null ? String(source.outWeight) : "",
        inWeight: source.inWeight != null ? String(source.inWeight) : "",
        soldWeight: source.soldWeight != null ? String(source.soldWeight) : "",
        weightError: source.weightError != null ? Number(source.weightError) : 0,
        stockChange: source.stockChange != null ? String(source.stockChange) : "",
        damagedSoldWeight:
          source.damagedSoldWeight != null
            ? String(source.damagedSoldWeight)
            : "",
        noCommissionWeight:
          source.noCommissionWeight != null
            ? String(source.noCommissionWeight)
            : "",
        purchaseBoxes: source.purchaseBoxes ? String(source.purchaseBoxes) : "",
        remark: source.remark || "",
      };
      const row = {
        id: null,
        _rowKey: "new_" + Date.now() + "_" + this.inlineRowSeq++,
        _isNew: true,
        _editing: true,
        _saving: false,
        ...editData,
        _editData: editData,
      };
      this.recalcInlineRow(row);
      return row;
    },
    scrollDetailTableToTop() {
      this.$nextTick(() => {
        const table = this.$refs.detailTable;
        if (table && table.bodyWrapper) {
          table.bodyWrapper.scrollTop = 0;
        }
      });
    },
    handleDetailSortChange({ prop, order }) {
      if (prop === "bizDate") {
        this.dateSortOrder = order === "ascending" ? "asc" : "desc";
      }
    },
    addInlineRow(entryType) {
      const defaults = {};
      if (entryType === "STOCK_IN") {
        defaults.subjectName = "入库";
      } else if (entryType === "TRANSFER") {
        defaults.subjectName = "现金转vx";
      }
      const newRow = this.createInlineNewRow(entryType, defaults);
      // 新增行始终排在第一行，并滚动表格到顶部
      this.ledgerRows.unshift(newRow);
      this.scrollDetailTableToTop();
    },
    handleCopyRow(row) {
      const src = row._editing && row._editData ? row._editData : row;
      const copied = this.createInlineNewRow(src.entryType, {
        bizDate: src.bizDate,
        subjectName: src.subjectName,
        cashAmount: src.cashAmount,
        wechatAmount: src.wechatAmount,
        ticketCount: src.ticketCount,
        ticketAmount: src.ticketAmount,
        outWeight: src.outWeight,
        inWeight: src.inWeight,
        soldWeight: src.soldWeight,
        stockChange: src.stockChange,
        damagedSoldWeight: src.damagedSoldWeight,
        noCommissionWeight: src.noCommissionWeight,
        purchaseBoxes: src.purchaseBoxes,
        remark: src.remark,
      });
      this.ledgerRows.unshift(copied);
      this.scrollDetailTableToTop();
      this.$modal.msgSuccess("已复制该行到第一行，核对后点击保存即可");
    },
    handleDetailRowDblClick(row) {
      if (!row || row._editing) return;
      if (this.$auth && !this.$auth.hasPermi("system:ledger:edit")) return;
      this.startEditRow(row);
    },
    startEditRow(row) {
      if (!row || row._editing) return;
      const editData = {
        id: row.id,
        ledgerBook: row.ledgerBook || this.ledgerBook,
        ledgerMonth: row.ledgerMonth || this.ledgerMonth,
        bizDate: row.bizDate,
        entryType: row.entryType || "SALE",
        subjectName: row.subjectName || "",
        cashAmount: this.numToInput(row.cashAmount),
        wechatAmount: this.numToInput(row.wechatAmount),
        cashWechatTotal: Number(row.cashWechatTotal || 0),
        ticketCount: row.ticketCount ? String(row.ticketCount) : "",
        ticketAmount: this.numToInput(row.ticketAmount),
        outWeight: this.numToInput(row.outWeight),
        inWeight: this.numToInput(row.inWeight),
        soldWeight: this.numToInput(row.soldWeight),
        weightError: Number(row.weightError || 0),
        stockChange: this.numToInput(row.stockChange),
        damagedSoldWeight: this.numToInput(row.damagedSoldWeight),
        noCommissionWeight: this.numToInput(row.noCommissionWeight),
        purchaseBoxes: row.purchaseBoxes ? String(row.purchaseBoxes) : "",
        remark: row.remark || "",
      };
      this.$set(row, "_editData", editData);
      this.$set(row, "_saving", false);
      this.$set(row, "_editing", true);
      this.recalcInlineRow(row);
    },
    recalcInlineRow(row) {
      if (!row || !row._editData) return;
      const d = row._editData;
      const cash = this.toNumber(d.cashAmount);
      const wechat = this.toNumber(d.wechatAmount);
      const total = this.round2(cash + wechat);
      this.$set(d, "cashWechatTotal", total);

      if (d.entryType === "SALE") {
        const outW = this.toNumber(d.outWeight);
        const inW = this.toNumber(d.inWeight);
        const soldW = this.toNumber(d.soldWeight);
        if (outW !== 0 || inW !== 0 || soldW !== 0) {
          this.$set(d, "weightError", this.round2(outW - inW - soldW));
          this.$set(d, "stockChange", String(this.round2(inW - outW)));
        } else {
          this.$set(d, "weightError", 0);
          this.$set(d, "stockChange", "0");
        }
      } else {
        this.$set(d, "weightError", 0);
      }
    },
    buildRowPayload(row) {
      const d = row._editData;
      const rowMonth =
        d.bizDate && String(d.bizDate).length >= 7
          ? String(d.bizDate).slice(0, 7)
          : row.ledgerMonth || this.ledgerMonth;
      const payload = {
        ledgerBook: this.ledgerBook,
        ledgerMonth: rowMonth,
        bizDate: d.bizDate,
        entryType: d.entryType,
        subjectName: String(d.subjectName || "").trim(),
        cashAmount: this.toNumber(d.cashAmount),
        wechatAmount: this.toNumber(d.wechatAmount),
        ticketCount: parseInt(d.ticketCount, 10) || 0,
        ticketAmount: this.toNumber(d.ticketAmount),
        outWeight: this.toNumber(d.outWeight),
        inWeight: this.toNumber(d.inWeight),
        soldWeight: this.toNumber(d.soldWeight),
        stockChange: this.toNumber(d.stockChange),
        damagedSoldWeight: this.toNumber(d.damagedSoldWeight),
        noCommissionWeight: this.toNumber(d.noCommissionWeight),
        purchaseBoxes: parseInt(d.purchaseBoxes, 10) || 0,
        remark: d.remark || "",
      };
      if (!row._isNew && row.id != null) {
        payload.id = row.id;
      }
      return payload;
    },
    validateInlineRow(d, prefix = "") {
      if (!d.bizDate) return prefix + "日期不能为空";
      if (!d.subjectName || !String(d.subjectName).trim()) {
        return prefix + "姓名/摘要不能为空";
      }
      return "";
    },
    handleSaveInlineRow(row) {
      if (!row || !row._editData || row._saving) return;
      const err = this.validateInlineRow(row._editData);
      if (err) {
        this.$modal.msgError(err);
        return;
      }
      const payload = this.buildRowPayload(row);
      this.$set(row, "_saving", true);
      const req = row._isNew ? addLedger(payload) : updateLedger(payload);
      req
        .then(() => {
          const msg = row._isNew ? "新增成功" : "修改成功";
          this.$set(row, "_editing", false);
          this.$set(row, "_isNew", false);
          this.$set(row, "_editData", null);
          this.$modal.msgSuccess(msg);
          this.loadDetailList({ preserveUnsaved: true });
          this.loadDailySummary();
        })
        .finally(() => {
          this.$set(row, "_saving", false);
        });
    },
    handleCancelInlineRow(row) {
      if (!row) return;
      if (row._isNew) {
        const idx = this.ledgerRows.indexOf(row);
        if (idx !== -1) this.ledgerRows.splice(idx, 1);
        return;
      }
      this.$set(row, "_editing", false);
      this.$set(row, "_editData", null);
    },
    handleSaveAllInline() {
      const editingRows = this.ledgerRows.filter((r) => r._editing);
      if (editingRows.length === 0 || this.batchSaving) return;
      for (let i = 0; i < editingRows.length; i++) {
        const err = this.validateInlineRow(
          editingRows[i]._editData,
          "第 " + (i + 1) + " 条编辑行"
        );
        if (err) {
          this.$modal.msgError(err);
          return;
        }
      }
      const newRows = editingRows.filter((r) => r._isNew);
      const editRows = editingRows.filter((r) => !r._isNew);
      const tasks = [];
      if (newRows.length > 0) {
        tasks.push(
          addLedgerBatch(newRows.map((r) => this.buildRowPayload(r)))
        );
      }
      editRows.forEach((r) => {
        tasks.push(updateLedger(this.buildRowPayload(r)));
      });
      this.batchSaving = true;
      Promise.all(tasks)
        .then(() => {
          this.$modal.msgSuccess("保存成功，共 " + editingRows.length + " 条");
          this.reloadAll();
        })
        .finally(() => {
          this.batchSaving = false;
        });
    },
    handleCancelAllInline() {
      for (let i = this.ledgerRows.length - 1; i >= 0; i--) {
        const r = this.ledgerRows[i];
        if (!r._editing) continue;
        if (r._isNew) {
          this.ledgerRows.splice(i, 1);
        } else {
          this.$set(r, "_editing", false);
          this.$set(r, "_editData", null);
        }
      }
    },
    handleDeleteRow(row) {
      this.$modal
        .confirm(`确认删除 ${row.bizDate} 「${row.subjectName}」这条流水吗？`)
        .then(() => delLedger(row.id))
        .then(() => {
          this.$modal.msgSuccess("删除成功");
          this.reloadAll();
        })
        .catch(() => {});
    },

    // ==================== 摘要自动联想 ====================
    querySubjectSuggestions(row, queryString, cb) {
      const type =
        row && row._editData ? row._editData.entryType : "SALE";
      let candidates = [];
      if (type === "SALE") {
        candidates = this.userList.map((u) => u.nickName).filter(Boolean);
      } else if (type === "TICKET_CLEAR") {
        candidates = this.customerList.map((c) => c.name).filter(Boolean);
      } else if (type === "CASH_OUT") {
        candidates = ["转王", "转开支", "车险", "工资", "房租", "油费"];
      } else if (type === "STOCK_IN") {
        candidates = ["入库", "绿壳", "采购入库"];
      } else if (type === "STOCK_ADJUST") {
        candidates = ["盘库", "烂蛋丢", "库存调整"];
      } else if (type === "TRANSFER") {
        candidates = ["现金转vx", "微信转现金"];
      } else {
        candidates = ["损蛋", "菜市场无票", "散卖收款"];
      }
      const q = (queryString || "").trim().toLowerCase();
      const matched = candidates
        .filter((name) => !q || name.toLowerCase().includes(q))
        .slice(0, 20)
        .map((value) => ({ value }));
      cb(matched);
    },
    getSubjectPlaceholder(type) {
      if (type === "SALE") return "员工姓名（如罗小龙）";
      if (type === "TICKET_CLEAR") return "商家名称（如鑫瑞福）";
      if (type === "CASH_OUT") return "转出事由（如转王）";
      if (type === "STOCK_IN") return "如：入库 / 绿壳";
      if (type === "STOCK_ADJUST") return "如：盘库 / 烂蛋丢";
      if (type === "TRANSFER") return "如：现金转vx";
      return "输入名称或摘要";
    },

    // ==================== 期初设置 & 月度结转 ====================
    openOpeningDialog() {
      this.openingForm = {
        cashAmount: this.openingCheck.openingCash || 0,
        wechatAmount: this.openingCheck.openingWechat || 0,
        ticketCount: this.openingCheck.openingTicket || 0,
        ticketAmount: this.openingCheck.openingTicketAmount || 0,
        stockChange: this.openingCheck.openingStock || 0,
        remark: "",
      };
      this.openingOpen = true;
    },
    submitOpening() {
      this.openingSaving = true;
      saveLedgerOpening({
        ledgerBook: this.ledgerBook,
        ledgerMonth: this.ledgerMonth,
        subjectName: "初始值",
        cashAmount: this.toNumber(this.openingForm.cashAmount),
        wechatAmount: this.toNumber(this.openingForm.wechatAmount),
        ticketCount: parseInt(this.openingForm.ticketCount, 10) || 0,
        ticketAmount: this.toNumber(this.openingForm.ticketAmount),
        stockChange: this.toNumber(this.openingForm.stockChange),
        remark: this.openingForm.remark || "",
      })
        .then(() => {
          this.$modal.msgSuccess("期初余额已更新");
          this.openingOpen = false;
          this.reloadAll();
        })
        .finally(() => {
          this.openingSaving = false;
        });
    },
    handleCarryOver() {
      this.$modal
        .confirm(
          `确认使用上月（${this.openingCheck.prevMonth}）期末结余覆盖本月（${this.ledgerMonth}）期初值吗？`
        )
        .then(() =>
          carryOverLedger({
            ledgerBook: this.ledgerBook,
            ledgerMonth: this.ledgerMonth,
          })
        )
        .then(() => {
          this.$modal.msgSuccess("已从上月期末结转期初余额");
          this.reloadAll();
        })
        .catch(() => {});
    },
    handleCarryOverFromDialog() {
      this.openingOpen = false;
      this.handleCarryOver();
    },

    // ==================== 导入 & 导出 Excel ====================
    openImportDialog() {
      this.importBook = this.ledgerBook || "宜宾";
      this.importOverwrite = true;
      this.importing = false;
      this.importOpen = true;
      this.$nextTick(() => {
        if (this.$refs.importUpload) {
          this.$refs.importUpload.clearFiles();
        }
      });
    },
    submitImportUpload() {
      if (
        !this.$refs.importUpload ||
        this.$refs.importUpload.uploadFiles.length === 0
      ) {
        this.$modal.msgWarning("请先选择要导入的 Excel 文件");
        return;
      }
      this.importing = true;
      this.$refs.importUpload.submit();
    },
    handleImportSuccess(response) {
      this.importing = false;
      if (response && response.code === 200) {
        const data = response.data || {};
        this.importOpen = false;
        if (data.ledgerBook) {
          this.ledgerBook = data.ledgerBook;
        }
        if (data.ledgerMonth) {
          this.ledgerMonth = data.ledgerMonth;
        }
        this.resetFilter(false);
        this.$modal.msgSuccess(
          `导入成功！已导入 ${data.ledgerBook || ""} ${
            data.ledgerMonth || ""
          } 共 ${data.importedCount || 0} 条记录`
        );
        this.reloadAll();
      } else {
        this.$modal.msgError(
          (response && response.msg) || "Excel 导入失败，请检查文件格式"
        );
      }
    },
    handleImportError() {
      this.importing = false;
      this.$modal.msgError("上传失败，请检查网络或文件大小");
    },
    handleImportExceed() {
      this.$modal.msgWarning("每次仅支持上传 1 个 Excel 文件");
    },
    handleExport() {
      this.download(
        "system/ledger/export",
        {
          ledgerBook: this.ledgerBook,
          ledgerMonth: this.ledgerMonth,
        },
        `${this.ledgerBook}_${this.ledgerMonth}_经营账本.xlsx`
      );
    },

    // ==================== 表格合计行 ====================
    getDetailSummary({ columns }) {
      const sub = this.subtotal || {};
      return columns.map((col, idx) => {
        if (idx === 0) return "总汇总";
        if (idx === 2) return `共 ${this.ledgerRows.length} 条`;
        const prop = col.property;
        if (prop === "cashWechatTotal") return this.formatNum(sub.cashWechatTotal);
        if (prop === "cashAmount") return this.formatNum(sub.cashAmount);
        if (prop === "wechatAmount") return this.formatNum(sub.wechatAmount);
        if (prop === "ticketCount") return sub.ticketCount || 0;
        if (prop === "ticketAmount") return this.formatNum(sub.ticketAmount);
        if (prop === "outWeight") return this.formatNum(sub.outWeight);
        if (prop === "inWeight") return this.formatNum(sub.inWeight);
        if (prop === "soldWeight") return this.formatNum(sub.soldWeight);
        if (prop === "weightError") return this.formatNum(sub.weightError);
        if (prop === "stockChange") return this.formatNum(sub.stockChange);
        if (prop === "damagedSoldWeight")
          return this.formatNum(sub.damagedSoldWeight);
        if (prop === "noCommissionWeight")
          return this.formatNum(sub.noCommissionWeight);
        if (prop === "purchaseBoxes") return sub.purchaseBoxes || 0;
        return "";
      });
    },
    getDailySummary({ columns }) {
      const mt = this.monthTotal || {};
      return columns.map((col, idx) => {
        if (idx === 0) return "当月合计/期末";
        const prop = col.property;
        if (prop === "issueTicket") return mt.issueTicket || 0;
        if (prop === "clearTicket") return mt.clearTicket || 0;
        if (prop === "issueTicketAmount")
          return this.formatNum(mt.issueTicketAmount);
        if (prop === "clearTicketAmount")
          return this.formatNum(mt.clearTicketAmount);
        if (prop === "ticketBalance") return mt.ticketBalance || 0;
        if (prop === "ticketAmountBalance")
          return this.formatNum(mt.ticketAmountBalance);
        if (prop === "businessReceive")
          return this.formatNum(mt.businessReceive);
        if (prop === "extraReceive") return this.formatNum(mt.extraReceive);
        if (prop === "dailyReceive") return this.formatNum(mt.dailyReceive);
        if (prop === "cashTransfer") return this.formatNum(mt.cashTransfer);
        if (prop === "netCashFlow") return this.formatNum(mt.netCashFlow);
        if (prop === "moneyBalance") return this.formatNum(mt.moneyBalance);
        if (prop === "cashBalance") return this.formatNum(mt.cashBalance);
        if (prop === "wechatBalance") return this.formatNum(mt.wechatBalance);
        if (prop === "soldWeight") return this.formatNum(mt.soldWeight);
        if (prop === "damagedSoldWeight")
          return this.formatNum(mt.damagedSoldWeight);
        if (prop === "weightError") return this.formatNum(mt.weightError);
        if (prop === "noCommissionWeight")
          return this.formatNum(mt.noCommissionWeight);
        if (prop === "stockBalance") return this.formatNum(mt.stockBalance);
        return "";
      });
    },

    // ==================== 格式化与样式辅助 ====================
    getEntryTypeLabel(type) {
      const found = this.entryTypeOptions.find((o) => o.value === type);
      return found ? found.label : type || "";
    },
    getEntryTypeTag(type) {
      const found = this.entryTypeOptions.find((o) => o.value === type);
      return found ? found.tag : "info";
    },
    toNumber(val) {
      if (val === null || val === undefined || val === "") return 0;
      const num = Number(val);
      return Number.isNaN(num) ? 0 : num;
    },
    round2(val) {
      return Math.round(val * 100) / 100;
    },
    numToInput(val) {
      const num = this.toNumber(val);
      return num === 0 ? "" : String(num);
    },
    formatNum(val) {
      const num = this.toNumber(val);
      return Number(num.toFixed(2)).toString();
    },
    formatNumOrBlank(val) {
      const num = this.toNumber(val);
      if (num === 0) return "";
      return Number(num.toFixed(2)).toString();
    },
    getMoneyClass(val) {
      const num = this.toNumber(val);
      if (num > 0) return "num-pos";
      if (num < 0) return "num-neg";
      return "";
    },
  },
};
</script>

<style scoped>
.ledger-page {
  padding-top: 12px;
}

.cash-bal-num {
  color: #e6a23c;
  font-weight: 500;
}

.wechat-bal-num {
  color: #07c160;
  font-weight: 500;
}

.ledger-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  margin-bottom: 14px;
  background: #ffffff;
  border: 1px solid #e6ebf5;
  border-radius: 8px;
}

.header-left {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px;
}

.page-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2d3d;
}

.header-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.control-label {
  font-size: 13px;
  color: #606266;
  margin-left: 4px;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 14px;
}

@media (max-width: 1200px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.kpi-card {
  background: #fff;
  border: 1px solid #e6ebf5;
  border-radius: 8px;
  padding: 12px 16px;
  border-left: 4px solid #409eff;
}

.kpi-money {
  border-left-color: #67c23a;
}

.kpi-ticket {
  border-left-color: #e6a23c;
}

.kpi-stock {
  border-left-color: #409eff;
}

.kpi-snapshot {
  border-left-color: #909399;
}

.kpi-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 6px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.snap-date {
  color: #409eff;
  font-weight: 600;
}

.kpi-value {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
  line-height: 1.25;
}

.kpi-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #606266;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.snap-metrics {
  font-size: 12px;
  color: #303133;
  line-height: 1.75;
}

.snap-muted,
.sub-muted {
  color: #909399;
  font-style: normal;
}

.snap-empty {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

.ledger-tabs {
  border-radius: 8px;
}

.tab-badge {
  margin-left: 4px;
}

.detail-filter-form {
  margin-bottom: 4px;
}

.quick-bar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  margin-bottom: 10px;
  background: #f8fafc;
  border: 1px solid #ebeef5;
  border-radius: 6px;
}

.quick-bar-left,
.quick-bar-right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.quick-label {
  font-size: 12px;
  color: #606266;
  font-weight: 600;
}

.edit-hint-tip {
  font-size: 12px;
  color: #909399;
  margin-left: 6px;
}

.opening-check-bar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  margin-bottom: 12px;
  background: #f8fafc;
  border: 1px solid #ebeef5;
  border-radius: 6px;
}

.opening-check-info {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  color: #303133;
}

.opening-check-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.excel-table ::v-deep .cell,
.daily-table ::v-deep .cell {
  padding-left: 5px;
  padding-right: 5px;
}

.excel-table ::v-deep .row-inline-new td {
  background-color: #f0f9eb !important;
}

.excel-table ::v-deep .row-inline-editing td {
  background-color: #ecf5ff !important;
}

.excel-table ::v-deep .row-opening td {
  background-color: #fdf6ec !important;
  font-weight: 600;
}

.excel-table ::v-deep .row-ticket-clear td,
.excel-table ::v-deep .row-ticket-clear td .cell,
.excel-table ::v-deep .row-ticket-clear td .subject-text,
.excel-table ::v-deep .row-ticket-clear td .num-pos,
.excel-table ::v-deep .row-ticket-clear td .num-neg,
.excel-table ::v-deep .row-ticket-clear td .num-warn {
  color: #e03131 !important;
}

.excel-table ::v-deep .row-ticket-clear td .el-tag {
  color: #e03131 !important;
  border-color: #ffa8a8 !important;
  background-color: #fff5f5 !important;
}

.subject-text {
  font-weight: 500;
}

.bold-num {
  font-weight: 600;
}

.num-pos {
  color: #2f9e44;
}

.num-neg {
  color: #e03131;
}

.num-warn {
  color: #d9480f;
  font-weight: 700;
}

.empty-day-text {
  color: #c0c4cc;
}
</style>
