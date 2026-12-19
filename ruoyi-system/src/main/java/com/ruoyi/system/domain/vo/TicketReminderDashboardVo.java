package com.ruoyi.system.domain.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 首页票据提醒。
 */
public class TicketReminderDashboardVo {

    private List<TicketReminderItemVo> submittedUnpaidList = new ArrayList<>();

    private List<TicketReminderItemVo> needSubmitList = new ArrayList<>();

    public List<TicketReminderItemVo> getSubmittedUnpaidList() {
        return submittedUnpaidList;
    }

    public void setSubmittedUnpaidList(List<TicketReminderItemVo> submittedUnpaidList) {
        this.submittedUnpaidList = submittedUnpaidList;
    }

    public List<TicketReminderItemVo> getNeedSubmitList() {
        return needSubmitList;
    }

    public void setNeedSubmitList(List<TicketReminderItemVo> needSubmitList) {
        this.needSubmitList = needSubmitList;
    }
}
