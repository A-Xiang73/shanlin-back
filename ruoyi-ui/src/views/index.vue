<template>
  <div class="dashboard">
    <section class="page-head">
      <div>
        <p class="eyebrow">收款提醒</p>
        <h1>今天先看这两件事</h1>
      </div>
      <el-button
        size="mini"
        icon="el-icon-refresh"
        :loading="loading"
        @click="loadReminders"
      >
        刷新
      </el-button>
    </section>

    <section class="reminder-grid" v-loading="loading">
      <div class="reminder-panel submitted">
        <div class="panel-head">
          <div>
            <h2>已交票未打款</h2>
            <p>交票时间最长的排在前面，优先催对账打款。</p>
          </div>
          <div class="panel-tools">
            <el-select
              v-model="submittedSortBy"
              size="mini"
              style="width: 118px"
              @change="handleSubmittedSortChange"
            >
              <el-option label="按时间长短" value="days" />
              <el-option label="按金额" value="amount" />
            </el-select>
            <span class="count-badge">{{ submittedUnpaidList.length }}</span>
          </div>
        </div>

        <template v-if="submittedUnpaidList.length">
          <div class="reminder-list">
            <button
              v-for="item in submittedPagedList"
              :key="`submitted-${item.recordId}-${item.customerId}`"
              class="reminder-row"
              @click="goSubmittedUnpaid(item)"
            >
              <div class="row-main">
                <strong>{{ item.customerName || "未命名商家" }}</strong>
                <span>{{ item.outTicketTime || "未记录交票日期" }}</span>
              </div>
              <div class="row-days">
                <strong>{{ item.outTicketDays || 0 }}</strong>
                <span>天</span>
              </div>
              <div class="row-money">
                <strong>¥{{ item.amount | currencyFilter }}</strong>
                <span>{{ item.ticketCount || 0 }} 张票</span>
              </div>
            </button>
          </div>
          <el-pagination
            v-if="submittedTotal > submittedPageSize"
            class="panel-pagination"
            small
            background
            layout="prev, pager, next"
            :current-page="submittedPage"
            :page-size="submittedPageSize"
            :total="submittedTotal"
            @current-change="handleSubmittedPageChange"
          />
        </template>
        <div v-else class="empty-state">当前没有已交票未打款记录。</div>
      </div>

      <div class="reminder-panel need-submit">
        <div class="panel-head">
          <div>
            <h2>应该交票的商家</h2>
            <p>默认按未交票时间最长排序，也可以切换为金额最大优先。</p>
          </div>
          <div class="panel-tools">
            <el-select
              v-model="needSubmitSortBy"
              size="mini"
              style="width: 118px"
              @change="handleNeedSubmitSortChange"
            >
              <el-option label="按时间长短" value="days" />
              <el-option label="按金额" value="amount" />
            </el-select>
            <span class="count-badge">{{ needSubmitList.length }}</span>
          </div>
        </div>

        <template v-if="needSubmitList.length">
          <div class="reminder-list">
            <button
              v-for="item in needSubmitPagedList"
              :key="`need-${item.customerId}-${item.month}`"
              class="reminder-row"
              @click="goCustomer(item)"
            >
              <div class="row-main">
                <strong>{{ item.customerName || "未命名商家" }}</strong>
                <span>{{ item.month }} 未交票</span>
              </div>
              <div class="row-days">
                <strong>{{ item.outTicketDays || 0 }}</strong>
                <span>天未交票</span>
              </div>
              <div class="row-money">
                <strong>¥{{ item.amount | currencyFilter }}</strong>
                <span>{{ item.ticketCount || 0 }} 张票</span>
              </div>
            </button>
          </div>
          <el-pagination
            v-if="needSubmitTotal > needSubmitPageSize"
            class="panel-pagination"
            small
            background
            layout="prev, pager, next"
            :current-page="needSubmitPage"
            :page-size="needSubmitPageSize"
            :total="needSubmitTotal"
            @current-change="handleNeedSubmitPageChange"
          />
        </template>
        <div v-else class="empty-state">
          上个月及更早没有需要交票的商家。
        </div>
      </div>
    </section>

    <section class="quick-grid">
      <button class="quick-entry" @click="go('/shanlin/summary')">
        <i class="el-icon-date"></i>
        <span>今日员工汇总</span>
        <small>录出库、回库、卖出、现金、微信、票据和误差</small>
      </button>
      <button class="quick-entry" @click="go('/shanlin/bill')">
        <i class="el-icon-tickets"></i>
        <span>票据台账</span>
        <small>逐张登记纸质送货单，管理未交票、已交票、已结算</small>
      </button>
      <button class="quick-entry" @click="go('/shanlin/statistics')">
        <i class="el-icon-office-building"></i>
        <span>数据统计</span>
        <small>按商家查看每月消费、已打款和剩余未打款</small>
      </button>
    </section>
  </div>
</template>

<script>
import { ticketReminders } from "@/api/system/bill";

export default {
  name: "Index",
  filters: {
    currencyFilter(value) {
      if (value === null || value === undefined || value === "") return "0.00";
      return parseFloat(value).toFixed(2);
    },
  },
  data() {
    return {
      loading: false,
      submittedSortBy: "days",
      needSubmitSortBy: "days",
      submittedPage: 1,
      submittedPageSize: 6,
      needSubmitPage: 1,
      needSubmitPageSize: 6,
      reminders: {
        submittedUnpaidList: [],
        needSubmitList: [],
      },
    };
  },
  computed: {
    submittedUnpaidList() {
      return this.reminders.submittedUnpaidList || [];
    },
    needSubmitList() {
      return this.reminders.needSubmitList || [];
    },
    submittedTotal() {
      return this.submittedUnpaidList.length;
    },
    needSubmitTotal() {
      return this.needSubmitList.length;
    },
    submittedSortedList() {
      return this.sortSubmittedList(this.submittedUnpaidList);
    },
    needSubmitSortedList() {
      return this.sortNeedSubmitList(this.needSubmitList);
    },
    submittedPagedList() {
      return this.paginateList(
        this.submittedSortedList,
        this.submittedPage,
        this.submittedPageSize
      );
    },
    needSubmitPagedList() {
      return this.paginateList(
        this.needSubmitSortedList,
        this.needSubmitPage,
        this.needSubmitPageSize
      );
    },
  },
  created() {
    this.loadReminders();
  },
  methods: {
    toNumber(value) {
      const num = Number(value);
      return Number.isNaN(num) ? 0 : num;
    },
    paginateList(list, page, pageSize) {
      const start = (page - 1) * pageSize;
      return list.slice(start, start + pageSize);
    },
    sortSubmittedList(list) {
      const items = [...list];
      return items.sort((left, right) => {
        if (this.submittedSortBy === "amount") {
          const amountDiff =
            this.toNumber(right.amount) - this.toNumber(left.amount);
          if (amountDiff !== 0) return amountDiff;
          const daysDiff =
            this.toNumber(right.outTicketDays) -
            this.toNumber(left.outTicketDays);
          if (daysDiff !== 0) return daysDiff;
        } else {
          const daysDiff =
            this.toNumber(right.outTicketDays) -
            this.toNumber(left.outTicketDays);
          if (daysDiff !== 0) return daysDiff;
          const amountDiff =
            this.toNumber(right.amount) - this.toNumber(left.amount);
          if (amountDiff !== 0) return amountDiff;
        }
        return String(left.customerName || "").localeCompare(
          String(right.customerName || "")
        );
      });
    },
    sortNeedSubmitList(list) {
      const items = [...list];
      return items.sort((left, right) => {
        if (this.needSubmitSortBy === "days") {
          const daysDiff =
            this.toNumber(right.outTicketDays) -
            this.toNumber(left.outTicketDays);
          if (daysDiff !== 0) return daysDiff;
          const amountDiff =
            this.toNumber(right.amount) - this.toNumber(left.amount);
          if (amountDiff !== 0) return amountDiff;
        } else {
          const amountDiff =
            this.toNumber(right.amount) - this.toNumber(left.amount);
          if (amountDiff !== 0) return amountDiff;
          const daysDiff =
            this.toNumber(right.outTicketDays) -
            this.toNumber(left.outTicketDays);
          if (daysDiff !== 0) return daysDiff;
        }
        return String(left.customerName || "").localeCompare(
          String(right.customerName || "")
        );
      });
    },
    loadReminders() {
      this.loading = true;
      ticketReminders()
        .then((response) => {
          this.reminders = response.data || {
            submittedUnpaidList: [],
            needSubmitList: [],
          };
          this.submittedPage = 1;
          this.needSubmitPage = 1;
        })
        .finally(() => {
          this.loading = false;
        });
    },
    handleSubmittedSortChange() {
      this.submittedPage = 1;
    },
    handleNeedSubmitSortChange() {
      this.needSubmitPage = 1;
    },
    handleSubmittedPageChange(page) {
      this.submittedPage = page;
    },
    handleNeedSubmitPageChange(page) {
      this.needSubmitPage = page;
    },
    go(path) {
      this.$router.push(path);
    },
    goSubmittedUnpaid(item) {
      if (!item.recordId) {
        this.$modal.msgError("当前提醒缺少交票记录信息，请刷新后重试");
        return;
      }
      this.$router.push({
        path: "/shanlin/bill",
        query: {
          recordId: item.recordId,
          customerId: item.customerId,
          customerName: item.customerName,
          outTicketTime: item.outTicketTime,
        },
      });
    },
    goCustomer(item) {
      this.$router.push({
        path: "/shanlin/statistics",
        query: { customerName: item.customerName },
      });
    },
  },
};
</script>

<style scoped lang="scss">
.dashboard {
  min-height: calc(100vh - 84px);
  padding: 24px;
  background: #f4f7fb;
  color: #1f2937;
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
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

.reminder-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.reminder-panel {
  display: flex;
  flex-direction: column;
  min-height: 560px;
  padding: 18px;
  background: #ffffff;
  border: 1px solid #e1e7ef;
  border-top: 4px solid #0f766e;
  border-radius: 8px;
}

.reminder-panel.need-submit {
  border-top-color: #b45309;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 14px;
}

.panel-head h2 {
  margin: 0;
  font-size: 19px;
}

.panel-head p {
  margin: 8px 0 0;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.panel-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.count-badge {
  min-width: 34px;
  height: 28px;
  padding: 0 10px;
  color: #0f766e;
  background: #ecfdf5;
  border-radius: 14px;
  font-size: 15px;
  font-weight: 700;
  line-height: 28px;
  text-align: center;
}

.need-submit .count-badge {
  color: #b45309;
  background: #fff7ed;
}

.reminder-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.reminder-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 82px 132px;
  gap: 12px;
  align-items: center;
  width: 100%;
  min-height: 72px;
  padding: 12px;
  text-align: left;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  cursor: pointer;
}

.reminder-row:hover {
  border-color: #0f766e;
  background: #ffffff;
}

.row-main,
.row-money,
.row-days {
  min-width: 0;
}

.row-main strong,
.row-money strong {
  display: block;
  overflow: hidden;
  color: #111827;
  font-size: 15px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row-main span,
.row-money span,
.row-days span {
  display: block;
  margin-top: 6px;
  color: #64748b;
  font-size: 12px;
}

.row-days {
  text-align: center;
}

.row-days strong {
  color: #b91c1c;
  font-size: 24px;
  line-height: 1;
}

.row-money {
  text-align: right;
}

.row-money strong {
  font-size: 16px;
}

.panel-pagination {
  display: flex;
  justify-content: center;
  margin-top: auto;
  padding-top: 14px;
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 260px;
  color: #94a3b8;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 6px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.quick-entry {
  min-height: 116px;
  padding: 18px;
  text-align: left;
  background: #ffffff;
  border: 1px solid #e1e7ef;
  border-radius: 8px;
  cursor: pointer;
}

.quick-entry:hover {
  border-color: #38bdf8;
}

.quick-entry i {
  display: block;
  margin-bottom: 12px;
  color: #0f766e;
  font-size: 24px;
}

.quick-entry span {
  display: block;
  margin-bottom: 6px;
  color: #111827;
  font-size: 17px;
  font-weight: 700;
}

.quick-entry small {
  display: block;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 1100px) {
  .reminder-grid,
  .quick-grid {
    grid-template-columns: 1fr;
  }

  .panel-head {
    flex-direction: column;
  }
}
</style>
