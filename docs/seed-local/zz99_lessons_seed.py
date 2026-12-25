# -*- coding: utf-8 -*-
"""ZZ99 가상 지점 — "진행한 PT/OT 수업" 더미 데이터 SQL 생성기 (로컬 전용).

`zz99_mak_seed.py`(phase a/b) 적재가 끝난 뒤에 실행한다. 원본 엑셀에 없어서 비어 있던
두 가지를 채운다.

  1) **PT 세션 차감 로그** — `ticket_logs`(ticket_type='PT', action_type='USE').
     리포트의 "예상 소진일"(`ReportPreviewMapper.findPtDepletion` -> used3m/used4w)이
     읽는 **유일한** 원천인데 시드가 이 테이블을 아예 안 만들어서 전원 "추정 불가"였다.
     날짜를 새로 지어내지 않고 **이미 적재된 attendance(type='PT')에서 1:1로 파생**시킨다 —
     실제로 진행한 PT 수업이 거기 1,782건 들어 있으므로, 그 날짜가 곧 세션을 쓴 날짜다.
     따로 난수를 돌리면 "수업은 안 했는데 세션만 빠진 날"이 생겨 데이터가 어긋난다.

  2) **OT 수업 진행 기록** — `class_session`(type='OT') + `class_attendee`(attended=1)
     + `attendance`(type='OT'). 회원 구분이 OT인 회원 중 일부에게 과거 임의 날짜의
     1:1 오리엔테이션을 넣는다.
     `trainer_schedules`에는 넣지 않는다 — 그 테이블의 `type`은 enum('PT','ONE_POINT')이라
     OT 값 자체가 없고, 기존 테이블 스키마 변경은 지시서가 금지한다(원포인트로 섞어 넣으면
     원포인트 레슨 통계가 오염된다).

표준 출력으로 SQL을 뱉는다. 비밀번호는 파일에 적지 않고 `SEED_DB_PASS`로만 받는다.

  SEED_DB_PASS='...' python3 zz99_lessons_seed.py > /tmp/zz99_lessons.sql
  mysql -ulinkfit -p"$SEED_DB_PASS" linkfit < /tmp/zz99_lessons.sql

**재실행 안전** — 맨 앞에서 ZZ99 범위(이 스크립트가 넣는 것과 똑같은 범위)만 지우고 다시
넣는다. 난수는 고정 시드라 몇 번을 돌려도 같은 결과가 나온다.
"""
import os, random, subprocess
from datetime import date, datetime, time, timedelta

DB_USER = os.environ.get('SEED_DB_USER', 'linkfit')
DB_NAME = os.environ.get('SEED_DB_NAME', 'linkfit')
DB_PASS = os.environ.get('SEED_DB_PASS')
if not DB_PASS:
    raise SystemExit('SEED_DB_PASS 환경변수를 설정하세요 (로컬 linkfit 계정 비밀번호).')

# 고정 시드 — 재실행해도 같은 회원·같은 날짜가 나온다(재실행 안전의 전제).
random.seed('zz99-lessons-20261225')

# OT 수업을 넣을 구간. 데이터셋의 실제 운영 구간(2026-10-01~12-23)과 맞춘다 —
# 미래 날짜에 "진행 완료"가 찍히면 안 되고, 리포트 기준일(오늘)보다 뒤여도 안 된다.
OT_FROM, OT_TO = date(2026, 10, 1), date(2026, 12, 23)
OT_RATIO       = 0.58   # OT 구분 회원 중 실제로 OT를 받은 비율
OT_SECOND      = 0.12   # 그중 2회차(재OT)까지 받은 비율
OT_MINUTES     = 50


def run(sql):
    out = subprocess.run(['mysql', '-u' + DB_USER, '-p' + DB_PASS, DB_NAME, '-N', '-s', '-e', sql],
                         capture_output=True, text=True)
    if out.returncode:
        raise SystemExit(out.stderr)
    return [l.split('\t') for l in out.stdout.strip().split('\n') if l]


def q(v):
    if v is None or v == '':
        return 'NULL'
    return "'" + str(v).replace('\\', '\\\\').replace("'", "''") + "'"


gym = int(run("SELECT id FROM gym WHERE branch_code='ZZ99'")[0][0])

# 트레이너: 이름까지 받아둔다(class_session은 trainer_id와 trainer_name을 함께 들고 있다).
trainers = {t: n for t, n in run(
    "SELECT u.user_id, up.name FROM users u JOIN user_profiles up ON up.user_id=u.user_id "
    "WHERE u.user_id LIKE 'zz99\\\\_t%'")}
if not trainers:
    raise SystemExit('ZZ99 트레이너가 없습니다 — zz99_mak_seed.py부터 적재하세요.')

# OT 대상 풀: 회원 구분이 OT인 ZZ99 회원. 담당 트레이너가 있으면 그 사람이 OT를 본 것으로 한다.
rows = run(
    "SELECT up.user_id, COALESCE(tm.trainer_id,'') FROM user_profiles up "
    "JOIN user_gym ug ON ug.user_id=up.user_id AND ug.gym_id=%d AND ug.is_active=1 "
    "LEFT JOIN trainer_members tm ON tm.member_id=up.user_id "
    "WHERE up.member_type='OT' AND up.user_id LIKE 'zz99\\\\_m%%' ORDER BY up.user_id" % gym)
pool = [(m, t if t in trainers else None) for m, t in rows]
if not pool:
    raise SystemExit('ZZ99에 회원 구분이 OT인 회원이 없습니다.')

picked = random.sample(pool, int(len(pool) * OT_RATIO))
picked.sort()                                   # 출력 순서를 고정해 diff를 읽기 쉽게

out = []
w = out.append
w('-- ZZ99 진행한 PT/OT 수업 더미 데이터. 로컬 전용 — 운영 DB에 절대 넣지 않는다.')
w('-- 생성: docs/seed-local/zz99_lessons_seed.py (고정 시드, 재실행 안전)')
w('SET NAMES utf8mb4;')
w('SET @gym := (SELECT id FROM gym WHERE branch_code=%s);' % q('ZZ99'))
w('')
w('-- ── 재실행 안전: 이 스크립트가 넣는 범위만 지운다 ──────────────────────────')
w("DELETE FROM ticket_logs WHERE ticket_type='PT' AND user_id LIKE 'zz99\\_%';")
w('DELETE ca FROM class_attendee ca JOIN class_session cs ON cs.id=ca.class_session_id'
  " WHERE cs.gym_id=@gym AND cs.type='OT';")
w("DELETE FROM class_session WHERE gym_id=@gym AND type='OT';")
w("DELETE FROM attendance WHERE gym_id=@gym AND type='OT';")
w('')
w('-- ── 1) PT 세션 차감 로그 — attendance(type=PT)에서 1:1 파생 ───────────────')
w('--    차감 시각은 체크인 +1시간(수업을 마친 뒤 빠지는 순서). PT 체크인이 07~20시라')
w('--    날짜가 다음 날로 넘어가는 행은 생기지 않는다.')
w("INSERT INTO ticket_logs (user_id, ticket_type, action_type, description, created_at)")
w("SELECT a.user_id, 'PT', 'USE', 'PT 세션 사용',")
w('       TIMESTAMP(a.attend_date, a.check_in_time) + INTERVAL 1 HOUR')
w('  FROM attendance a')
w(" WHERE a.gym_id=@gym AND a.type='PT' AND a.user_id LIKE 'zz99\\_%'")
w(' ORDER BY a.attend_date, a.check_in_time;')
w('')
w('-- ── 2) OT 수업 진행 기록 ─────────────────────────────────────────────────')

span = (OT_TO - OT_FROM).days
n_sessions = 0
for member, trainer in picked:
    tid = trainer or random.choice(list(trainers))
    times = 2 if random.random() < OT_SECOND else 1
    used = set()
    for i in range(times):
        for _ in range(20):                      # 같은 회원이 같은 날 두 번 받지 않게
            day = OT_FROM + timedelta(days=random.randint(0, span))
            if day not in used:
                break
        used.add(day)
        start = time(random.randint(10, 19), random.choice([0, 30]))
        s_dt  = datetime.combine(day, start)
        e_dt  = s_dt + timedelta(minutes=OT_MINUTES)
        reg   = s_dt - timedelta(days=random.randint(1, 5), hours=random.randint(0, 8))
        chk   = s_dt - timedelta(minutes=random.randint(3, 12))
        title = 'OT (오리엔테이션)' if i == 0 else 'OT (오리엔테이션 2회차)'
        w('INSERT INTO class_session (title, type, category, trainer_name, class_date, start_time,'
          ' end_time, capacity, enrolled, status, trainer_id, gym_id, created_at) VALUES'
          ' (%s, %s, NULL, %s, %s, %s, %s, 1, 1, %s, %s, @gym, %s);' % (
              q(title), q('OT'), q(trainers[tid]), q(day.isoformat()),
              q(start.strftime('%H:%M:%S')), q(e_dt.strftime('%H:%M:%S')),
              q('OPEN'), q(tid), q(reg.strftime('%Y-%m-%d %H:%M:%S'))))
        w('INSERT INTO class_attendee (class_session_id, user_id, registered_at, attended) VALUES'
          ' (LAST_INSERT_ID(), %s, %s, 1);' % (q(member), q(reg.strftime('%Y-%m-%d %H:%M:%S'))))
        w('INSERT INTO attendance (user_id, type, attend_date, check_in_time, gym_id, created_at)'
          ' VALUES (%s, %s, %s, %s, @gym, %s);' % (
              q(member), q('OT'), q(day.isoformat()), q(chk.strftime('%H:%M:%S')),
              q(chk.strftime('%Y-%m-%d %H:%M:%S'))))
        n_sessions += 1

w('')
w('-- OT 회원 %d명 중 %d명 / 수업 %d건' % (len(pool), len(picked), n_sessions))
print('\n'.join(out))
