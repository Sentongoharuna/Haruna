"""Validate the indexed sample art and its relationships to provider and action keys."""
from pathlib import Path
from struct import unpack_from
from collections import Counter, defaultdict
root=Path(__file__).resolve().parents[1]/"app/src/main/assets/instruments"
items=defaultdict(dict)
totals=Counter()
for raw in (root/"catalog.tsv").read_text().splitlines():
    n,key,title,tool,links=(raw+"\t\t").split("\t")[:5]
    rows=items[int(n)]
    assert title and key not in rows and "213136" not in key
    kind=key if key in ("home","pages1072") else ("tools" if key.startswith("actions1074.") else "focus" if key.startswith("focus.") else "internal")
    totals[kind]+=1
    assert bool(links)==(kind=="focus"),(n,title)
    rows[key]=(title,tool,links)
assert sorted(items)==list(range(1,42))
for n,rows in items.items():
    assert next(iter(rows))=="home" and "pages1072" in rows and "health1072" in rows
    for key,(title,tool,links) in rows.items():
        if key.startswith("actions1074."):
            assert tool and rows[key.split(".",1)[1]][1]==tool
        elif tool:
            assert "actions1074."+key in rows
        if links:
            assert any(k.rstrip("*") in rows or k.endswith("*") and any(candidate.startswith(k[:-1]) for candidate in rows) for k in links.split()),(n,title,links)
    assert (root/f"{n}.png").read_bytes().startswith(b"\x89PNG")
    data=(root/f"{n}.cards").read_bytes()
    offsets=unpack_from(f">{len(rows)+1}I",data)
    assert offsets[0]==4*len(offsets) and offsets[-1]==len(data)
    for start,end in zip(offsets,offsets[1:]):
        assert data[start:start+4]==b"RIFF" and data[start+8:start+12]==b"WEBP"
        assert unpack_from("<I",data,start+4)[0]+8==end-start and 0<end-start<250000
print(totals,sum(totals.values()))
assert totals==dict(home=41,pages1072=41,internal=856,tools=259,focus=227)
