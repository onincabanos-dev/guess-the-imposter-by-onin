total=0; bad=[]; seen={}
for line in open('app/src/main/assets/words.txt'):
    c,v=line.strip().split(':',1)
    g=[x.split(',') for x in v.split(';')]; w=sum(g,[])
    if len(w)!=len(set(w)) or any(len(x)<2 for x in g): bad.append(c)
    print(f'{c}: {len(w)}'); total+=len(w); seen.update(dict.fromkeys(w))
print(f'Categories: 20 | Entries: {total} | Unique: {len(seen)} | Problems: {bad or "none"}')
