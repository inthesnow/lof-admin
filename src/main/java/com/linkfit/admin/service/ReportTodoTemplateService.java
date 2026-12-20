package com.linkfit.admin.service;

import com.linkfit.admin.domain.ReportTodoTemplate;
import com.linkfit.admin.mapper.ReportTodoTemplateMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 리포팅 에이전트 — 매일 반복 TODO 항목 관리.
 *
 * <p>쓰기는 {@code report_todo_templates} 한 테이블뿐이다. 회원·결제·스케줄 등 원천 데이터는
 * 읽지도 쓰지도 않는다(개발 지시서 규칙 1·4).
 */
@Service
public class ReportTodoTemplateService {

    /** 한 지점이 둘 수 있는 항목 수 — 매일 모든 트레이너 TODO에 붙으므로 상한을 둔다. */
    static final int MAX_PER_GYM = 30;
    private static final int MAX_TITLE_LENGTH = 200;

    private final ReportTodoTemplateMapper mapper;

    public ReportTodoTemplateService(ReportTodoTemplateMapper mapper) {
        this.mapper = mapper;
    }

    public List<ReportTodoTemplate> findAll(Long gymId) {
        return mapper.findByGym(gymId);
    }

    /** 새 항목은 켜진 상태로 추가한다 — 적은 즉시 매일 TODO에 들어가는 게 기대에 맞는다. */
    public ReportTodoTemplate add(Long gymId, String rawTitle) {
        String title = rawTitle == null ? "" : rawTitle.trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("할 일 내용을 입력해주세요.");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("할 일은 " + MAX_TITLE_LENGTH + "자까지 입력할 수 있습니다.");
        }
        if (mapper.countByGym(gymId) >= MAX_PER_GYM) {
            throw new IllegalArgumentException("항목은 최대 " + MAX_PER_GYM + "개까지 만들 수 있습니다.");
        }
        ReportTodoTemplate row = new ReportTodoTemplate();
        row.setGymId(gymId);
        row.setTitle(title);
        row.setEnabled(true);
        mapper.insert(row);
        return row;
    }

    /** 체크 상태 변경 — 켜면 매일 자동 포함, 끄면 목록에만 남고 TODO엔 안 나온다. */
    public void setEnabled(Long gymId, Long id, boolean enabled) {
        if (mapper.updateEnabled(id, gymId, enabled) == 0) {
            throw new IllegalArgumentException("항목을 찾을 수 없습니다.");
        }
    }

    public void rename(Long gymId, Long id, String rawTitle) {
        String title = rawTitle == null ? "" : rawTitle.trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("할 일 내용을 입력해주세요.");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("할 일은 " + MAX_TITLE_LENGTH + "자까지 입력할 수 있습니다.");
        }
        if (mapper.updateTitle(id, gymId, title) == 0) {
            throw new IllegalArgumentException("항목을 찾을 수 없습니다.");
        }
    }

    public void remove(Long gymId, Long id) {
        if (mapper.delete(id, gymId) == 0) {
            throw new IllegalArgumentException("항목을 찾을 수 없습니다.");
        }
    }
}
