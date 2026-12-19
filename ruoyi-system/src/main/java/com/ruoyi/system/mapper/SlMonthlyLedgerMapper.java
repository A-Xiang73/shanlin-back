package com.ruoyi.system.mapper;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.system.domain.SlMonthlyLedger;

/**
 * 月度经营总账 Mapper
 */
public interface SlMonthlyLedgerMapper {

    SlMonthlyLedger selectById(@Param("id") Long id);

    List<SlMonthlyLedger> selectList(
            @Param("ledgerBook") String ledgerBook,
            @Param("ledgerMonth") String ledgerMonth,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("entryTypes") List<String> entryTypes,
            @Param("keyword") String keyword
    );

    List<String> selectDistinctBooks();

    int insert(SlMonthlyLedger ledger);

    int insertBatch(@Param("list") List<SlMonthlyLedger> list);

    int update(SlMonthlyLedger ledger);

    int deleteByIds(@Param("ids") Long[] ids);

    int deleteByBookAndMonth(@Param("ledgerBook") String ledgerBook, @Param("ledgerMonth") String ledgerMonth);

    int deleteOpeningByBookAndMonth(@Param("ledgerBook") String ledgerBook, @Param("ledgerMonth") String ledgerMonth);
}
