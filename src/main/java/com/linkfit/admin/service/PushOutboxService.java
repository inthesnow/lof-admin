package com.linkfit.admin.service;

import com.linkfit.admin.mapper.PushOutboxMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/// 회원 앱 휴대폰 푸시 대기열 등록. 쪽지 저장은 이미 끝난 뒤라, 여기서 실패해도 발송 자체를 실패로 돌리지 않는다
/// (로그만 남긴다 — 푸시 하나 빠지는 것보다 쪽지가 안 가는 쪽이 훨씬 나쁘다).
@Service
public class PushOutboxService {

    private static final int TITLE_MAX = 100;
    private static final int BODY_MAX = 120;
    private static final int CHUNK = 500;

    private static final Logger log = LoggerFactory.getLogger(PushOutboxService.class);

    private final PushOutboxMapper pushOutboxMapper;

    public PushOutboxService(PushOutboxMapper pushOutboxMapper) {
        this.pushOutboxMapper = pushOutboxMapper;
    }

    public void enqueue(List<String> userIds, String type, String title, String body, Object refId) {
        if (userIds == null || userIds.isEmpty()) return;
        String t = cut(title, TITLE_MAX);
        String b = cut(body, BODY_MAX);
        String ref = refId == null ? null : String.valueOf(refId);
        try {
            for (int from = 0; from < userIds.size(); from += CHUNK) {
                pushOutboxMapper.enqueueMany(userIds.subList(from, Math.min(from + CHUNK, userIds.size())),
                        t, b, type, ref);
            }
        } catch (Exception e) {
            log.warn("[Push] 대기열 등록 실패 type={} 대상 {}명: {}", type, userIds.size(), e.getMessage());
        }
    }

    /// 푸시 제목에 쓸 지점 이름. 못 찾으면 서비스 이름으로 대신한다.
    public String gymTitle(Long gymId) {
        try {
            String name = pushOutboxMapper.findGymName(gymId);
            return (name == null || name.isBlank()) ? "링크온핏" : name;
        } catch (Exception e) {
            return "링크온핏";
        }
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        String one = s.replaceAll("\\s+", " ").trim();
        return one.length() <= max ? one : one.substring(0, max - 1) + "…";
    }
}
