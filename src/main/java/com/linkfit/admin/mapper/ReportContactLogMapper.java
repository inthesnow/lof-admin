package com.linkfit.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 대면 및 TM 상담 기록 — {@code report_contact_logs} <b>하나만</b> 쓴다(MAK 검수 p19·p20).
 *
 * <p>회원·트레이너 정보는 원천 테이블에서 읽기만 한다. 모든 쿼리가 {@code gym_id}를 조건으로
 * 받는다 — 다른 지점 기록을 보거나 남길 수 있는 구멍을 만들지 않기 위함.
 */
@Mapper
public interface ReportContactLogMapper {

    /** 이 트레이너가 이 지점에서 실제로 담당하는 회원인가(trainer_members 기준). */
    boolean isAssignedMember(@Param("gymId") Long gymId,
                             @Param("trainerId") String trainerId,
                             @Param("memberId") String memberId);

    /** 키: gymId, memberId, trainerId, method, result, progress, remark, contactDate, nextContactDate, createdByCrmId. */
    void insert(Map<String, Object> row);

    Map<String, Object> findByRequestKey(@Param("gymId") Long gymId,
                                         @Param("requestKey") String requestKey);

    /** 한 회원의 전체 상담 이력 — 최근 상담일 순. */
    List<Map<String, Object>> findByMember(@Param("gymId") Long gymId,
                                           @Param("memberId") String memberId);

    /**
     * 회원별 가장 최근 기록 한 건씩. {@code trainerId}가 있으면 그 트레이너의 현재 담당
     * 회원으로 좁힌다(앱 세션이 남의 담당 회원 기록을 받지 않게).
     */
    List<Map<String, Object>> findLatestPerMember(@Param("gymId") Long gymId,
                                                  @Param("trainerId") String trainerId);

    /**
     * 관리자 업무 보고. {@code followOnly}면 회원별 최근 기록 중 다음 연락일이 있거나
     * 재연락 요청인 것만(회원당 한 줄). {@code sort}는 next(다음 연락일순) | recent(최근 작성순).
     */
    List<Map<String, Object>> findReport(@Param("gymId") Long gymId,
                                         @Param("keyword") String keyword,
                                         @Param("followOnly") boolean followOnly,
                                         @Param("sort") String sort);
}
