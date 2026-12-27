package com.linkfit.admin.service;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReportPreviewPtSortTest {

    private static Map<String, Object> row(String id, long remaining, Double periodsLeft) {
        Map<String, Object> m = new HashMap<>();
        m.put("memberId", id);
        m.put("remaining", remaining);
        m.put("periodsLeft", periodsLeft);
        m.put("estimatable", periodsLeft != null);
        m.put("depletingSoon", periodsLeft != null && periodsLeft <= 1.0);
        return m;
    }

    @Test
    void 급한_회원부터_추정불가는_뒤로() {
        List<Map<String, Object>> rows = new ArrayList<>(List.of(
                row("many", 90, 30.0),
                row("noHistoryFew", 3, null),
                row("soonTie10", 10, 0.5),
                row("soonest", 2, 0.2),
                row("noHistoryMany", 40, null),
                row("soonTie4", 4, 0.5),
                row("mid", 20, 2.0)));

        rows.sort(ReportPreviewService.PT_URGENCY);

        assertThat(rows).extracting(r -> r.get("memberId")).containsExactly(
                "soonest", "soonTie4", "soonTie10", "mid", "many", "noHistoryFew", "noHistoryMany");
        assertThat(rows.subList(0, 3)).allMatch(r -> Boolean.TRUE.equals(r.get("depletingSoon")));
    }
}
