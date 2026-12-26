<template>
  <div class="app-container statistics-center">
    <section class="page-head">
      <div>
        <p class="eyebrow">统计中心</p>
        <h1>本月经营总览</h1>
        <p class="page-tip">经营分析数据取自月度经营账本（默认展示本月），可切到按天、按月、按商家查看。</p>
      </div>
      <div class="head-actions">
        <el-select
          v-model="ledgerBook"
          size="small"
          style="width: 110px"
          @change="reloadDashboard"
        >
          <el-option
            v-for="book in ledgerBooks"
            :key="book"
            :label="book"
            :value="book"
          />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          align="right"
          unlink-panels
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          format="yyyy-MM-dd"
          value-format="yyyy-MM-dd"
          style="width: 280px"
          @change="reloadDashboard"
        />
        <el-button
          icon="el-icon-refresh"
          :loading="loading"
          @click="reloadDashboard"
        >
          刷新
        </el-button>
      </div>
    </section>

    <section class="card-grid" v-loading="loading">
      <div
        v-for="card in overviewCards"
        :key="card.key"
        class="metric-card"
        :class="card.className"
      >
        <div class="metric-title">{{ card.title }}</div>
        <div class="metric-value">{{ card.value }}</div>
        <div class="metric-foot">{{ card.foot }}</div>
      </div>
    </section>

    <section class="trend-grid" v-loading="loading">
      <div
        v-for="card in trendCards"
        :key="card.key"
        class="trend-card"
        :class="card.className"
      >
        <div class="trend-title">{{ card.title }}</div>
        <div class="trend-value">{{ card.value }}</div>
        <div class="trend-sub">{{ card.changeText }}</div>
        <div class="trend-base">上期 {{ card.previousText }}</div>
      </div>
    </section>

    <el-tabs v-model="activeTab" class="data-tabs">
      <el-tab-pane label="总览" name="overview">
        <div class="overview-panel">
          <div class="overview-block">
            <div class="block-title">本期重点</div>
            <div class="overview-note">
              本期收入、已收、票据、票据金额、卖出斤两、损耗斤两都已经汇总好了。
            </div>
            <div class="summary-pills">
              <span>收入 {{ formatMoney(currentMetrics.totalIncome) }} 元</span>
              <span>已收 {{ formatMoney(currentMetrics.usableIncome) }} 元</span>
              <span>票据金额 {{ formatMoney(currentMetrics.unreceivedMoney) }} 元</span>
              <span>卖出 {{ formatWeight(currentMetrics.soldWeight) }} 斤</span>
              <span>损耗 {{ formatWeight(currentMetrics.lossWeight) }} 斤</span>
            </div>
          </div>
          <div class="overview-block">
            <div class="block-title">结算提醒</div>
            <div class="overview-note">
              已交票但商家还没打款 {{ formatNumber(billPaybackMetrics.submittedUnpaidTicket) }} 张，
              金额 {{ formatMoney(billPaybackMetrics.submittedUnpaidMoney) }} 元，可在下方票据回款模块查看具体记录。
            </div>
            <div class="summary-pills">
              <span>未收款票据 {{ formatNumber(billPaybackMetrics.unsettledTicketCount) }} 张</span>
              <span>未收款金额 {{ formatMoney(billPaybackMetrics.unsettledMoney) }} 元</span>
              <span>已交票未打款 {{ formatNumber(billPaybackMetrics.submittedUnpaidTicket) }} 张</span>
              <span>已交票未打款金额 {{ formatMoney(billPaybackMetrics.submittedUnpaidMoney) }} 元</span>
            </div>
          </div>
        </div>

        <section class="ticket-payback-panel" v-loading="loading">
          <div class="chart-head">
            <div>
              <div class="block-title">票据回款</div>
              <div class="overview-note">
                全部票据数据的总盘子，以及已交票但商家还没打款的重点记录。
              </div>
            </div>
          </div>
          <div class="ticket-payback-grid">
            <div
              v-for="card in ticketPaybackCards"
              :key="card.key"
              class="metric-card"
              :class="card.className"
            >
              <div class="metric-title">{{ card.title }}</div>
              <div class="metric-value">{{ card.value }}</div>
              <div class="metric-foot">{{ card.foot }}</div>
            </div>
          </div>

          <el-table
            :data="submittedUnpaidPageRows"
            row-key="key"
            size="small"
            border
            class="submitted-unpaid-table"
            empty-text="暂无已交票但商家未打款记录"
            @row-click="goSubmittedUnpaidRecord"
          >
            <el-table-column label="商家名称" prop="customerName" min-width="180" show-overflow-tooltip />
            <el-table-column label="交票时间" prop="outTicketTime" width="130" align="center" />
            <el-table-column label="票据数量" prop="ticketCount" width="110" align="center" />
            <el-table-column label="金额" prop="amount" width="140" align="right">
              <template slot-scope="scope">¥{{ formatMoney(scope.row.amount) }}</template>
            </el-table-column>
          </el-table>

          <pagination
            v-show="submittedUnpaidTotal > 0"
            :total="submittedUnpaidTotal"
            :page.sync="submittedUnpaidQuery.pageNum"
            :limit.sync="submittedUnpaidQuery.pageSize"
            :page-sizes="[5, 10, 20]"
            :auto-scroll="false"
          />
        </section>

        <section class="monthly-chart-panel" v-loading="loading">
          <div class="chart-head">
            <div>
              <div class="block-title">月度流水与卖出斤两</div>
              <div class="overview-note">按月份对比收入流水和卖出斤两，方便看经营趋势。</div>
            </div>
          </div>
          <div ref="monthlyTrendChart" class="monthly-chart"></div>
        </section>
      </el-tab-pane>

      <el-tab-pane label="按天" name="day">
        <el-table
          :data="dailyRows"
          v-loading="loading"
          size="small"
          border
          empty-text="暂无按天数据"
        >
          <el-table-column label="日期" prop="day" width="110" />
          <el-table-column label="收入" prop="totalIncome" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.totalIncome) }}</template>
          </el-table-column>
          <el-table-column label="已收" prop="usableIncome" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.usableIncome) }}</template>
          </el-table-column>
          <el-table-column label="票据金额" prop="unreceivedMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unreceivedMoney) }}</template>
          </el-table-column>
          <el-table-column label="未打款总额" prop="unsettledMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unsettledMoney) }}</template>
          </el-table-column>
          <el-table-column label="票据" prop="ticketCount" width="90" align="center" />
          <el-table-column label="已结算票数" prop="settledTicketCount" width="100" align="center" />
          <el-table-column label="已结算金额" prop="settledMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.settledMoney) }}</template>
          </el-table-column>
          <el-table-column label="卖出斤两" prop="soldWeight" width="110" align="right">
            <template slot-scope="scope">{{ formatWeight(scope.row.soldWeight) }}</template>
          </el-table-column>
          <el-table-column label="损耗斤两" prop="lossWeight" width="110" align="right">
            <template slot-scope="scope">{{ formatWeight(scope.row.lossWeight) }}</template>
          </el-table-column>
          <el-table-column label="已交票未打款" prop="submittedUnpaidMoney" width="130" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.submittedUnpaidMoney) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="按月" name="month">
        <el-table
          :data="monthlyRows"
          v-loading="loading"
          size="small"
          border
          empty-text="暂无按月数据"
        >
          <el-table-column label="月份" prop="month" width="100" />
          <el-table-column label="收入" prop="totalIncome" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.totalIncome) }}</template>
          </el-table-column>
          <el-table-column label="已收" prop="usableIncome" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.usableIncome) }}</template>
          </el-table-column>
          <el-table-column label="票据金额" prop="unreceivedMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unreceivedMoney) }}</template>
          </el-table-column>
          <el-table-column label="未打款总额" prop="unsettledMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unsettledMoney) }}</template>
          </el-table-column>
          <el-table-column label="票据" prop="ticketCount" width="90" align="center" />
          <el-table-column label="已结算票数" prop="settledTicketCount" width="100" align="center" />
          <el-table-column label="已结算金额" prop="settledMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.settledMoney) }}</template>
          </el-table-column>
          <el-table-column label="卖出斤两" prop="soldWeight" width="110" align="right">
            <template slot-scope="scope">{{ formatWeight(scope.row.soldWeight) }}</template>
          </el-table-column>
          <el-table-column label="损耗斤两" prop="lossWeight" width="110" align="right">
            <template slot-scope="scope">{{ formatWeight(scope.row.lossWeight) }}</template>
          </el-table-column>
          <el-table-column label="已交票未打款" prop="submittedUnpaidMoney" width="130" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.submittedUnpaidMoney) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="按商家" name="merchant">
        <el-row :gutter="16" class="merchant-summary-row">
          <el-col :xs="12" :sm="8" :md="4">
            <div class="merchant-stat">
              <div class="merchant-stat-title">总消费</div>
              <div class="merchant-stat-value">¥{{ formatMoney(merchantTotals.totalMoney) }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="8" :md="4">
            <div class="merchant-stat">
              <div class="merchant-stat-title">已结算</div>
              <div class="merchant-stat-value">¥{{ formatMoney(merchantTotals.settledMoney) }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="8" :md="4">
            <div class="merchant-stat">
              <div class="merchant-stat-title">未结算</div>
              <div class="merchant-stat-value">¥{{ formatMoney(merchantTotals.unsettledMoney) }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="8" :md="4">
            <div class="merchant-stat">
              <div class="merchant-stat-title">总票数</div>
              <div class="merchant-stat-value">{{ formatNumber(merchantTotals.totalTicket) }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="8" :md="4">
            <div class="merchant-stat">
              <div class="merchant-stat-title">已结算票数</div>
              <div class="merchant-stat-value">{{ formatNumber(merchantTotals.settledTicket) }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="8" :md="4">
            <div class="merchant-stat">
              <div class="merchant-stat-title">未结算票数</div>
              <div class="merchant-stat-value">{{ formatNumber(merchantTotals.unsettledTicket) }}</div>
            </div>
          </el-col>
        </el-row>

        <el-form :model="merchantQuery" inline size="small" class="merchant-search">
          <el-form-item label="商家名称">
            <el-input
              v-model="merchantQuery.name"
              placeholder="请输入商家名称"
              clearable
              @keyup.enter.native="handleMerchantQuery"
            />
          </el-form-item>
          <el-form-item label="地区">
            <el-cascader
              v-model="merchantRegionPath"
              :options="areaOptions"
              :props="areaProps"
              placeholder="请选择地区"
              clearable
              filterable
              @change="handleRegionChange"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="handleMerchantQuery">搜索</el-button>
            <el-button icon="el-icon-refresh" @click="resetMerchantQuery">重置</el-button>
            <el-button
              type="warning"
              icon="el-icon-download"
              @click="handleMerchantExport"
              v-hasPermi="['system:customer:statistics:export']"
            >
              导出
            </el-button>
          </el-form-item>
        </el-form>

        <el-table
          v-loading="merchantLoading"
          :data="merchantRows"
          @sort-change="handleMerchantSort"
          :default-sort="{ prop: merchantQuery.orderColumn, order: merchantQuery.isAsc === 'asc' ? 'ascending' : 'descending' }"
        >
          <el-table-column label="商家ID" prop="customerId" width="160" align="center" />
          <el-table-column label="商家名称" prop="customerName" min-width="180" />
          <el-table-column label="总消费" prop="totalMoney" sortable="custom" width="130" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.totalMoney) }}</template>
          </el-table-column>
          <el-table-column label="未结算" prop="unsettledMoney" sortable="custom" width="130" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unsettledMoney) }}</template>
          </el-table-column>
          <el-table-column label="已结算" prop="settledMoney" sortable="custom" width="130" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.settledMoney) }}</template>
          </el-table-column>
          <el-table-column label="总票数" prop="totalTicket" sortable="custom" width="100" align="center" />
          <el-table-column label="未结算票数" prop="unsettledTicket" sortable="custom" width="110" align="center" />
          <el-table-column label="已结算票数" prop="settledTicket" sortable="custom" width="110" align="center" />
          <el-table-column label="地区" prop="regionName" width="120" align="center" />
          <el-table-column label="状态" prop="statusName" width="100" align="center">
            <template slot-scope="scope">
              <el-tag :type="getStatusType(scope.row.status)">
                {{ scope.row.statusName || "-" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" icon="el-icon-view" @click="handleMerchantView(scope.row)">
                查看
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination
          v-show="merchantTotal > 0"
          :total="merchantTotal"
          :page.sync="merchantQuery.pageNum"
          :limit.sync="merchantQuery.pageSize"
          @pagination="loadMerchantStatistics"
        />
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      :title="`${merchantForm.customerName || '商家'}月度对账明细`"
      :visible.sync="merchantDialogVisible"
      width="1100px"
      append-to-body
    >
      <div class="merchant-detail">
        <div class="detail-meta">
          <span>商家ID：{{ merchantForm.customerId }}</span>
          <span>地区：{{ merchantForm.regionName || "-" }}</span>
          <span>
            商家状态：
            <el-tag :type="getStatusType(merchantForm.status)" size="mini">
              {{ merchantForm.statusName || "-" }}
            </el-tag>
          </span>
        </div>

        <el-row :gutter="12" class="detail-summary">
          <el-col :span="6">
            <div class="detail-card">
              <div class="detail-card-title">累计消费</div>
              <div class="detail-card-value">¥{{ formatMoney(merchantForm.totalMoney) }}</div>
              <div class="detail-card-foot">总票数 {{ formatNumber(merchantForm.totalTicket) }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="detail-card paid">
              <div class="detail-card-title">已结算</div>
              <div class="detail-card-value">¥{{ formatMoney(merchantForm.settledMoney) }}</div>
              <div class="detail-card-foot">已结算票数 {{ formatNumber(merchantForm.settledTicket) }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="detail-card unpaid">
              <div class="detail-card-title">未结算</div>
              <div class="detail-card-value">¥{{ formatMoney(merchantForm.unsettledMoney) }}</div>
              <div class="detail-card-foot">未结算票数 {{ formatNumber(merchantForm.unsettledTicket) }}</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="detail-card">
              <div class="detail-card-title">打款状态</div>
              <div class="detail-card-value status-value">
                <el-tag :type="paymentTagType(paymentStatus)">
                  {{ paymentStatus }}
                </el-tag>
              </div>
              <div class="detail-card-foot">还剩 ¥{{ formatMoney(merchantForm.unsettledMoney) }}</div>
            </div>
          </el-col>
        </el-row>

        <el-table
          v-loading="monthlyLoading"
          :data="merchantMonthlyRows"
          border
          size="small"
          empty-text="暂无月度明细"
        >
          <el-table-column type="expand" width="48">
            <template slot-scope="props">
              <el-table
                :data="props.row.details"
                border
                size="mini"
                class="bill-detail-table"
                empty-text="本月暂无票据明细"
              >
                <el-table-column label="日期" prop="date" width="110" />
                <el-table-column label="票据编号" prop="receiptNo" min-width="140" show-overflow-tooltip />
                <el-table-column label="票数" prop="ticketCount" width="70" align="center" />
                <el-table-column label="金额" prop="amount" width="120" align="right">
                  <template slot-scope="scope">¥{{ formatMoney(scope.row.amount) }}</template>
                </el-table-column>
                <el-table-column label="状态" prop="statusName" width="110" align="center">
                  <template slot-scope="scope">
                    <el-tag :type="billStatusTagType(scope.row.statusName)" size="mini">
                      {{ scope.row.statusName || "未知" }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="交票时间" prop="outTicketTime" width="110" />
                <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
              </el-table>
            </template>
          </el-table-column>
          <el-table-column label="月份" prop="month" width="100" align="center" />
          <el-table-column label="总消费" prop="totalMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.totalMoney) }}</template>
          </el-table-column>
          <el-table-column label="已结算" prop="settledMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.settledMoney) }}</template>
          </el-table-column>
          <el-table-column label="未结算" prop="unsettledMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unsettledMoney) }}</template>
          </el-table-column>
          <el-table-column label="未交票" prop="unsubmittedMoney" width="120" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.unsubmittedMoney) }}</template>
          </el-table-column>
          <el-table-column label="已交票待打款" prop="submittedUnpaidMoney" width="140" align="right">
            <template slot-scope="scope">¥{{ formatMoney(scope.row.submittedUnpaidMoney) }}</template>
          </el-table-column>
          <el-table-column label="票数" width="150" align="center">
            <template slot-scope="scope">
              {{ formatNumber(scope.row.totalTicket) }} 张
              <span class="muted-text">/ 已结 {{ formatNumber(scope.row.settledTicket) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="打款状态" prop="paymentStatus" width="120" align="center">
            <template slot-scope="scope">
              <el-tag :type="paymentTagType(scope.row.paymentStatus)" size="small">
                {{ scope.row.paymentStatus }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click="merchantDialogVisible = false">关闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import * as echarts from "echarts";
import { listBill, ticketReminders } from "@/api/system/bill";
import {
  getCustomerMonthlyStatistics,
  listCustomerStatistics,
  totalCustomerStatistics,
} from "@/api/system/customer";
import { listRegion } from "@/api/system/region";
import { listLedger } from "@/api/system/ledger";

export default {
  name: "StatisticsCenter",
  data() {
    return {
      loading: false,
      merchantLoading: false,
      monthlyLoading: false,
      activeTab: "overview",
      ledgerBook: "宜宾",
      ledgerBooks: ["宜宾", "泸州"],
      dateRange: [],
      summaryRows: [],
      billRows: [],
      allBillRows: [],
      previousSummaryRows: [],
      previousBillRows: [],
      monthlySummaryRows: [],
      monthlyBillRows: [],
      submittedUnpaidRecordRows: [],
      dailyRows: [],
      monthlyRows: [],
      submittedUnpaidQuery: {
        pageNum: 1,
        pageSize: 5,
      },
      currentMetrics: this.emptyMetrics(),
      previousMetrics: this.emptyMetrics(),
      merchantRows: [],
      merchantTotal: 0,
      merchantTotals: this.emptyMerchantTotals(),
      merchantQuery: {
        pageNum: 1,
        pageSize: 10,
        name: null,
        regionCode: null,
        orderColumn: "totalMoney",
        isAsc: "desc",
      },
      merchantRegionPath: [],
      areaOptions: [],
      areaProps: {
        value: "code",
        label: "name",
        children: "children",
        checkStrictly: true,
      },
      merchantDialogVisible: false,
      merchantMonthlyRows: [],
      merchantForm: {},
      monthlyChart: null,
    };
  },
  computed: {
    overviewCards() {
      return [
        this.makeCard("totalIncome", "收入", this.currentMetrics.totalIncome, "现金 + 微信 + 开票", "card-income"),
        this.makeCard("usableIncome", "已收", this.currentMetrics.usableIncome, "现金 + 微信（不含消票）", "card-paid"),
        this.makeCard("ticketCount", "票据", this.currentMetrics.ticketCount, "月度账本开票张数", "card-ticket"),
        this.makeCard("unreceivedMoney", "票据金额", this.currentMetrics.unreceivedMoney, "月度账本开票金额", "card-unpaid"),
        this.makeCard("soldWeight", "卖出斤两", this.currentMetrics.soldWeight, "月度账本累计卖出", "card-weight"),
        this.makeCard("lossWeight", "损耗斤两", this.currentMetrics.lossWeight, "月度账本误差合计", "card-loss"),
      ];
    },
    trendCards() {
      return [
        this.makeTrendCard("soldWeightTrend", "卖出斤两环比", this.currentMetrics.soldWeight, this.previousMetrics.soldWeight, "斤"),
        this.makeTrendCard("incomeTrend", "收入环比", this.currentMetrics.totalIncome, this.previousMetrics.totalIncome, "元"),
      ];
    },
    ticketPaybackCards() {
      const metrics = this.billPaybackMetrics;
      return [
        this.makeDisplayCard("totalBillTicket", "未收款票据张数", `${this.formatNumber(metrics.unsettledTicketCount)} 张`, "未交票 + 已交票未打款", "card-ticket"),
        this.makeDisplayCard("totalBillMoney", "未收款票据金额", `¥${this.formatMoney(metrics.unsettledMoney)}`, "还未收到款的票据金额", "card-unpaid"),
        this.makeDisplayCard("submittedUnpaidTicket", "已交票商家未打款票据", `${this.formatNumber(metrics.submittedUnpaidTicket)} 张`, "状态为已交票", "card-settle"),
        this.makeDisplayCard("submittedUnpaidMoney", "已交票商家未打款金额", `¥${this.formatMoney(metrics.submittedUnpaidMoney)}`, "需要催商家打款", "card-settle"),
      ];
    },
    billPaybackMetrics() {
      return this.buildMetrics([], this.allBillRows);
    },
    submittedUnpaidRows() {
      return (this.submittedUnpaidRecordRows || [])
        .map((row, index) => ({
          key: `${row.recordId || "record"}-${row.customerId || "customer"}-${index}`,
          recordId: row.recordId,
          customerId: row.customerId,
          customerName: row.customerName || "未填写商家",
          outTicketTime: row.outTicketTime || "",
          ticketCount: this.toNumber(row.ticketCount),
          amount: this.toNumber(row.amount),
        }))
        .sort((left, right) => {
          const amountCompare = right.amount - left.amount;
          if (Math.abs(amountCompare) > 0.0001) {
            return amountCompare;
          }
          return String(left.customerName).localeCompare(String(right.customerName));
        });
    },
    submittedUnpaidTotal() {
      return this.submittedUnpaidRows.length;
    },
    submittedUnpaidPageRows() {
      const start = (this.submittedUnpaidQuery.pageNum - 1) * this.submittedUnpaidQuery.pageSize;
      return this.submittedUnpaidRows.slice(start, start + this.submittedUnpaidQuery.pageSize);
    },
    paymentStatus() {
      const settled = Number(this.merchantForm.settledMoney || 0);
      const total = Number(this.merchantForm.totalMoney || 0);
      if (settled <= 0) {
        return "未打款";
      }
      if (settled < total) {
        return "部分打款";
      }
      return "已打款";
    },
  },
  watch: {
    monthlyRows() {
      this.$nextTick(this.renderMonthlyChart);
    },
    activeTab(value) {
      if (value === "overview") {
        this.$nextTick(this.resizeMonthlyChart);
      }
    },
  },
  created() {
    this.dateRange = this.getMonthRange();
    this.loadAreaOptions();
    this.reloadDashboard();
    this.loadMerchantStatistics();
  },
  mounted() {
    window.addEventListener("resize", this.resizeMonthlyChart);
    this.$nextTick(this.renderMonthlyChart);
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.resizeMonthlyChart);
    if (this.monthlyChart) {
      this.monthlyChart.dispose();
      this.monthlyChart = null;
    }
  },
  methods: {
    emptyMetrics() {
      return {
        totalIncome: 0,
        usableIncome: 0,
        unreceivedMoney: 0,
        unsettledMoney: 0,
        submittedUnpaidMoney: 0,
        submittedUnpaidTicket: 0,
        unsubmittedMoney: 0,
        unsubmittedTicket: 0,
        ticketCount: 0,
        settledTicketCount: 0,
        settledMoney: 0,
        unsettledTicketCount: 0,
        soldWeight: 0,
        lossWeight: 0,
      };
    },
    emptyMerchantTotals() {
      return {
        totalMoney: 0,
        unsettledMoney: 0,
        settledMoney: 0,
        totalTicket: 0,
        unsettledTicket: 0,
        settledTicket: 0,
      };
    },
    toNumber(value) {
      const num = Number(value);
      return Number.isNaN(num) ? 0 : num;
    },
    formatNumber(value) {
      return this.toNumber(value).toFixed(0);
    },
    formatMoney(value) {
      return this.toNumber(value).toFixed(2);
    },
    formatWeight(value) {
      return this.toNumber(value).toFixed(2);
    },
    formatAxisNumber(value) {
      const num = this.toNumber(value);
      if (Math.abs(num) >= 10000) {
        return `${(num / 10000).toFixed(1)}万`;
      }
      return num.toFixed(0);
    },
    makeCard(key, title, value, foot, className) {
      const display = key === "ticketCount" || key === "settledTicketCount"
        ? this.formatNumber(value)
        : this.formatMoney(value);
      return { key, title, value: display, foot, className };
    },
    makeDisplayCard(key, title, value, foot, className) {
      return { key, title, value, foot, className };
    },
    makeTrendCard(key, title, current, previous, unit) {
      const currentNum = this.toNumber(current);
      const previousNum = this.toNumber(previous);
      const diff = currentNum - previousNum;
      const rate = previousNum === 0 ? null : (diff / previousNum) * 100;
      let changeText = "持平";
      let className = "trend-flat";
      if (Math.abs(diff) > 0.0001) {
        className = diff > 0 ? "trend-up" : "trend-down";
        const absRate = rate === null ? "" : `${Math.abs(rate).toFixed(1)}%`;
        const absDiff = Math.abs(diff).toFixed(2);
        changeText = rate === null
          ? `较上期新增 ${absDiff}${unit}`
          : `较上期${diff > 0 ? "上涨" : "下降"} ${absRate}`;
      }
      const value = unit === "斤" ? this.formatWeight(currentNum) : this.formatMoney(currentNum);
      const previousText = unit === "斤" ? this.formatWeight(previousNum) : this.formatMoney(previousNum);
      return { key, title, value: `${value}${unit}`, changeText, previousText: `${previousText}${unit}`, className };
    },
    resizeMonthlyChart() {
      if (this.monthlyChart) {
        this.monthlyChart.resize();
      }
    },
    renderMonthlyChart() {
      const chartEl = this.$refs.monthlyTrendChart;
      if (!chartEl) {
        return;
      }
      if (!this.monthlyChart) {
        this.monthlyChart = echarts.init(chartEl);
      }
      const rows = (this.monthlyRows || [])
        .filter((row) => row.month)
        .slice()
        .sort((left, right) => String(left.month).localeCompare(String(right.month)));
      const months = rows.map((row) => row.month);
      const incomeData = rows.map((row) => Number(this.formatMoney(row.totalIncome)));
      const soldData = rows.map((row) => Number(this.formatWeight(row.soldWeight)));

      this.monthlyChart.setOption({
        color: ["#0f766e", "#b45309"],
        tooltip: {
          trigger: "axis",
          axisPointer: { type: "cross" },
          formatter: (params) => {
            const items = Array.isArray(params) ? params : [];
            const month = items[0] ? items[0].axisValue : "";
            const income = items.find((item) => item.seriesName === "流水");
            const sold = items.find((item) => item.seriesName === "卖出斤两");
            return [
              `<strong>${month}</strong>`,
              `流水：${this.formatMoney(income ? income.value : 0)} 元`,
              `卖出斤两：${this.formatWeight(sold ? sold.value : 0)} 斤`,
            ].join("<br/>");
          },
        },
        legend: {
          top: 0,
          right: 8,
          data: ["流水", "卖出斤两"],
        },
        grid: {
          top: 48,
          left: 58,
          right: 62,
          bottom: 42,
        },
        xAxis: {
          type: "category",
          data: months,
          axisTick: { alignWithLabel: true },
          axisLine: { lineStyle: { color: "#cbd5e1" } },
          axisLabel: { color: "#64748b" },
        },
        yAxis: [
          {
            type: "value",
            name: "流水(元)",
            axisLabel: {
              color: "#64748b",
              formatter: (value) => this.formatAxisNumber(value),
            },
            splitLine: { lineStyle: { color: "#e2e8f0" } },
          },
          {
            type: "value",
            name: "斤两",
            axisLabel: {
              color: "#64748b",
              formatter: (value) => this.formatAxisNumber(value),
            },
            splitLine: { show: false },
          },
        ],
        series: [
          {
            name: "流水",
            type: "bar",
            data: incomeData,
            barMaxWidth: 34,
            itemStyle: {
              borderRadius: [5, 5, 0, 0],
            },
          },
          {
            name: "卖出斤两",
            type: "line",
            yAxisIndex: 1,
            data: soldData,
            smooth: true,
            symbolSize: 7,
            lineStyle: { width: 3 },
            areaStyle: {
              opacity: 0.12,
            },
          },
        ],
      }, true);
    },
    getMonthRange(baseDate) {
      const date = baseDate ? this.parseDateText(baseDate) : new Date();
      const start = new Date(date.getFullYear(), date.getMonth(), 1);
      const end = new Date(date.getFullYear(), date.getMonth() + 1, 0);
      return [this.formatDate(start), this.formatDate(end)];
    },
    parseDateText(text) {
      if (!text) {
        return new Date();
      }
      const [year, month, day] = String(text).split("-").map((item) => Number(item));
      if (!year || !month || !day) {
        return new Date(text);
      }
      return new Date(year, month - 1, day);
    },
    getNextDay(dateText) {
      const date = this.parseDateText(dateText);
      date.setDate(date.getDate() + 1);
      return this.formatDate(date);
    },
    getShiftedRange(startText, endText) {
      const start = this.parseDateText(startText);
      const end = this.parseDateText(endText);
      // 若选择的是完整自然月（1号至月末），上期精确取上一个自然月
      const monthLastDay = new Date(end.getFullYear(), end.getMonth() + 1, 0).getDate();
      if (
        start.getDate() === 1 &&
        start.getFullYear() === end.getFullYear() &&
        start.getMonth() === end.getMonth() &&
        end.getDate() === monthLastDay
      ) {
        const prevStart = new Date(start.getFullYear(), start.getMonth() - 1, 1);
        const prevEnd = new Date(start.getFullYear(), start.getMonth(), 0);
        return [this.formatDate(prevStart), this.formatDate(prevEnd)];
      }
      const span = Math.max(1, Math.round((end - start) / 86400000) + 1);
      const prevEnd = new Date(start);
      prevEnd.setDate(prevEnd.getDate() - 1);
      const prevStart = new Date(prevEnd);
      prevStart.setDate(prevStart.getDate() - (span - 1));
      return [this.formatDate(prevStart), this.formatDate(prevEnd)];
    },
    getMonthlySpanRange(endText) {
      const end = this.parseDateText(endText);
      const monthEnd = new Date(end.getFullYear(), end.getMonth() + 1, 0);
      const start = new Date(monthEnd.getFullYear(), monthEnd.getMonth() - 11, 1);
      return [this.formatDate(start), this.formatDate(monthEnd)];
    },
    formatDate(date) {
      return this.parseTime(date, "{y}-{m}-{d}");
    },
    formatMonth(date) {
      return this.parseTime(date, "{y}-{m}");
    },
    async reloadDashboard() {
      const [startText, endText] = this.dateRange && this.dateRange.length === 2
        ? this.dateRange
        : this.getMonthRange();
      const [prevStartText, prevEndText] = this.getShiftedRange(startText, endText);
      const [monthStartText, monthEndText] = this.getMonthlySpanRange(endText);

      this.loading = true;
      try {
        const [currentSummaryRes, currentBillRes, previousSummaryRes, previousBillRes, monthlySummaryRes, monthlyBillRes, allBillRes, reminderRes] =
          await Promise.all([
            this.fetchSummaryRows(startText, endText),
            this.fetchBillRows(startText, endText),
            this.fetchSummaryRows(prevStartText, prevEndText),
            this.fetchBillRows(prevStartText, prevEndText),
            this.fetchSummaryRows(monthStartText, monthEndText),
            this.fetchBillRows(monthStartText, monthEndText),
            this.fetchAllBillRows(),
            ticketReminders(),
          ]);

        this.summaryRows = currentSummaryRes.rows || [];
        this.billRows = currentBillRes.rows || [];
        this.previousSummaryRows = previousSummaryRes.rows || [];
        this.previousBillRows = previousBillRes.rows || [];
        this.monthlySummaryRows = monthlySummaryRes.rows || [];
        this.monthlyBillRows = monthlyBillRes.rows || [];
        this.allBillRows = allBillRes.rows || [];
        this.submittedUnpaidRecordRows = reminderRes.data && reminderRes.data.submittedUnpaidList
          ? reminderRes.data.submittedUnpaidList
          : [];

        this.currentMetrics = this.buildMetrics(this.summaryRows, this.billRows);
        this.previousMetrics = this.buildMetrics(this.previousSummaryRows, this.previousBillRows);
        this.dailyRows = this.buildGroupedRows(this.summaryRows, this.billRows, "day");
        this.monthlyRows = this.buildGroupedRows(this.monthlySummaryRows, this.monthlyBillRows, "month");
        this.submittedUnpaidQuery.pageNum = 1;
      } finally {
        this.loading = false;
      }
    },
    async fetchSummaryRows(startText, endText) {
      const response = await listLedger({
        ledgerBook: this.ledgerBook || "宜宾",
        allMonths: true,
        startDate: startText,
        endDate: endText,
      });
      const data = (response && response.data) || {};
      if (Array.isArray(data.books) && data.books.length > 0) {
        this.ledgerBooks = data.books;
      }
      const rows = Array.isArray(data.rows) ? data.rows : [];
      return { rows, total: rows.length };
    },
    async fetchBillRows(startText, endText) {
      const response = await listBill({
        pageNum: 1,
        pageSize: 99999,
        startTime: startText,
        endTime: this.getNextDay(endText),
      });
      return response || { rows: [], total: 0 };
    },
    async fetchAllBillRows() {
      const response = await listBill({
        pageNum: 1,
        pageSize: 99999,
      });
      return response || { rows: [], total: 0 };
    },
    isLedgerOperatingRow(row) {
      if (!row) return false;
      const type = String(row.entryType || "").toUpperCase();
      return type === "SALE" || type === "EXTRA_INCOME";
    },
    extractLedgerCashWechat(row) {
      const cashWechat = this.toNumber(row.cashWechatTotal);
      if (Math.abs(cashWechat) > 0.0001) {
        return cashWechat;
      }
      return this.toNumber(row.cashAmount) + this.toNumber(row.wechatAmount);
    },
    buildMetrics(summaryRows, billRows) {
      const metrics = this.emptyMetrics();
      (summaryRows || []).forEach((row) => {
        if (!this.isLedgerOperatingRow(row)) {
          return;
        }
        const cashWechat = this.extractLedgerCashWechat(row);
        const ticketAmount = Math.max(0, this.toNumber(row.ticketAmount));
        const ticketCount = Math.max(0, this.toNumber(row.ticketCount));
        metrics.totalIncome += cashWechat + ticketAmount;
        metrics.usableIncome += cashWechat;
        metrics.unreceivedMoney += ticketAmount;
        metrics.ticketCount += ticketCount;
        metrics.soldWeight += this.toNumber(row.soldWeight);
        metrics.lossWeight += this.toNumber(row.weightError);
      });
      (billRows || []).forEach((row) => {
        const status = this.toNumber(row.status);
        const count = this.toNumber(row.ticketCount);
        const amount = this.toNumber(row.amount);
        if (status === 2) {
          metrics.settledTicketCount += count;
          metrics.settledMoney += amount;
        } else {
          metrics.unsettledTicketCount += count;
          metrics.unsettledMoney += amount;
          if (status === 1) {
            metrics.submittedUnpaidTicket += count;
            metrics.submittedUnpaidMoney += amount;
          } else {
            metrics.unsubmittedTicket += count;
            metrics.unsubmittedMoney += amount;
          }
        }
      });
      return metrics;
    },
    buildGroupedRows(summaryRows, billRows, mode) {
      const map = new Map();
      const pickKey = (row) => {
        const source = row.bizDate || row.day || row.date || row.outTicketTime;
        if (!source) {
          return "";
        }
        const text = this.formatDate(source);
        return mode === "day" ? text : text.slice(0, 7);
      };
      const ensureRow = (key) => {
        if (!map.has(key)) {
          map.set(key, {
            day: mode === "day" ? key : undefined,
            month: mode === "month" ? key : undefined,
            totalIncome: 0,
            usableIncome: 0,
            unreceivedMoney: 0,
            unsettledMoney: 0,
            submittedUnpaidMoney: 0,
            submittedUnpaidTicket: 0,
            unsubmittedMoney: 0,
            unsubmittedTicket: 0,
            ticketCount: 0,
            settledTicketCount: 0,
            settledMoney: 0,
            unsettledTicketCount: 0,
            soldWeight: 0,
            lossWeight: 0,
          });
        }
        return map.get(key);
      };
      (summaryRows || []).forEach((row) => {
        if (!this.isLedgerOperatingRow(row)) {
          return;
        }
        const key = pickKey(row);
        if (!key) return;
        const target = ensureRow(key);
        const cashWechat = this.extractLedgerCashWechat(row);
        const ticketAmount = Math.max(0, this.toNumber(row.ticketAmount));
        const ticketCount = Math.max(0, this.toNumber(row.ticketCount));
        target.totalIncome += cashWechat + ticketAmount;
        target.usableIncome += cashWechat;
        target.unreceivedMoney += ticketAmount;
        target.ticketCount += ticketCount;
        target.soldWeight += this.toNumber(row.soldWeight);
        target.lossWeight += this.toNumber(row.weightError);
      });
      (billRows || []).forEach((row) => {
        const dateText = row.date || row.day || row.outTicketTime;
        if (!dateText) return;
        const key = mode === "day" ? this.formatDate(dateText) : this.formatMonth(dateText);
        const target = ensureRow(key);
        const status = this.toNumber(row.status);
        const count = this.toNumber(row.ticketCount);
        const amount = this.toNumber(row.amount);
        if (status === 2) {
          target.settledTicketCount += count;
          target.settledMoney += amount;
        } else {
          target.unsettledTicketCount += count;
          target.unsettledMoney += amount;
          if (status === 1) {
            target.submittedUnpaidTicket += count;
            target.submittedUnpaidMoney += amount;
          } else {
            target.unsubmittedTicket += count;
            target.unsubmittedMoney += amount;
          }
        }
      });

      return Array.from(map.entries())
        .map(([key, item]) => item)
        .sort((left, right) => {
          const leftKey = left.day || left.month || "";
          const rightKey = right.day || right.month || "";
          return rightKey.localeCompare(leftKey);
        });
    },
    async loadMerchantStatistics() {
      this.merchantLoading = true;
      try {
        const [listRes, totalRes] = await Promise.all([
          listCustomerStatistics(this.merchantQuery),
          totalCustomerStatistics(this.merchantQuery),
        ]);
        this.merchantRows = listRes.rows || [];
        this.merchantTotal = listRes.total || 0;
        this.merchantTotals = totalRes.data || this.emptyMerchantTotals();
      } finally {
        this.merchantLoading = false;
      }
    },
    handleMerchantQuery() {
      this.merchantQuery.pageNum = 1;
      this.loadMerchantStatistics();
    },
    resetMerchantQuery() {
      this.merchantQuery.name = null;
      this.merchantQuery.regionCode = null;
      this.merchantRegionPath = [];
      this.merchantQuery.orderColumn = "totalMoney";
      this.merchantQuery.isAsc = "desc";
      this.handleMerchantQuery();
    },
    handleRegionChange(value) {
      if (value && value.length > 0) {
        this.merchantQuery.regionCode = value[value.length - 1];
      } else {
        this.merchantQuery.regionCode = null;
      }
    },
    handleMerchantSort(column) {
      if (!column.order) {
        this.merchantQuery.orderColumn = "";
        this.merchantQuery.isAsc = "";
      } else {
        this.merchantQuery.orderColumn = column.prop;
        this.merchantQuery.isAsc = column.order === "ascending" ? "asc" : "desc";
      }
      this.loadMerchantStatistics();
    },
    async handleMerchantView(row) {
      this.merchantForm = Object.assign({}, row);
      this.merchantMonthlyRows = [];
      this.merchantDialogVisible = true;
      this.monthlyLoading = true;
      try {
        const response = await getCustomerMonthlyStatistics(row.customerId);
        this.merchantMonthlyRows = response.data || [];
      } finally {
        this.monthlyLoading = false;
      }
    },
    goSubmittedUnpaidRecord(row) {
      if (!row || !row.recordId) {
        this.$modal.msgError("当前记录缺少交票记录信息，请刷新后重试");
        return;
      }
      this.$router.push({
        path: "/shanlin/bill",
        query: {
          recordId: row.recordId,
          customerId: row.customerId,
          customerName: row.customerName,
          outTicketTime: row.outTicketTime,
        },
      });
    },
    handleMerchantExport() {
      this.download(
        "system/customer/statistics/export",
        {
          ...this.merchantQuery,
        },
        `merchant_statistics_${new Date().getTime()}.xlsx`
      );
    },
    getStatusType(status) {
      switch (String(status)) {
        case "1":
          return "success";
        case "2":
          return "warning";
        case "3":
          return "info";
        default:
          return "info";
      }
    },
    paymentTagType(status) {
      switch (status) {
        case "已打款":
          return "success";
        case "部分打款":
          return "warning";
        case "未打款":
          return "danger";
        default:
          return "info";
      }
    },
    billStatusTagType(statusName) {
      switch (statusName) {
        case "已结算":
          return "success";
        case "已交票":
          return "warning";
        case "未交票":
          return "info";
        default:
          return "info";
      }
    },
    async loadAreaOptions() {
      try {
        const response = await listRegion();
        this.areaOptions = response.data || [];
      } catch (error) {
        console.error("加载地区数据失败:", error);
      }
    },
  },
};
</script>

<style scoped lang="scss">
.statistics-center {
  min-height: calc(100vh - 84px);
  padding: 24px;
  background: #f4f7fb;
  color: #1f2937;
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 16px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #0f766e;
  font-size: 13px;
  font-weight: 700;
}

h1 {
  margin: 0;
  font-size: 28px;
  line-height: 1.25;
  font-weight: 700;
}

.page-tip {
  margin: 8px 0 0;
  color: #64748b;
  font-size: 13px;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 14px;
}

.metric-card {
  min-height: 110px;
  padding: 16px;
  background: #fff;
  border: 1px solid #e1e7ef;
  border-top: 4px solid #0f766e;
  border-radius: 8px;
}

.metric-title {
  color: #64748b;
  font-size: 13px;
}

.metric-value {
  margin-top: 10px;
  color: #111827;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
}

.metric-foot {
  margin-top: 8px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.5;
}

.card-income {
  border-top-color: #0f766e;
}

.card-paid {
  border-top-color: #16a34a;
}

.card-unpaid {
  border-top-color: #dc2626;
}

.card-settle {
  border-top-color: #b45309;
}

.card-ticket {
  border-top-color: #2563eb;
}

.card-settled {
  border-top-color: #7c3aed;
}

.card-weight {
  border-top-color: #14b8a6;
}

.card-loss {
  border-top-color: #e11d48;
}

.trend-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.trend-card {
  min-height: 112px;
  padding: 16px;
  background: #fff;
  border: 1px solid #e1e7ef;
  border-radius: 8px;
}

.trend-title {
  color: #64748b;
  font-size: 13px;
}

.trend-value {
  margin-top: 10px;
  color: #111827;
  font-size: 22px;
  font-weight: 700;
}

.trend-sub {
  margin-top: 8px;
  font-size: 13px;
  font-weight: 700;
}

.trend-base {
  margin-top: 6px;
  color: #94a3b8;
  font-size: 12px;
}

.trend-up .trend-sub {
  color: #16a34a;
}

.trend-down .trend-sub {
  color: #dc2626;
}

.trend-flat .trend-sub {
  color: #64748b;
}

.overview-panel {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.overview-block {
  padding: 16px;
  background: #fff;
  border: 1px solid #e1e7ef;
  border-radius: 8px;
}

.block-title {
  margin-bottom: 10px;
  color: #111827;
  font-size: 16px;
  font-weight: 700;
}

.overview-note {
  color: #64748b;
  font-size: 13px;
  line-height: 1.8;
}

.summary-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.summary-pills span {
  display: inline-flex;
  align-items: center;
  min-height: 30px;
  padding: 0 10px;
  color: #334155;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  font-size: 13px;
}

.ticket-payback-panel,
.monthly-chart-panel {
  margin-top: 14px;
  padding: 16px;
  background: #fff;
  border: 1px solid #e1e7ef;
  border-radius: 8px;
}

.ticket-payback-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
}

.submitted-unpaid-table {
  margin-top: 14px;
}

.submitted-unpaid-table ::v-deep .el-table__row {
  cursor: pointer;
}

.chart-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 10px;
}

.monthly-chart {
  width: 100%;
  height: 330px;
}

.merchant-summary-row {
  margin-bottom: 14px;
}

.merchant-stat {
  min-height: 82px;
  padding: 14px;
  background: #fff;
  border: 1px solid #e1e7ef;
  border-radius: 8px;
}

.merchant-stat-title {
  color: #64748b;
  font-size: 12px;
}

.merchant-stat-value {
  margin-top: 8px;
  color: #111827;
  font-size: 20px;
  font-weight: 700;
}

.merchant-search {
  margin-bottom: 10px;
  padding: 14px 14px 0;
  background: #fff;
  border: 1px solid #e1e7ef;
  border-radius: 8px;
}

.merchant-detail .detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 24px;
  margin-bottom: 14px;
  color: #606266;
  font-size: 13px;
}

.merchant-detail .detail-summary {
  margin-bottom: 14px;
}

.detail-card {
  min-height: 92px;
  padding: 14px;
  border: 1px solid #ebeef5;
  border-left: 4px solid #909399;
  border-radius: 4px;
  background: #fff;
}

.detail-card.paid {
  border-left-color: #67c23a;
}

.detail-card.unpaid {
  border-left-color: #f56c6c;
}

.detail-card-title {
  margin-bottom: 8px;
  color: #909399;
  font-size: 13px;
}

.detail-card-value {
  color: #303133;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.2;
}

.detail-card-foot {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}

.status-value {
  font-size: 14px;
}

.bill-detail-table {
  margin: 8px 0;
}

.muted-text {
  color: #909399;
}

@media (max-width: 1200px) {
  .card-grid,
  .trend-grid,
  .overview-panel,
  .ticket-payback-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .page-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .head-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }

  .card-grid,
  .trend-grid,
  .overview-panel,
  .ticket-payback-grid {
    grid-template-columns: 1fr;
  }

  .monthly-chart {
    height: 300px;
  }
}
</style>
