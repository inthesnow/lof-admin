import json, os, re, subprocess

# 로컬 전용. 비밀번호는 파일에 적지 않고 환경변수로만 받는다(지시서 규칙).
#   SEED_DB_PASS='...' python3 docs/seed-local/zz99_mak_mkmap.py
DB_USER = os.environ.get('SEED_DB_USER', 'linkfit')
DB_NAME = os.environ.get('SEED_DB_NAME', 'linkfit')
DB_PASS = os.environ.get('SEED_DB_PASS')
if not DB_PASS:
    raise SystemExit('SEED_DB_PASS 환경변수를 설정하세요 (로컬 linkfit 계정 비밀번호).')
def run(sql):
    out = subprocess.run(['mysql', '-u' + DB_USER, '-p' + DB_PASS, DB_NAME, '-N', '-s', '-e', sql],
                         capture_output=True, text=True)
    if out.returncode: raise SystemExit(out.stderr)
    return [l.split('\t') for l in out.stdout.strip().split('\n') if l]
gym = int(run("SELECT id FROM gym WHERE branch_code='ZZ99'")[0][0])
prod = {}
for pid, desc in run("SELECT id, description FROM product WHERE gym_id=%d" % gym):
    m = re.search(r'\[MAK:([^\]]+)\]', desc or '')
    if m: prod[m.group(1)] = int(pid)
rt = {}
for rid, cm in run("SELECT id, comment FROM routines WHERE trainer_id LIKE 'zz99\\\\_%'"):
    m = re.search(r'\[MAK:([^\]]+)\]', cm or '')
    if m: rt[m.group(1)] = int(rid)
conv = {mid: int(cid) for cid, mid in run(
    "SELECT id, member_id FROM message_conversation WHERE member_id LIKE 'zz99\\\\_%'")}
json.dump({'gym_id': gym, 'product': prod, 'routine': rt, 'conv': conv},
          open('zz99_map.json','w',encoding='utf-8'), ensure_ascii=False)
print('gym', gym, '| products', len(prod), '| routines', len(rt), '| convs', len(conv))
