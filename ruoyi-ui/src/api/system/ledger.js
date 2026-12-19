import request from "@/utils/request";

// 查询月度账本明细与动态汇总
export function listLedger(params) {
  return request({
    url: "/system/ledger/list",
    method: "get",
    params,
  });
}

// 查询每日汇总看板（17列 + 快照 + 期初核对）
export function getLedgerDaily(params) {
  return request({
    url: "/system/ledger/daily",
    method: "get",
    params,
  });
}

// 新增单条流水
export function addLedger(data) {
  return request({
    url: "/system/ledger",
    method: "post",
    data,
  });
}

// 批量新增流水
export function addLedgerBatch(data) {
  return request({
    url: "/system/ledger/batch",
    method: "post",
    data,
  });
}

// 修改流水
export function updateLedger(data) {
  return request({
    url: "/system/ledger",
    method: "put",
    data,
  });
}

// 删除流水
export function delLedger(ids) {
  return request({
    url: "/system/ledger/" + ids,
    method: "delete",
  });
}

// 保存/更新期初行
export function saveLedgerOpening(data) {
  return request({
    url: "/system/ledger/opening",
    method: "post",
    data,
  });
}

// 一键从上月期末结转为本月期初
export function carryOverLedger(params) {
  return request({
    url: "/system/ledger/carryOver",
    method: "post",
    params,
  });
}
