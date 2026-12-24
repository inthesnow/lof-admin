# -*- coding: utf-8 -*-
"""Linkonfit_MAK 가상운영 xlsx -> 로컬 linkfit DB, ZZ99 가상 지점 시드 SQL 생성기.
   phase a : 지점/설정/CRM계정/상품/회원/트레이너/루틴/대화방  (auto_increment id가 뒤에 필요한 선행분)
   phase b : 계약/매출/출석/일정/상담/루틴배정/운동기록/쪽지/메모 (a의 id 맵 필요)
"""
import sys, json, uuid, openpyxl
from datetime import datetime, date, time

XLSX, PHASE = sys.argv[1], sys.argv[2]
MAPFILE = sys.argv[3] if len(sys.argv) > 3 else None

BRANCH   = 'ZZ99'
GYM_NAME = '에이전트 MAK 가상운영점'
PW_HASH  = '$2b$12$r2qh57fOwP.LOz8QG6r46urDb1e/pN29hQffpI//1wDYMb3PXDn7u'  # admin1234
NS       = uuid.UUID('6f1b0c2e-0000-4000-8000-000000000000')

wb = openpyxl.load_workbook(XLSX, read_only=True, data_only=True)

def sheet(name):
    it = wb[name].iter_rows(values_only=True)
    hdr = list(next(it))
    out = []
    for r in it:
        if not any(v is not None for v in r): continue
        out.append({hdr[k]: (r[k] if k < len(r) else None) for k in range(len(hdr)) if hdr[k]})
    return out

def q(v):
    if v is None or v == '': return 'NULL'
    return "'" + str(v).replace('\\', '\\\\').replace("'", "''") + "'"
def d(v):
    if v is None or v == '': return 'NULL'
    if isinstance(v, (datetime, date)): return "'%s'" % v.strftime('%Y-%m-%d')
    return "'%s'" % str(v)[:10]
def dtv(v):
    if v is None or v == '': return 'NULL'
    if isinstance(v, datetime): return "'%s'" % v.strftime('%Y-%m-%d %H:%M:%S')
    if isinstance(v, date):     return "'%s 00:00:00'" % v.strftime('%Y-%m-%d')
    return "'%s'" % str(v)
def tmv(v):
    if isinstance(v, (datetime, time)): return "'%s'" % v.strftime('%H:%M:%S')
    return "'00:00:00'"
def i(v, dflt=0):
    if v is None or v == '': return dflt
    try: return int(float(v))
    except (TypeError, ValueError): return dflt
def u5(*p): return str(uuid.uuid5(NS, '|'.join(str(x) for x in p)))
def uid(x): return 'zz99_' + str(x).lower()
def contact(x):
    s = str(x); n = int(''.join(c for c in s if c.isdigit()))
    return ('0109901%04d' % n) if s.startswith('T') else ('0109900%04d' % n)

OUT = []
def w(s): OUT.append(s)
def batch(table, cols, rows, size=400):
    if not rows: return
    head = "INSERT INTO `%s` (%s) VALUES" % (table, ','.join('`%s`' % c for c in cols))
    for k in range(0, len(rows), size):
        w(head)
        w(',\n'.join('(%s)' % r for r in rows[k:k+size]) + ';')

trainers = sheet('03_트레이너'); members = sheet('04_회원'); products = sheet('05_상품')
fc  = sheet('06_회원권계약'); ptc = sheet('07_PT계약');   add = sheet('08_부가상품')
sch = sheet('09_스케줄');     sat = sheet('10_일정대상회원'); att = sheet('12_출석')
rtn = sheet('13_루틴');       rasg = sheet('14_루틴배정');  rlog = sheet('15_루틴이행')
qna = sheet('16_질문답변');   pay = sheet('21_결제등록')

MEM   = {m['회원ID']: m for m in members}
PROD  = {p['상품ID']: p for p in products}
TRN   = {t['트레이너ID']: t for t in trainers}
PTYPE = {'FC': 'MEMBERSHIP', 'PT': 'PT', '락커': 'LOCKER', '운동복': 'ITEM'}

# ============================== PHASE A ==============================
if PHASE == 'a':
    w("SET NAMES utf8mb4;")
    w("SET @gym := (SELECT id FROM gym WHERE branch_code='%s');" % BRANCH)
    w("-- 재실행 대비 정리 (ZZ99 범위만)")
    for s in ["DELETE FROM chat_message WHERE sender_id LIKE 'zz99\\_%'",
              "DELETE FROM message_conversation WHERE member_id LIKE 'zz99\\_%' OR trainer_id LIKE 'zz99\\_%'",
              "DELETE FROM routine_target_members WHERE member_id LIKE 'zz99\\_%'",
              "DELETE FROM routines WHERE trainer_id LIKE 'zz99\\_%'",
              "DELETE FROM exercise_records WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM crm_member_notes WHERE member_id LIKE 'zz99\\_%'",
              "DELETE FROM crm_sales WHERE member_id LIKE 'zz99\\_%'",
              "DELETE FROM sale WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM consult WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM attendance WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM trainer_schedules WHERE trainer_id LIKE 'zz99\\_%'",
              "DELETE FROM membership WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM member_tickets WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM trainer_members WHERE member_id LIKE 'zz99\\_%' OR trainer_id LIKE 'zz99\\_%'",
              "DELETE FROM user_gym WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM user_auth WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM user_profiles WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM users WHERE user_id LIKE 'zz99\\_%'",
              "DELETE FROM crm_users WHERE gym_id=@gym",
              "DELETE FROM product WHERE gym_id=@gym",
              "DELETE FROM gym_setting WHERE gym_id=@gym"]:
        w(s + ';')

    w("-- 지점")
    w("INSERT INTO gym (branch_code,name,region,address,phone,is_active,created_at) VALUES "
      "('%s',%s,'테스트','가상 주소 (테스트 전용)','00000000000',1,'2024-07-01 00:00:00') "
      "ON DUPLICATE KEY UPDATE name=VALUES(name), is_active=1;" % (BRANCH, q(GYM_NAME)))
    w("SET @gym := (SELECT id FROM gym WHERE branch_code='%s');" % BRANCH)
    w("INSERT INTO gym_setting (id,gym_id,gym_name,gym_phone,gym_address,is_open,notice) "
      "SELECT COALESCE(MAX(id),0)+1,@gym,%s,'00000000000','가상 주소 (테스트 전용)',1,%s FROM gym_setting;"
      % (q(GYM_NAME), q('테스트 전용 가상 지점 — MAK 637명 합성 데이터')))

    w("-- CRM 계정: 지점관리자 1 + 트레이너 5")
    rows = ["%s,@gym,NULL,%s,%s,'admin',%s,NULL,0,'gym_admin',NULL,'ACTIVE',NULL,NULL,1,'2024-07-01 00:00:00'"
            % (q(u5('crmadmin', BRANCH)), q('MAK 지점관리자'), q('zz99.admin@example.invalid'), q(PW_HASH))]
    for t in trainers:
        tid = t['트레이너ID']
        rows.append("%s,@gym,%s,%s,%s,%s,%s,NULL,0,'trainer',%s,'ACTIVE',NULL,NULL,1,%s" % (
            q(u5('crmtrainer', BRANCH, tid)), q(uid(tid)), q(t['가상명']),
            q('zz99.%s@example.invalid' % str(tid).lower()), q(uid(tid)), q(PW_HASH),
            d(t['입사일']), dtv(t['입사일'])))
    batch('crm_users', ['id','gym_id','app_user_id','name','email','username','password_hash',
                        'second_password_hash','must_change_password','role','hire_date','work_status',
                        'resignation_date','locked_categories','is_active','created_at'], rows)

    w("-- 상품 46종")
    rows = []
    for p in products:
        typ = PTYPE[p['유형']]; months = i(p.get('기간 월'))
        rows.append("@gym,%s,%s,%d,%d,%s,%s,1,'2024-07-01 00:00:00'" % (
            q(p['상품명']), q(typ), i(p.get('등록가 원')), 0 if typ == 'PT' else months * 30,
            str(i(p.get('PT횟수'))) if typ == 'PT' else 'NULL',
            q('%s [MAK:%s]' % (p.get('가격구분') or '', p['상품ID']))))
    batch('product', ['gym_id','name','type','price','duration_days','session_count',
                      'description','is_active','created_at'], rows)

    w("-- 트레이너/회원 계정")
    urows, prows, ugrows, uarows, tmrows = [], [], [], [], []
    for t in trainers:
        tid = t['트레이너ID']; u = uid(tid); em = 'zz99.%s@example.invalid' % str(tid).lower()
        urows.append("%s,%s,%s,%s,1,'TRAINER',%s" % (q(u), q(em), dtv(t['입사일']), dtv(t['입사일']), q(t['가상명'])))
        prows.append("%s,%s,NULL,NULL,%s,%s,'PT',NULL,0,0,NULL,1" % (q(u), q(t['가상명']), q(em), q(contact(tid))))
        ugrows.append("%s,@gym,%s,1,'APPROVED'" % (q(u), dtv(t['입사일'])))
        uarows.append("'email',%s,%s,%s,%s" % (q(em), q(PW_HASH), dtv(t['입사일']), q(u)))

    pt_left = {}
    for c in ptc:
        if c['상태'] != '소진':
            pt_left[c['회원ID']] = pt_left.get(c['회원ID'], 0) + i(c.get('기준일 잔여횟수'))

    for m in members:
        mid = m['회원ID']; u = uid(mid); act = 0 if m['회원상태'] == '휴회' else 1
        urows.append("%s,%s,%s,%s,%d,'MEMBER',%s" % (
            q(u), q(m['테스트 이메일']), dtv(m['최초가입일']), dtv(m['최초가입일']), act, q(m['가상 이름'])))
        prows.append("%s,%s,%s,%s,%s,%s,%s,%s,%d,0,%s,%d" % (
            q(u), q(m['가상 이름']), d(m['생년월일']), q('남자' if m['성별'] == '남' else '여자'),
            q(m['테스트 이메일']), q(contact(mid)), q('PT' if m['회원구분'] == 'PT' else 'OT'),
            q(uid(m['담당트레이너ID'])) if m.get('담당트레이너ID') else 'NULL',
            pt_left.get(mid, 0), q('BASIC') if i(m.get('앱연결')) == 1 else 'NULL', act))
        ugrows.append("%s,@gym,%s,1,'APPROVED'" % (q(u), dtv(m['최초가입일'])))
        if i(m.get('앱연결')) == 1:
            uarows.append("'email',%s,%s,%s,%s" % (
                q(m['테스트 이메일']), q(PW_HASH), dtv(m.get('앱연결일') or m['최초가입일']), q(u)))
        if m.get('담당트레이너ID'):
            tmrows.append("%s,%s,%s,%s" % (q('PT' if m['회원구분'] == 'PT' else 'ONE_POINT'),
                                           dtv(m['담당시작일']), q(uid(m['담당트레이너ID'])), q(u)))
    batch('users', ['user_id','email','created_at','updated_at','is_active','role','nickname'], urows)
    batch('user_profiles', ['user_id','name','birth_date','gender','profile_email','contact','member_type',
                            'trainer_id','pt_sessions_left','service_pt_sessions_left','tier','is_active'], prows)
    batch('user_gym', ['user_id','gym_id','joined_at','is_active','status'], ugrows)
    batch('user_auth', ['provider','provider_uid','password_hash','created_at','user_id'], uarows)
    batch('trainer_members', ['member_type','assigned_at','trainer_id','member_id'], tmrows)

    w("-- 루틴 30종")
    batch('routines', ['title','comment','created_at','target_type','trainer_id','is_visible'],
          ["%s,%s,%s,'individual',%s,1" % (q(r['루틴명']),
            q('%s · %s [MAK:%s]' % (r['운동목표'], r['구성 참고'], r['루틴ID'])),
            dtv(r['생성일']), q(uid(r['트레이너ID']))) for r in rtn])

    w("-- 회원↔트레이너 대화방")
    pairs = sorted({(x['회원ID'], x['담당트레이너ID']) for x in qna})
    batch('message_conversation', ['member_id','trainer_id','category'],
          ["%s,%s,'쪽지'" % (q(uid(a)), q(uid(b))) for a, b in pairs])

# ============================== PHASE B ==============================
else:
    maps = json.load(open(MAPFILE, encoding='utf-8'))
    PID  = maps['product']       # 'FC03-1' -> product.id
    RID  = maps['routine']       # 'T01-R1' -> routines.id
    CID  = maps['conv']          # 'zz99_m0287' -> conversation id
    GYM  = maps['gym_id']

    w("SET NAMES utf8mb4;")
    w("SET @gym := %d;" % GYM)

    def prod_id(sid): return str(PID[sid]) if sid in PID else 'NULL'
    def prod_price(sid): return i(PROD[sid].get('등록가 원')) if sid in PROD else 0

    # ---- membership: 회원권 / PT / 부가상품
    mrows = []
    fc_prev = {}
    for c in fc:
        fc_prev[c['계약ID']] = bool(c.get('이전계약ID'))
        amt = i(c.get('등록액 원'))
        mrows.append("%s,'MEMBERSHIP',%s,%s,%d,0,%d,'카드',%s,NULL,NULL,%s,%s,@gym,%s" % (
            prod_id(c['상품ID']), d(c['시작일']), d(c['만료일']), amt, amt,
            q('RE' if c.get('이전계약ID') else 'NEW'),
            q('MAK %s · %s' % (c['계약ID'], c['상태'])), q(uid(c['회원ID'])), dtv(c.get('결제일'))))
    for c in ptc:
        amt = prod_price(c['상품ID'])
        mrows.append("%s,'PT',%s,%s,%d,0,%d,'카드','NEW',%d,NULL,%s,%s,@gym,%s" % (
            prod_id(c['상품ID']), d(c['시작일']), d(c['계약만료일']), amt, amt, i(c.get('총횟수')),
            q('MAK %s · %s · 잔여 %d회' % (c['PT계약ID'], c['상태'], i(c.get('기준일 잔여횟수')))),
            q(uid(c['회원ID'])), dtv(c.get('결제일'))))
    for c in add:
        amt = i(c.get('등록액 원'))
        typ = 'LOCKER' if c['유형'] == '락커' else 'ITEM'
        mrows.append("%s,'%s',%s,%s,%d,0,%d,'카드','NEW',NULL,NULL,%s,%s,@gym,%s" % (
            prod_id(c['상품ID']), typ, d(c['시작일']), d(c['만료일']), amt, amt,
            q('MAK %s · %s' % (c['부가계약ID'], c['제공구분'])), q(uid(c['회원ID'])), dtv(c['시작일'])))
    batch('membership', ['product_id','type','start_date','end_date','price','discount_amount','paid_amount',
                         'payment_method','reg_type','session_count','status','memo','user_id','gym_id',
                         'created_at'], mrows)

    # ---- sale + crm_sales (21_결제등록)
    srows, crows = [], []
    for p in pay:
        sid = p['상품ID']; pr = PROD.get(sid, {})
        typ = PTYPE.get(pr.get('유형'), 'MEMBERSHIP')
        amt = i(p.get('금액 원'))
        srows.append("%s,%s,%s,%d,0,'CARD',%s,%s,%s,@gym,%s" % (
            prod_id(sid), q(pr.get('상품명')), q(typ), amt, d(p['결제일']),
            q('MAK %s · %s' % (p['결제ID'], p['처리상태'])), q(uid(p['회원ID'])), dtv(p['결제일'])))
        reg = p.get('등록계약ID')
        crows.append("%s,@gym,%s,%s,%s,%s,%d,'카드',%s,%s,%s" % (
            q(u5('crmsale', p['결제ID'])), q(uid(p['회원ID'])),
            q('pt' if typ == 'PT' else 'membership'),
            q('re' if fc_prev.get(reg) else ('single_item' if typ in ('LOCKER', 'ITEM') else 'new')),
            q(u5('crmtrainer', BRANCH, p['담당트레이너ID'])) if p.get('담당트레이너ID') else 'NULL',
            amt, d(p['결제일']), q('MAK %s · %s' % (p['결제ID'], p['처리상태'])), dtv(p['결제일'])))
    batch('sale', ['product_id','product_name','product_type','amount','refund_amount','payment_method',
                   'sale_date','memo','user_id','gym_id','created_at'], srows)
    batch('crm_sales', ['id','gym_id','member_id','sales_type','reg_type','trainer_id','amount',
                        'payment_method','sale_date','note','created_at'], crows)

    # ---- attendance
    batch('attendance', ['type','attend_date','check_in_time','user_id','gym_id','created_at'],
          ["%s,%s,%s,%s,@gym,%s" % (q('PT' if a['출석구분'] == 'PT수업' else 'GENERAL'),
            d(a['일자']), tmv(a['출석일시']), q(uid(a['회원ID'])), dtv(a['출석일시'])) for a in att])

    # ---- 일정 -> trainer_schedules(PT/OT) / consult(상담)
    by_ev = {}
    for x in sat: by_ev.setdefault(x['일정ID'], []).append(x)
    trows, consults = [], []
    for s in sch:
        kind = s['일정종류']
        atts = by_ev.get(s['일정ID'], [])
        if kind in ('PT', 'OT'):
            mid = atts[0]['회원ID'] if atts else None
            trows.append("%s,%s,%s,%s,%s,%s,@gym,%s,%s" % (
                q('PT' if kind == 'PT' else 'ONE_POINT'), d(s['일자']), tmv(s['시작일시']), tmv(s['종료일시']),
                q('MAK %s · %s%s' % (s['일정ID'], s['일정상태'], (' · ' + s['비고']) if s.get('비고') else '')),
                q(uid(s['트레이너ID'])), q(uid(mid)) if mid else 'NULL', dtv(s['시작일시'])))
        elif kind == '상담':
            tn = TRN.get(s['트레이너ID'], {}).get('가상명')
            if not atts:
                consults.append(("'NEW',%s,NULL,NULL,%s,%s,%s,%s,%s,NULL,@gym,%s" % (
                    q('가상 상담'), q(s.get('비고') or 'PT/회원권 상담'),
                    q('MAK %s' % s['일정ID']), q(s['일정상태']), d(s['일자']), q(tn), dtv(s['시작일시']))))
            for a in atts:
                m = MEM.get(a['회원ID'], {})
                consults.append(("'NEW',%s,%s,%s,%s,%s,%s,%s,%s,%s,@gym,%s" % (
                    q(m.get('가상 이름')), q(contact(a['회원ID'])),
                    q('남성' if m.get('성별') == '남' else '여성'),
                    q(s.get('비고') or 'PT/회원권 상담'),
                    q('MAK %s · %s' % (s['일정ID'], a['참석상태'])), q(s['일정상태']),
                    d(s['일자']), q(tn), q(uid(a['회원ID'])), dtv(s['시작일시']))))
    batch('trainer_schedules', ['type','schedule_date','start_time','end_time','memo','trainer_id',
                                'gym_id','member_id','created_at'], trows)
    batch('consult', ['type','name','phone','gender','interest','content','result','consult_date',
                      'staff_name','user_id','gym_id','created_at'], consults)

    # ---- 루틴 배정 / 이행
    seen = set(); rt = []
    for a in rasg:
        key = (RID.get(a['루틴ID']), uid(a['회원ID']))
        if key[0] is None or key in seen: continue
        seen.add(key); rt.append("%d,%s" % (key[0], q(key[1])))
    batch('routine_target_members', ['routine_id','member_id'], rt)

    RT_NAME = {r['루틴ID']: r['루틴명'] for r in rtn}
    erows = []
    for r in rlog:
        if r['진행상태'] != '완료': continue
        rid = RID.get(r['루틴ID'])
        erows.append("%s,'07:00:00',50,1,%s,%s,%s,%s,%s" % (
            d(r['계획일']), q(RT_NAME.get(r['루틴ID'])), q('MAK 루틴 이행 %s' % r['이행ID']),
            str(rid) if rid else 'NULL', q(uid(r['회원ID'])), dtv(r['계획일'])))
    batch('exercise_records', ['record_date','record_time','duration_minutes','completed','workout_name',
                               'memo','recommended_routine_id','user_id','created_at'], erows)

    # ---- 질문답변 -> chat_message
    crows2 = []
    for x in qna:
        cid = CID.get(uid(x['회원ID']))
        if not cid: continue
        answered = bool(x.get('답변일시'))
        crows2.append("%d,%s,%d,%s,%s" % (cid, q('[%s] 가상 질문 %s' % (x['질문유형'], x['질문ID'])),
                                          1 if answered else 0, dtv(x['질문일시']), q(uid(x['회원ID']))))
        if answered:
            crows2.append("%d,%s,1,%s,%s" % (cid, q(x.get('가상 답변') or '가상 답변'),
                                             dtv(x['답변일시']), q(uid(x['담당트레이너ID']))))
    batch('chat_message', ['conversation_id','content','is_read','created_at','sender_id'], crows2)

    # ---- 회원 메타데이터 -> CRM 메모
    author = u5('crmadmin', BRANCH)
    batch('crm_member_notes', ['id','member_id','gym_id','author_id','content','created_at'],
          ["%s,%s,@gym,%s,%s,%s" % (q(u5('note', m['회원ID'])), q(uid(m['회원ID'])), q(author),
            q('[MAK %s] 경험 %s · 관리관계 %s · 선호 %s · 서비스구분 %s · 회원상태 %s' % (
                m['회원ID'], m['경험 수준'], m['관리관계'], m['선호 운동시간'],
                m['서비스 관리 구분'], m['회원상태'])), dtv(m['최초가입일'])) for m in members])

print('\n'.join(OUT))
