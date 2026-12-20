package com.linkfit.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 트레이너 TODO 완료 체크 — {@code report_todo_checks} <b>하나만</b> 읽고 쓴다.
 *
 * <p>리포트의 TODO는 매번 계산해서 보여주는 것이고 실제로 생성하지 않는다(지시서). 체크 표시만
 * 이 테이블에 남긴다. 원천 테이블은 건드리지 않는다.
 *
 * <p>모든 쿼리가 {@code gym_id}를 조건으로 받는다 — 다른 지점의 체크를 보거나 바꿀 수 있는
 * 구멍을 만들지 않기 위함.
 */
@Mapper
public interface ReportTodoCheckMapper {

    /** 그 날짜에 체크된 항목들 — {@code trainerId}, {@code itemKey}, {@code done} 컬럼. */
    List<Map<String, Object>> findByGymAndDate(@Param("gymId") Long gymId,
                                               @Param("todoDate") LocalDate todoDate);

    void upsert(@Param("gymId") Long gymId,
                @Param("trainerId") String trainerId,
                @Param("todoDate") LocalDate todoDate,
                @Param("itemKey") String itemKey,
                @Param("done") boolean done);
}
