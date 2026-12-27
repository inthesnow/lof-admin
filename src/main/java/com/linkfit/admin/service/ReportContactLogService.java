package com.linkfit.admin.service;

import com.linkfit.admin.mapper.ReportContactLogMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 대면 및 TM 상담 기록(MAK 검수 p19·p20).
 *
 * <p>작성은 담당 트레이너만 한다 — 누구 몫인지는 호출하는 쪽이 정해서 넘기고(앱 세션은 토큰),
 * 여기서는 그 트레이너가 이 지점에서 실제로 그 회원을 담당하는지만 확인한다.
 * 관리자는 열람만 한다(업무 보고, 상담 관리 목록).
 */
@Service
public class ReportContactLogService {

    static final Set<String> METHODS = Set.of("FACE", "TM");
    static final Set<String> RESULTS = Set.of("PROGRESS", "RECALL", "ABSENT", "REJECTED");
    static final int TEXT_MAX = 1000;
    /** 화면이 만드는 저장 요청 키(UUID 등). 형식이 맞지 않으면 받지 않는다. */
    static final Pattern REQUEST_KEY = Pattern.compile("^[A-Za-z0-9-]{8,64}$");

    private final ReportContactLogMapper mapper;

    public ReportContactLogService(ReportContactLogMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 검증 실패는 {@link IllegalArgumentException}(메시지를 그대로 화면에 보여준다).
     *
     * <p>{@code requestKey}가 이미 저장된 요청이면 새로 쓰지 않고 그 기록을 돌려준다
     * ({@code duplicate=true}) — 응답이 늦거나 끊겨 같은 요청이 다시 와도 한 건만 남는다.
     * 키가 없는 요청(키 도입 전에 열어 둔 화면)은 예전처럼 저장한다.
     */
    public Map<String, Object> create(Long gymId, String trainerId, String crmUserId,
                                      Map<String, Object> body) {
        String memberId = str(body.get("memberId"));
        if (memberId == null) throw new IllegalArgumentException("회원을 선택하세요.");
        if (trainerId == null || trainerId.isBlank()) {
            throw new IllegalArgumentException("담당 트레이너 정보가 없습니다.");
        }
        String requestKey = str(body.get("requestKey"));
        if (requestKey != null && !REQUEST_KEY.matcher(requestKey).matches()) {
            throw new IllegalArgumentException("저장 요청 정보가 올바르지 않습니다. 화면을 새로 열어 주세요.");
        }
        if (requestKey != null) {
            Map<String, Object> prior = replay(gymId, requestKey, memberId, trainerId);
            if (prior != null) return prior;
        }

        String method = upper(body.get("method"));
        if (!METHODS.contains(method)) throw new IllegalArgumentException("상담 방식을 선택하세요.");
        String result = upper(body.get("result"));
        if (!RESULTS.contains(result)) throw new IllegalArgumentException("상담 결과를 선택하세요.");
        // 부재는 전화가 닿지 않은 경우다 — 센터에서 만난 대면 상담에는 없다.
        if ("ABSENT".equals(result) && !"TM".equals(method)) {
            throw new IllegalArgumentException("부재는 TM 상담에서만 선택할 수 있습니다.");
        }

        LocalDate contactDate = date(body.get("contactDate"), "상담일");
        if (contactDate == null) throw new IllegalArgumentException("상담일을 선택하세요.");
        LocalDate next = date(body.get("nextContactDate"), "다음 연락일");
        if ("REJECTED".equals(result)) next = null;   // 거절은 다음 연락을 잡지 않는다
        if (next != null && next.isBefore(contactDate)) {
            throw new IllegalArgumentException("다음 연락일은 상담일보다 빠를 수 없습니다.");
        }

        String progress = text(body.get("progress"), "상세 내용");
        String remark   = text(body.get("remark"), "특이사항");

        if (!mapper.isAssignedMember(gymId, trainerId, memberId)) {
            throw new IllegalArgumentException("담당 회원에게만 상담 기록을 남길 수 있습니다.");
        }

        Map<String, Object> row = new HashMap<>();
        row.put("gymId", gymId);
        row.put("memberId", memberId);
        row.put("trainerId", trainerId);
        row.put("method", method);
        row.put("result", result);
        row.put("progress", progress);
        row.put("remark", remark);
        row.put("contactDate", contactDate);
        row.put("nextContactDate", next);
        row.put("createdByCrmId", crmUserId);
        row.put("requestKey", requestKey);
        try {
            mapper.insert(row);
        } catch (DuplicateKeyException e) {
            // 같은 요청 두 개가 동시에 들어와 위의 조회를 둘 다 통과한 경우 — 먼저 쓴 쪽을 돌려준다.
            Map<String, Object> prior = requestKey == null ? null : replay(gymId, requestKey, memberId, trainerId);
            if (prior == null) throw e;
            return prior;
        }
        row.put("duplicate", false);
        return row;
    }

    /** 이미 저장된 요청이면 그 기록 id를, 아니면 null. 키가 다른 회원·트레이너 것이면 거절한다. */
    private Map<String, Object> replay(Long gymId, String requestKey, String memberId, String trainerId) {
        Map<String, Object> prior = mapper.findByRequestKey(gymId, requestKey);
        if (prior == null || prior.isEmpty()) return null;
        if (!memberId.equals(String.valueOf(prior.get("memberId")))
                || !trainerId.equals(String.valueOf(prior.get("trainerId")))) {
            throw new IllegalArgumentException("저장 요청 정보가 올바르지 않습니다. 화면을 새로 열어 주세요.");
        }
        Map<String, Object> out = new HashMap<>();
        out.put("id", prior.get("id"));
        out.put("memberId", memberId);
        out.put("trainerId", trainerId);
        out.put("duplicate", true);
        return out;
    }

    /** 한 회원의 이력. 트레이너 세션이면 자기 담당 회원일 때만 돌려준다. */
    public List<Map<String, Object>> history(Long gymId, String memberId, String scopeTrainerId) {
        if (memberId == null || memberId.isBlank()) return List.of();
        if (scopeTrainerId != null && !mapper.isAssignedMember(gymId, scopeTrainerId, memberId)) {
            return List.of();
        }
        return mapper.findByMember(gymId, memberId);
    }

    public List<Map<String, Object>> latestPerMember(Long gymId, String scopeTrainerId) {
        return mapper.findLatestPerMember(gymId, scopeTrainerId);
    }

    public List<Map<String, Object>> report(Long gymId, String keyword, boolean followOnly, String sort) {
        String kw = keyword == null ? null : keyword.trim();
        return mapper.findReport(gymId, kw == null || kw.isEmpty() ? null : kw, followOnly,
                                 "next".equals(sort) ? "next" : "recent");
    }

    private static String str(Object o) {
        if (o == null) return null;
        String s = o.toString().trim();
        return s.isEmpty() ? null : s;
    }

    private static String upper(Object o) {
        String s = str(o);
        return s == null ? "" : s.toUpperCase();
    }

    private static LocalDate date(Object o, String label) {
        String s = str(o);
        if (s == null) return null;
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            throw new IllegalArgumentException(label + " 형식이 올바르지 않습니다.");
        }
    }

    private static String text(Object o, String label) {
        String s = str(o);
        if (s != null && s.length() > TEXT_MAX) {
            throw new IllegalArgumentException(label + "은(는) " + TEXT_MAX + "자까지 입력할 수 있습니다.");
        }
        return s;
    }
}
