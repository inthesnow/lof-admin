package com.linkfit.admin.service;

import com.linkfit.admin.mapper.ReportContactLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 대면 및 TM 기록 저장 규칙(MAK 검수 p19). */
class ReportContactLogServiceTest {

    private ReportContactLogMapper mapper;
    private ReportContactLogService service;

    @BeforeEach
    void setUp() {
        mapper = mock(ReportContactLogMapper.class);
        when(mapper.isAssignedMember(1L, "t01", "m01")).thenReturn(true);
        service = new ReportContactLogService(mapper);
    }

    private Map<String, Object> body(String method, String result, String date, String next) {
        Map<String, Object> b = new HashMap<>();
        b.put("memberId", "m01");
        b.put("method", method);
        b.put("result", result);
        b.put("contactDate", date);
        b.put("nextContactDate", next);
        b.put("progress", "  연장 조건 안내  ");
        return b;
    }

    @Test
    void 정상_저장_값_정리() {
        Map<String, Object> row = service.create(1L, "t01", "crm-1", body("tm", "recall", "2026-12-28", "2026-12-29"));
        assertThat(row.get("method")).isEqualTo("TM");
        assertThat(row.get("result")).isEqualTo("RECALL");
        assertThat(row.get("nextContactDate")).isEqualTo(LocalDate.of(2026, 12, 29));
        assertThat(row.get("progress")).isEqualTo("연장 조건 안내");
        assertThat(row.get("trainerId")).isEqualTo("t01");
        verify(mapper).insert(any());
    }

    @Test
    void 부재는_TM만() {
        assertThatThrownBy(() -> service.create(1L, "t01", null, body("FACE", "ABSENT", "2026-12-28", null)))
                .hasMessageContaining("TM");
        verify(mapper, never()).insert(any());
    }

    @Test
    void 다음_연락일은_상담일_이후() {
        assertThatThrownBy(() -> service.create(1L, "t01", null, body("FACE", "PROGRESS", "2026-12-28", "2026-12-27")))
                .hasMessageContaining("빠를 수 없습니다");
    }

    @Test
    void 거절이면_다음_연락일을_버린다() {
        Map<String, Object> row = service.create(1L, "t01", null, body("TM", "REJECTED", "2026-12-28", "2027-01-05"));
        assertThat(row.get("nextContactDate")).isNull();
    }

    @Test
    void 담당_회원이_아니면_거절() {
        assertThatThrownBy(() -> service.create(1L, "t02", null, body("FACE", "PROGRESS", "2026-12-28", null)))
                .hasMessageContaining("담당 회원");
        verify(mapper, never()).insert(any());
    }

    @Test
    void 필수값_누락() {
        assertThatThrownBy(() -> service.create(1L, "t01", null, body("", "PROGRESS", "2026-12-28", null)))
                .hasMessageContaining("상담 방식");
        assertThatThrownBy(() -> service.create(1L, "t01", null, body("FACE", "OTHER", "2026-12-28", null)))
                .hasMessageContaining("상담 결과");
        assertThatThrownBy(() -> service.create(1L, "t01", null, body("FACE", "PROGRESS", null, null)))
                .hasMessageContaining("상담일");
        assertThatThrownBy(() -> service.create(1L, "t01", null, body("FACE", "PROGRESS", "12/28", null)))
                .hasMessageContaining("형식");
        assertThatThrownBy(() -> service.create(1L, null, null, body("FACE", "PROGRESS", "2026-12-28", null)))
                .hasMessageContaining("트레이너");
    }

    @Test
    void 이력은_트레이너_세션이면_담당_회원만() {
        assertThat(service.history(1L, "m01", "t02")).isEmpty();
        verify(mapper, never()).findByMember(eq(1L), any());
        service.history(1L, "m01", "t01");
        verify(mapper).findByMember(1L, "m01");
    }

    private static final String KEY = "0b7c2f4e-9a1d-4c3b-8e6f-1a2b3c4d5e6f";

    private Map<String, Object> keyed() {
        Map<String, Object> b = body("TM", "PROGRESS", "2026-12-28", null);
        b.put("requestKey", KEY);
        return b;
    }

    @Test
    void 같은_요청키가_다시_오면_새로_쓰지_않고_먼저_쓴_기록을_돌려준다() {
        when(mapper.findByRequestKey(1L, KEY)).thenReturn(Map.of("id", 7L, "memberId", "m01", "trainerId", "t01"));
        Map<String, Object> row = service.create(1L, "t01", null, keyed());
        assertThat(row.get("duplicate")).isEqualTo(true);
        assertThat(row.get("id")).isEqualTo(7L);
        verify(mapper, never()).insert(any());
    }

    @Test
    void 처음_오는_요청키는_키와_함께_저장() {
        Map<String, Object> row = service.create(1L, "t01", null, keyed());
        assertThat(row.get("duplicate")).isEqualTo(false);
        assertThat(row.get("requestKey")).isEqualTo(KEY);
        verify(mapper).insert(any());
    }

    @Test
    void 동시에_두_번_들어와_유니크_충돌이면_먼저_쓴_기록을_돌려준다() {
        when(mapper.findByRequestKey(1L, KEY))
                .thenReturn(null)
                .thenReturn(Map.of("id", 9L, "memberId", "m01", "trainerId", "t01"));
        doThrow(new DuplicateKeyException("uq_rcl_request")).when(mapper).insert(any());
        Map<String, Object> row = service.create(1L, "t01", null, keyed());
        assertThat(row.get("duplicate")).isEqualTo(true);
        assertThat(row.get("id")).isEqualTo(9L);
        verify(mapper, times(2)).findByRequestKey(1L, KEY);
    }

    @Test
    void 다른_회원_기록의_요청키는_거절() {
        when(mapper.findByRequestKey(1L, KEY)).thenReturn(Map.of("id", 7L, "memberId", "m99", "trainerId", "t01"));
        assertThatThrownBy(() -> service.create(1L, "t01", null, keyed()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(mapper, never()).insert(any());
    }

    @Test
    void 형식이_틀린_요청키는_거절() {
        Map<String, Object> b = keyed();
        b.put("requestKey", "x'; DROP");
        assertThatThrownBy(() -> service.create(1L, "t01", null, b))
                .isInstanceOf(IllegalArgumentException.class);
        verify(mapper, never()).insert(any());
    }
}
