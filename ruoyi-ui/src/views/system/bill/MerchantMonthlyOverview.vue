<template>
  <div class="merchant-monthly-overview" v-loading="loading">
    <!-- 顶部 4 项核心汇总 KPI -->
    <el-row :gutter="12" class="kpi-row">
      <el-col :xs="12" :sm="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-label">
            <span class="kpi-dot dot-primary"></span>
            <span>待结清总计（未交 + 待打款）</span>
          </div>
          <div class="kpi-value">{{ formatMoney(summary.unsettledAmount) }}</div>
          <div class="kpi-sub">
            {{ summary.unsettledCount || 0 }} 张票未结清 · 共 {{ summary.merchantCount || 0 }} 家商户
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-label">
            <span class="kpi-dot dot-danger"></span>
            <span>未交票（需催收/汇总交票）</span>
          </div>
          <div class="kpi-value text-danger">{{ formatMoney(summary.unsubmittedAmount) }}</div>
          <div class="kpi-sub">{{ summary.unsubmittedCount || 0 }} 张未交票</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-label">
            <span class="kpi-dot dot-warning"></span>
            <span>已交票 · 待打款（重点催款）</span>
          </div>
          <div class="kpi-value text-warning">{{ formatMoney(summary.unpaidAmount) }}</div>
          <div class="kpi-sub">{{ summary.unpaidCount || 0 }} 张已交待打款</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-label">
            <span class="kpi-dot dot-success"></span>
            <span>已打款结清</span>
          </div>
          <div class="kpi-value text-success">{{ formatMoney(summary.paidAmount) }}</div>
          <div class="kpi-sub">{{ summary.paidCount || 0 }} 张已收款</div>
        </div>
      </el-col>
    </el-row>

    <!-- 筛选 & 工具栏 -->
    <div class="filter-bar">
      <div class="filter-left">
        <el-input
          v-model="filters.customerName"
          placeholder="搜索商家名称 / 门店..."
          size="small"
          clearable
          prefix-icon="el-icon-search"
          class="filter-input"
          @keyup.enter.native="loadOverview"
          @clear="loadOverview"
        />
        <el-cascader
          v-model="regionCascaderVal"
          :options="areaOptions"
          :props="areaProps"
          placeholder="全部地区"
          clearable
          filterable
          size="small"
          class="filter-region"
          @change="handleRegionChange"
        />
        <el-select
          v-model="filters.monthRange"
          size="small"
          class="filter-range"
          @change="loadOverview"
        >
          <el-option
            :label="`全部有数据月份 (${allMonths.length}个月)`"
            value="all"
          />
          <el-option label="近 6 个月" value="recent6" />
          <el-option label="近 3 个月" value="recent3" />
          <el-option
            v-for="yr in availableYears"
            :key="yr"
            :label="`${yr} 全年`"
            :value="yr"
          />
        </el-select>

        <el-radio-group
          v-model="filters.statusFilter"
          size="small"
          @change="loadOverview"
        >
          <el-radio-button label="all">全部</el-radio-button>
          <el-radio-button label="unsubmitted">含未交票</el-radio-button>
          <el-radio-button label="unpaid">含待打款</el-radio-button>
          <el-radio-button label="paid">已结清</el-radio-button>
        </el-radio-group>
      </div>

      <div class="filter-right">
        <el-checkbox v-model="filters.onlyUnsettled" @change="loadOverview">
          仅看未结清商家
        </el-checkbox>
        <el-button
          type="primary"
          size="small"
          icon="el-icon-search"
          @click="loadOverview"
        >
          查询
        </el-button>
        <el-button
          size="small"
          icon="el-icon-refresh"
          @click="handleReset"
        >
          重置
        </el-button>
        <el-button
          type="warning"
          plain
          size="small"
          icon="el-icon-download"
          v-hasPermi="['system:bill:export']"
          @click="handleExport"
        >
          导出矩阵
        </el-button>
      </div>
    </div>

    <!-- 横向矩阵主表 -->
    <div class="matrix-panel">
      <div class="matrix-header-bar">
        <div class="matrix-hint">
          默认按 <strong>未结清金额降序</strong> 排列 · 月份按 <strong>最新在左</strong> 展开 · 点击任意月份格子查看明细并可快捷交票/确认打款
        </div>
        <div class="legend-group">
          <span class="legend-item"><i class="legend-dot dot-danger"></i>未交票</span>
          <span class="legend-item"><i class="legend-dot dot-warning"></i>已交·待打款</span>
          <span class="legend-item"><i class="legend-dot dot-info"></i>部分交/结</span>
          <span class="legend-item"><i class="legend-dot dot-success"></i>已打款</span>
        </div>
      </div>

      <div v-if="rows.length === 0 && !loading" class="empty-box">
        <el-empty description="暂无符合筛选条件的商家月度票据记录" :image-size="88" />
      </div>

      <div v-else class="matrix-scroll">
        <table class="matrix-table">
          <thead>
            <tr>
              <th class="sticky-col-1 col-merchant">商家名称 / 地区</th>
              <th class="sticky-col-2 sticky-shadow col-summary">未结清汇总</th>
              <th
                v-for="ym in months"
                :key="ym"
                class="col-month"
              >
                {{ formatMonthLabel(ym) }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.customerId">
              <td class="sticky-col-1 col-merchant">
                <div class="merchant-name" :title="row.customerName">
                  {{ row.customerName }}
                </div>
                <div class="merchant-meta">
                  <span class="region-tag">{{ row.regionName || "-" }}</span>
                  <span v-if="row.unsubmittedCount > 0" class="meta-danger">
                    未交{{ row.unsubmittedCount }}
                  </span>
                  <span v-if="row.unpaidCount > 0" class="meta-warning">
                    待付{{ row.unpaidCount }}
                  </span>
                </div>
              </td>
              <td class="sticky-col-2 sticky-shadow col-summary">
                <template v-if="Number(row.unsettledAmount) <= 0 && row.unsettledCount <= 0">
                  <span class="settled-pill">全部结清</span>
                </template>
                <template v-else>
                  <div class="unsettled-amt">{{ formatMoney(row.unsettledAmount) }}</div>
                  <div class="unsettled-cnt">{{ row.unsettledCount }} 张未结</div>
                </template>
              </td>
              <td
                v-for="ym in months"
                :key="ym"
                class="col-month-cell"
              >
                <template v-if="row.monthMap && row.monthMap[ym]">
                  <div
                    class="cell-card"
                    :class="[
                      'cell-' + row.monthMap[ym].cellKind,
                      isActiveCell(row.customerId, ym) ? 'cell-active' : ''
                    ]"
                    @click="openCellDrawer(row, ym)"
                  >
                    <div class="cell-top">
                      <span class="cell-count">{{ row.monthMap[ym].totalCount }}张</span>
                      <span class="cell-amount">{{ formatShortMoney(row.monthMap[ym].totalAmount) }}</span>
                    </div>
                    <div class="cell-bottom">
                      <span class="cell-badge" :class="'badge-' + row.monthMap[ym].cellKind">
                        {{ getCellBadge(row.monthMap[ym]) }}
                      </span>
                      <span class="cell-sub" :title="getCellSubLine(row.monthMap[ym])">
                        {{ getCellSubLine(row.monthMap[ym]) }}
                      </span>
                    </div>
                    <div
                      v-if="getCellProgress(row.monthMap[ym]) !== null"
                      class="cell-progress"
                    >
                      <div
                        class="cell-progress-fill"
                        :style="{ width: getCellProgress(row.monthMap[ym]) + '%' }"
                      ></div>
                    </div>
                  </div>
                </template>
                <span v-else class="cell-empty">—</span>
              </td>
            </tr>
          </tbody>
          <tfoot v-if="rows.length > 0">
            <tr class="matrix-total-row">
              <td class="sticky-col-1 col-merchant tfoot-cell">
                <div class="total-label">合计（共 {{ rows.length }} 家）</div>
                <div class="merchant-meta">
                  <span v-if="columnTotals.unsubmittedCount > 0" class="meta-danger">
                    未交{{ columnTotals.unsubmittedCount }}
                  </span>
                  <span v-if="columnTotals.unpaidCount > 0" class="meta-warning">
                    待付{{ columnTotals.unpaidCount }}
                  </span>
                  <span
                    v-if="columnTotals.unsubmittedCount === 0 && columnTotals.unpaidCount === 0"
                    class="meta-success"
                  >
                    已全部结清
                  </span>
                </div>
              </td>
              <td class="sticky-col-2 sticky-shadow col-summary tfoot-cell">
                <template v-if="columnTotals.unsettledAmount <= 0 && columnTotals.unsettledCount <= 0">
                  <span class="settled-pill">全部结清</span>
                </template>
                <template v-else>
                  <div class="unsettled-amt">{{ formatMoney(columnTotals.unsettledAmount) }}</div>
                  <div class="unsettled-cnt">{{ columnTotals.unsettledCount }} 张未结</div>
                </template>
              </td>
              <td
                v-for="ym in months"
                :key="'total-' + ym"
                class="col-month-cell tfoot-cell"
              >
                <template v-if="columnTotals.months[ym] && columnTotals.months[ym].totalCount > 0">
                  <div
                    class="total-cell-card"
                    :title="getMonthTotalTooltip(columnTotals.months[ym])"
                  >
                    <div class="total-cell-top">
                      <span class="total-cell-count">{{ columnTotals.months[ym].totalCount }}张</span>
                      <span class="total-cell-amount">{{ formatMoney(columnTotals.months[ym].totalAmount) }}</span>
                    </div>
                    <div class="total-cell-bottom">
                      <span class="total-cell-merchants">{{ columnTotals.months[ym].merchantCount }}家</span>
                      <span
                        v-if="columnTotals.months[ym].unsettledAmount > 0"
                        class="total-cell-unsettled"
                      >
                        未结 {{ formatShortMoney(columnTotals.months[ym].unsettledAmount) }}
                      </span>
                      <span v-else class="total-cell-paid">已全结</span>
                    </div>
                  </div>
                </template>
                <span v-else class="cell-empty">—</span>
              </td>
            </tr>
          </tfoot>
        </table>
      </div>
    </div>

    <!-- 右侧明细与快捷操作抽屉 -->
    <el-drawer
      :visible.sync="drawerOpen"
      :with-header="false"
      size="480px"
      append-to-body
      custom-class="merchant-month-drawer"
    >
      <div v-if="activeRow && activeCell" class="drawer-wrap">
        <div class="drawer-header">
          <div>
            <div class="drawer-title-line">
              <span class="drawer-title">{{ activeRow.customerName }}</span>
              <el-tag size="mini" type="info">{{ activeRow.regionName || "-" }}</el-tag>
            </div>
            <div class="drawer-subtitle">
              {{ formatMonthLabel(activeMonth) }} · 共 {{ activeCell.bills.length }} 笔登记 / {{ activeCell.totalCount }} 张票 · 合计 {{ formatMoney(activeCell.totalAmount) }}
            </div>
          </div>
          <el-button
            type="text"
            icon="el-icon-close"
            class="drawer-close-btn"
            @click="drawerOpen = false"
          />
        </div>

        <div class="drawer-summary">
          <div class="ds-item">
            <div class="ds-label">未交票</div>
            <div class="ds-val text-danger">
              {{ activeCell.unsubmittedCount }}张 / {{ formatShortMoney(activeCell.unsubmittedAmount) }}
            </div>
          </div>
          <div class="ds-item">
            <div class="ds-label">已交待打款</div>
            <div class="ds-val text-warning">
              {{ activeCell.unpaidCount }}张 / {{ formatShortMoney(activeCell.unpaidAmount) }}
            </div>
          </div>
          <div class="ds-item">
            <div class="ds-label">已打款</div>
            <div class="ds-val text-success">
              {{ activeCell.paidCount }}张 / {{ formatShortMoney(activeCell.paidAmount) }}
            </div>
          </div>
        </div>

        <div class="drawer-action-bar">
          <div class="action-date-row">
            <span class="action-date-label">操作日期：</span>
            <el-date-picker
              v-model="actionDate"
              type="date"
              size="mini"
              value-format="yyyy-MM-dd"
              :clearable="false"
              placeholder="选择交票/打款日期"
              style="width: 140px;"
            />
          </div>
          <div class="action-btn-row">
            <el-button
              v-if="unsubmittedBills.length > 0"
              type="warning"
              size="mini"
              icon="el-icon-document-checked"
              :loading="submitting"
              v-hasPermi="['system:bill:batchDeliver']"
              @click="handleBatchDeliverMonth"
            >
              一键全部交票 ({{ activeCell.unsubmittedCount }}张)
            </el-button>
            <el-button
              v-if="unpaidBills.length > 0"
              type="success"
              size="mini"
              icon="el-icon-circle-check"
              :loading="submitting"
              v-hasPermi="['system:bill:batchSettle']"
              @click="handleBatchPayMonth"
            >
              一键确认已打款 ({{ formatShortMoney(activeCell.unpaidAmount) }})
            </el-button>
            <el-button
              v-if="unpaidBills.length > 0"
              type="warning"
              plain
              size="mini"
              icon="el-icon-refresh-left"
              :loading="submitting"
              v-hasPermi="['system:bill:edit']"
              @click="handleBatchCancelDeliverMonth"
            >
              一键取消交票 ({{ activeCell.unpaidCount }}张)
            </el-button>
            <el-button
              v-if="paidBills.length > 0"
              type="danger"
              plain
              size="mini"
              icon="el-icon-refresh-left"
              :loading="submitting"
              v-hasPermi="['system:bill:batchSettle']"
              @click="handleBatchCancelPayMonth"
            >
              一键取消打款 ({{ formatShortMoney(activeCell.paidAmount) }})
            </el-button>
            <span
              v-if="unsubmittedBills.length === 0 && unpaidBills.length === 0"
              class="all-done-tip"
            >
              <i class="el-icon-success"></i> 该月票据已全部交票并完成打款
            </span>
          </div>
        </div>

        <div class="drawer-list">
          <div
            v-for="bill in activeCell.bills"
            :key="bill.receiptId || bill.id"
            class="bill-item-card"
          >
            <div class="bill-item-top">
              <div class="bill-item-left">
                <span class="bill-item-amt">
                  {{ bill.ticketCount || 1 }} 张 · {{ formatMoney(bill.amount) }}
                </span>
                <el-tag
                  size="mini"
                  :type="bill.status === 0 ? 'danger' : bill.status === 1 ? (Number(bill.paidAmount || 0) > 0 ? '' : 'warning') : 'success'"
                >
                  {{ bill.status === 0 ? "未交票" : bill.status === 1 ? (Number(bill.paidAmount || 0) > 0 ? "部分打款" : "已交·待打款") : "已打款" }}
                </el-tag>
              </div>
              <span class="bill-item-date">{{ formatDateStr(bill.date) }}</span>
            </div>

            <div class="bill-item-grid">
              <div>收据号：<span class="mono-text">{{ bill.receiptNo || "-" }}</span></div>
              <div>开票人：<span>{{ bill.invoiceUserName || "-" }}</span></div>
              <div>交票时间：<span>{{ bill.outTicketTime || "未交票" }}</span></div>
              <div>打款时间：<span>{{ bill.paidTime || "未打款" }}</span></div>
            </div>

            <div
              v-if="bill.status === 1 && Number(bill.paidAmount || 0) > 0"
              class="bill-partial-bar"
            >
              <div class="bill-partial-nums">
                <span>已打款：<b class="text-success">{{ formatMoney(bill.paidAmount) }}</b></span>
                <span>剩余待付：<b class="text-danger">{{ formatMoney(getBillRemainingAmount(bill)) }}</b></span>
              </div>
              <el-progress
                :percentage="getBillPaidPercent(bill)"
                :stroke-width="6"
                :show-text="false"
                color="#409eff"
              />
            </div>

            <div v-if="bill.remark" class="bill-item-remark">
              <div class="remark-title">备注记录：</div>
              <div class="remark-body">{{ bill.remark }}</div>
            </div>

            <div class="bill-item-ops">
              <el-button
                type="info"
                plain
                size="mini"
                icon="el-icon-edit-outline"
                :loading="submitting"
                v-hasPermi="['system:bill:edit']"
                @click="openRemarkDialog(bill)"
              >
                备注
              </el-button>
              <el-button
                v-if="bill.status === 0"
                type="warning"
                plain
                size="mini"
                :loading="submitting"
                v-hasPermi="['system:bill:batchDeliver']"
                @click="handleSingleDeliver(bill)"
              >
                标记已交票
              </el-button>
              <el-button
                v-if="bill.status === 1 && Number(bill.paidAmount || 0) <= 0"
                type="warning"
                plain
                size="mini"
                icon="el-icon-refresh-left"
                :loading="submitting"
                v-hasPermi="['system:bill:edit']"
                @click="handleSingleCancelDeliver(bill)"
              >
                取消交票
              </el-button>
              <el-button
                v-if="bill.status === 1 && Number(bill.paidAmount || 0) > 0"
                type="danger"
                plain
                size="mini"
                icon="el-icon-refresh-left"
                :loading="submitting"
                v-hasPermi="['system:bill:batchSettle']"
                @click="handleSingleCancelPay(bill)"
              >
                重置打款
              </el-button>
              <el-button
                v-if="bill.status === 1"
                type="primary"
                plain
                size="mini"
                icon="el-icon-coin"
                :loading="submitting"
                v-hasPermi="['system:bill:batchSettle']"
                @click="openPartialPayDialog(bill)"
              >
                部分打款
              </el-button>
              <el-button
                v-if="bill.status === 1"
                type="success"
                plain
                size="mini"
                :loading="submitting"
                v-hasPermi="['system:bill:batchSettle']"
                @click="handleSinglePay(bill)"
              >
                {{ Number(bill.paidAmount || 0) > 0 ? "结清尾款" : "确认已打款" }}
              </el-button>
              <el-button
                v-if="bill.status === 2"
                type="danger"
                plain
                size="mini"
                icon="el-icon-refresh-left"
                :loading="submitting"
                v-hasPermi="['system:bill:batchSettle']"
                @click="handleSingleCancelPay(bill)"
              >
                取消确认打款
              </el-button>
            </div>
          </div>
        </div>

        <div class="drawer-footer">
          <span class="footer-note">操作将同步更新「明细台账」与交票记录</span>
          <el-button size="small" @click="drawerOpen = false">关 闭</el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 部分打款登记弹窗 -->
    <el-dialog
      title="部分打款登记"
      :visible.sync="partialPayDialogOpen"
      width="440px"
      append-to-body
      :close-on-click-modal="false"
    >
      <div v-if="partialPayBillTarget" class="partial-dialog-summary">
        <div>票据总额：<b>{{ formatMoney(partialPayBillTarget.amount) }}</b></div>
        <div>累计已打：<b class="text-success">{{ formatMoney(partialPayBillTarget.paidAmount || 0) }}</b></div>
        <div>剩余待付：<b class="text-danger">{{ formatMoney(getBillRemainingAmount(partialPayBillTarget)) }}</b></div>
      </div>
      <el-form label-width="92px" size="small">
        <el-form-item label="本次打款金额" required>
          <el-input-number
            v-model="partialPayForm.paidAmount"
            :min="0.01"
            :max="partialPayBillTarget ? getBillRemainingAmount(partialPayBillTarget) : 9999999"
            :precision="2"
            :step="100"
            controls-position="right"
            style="width: 210px;"
          />
          <el-button
            v-if="partialPayBillTarget"
            type="text"
            size="mini"
            style="margin-left: 8px;"
            @click="partialPayForm.paidAmount = getBillRemainingAmount(partialPayBillTarget)"
          >
            填入余款
          </el-button>
        </el-form-item>
        <el-form-item label="打款日期">
          <el-date-picker
            v-model="partialPayForm.paidTime"
            type="date"
            value-format="yyyy-MM-dd"
            :clearable="false"
            style="width: 210px;"
          />
        </el-form-item>
        <el-form-item label="打款备注">
          <el-input
            v-model="partialPayForm.remark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="例如：微信先转500，余款下周结（会自动记入备注记录）"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button size="small" @click="partialPayDialogOpen = false">取 消</el-button>
        <el-button type="primary" size="small" :loading="submitting" @click="submitPartialPay">
          确认登记
        </el-button>
      </div>
    </el-dialog>

    <!-- 备注记录编辑弹窗 -->
    <el-dialog
      title="票据备注记录"
      :visible.sync="remarkDialogOpen"
      width="460px"
      append-to-body
      :close-on-click-modal="false"
    >
      <div v-if="remarkBillTarget" class="remark-dialog-head">
        <span>{{ remarkBillTarget.ticketCount || 1 }} 张 · {{ formatMoney(remarkBillTarget.amount) }}</span>
        <el-button type="text" size="mini" icon="el-icon-plus" @click="appendTodayToRemark">
          追加今日日期
        </el-button>
      </div>
      <el-input
        v-model="remarkForm.remark"
        type="textarea"
        :rows="6"
        maxlength="480"
        show-word-limit
        placeholder="记录对账说明、部分打款明细、催款跟进等备注信息"
      />
      <div slot="footer" class="dialog-footer">
        <el-button size="small" @click="remarkDialogOpen = false">取 消</el-button>
        <el-button type="primary" size="small" :loading="submitting" @click="submitRemark">
          保存备注
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  getMerchantMonthlyOverview,
  batchDeliver,
  cancelDeliver,
  quickPayBill,
  cancelPayBill,
  partialPayBill,
  updateBillRemark,
} from "@/api/system/bill";

export default {
  name: "MerchantMonthlyOverview",
  props: {
    areaOptions: {
      type: Array,
      default: () => [],
    },
    areaProps: {
      type: Object,
      default: () => ({
        value: "code",
        label: "name",
        children: "children",
        checkStrictly: true,
      }),
    },
  },
  data() {
    return {
      loading: false,
      submitting: false,
      regionCascaderVal: null,
      filters: {
        customerName: "",
        regionCode: "",
        monthRange: "all",
        statusFilter: "all",
        onlyUnsettled: false,
      },
      allMonths: [],
      months: [],
      summary: {
        unsettledAmount: 0,
        unsettledCount: 0,
        unsubmittedAmount: 0,
        unsubmittedCount: 0,
        unpaidAmount: 0,
        unpaidCount: 0,
        paidAmount: 0,
        paidCount: 0,
        merchantCount: 0,
      },
      rows: [],
      drawerOpen: false,
      activeCustomerId: null,
      activeMonth: null,
      actionDate: this.getTodayStr(),
      partialPayDialogOpen: false,
      partialPayBillTarget: null,
      partialPayForm: {
        paidAmount: undefined,
        paidTime: this.getTodayStr(),
        remark: "",
      },
      remarkDialogOpen: false,
      remarkBillTarget: null,
      remarkForm: {
        remark: "",
      },
    };
  },
  computed: {
    availableYears() {
      const years = new Set();
      (this.allMonths || []).forEach((ym) => {
        if (ym && ym.length >= 4) {
          years.add(ym.slice(0, 4));
        }
      });
      return Array.from(years).sort().reverse();
    },
    activeRow() {
      if (!this.activeCustomerId) return null;
      return (
        this.rows.find((r) => String(r.customerId) === String(this.activeCustomerId)) ||
        null
      );
    },
    activeCell() {
      if (!this.activeRow || !this.activeMonth || !this.activeRow.monthMap) {
        return null;
      }
      return this.activeRow.monthMap[this.activeMonth] || null;
    },
    unsubmittedBills() {
      if (!this.activeCell || !this.activeCell.bills) return [];
      return this.activeCell.bills.filter((b) => b.status === 0);
    },
    unpaidBills() {
      if (!this.activeCell || !this.activeCell.bills) return [];
      return this.activeCell.bills.filter((b) => b.status === 1);
    },
    paidBills() {
      if (!this.activeCell || !this.activeCell.bills) return [];
      return this.activeCell.bills.filter((b) => b.status === 2);
    },
    columnTotals() {
      const round2 = (n) => Math.round((Number(n) || 0) * 100) / 100;
      const result = {
        unsettledAmount: 0,
        unsettledCount: 0,
        unsubmittedCount: 0,
        unpaidCount: 0,
        months: {},
      };
      (this.months || []).forEach((ym) => {
        result.months[ym] = {
          totalCount: 0,
          totalAmount: 0,
          unsubmittedCount: 0,
          unsubmittedAmount: 0,
          unpaidCount: 0,
          unpaidAmount: 0,
          paidCount: 0,
          paidAmount: 0,
          unsettledCount: 0,
          unsettledAmount: 0,
          merchantCount: 0,
        };
      });
      (this.rows || []).forEach((row) => {
        result.unsettledAmount += Number(row.unsettledAmount || 0);
        result.unsettledCount += Number(row.unsettledCount || 0);
        result.unsubmittedCount += Number(row.unsubmittedCount || 0);
        result.unpaidCount += Number(row.unpaidCount || 0);
        const monthMap = row.monthMap || {};
        (this.months || []).forEach((ym) => {
          const cell = monthMap[ym];
          if (!cell) return;
          const m = result.months[ym];
          const tc = Number(cell.totalCount || 0);
          m.totalCount += tc;
          m.totalAmount += Number(cell.totalAmount || 0);
          m.unsubmittedCount += Number(cell.unsubmittedCount || 0);
          m.unsubmittedAmount += Number(cell.unsubmittedAmount || 0);
          m.unpaidCount += Number(cell.unpaidCount || 0);
          m.unpaidAmount += Number(cell.unpaidAmount || 0);
          m.paidCount += Number(cell.paidCount || 0);
          m.paidAmount += Number(cell.paidAmount || 0);
          if (tc > 0) {
            m.merchantCount += 1;
          }
        });
      });
      result.unsettledAmount = round2(result.unsettledAmount);
      Object.keys(result.months).forEach((ym) => {
        const m = result.months[ym];
        m.totalAmount = round2(m.totalAmount);
        m.unsubmittedAmount = round2(m.unsubmittedAmount);
        m.unpaidAmount = round2(m.unpaidAmount);
        m.paidAmount = round2(m.paidAmount);
        m.unsettledCount = m.unsubmittedCount + m.unpaidCount;
        m.unsettledAmount = round2(m.unsubmittedAmount + m.unpaidAmount);
      });
      return result;
    },
  },
  created() {
    this.loadOverview();
  },
  methods: {
    getTodayStr() {
      const d = new Date();
      const y = d.getFullYear();
      const m = String(d.getMonth() + 1).padStart(2, "0");
      const day = String(d.getDate()).padStart(2, "0");
      return `${y}-${m}-${day}`;
    },
    loadOverview() {
      this.loading = true;
      const params = {
        customerName: this.filters.customerName || undefined,
        regionCode: this.filters.regionCode || undefined,
        monthRange: this.filters.monthRange || "all",
        statusFilter: this.filters.statusFilter || "all",
        onlyUnsettled: this.filters.onlyUnsettled,
      };
      return getMerchantMonthlyOverview(params)
        .then((res) => {
          const data = (res && res.data) || {};
          this.allMonths = data.allMonths || [];
          this.months = data.months || [];
          this.summary = data.summary || this.summary;
          this.rows = data.rows || [];
          if (this.drawerOpen && (!this.activeRow || !this.activeCell)) {
            this.drawerOpen = false;
          }
        })
        .finally(() => {
          this.loading = false;
        });
    },
    handleRegionChange(val) {
      if (Array.isArray(val) && val.length > 0) {
        this.filters.regionCode = val[val.length - 1];
      } else {
        this.filters.regionCode = val || "";
      }
      this.loadOverview();
    },
    handleReset() {
      this.regionCascaderVal = null;
      this.filters = {
        customerName: "",
        regionCode: "",
        monthRange: "all",
        statusFilter: "all",
        onlyUnsettled: false,
      };
      this.loadOverview();
    },
    handleExport() {
      this.download(
        "system/bill/merchantMonthlyOverview/export",
        {
          customerName: this.filters.customerName || "",
          regionCode: this.filters.regionCode || "",
          monthRange: this.filters.monthRange || "all",
          statusFilter: this.filters.statusFilter || "all",
          onlyUnsettled: this.filters.onlyUnsettled,
        },
        `商家月度票据总览_${this.getTodayStr()}.xlsx`
      );
    },
    openCellDrawer(row, ym) {
      this.activeCustomerId = row.customerId;
      this.activeMonth = ym;
      this.actionDate = this.getTodayStr();
      this.drawerOpen = true;
    },
    isActiveCell(customerId, ym) {
      return (
        this.drawerOpen &&
        String(this.activeCustomerId) === String(customerId) &&
        this.activeMonth === ym
      );
    },
    handleSingleDeliver(bill) {
      const id = bill.id || bill.receiptId;
      const dateStr = this.actionDate || this.getTodayStr();
      this.$modal
        .confirm(`确认将该笔 ${bill.ticketCount || 1} 张票（${this.formatMoney(bill.amount)}）标记为已交票？交票日期：${dateStr}`)
        .then(() => this.execDeliver([id], dateStr))
        .catch(() => {});
    },
    handleBatchDeliverMonth() {
      const ids = this.unsubmittedBills.map((b) => b.id || b.receiptId);
      if (ids.length === 0) return;
      const dateStr = this.actionDate || this.getTodayStr();
      this.$modal
        .confirm(
          `确认将【${this.activeRow.customerName}】${this.formatMonthLabel(this.activeMonth)} 全部 ${this.activeCell.unsubmittedCount} 张未交票（${this.formatMoney(this.activeCell.unsubmittedAmount)}）一键交票？交票日期：${dateStr}`
        )
        .then(() => this.execDeliver(ids, dateStr))
        .catch(() => {});
    },
    execDeliver(ids, outTicketTime) {
      this.submitting = true;
      return batchDeliver({ ids, outTicketTime })
        .then((res) => {
          if (res && res.code === 200) {
            this.$modal.msgSuccess(`已交票（交票日期：${outTicketTime}）`);
            this.$emit("changed");
            return this.loadOverview();
          }
          this.$modal.msgError((res && res.msg) || "交票失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    handleSingleCancelDeliver(bill) {
      const id = bill.id || bill.receiptId;
      this.$modal
        .confirm(`确认取消该笔 ${bill.ticketCount || 1} 张票（${this.formatMoney(bill.amount)}）的交票状态？取消后将恢复为「未交票」并同步更新交票记录。`)
        .then(() => this.execCancelDeliver([id]))
        .catch(() => {});
    },
    handleBatchCancelDeliverMonth() {
      const ids = this.unpaidBills.map((b) => b.id || b.receiptId);
      if (ids.length === 0) return;
      this.$modal
        .confirm(
          `确认取消【${this.activeRow.customerName}】${this.formatMonthLabel(this.activeMonth)} 全部 ${this.activeCell.unpaidCount} 张待打款票据（${this.formatMoney(this.activeCell.unpaidAmount)}）的交票状态？取消后将恢复为「未交票」并同步更新交票记录。`
        )
        .then(() => this.execCancelDeliver(ids))
        .catch(() => {});
    },
    execCancelDeliver(ids) {
      this.submitting = true;
      return cancelDeliver({ ids })
        .then((res) => {
          if (res && res.code === 200) {
            this.$modal.msgSuccess((res && res.msg) || "已取消交票，恢复为未交票状态");
            this.$emit("changed");
            return this.loadOverview();
          }
          this.$modal.msgError((res && res.msg) || "取消交票失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    handleSinglePay(bill) {
      const id = bill.id || bill.receiptId;
      const dateStr = this.actionDate || this.getTodayStr();
      this.$modal
        .confirm(`确认该笔 ${bill.ticketCount || 1} 张票（${this.formatMoney(bill.amount)}）已打款？打款日期：${dateStr}`)
        .then(() => this.execQuickPay([id], dateStr))
        .catch(() => {});
    },
    handleBatchPayMonth() {
      const ids = this.unpaidBills.map((b) => b.id || b.receiptId);
      if (ids.length === 0) return;
      const dateStr = this.actionDate || this.getTodayStr();
      this.$modal
        .confirm(
          `确认【${this.activeRow.customerName}】${this.formatMonthLabel(this.activeMonth)} 全部 ${this.activeCell.unpaidCount} 张已交票（${this.formatMoney(this.activeCell.unpaidAmount)}）已打款结清？打款日期：${dateStr}`
        )
        .then(() => this.execQuickPay(ids, dateStr))
        .catch(() => {});
    },
    execQuickPay(ids, paidTime) {
      this.submitting = true;
      return quickPayBill({ ids, paidTime })
        .then((res) => {
          if (res && res.code === 200) {
            this.$modal.msgSuccess(`已确认打款（打款日期：${paidTime}）`);
            this.$emit("changed");
            return this.loadOverview();
          }
          this.$modal.msgError((res && res.msg) || "确认打款失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    handleSingleCancelPay(bill) {
      const id = bill.id || bill.receiptId;
      this.$modal
        .confirm(`确认取消该笔 ${bill.ticketCount || 1} 张票（${this.formatMoney(bill.amount)}）的打款状态？取消后将恢复为「已交·待打款」。`)
        .then(() => this.execCancelPay([id]))
        .catch(() => {});
    },
    handleBatchCancelPayMonth() {
      const ids = this.paidBills.map((b) => b.id || b.receiptId);
      if (ids.length === 0) return;
      this.$modal
        .confirm(
          `确认取消【${this.activeRow.customerName}】${this.formatMonthLabel(this.activeMonth)} 全部 ${this.activeCell.paidCount} 张已打款票据（${this.formatMoney(this.activeCell.paidAmount)}）的打款状态？取消后将恢复为「已交·待打款」。`
        )
        .then(() => this.execCancelPay(ids))
        .catch(() => {});
    },
    execCancelPay(ids) {
      this.submitting = true;
      return cancelPayBill({ ids })
        .then((res) => {
          if (res && res.code === 200) {
            this.$modal.msgSuccess((res && res.msg) || "已取消确认打款，恢复为待打款状态");
            this.$emit("changed");
            return this.loadOverview();
          }
          this.$modal.msgError((res && res.msg) || "取消确认打款失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    getBillRemainingAmount(bill) {
      const total = Number((bill && bill.amount) || 0);
      const paid = Number((bill && bill.paidAmount) || 0);
      return Math.max(0, Math.round((total - paid) * 100) / 100);
    },
    getBillPaidPercent(bill) {
      const total = Number((bill && bill.amount) || 0);
      const paid = Number((bill && bill.paidAmount) || 0);
      if (total <= 0) return 0;
      return Math.min(100, Math.max(0, Math.round((paid / total) * 100)));
    },
    openPartialPayDialog(bill) {
      this.partialPayBillTarget = bill;
      this.partialPayForm = {
        paidAmount: undefined,
        paidTime: this.actionDate || this.getTodayStr(),
        remark: "",
      };
      this.partialPayDialogOpen = true;
    },
    submitPartialPay() {
      if (!this.partialPayBillTarget) return;
      const amt = Number(this.partialPayForm.paidAmount || 0);
      const remain = this.getBillRemainingAmount(this.partialPayBillTarget);
      if (amt <= 0) {
        this.$modal.msgWarning("请输入大于 0 的本次打款金额");
        return;
      }
      if (amt > remain) {
        this.$modal.msgWarning(`本次打款金额不能超过剩余待付金额（${this.formatMoney(remain)}）`);
        return;
      }
      const id = this.partialPayBillTarget.id || this.partialPayBillTarget.receiptId;
      this.submitting = true;
      partialPayBill({
        ids: [id],
        paidAmount: amt,
        paidTime: this.partialPayForm.paidTime || this.getTodayStr(),
        remark: this.partialPayForm.remark || "",
      })
        .then((res) => {
          if (res && res.code === 200) {
            this.$modal.msgSuccess((res && res.msg) || "部分打款登记成功");
            this.partialPayDialogOpen = false;
            this.$emit("changed");
            return this.loadOverview();
          }
          this.$modal.msgError((res && res.msg) || "部分打款登记失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    openRemarkDialog(bill) {
      this.remarkBillTarget = bill;
      this.remarkForm = {
        remark: (bill && bill.remark) || "",
      };
      this.remarkDialogOpen = true;
    },
    appendTodayToRemark() {
      const prefix = `${this.getTodayStr()} `;
      this.remarkForm.remark = this.remarkForm.remark
        ? `${this.remarkForm.remark.trimEnd()}\n${prefix}`
        : prefix;
    },
    submitRemark() {
      if (!this.remarkBillTarget) return;
      const id = this.remarkBillTarget.id || this.remarkBillTarget.receiptId;
      this.submitting = true;
      updateBillRemark({
        ids: [id],
        remark: this.remarkForm.remark || "",
      })
        .then((res) => {
          if (res && res.code === 200) {
            this.$modal.msgSuccess("备注已保存");
            this.remarkDialogOpen = false;
            this.$emit("changed");
            return this.loadOverview();
          }
          this.$modal.msgError((res && res.msg) || "保存备注失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    formatMonthLabel(ym) {
      if (!ym || ym.indexOf("-") === -1) return ym || "";
      const [y, m] = ym.split("-");
      return `${y}年${parseInt(m, 10)}月`;
    },
    formatDateStr(val) {
      if (!val) return "-";
      return String(val).slice(0, 10);
    },
    shortDate(val) {
      if (!val) return "";
      const s = String(val);
      return s.length >= 10 ? s.slice(5, 10) : s;
    },
    formatMoney(val) {
      const n = Number(val || 0);
      return (
        "¥" +
        n.toLocaleString("zh-CN", {
          minimumFractionDigits: 2,
          maximumFractionDigits: 2,
        })
      );
    },
    formatShortMoney(val) {
      const n = Number(val || 0);
      return (
        "¥" +
        (n % 1 === 0
          ? n.toLocaleString("zh-CN")
          : n.toLocaleString("zh-CN", {
              minimumFractionDigits: 1,
              maximumFractionDigits: 2,
            }))
      );
    },
    getCellBadge(cell) {
      if (cell.cellKind === "unsubmitted") return "未交票";
      if (cell.cellKind === "unpaid") return "待打款";
      if (cell.cellKind === "paid") return "已打款";
      if (cell.cellKind === "partial_sub") {
        const subCnt = (cell.unpaidCount || 0) + (cell.paidCount || 0);
        return `已交 ${subCnt}/${cell.totalCount}`;
      }
      if (!cell.paidCount && Number(cell.paidAmount || 0) > 0) {
        return "部分打款";
      }
      return `已结 ${cell.paidCount || 0}/${cell.totalCount}`;
    },
    getCellSubLine(cell) {
      if (cell.cellKind === "unsubmitted") return "待交票";
      if (cell.cellKind === "unpaid") {
        return cell.latestOutTime
          ? `交 ${this.shortDate(cell.latestOutTime)}${cell.multiOut ? "+" : ""}`
          : "已交票";
      }
      if (cell.cellKind === "paid") {
        const outTxt = cell.latestOutTime ? `交${this.shortDate(cell.latestOutTime)}` : "";
        const paidTxt = cell.latestPaidTime ? `结${this.shortDate(cell.latestPaidTime)}` : "";
        return [outTxt, paidTxt].filter(Boolean).join(" · ") || "已结清";
      }
      if (cell.cellKind === "partial_sub") {
        const outTxt = cell.latestOutTime ? `交${this.shortDate(cell.latestOutTime)} · ` : "";
        return `${outTxt}尚缺${cell.unsubmittedCount}张`;
      }
      const outTxt = cell.latestOutTime ? `交${this.shortDate(cell.latestOutTime)} · ` : "";
      return `${outTxt}待付${this.formatShortMoney(cell.unpaidAmount)}`;
    },
    getCellProgress(cell) {
      if (!cell || !cell.totalCount) return null;
      if (cell.cellKind === "partial_sub") {
        const subCnt = (cell.unpaidCount || 0) + (cell.paidCount || 0);
        return Math.round((subCnt / cell.totalCount) * 100);
      }
      if (cell.cellKind === "partial_pay") {
        if (Number(cell.totalAmount || 0) > 0 && Number(cell.paidAmount || 0) > 0) {
          return Math.min(100, Math.round((Number(cell.paidAmount) / Number(cell.totalAmount)) * 100));
        }
        return Math.round(((cell.paidCount || 0) / cell.totalCount) * 100);
      }
      return null;
    },
    getMonthTotalTooltip(m) {
      if (!m) return "";
      return `合计 ${m.totalCount}张 / ${this.formatMoney(m.totalAmount)}（未交 ${m.unsubmittedCount}张/${this.formatShortMoney(m.unsubmittedAmount)}，待付 ${m.unpaidCount}张/${this.formatShortMoney(m.unpaidAmount)}，已结 ${m.paidCount}张/${this.formatShortMoney(m.paidAmount)}）`;
    },
  },
};
</script>

<style scoped>
.merchant-monthly-overview {
  padding-top: 4px;
}

.kpi-row {
  margin-bottom: 12px;
}

.kpi-card {
  background: #ffffff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 14px 16px;
  transition: box-shadow 0.2s;
}

.kpi-card:hover {
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}

.kpi-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #606266;
}

.kpi-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.dot-primary { background: #409eff; }
.dot-danger { background: #f56c6c; }
.dot-warning { background: #e6a23c; }
.dot-info { background: #0ea5e9; }
.dot-success { background: #67c23a; }

.kpi-value {
  margin-top: 8px;
  font-size: 22px;
  font-weight: 700;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.kpi-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}

.text-danger { color: #f56c6c; }
.text-warning { color: #e6a23c; }
.text-success { color: #67c23a; }

.filter-bar {
  background: #ffffff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px 14px;
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.filter-left,
.filter-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.filter-input {
  width: 200px;
}

.filter-region {
  width: 150px;
}

.filter-range {
  width: 175px;
}

.matrix-panel {
  background: #ffffff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
}

.matrix-header-bar {
  padding: 10px 16px;
  border-bottom: 1px solid #ebeef5;
  background: #fafafa;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 12px;
  color: #606266;
}

.legend-group {
  display: flex;
  align-items: center;
  gap: 14px;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: #606266;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 2px;
  display: inline-block;
}

.empty-box {
  padding: 36px 0;
}

.matrix-scroll {
  width: 100%;
  overflow-x: auto;
  max-height: calc(100vh - 340px);
  min-height: 360px;
  overflow-y: auto;
}

.matrix-table {
  width: 100%;
  border-collapse: separate;
  border-spacing: 0;
}

.matrix-table th {
  position: sticky;
  top: 0;
  z-index: 10;
  background: #f5f7fa;
  color: #303133;
  font-size: 13px;
  font-weight: 600;
  padding: 11px 10px;
  border-bottom: 1px solid #ebeef5;
  white-space: nowrap;
}

.matrix-table td {
  padding: 8px 8px;
  border-bottom: 1px solid #f0f2f5;
  background: #ffffff;
  vertical-align: middle;
}

.matrix-table tbody tr:hover td {
  background: #f9fbff;
}

.sticky-col-1 {
  position: sticky;
  left: 0;
  z-index: 15;
}

.sticky-col-2 {
  position: sticky;
  left: 196px;
  z-index: 15;
}

.matrix-table thead th.sticky-col-1,
.matrix-table thead th.sticky-col-2 {
  z-index: 25;
}

.matrix-table tfoot td.tfoot-cell {
  position: sticky;
  bottom: 0;
  z-index: 12;
  background: #f5f7fa;
  border-top: 2px solid #dcdfe6;
  border-bottom: none;
  padding: 9px 8px;
}

.matrix-table tfoot td.sticky-col-1,
.matrix-table tfoot td.sticky-col-2 {
  z-index: 22;
  background: #f5f7fa;
}

.total-label {
  font-size: 13px;
  font-weight: 700;
  color: #303133;
}

.meta-success {
  color: #67c23a;
}

.total-cell-card {
  border-radius: 6px;
  padding: 6px 9px;
  background: #ffffff;
  border: 1px solid #dcdfe6;
  text-align: left;
}

.total-cell-top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px;
}

.total-cell-count {
  font-size: 12px;
  font-weight: 600;
  color: #606266;
}

.total-cell-amount {
  font-size: 13px;
  font-weight: 700;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.total-cell-bottom {
  margin-top: 4px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
  font-size: 11px;
}

.total-cell-merchants {
  color: #909399;
}

.total-cell-unsettled {
  color: #e6a23c;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.total-cell-paid {
  color: #67c23a;
  font-weight: 600;
}

.col-merchant {
  min-width: 196px;
  width: 196px;
  max-width: 196px;
  padding-left: 14px !important;
  text-align: left;
}

.col-summary {
  min-width: 132px;
  width: 132px;
  max-width: 132px;
  border-right: 1px solid #ebeef5;
  text-align: left;
  padding-left: 12px !important;
}

.sticky-shadow {
  box-shadow: 4px 0 8px -4px rgba(0, 0, 0, 0.08);
}

.col-month {
  min-width: 168px;
  text-align: center;
}

.col-month-cell {
  min-width: 168px;
  text-align: center;
}

.merchant-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.merchant-meta {
  margin-top: 4px;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
}

.region-tag {
  padding: 1px 6px;
  border-radius: 3px;
  background: #f0f2f5;
  color: #606266;
}

.meta-danger {
  color: #f56c6c;
}

.meta-warning {
  color: #e6a23c;
}

.unsettled-amt {
  font-size: 13px;
  font-weight: 700;
  color: #f56c6c;
  font-variant-numeric: tabular-nums;
}

.unsettled-cnt {
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
}

.settled-pill {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  background: #f0f9eb;
  color: #67c23a;
  font-size: 12px;
  font-weight: 500;
}

.cell-empty {
  color: #dcdfe6;
  font-size: 13px;
}

.cell-card {
  text-align: left;
  border-radius: 6px;
  border: 1px solid transparent;
  padding: 7px 9px;
  cursor: pointer;
  transition: transform 0.12s ease, box-shadow 0.12s ease, border-color 0.12s ease;
}

.cell-card:hover {
  transform: translateY(-1px);
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.08);
}

.cell-active {
  box-shadow: 0 0 0 2px #409eff !important;
}

.cell-unsubmitted {
  background: #fef0f0;
  border-color: #fbc4c4;
}
.cell-unsubmitted:hover {
  border-color: #f56c6c;
}

.cell-unpaid {
  background: #fdf6ec;
  border-color: #f5dab1;
}
.cell-unpaid:hover {
  border-color: #e6a23c;
}

.cell-paid {
  background: #f0f9eb;
  border-color: #c2e7b0;
}
.cell-paid:hover {
  border-color: #67c23a;
}

.cell-partial_sub,
.cell-partial_pay {
  background: #ecf5ff;
  border-color: #b3d8ff;
}
.cell-partial_sub:hover,
.cell-partial_pay:hover {
  border-color: #409eff;
}

.cell-top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px;
}

.cell-count {
  font-size: 13px;
  font-weight: 700;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.cell-amount {
  font-size: 12px;
  font-weight: 600;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.cell-bottom {
  margin-top: 5px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
}

.cell-badge {
  padding: 2px 5px;
  border-radius: 3px;
  font-size: 11px;
  line-height: 1;
  color: #ffffff;
  font-weight: 500;
  white-space: nowrap;
}

.badge-unsubmitted { background: #f56c6c; }
.badge-unpaid { background: #e6a23c; }
.badge-paid { background: #67c23a; }
.badge-partial_sub,
.badge-partial_pay { background: #409eff; }

.cell-sub {
  font-size: 11px;
  color: #606266;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-variant-numeric: tabular-nums;
}

.cell-progress {
  margin-top: 5px;
  height: 4px;
  border-radius: 2px;
  background: rgba(64, 158, 255, 0.2);
  overflow: hidden;
}

.cell-progress-fill {
  height: 100%;
  background: #409eff;
  border-radius: 2px;
}

/* 抽屉样式 */
.drawer-wrap {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #ffffff;
}

.drawer-header {
  padding: 16px 20px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.drawer-title-line {
  display: flex;
  align-items: center;
  gap: 8px;
}

.drawer-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.drawer-subtitle {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.drawer-close-btn {
  padding: 4px;
  font-size: 18px;
  color: #909399;
}

.drawer-summary {
  padding: 12px 20px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  text-align: center;
}

.ds-label {
  font-size: 12px;
  color: #909399;
}

.ds-val {
  margin-top: 4px;
  font-size: 13px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.drawer-action-bar {
  padding: 12px 20px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.action-date-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #606266;
}

.action-btn-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.all-done-tip {
  font-size: 12px;
  color: #67c23a;
  font-weight: 500;
}

.drawer-list {
  flex: 1;
  overflow-y: auto;
  padding: 14px 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.bill-item-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px 14px;
  background: #fafafa;
}

.bill-item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.bill-item-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.bill-item-amt {
  font-size: 13px;
  font-weight: 700;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.bill-item-date {
  font-size: 12px;
  color: #909399;
  font-variant-numeric: tabular-nums;
}

.bill-item-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 6px 10px;
  font-size: 12px;
  color: #909399;
}

.bill-item-grid span {
  color: #303133;
}

.mono-text {
  font-family: Consolas, Monaco, monospace;
  font-size: 11px;
  word-break: break-all;
}

.bill-item-remark {
  margin-top: 8px;
  padding: 6px 8px;
  background: #f5f7fa;
  border-radius: 4px;
  border-top: 1px dashed #e4e7ed;
  font-size: 12px;
  color: #606266;
}

.remark-title {
  font-weight: 600;
  color: #606266;
  margin-bottom: 2px;
}

.remark-body {
  white-space: pre-line;
  line-height: 1.5;
  word-break: break-all;
}

.bill-partial-bar {
  margin-top: 8px;
  padding: 6px 8px;
  border-radius: 4px;
  background: #f0f7ff;
  border: 1px solid #d9ecff;
}

.bill-partial-nums {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #606266;
  margin-bottom: 4px;
}

.partial-dialog-summary {
  display: flex;
  justify-content: space-between;
  padding: 10px 12px;
  margin-bottom: 14px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
  color: #606266;
}

.remark-dialog-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.bill-item-ops {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.drawer-footer {
  padding: 12px 20px;
  border-top: 1px solid #ebeef5;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.footer-note {
  font-size: 12px;
  color: #909399;
}
</style>
