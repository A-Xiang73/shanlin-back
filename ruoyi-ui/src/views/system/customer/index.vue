<template>
  <div class="app-container">
    <el-form
      :model="queryParams"
      ref="queryForm"
      size="small"
      :inline="true"
      v-show="showSearch"
      label-width="68px"
    >
      <el-form-item label="客户名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入客户名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="负责人" prop="responsibleUserId">
        <el-select
          v-model="queryParams.responsibleUserId"
          placeholder="请选择负责人"
          clearable
          filterable
          size="small"
        >
          <el-option
            v-for="user in userList"
            :key="user.userId"
            :label="user.nickName"
            :value="user.userId"
          >
          </el-option>
        </el-select>
      </el-form-item>
      <el-form-item label="区域" prop="regionCode">
        <el-cascader
          v-model="queryParams.regionCode"
          :options="areaOptions"
          :props="areaProps"
          placeholder="请选择区域"
          clearable
          filterable
          size="small"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select
          v-model="queryParams.status"
          placeholder="请选择状态"
          clearable
          size="small"
        >
          <el-option label="在卖" value="1"></el-option>
          <el-option label="未上" value="2"></el-option>
          <el-option label="未卖" value="3"></el-option>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          icon="el-icon-search"
          size="mini"
          @click="handleQuery"
          >搜索</el-button
        >
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery"
          >重置</el-button
        >
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['system:customer:add']"
          >新增</el-button
        >
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-document-add"
          size="mini"
          @click="handleBatchAdd"
          v-hasPermi="['system:customer:add']"
          >批量录入</el-button
        >
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:customer:edit']"
          >修改</el-button
        >
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:customer:remove']"
          >删除</el-button
        >
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['system:customer:export']"
          >导出</el-button
        >
      </el-col>
      <right-toolbar
        :showSearch.sync="showSearch"
        @queryTable="getList"
      ></right-toolbar>
    </el-row>

    <el-table
      v-loading="loading"
      :data="customerList"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="顾客id" align="center" prop="id" />
      <el-table-column label="顾客名称" align="center" prop="name" />
      <el-table-column label="联系电话" align="center" prop="phone" />
      <el-table-column
        label="负责人"
        align="center"
        prop="responsibleUserName"
      />
      <el-table-column label="详细地址" align="center" prop="address" />
      <el-table-column label="区域" align="center" prop="regionName" />
      <el-table-column label="状态" align="center" prop="statusName">
        <template slot-scope="scope">
          <el-tag
            :type="
              scope.row.status === 1
                ? 'success'
                : scope.row.status === 2
                ? 'warning'
                : 'info'
            "
            size="small"
          >
            {{ scope.row.statusName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="结款方式和地点"
        align="center"
        prop="payWayAddress"
      />
      <el-table-column label="备注" align="center" prop="remark" />
      <el-table-column
        label="操作"
        align="center"
        class-name="small-padding fixed-width"
      >
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:customer:edit']"
            >修改</el-button
          >
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:customer:remove']"
            >删除</el-button
          >
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
      :key="'pagination-' + total"
    />

    <!-- 添加或修改顾客对话框 -->
    <el-dialog
      :title="title"
      :visible.sync="open"
      width="500px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="顾客名称" prop="name">
          <el-input
            v-model="form.name"
            type="textarea"
            placeholder="请输入内容"
          />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="负责人" prop="responsibleUserId">
          <el-select
            v-model="form.responsibleUserId"
            placeholder="请选择负责人"
            filterable
            remote
            reserve-keyword
            :remote-method="searchUsers"
            :loading="userLoading"
          >
            <el-option
              v-for="user in userList"
              :key="user.userId"
              :label="user.nickName"
              :value="user.userId"
            >
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态" clearable>
            <el-option label="在卖" value="1"></el-option>
            <el-option label="未上" value="2"></el-option>
            <el-option label="未卖" value="3"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="详细地址" prop="address">
          <el-input
            v-model="form.address"
            type="textarea"
            placeholder="请输入内容"
          />
        </el-form-item>
        <el-form-item label="区域" prop="regionCode">
          <el-cascader
            v-model="form.regionCode"
            :options="areaOptions"
            :props="areaProps"
            placeholder="请选择区域"
            filterable
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结款方式和地点" prop="payWayAddress">
          <el-input
            v-model="form.payWayAddress"
            type="textarea"
            placeholder="请输入内容"
          />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            placeholder="请输入内容"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 批量录入商家对话框 -->
    <el-dialog
      title="批量录入商家"
      :visible.sync="batchOpen"
      width="92%"
      top="5vh"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :before-close="handleBatchBeforeClose"
      @close="resetBatchForm"
    >
      <div class="batch-toolbar">
        <div class="batch-toolbar-row">
          <span class="batch-toolbar-label">默认负责人：</span>
          <el-select
            v-model="batchDefaults.responsibleUserId"
            placeholder="选择默认负责人"
            filterable
            clearable
            size="mini"
            style="width: 140px"
          >
            <el-option
              v-for="user in userList"
              :key="user.userId"
              :label="user.nickName"
              :value="user.userId"
            />
          </el-select>
          <span class="batch-toolbar-label">默认区域：</span>
          <el-cascader
            v-model="batchDefaults.regionCode"
            :options="areaOptions"
            :props="areaProps"
            placeholder="选择默认区域"
            filterable
            clearable
            size="mini"
            style="width: 170px"
          />
          <span class="batch-toolbar-label">默认状态：</span>
          <el-select
            v-model="batchDefaults.status"
            size="mini"
            style="width: 100px"
          >
            <el-option label="在卖" value="1" />
            <el-option label="未上" value="2" />
            <el-option label="未卖" value="3" />
          </el-select>
          <el-button
            type="primary"
            plain
            size="mini"
            icon="el-icon-magic-stick"
            @click="applyBatchDefaults"
          >
            填充空项
          </el-button>
          <el-popover placement="bottom-end" width="380" trigger="click" v-model="pastePopoverVisible">
            <div>
              <div style="font-size: 12px; color: #606266; margin-bottom: 6px">
                每行输入或粘贴一个商家名称，点击生成后自动套用左侧默认值：
              </div>
              <el-input
                v-model="batchPasteText"
                type="textarea"
                :rows="6"
                placeholder="每行一个商家名称，例如：宜又佳（环球店）"
              />
              <div style="margin-top: 8px; text-align: right">
                <el-button size="mini" @click="pastePopoverVisible = false">取消</el-button>
                <el-button type="primary" size="mini" @click="generateRowsFromPaste">生成录入行</el-button>
              </div>
            </div>
            <el-button slot="reference" type="success" plain size="mini" icon="el-icon-document-copy">
              粘贴批量导入
            </el-button>
          </el-popover>
        </div>
      </div>

      <el-table :data="batchRows" border size="mini" max-height="460" style="width: 100%">
        <el-table-column type="index" label="#" width="44" align="center" />
        <el-table-column label="商家名称 *" min-width="165">
          <template slot-scope="scope">
            <el-input v-model="scope.row.name" placeholder="请输入商家名称" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="负责人 *" min-width="120">
          <template slot-scope="scope">
            <el-select
              v-model="scope.row.responsibleUserId"
              filterable
              clearable
              placeholder="负责人"
              size="small"
              style="width: 100%"
            >
              <el-option
                v-for="user in userList"
                :key="user.userId"
                :label="user.nickName"
                :value="user.userId"
              />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="区域" min-width="155">
          <template slot-scope="scope">
            <el-cascader
              v-model="scope.row.regionCode"
              :options="areaOptions"
              :props="areaProps"
              placeholder="区域"
              filterable
              clearable
              size="small"
              style="width: 100%"
            />
          </template>
        </el-table-column>
        <el-table-column label="状态 *" width="95">
          <template slot-scope="scope">
            <el-select v-model="scope.row.status" size="small" style="width: 100%">
              <el-option label="在卖" value="1" />
              <el-option label="未上" value="2" />
              <el-option label="未卖" value="3" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="联系电话" width="125">
          <template slot-scope="scope">
            <el-input v-model="scope.row.phone" placeholder="电话" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="详细地址" min-width="140">
          <template slot-scope="scope">
            <el-input v-model="scope.row.address" placeholder="地址" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="结款方式和地点" min-width="135">
          <template slot-scope="scope">
            <el-input v-model="scope.row.payWayAddress" placeholder="如：现结/月结" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="115">
          <template slot-scope="scope">
            <el-input v-model="scope.row.remark" placeholder="备注" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="center">
          <template slot-scope="scope">
            <div class="batch-op-btns">
              <el-button
                type="text"
                size="mini"
                icon="el-icon-copy-document"
                @click="copyBatchRow(scope.row)"
              >
                复制
              </el-button>
              <el-button
                type="text"
                size="mini"
                icon="el-icon-delete"
                style="color: #f56c6c"
                @click="removeBatchRow(scope.$index)"
              >
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 10px">
        <el-button plain size="mini" icon="el-icon-plus" @click="addBatchRow">
          继续添加一家
        </el-button>
      </div>

      <div slot="footer" class="dialog-footer">
        <el-button @click="handleCancelBatch">取 消</el-button>
        <el-button
          type="primary"
          :loading="batchSubmitting"
          @click="submitBatchForm"
        >
          保存 {{ batchRows.length }} 家
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listCustomer,
  getCustomer,
  delCustomer,
  addCustomer,
  addBatchCustomer,
  updateCustomer,
} from "@/api/system/customer";
import { listUser } from "@/api/system/user";
import { listRegion } from "@/api/system/region";

export default {
  name: "Customer",
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 顾客表格数据
      customerList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 批量录入弹窗
      batchOpen: false,
      batchSubmitting: false,
      batchRows: [],
      pastePopoverVisible: false,
      batchPasteText: "",
      batchDefaults: {
        responsibleUserId: null,
        regionCode: null,
        status: "1",
      },
      // 用户列表
      userList: [],
      // 地区选项
      areaOptions: [],
      areaProps: {
        value: "code",
        label: "name",
        children: "children",
        checkStrictly: true, // 可以选择任意一级节点
      },
      // 用户加载状态
      userLoading: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: null,
        phone: null,
        responsibleUserId: null,
        address: null,
        regionCode: null,
        city: null,
        status: null,
        payWayAddress: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        name: [
          { required: true, message: "客户名称不能为空", trigger: "blur" },
        ],
        responsibleUserId: [
          { required: true, message: "负责人不能为空", trigger: "change" },
        ],
        status: [
          { required: true, message: "状态不能为空", trigger: "change" },
        ],
      },
    };
  },
  created() {
    this.getList();
    this.loadUserList();
    this.loadAreaOptions();
  },
  methods: {
    /** 加载用户列表 */
    loadUserList() {
      listUser({ pageNum: 1, pageSize: 9999 }).then((response) => {
        this.userList = response.rows;
      });
    },

    /** 加载地区选项 */
    loadAreaOptions() {
      listRegion()
        .then((response) => {
          this.areaOptions = response.data || [];
        })
        .catch((error) => {
          console.error("加载地区数据失败:", error);
          this.$message.error("加载地区数据失败");
        });
    },

    /** 搜索用户 */
    searchUsers(query) {
      if (query !== "") {
        this.userLoading = true;
        setTimeout(() => {
          listUser({ pageNum: 1, pageSize: 9999, nickName: query }).then(
            (response) => {
              this.userList = response.rows;
              this.userLoading = false;
            }
          );
        }, 200);
      } else {
        // 如果输入为空，则获取全部用户
        this.userLoading = true;
        listUser({ pageNum: 1, pageSize: 9999 }).then((response) => {
          this.userList = response.rows;
          this.userLoading = false;
        });
      }
    },

    /** 查询顾客列表 */
    getList() {
      this.loading = true;
      listCustomer(this.queryParams).then((response) => {
        this.customerList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: null,
        name: null,
        phone: null,
        responsibleUserId: null,
        address: null,
        regionCode: null,
        city: null,
        status: null,
        payWayAddress: null,
        remark: null,
        createTime: null,
        updateTime: null,
        createBy: null,
        updateBy: null,
      };
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      // 处理地区选择
      if (
        this.queryParams.regionCode &&
        this.queryParams.regionCode.length > 0
      ) {
        // 取最后一个选中的地区code
        this.queryParams.regionCode =
          this.queryParams.regionCode[this.queryParams.regionCode.length - 1];
      } else {
        this.queryParams.regionCode = null;
      }

      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map((item) => item.id);
      this.single = selection.length !== 1;
      this.multiple = !selection.length;
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "添加顾客";
    },
    /** 批量录入按钮操作 */
    handleBatchAdd() {
      this.batchRows = [this.createBatchRow(), this.createBatchRow()];
      this.batchOpen = true;
    },
    createBatchRow(source = {}) {
      const def = this.batchDefaults || {};
      const rawRegion = source.regionCode !== undefined ? source.regionCode : def.regionCode;
      return {
        name: source.name || "",
        phone: source.phone || "",
        responsibleUserId:
          source.responsibleUserId !== undefined && source.responsibleUserId !== null
            ? source.responsibleUserId
            : def.responsibleUserId || null,
        regionCode: Array.isArray(rawRegion) ? [...rawRegion] : rawRegion || null,
        status: source.status ? String(source.status) : def.status || "1",
        address: source.address || "",
        payWayAddress: source.payWayAddress || "",
        remark: source.remark || "",
      };
    },
    addBatchRow() {
      const last = this.batchRows[this.batchRows.length - 1] || {};
      this.batchRows.push(
        this.createBatchRow({
          responsibleUserId: last.responsibleUserId,
          regionCode: last.regionCode,
          status: last.status,
          payWayAddress: last.payWayAddress,
        })
      );
    },
    copyBatchRow(row) {
      this.batchRows.push(this.createBatchRow(row));
    },
    removeBatchRow(index) {
      if (this.batchRows.length === 1) {
        this.$modal.msgWarning("至少保留一行商家");
        return;
      }
      this.batchRows.splice(index, 1);
    },
    applyBatchDefaults() {
      const def = this.batchDefaults || {};
      this.batchRows.forEach((row) => {
        if (!row.responsibleUserId && def.responsibleUserId) {
          row.responsibleUserId = def.responsibleUserId;
        }
        if (
          (!row.regionCode || (Array.isArray(row.regionCode) && row.regionCode.length === 0)) &&
          def.regionCode
        ) {
          row.regionCode = Array.isArray(def.regionCode) ? [...def.regionCode] : def.regionCode;
        }
        if (!row.status && def.status) {
          row.status = def.status;
        }
      });
      this.$modal.msgSuccess("已填充空项");
    },
    generateRowsFromPaste() {
      const names = (this.batchPasteText || "")
        .split(/[\r\n]+/)
        .map((s) => s.trim())
        .filter(Boolean);
      if (names.length === 0) {
        this.$modal.msgWarning("请至少输入一行商家名称");
        return;
      }
      const existingEmpty = this.batchRows.every((r) => !(r.name || "").trim());
      const newRows = names.map((name) => this.createBatchRow({ name }));
      this.batchRows = existingEmpty ? newRows : [...this.batchRows, ...newRows];
      this.batchPasteText = "";
      this.pastePopoverVisible = false;
      this.$modal.msgSuccess(`已生成 ${newRows.length} 行，请核对负责人/区域后保存`);
    },
    normalizeRegionCode(val) {
      if (Array.isArray(val) && val.length > 0) {
        return val[val.length - 1];
      }
      return val || null;
    },
    hasUnsavedBatchData() {
      return (this.batchRows || []).some((row) =>
        Boolean(
          (row.name && row.name.trim()) ||
            (row.phone && row.phone.trim()) ||
            (row.address && row.address.trim()) ||
            (row.payWayAddress && row.payWayAddress.trim()) ||
            (row.remark && row.remark.trim()) ||
            row.responsibleUserId ||
            (Array.isArray(row.regionCode)
              ? row.regionCode.length > 0
              : Boolean(row.regionCode))
        )
      );
    },
    handleBatchBeforeClose(done) {
      if (this.batchSubmitting) {
        return;
      }
      if (!this.hasUnsavedBatchData()) {
        done();
        return;
      }
      this.$modal
        .confirm("当前还有未保存的商家录入内容，确认关闭并放弃吗？")
        .then(() => {
          done();
        })
        .catch(() => {});
    },
    handleCancelBatch() {
      this.handleBatchBeforeClose(() => {
        this.batchOpen = false;
      });
    },
    resetBatchForm() {
      this.batchRows = [];
      this.batchSubmitting = false;
      this.batchPasteText = "";
      this.pastePopoverVisible = false;
    },
    submitBatchForm() {
      for (let i = 0; i < this.batchRows.length; i++) {
        const row = this.batchRows[i];
        const rowNo = i + 1;
        if (!row.name || !row.name.trim()) {
          this.$modal.msgError(`第 ${rowNo} 行商家名称不能为空`);
          return;
        }
        if (!row.responsibleUserId) {
          this.$modal.msgError(`第 ${rowNo} 行负责人不能为空`);
          return;
        }
        if (!row.status) {
          this.$modal.msgError(`第 ${rowNo} 行状态不能为空`);
          return;
        }
      }
      const payload = this.batchRows.map((row) => ({
        name: row.name.trim(),
        phone: (row.phone || "").trim() || null,
        responsibleUserId: row.responsibleUserId,
        regionCode: this.normalizeRegionCode(row.regionCode),
        status: Number(row.status),
        address: (row.address || "").trim() || null,
        payWayAddress: (row.payWayAddress || "").trim() || null,
        remark: (row.remark || "").trim() || null,
      }));
      this.batchSubmitting = true;
      addBatchCustomer(payload)
        .then(() => {
          this.$modal.msgSuccess(`批量录入成功，共 ${payload.length} 家商家`);
          this.batchOpen = false;
          this.getList();
        })
        .finally(() => {
          this.batchSubmitting = false;
        });
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids;
      getCustomer(id).then((response) => {
        this.form = response.data;

        // 如果有地区code，需要设置级联选择器的值
        if (this.form.regionCode) {
          this.setAreaPath(this.form.regionCode);
        }

        this.open = true;
        this.title = "修改顾客";
      });
    },
    /** 根据地区code设置级联选择器的路径 */
    setAreaPath(regionCode) {
      const findPath = (nodes, targetCode, path = []) => {
        for (const node of nodes) {
          const currentPath = [...path, node.code];

          if (node.code === targetCode) {
            return currentPath;
          }

          if (node.children && node.children.length > 0) {
            const result = findPath(node.children, targetCode, currentPath);
            if (result) {
              return result;
            }
          }
        }
        return null;
      };

      const path = findPath(this.areaOptions, regionCode);
      if (path) {
        this.form.regionCode = path;
      }
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate((valid) => {
        if (valid) {
          // 处理地区code
          if (
            this.form.regionCode &&
            Array.isArray(this.form.regionCode) &&
            this.form.regionCode.length > 0
          ) {
            // 如果是数组形式，取最后一个值作为实际的地区code
            this.form.regionCode =
              this.form.regionCode[this.form.regionCode.length - 1];
          }

          if (this.form.id != null) {
            updateCustomer(this.form).then((response) => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addCustomer(this.form).then((response) => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          }
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const ids = row.id || this.ids;
      this.$modal
        .confirm('是否确认删除顾客编号为"' + ids + '"的数据项？')
        .then(function () {
          return delCustomer(ids);
        })
        .then(() => {
          this.getList();
          this.$modal.msgSuccess("删除成功");
        })
        .catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download(
        "system/customer/export",
        {
          ...this.queryParams,
        },
        `customer_${new Date().getTime()}.xlsx`
      );
    },
  },
};
</script>
<style scoped>
.batch-toolbar {
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
}

.batch-toolbar-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.batch-toolbar-label {
  font-size: 12px;
  color: #606266;
}

.batch-op-btns {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  white-space: nowrap;
}

.batch-op-btns .el-button {
  margin-left: 0;
  padding: 2px 0;
}
</style>