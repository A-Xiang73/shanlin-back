<template>
  <div class="app-container">
    <el-form
      :model="queryParams"
      ref="queryForm"
      size="small"
      :inline="true"
      v-show="showSearch"
      label-width="76px"
    >
      <el-form-item label="区域名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入区域名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="地区码" prop="code">
        <el-input
          v-model="queryParams.code"
          placeholder="请输入地区码"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="上级编码" prop="parentCode">
        <el-input
          v-model="queryParams.parentCode"
          placeholder="请输入上级地区码"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="区域级别" prop="level">
        <el-select
          v-model="queryParams.level"
          placeholder="请选择区域级别"
          clearable
          style="width: 160px"
          @change="handleQuery"
        >
          <el-option label="1级（省/直辖市）" :value="1" />
          <el-option label="2级（市）" :value="2" />
          <el-option label="3级（区/县/片区）" :value="3" />
          <el-option label="4级（乡镇/街道）" :value="4" />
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
          @click="handleAdd()"
          v-hasPermi="['system:region:add']"
          >新增区域</el-button
        >
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-sort"
          size="mini"
          @click="toggleExpandAll"
          >展开/折叠</el-button
        >
      </el-col>
      <right-toolbar
        :showSearch.sync="showSearch"
        @queryTable="getList"
      ></right-toolbar>
    </el-row>

    <el-table
      v-if="refreshTable"
      v-loading="loading"
      :data="regionList"
      row-key="code"
      :default-expand-all="isExpandAll"
      :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
    >
      <el-table-column label="区域名称" prop="name" min-width="200" />
      <el-table-column label="地区码" align="center" prop="code" width="160" />
      <el-table-column
        label="上级地区码"
        align="center"
        prop="parentCode"
        width="150"
      >
        <template slot-scope="scope">
          <span>{{
            !scope.row.parentCode || scope.row.parentCode === "0"
              ? "顶级"
              : scope.row.parentCode
          }}</span>
        </template>
      </el-table-column>
      <el-table-column label="区域级别" align="center" prop="level" width="160">
        <template slot-scope="scope">
          <el-tag :type="getLevelTagType(scope.row.level)" size="small">
            {{ formatLevelText(scope.row.level) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="操作"
        align="center"
        width="220"
        class-name="small-padding fixed-width"
      >
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-plus"
            @click="handleAdd(scope.row)"
            v-hasPermi="['system:region:add']"
            >新增下级</el-button
          >
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:region:edit']"
            >修改</el-button
          >
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:region:remove']"
            >删除</el-button
          >
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加或修改区域对话框 -->
    <el-dialog
      :title="title"
      :visible.sync="open"
      width="520px"
      append-to-body
      @opened="focusNameInput"
    >
      <el-alert
        v-if="!isEditMode"
        title="只需选择「上级区域」并填写「区域名称」，地区码与区域级别会自动按规则生成。"
        type="info"
        show-icon
        :closable="false"
        class="region-form-tip"
      />
      <el-alert
        v-else
        title="为避免影响已关联的商家与票据数据，修改时仅更新区域名称，地区码与层级保持不变。"
        type="warning"
        show-icon
        :closable="false"
        class="region-form-tip"
      />
      <el-form
        ref="form"
        :model="form"
        :rules="rules"
        label-width="92px"
        @submit.native.prevent
      >
        <el-form-item label="上级区域" prop="parentCode">
          <treeselect
            v-model="form.parentCode"
            :options="regionOptions"
            :normalizer="normalizer"
            :disabled="isEditMode"
            :clearable="false"
            placeholder="请选择上级区域（不选则为顶级）"
            @input="handleParentChange"
          />
        </el-form-item>
        <el-form-item label="区域名称" prop="name">
          <el-input
            ref="regionNameInput"
            v-model="form.name"
            :placeholder="namePlaceholder"
            maxlength="50"
            clearable
            @keyup.enter.native="submitForm"
          />
        </el-form-item>
        <el-form-item label="地区码" prop="code">
          <div class="auto-field-box">
            <el-input
              :value="form.code"
              readonly
              disabled
              placeholder="系统自动生成"
            />
            <el-tag
              v-if="!isEditMode"
              size="mini"
              type="success"
              class="auto-field-tag"
            >
              自动生成
            </el-tag>
          </div>
          <div v-if="!isEditMode" class="field-helper-text">
            编码规则：每级固定 2 位数字顺延（如 01 → 0101 → 010101），提交时自动防重。
          </div>
        </el-form-item>
        <el-form-item label="区域级别" prop="level">
          <el-tag :type="getLevelTagType(form.level)" size="medium">
            {{ formatLevelText(form.level) }}
          </el-tag>
          <span v-if="!isEditMode" class="level-helper-inline">
            （根据所选上级区域自动判定）
          </span>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="submitting" @click="submitForm"
          >确 定</el-button
        >
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listRegion,
  getRegion,
  delRegion,
  addRegion,
  updateRegion,
} from "@/api/system/region";
import Treeselect from "@riophae/vue-treeselect";
import "@riophae/vue-treeselect/dist/vue-treeselect.css";

export default {
  name: "Region",
  components: {
    Treeselect,
  },
  data() {
    return {
      // 遮罩层
      loading: true,
      // 显示搜索条件
      showSearch: true,
      // 地区表表格数据（树形）
      regionList: [],
      // 全量扁平地区列表（用于准确计算下一编码与级别）
      allRegionsFlat: [],
      // 地区表树选项
      regionOptions: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 提交防连点
      submitting: false,
      // 是否展开，默认全部展开
      isExpandAll: true,
      // 重新渲染表格状态
      refreshTable: true,
      // 查询参数
      queryParams: {
        code: null,
        parentCode: null,
        name: null,
        level: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        name: [
          { required: true, message: "请输入区域名称", trigger: "blur" },
          {
            validator: (rule, value, callback) => {
              if (!value || !String(value).trim()) {
                callback(new Error("区域名称不能为空白字符"));
              } else {
                callback();
              }
            },
            trigger: "blur",
          },
        ],
      },
    };
  },
  computed: {
    isEditMode() {
      return this.form && this.form.id != null;
    },
    namePlaceholder() {
      const level = Number(this.form.level || 1);
      if (level === 1) {
        return "请输入省/直辖市名称，如：云南省";
      }
      if (level === 2) {
        return "请输入城市名称，如：乐山市";
      }
      if (level === 3) {
        return "请输入区/县/片区名称，如：翠屏区";
      }
      if (level === 4) {
        return "请输入乡镇/街道名称，如：高场镇";
      }
      return "请输入区域名称";
    },
  },
  created() {
    this.getList();
  },
  methods: {
    /** 将树形地区结构展开为扁平数组 */
    flattenRegions(nodes, result = []) {
      (nodes || []).forEach((node) => {
        result.push(node);
        if (node.children && node.children.length > 0) {
          this.flattenRegions(node.children, result);
        }
      });
      return result;
    },
    /** 区域级别中文描述 */
    formatLevelText(level) {
      const num = Number(level);
      if (num === 1) return "1级 · 省/直辖市";
      if (num === 2) return "2级 · 市";
      if (num === 3) return "3级 · 区/县/片区";
      if (num === 4) return "4级 · 乡镇/街道";
      if (num > 4) return num + "级区域";
      return "未定级";
    },
    /** 区域级别标签颜色 */
    getLevelTagType(level) {
      const num = Number(level);
      if (num === 1) return "danger";
      if (num === 2) return "warning";
      if (num === 3) return "";
      if (num === 4) return "success";
      return "info";
    },
    /** 根据选中的上级编码实时计算预览地区码与级别 */
    computeAutoCodeAndLevel(parentCode) {
      const normalizedParent =
        parentCode === null ||
        parentCode === undefined ||
        parentCode === "" ||
        String(parentCode) === "0"
          ? "0"
          : String(parentCode);

      let level = 1;
      if (normalizedParent !== "0") {
        const parentNode = this.allRegionsFlat.find(
          (item) => String(item.code) === normalizedParent
        );
        if (parentNode && parentNode.level != null) {
          level = Number(parentNode.level) + 1;
        } else {
          level = Math.floor(normalizedParent.length / 2) + 1;
        }
      }

      const prefix = normalizedParent === "0" ? "" : normalizedParent;
      const expectedLength = prefix.length + 2;
      const usedCodes = new Set(
        this.allRegionsFlat
          .map((item) => (item.code ? String(item.code).trim() : ""))
          .filter(Boolean)
      );

      let maxSeq = 0;
      this.allRegionsFlat.forEach((item) => {
        const itemParent =
          !item.parentCode || String(item.parentCode) === "0"
            ? "0"
            : String(item.parentCode).trim();
        const code = item.code ? String(item.code).trim() : "";
        if (
          itemParent === normalizedParent &&
          code.startsWith(prefix) &&
          code.length === expectedLength
        ) {
          const suffix = code.slice(prefix.length);
          if (/^\d{2}$/.test(suffix)) {
            const seq = parseInt(suffix, 10);
            if (seq > maxSeq) {
              maxSeq = seq;
            }
          }
        }
      });

      let nextCode = "";
      for (let seq = maxSeq + 1; seq <= 99; seq++) {
        const candidate = prefix + String(seq).padStart(2, "0");
        if (!usedCodes.has(candidate)) {
          nextCode = candidate;
          break;
        }
      }
      if (!nextCode) {
        for (let seq = 1; seq <= maxSeq; seq++) {
          const candidate = prefix + String(seq).padStart(2, "0");
          if (!usedCodes.has(candidate)) {
            nextCode = candidate;
            break;
          }
        }
      }

      return {
        parentCode: normalizedParent,
        code: nextCode,
        level,
      };
    },
    /** 切换上级区域时自动联动更新编码与级别 */
    handleParentChange(val) {
      if (this.isEditMode) {
        return;
      }
      const computed = this.computeAutoCodeAndLevel(val);
      this.form.parentCode = computed.parentCode;
      this.form.code = computed.code;
      this.form.level = computed.level;
    },
    /** 查询地区表列表 */
    getList() {
      this.loading = true;
      listRegion(this.queryParams)
        .then((response) => {
          this.regionList = response.data || [];
          this.loading = false;
        })
        .catch(() => {
          this.loading = false;
        });
    },
    /** 转换地区表数据结构 */
    normalizer(node) {
      if (node.children && !node.children.length) {
        delete node.children;
      }
      const label =
        String(node.code) === "0"
          ? node.name
          : `${node.name}（${node.code}）`;
      return {
        id: String(node.code),
        label,
        children: node.children,
      };
    },
    /** 查询地区表下拉树结构并缓存全量扁平节点 */
    getTreeselect() {
      return listRegion().then((response) => {
        const treeData = response.data || [];
        this.allRegionsFlat = this.flattenRegions(treeData);
        this.regionOptions = [
          {
            code: "0",
            name: "无（新增顶级区域 / 省）",
            children: treeData,
          },
        ];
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
        code: "",
        parentCode: "0",
        name: "",
        level: 1,
      };
      this.submitting = false;
      this.resetForm("form");
    },
    focusNameInput() {
      this.$nextTick(() => {
        if (this.$refs.regionNameInput) {
          this.$refs.regionNameInput.focus();
        }
      });
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    /** 新增按钮操作 */
    handleAdd(row) {
      this.reset();
      const targetParentCode =
        row && row.code ? String(row.code) : "0";
      this.getTreeselect().then(() => {
        const computed = this.computeAutoCodeAndLevel(targetParentCode);
        this.form.parentCode = computed.parentCode;
        this.form.code = computed.code;
        this.form.level = computed.level;
        this.title =
          row && row.name
            ? `新增「${row.name}」的下级区域`
            : "新增区域";
        this.open = true;
      });
    },
    /** 展开/折叠操作 */
    toggleExpandAll() {
      this.refreshTable = false;
      this.isExpandAll = !this.isExpandAll;
      this.$nextTick(() => {
        this.refreshTable = true;
      });
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      Promise.all([this.getTreeselect(), getRegion(row.id)]).then(
        ([, response]) => {
          const data = response.data || {};
          this.form = {
            id: data.id,
            code: data.code || "",
            parentCode:
              data.parentCode && String(data.parentCode) !== ""
                ? String(data.parentCode)
                : "0",
            name: data.name ? data.name.trim() : "",
            level: data.level,
          };
          this.title = "修改区域";
          this.open = true;
        }
      );
    },
    /** 提交按钮 */
    submitForm() {
      if (this.submitting) {
        return;
      }
      this.$refs["form"].validate((valid) => {
        if (valid) {
          this.submitting = true;
          if (this.isEditMode) {
            updateRegion({
              id: this.form.id,
              name: this.form.name.trim(),
            })
              .then(() => {
                this.$modal.msgSuccess("修改成功");
                this.open = false;
                this.getList();
              })
              .finally(() => {
                this.submitting = false;
              });
          } else {
            addRegion({
              parentCode: this.form.parentCode || "0",
              name: this.form.name.trim(),
            })
              .then(() => {
                this.$modal.msgSuccess("新增成功");
                this.open = false;
                this.getList();
              })
              .finally(() => {
                this.submitting = false;
              });
          }
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      if (row.children && row.children.length > 0) {
        this.$modal.msgWarning("该区域下存在下级区域，请先删除下级区域后再操作");
        return;
      }
      this.$modal
        .confirm(`是否确认删除区域「${row.name}（${row.code}）」？`)
        .then(function () {
          return delRegion(row.id);
        })
        .then(() => {
          this.getList();
          this.$modal.msgSuccess("删除成功");
        })
        .catch(() => {});
    },
  },
};
</script>

<style scoped>
.region-form-tip {
  margin-bottom: 16px;
}

.auto-field-box {
  display: flex;
  align-items: center;
  gap: 8px;
}

.auto-field-tag {
  flex-shrink: 0;
}

.field-helper-text {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}

.level-helper-inline {
  margin-left: 8px;
  font-size: 12px;
  color: #909399;
}
</style>
