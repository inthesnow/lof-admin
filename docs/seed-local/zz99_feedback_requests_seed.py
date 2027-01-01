# 합성(zz99_) 질문 쪽지 → 운동 완료 피드백 요청(exercise_feedback_surveys) 생성 SQL 출력 (2027-01-02).
# MAK '질문이 잦은 무료 회원'이 쪽지가 아니라 피드백 요청 ID를 세게 바뀌어(lof-admin 3-1-61 후속, 결정②),
# 자유 쪽지로만 만든 합성 질문을 같은 회원·같은 시각의 피드백 요청으로 옮긴다.
# 짝짓기: 질문마다 그 회원의 '질문일 이전 가장 최근의, 아직 요청이 없는' 운동 기록. 이전 기록이 없으면 가장 이른 기록.
#         운동 기록이 아예 없는 회원의 질문은 제외한다(로컬 LF01: 1,048건 중 930건 생성).
# 이 스크립트는 DB를 읽기만 하고 SQL을 stdout으로 낸다. 합성 회원에게 이미 요청 행이 있으면 아무것도 내지 않는다(재실행 안전).
# 사용: python3 zz99_feedback_requests_seed.py <mysql 접속 인자...> > out.sql
# 되돌리기: DELETE s FROM exercise_feedback_surveys s JOIN exercise_records er ON er.id=s.record_id WHERE er.user_id LIKE 'zz99\\_%';
import subprocess, sys, bisect, collections
args = sys.argv[1:]
def q(sql):
    out = subprocess.run(['mysql', *args, '-N', '-B', '-e', sql], capture_output=True, text=True, check=True).stdout
    return [l.split('\t') for l in out.splitlines() if l]
done = q("""SELECT COUNT(*) FROM exercise_feedback_surveys s JOIN exercise_records er ON er.id=s.record_id
             WHERE er.user_id LIKE 'zz99\\_%'""")[0][0]
if int(done) > 0:
    print(f"합성 회원 요청 {done}건이 이미 있어 생성하지 않음", file=sys.stderr); sys.exit(0)
qs = q("""SELECT mc.member_id, DATE_FORMAT(cm.created_at,'%Y-%m-%d %H:%i:%s'), DATE(CONVERT_TZ(cm.created_at,'+00:00','+09:00')), cm.id
          FROM chat_message cm JOIN message_conversation mc ON mc.id=cm.conversation_id
         WHERE cm.sender_id=mc.member_id AND mc.category IN ('쪽지','기록') AND mc.member_id LIKE 'zz99\\_%'
         ORDER BY mc.member_id, cm.created_at, cm.id""")
rs = q("""SELECT er.user_id, er.record_date, er.id FROM exercise_records er
         WHERE er.user_id LIKE 'zz99\\_%' AND NOT EXISTS (SELECT 1 FROM exercise_feedback_surveys s WHERE s.record_id=er.id)
         ORDER BY er.user_id, er.record_date, er.id""")
recs = collections.defaultdict(list)
for m, d, i in rs: recs[m].append((d, int(i)))
VALUES = [('좋음','없음','적절함')]*6 + [('좋음','경미함','적절함'),('보통','없음','적절함'),('좋음','경미함','너무 어려움'),('보통','있음','적절함')]
rows, later, none = [], 0, 0
for idx, (m, created, qdate, cid) in enumerate(qs):
    lst = recs.get(m, [])
    if not lst: none += 1; continue
    dates = [d for d, _ in lst]
    k = bisect.bisect_right(dates, qdate) - 1
    if k < 0: k = 0; later += 1          # 그 전 기록이 없으면 가장 이른 기록에 붙인다
    d, rid = lst.pop(k)
    c, p, it = VALUES[int(cid) % len(VALUES)]
    rows.append(f"({rid},'{c}','{p}','{it}','{created}')")
print(f"질문 {len(qs)}, 생성 {len(rows)}, 이후 기록에 붙임 {later}, 기록 없어 제외 {none}", file=sys.stderr)
for i in range(0, len(rows), 500):
    print("INSERT INTO exercise_feedback_surveys (record_id, `condition`, pain, intensity, created_at) VALUES\n" + ",\n".join(rows[i:i+500]) + ";")
