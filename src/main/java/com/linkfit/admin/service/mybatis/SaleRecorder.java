package com.linkfit.admin.service.mybatis;

import com.linkfit.admin.domain.CrmSale;
import com.linkfit.admin.domain.Membership;
import com.linkfit.admin.domain.Sale;
import com.linkfit.admin.mapper.CrmSalesMapper;
import com.linkfit.admin.mapper.SaleMapper;
import com.linkfit.admin.mapper.SettlementLedgerMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * 이용권 등록으로 발생한 거래를 매출 3종({@code sale} / {@code crm_sales} /
 * {@code settlement_ledger})에 기록한다.
 *
 * <p>원래 {@code MyBatisMemberService}의 private 메서드였는데, 엑셀 일괄등록
 * ({@code MyBatisMemberImportService})이 이 경로를 타지 않아 이관 회원의 이용권이
 * 매출에 전혀 안 잡히던 버그가 있었다(2026-12-20 수정). 같은 기록을 두 서비스가
 * 각자 구현하면 또 어긋나므로 컴포넌트로 분리해 양쪽이 동일한 코드를 호출한다.
 *
 * <p>호출부는 {@code membership} INSERT가 끝난 뒤(= row에 실제 값이 다 채워진 뒤)
 * 같은 트랜잭션 안에서 부른다.
 */
@Component
public class SaleRecorder {

    private final SaleMapper saleMapper;
    private final CrmSalesMapper crmSalesMapper;
    private final SettlementLedgerMapper settlementLedgerMapper;

    public SaleRecorder(SaleMapper saleMapper, CrmSalesMapper crmSalesMapper,
                        SettlementLedgerMapper settlementLedgerMapper) {
        this.saleMapper = saleMapper;
        this.crmSalesMapper = crmSalesMapper;
        this.settlementLedgerMapper = settlementLedgerMapper;
    }

    /**
     * 실제 입금액이 있을 때만 기록한다.
     *
     * <p>엑셀 일괄등록 템플릿에는 결제금액 컬럼이 회원권/PT 행에만 있고 락커·운동복에는
     * 아예 없다. 금액을 모르는 이관 건까지 0원 행으로 남기면 매출 내역에 "0원에 팔았다"는
     * 뜻의 유령 행이 쌓이므로(짐투투 운동복 35건이 그 경우), 금액이 0 이하면 기록을
     * 건너뛴다. 매출 합계에는 어차피 영향이 없다.
     *
     * @return 실제로 기록했으면 true
     */
    public boolean recordIfPaid(Membership row, String productType, String productName, Long gymId) {
        if (row.getPaidAmount() <= 0) return false;
        record(row, productType, productName, gymId);
        return true;
    }

    /**
     * 금액 여부와 무관하게 기록한다 — 화면에서 관리자가 직접 등록하는 경로는
     * 0원(서비스 제공 등)도 거래 이력으로 남기는 것이 기존 동작이라 그대로 유지한다.
     */
    public void record(Membership row, String productType, String productName, Long gymId) {
        Sale sale = new Sale();
        sale.setMemberId(row.getMemberId());
        sale.setProductName(productName);
        sale.setProductType(productType);
        sale.setAmount(row.getPaidAmount());
        sale.setPaymentMethod(row.getPaymentMethod() != null ? row.getPaymentMethod() : "미지정");
        sale.setSaleDate(row.getStartDate());
        sale.setMemo(row.getMemo());
        saleMapper.insert(sale, gymId);

        // crm_sales.sales_type은 membership/pt/feedback_ticket만 허용하므로,
        // PT를 제외한 모든 구성(이용권/락커/운동복/GX)은 membership으로 매핑한다.
        CrmSale crmSale = new CrmSale();
        crmSale.setId(UUID.randomUUID().toString());
        crmSale.setGymId(gymId);
        crmSale.setMemberId(row.getMemberId());
        crmSale.setSalesType("PT".equals(productType) ? "pt" : "membership");
        crmSale.setRegType(toCrmSalesRegType(row.getRegType()));
        crmSale.setAmount(BigDecimal.valueOf(row.getPaidAmount()));
        // crm_sales.payment_method는 INSERT문에 있는데 그동안 아무도 채우지 않아 항상
        // NULL이었다(2026-12-20 발견). membership에 결제수단이 이미 있으므로 그대로 넘긴다.
        crmSale.setPaymentMethod(row.getPaymentMethod());
        crmSale.setSaleDate(row.getStartDate().toString());
        String note = productName != null ? productName : "";
        if (row.getMemo() != null && !row.getMemo().isEmpty()) {
            note = note.isEmpty() ? row.getMemo() : note + " · " + row.getMemo();
        }
        crmSale.setNote(note);
        crmSalesMapper.insert(crmSale);

        // 정산 원장(settlement_ledger)에도 COUNTER 채널로 기록 — 헬스장이 이미 직접 수금한
        // 거래라 정산 배치 계산 대상은 아니지만(recognized_at을 즉시 채워 대기열에 남지 않게
        // 함), 채널별 매출 통계를 위해 로그로 남긴다(2026-09-27, 정산 시스템 설계).
        // 카운터 결제는 외부 결제대행사 거래ID가 없어 이 sale 행 자체의 id를 대신 쓴다.
        String ledgerProductId = row.getPackageId() != null ? String.valueOf(row.getPackageId()) : productType;
        settlementLedgerMapper.insertCounterSale(
                gymId, row.getMemberId(), ledgerProductId, productType, row.getPaidAmount(),
                "COUNTER-" + sale.getId());
    }

    private static String toCrmSalesRegType(String regType) {
        if (regType == null) return null;
        return switch (regType) {
            case "NEW" -> "new";
            case "RE" -> "re";
            case "RE_INFLOW" -> "re_inflow";
            case "SINGLE_ITEM" -> "single_item";
            default -> null;
        };
    }
}
