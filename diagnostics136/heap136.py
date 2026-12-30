# Read class and field names only, retaining paths to closed camera activities.
import sys,struct,collections
b=open(sys.argv[1],'rb').read()
u4=struct.Struct('>I').unpack_from
u2=struct.Struct('>H').unpack_from
def i(p):return u4(b,p)[0]
def s(p):return u2(b,p)[0]
p=b.index(b'\0')+1
assert i(p)==4
p+=12
strings={0:'?'}
names={}
classes={}
roots={}
sizes=[0,0,4,0,1,2,4,8,1,2,4,8]
instances=[]
arrays=[]
def heap(p,end):
 trace=collections.deque(maxlen=10)
 while p<end:
  tag=b[p];trace.append((hex(tag),p));p+=1;o=i(p)
  if tag in (255,1,2,3,4,5,6,7,8,0x89,0x8a,0x8b,0x8c,0x8d,0x8e,0x90):
   if tag!=0x90:roots[o]=hex(tag)
   p+={1:8,2:12,3:12,4:8,6:8,8:12,0x8e:12}.get(tag,4)
  elif tag==0xfe:p+=8
  elif tag==32:
   par=i(p+8);p+=36
   n=s(p);p+=2
   for _ in range(n):p+=3+sizes[b[p+2]]
   n=s(p);p+=2;refs=[]
   for _ in range(n):
    name=i(p);t=b[p+4];p+=5
    if t==2 and i(p):refs.append((i(p),name))
    p+=sizes[t]
   n=s(p);p+=2
   fields=[(i(j),b[j+4]) for j in range(p,p+n*5,5)];p+=n*5
   classes[o]=(par,refs,fields)
  elif tag==33:
   instances.append((o,i(p+8),p+16));p+=16+i(p+12)
  elif tag==34:
   n=i(p+8);arrays.append((o,p+16,n));p+=16+4*n
  elif tag==35:p+=13+i(p+8)*sizes[b[p+12]]
  elif tag==0xc3:p+=13
  else:raise ValueError((hex(tag),p,end,trace,b[p-48:p+24].hex()))
 assert p==end
while p<len(b):
 tag=b[p];end=p+9+i(p+5);p+=9
 if tag==1:strings[i(p)]=b[p+4:end].decode('utf8','replace')
 if tag==2:names[i(p+4)]=i(p+12)
 if tag in (12,28):heap(p,end)
 p=end
def name(c):return strings.get(names.get(c), '?').replace('/','.')
print(len(classes),len(instances),len(arrays),flush=True)
fields={}
for c in classes:
 offsets=[];off=0;cl=c
 while cl in classes:
  par,_,items=classes[cl]
  for key,t in items:
   if t==2 and strings[key] not in ('referent','shadow$_klass_','shadow$_monitor_'):offsets.append((off,key))
   off+=sizes[t]
  cl=par
 fields[c]=offsets
links={};labels={};targets=[]
for o,c,p in instances:
 labels[o]=c
 if name(c).endswith('DevelopUgandaAllProCameraActivity'):targets.append(o)
 links[o]=[(q,k) for off,k in fields.get(c,[]) if (q:=i(p+off))]
for o,p,n in arrays:links[o]=[(q,0) for j in range(p,p+n*4,4) if (q:=i(j))]
for c,(_,refs,_) in classes.items():links[c]=refs
print('Camera instances',len(targets),flush=True)
def label(o):return name(labels.get(o,o))
def paths(excluded):
 prev={o:(0,0) for o in roots if roots[o] not in excluded}
 q=collections.deque(prev)
 while q:
  o=q.popleft()
  for child,k in links.get(o,()):
   if child not in prev:
    prev[child]=(o,k);q.append(child)
 found=collections.Counter()
 for o in targets:
  if o not in prev:continue
  path=[]
  while prev[o][0]:
   o,k=prev[o];path.append(label(o)+'.'+strings[k])
  found[roots[o]+' '+' > '.join(reversed(path))]+=1
 for k,n in found.most_common(12):print(n,k[:2200])
paths(set())
paths({'0x1','0x2','0x3','0x4','0x6','0x8','0x8e'})
# Show next strong paths after removing each already identified static retention edge.
for _ in range(5):
 prev={o:(0,0) for o in roots if roots[o]=='0x5'}
 q=collections.deque(prev)
 while q:
  o=q.popleft()
  for child,k in links.get(o,()):
   if child not in prev:
    prev[child]=(o,k);q.append(child)
 edge=set()
 for o in targets:
  if o not in prev:continue
  path=[]
  while prev[o][0]:
   o,k=prev[o];path.append(label(o)+'.'+strings[k])
  if (o,k) in edge:continue
  edge.add((o,k))
  print('static',' > '.join(reversed(path))[:1800])
 if not edge:break
 for o,k in edge:links[o]=[(v,j) for v,j in links[o] if j!=k]
for o in list(links):
 if label(o).endswith(('CameraLayout21$Mark','PowerManager$3')):links[o]=[]
print('Other paths')
paths(set())
paths({'0x1','0x2','0x3','0x4','0x6','0x8','0x8e'})
