package com.linkfit.admin.mapper;

import com.linkfit.admin.domain.ReportTodoTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 매일 반복 TODO 항목 매퍼 — 쓰기는 {@code report_todo_templates} <b>하나뿐</b>이다.
 *
 * <p>개발 지시서 규칙: 원천 테이블(회원·결제·스케줄 등)에는 SELECT만 하고, 신규 테이블은
 * {@code report_} 접두어 전용이다. 이 매퍼의 INSERT/UPDATE/DELETE는 전부 그 테이블만 건드린다
 * (조회 전용인 {@code ReportPreviewMapper}와 파일을 분리해 둔 이유이기도 하다).
 *
 * <p>모든 쿼리가 {@code gym_id}를 조건으로 받는다 — id만 알면 다른 지점 항목을 바꿀 수 있는
 * 구멍(이 저장소에서 반복됐던 by-id 쓰기 사고)을 만들지 않기 위함.
 */
@Mapper
public interface ReportTodoTemplateMapper {

    List<ReportTodoTemplate> findByGym(@Param("gymId") Long gymId);

    /** 매일 자동 포함 대상 — 리포트 TODO 조립이 쓴다. */
    List<ReportTodoTemplate> findEnabledByGym(@Param("gymId") Long gymId);

    int countByGym(@Param("gymId") Long gymId);

    void insert(ReportTodoTemplate row);

    int updateEnabled(@Param("id") Long id,
                      @Param("gymId") Long gymId,
                      @Param("enabled") boolean enabled);

    int updateTitle(@Param("id") Long id,
                    @Param("gymId") Long gymId,
                    @Param("title") String title);

    int delete(@Param("id") Long id, @Param("gymId") Long gymId);
}
