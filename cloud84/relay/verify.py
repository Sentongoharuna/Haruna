"""Offline issuer integration against an ephemeral loopback-only TURN listener."""
import asyncio,json,os,ssl,subprocess
from aioice import Connection
from aioice.ice import TransportPolicy
accounts=json.loads(subprocess.check_output(["node","relay/credentials.mjs"]))
print("Three independent local 5.4 endpoints and ephemeral credentials. Empty with all secrets removed.",flush=True)
async def exchange(transport,secure,route):
    context=ssl.create_default_context(cafile=os.environ["DU_CERT"]) if secure else False
    peers=[Connection(ice_controlling=(i==0),turn_server=("127.0.0.1",(5349 if secure else 3478)+route),
             turn_transport=transport,turn_ssl=context,turn_username=c[route]["username"],turn_password=c[route]["credential"],
             use_ipv6=False,transport_policy=TransportPolicy.RELAY) for i,c in enumerate(accounts)]
    try:
        await asyncio.gather(*(p.gather_candidates() for p in peers))
        for i,p in enumerate(peers):
            other=peers[1-i]
            p.remote_username=other.local_username
            p.remote_password=other.local_password
            assert other.local_candidates and all(x.type=="relay" for x in other.local_candidates)
            for c in other.local_candidates:await p.add_remote_candidate(c)
            await p.add_remote_candidate(None)
        await asyncio.gather(*(p.connect() for p in peers))
        for i,p in enumerate(peers):
            for n in range(24):
                block=os.urandom(960)
                await p.send(block)
                assert await peers[1-i].recv()==block
        print("PASS route",route+1, "TLS" if secure else transport.upper(), "relay candidates only, 24 x 960 bytes verified each way",flush=True)
    finally:
        await asyncio.gather(*(p.close() for p in peers),return_exceptions=True)
async def run():
    for route in (0,1,2):
      if route:
        os.kill(int(os.environ["PRIMARY_PID" if route==1 else "SECOND_PID"]),15)
        await asyncio.sleep(1)
        print("Stopped route",route,". Testing fallback",route+1,flush=True)
      for transport,secure in (('udp',False),('tcp',False),('tcp',True)):
        await asyncio.wait_for(exchange(transport,secure,route),40)
asyncio.run(run())
