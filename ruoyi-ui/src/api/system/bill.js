import request from '@/utils/request'

// 查询收据单列表
export function listBill(data) {
  return request({
    url: '/system/bill/list',
    method: 'post',
    data: data
  })
}

export function statisticsBill(data) {
  return request({
    url: '/system/bill/statistics',
    method: 'post',
    data: data
  })
}

// 查询收据单详细
export function getBill(id) {
  return request({
    url: '/system/bill/' + id,
    method: 'get'
  })
}

// 新增收据单
export function addBill(data) {
  return request({
    url: '/system/bill',
    method: 'post',
    data: data
  })
}

// 批量新增收据单
export function addBatchBill(data) {
  return request({
    url: '/system/bill/batch',
    method: 'post',
    data: data
  })
}

// 修改收据单
export function updateBill(data) {
  return request({
    url: '/system/bill',
    method: 'put',
    data: data
  })
}

// 删除收据单
export function delBill(id) {
  return request({
    url: '/system/bill/' + id,
    method: 'delete'
  })
}


export function deliverGroup(id) {
  return request({
    url: '/system/bill/deliverGroup/' + id,
    method: 'get'
  })
}

export function deliverList(data) {
  return request({
    url: '/system/bill/deliverList',
    method: 'post',
    data: data
  })
}


export function batchDeliver(data) {
  return request({
    url: '/system/bill/batchDeliver',
    method: 'post',
    data: data
  })
}

export function cancelDeliver(data) {
  return request({
    url: '/system/bill/cancelDeliver',
    method: 'post',
    data: data
  })
}

export function cancelDeliverRecord(recordId) {
  return request({
    url: '/system/bill/cancelDeliverRecord/' + recordId,
    method: 'post'
  })
}

export function deliverMerchantSummary(data) {
  return request({
    url: '/system/bill/deliverMerchantSummary',
    method: 'post',
    data: data
  })
}


export function batchSettle(data) {
  return request({
    url: '/system/bill/batchSettle',
    method: 'post',
    data: data
  })
}

export function ticketReminders() {
  return request({
    url: '/system/bill/reminders',
    method: 'get'
  })
}

// 查询商家月度票据总览
export function getMerchantMonthlyOverview(params) {
  return request({
    url: '/system/bill/merchantMonthlyOverview',
    method: 'get',
    params: params
  })
}

// 快捷确认已打款
export function quickPayBill(data) {
  return request({
    url: '/system/bill/quickPay',
    method: 'post',
    data: data
  })
}

// 取消确认已打款
export function cancelPayBill(data) {
  return request({
    url: '/system/bill/cancelPay',
    method: 'post',
    data: data
  })
}

// 部分打款登记
export function partialPayBill(data) {
  return request({
    url: '/system/bill/partialPay',
    method: 'post',
    data: data
  })
}

// 更新票据备注记录
export function updateBillRemark(data) {
  return request({
    url: '/system/bill/updateRemark',
    method: 'post',
    data: data
  })
}
