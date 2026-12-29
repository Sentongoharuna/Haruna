"""Check one production DU TURN relay with a pair of temporary DU call responses."""
import asyncio
import json
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'cloud84' / 'relay'))
from watch88 import inspect

def run(host, accounts):
    if len(accounts)!=2:
        raise ValueError()
    users=[next(u for u in a['turn'] if 'turns:'+host+':5349?transport=tcp' in u['urls']) for a in accounts]
    if users[0]['username']==users[1]['username']:
        raise ValueError()
    result=asyncio.run(inspect(0,host,users,False))
    print(json.dumps(result))
    return 0 if all(check['ok'] for check in result['checks']) else 2

if __name__=='__main__':
    try:
        sys.exit(run(sys.argv[1],json.load(sys.stdin)))
    except Exception:
        sys.exit('Supply the relay hostname and two fresh DU responses via stdin.')
