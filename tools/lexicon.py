"""uv run --with opencc==1.1.9 python tools/lexicon.py CACHE; files 0..6 in lexicon-sources.json order."""
import gzip, hashlib, json, re, sqlite3, sys, tarfile, unicodedata, zipfile
import xml.etree.ElementTree as ET
from pathlib import Path
from quality import clean, examples_for

here = Path(__file__).resolve().parent
assets = here.parent/'app/src/main/assets'
cache = Path(sys.argv[1])
for i,(url,digest) in enumerate(json.loads((here/'lexicon-sources.json').read_text('utf8'))):
    if hashlib.sha256((cache/str(i)).read_bytes()).hexdigest()!=digest:
        raise ValueError(url)


def fold(w):
    w = w.lower().replace('œ','oe').replace('æ','ae').replace('’',"'")
    return ''.join(c for c in unicodedata.normalize('NFD',w) if unicodedata.category(c)!='Mn')


entries = {}
links = set()
han = re.compile('[一-鿿]')


def add(lang,w,credit,lines,ipa='',examples=()):
    if not lines or not w or '/' in w or len(w)>90:
        return
    row = entries.setdefault((lang,w), [[],[],[],[]])
    for bucket,values in zip(row,(lines,[ipa],examples,[credit])):
        for v in values:
            if v and v not in bucket:
                bucket.append(v)


with zipfile.ZipFile(cache/'6') as archive:
    for x in json.loads(archive.read(next(n for n in archive.namelist() if n.endswith('/vocabulary.json')))):
        add(2,x['fr'],'Ouimot',[x['pos']+'  '+x['zh']],examples=[x['example']+'  '+x['exampleZh']])

for i in range(4):
    lang = 2 if i<2 else 1
    for line in (cache/str(i)).open(encoding='utf8'):
        x = json.loads(line)
        if x['lang_code'] != ('fr' if lang==2 else 'en'):
            continue
        w = x['word']
        ipa = next((v['ipa'] for v in x.get('sounds',[]) if v.get('ipa')), '')
        for sense in x.get('senses',[]):
            for target in sense.get('form_of',[]):
                links.add((lang,w.lower(),target['word']))
            if sense.get('form_of') or 'form-of' in sense.get('tags',[]):
                continue
            lines = [x.get('pos_title',x['pos'])+'  '+g for g in sense.get('glosses',[]) if han.search(g) and not re.search('的(变位形式|變位形式|一人称单数现在式)',g)]
            examples = [v['text']+'  '+v.get('translation','') for v in sense.get('examples',[]) if v.get('text') and len(v['text']) <= 150 and len(v.get('translation') or '') <= 90]
            add(lang,w,'中文维基词典',lines,ipa,examples)
        for f in x.get('forms',[]):
            if set(f.get('tags',[])) & {'plural','feminine','past','participle','comparative','superlative'} and f.get('form'):
                links.add((lang,f['form'].lower(),w))

for i in (4,5):
    with tarfile.open(cache/str(i)) as archive:
        xml = ET.parse(archive.extractfile(next(x for x in archive if x.name.endswith('.tei'))))
        for e in xml.findall('.//{*}entry'):
            pos = e.findtext('.//{*}pos','')
            add(i-3,e.findtext('.//{*}orth'),'FreeDict / WikDict',
                [pos+'  '+v.text for v in e.findall('.//{*}quote') if v.text and han.search(v.text)],e.findtext('.//{*}pron',''))

for row in json.loads((here/'editorial.json').read_text('utf8')):
    if row.get('revise'):
        previous = entries.get((row['lang'], row['head']))
        if previous:
            previous[0].clear()  # keep original IPA, examples and attribution
    if row.get('replace'):
        entries.pop((row['lang'], row['head']), None)
    add(row['lang'],row['head'],'Lemme',row['senses'],row.get('ipa',''),row.get('examples',[]))
    for form in row.get('forms',[]):
        links.add((row['lang'],form,row['head']))

# Productive French -al plurals: only index existing nominal heads.
for (lang,w),row in entries.items():
    if lang == 2 and w.endswith('al') and w not in {'bal','carnaval','festival','récital','chacal','régal','cal','aval','cérémonial'} and any(line.startswith(('名词','名詞','n ')) for line in row[0]):
        links.add((2,w[:-2]+'aux',w))

out = sqlite3.connect(':memory:')
out.executescript("""
CREATE TABLE article(lang INTEGER, norm TEXT, head TEXT, gloss TEXT, ipa TEXT, examples TEXT, credit TEXT,
 PRIMARY KEY(lang,norm,head)) WITHOUT ROWID;
CREATE TABLE variant(lang INTEGER, form TEXT, head TEXT, PRIMARY KEY(lang,form,head)) WITHOUT ROWID;
""")
retained = set()
for (lang,w),(lines,ipa,examples,credit) in sorted(entries.items()):
    if credit[0] == 'Ouimot' and 'Lemme' not in credit and '  ' in lines[0]:
        pos,meaning = lines[0].split('  ',1)
        primary = [v.strip() for v in meaning.split('；') if v.strip()]
        if primary:
            lines = [pos+'  '+v for v in primary] + [v for v in lines[1:] if v.split('  ',1)[-1].strip() not in primary]
    lines = clean(lines)
    examples = examples_for(examples)
    if not lines:
        raise ValueError(f'No Chinese sense: {lang} {w}')
    retained.add((lang,w))
    out.execute('INSERT INTO article VALUES(?,?,?,?,?,?,?)',(lang,fold(w),w,'\n'.join(lines),'   '.join(ipa[:2]),'\n'.join(examples[:6]),' · '.join(credit)))
out.executemany('INSERT INTO variant VALUES(?,?,?)', (v for v in sorted(links) if (v[0],v[2]) in retained and v[1]!=v[2].lower()))
out.commit()
out.execute('VACUUM')
for table in ['article','variant']:
    print(table,out.execute(f'SELECT lang,count(*) FROM {table} GROUP BY lang').fetchall())
raw = out.serialize()
(assets/'lex.db.gz').write_bytes(gzip.compress(raw,compresslevel=6,mtime=0))
(assets/'lex.version').write_text(hashlib.sha256(raw).hexdigest(),encoding='ascii')
