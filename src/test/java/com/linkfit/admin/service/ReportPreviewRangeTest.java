package com.linkfit.admin.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** 리포트 조회 구간 — MAK 검수 p13(개발요청 02) 기준 시험 사례 중 명부 경계. */
class ReportPreviewRangeTest {

    private static LocalDate d(int y, int m, int dd) { return LocalDate.of(y, m, dd); }

    @Test
    void 주간은_선택일이_든_주의_일요일부터() {
        // 2026-12-27은 일요일
        assertThat(ReportPreviewService.weekStartSunday(d(2026, 12, 27))).isEqualTo(d(2026, 12, 27));
        assertThat(ReportPreviewService.weekStartSunday(d(2026, 12, 30))).isEqualTo(d(2026, 12, 27));
        assertThat(ReportPreviewService.weekStartSunday(d(2027, 1, 2))).isEqualTo(d(2026, 12, 27));
        // 월요일이 첫날인 달의 경계 — 앞 달 일요일로 넘어간다
        assertThat(ReportPreviewService.weekStartSunday(d(2026, 12, 1))).isEqualTo(d(2026, 11, 29));
    }

    @Test
    void 월간_12월1일_선택_그달_전체와_다음달_1에서15일_명부_지난만료_없음() {
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 1), "monthly");
        assertThat(r.rangeStart()).isEqualTo(d(2026, 12, 1));
        assertThat(r.rangeEnd()).isEqualTo(d(2026, 12, 31));
        assertThat(r.pastEnd()).isNull();
        assertThat(r.rosterStart()).isEqualTo(d(2027, 1, 1));
        assertThat(r.rosterEnd()).isEqualTo(d(2027, 1, 15));
    }

    @Test
    void 월간_12월31일_선택도_같은_구간과_명부() {
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 31), "monthly");
        assertThat(r.rangeStart()).isEqualTo(d(2026, 12, 1));
        assertThat(r.rangeEnd()).isEqualTo(d(2026, 12, 31));
        // 월간은 구간이 1일부터라 지난 만료가 구간 안(선택일 이전)에 이미 들어 있다
        assertThat(r.pastEnd()).isNull();
        assertThat(r.rosterStart()).isEqualTo(d(2027, 1, 1));
        assertThat(r.rosterEnd()).isEqualTo(d(2027, 1, 15));
    }

    @Test
    void 명부는_1월15일을_포함하고_16일은_뺀다() {
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 27), "monthly");
        LocalDate jan15 = d(2027, 1, 15), jan16 = d(2027, 1, 16);
        assertThat(!jan15.isBefore(r.rosterStart()) && !jan15.isAfter(r.rosterEnd())).isTrue();
        assertThat(jan16.isAfter(r.rosterEnd())).isTrue();
        // 12월 31일은 명부가 아니라 이번 달 구간에 든다
        assertThat(d(2026, 12, 31)).isEqualTo(r.rangeEnd());
    }

    @Test
    void 월간_2월은_말일이_28일() {
        var r = ReportPreviewService.Ranges.of(d(2027, 2, 10), "monthly");
        assertThat(r.rangeEnd()).isEqualTo(d(2027, 2, 28));
        assertThat(r.rosterStart()).isEqualTo(d(2027, 3, 1));
        assertThat(r.rosterEnd()).isEqualTo(d(2027, 3, 15));
    }

    @Test
    void 주간은_명부가_없고_지난만료는_그달_1일부터_구간_전날까지() {
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 23), "weekly");
        assertThat(r.rangeStart()).isEqualTo(d(2026, 12, 20));
        assertThat(r.rangeEnd()).isEqualTo(d(2026, 12, 26));
        assertThat(r.pastStart()).isEqualTo(d(2026, 12, 1));
        assertThat(r.pastEnd()).isEqualTo(d(2026, 12, 19));
        assertThat(r.rosterStart()).isNull();
    }

    @Test
    void 주간이_앞_달에서_시작하면_지난만료_구간은_없다() {
        // 12월 1일(화)이 든 주는 11월 29일(일)부터 — 이번 달 1일 이전이라 따로 볼 지난 만료가 없다
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 1), "weekly");
        assertThat(r.rangeStart()).isEqualTo(d(2026, 11, 29));
        assertThat(r.pastEnd()).isNull();
    }

    @Test
    void 일간은_선택일_하루와_그달_1일부터_전날까지의_지난만료() {
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 28), "daily");
        assertThat(r.rangeStart()).isEqualTo(d(2026, 12, 28));
        assertThat(r.rangeEnd()).isEqualTo(d(2026, 12, 28));
        assertThat(r.pastStart()).isEqualTo(d(2026, 12, 1));
        assertThat(r.pastEnd()).isEqualTo(d(2026, 12, 27));
        assertThat(r.rosterStart()).isNull();
    }

    @Test
    void 앱_월간은_선택일부터_30일_12월29일이면_1월27일까지() {
        var r = ReportPreviewService.Ranges.of(d(2026, 12, 29), "monthly", true);
        assertThat(r.rangeStart()).isEqualTo(d(2026, 12, 29));
        assertThat(r.rangeEnd()).isEqualTo(d(2027, 1, 27));
        // 선택일 이전은 30일 구간 밖이라 지난 만료(이달 1일~전날)로 따로 나간다
        assertThat(r.pastStart()).isEqualTo(d(2026, 12, 1));
        assertThat(r.pastEnd()).isEqualTo(d(2026, 12, 28));
        // 다음 달 준비 명단은 달력 기준으로 따로
        assertThat(r.rosterStart()).isEqualTo(d(2027, 1, 1));
        assertThat(r.rosterEnd()).isEqualTo(d(2027, 1, 15));
    }

    @Test
    void 앱_월간_1일_선택이면_지난만료가_없다() {
        var r = ReportPreviewService.Ranges.of(d(2027, 2, 1), "monthly", true);
        assertThat(r.rangeEnd()).isEqualTo(d(2027, 3, 2));
        assertThat(r.pastEnd()).isNull();
    }

    @Test
    void 앱이어도_일간_주간은_관리자와_같다() {
        assertThat(ReportPreviewService.Ranges.of(d(2026, 12, 23), "weekly", true))
                .isEqualTo(ReportPreviewService.Ranges.of(d(2026, 12, 23), "weekly"));
        assertThat(ReportPreviewService.Ranges.of(d(2026, 12, 28), "daily", true))
                .isEqualTo(ReportPreviewService.Ranges.of(d(2026, 12, 28), "daily"));
    }
}
