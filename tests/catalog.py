import csv
from pathlib import Path
rows=list(csv.reader(Path('src/main/resources/catalog.tsv').open(),delimiter='\t'))
assert len(rows)==200
assert all(len(r)==9 and len(r[3])<=90 and int(r[4])>0 and int(r[5])>0 for r in rows)
ids={r[0] for r in rows}
assert len(ids)==200
assert len([r for r in rows if r[0]==r[1]])==37
assert all(r[1] in ids for r in rows)
kt=Path('android/Catalog.kt').read_text()
for r in rows:
    line='ServiceSpec('+','.join(v if i in [0,1,2,4,5] else '"'+v+'"' for i,v in enumerate(r))+')'
    assert line in kt,r
print('PASS catalog: 200 entries, 37 groups, Kotlin/TSV price and metadata parity')

assert {int(r[0]) for r in rows if int(r[0])>=257}==set(range(257,265))
