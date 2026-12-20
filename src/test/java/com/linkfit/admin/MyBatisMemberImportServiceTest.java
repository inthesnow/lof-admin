package com.linkfit.admin;

import com.linkfit.admin.domain.Member;
import com.linkfit.admin.domain.Membership;
import com.linkfit.admin.mapper.LockerMapper;
import com.linkfit.admin.mapper.MemberMapper;
import com.linkfit.admin.service.mybatis.MyBatisMemberImportService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyBatisMemberImportServiceTest {

    @Mock MemberMapper memberMapper;
    @Mock LockerMapper lockerMapper;
    @Mock com.linkfit.admin.service.StaffService staffService;
    @Mock com.linkfit.admin.service.MemberService memberService;
    @Mock com.linkfit.admin.service.mybatis.SaleRecorder saleRecorder;

    MyBatisMemberImportService service;

    @BeforeEach
    void setUp() {
        service = new MyBatisMemberImportService(memberMapper, lockerMapper, staffService, memberService, saleRecorder);
    }

    private byte[] buildWorkbook(String[] dataRow) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet();
            sheet.createRow(0); // header
            sheet.createRow(1); // example row (skipped by importExcel)
            Row row = sheet.createRow(2);
            for (int i = 0; i < dataRow.length; i++) {
                if (dataRow[i] != null) row.createCell(i).setCellValue(dataRow[i]);
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            wb.write(bos);
            return bos.toByteArray();
        }
    }

    @Test
    void importExcel_blankEndDate_registersAsAlreadyExpired() throws Exception {
        String[] row = new String[21];
        row[0] = "홍길동";
        row[1] = "010-1234-5678";
        row[5] = "회원권";        // 회원권구분
        row[6] = "3개월 회원권";   // 상품명
        row[7] = "2020-01-01";   // 이용시작일
        row[8] = null;           // 이용종료일 — 비어있음

        when(memberMapper.findIdByNameAndPhone("홍길동", "01012345678")).thenReturn(Optional.empty());

        byte[] xlsx = buildWorkbook(row);
        List<Map<String, Object>> results = service.importExcel(new ByteArrayInputStream(xlsx), 1L);

        assertThat(results).hasSize(1);
        Map<String, Object> result = results.get(0);
        assertThat(result.get("success")).isEqualTo(true);
        @SuppressWarnings("unchecked")
        List<String> messages = (List<String>) result.get("messages");
        assertThat(messages).anyMatch(m -> m.contains("이미 만료된 회원으로 분류"));

        ArgumentCaptor<Membership> captor = ArgumentCaptor.forClass(Membership.class);
        verify(memberMapper).insertMembership(captor.capture(), any());
        Membership saved = captor.getValue();
        assertThat(saved.getEndDate()).isBefore(LocalDate.now());
        assertThat(saved.getStartDate()).isEqualTo(LocalDate.of(2020, 1, 1));
        // status IS NULL 조건에서 자동으로 빠지도록 EXPIRED_UNKNOWN 마킹돼야 함(유효 이용권 집계 제외)
        assertThat(saved.getStatus()).isEqualTo("EXPIRED_UNKNOWN");

        // 엑셀엔 가입일 컬럼이 없어 created_at을 가입일처럼 보여주면 안 됨 — 화면엔 공란 표시되도록
        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper).insertProfile(memberCaptor.capture());
        assertThat(memberCaptor.getValue().isJoinDateUnknown()).isTrue();
    }

    @Test
    void importExcel_ptTypeBlankEndDate_stillUsesUnlimitedDuration() throws Exception {
        String[] row = new String[21];
        row[0] = "김철수";
        row[1] = "010-9999-8888";
        row[5] = "PT";
        row[6] = "PT 10회";
        row[7] = "2026-08-01";
        row[8] = null;
        row[9] = "10"; // PT횟수

        when(memberMapper.findIdByNameAndPhone("김철수", "01099998888")).thenReturn(Optional.empty());

        byte[] xlsx = buildWorkbook(row);
        List<Map<String, Object>> results = service.importExcel(new ByteArrayInputStream(xlsx), 1L);

        assertThat(results).hasSize(1);
        @SuppressWarnings("unchecked")
        List<String> messages = (List<String>) results.get(0).get("messages");
        assertThat(messages).noneMatch(m -> m.contains("이미 만료된 회원으로 분류"));

        ArgumentCaptor<Membership> captor = ArgumentCaptor.forClass(Membership.class);
        verify(memberMapper).insertMembership(captor.capture(), any());
        assertThat(captor.getValue().getEndDate()).isAfter(LocalDate.now());
        assertThat(captor.getValue().getStatus()).isNull();
    }

    @Test
    void importExcel_withPaidAmount_recordsSale() throws Exception {
        String[] row = new String[21];
        row[0] = "박매출";
        row[1] = "010-1111-2222";
        row[5] = "회원권";
        row[6] = "6개월 회원권";
        row[7] = "2026-07-01";
        row[8] = "2027-01-01";
        row[10] = "600000";  // 결제금액
        row[11] = "0";       // 할인금액
        row[12] = "600000";  // 실결제금액
        row[13] = "카드";     // 결제수단

        when(memberMapper.findIdByNameAndPhone("박매출", "01011112222")).thenReturn(Optional.empty());
        when(saleRecorder.recordIfPaid(any(), any(), any(), any())).thenReturn(true);

        byte[] xlsx = buildWorkbook(row);
        List<Map<String, Object>> results = service.importExcel(new ByteArrayInputStream(xlsx), 1L);

        assertThat(results.get(0).get("success")).isEqualTo(true);

        // 이 검증이 핵심 — 이 호출이 없어서 엑셀 이관 이용권이 매출 0원으로 보였다(2026-12-20).
        ArgumentCaptor<Membership> captor = ArgumentCaptor.forClass(Membership.class);
        verify(saleRecorder).recordIfPaid(captor.capture(), eq("MEMBERSHIP"), eq("6개월 회원권"), eq(1L));
        Membership sold = captor.getValue();
        assertThat(sold.getPaidAmount()).isEqualTo(600000);
        assertThat(sold.getStartDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(sold.getPaymentMethod()).isEqualTo("카드");

        @SuppressWarnings("unchecked")
        List<String> messages = (List<String>) results.get(0).get("messages");
        assertThat(messages).noneMatch(m -> m.contains("매출로는 잡히지 않습니다"));
    }

    @Test
    void importExcel_withoutPaidAmount_warnsSaleNotRecorded() throws Exception {
        String[] row = new String[21];
        row[0] = "최무상";
        row[1] = "010-3333-4444";
        row[5] = "회원권";
        row[6] = "서비스 이용권";
        row[7] = "2026-07-01";
        row[8] = "2027-01-01";
        // 결제금액 컬럼 전부 비움

        when(memberMapper.findIdByNameAndPhone("최무상", "01033334444")).thenReturn(Optional.empty());
        when(saleRecorder.recordIfPaid(any(), any(), any(), any())).thenReturn(false);

        byte[] xlsx = buildWorkbook(row);
        List<Map<String, Object>> results = service.importExcel(new ByteArrayInputStream(xlsx), 1L);

        // 등록 자체는 성공하되, 매출에 안 잡힌다는 사실을 관리자에게 알려야 한다
        assertThat(results.get(0).get("success")).isEqualTo(true);
        @SuppressWarnings("unchecked")
        List<String> messages = (List<String>) results.get(0).get("messages");
        assertThat(messages).anyMatch(m -> m.contains("매출로는 잡히지 않습니다"));
    }
}
