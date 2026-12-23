"""One synthetic media check per configured DU route. Exit 2 if any route fails.

Run from an operator host. A fresh, time-limited pair of service responses is
read from standard input and never written to a file, command line or log.
No user messages, user media or identifiers are part of the checks.
"""
import asyncio
import json
import os
import ssl
import sys
import time

from aioice import Connection
from aioice.ice import TransportPolicy

async def probe(host,port,users,transport,secure):
    context = ssl.create_default_context(cafile=os.getenv("DU_CERT")) if secure else False
    peers = [Connection(ice_controlling=(i==0),turn_server=(host,port),
        turn_transport=transport,turn_ssl=context,turn_username=c["username"],
        turn_password=c["credential"],use_ipv6=False,transport_policy=TransportPolicy.RELAY)
        for i,c in enumerate(users)]
    try:
        started=time.monotonic()
        await asyncio.gather(*(p.gather_candidates() for p in peers))
        for i,p in enumerate(peers):
            other=peers[1-i]
            p.remote_username=other.local_username
            p.remote_password=other.local_password
            if not other.local_candidates or any(x.type!="relay" for x in other.local_candidates):
                raise ValueError("No relay allocation")
            for candidate in other.local_candidates:
                await p.add_remote_candidate(candidate)
            await p.add_remote_candidate(None)
        await asyncio.gather(*(p.connect() for p in peers))
        setup=round((time.monotonic()-started)*1000)
        times=[]
        for i,p in enumerate(peers):
            for _ in range(3):
                token=os.urandom(240)
                start=time.monotonic()
                await p.send(token)
                if await peers[1-i].recv()!=token:
                    raise ValueError("Payload mismatch")
                times.append((time.monotonic()-start)*1000)
        return dict(connect_ms=setup,delivery_ms=round(sum(times)/len(times),2))
    finally:
        await asyncio.gather(*(p.close() for p in peers),return_exceptions=True)

async def inspect(route,host,users,local):
    status=[]
    for protocol,transport,tls in [("UDP","udp",False),("TCP","tcp",False),("TLS","tcp",True)]:
        port=(5349 if tls else 3478)+(route if local else 0)
        try:
            sample=await asyncio.wait_for(probe(host,port,users,transport,tls),20)
            status.append(dict(protocol=protocol,ok=True,**sample))
        except Exception as exc:
            status.append(dict(protocol=protocol,ok=False,error=type(exc).__name__))
    return dict(route=route+1,checks=status)

async def run():
    local=sys.argv[1:]==["--local-ci"]
    if sys.argv[1:] and not local:raise ValueError()
    responses=json.load(sys.stdin)
    if len(responses)!=2:raise ValueError()
    hosts=os.getenv("DU_WATCH_HOSTS","").strip().lower().split(",")
    if local:hosts=["127.0.0.1","localhost","third.test"]
    if len(set(hosts))!=3 or not all(hosts):raise ValueError()
    jobs=[]
    for i,host in enumerate(hosts):
        users=[]
        for response in responses:
            options=response if local else response["turn"]
            user=next((u for u in options if "turns:"+host+":5349?transport=tcp" in u["urls"]),None)
            if user is None:break
            users.append(user)
        if len(users)!=2:raise ValueError()
        jobs.append(inspect(i,"127.0.0.1" if local else host,users,local))
    data=await asyncio.gather(*jobs)
    good=[r for r in data if all(t["ok"] for t in r["checks"])]
    best=min(good,key=lambda r:r["checks"][0]["delivery_ms"])["route"] if good else None
    print(json.dumps(dict(ready=len(good)==3,fastest_udp=best,observations=data)),flush=True)
    if len(good)!=3:
        print("DU route alarm. Review failed transport checks.",file=sys.stderr)
        return 2
    return 0
if __name__=="__main__":
    try:sys.exit(asyncio.run(run()))
    except Exception as problem:
        print("DU monitoring unavailable. Check the three routes and short-lived credentials.",file=sys.stderr)
        sys.exit(2)
